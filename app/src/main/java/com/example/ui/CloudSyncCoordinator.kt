package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.data.AppSettings
import com.example.data.DriveSessionMetadata
import com.example.data.KolamRepository
import com.example.data.cloud.CloudBackupRepository
import com.example.data.cloud.CloudSyncMerger
import com.example.data.cloud.CloudSyncUiState
import com.example.data.cloud.CloudSyncUser
import com.example.data.cloud.DriveApiException
import com.example.data.cloud.DriveAuthStepResult
import com.example.data.cloud.DriveBackupDocument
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

/**
 * Coordinates backup and restore exclusively against the signed-in user's own personal
 * Google Drive using a single canonical backup file (`Kolam Studio Backup.json`).
 * Zero Firebase dependency.
 */
class CloudSyncCoordinator(
    private val appContext: Context,
    private val localRepository: KolamRepository,
    private val scope: CoroutineScope,
    private val onEmitMessage: (String) -> Unit
) {
    companion object {
        private const val TOKEN_SOFT_TTL_MS = 45L * 60L * 1000L // 45 minutes
        private const val AUTO_SYNC_DEBOUNCE_MS = 1600L
    }

    private val _uiState = MutableStateFlow(CloudSyncUiState())
    val uiState: StateFlow<CloudSyncUiState> = _uiState.asStateFlow()

    private val driveRepository = CloudBackupRepository()

    // Short-lived OAuth access token kept strictly in memory (never written to disk or logs).
    @Volatile
    private var cachedAccessToken: String? = null
    @Volatile
    private var tokenAcquiredAtMs: Long = 0L

    private var pendingAction: PendingDriveAction? = null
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
                _uiState.update { current ->
                    if (meta.connected) {
                        val restoredUser = if (meta.accountEmail.isNotBlank() || meta.accountName.isNotBlank()) {
                            CloudSyncUser(
                                uid = meta.accountEmail.ifBlank { "drive_user" },
                                displayName = meta.accountName.ifBlank {
                                    meta.accountEmail.substringBefore("@").ifBlank { "Google Drive User" }
                                },
                                email = meta.accountEmail,
                                photoUrl = meta.accountPhotoUrl.takeIf { it.isNotBlank() }
                            )
                        } else {
                            current.user
                        }
                        current.copy(
                            isSignedIn = true,
                            user = restoredUser,
                            backupFileId = meta.backupFileId.takeIf { it.isNotBlank() } ?: current.backupFileId,
                            backupFileName = meta.backupFileName.ifBlank { CloudBackupRepository.DRIVE_BACKUP_FILE_NAME },
                            backupFileSizeBytes = maxOf(current.backupFileSizeBytes, meta.backupFileSizeBytes)
                        )
                    } else if (!current.isSigningIn) {
                        current.copy(
                            isSignedIn = false,
                            user = null,
                            backupFileId = null,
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

    /**
     * Silently refreshes the user's Google Drive session at startup ONLY if they previously
     * connected Google Drive. Never pops a consent prompt unexpectedly on launch.
     */
    fun attemptSilentAutoSignIn(activity: Activity) {
        if (silentSignInAttempted) return
        silentSignInAttempted = true

        scope.launch(Dispatchers.IO) {
            val savedMeta = localRepository.getDriveSessionMetadataOnce()
            if (!savedMeta.connected) return@launch

            when (val auth = GoogleAuthHelper.authorizeDrive(activity)) {
                is DriveAuthStepResult.Authorized -> {
                    storeTokenInMemory(auth.accessToken)
                    refreshProfileAndSnapshotSilently(auth.accessToken, savedMeta)
                }
                is DriveAuthStepResult.NeedsConsent -> {
                    // Wait until the user explicitly taps Sync/Restore before requesting consent UI.
                }
                DriveAuthStepResult.Cancelled,
                is DriveAuthStepResult.Error -> Unit
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isSigningIn || _uiState.value.isSyncing || _uiState.value.isRestoring) return
        pendingAction = PendingDriveAction.CONNECT_AND_SYNC
        _uiState.update {
            it.copy(
                isSigningIn = true,
                errorMessage = null,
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
                            errorMessage = auth.message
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

    fun handleDriveConsentResult(resultCode: Int, data: Intent?) {
        _uiState.update { it.copy(pendingConsentIntentSender = null) }
        val actionToResume = pendingAction ?: PendingDriveAction.CONNECT_AND_SYNC
        pendingAction = null

        if (resultCode != Activity.RESULT_OK) {
            _uiState.update {
                it.copy(
                    isSigningIn = false,
                    isSyncing = false,
                    isRestoring = false,
                    statusMessage = null
                )
            }
            return
        }

        when (val parsed = GoogleAuthHelper.parseAuthorizationResult(appContext, data)) {
            is DriveAuthStepResult.Authorized -> {
                storeTokenInMemory(parsed.accessToken)
                scope.launch(Dispatchers.IO) {
                    when (actionToResume) {
                        PendingDriveAction.CONNECT_AND_SYNC -> completeConnectAndInitialSync(parsed.accessToken)
                        PendingDriveAction.BACKUP_NOW -> executeBackupWithToken(parsed.accessToken, silent = false)
                        PendingDriveAction.RESTORE_ALL -> executeRestoreWithToken(
                            accessToken = parsed.accessToken,
                            includeSettings = true,
                            preferCloudOnConflict = true
                        )
                        PendingDriveAction.RESTORE_SETTINGS_ONLY -> executeRestoreSettingsOnlyWithToken(parsed.accessToken)
                    }
                }
            }
            DriveAuthStepResult.Cancelled -> {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null
                    )
                }
            }
            is DriveAuthStepResult.Error -> {
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        isSyncing = false,
                        isRestoring = false,
                        statusMessage = null,
                        errorMessage = parsed.message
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
                        errorMessage = "Additional Google Drive permission was required."
                    )
                }
            }
        }
    }

    fun signOut() {
        autoSyncDebounceJob?.cancel()
        autoSyncDebounceJob = null
        pendingAction = null
        clearTokenInMemory()

        scope.launch {
            _uiState.update { it.copy(isSyncing = true, statusMessage = "Disconnecting Google Drive…", errorMessage = null) }
            withContext(Dispatchers.IO) {
                localRepository.clearDriveSessionMetadata()
                GoogleAuthHelper.disconnect(appContext)
            }
            _uiState.update {
                it.copy(
                    isSignedIn = false,
                    user = null,
                    isSigningIn = false,
                    isSyncing = false,
                    isRestoring = false,
                    cloudDesignCount = 0,
                    cloudFavoriteCount = 0,
                    hasCloudSettings = false,
                    lastSyncedDevice = "",
                    backupFileId = null,
                    backupFileSizeBytes = 0L,
                    pendingConsentIntentSender = null,
                    statusMessage = "Disconnected · Local designs kept on device",
                    errorMessage = null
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
        if (!_uiState.value.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to back up")
            return
        }
        if (_uiState.value.isSyncing || _uiState.value.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isSyncing = true,
                    statusMessage = "Updating your single Google Drive backup…",
                    errorMessage = null
                )
            }
            val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.BACKUP_NOW) ?: return@launch
            executeBackupWithToken(token, silent = false)
        }
    }

    fun restoreAndMergeFromCloud(
        includeSettings: Boolean = true,
        preferCloudOnConflict: Boolean = true
    ) {
        if (!_uiState.value.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to restore")
            return
        }
        if (_uiState.value.isSyncing || _uiState.value.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRestoring = true,
                    statusMessage = "Downloading backup from your Google Drive…",
                    errorMessage = null
                )
            }
            val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_ALL) ?: return@launch
            executeRestoreWithToken(token, includeSettings, preferCloudOnConflict)
        }
    }

    fun restoreSettingsOnlyFromCloud() {
        if (!_uiState.value.isSignedIn) {
            onEmitMessage("Connect your Google Drive first to restore settings")
            return
        }
        if (_uiState.value.isSyncing || _uiState.value.isRestoring) return

        scope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    isRestoring = true,
                    statusMessage = "Reading settings from your Google Drive…",
                    errorMessage = null
                )
            }
            val token = obtainAccessTokenOrRequestConsent(PendingDriveAction.RESTORE_SETTINGS_ONLY) ?: return@launch
            executeRestoreSettingsOnlyWithToken(token)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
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
                val token = obtainSilentTokenOnly() ?: return@launch
                executeBackupWithToken(token, silent = true)
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    // ─── Internal Google Drive Workflows ─────────────────────────────────────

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
                user = user,
                isSigningIn = false,
                errorMessage = null
            )
        }

        // 1. Check if a single backup file already exists in this user's Google Drive and merge first
        val downloadRes = driveRepository.downloadSingleBackup(accessToken, updatedSession.backupFileId)
        downloadRes.onSuccess { readResult ->
            val remoteDoc = readResult.document
            if (remoteDoc != null) {
                if (remoteDoc.designs.isNotEmpty()) {
                    mergeCloudDesignsIntoLocal(remoteDoc.designs, preferCloudOnConflict = false)
                }
                if (remoteDoc.settings != null && _uiState.value.autoSyncEnabled) {
                    applyRemoteSettingsLocally(remoteDoc.settings)
                }
            }

            // 2. Write the merged single canonical backup file back to their own Google Drive
            val knownId = readResult.fileMeta?.id ?: updatedSession.backupFileId
            executeBackupWithToken(
                accessToken = accessToken,
                silent = false,
                overrideKnownFileId = knownId,
                connectedUserBanner = user.email.ifBlank { user.displayName }
            )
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

    private suspend fun refreshProfileAndSnapshotSilently(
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
            if (_uiState.value.autoSyncEnabled && doc.designs.isNotEmpty()) {
                mergeCloudDesignsIntoLocal(doc.designs, preferCloudOnConflict = false)
            }
            _uiState.update { current ->
                current.copy(
                    isSignedIn = true,
                    user = fetchedUser ?: current.user,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { it.isFavorite },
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

    private suspend fun executeBackupWithToken(
        accessToken: String,
        silent: Boolean,
        overrideKnownFileId: String? = null,
        connectedUserBanner: String? = null,
        allowRetryOnUnauthorized: Boolean = true
    ): Unit = withContext(Dispatchers.IO) {
        val allLocal = localRepository.ensureAllDesignsHaveCloudSyncIds()
        val currentSettings = localRepository.settings.first()
        val nowMs = System.currentTimeMillis()
        val currentState = _uiState.value
        val deviceName = driveRepository.currentDeviceName()

        val document = DriveBackupDocument(
            schemaVersion = DriveBackupDocument.CURRENT_SCHEMA_VERSION,
            updatedAtMs = nowMs,
            deviceName = deviceName,
            accountEmail = currentState.user?.email.orEmpty(),
            accountName = currentState.user?.displayName.orEmpty(),
            autoSyncEnabled = currentState.autoSyncEnabled,
            settingsUpdatedAtMs = nowMs,
            settings = currentSettings,
            designs = allLocal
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
                    accountEmail = currentState.user?.email?.ifBlank { prevMeta.accountEmail } ?: prevMeta.accountEmail,
                    accountName = currentState.user?.displayName?.ifBlank { prevMeta.accountName } ?: prevMeta.accountName,
                    accountPhotoUrl = currentState.user?.photoUrl ?: prevMeta.accountPhotoUrl,
                    backupFileId = writeResult.fileMeta.id,
                    backupFileName = writeResult.fileMeta.name,
                    backupFileSizeBytes = writeResult.fileMeta.sizeBytes
                )
            )

            val designLabel = "${writeResult.uploadedDesignCount} design${if (writeResult.uploadedDesignCount == 1) "" else "s"}"
            val statusMsg = if (!connectedUserBanner.isNullOrBlank()) {
                "Connected to $connectedUserBanner · Saved $designLabel to your Drive"
            } else {
                "Saved $designLabel & settings to your single Drive backup"
            }
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    cloudDesignCount = writeResult.uploadedDesignCount,
                    cloudFavoriteCount = writeResult.uploadedFavoriteCount,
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
                    executeBackupWithToken(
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

    private suspend fun executeRestoreWithToken(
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

            val plan = mergeCloudDesignsIntoLocal(
                cloudDesigns = doc.designs,
                preferCloudOnConflict = preferCloudOnConflict
            )
            var appliedSettings = false
            if (includeSettings && doc.settings != null) {
                applyRemoteSettingsLocally(doc.settings)
                appliedSettings = true
            }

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

            val parts = buildList {
                if (plan.addedCount > 0) add("${plan.addedCount} added")
                if (plan.updatedCount > 0) add("${plan.updatedCount} updated")
                if (appliedSettings) add("settings restored")
            }
            val summaryMsg = if (parts.isEmpty()) {
                "Already up to date (${doc.designs.size} design${if (doc.designs.size == 1) "" else "s"} in Drive)"
            } else {
                "Restored from your Google Drive: ${parts.joinToString(" · ")}"
            }
            _uiState.update {
                it.copy(
                    isRestoring = false,
                    cloudDesignCount = doc.designs.size,
                    cloudFavoriteCount = doc.designs.count { d -> d.isFavorite },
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
                    executeRestoreWithToken(refreshed, includeSettings, preferCloudOnConflict, allowRetryOnUnauthorized = false)
                    return@withContext
                }
            }
            val friendly = userFriendlyCloudErrorMessage(err)
            _uiState.update { it.copy(isRestoring = false, statusMessage = null, errorMessage = friendly) }
            onEmitMessage(friendly)
        }
    }

    private suspend fun executeRestoreSettingsOnlyWithToken(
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
                    executeRestoreSettingsOnlyWithToken(refreshed, allowRetryOnUnauthorized = false)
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

    private suspend fun mergeCloudDesignsIntoLocal(
        cloudDesigns: List<KolamDesign>,
        preferCloudOnConflict: Boolean
    ) = withContext(Dispatchers.IO) {
        applyingRemoteDesigns.set(true)
        try {
            val local = localRepository.ensureAllDesignsHaveCloudSyncIds()
            val plan = CloudSyncMerger.planMerge(
                localDesigns = local,
                cloudDesigns = cloudDesigns,
                preferCloudOnConflict = preferCloudOnConflict
            )
            for (design in plan.designsToUpsertLocally) {
                localRepository.upsertRestoredDesign(design)
            }
            plan
        } finally {
            applyingRemoteDesigns.set(false)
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
