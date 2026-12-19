package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.AppSettings
import com.example.data.ArPhotoStore
import com.example.data.DriveSessionMetadata
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreUploadStore
import com.example.data.ExtractedKolamStore
import com.example.data.KolamRepository
import com.example.data.cloud.CloudBackupRepository
import com.example.data.cloud.CloudSyncMerger
import com.example.data.cloud.CloudSyncUiState
import com.example.data.cloud.CloudSyncUser
import com.example.data.cloud.DriveApiException
import com.example.data.cloud.DriveAuthStepResult
import com.example.data.cloud.DriveBackupDocument
import com.example.data.cloud.DriveConnectionMode
import com.example.data.cloud.GoogleAuthHelper
import com.example.data.cloud.userFriendlyCloudErrorMessage
import com.example.engine.KolamDesign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

private enum class PendingDriveAction {
    CONNECT_AND_SYNC,
    BACKUP_NOW,
    RESTORE_ALL,
    RESTORE_SETTINGS_ONLY
}

private data class FullRestoreSummary(
    val designsAdded: Int,
    val designsUpdated: Int,
    val photosAndFilesRestored: Int,
    val extractedRestored: Int,
    val presetsAdded: Int,
    val settingsRestored: Boolean
)

/**
 * Coordinates single-file personal Google Drive backup and restore (zero Firebase).
 *
 * Backs up ALL user data into strictly ONE `Kolam Studio Backup.json` file:
 * saved Kolam designs & favorites, taken/imported Explore photos, saved 3D Gadapa/Scan models,
 * AR photos, saved Dot Presets, and App Settings.
 */
class CloudSyncCoordinator(
    private val appContext: Context,
    private val localRepository: KolamRepository,
    private val scope: CoroutineScope,
    private val onEmitMessage: (String) -> Unit,
    private val onExploreDataRestored: () -> Unit = {},
    private val onExtractedDesignsRestored: () -> Unit = {}
) {
    companion object {
        private const val MODE_LINKED_FILE = "LINKED_FILE"
        private const val MODE_OAUTH = "OAUTH"
        private const val TOKEN_SOFT_TTL_MS = 45L * 60L * 1000L
        private const val AUTO_SYNC_DEBOUNCE_MS = 1600L
    }

    private val _uiState = MutableStateFlow(CloudSyncUiState())
    val uiState: StateFlow<CloudSyncUiState> = _uiState.asStateFlow()

    private val driveRepository: CloudBackupRepository by lazy { CloudBackupRepository() }

    // Short-lived OAuth access token kept strictly in memory (never written to disk or logs).
    @Volatile
    private var cachedAccessToken: String? = null
    @Volatile
    private var tokenAcquiredAtMs: Long = 0L

    private var pendingAction: PendingDriveAction? = null
    private var consentLaunchedAtMs: Long = 0L
    private var autoSyncDebounceJob: Job? = null
    private var silentSignInAttempted = false

    private val applyingRemoteDesigns = AtomicBoolean(false)
    private val applyingRemoteSettings = AtomicBoolean(false)

    init {
        scope.launch(Dispatchers.IO) {
            localRepository.cloudAutoSyncEnabled.collect { enabled ->
                _uiState.update { it.copy(autoSyncEnabled = enabled) }
            }
        }
        scope.launch(Dispatchers.IO) {
            localRepository.lastCloudSyncAtMs.collect { ts ->
                _uiState.update { current ->
                    if (ts > current.lastSyncedAtMs) current.copy(lastSyncedAtMs = ts) else current
                }
            }
        }
        scope.launch(Dispatchers.IO) {
            localRepository.driveSessionMetadata.collect { meta ->
                val resolvedMode = resolveConnectionMode(meta)
                _uiState.update { current ->
                    if (meta.connected && resolvedMode != DriveConnectionMode.NONE) {
                        val defaultName = if (resolvedMode == DriveConnectionMode.LINKED_FILE) {
                            "Your Google Drive File"
                        } else {
                            "Google Drive Account"
                        }
                        val restoredUser = CloudSyncUser(
                            uid = meta.accountEmail.ifBlank { resolvedMode.name.lowercase() },
                            displayName = meta.accountName.ifBlank {
                                meta.accountEmail.substringBefore("@").ifBlank { defaultName }
                            },
                            email = meta.accountEmail,
                            photoUrl = meta.accountPhotoUrl.takeIf { it.isNotBlank() }
                        )
                        current.copy(
                            isSignedIn = true,
                            connectionMode = resolvedMode,
                            user = restoredUser,
                            backupFileId = meta.backupFileId.takeIf { it.isNotBlank() } ?: current.backupFileId,
                            linkedFileUri = meta.linkedFileUri.takeIf { it.isNotBlank() } ?: current.linkedFileUri,
                            backupFileName = meta.backupFileName.ifBlank { CloudBackupRepository.DRIVE_BACKUP_FILE_NAME },
                            backupFileSizeBytes = maxOf(current.backupFileSizeBytes, meta.backupFileSizeBytes)
                        )
                    } else if (!current.isSigningIn) {
                        current.copy(
                            isSignedIn = false,
                            connectionMode = DriveConnectionMode.NONE,
                            user = null,
                            backupFileId = null,
                            linkedFileUri = null,
                            backupFileSizeBytes = 0L
                        )
                    } else {
                        current
                    }
                }
            }
        }
        scope.launch(Dispatchers.IO) {
            localRepository.settings
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    onLocalSettingsChanged()
                }
        }
    }

    private fun resolveConnectionMode(meta: DriveSessionMetadata): DriveConnectionMode {
        if (!meta.connected) return DriveConnectionMode.NONE
        return when (meta.connectionMode) {
            MODE_LINKED_FILE -> if (meta.linkedFileUri.isNotBlank()) DriveConnectionMode.LINKED_FILE else DriveConnectionMode.NONE
            MODE_OAUTH -> DriveConnectionMode.OAUTH
            else -> when {
                meta.linkedFileUri.isNotBlank() -> DriveConnectionMode.LINKED_FILE
                meta.accountEmail.isNotBlank() || meta.backupFileId.isNotBlank() -> DriveConnectionMode.OAUTH
                else -> DriveConnectionMode.NONE
            }
        }
    }

    /**
     * Silently refreshes the connected Google Drive backup on startup without interrupting the user.
     */
    fun attemptSilentAutoSignIn(activity: Activity) {
        if (silentSignInAttempted) return
        silentSignInAttempted = true

        scope.launch(Dispatchers.IO) {
            // Let initial UI frames, local DB restore, and Explore thumbnails finish first.
            delay(2500L)
            val savedMeta = localRepository.getDriveSessionMetadataOnce()
            when (resolveConnectionMode(savedMeta)) {
                DriveConnectionMode.LINKED_FILE -> {
                    val uri = runCatching { Uri.parse(savedMeta.linkedFileUri) }.getOrNull() ?: return@launch
                    refreshLinkedFileSilently(uri, savedMeta)
                }
                DriveConnectionMode.OAUTH -> {
                    when (val auth = GoogleAuthHelper.authorizeDrive(activity)) {
                        is DriveAuthStepResult.Authorized -> {
                            storeTokenInMemory(auth.accessToken)
                            refreshOAuthProfileAndSnapshotSilently(auth.accessToken, savedMeta)
                        }
                        else -> Unit
                    }
                }
                DriveConnectionMode.NONE -> Unit
            }
        }
    }

    // ─── Mode 1: Direct Single File in User's Google Drive (Android SAF) ─────

    fun onCreateLinkedDriveBackupFile(uri: Uri) {
        if (_uiState.value.isSyncing || _uiState.value.isRestoring) return
        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isSigningIn = true,
                    isSyncing = true,
                    errorMessage = null,
                    showOAuthSetupHelp = false,
                    statusMessage = "Saving your single backup file to Google Drive…"
                )
            }
            takePersistablePermissionQuietly(uri)
            val (fileName, _) = driveRepository.queryLinkedFileDisplayInfo(appContext, uri)
            val linkedUser = CloudSyncUser(
                uid = "linked_drive_file",
                displayName = "Your Google Drive",
                email = "Direct single-file link",
                photoUrl = null
            )
            localRepository.saveDriveSessionMetadata(
                DriveSessionMetadata(
                    connected = true,
                    connectionMode = MODE_LINKED_FILE,
                    linkedFileUri = uri.toString(),
                    accountEmail = linkedUser.email,
                    accountName = linkedUser.displayName,
                    backupFileName = fileName
                )
            )
            _uiState.update {
                it.copy(
                    isSignedIn = true,
                    connectionMode = DriveConnectionMode.LINKED_FILE,
                    user = linkedUser,
                    linkedFileUri = uri.toString(),
                    backupFileName = fileName,
                    isSigningIn = false
                )
            }
            executeLinkedFileBackup(uri, silent = false)
        }
    }

    fun onOpenExistingLinkedDriveBackupFile(uri: Uri) {
        if (_uiState.value.isSyncing || _uiState.value.isRestoring) return
        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isSigningIn = true,
                    isRestoring = true,
                    errorMessage = null,
                    showOAuthSetupHelp = false,
                    statusMessage = "Linking & reading your Google Drive backup…"
                )
            }
            takePersistablePermissionQuietly(uri)
            val (fileName, _) = driveRepository.queryLinkedFileDisplayInfo(appContext, uri)
            val linkedUser = CloudSyncUser(
                uid = "linked_drive_file",
                displayName = "Your Google Drive",
                email = "Direct single-file link",
                photoUrl = null
            )
            localRepository.saveDriveSessionMetadata(
                DriveSessionMetadata(
                    connected = true,
                    connectionMode = MODE_LINKED_FILE,
                    linkedFileUri = uri.toString(),
                    accountEmail = linkedUser.email,
                    accountName = linkedUser.displayName,
                    backupFileName = fileName
                )
            )
            _uiState.update {
                it.copy(
                    isSignedIn = true,
                    connectionMode = DriveConnectionMode.LINKED_FILE,
                    user = linkedUser,
                    linkedFileUri = uri.toString(),
                    backupFileName = fileName,
                    isSigningIn = false
                )
            }
            executeLinkedFileRestore(uri, includeSettings = true, preferCloudOnConflict = true)
        }
    }

    private fun takePersistablePermissionQuietly(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }.onFailure {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    private suspend fun refreshLinkedFileSilently(
        uri: Uri,
        savedMeta: DriveSessionMetadata
    ) = withContext(Dispatchers.IO) {
        val readRes = driveRepository.readLinkedBackupFile(appContext, uri).getOrNull() ?: return@withContext
        val doc = readRes.document
        val fileMeta = readRes.fileMeta
        if (fileMeta != null) {
            localRepository.saveDriveSessionMetadata(
                savedMeta.copy(
                    backupFileName = fileMeta.name,
                    backupFileSizeBytes = fileMeta.sizeBytes
                )
            )
        }
        if (doc != null) {
            if (_uiState.value.autoSyncEnabled) {
                restoreFullBackupDocument(doc, includeSettings = false, preferCloudOnConflict = false)
            }
            _uiState.update { current ->
                current.copy(
                    isSignedIn = true,
                    connectionMode = DriveConnectionMode.LINKED_FILE,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { it.isFavorite },
                    cloudPhotoCount = doc.totalBackedUpPhotosAndFiles,
                    cloudPresetCount = doc.dotPresets.size,
                    hasCloudSettings = doc.settings != null,
                    lastSyncedAtMs = maxOf(current.lastSyncedAtMs, doc.updatedAtMs),
                    lastSyncedDevice = doc.deviceName,
                    backupFileName = fileMeta?.name ?: current.backupFileName,
                    backupFileSizeBytes = fileMeta?.sizeBytes ?: current.backupFileSizeBytes,
                    errorMessage = null
                )
            }
        }
    }

    private suspend fun executeLinkedFileBackup(
        uri: Uri,
        silent: Boolean
    ): Unit = withContext(Dispatchers.IO) {
        val deviceName = driveRepository.currentDeviceName()
        val state = _uiState.value
        val document = buildFullBackupDocument(
            accountEmail = state.user?.email.orEmpty(),
            accountName = state.user?.displayName.orEmpty(),
            autoSyncEnabled = state.autoSyncEnabled,
            deviceName = deviceName
        )

        val result = driveRepository.writeLinkedBackupFile(appContext, uri, document)
        result.onSuccess { writeResult ->
            localRepository.setLastCloudSyncAtMs(writeResult.completedAtMs)
            val prevMeta = localRepository.getDriveSessionMetadataOnce()
            localRepository.saveDriveSessionMetadata(
                prevMeta.copy(
                    connected = true,
                    connectionMode = MODE_LINKED_FILE,
                    linkedFileUri = uri.toString(),
                    backupFileName = writeResult.fileMeta.name,
                    backupFileSizeBytes = writeResult.fileMeta.sizeBytes
                )
            )
            val summaryItems = buildBackupSummaryPhrase(
                designCount = writeResult.uploadedDesignCount,
                photoCount = writeResult.uploadedPhotoCount
            )
            val msg = "Backed up $summaryItems & settings to ${writeResult.fileMeta.name}"
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    isSigningIn = false,
                    cloudDesignCount = writeResult.uploadedDesignCount,
                    cloudFavoriteCount = writeResult.uploadedFavoriteCount,
                    cloudPhotoCount = writeResult.uploadedPhotoCount,
                    cloudPresetCount = writeResult.uploadedPresetCount,
                    hasCloudSettings = true,
                    lastSyncedAtMs = writeResult.completedAtMs,
                    lastSyncedDevice = deviceName,
                    backupFileName = writeResult.fileMeta.name,
                    backupFileSizeBytes = writeResult.fileMeta.sizeBytes,
                    statusMessage = if (silent) it.statusMessage else msg,
                    errorMessage = null
                )
            }
            if (!silent) onEmitMessage(msg)
        }.onFailure { err ->
            if (!silent) {
                val friendly = userFriendlyCloudErrorMessage(err)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isSigningIn = false,
                        statusMessage = null,
                        errorMessage = friendly
                    )
                }
                onEmitMessage(friendly)
            }
        }
    }

    private suspend fun executeLinkedFileRestore(
        uri: Uri,
        includeSettings: Boolean,
        preferCloudOnConflict: Boolean
    ): Unit = withContext(Dispatchers.IO) {
        val result = driveRepository.readLinkedBackupFile(appContext, uri)
        result.onSuccess { readResult ->
            val doc = readResult.document
            val fileMeta = readResult.fileMeta
            if (doc == null) {
                val msg = "Linked file is empty. Tap Back Up Now to save all your designs & photos into it."
                _uiState.update { it.copy(isRestoring = false, isSigningIn = false, statusMessage = msg, errorMessage = null) }
                onEmitMessage(msg)
                return@withContext
            }

            val summary = restoreFullBackupDocument(
                doc = doc,
                includeSettings = includeSettings,
                preferCloudOnConflict = preferCloudOnConflict
            )

            val nowMs = System.currentTimeMillis()
            localRepository.setLastCloudSyncAtMs(nowMs)
            if (fileMeta != null) {
                val prevMeta = localRepository.getDriveSessionMetadataOnce()
                localRepository.saveDriveSessionMetadata(
                    prevMeta.copy(
                        backupFileName = fileMeta.name,
                        backupFileSizeBytes = fileMeta.sizeBytes
                    )
                )
            }

            val summaryMsg = formatRestoreMessage(
                prefix = "Restored from Drive file",
                upToDatePrefix = "Linked & up to date",
                doc = doc,
                summary = summary
            )
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    isSigningIn = false,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { d -> d.isFavorite },
                    cloudPhotoCount = doc.totalBackedUpPhotosAndFiles,
                    cloudPresetCount = doc.dotPresets.size,
                    hasCloudSettings = doc.settings != null,
                    lastSyncedAtMs = maxOf(nowMs, doc.updatedAtMs),
                    lastSyncedDevice = doc.deviceName,
                    backupFileName = fileMeta?.name ?: it.backupFileName,
                    backupFileSizeBytes = fileMeta?.sizeBytes ?: it.backupFileSizeBytes,
                    statusMessage = summaryMsg,
                    errorMessage = null
                )
            }
            onEmitMessage(summaryMsg)
        }.onFailure { err ->
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update { it.copy(isRestoring = false, isSigningIn = false, statusMessage = null, errorMessage = friendly) }
            onEmitMessage(friendly)
        }
    }

    private suspend fun executeLinkedFileRestoreSettingsOnly(uri: Uri): Unit = withContext(Dispatchers.IO) {
        val result = driveRepository.readLinkedBackupFile(appContext, uri)
        result.onSuccess { readResult ->
            val remoteSettings = readResult.document?.settings
            if (remoteSettings != null) {
                applyRemoteSettingsLocally(remoteSettings)
                val msg = "App settings restored from your Google Drive file"
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        hasCloudSettings = true,
                        statusMessage = msg,
                        errorMessage = null
                    )
                }
                onEmitMessage(msg)
            } else {
                val msg = "No settings found in your linked Google Drive file yet"
                _uiState.update { it.copy(isRestoring = false, statusMessage = msg, errorMessage = null) }
                onEmitMessage(msg)
            }
        }.onFailure { err ->
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update { it.copy(isRestoring = false, statusMessage = null, errorMessage = friendly) }
            onEmitMessage(friendly)
        }
    }

    // ─── Mode 2: Google Drive OAuth (`drive.file` REST API v3) ───────────────

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isSigningIn || _uiState.value.isSyncing || _uiState.value.isRestoring) return
        pendingAction = PendingDriveAction.CONNECT_AND_SYNC
        consentLaunchedAtMs = 0L
        _uiState.update {
            it.copy(
                isSigningIn = true,
                errorMessage = null,
                showOAuthSetupHelp = false,
                statusMessage = "Connecting to your Google Drive…"
            )
        }
        scope.launch {
            when (val auth = GoogleAuthHelper.authorizeDrive(activity)) {
                is DriveAuthStepResult.Authorized -> {
                    storeTokenInMemory(auth.accessToken)
                    pendingAction = null
                    completeConnectAndInitialSync(auth.accessToken)
                }
                is DriveAuthStepResult.NeedsConsent -> {
                    consentLaunchedAtMs = System.currentTimeMillis()
                    _uiState.update {
                        it.copy(
                            pendingConsentIntentSender = auth.intentSender,
                            statusMessage = "Approve access to save your backup in Google Drive…"
                        )
                    }
                }
                DriveAuthStepResult.Cancelled -> {
                    pendingAction = null
                    _uiState.update { it.copy(isSigningIn = false, statusMessage = null) }
                }
                is DriveAuthStepResult.Error -> {
                    pendingAction = null
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            statusMessage = null,
                            errorMessage = auth.message,
                            showOAuthSetupHelp = auth.isOAuthConfigIssue
                        )
                    }
                    onEmitMessage(auth.message)
                }
            }
        }
    }

    fun consumePendingConsentIntentSender() {
        _uiState.update { it.copy(pendingConsentIntentSender = null) }
    }

    fun handleDriveConsentResult(activity: Activity?, resultCode: Int, data: Intent?) {
        _uiState.update { it.copy(pendingConsentIntentSender = null) }
        val actionToResume = pendingAction ?: PendingDriveAction.CONNECT_AND_SYNC
        pendingAction = null
        val elapsedMs = if (consentLaunchedAtMs > 0L) {
            (System.currentTimeMillis() - consentLaunchedAtMs).coerceAtLeast(0L)
        } else {
            0L
        }
        consentLaunchedAtMs = 0L

        val parseContext: Context = activity ?: appContext
        when (val parsed = GoogleAuthHelper.parseAuthorizationResult(parseContext, resultCode, data)) {
            is DriveAuthStepResult.Authorized -> {
                storeTokenInMemory(parsed.accessToken)
                _uiState.update { it.copy(showOAuthSetupHelp = false, errorMessage = null) }
                scope.launch(Dispatchers.IO) {
                    when (actionToResume) {
                        PendingDriveAction.CONNECT_AND_SYNC -> completeConnectAndInitialSync(parsed.accessToken)
                        PendingDriveAction.BACKUP_NOW -> executeOAuthBackupWithToken(parsed.accessToken, silent = false)
                        PendingDriveAction.RESTORE_ALL -> executeOAuthRestoreWithToken(
                            accessToken = parsed.accessToken,
                            includeSettings = true,
                            preferCloudOnConflict = true
                        )
                        PendingDriveAction.RESTORE_SETTINGS_ONLY -> executeOAuthRestoreSettingsOnlyWithToken(parsed.accessToken)
                    }
                }
            }
            DriveAuthStepResult.Cancelled -> {
                // Play Services returns RESULT_CANCELED (often with null data) after spinning when
                // the Release APK's SHA-1 is not registered in Google Cloud OAuth or the chosen
                // Gmail is not added under OAuth Consent Screen -> Test Users.
                val likelyPlayServicesRejection = elapsedMs >= 2200L
                val rejectionMessage = if (likelyPlayServicesRejection) {
                    "Google Drive API sign-in was rejected by Google Play Services. For a release APK, register this APK's SHA-1 below in Google Cloud Console (and add your Gmail as a Test User), or tap 'Save Backup in Google Drive' above."
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null,
                        errorMessage = rejectionMessage,
                        showOAuthSetupHelp = likelyPlayServicesRejection
                    )
                }
                if (rejectionMessage != null) {
                    onEmitMessage("Google Drive API sign-in needs SHA-1 setup — or use Save Backup in Google Drive")
                }
            }
            is DriveAuthStepResult.Error -> {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null,
                        errorMessage = parsed.message,
                        showOAuthSetupHelp = parsed.isOAuthConfigIssue
                    )
                }
                onEmitMessage(parsed.message)
            }
            is DriveAuthStepResult.NeedsConsent -> {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null,
                        errorMessage = "Additional Google Drive permission was required.",
                        showOAuthSetupHelp = true
                    )
                }
            }
        }
    }

    // ─── Shared Connected Actions (Works for both SAF Linked File & OAuth) ───

    fun signOut() {
        autoSyncDebounceJob?.cancel()
        autoSyncDebounceJob = null
        pendingAction = null
        clearTokenInMemory()

        val previousUri = _uiState.value.linkedFileUri
        scope.launch {
            _uiState.update { it.copy(isSyncing = true, statusMessage = "Disconnecting Google Drive…", errorMessage = null) }
            withContext(Dispatchers.IO) {
                if (!previousUri.isNullOrBlank()) {
                    runCatching {
                        val parsed = Uri.parse(previousUri)
                        appContext.contentResolver.releasePersistableUriPermission(
                            parsed,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        )
                    }
                }
                localRepository.clearDriveSessionMetadata()
                GoogleAuthHelper.disconnect(appContext)
            }
            _uiState.update {
                it.copy(
                    isSignedIn = false,
                    connectionMode = DriveConnectionMode.NONE,
                    user = null,
                    isSigningIn = false,
                    isSyncing = false,
                    isRestoring = false,
                    cloudDesignCount = 0,
                    cloudFavoriteCount = 0,
                    cloudPhotoCount = 0,
                    cloudPresetCount = 0,
                    hasCloudSettings = false,
                    lastSyncedDevice = "",
                    backupFileId = null,
                    linkedFileUri = null,
                    backupFileSizeBytes = 0L,
                    pendingConsentIntentSender = null,
                    statusMessage = "Disconnected · Local designs kept on device",
                    errorMessage = null,
                    showOAuthSetupHelp = false
                )
            }
            onEmitMessage("Disconnected Google Drive. Your local Kolam designs remain on this device.")
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        scope.launch(Dispatchers.IO) {
            localRepository.setCloudAutoSyncEnabled(enabled)
            _uiState.update { it.copy(autoSyncEnabled = enabled) }
            if (enabled && _uiState.value.isSignedIn) {
                scheduleSilentAutoBackup()
            }
        }
    }

    fun backupNow() {
        val state = _uiState.value
        if (!state.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to back up")
            return
        }
        if (state.isSyncing || state.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    statusMessage = "Updating your single Google Drive backup…",
                    errorMessage = null
                )
            }
            when (state.connectionMode) {
                DriveConnectionMode.LINKED_FILE -> {
                    val uriStr = state.linkedFileUri ?: localRepository.getDriveSessionMetadataOnce().linkedFileUri
                    val uri = runCatching { Uri.parse(uriStr) }.getOrNull()
                    if (uri == null || uriStr.isBlank()) {
                        _uiState.update {
                            it.copy(
                                isSyncing = false,
                                statusMessage = null,
                                errorMessage = "Linked Google Drive file is missing. Re-select it to back up."
                            )
                        }
                        return@launch
                    }
                    executeLinkedFileBackup(uri, silent = false)
                }
                DriveConnectionMode.OAUTH -> {
                    val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.BACKUP_NOW) ?: return@launch
                    executeOAuthBackupWithToken(token, silent = false)
                }
                DriveConnectionMode.NONE -> {
                    _uiState.update { it.copy(isSyncing = false, statusMessage = null) }
                }
            }
        }
    }

    fun restoreAndMergeFromCloud(
        includeSettings: Boolean = true,
        preferCloudOnConflict: Boolean = true
    ) {
        val state = _uiState.value
        if (!state.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to restore")
            return
        }
        if (state.isSyncing || state.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRestoring = true,
                    statusMessage = "Downloading backup from your Google Drive…",
                    errorMessage = null
                )
            }
            when (state.connectionMode) {
                DriveConnectionMode.LINKED_FILE -> {
                    val uriStr = state.linkedFileUri ?: localRepository.getDriveSessionMetadataOnce().linkedFileUri
                    val uri = runCatching { Uri.parse(uriStr) }.getOrNull()
                    if (uri == null || uriStr.isBlank()) {
                        _uiState.update {
                            it.copy(
                                isRestoring = false,
                                statusMessage = null,
                                errorMessage = "Linked Google Drive file is missing. Re-link your backup file."
                            )
                        }
                        return@launch
                    }
                    executeLinkedFileRestore(uri, includeSettings, preferCloudOnConflict)
                }
                DriveConnectionMode.OAUTH -> {
                    val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_ALL) ?: return@launch
                    executeOAuthRestoreWithToken(token, includeSettings, preferCloudOnConflict)
                }
                DriveConnectionMode.NONE -> {
                    _uiState.update { it.copy(isRestoring = false, statusMessage = null) }
                }
            }
        }
    }

    fun restoreSettingsOnlyFromCloud() {
        val state = _uiState.value
        if (!state.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to restore settings")
            return
        }
        if (state.isSyncing || state.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRestoring = true,
                    statusMessage = "Reading settings from your Google Drive…",
                    errorMessage = null
                )
            }
            when (state.connectionMode) {
                DriveConnectionMode.LINKED_FILE -> {
                    val uriStr = state.linkedFileUri ?: localRepository.getDriveSessionMetadataOnce().linkedFileUri
                    val uri = runCatching { Uri.parse(uriStr) }.getOrNull()
                    if (uri == null || uriStr.isBlank()) {
                        _uiState.update {
                            it.copy(
                                isRestoring = false,
                                statusMessage = null,
                                errorMessage = "Linked Google Drive file is missing. Re-link your backup file."
                            )
                        }
                        return@launch
                    }
                    executeLinkedFileRestoreSettingsOnly(uri)
                }
                DriveConnectionMode.OAUTH -> {
                    val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_SETTINGS_ONLY) ?: return@launch
                    executeOAuthRestoreSettingsOnlyWithToken(token)
                }
                DriveConnectionMode.NONE -> {
                    _uiState.update { it.copy(isRestoring = false, statusMessage = null) }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, showOAuthSetupHelp = false) }
    }

    // ─── Auto-Sync Hooks from Local Mutations ────────────────────────────────

    fun onLocalDesignUpserted(designId: Long) {
        val state = _uiState.value
        if (!state.isSignedIn || !state.autoSyncEnabled || applyingRemoteDesigns.get()) return
        if (designId <= 0L) return
        scheduleSilentAutoBackup()
    }

    fun onLocalDesignsDeleted(cloudSyncIds: List<String>) {
        val state = _uiState.value
        if (!state.isSignedIn || !state.autoSyncEnabled || applyingRemoteDesigns.get()) return
        if (cloudSyncIds.isEmpty()) return
        scheduleSilentAutoBackup()
    }

    /**
     * Triggers debounced auto-backup when user adds, edits, or deletes Explore photos,
     * 3D scans, AR photos, or saved dot presets.
     */
    fun onLocalBackupDataChanged() {
        val state = _uiState.value
        if (!state.isSignedIn || !state.autoSyncEnabled || applyingRemoteDesigns.get()) return
        scheduleSilentAutoBackup()
    }

    private fun onLocalSettingsChanged() {
        val state = _uiState.value
        if (!state.isSignedIn || !state.autoSyncEnabled || applyingRemoteSettings.get()) return
        scheduleSilentAutoBackup()
    }

    private fun scheduleSilentAutoBackup() {
        autoSyncDebounceJob?.cancel()
        autoSyncDebounceJob = scope.launch(Dispatchers.IO) {
            try {
                delay(AUTO_SYNC_DEBOUNCE_MS)
                val state = _uiState.value
                if (!state.isSignedIn || !state.autoSyncEnabled || state.isSyncing || state.isRestoring) {
                    return@launch
                }
                when (state.connectionMode) {
                    DriveConnectionMode.LINKED_FILE -> {
                        val uriStr = state.linkedFileUri ?: return@launch
                        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@launch
                        executeLinkedFileBackup(uri, silent = true)
                    }
                    DriveConnectionMode.OAUTH -> {
                        val token = obtainSilentTokenOnly() ?: return@launch
                        executeOAuthBackupWithToken(token, silent = true)
                    }
                    DriveConnectionMode.NONE -> Unit
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    // ─── Internal OAuth Workflows ────────────────────────────────────────────

    private suspend fun completeConnectAndInitialSync(accessToken: String) = withContext(Dispatchers.IO) {
        _uiState.update {
            it.copy(
                isSigningIn = false,
                isSyncing = true,
                statusMessage = "Checking your Google Drive backup…",
                errorMessage = null
            )
        }

        val user = driveRepository.fetchUserInfo(accessToken).getOrElse {
            CloudSyncUser(
                uid = "drive_user",
                displayName = "Google Drive Account",
                email = "",
                photoUrl = null
            )
        }

        val existingMeta = localRepository.getDriveSessionMetadataOnce()
        val updatedSession = DriveSessionMetadata(
            connected = true,
            connectionMode = MODE_OAUTH,
            linkedFileUri = "",
            accountEmail = user.email,
            accountName = user.displayName,
            accountPhotoUrl = user.photoUrl.orEmpty(),
            backupFileId = existingMeta.backupFileId,
            backupFileName = CloudBackupRepository.DRIVE_BACKUP_FILE_NAME,
            backupFileSizeBytes = existingMeta.backupFileSizeBytes
        )
        localRepository.saveDriveSessionMetadata(updatedSession)

        _uiState.update {
            it.copy(
                isSignedIn = true,
                connectionMode = DriveConnectionMode.OAUTH,
                user = user,
                isSigningIn = false,
                errorMessage = null
            )
        }

        val downloadRes = driveRepository.downloadSingleBackup(accessToken, updatedSession.backupFileId)
        downloadRes.onSuccess { readResult ->
            val remoteDoc = readResult.document
            val fileMeta = readResult.fileMeta
            if (remoteDoc != null) {
                val localCount = localRepository.getAllDesignsOnce().size
                val isFreshInstall = localCount <= 1 && ExtractedKolamStore.loadAll(appContext).isEmpty()
                val summary = restoreFullBackupDocument(
                    doc = remoteDoc,
                    includeSettings = _uiState.value.autoSyncEnabled || isFreshInstall,
                    preferCloudOnConflict = isFreshInstall
                )
                val nowMs = System.currentTimeMillis()
                localRepository.setLastCloudSyncAtMs(nowMs)
                if (fileMeta != null) {
                    val prevMeta = localRepository.getDriveSessionMetadataOnce()
                    localRepository.saveDriveSessionMetadata(
                        prevMeta.copy(
                            backupFileId = fileMeta.id,
                            backupFileName = fileMeta.name,
                            backupFileSizeBytes = fileMeta.sizeBytes
                        )
                    )
                }
                val restoreMsg = formatRestoreMessage(
                    prefix = "Connected & restored",
                    upToDatePrefix = "Connected & up to date",
                    doc = remoteDoc,
                    summary = summary
                )
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        cloudDesignCount = remoteDoc.designs.size,
                        cloudFavoriteCount = remoteDoc.designs.count { d -> d.isFavorite },
                        cloudPhotoCount = remoteDoc.totalBackedUpPhotosAndFiles,
                        cloudPresetCount = remoteDoc.dotPresets.size,
                        hasCloudSettings = remoteDoc.settings != null,
                        lastSyncedAtMs = maxOf(nowMs, remoteDoc.updatedAtMs),
                        lastSyncedDevice = remoteDoc.deviceName,
                        backupFileId = fileMeta?.id ?: it.backupFileId,
                        backupFileName = fileMeta?.name ?: it.backupFileName,
                        backupFileSizeBytes = fileMeta?.sizeBytes ?: it.backupFileSizeBytes,
                        statusMessage = restoreMsg,
                        errorMessage = null
                    )
                }
                onEmitMessage(restoreMsg)
            } else {
                // Do NOT silently create a blank backup file on a second phone when no file is
                // visible under drive.file OAuth scope (e.g., if Phone 1 used SAF 'Save Backup').
                val notice = "Connected to ${user.email.ifBlank { user.displayName }}. No Drive API backup was found — if your other phone used 'Save Backup in Google Drive', disconnect and tap 'Link Existing Drive Backup', or tap 'Back Up Now' to create a new backup."
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        cloudDesignCount = 0,
                        cloudFavoriteCount = 0,
                        cloudPhotoCount = 0,
                        cloudPresetCount = 0,
                        hasCloudSettings = false,
                        statusMessage = notice,
                        errorMessage = null
                    )
                }
                onEmitMessage("No Drive API backup found — use 'Link Existing Drive Backup' or tap 'Back Up Now'")
            }
        }.onFailure { err ->
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    statusMessage = null,
                    errorMessage = friendly
                )
            }
            onEmitMessage(friendly)
        }
    }

    private suspend fun refreshOAuthProfileAndSnapshotSilently(
        accessToken: String,
        savedMeta: DriveSessionMetadata
    ) = withContext(Dispatchers.IO) {
        val fetchedUser = driveRepository.fetchUserInfo(accessToken).getOrNull()
        val readRes = driveRepository.downloadSingleBackup(accessToken, savedMeta.backupFileId).getOrNull()
        val doc = readRes?.document
        val fileMeta = readRes?.fileMeta

        if (fetchedUser != null || fileMeta != null) {
            localRepository.saveDriveSessionMetadata(
                savedMeta.copy(
                    connected = true,
                    connectionMode = MODE_OAUTH,
                    accountEmail = fetchedUser?.email?.ifBlank { savedMeta.accountEmail } ?: savedMeta.accountEmail,
                    accountName = fetchedUser?.displayName?.ifBlank { savedMeta.accountName } ?: savedMeta.accountName,
                    accountPhotoUrl = fetchedUser?.photoUrl ?: savedMeta.accountPhotoUrl,
                    backupFileId = fileMeta?.id ?: savedMeta.backupFileId,
                    backupFileName = fileMeta?.name ?: savedMeta.backupFileName,
                    backupFileSizeBytes = fileMeta?.sizeBytes ?: savedMeta.backupFileSizeBytes
                )
            )
        }

        if (doc != null) {
            if (_uiState.value.autoSyncEnabled) {
                restoreFullBackupDocument(doc, includeSettings = false, preferCloudOnConflict = false)
            }
            _uiState.update { current ->
                current.copy(
                    isSignedIn = true,
                    connectionMode = DriveConnectionMode.OAUTH,
                    user = fetchedUser ?: current.user,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { it.isFavorite },
                    cloudPhotoCount = doc.totalBackedUpPhotosAndFiles,
                    cloudPresetCount = doc.dotPresets.size,
                    hasCloudSettings = doc.settings != null,
                    lastSyncedAtMs = maxOf(current.lastSyncedAtMs, doc.updatedAtMs),
                    lastSyncedDevice = doc.deviceName,
                    backupFileId = fileMeta?.id ?: current.backupFileId,
                    backupFileName = fileMeta?.name ?: current.backupFileName,
                    backupFileSizeBytes = fileMeta?.sizeBytes ?: current.backupFileSizeBytes,
                    errorMessage = null
                )
            }
        }
    }

    private suspend fun executeOAuthBackupWithToken(
        accessToken: String,
        silent: Boolean,
        overrideKnownFileId: String? = null,
        connectedUserBanner: String? = null,
        allowRetryOnUnauthorized: Boolean = true
    ): Unit = withContext(Dispatchers.IO) {
        val currentState = _uiState.value
        val deviceName = driveRepository.currentDeviceName()
        val document = buildFullBackupDocument(
            accountEmail = currentState.user?.email.orEmpty(),
            accountName = currentState.user?.displayName.orEmpty(),
            autoSyncEnabled = currentState.autoSyncEnabled,
            deviceName = deviceName
        )

        val knownId = overrideKnownFileId
            ?: currentState.backupFileId
            ?: localRepository.getDriveSessionMetadataOnce().backupFileId.takeIf { it.isNotBlank() }

        val result = driveRepository.saveSingleBackup(
            accessToken = accessToken,
            knownFileId = knownId,
            document = document
        )

        result.onSuccess { writeResult ->
            localRepository.setLastCloudSyncAtMs(writeResult.completedAtMs)
            val prevMeta = localRepository.getDriveSessionMetadataOnce()
            localRepository.saveDriveSessionMetadata(
                prevMeta.copy(
                    connected = true,
                    connectionMode = MODE_OAUTH,
                    accountEmail = currentState.user?.email?.ifBlank { prevMeta.accountEmail } ?: prevMeta.accountEmail,
                    accountName = currentState.user?.displayName?.ifBlank { prevMeta.accountName } ?: prevMeta.accountName,
                    accountPhotoUrl = currentState.user?.photoUrl ?: prevMeta.accountPhotoUrl,
                    backupFileId = writeResult.fileMeta.id,
                    backupFileName = writeResult.fileMeta.name,
                    backupFileSizeBytes = writeResult.fileMeta.sizeBytes
                )
            )

            val summaryItems = buildBackupSummaryPhrase(
                designCount = writeResult.uploadedDesignCount,
                photoCount = writeResult.uploadedPhotoCount
            )
            val statusMsg = if (!connectedUserBanner.isNullOrBlank()) {
                "Connected to $connectedUserBanner · Saved $summaryItems to your Drive"
            } else {
                "Backed up $summaryItems & settings to your single Drive file"
            }
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    cloudDesignCount = writeResult.uploadedDesignCount,
                    cloudFavoriteCount = writeResult.uploadedFavoriteCount,
                    cloudPhotoCount = writeResult.uploadedPhotoCount,
                    cloudPresetCount = writeResult.uploadedPresetCount,
                    hasCloudSettings = true,
                    lastSyncedAtMs = writeResult.completedAtMs,
                    lastSyncedDevice = deviceName,
                    backupFileId = writeResult.fileMeta.id,
                    backupFileName = writeResult.fileMeta.name,
                    backupFileSizeBytes = writeResult.fileMeta.sizeBytes,
                    statusMessage = if (silent) it.statusMessage else statusMsg,
                    errorMessage = null
                )
            }
            if (!silent) {
                onEmitMessage(statusMsg)
            }
        }.onFailure { err ->
            if (err is DriveApiException && err.statusCode == 401 && allowRetryOnUnauthorized) {
                clearTokenInMemory()
                val refreshed = if (silent) {
                    obtainSilentTokenOnly()
                } else {
                    obtainAccessTokenOrRequestConsent(PendingDriveAction.BACKUP_NOW)
                }
                if (refreshed != null) {
                    executeOAuthBackupWithToken(
                        accessToken = refreshed,
                        silent = silent,
                        overrideKnownFileId = knownId,
                        connectedUserBanner = connectedUserBanner,
                        allowRetryOnUnauthorized = false
                    )
                    return@withContext
                }
            }
            if (!silent) {
                val friendly = userFriendlyCloudErrorMessage(err)
                _uiState.update { it.copy(isSyncing = false, statusMessage = null, errorMessage = friendly) }
                onEmitMessage(friendly)
            }
        }
    }

    private suspend fun executeOAuthRestoreWithToken(
        accessToken: String,
        includeSettings: Boolean,
        preferCloudOnConflict: Boolean,
        allowRetryOnUnauthorized: Boolean = true
    ): Unit = withContext(Dispatchers.IO) {
        val knownId = _uiState.value.backupFileId
            ?: localRepository.getDriveSessionMetadataOnce().backupFileId.takeIf { it.isNotBlank() }

        val result = driveRepository.downloadSingleBackup(accessToken, knownId)
        result.onSuccess { readResult ->
            val doc = readResult.document
            val fileMeta = readResult.fileMeta
            if (doc == null) {
                val msg = "No backup file found in your Google Drive yet. Tap Back Up Now to create one."
                _uiState.update { it.copy(isRestoring = false, statusMessage = msg, errorMessage = null) }
                onEmitMessage(msg)
                return@withContext
            }

            val summary = restoreFullBackupDocument(
                doc = doc,
                includeSettings = includeSettings,
                preferCloudOnConflict = preferCloudOnConflict
            )

            val nowMs = System.currentTimeMillis()
            localRepository.setLastCloudSyncAtMs(nowMs)
            if (fileMeta != null) {
                val prevMeta = localRepository.getDriveSessionMetadataOnce()
                localRepository.saveDriveSessionMetadata(
                    prevMeta.copy(
                        backupFileId = fileMeta.id,
                        backupFileName = fileMeta.name,
                        backupFileSizeBytes = fileMeta.sizeBytes
                    )
                )
            }

            val summaryMsg = formatRestoreMessage(
                prefix = "Restored from your Google Drive",
                upToDatePrefix = "Already up to date",
                doc = doc,
                summary = summary
            )
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { d -> d.isFavorite },
                    cloudPhotoCount = doc.totalBackedUpPhotosAndFiles,
                    cloudPresetCount = doc.dotPresets.size,
                    hasCloudSettings = doc.settings != null,
                    lastSyncedAtMs = maxOf(nowMs, doc.updatedAtMs),
                    lastSyncedDevice = doc.deviceName,
                    backupFileId = fileMeta?.id ?: it.backupFileId,
                    backupFileName = fileMeta?.name ?: it.backupFileName,
                    backupFileSizeBytes = fileMeta?.sizeBytes ?: it.backupFileSizeBytes,
                    statusMessage = summaryMsg,
                    errorMessage = null
                )
            }
            onEmitMessage(summaryMsg)
        }.onFailure { err ->
            if (err is DriveApiException && err.statusCode == 401 && allowRetryOnUnauthorized) {
                clearTokenInMemory()
                val refreshed = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_ALL)
                if (refreshed != null) {
                    executeOAuthRestoreWithToken(refreshed, includeSettings, preferCloudOnConflict, allowRetryOnUnauthorized = false)
                    return@withContext
                }
            }
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update { it.copy(isRestoring = false, statusMessage = null, errorMessage = friendly) }
            onEmitMessage(friendly)
        }
    }

    private suspend fun executeOAuthRestoreSettingsOnlyWithToken(
        accessToken: String,
        allowRetryOnUnauthorized: Boolean = true
    ): Unit = withContext(Dispatchers.IO) {
        val knownId = _uiState.value.backupFileId
            ?: localRepository.getDriveSessionMetadataOnce().backupFileId.takeIf { it.isNotBlank() }

        val result = driveRepository.downloadSingleBackup(accessToken, knownId)
        result.onSuccess { readResult ->
            val doc = readResult.document
            val remoteSettings = doc?.settings
            if (remoteSettings != null) {
                applyRemoteSettingsLocally(remoteSettings)
                val msg = "App settings restored from your Google Drive"
                _uiState.update {
                    it.copy(
                        isRestoring = false,
                        hasCloudSettings = true,
                        statusMessage = msg,
                        errorMessage = null
                    )
                }
                onEmitMessage(msg)
            } else {
                val msg = "No settings found in your Google Drive backup yet"
                _uiState.update { it.copy(isRestoring = false, statusMessage = msg, errorMessage = null) }
                onEmitMessage(msg)
            }
        }.onFailure { err ->
            if (err is DriveApiException && err.statusCode == 401 && allowRetryOnUnauthorized) {
                clearTokenInMemory()
                val refreshed = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_SETTINGS_ONLY)
                if (refreshed != null) {
                    executeOAuthRestoreSettingsOnlyWithToken(refreshed, allowRetryOnUnauthorized = false)
                    return@withContext
                }
            }
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update { it.copy(isRestoring = false, statusMessage = null, errorMessage = friendly) }
            onEmitMessage(friendly)
        }
    }

    private suspend fun obtainAccessTokenOrRequestConsent(action: PendingDriveAction): String? {
        val freshCached = getValidCachedToken()
        if (freshCached != null) return freshCached

        return when (val auth = GoogleAuthHelper.authorizeDrive(appContext)) {
            is DriveAuthStepResult.Authorized -> {
                storeTokenInMemory(auth.accessToken)
                auth.accessToken
            }
            is DriveAuthStepResult.NeedsConsent -> {
                pendingAction = action
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isRestoring = false,
                        pendingConsentIntentSender = auth.intentSender,
                        statusMessage = "Approve Google Drive access to continue…"
                    )
                }
                null
            }
            DriveAuthStepResult.Cancelled -> {
                _uiState.update { it.copy(isSyncing = false, isRestoring = false, statusMessage = null) }
                null
            }
            is DriveAuthStepResult.Error -> {
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null,
                        errorMessage = auth.message
                    )
                }
                onEmitMessage(auth.message)
                null
            }
        }
    }

    private suspend fun obtainSilentTokenOnly(): String? {
        val freshCached = getValidCachedToken()
        if (freshCached != null) return freshCached

        return when (val auth = GoogleAuthHelper.authorizeDrive(appContext)) {
            is DriveAuthStepResult.Authorized -> {
                storeTokenInMemory(auth.accessToken)
                auth.accessToken
            }
            else -> null
        }
    }

    private fun getValidCachedToken(): String? {
        val token = cachedAccessToken ?: return null
        val ageMs = System.currentTimeMillis() - tokenAcquiredAtMs
        return if (ageMs in 0 until TOKEN_SOFT_TTL_MS) token else null
    }

    private fun storeTokenInMemory(token: String) {
        cachedAccessToken = token
        tokenAcquiredAtMs = System.currentTimeMillis()
    }

    private fun clearTokenInMemory() {
        cachedAccessToken = null
        tokenAcquiredAtMs = 0L
    }

    private suspend fun buildFullBackupDocument(
        accountEmail: String,
        accountName: String,
        autoSyncEnabled: Boolean,
        deviceName: String
    ): DriveBackupDocument = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val allDesigns = localRepository.ensureAllDesignsHaveCloudSyncIds()
        val currentSettings = localRepository.settings.first()
        val dotPresets = localRepository.getAllDotPresetsOnce()
        val exploreUploads = ExploreUploadStore.exportAllForBackup(appContext)
        val areaEntities = localRepository.getAllSaved3dAreaEntitiesOnce()
        val saved3dAreas = Explore3dAreaStore.exportEntitiesForBackup(areaEntities)
        val arPhotos = ArPhotoStore.exportAllForBackup(appContext)
        val extractedDesigns = ExtractedKolamStore.exportAllForBackup(appContext)

        DriveBackupDocument(
            schemaVersion = DriveBackupDocument.CURRENT_SCHEMA_VERSION,
            updatedAtMs = nowMs,
            deviceName = deviceName,
            accountEmail = accountEmail,
            accountName = accountName,
            autoSyncEnabled = autoSyncEnabled,
            settingsUpdatedAtMs = nowMs,
            settings = currentSettings,
            designs = allDesigns,
            dotPresets = dotPresets,
            exploreUploads = exploreUploads,
            saved3dAreas = saved3dAreas,
            arPhotos = arPhotos,
            extractedDesigns = extractedDesigns
        )
    }

    private suspend fun restoreFullBackupDocument(
        doc: DriveBackupDocument,
        includeSettings: Boolean,
        preferCloudOnConflict: Boolean
    ): FullRestoreSummary = withContext(Dispatchers.IO) {
        applyingRemoteDesigns.set(true)
        var designsAdded = 0
        var designsUpdated = 0
        var photosRestored = 0
        var extractedRestored = 0
        var presetsAdded = 0
        var appliedSettings = false
        var exploreChanged = false

        try {
            if (doc.designs.isNotEmpty()) {
                val local = localRepository.ensureAllDesignsHaveCloudSyncIds()
                val plan = CloudSyncMerger.planMerge(
                    localDesigns = local,
                    cloudDesigns = doc.designs,
                    preferCloudOnConflict = preferCloudOnConflict
                )
                for (design in plan.designsToUpsertLocally) {
                    localRepository.upsertRestoredDesign(design)
                }
                designsAdded = plan.addedCount
                designsUpdated = plan.updatedCount
            }

            if (doc.dotPresets.isNotEmpty()) {
                presetsAdded = localRepository.mergeRestoredDotPresets(doc.dotPresets)
            }

            if (doc.exploreUploads.isNotEmpty()) {
                val restoredUploads = ExploreUploadStore.restoreFromBackup(
                    context = appContext,
                    items = doc.exploreUploads,
                    preferCloudOnConflict = preferCloudOnConflict
                )
                if (restoredUploads > 0) {
                    photosRestored += restoredUploads
                    exploreChanged = true
                }
            }

            if (doc.saved3dAreas.isNotEmpty()) {
                val existingIds = localRepository.getAllSaved3dAreaEntitiesOnce().mapTo(HashSet()) { it.id }
                val restoredAreas = Explore3dAreaStore.restoreFromBackup(
                    context = appContext,
                    items = doc.saved3dAreas,
                    existingIds = existingIds,
                    preferCloudOnConflict = preferCloudOnConflict
                )
                for (entity in restoredAreas) {
                    localRepository.save3dAreaEntity(entity)
                }
                if (restoredAreas.isNotEmpty()) {
                    photosRestored += restoredAreas.size
                    exploreChanged = true
                }
            }

            if (doc.arPhotos.isNotEmpty()) {
                photosRestored += ArPhotoStore.restoreFromBackup(appContext, doc.arPhotos)
            }

            if (doc.extractedDesigns.isNotEmpty()) {
                val restoredExtracted = ExtractedKolamStore.restoreFromBackup(
                    context = appContext,
                    items = doc.extractedDesigns,
                    preferCloudOnConflict = preferCloudOnConflict
                )
                if (restoredExtracted > 0) {
                    extractedRestored = restoredExtracted
                    photosRestored += restoredExtracted
                    onExtractedDesignsRestored()
                }
            }
        } finally {
            applyingRemoteDesigns.set(false)
        }

        if (includeSettings && doc.settings != null) {
            applyRemoteSettingsLocally(doc.settings)
            appliedSettings = true
        }

        if (exploreChanged) {
            onExploreDataRestored()
        }

        FullRestoreSummary(
            designsAdded = designsAdded,
            designsUpdated = designsUpdated,
            photosAndFilesRestored = photosRestored,
            extractedRestored = extractedRestored,
            presetsAdded = presetsAdded,
            settingsRestored = appliedSettings
        )
    }

    private fun buildBackupSummaryPhrase(designCount: Int, photoCount: Int): String {
        val designLabel = "$designCount design${if (designCount == 1) "" else "s"}"
        return if (photoCount > 0) {
            val photoLabel = "$photoCount photo${if (photoCount == 1) "" else "s"} & file${if (photoCount == 1) "" else "s"}"
            "$designLabel, $photoLabel"
        } else {
            designLabel
        }
    }

    private fun formatRestoreMessage(
        prefix: String,
        upToDatePrefix: String,
        doc: DriveBackupDocument,
        summary: FullRestoreSummary
    ): String {
        val parts = buildList {
            if (summary.designsAdded > 0) add("${summary.designsAdded} design${if (summary.designsAdded == 1) "" else "s"} added")
            if (summary.designsUpdated > 0) add("${summary.designsUpdated} updated")
            if (summary.extractedRestored > 0) add("${summary.extractedRestored} extracted")
            val otherMedia = (summary.photosAndFilesRestored - summary.extractedRestored).coerceAtLeast(0)
            if (otherMedia > 0) {
                add("$otherMedia photo${if (otherMedia == 1) "" else "s"}/file${if (otherMedia == 1) "" else "s"}")
            }
            if (summary.presetsAdded > 0) add("${summary.presetsAdded} dot grid${if (summary.presetsAdded == 1) "" else "s"}")
            if (summary.settingsRestored) add("settings restored")
        }
        return if (parts.isEmpty()) {
            val photoCount = doc.totalBackedUpPhotosAndFiles
            val detail = buildBackupSummaryPhrase(doc.designs.size, photoCount)
            "$upToDatePrefix ($detail in Drive)"
        } else {
            "$prefix: ${parts.joinToString(" · ")}"
        }
    }

    private suspend fun applyRemoteSettingsLocally(
        remoteSettings: AppSettings
    ) = withContext(Dispatchers.IO) {
        applyingRemoteSettings.set(true)
        try {
            localRepository.updateSettings { remoteSettings }
        } finally {
            applyingRemoteSettings.set(false)
        }
    }

    fun dispose() {
        autoSyncDebounceJob?.cancel()
        autoSyncDebounceJob = null
        clearTokenInMemory()
    }
}
