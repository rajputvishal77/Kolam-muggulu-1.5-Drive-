package com.example.ui.sheets

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudBackupRepository
import com.example.data.cloud.CloudSyncUiState
import com.example.data.cloud.DriveConnectionMode
import com.example.data.cloud.GoogleAuthHelper
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.segmentedVerticalShape
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CloudBackupSubPageContent(
    cloudState: CloudSyncUiState,
    localDesignCount: Int,
    localFavoriteCount: Int,
    localPhotoCount: Int = 0,
    onCreateLinkedDriveFile: (Uri) -> Unit,
    onLinkExistingDriveFile: (Uri) -> Unit,
    onSignInWithGoogle: (Activity) -> Unit,
    onConsumePendingConsent: () -> Unit,
    onDriveConsentResult: (Activity?, Int, Intent?) -> Unit,
    onSignOut: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreAndMerge: () -> Unit,
    onRestoreSettingsOnly: () -> Unit,
    onDismissError: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    // 1. Direct Android Google Drive picker: create single backup file in user's own Google Drive
    val createDriveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onCreateLinkedDriveFile(uri)
        }
    }

    // 2. Direct Android Google Drive picker: link existing single backup file from user's Drive
    val openDriveFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onLinkExistingDriveFile(uri)
        }
    }

    // 3. Google Play Services AuthorizationClient consent launcher (OAuth mode)
    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onDriveConsentResult(activity, result.resultCode, result.data)
    }

    LaunchedEffect(cloudState.pendingConsentIntentSender) {
        val intentSender = cloudState.pendingConsentIntentSender ?: return@LaunchedEffect
        val launched = runCatching {
            consentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
        onConsumePendingConsent()
        if (launched.isFailure) {
            onDriveConsentResult(activity, Activity.RESULT_CANCELED, null)
        }
    }

    val isBusy = cloudState.isSigningIn || cloudState.isSyncing || cloudState.isRestoring

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_backup_subpage")
    ) {
        // 1. Personal Google Drive Hero Card
        Surface(
            color = if (cloudState.isSignedIn) {
                scheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                scheme.surfaceContainer
            },
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (cloudState.isSignedIn) {
                    scheme.primary.copy(alpha = 0.28f)
                } else {
                    scheme.outlineVariant.copy(alpha = 0.55f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cloud_account_hero_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(18.dp)
            ) {
                if (cloudState.isSignedIn && cloudState.user != null) {
                    val user = cloudState.user
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val initials = remember(user.displayName, user.email) {
                            buildInitials(user.displayName.ifBlank { user.email })
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(scheme.primary)
                        ) {
                            if (cloudState.connectionMode == DriveConnectionMode.LINKED_FILE) {
                                Icon(
                                    imageVector = Icons.Rounded.AddToDrive,
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            } else {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = scheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = user.displayName,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (user.email.isNotBlank()) {
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Surface(
                                    color = scheme.primary.copy(alpha = 0.14f),
                                    shape = CircleShape
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddToDrive,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (cloudState.connectionMode == DriveConnectionMode.LINKED_FILE) {
                                                "Linked Drive File"
                                            } else {
                                                "Your Google Drive"
                                            },
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            color = scheme.primary
                                        )
                                    }
                                }
                                if (cloudState.lastSyncedAtMs > 0L) {
                                    Text(
                                        text = formatSyncTime(cloudState.lastSyncedAtMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Single backup file pill badge
                    Surface(
                        color = scheme.surfaceContainerLowest.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cloud_single_file_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cloudState.backupFileName,
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sizeLabel = formatBackupSize(cloudState.backupFileSizeBytes)
                                Text(
                                    text = if (sizeLabel != null) {
                                        "Single backup file in your Drive · $sizeLabel"
                                    } else {
                                        "Single backup file stored only in your own Google Drive"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (cloudState.lastSyncedDevice.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Last updated from ${cloudState.lastSyncedDevice}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OrionPolygonBadge(
                            icon = Icons.Rounded.AddToDrive,
                            polygon = MaterialShapes.Cookie9Sided,
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                            size = 52.dp,
                            iconSize = 26.dp
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Personal Google Drive Backup",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Save all Kolam designs, extracted photos, 3D scans, dot grids, and settings in one single Drive file (${CloudBackupRepository.DRIVE_BACKUP_FILE_NAME}). On a second phone, tap 'Link Existing Drive Backup' and pick that same file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Primary: Direct Google Drive file picker (works on every Android device immediately)
                    Button(
                        onClick = {
                            createDriveFileLauncher.launch(CloudBackupRepository.DRIVE_BACKUP_FILE_NAME)
                        },
                        enabled = !isBusy,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .m3SpringPress()
                            .testTag("cloud_create_drive_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddToDrive,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save Backup in Google Drive",
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }

                    // Secondary: Link an existing backup file already in Google Drive (e.g. from another phone)
                    FilledTonalButton(
                        onClick = {
                            openDriveFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        enabled = !isBusy,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .testTag("cloud_open_drive_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Link Existing Drive Backup",
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }

                    // Optional: Direct OAuth sign-in when Android OAuth SHA-1 is registered
                    OutlinedButton(
                        onClick = {
                            if (activity != null) {
                                onSignInWithGoogle(activity)
                            }
                        },
                        enabled = !isBusy && activity != null,
                        shapes = ButtonDefaults.shapes(),
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .testTag("cloud_sign_in_google_button")
                    ) {
                        if (cloudState.isSigningIn) {
                            LoadingIndicator(modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Authorizing Google Drive…",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Sign in with Google Drive API",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                    }
                }

                // Active M3E Wavy Progress Indicator while syncing / restoring
                AnimatedVisibility(visible = isBusy) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LinearWavyProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_sync_progress")
                        )
                        if (!cloudState.statusMessage.isNullOrBlank()) {
                            Text(
                                text = cloudState.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary
                            )
                        }
                    }
                }

                // Latest completed status pill
                AnimatedVisibility(visible = !isBusy && !cloudState.statusMessage.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceContainerLowest.copy(alpha = 0.85f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = if (cloudState.isSignedIn) Icons.Rounded.CheckCircle else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (cloudState.isSignedIn) scheme.primary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = cloudState.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Error banner (dismissible)
        AnimatedVisibility(visible = !cloudState.errorMessage.isNullOrBlank()) {
            Surface(
                color = scheme.errorContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloud_error_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Sync error",
                        tint = scheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = cloudState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismissError,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Dismiss",
                            color = scheme.onErrorContainer,
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }
                }
            }
        }

        // 2b. OAuth Setup Diagnostics & Instant Drive Backup Fallback Card
        AnimatedVisibility(visible = cloudState.showOAuthSetupHelp && !cloudState.isSignedIn) {
            val installedSha1 = remember(context) {
                GoogleAuthHelper.getInstalledSigningSha1(context)
            }
            var copiedSha1 by remember(installedSha1) { mutableStateOf(false) }

            Surface(
                color = scheme.secondaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloud_oauth_setup_help_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OrionPolygonBadge(
                            icon = Icons.Rounded.Key,
                            polygon = MaterialShapes.Square,
                            containerColor = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Why Drive API Sign-In Was Blocked",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Release APKs need their signing SHA-1 registered in Google Cloud OAuth, or you can back up immediately without OAuth.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    // Live APK Package Name & Signing SHA-1 pill with 1-tap Copy
                    Surface(
                        color = scheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Package: ${context.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "APK SHA-1: ${installedSha1 ?: "Unavailable"}",
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                fontFamily = FontFamily.Monospace,
                                color = scheme.onSurface
                            )
                            if (!installedSha1.isNullOrBlank()) {
                                FilledTonalButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(
                                            ClipData.newPlainText("Kolam Studio APK SHA-1", installedSha1)
                                        )
                                        copiedSha1 = true
                                        Toast.makeText(context, "APK SHA-1 copied", Toast.LENGTH_SHORT).show()
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("cloud_copy_sha1_button")
                                ) {
                                    Icon(
                                        imageVector = if (copiedSha1) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy APK SHA-1 fingerprint",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (copiedSha1) "SHA-1 Copied" else "Copy Installed APK SHA-1",
                                        style = MaterialTheme.typography.labelLargeEmphasized
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "1. Google Cloud Console → APIs & Services → Credentials → Create Android OAuth Client with the Package & SHA-1 above.\n2. Enable Google Drive API in Library.\n3. OAuth Consent Screen → Audience/Test Users → add your Gmail (or Publish app).",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            createDriveFileLauncher.launch(CloudBackupRepository.DRIVE_BACKUP_FILE_NAME)
                        },
                        enabled = !isBusy,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .testTag("cloud_oauth_fallback_drive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddToDrive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Use Instant Google Drive Backup",
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }
                }
            }
        }

        // 3. Device vs. Personal Google Drive Stats Comparison Cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SyncMetricCard(
                title = "On This Device",
                designCount = localDesignCount,
                photoCount = localPhotoCount,
                favoriteCount = localFavoriteCount,
                settingsLabel = "Saved locally",
                icon = Icons.Rounded.PhoneAndroid,
                accentColor = scheme.secondary,
                containerColor = scheme.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cloud_local_stats_card")
            )
            SyncMetricCard(
                title = "In Your Drive",
                designCount = if (cloudState.isSignedIn) cloudState.cloudDesignCount else 0,
                photoCount = if (cloudState.isSignedIn) cloudState.cloudPhotoCount else 0,
                favoriteCount = if (cloudState.isSignedIn) cloudState.cloudFavoriteCount else 0,
                settingsLabel = when {
                    !cloudState.isSignedIn -> "Not connected"
                    cloudState.hasCloudSettings -> "1 file · All backed up"
                    else -> "Ready to back up"
                },
                icon = if (cloudState.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                accentColor = if (cloudState.isSignedIn) scheme.primary else scheme.onSurfaceVariant,
                containerColor = if (cloudState.isSignedIn) {
                    scheme.primaryContainer.copy(alpha = 0.3f)
                } else {
                    scheme.surfaceContainer
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("cloud_remote_stats_card")
            )
        }

        // 4. Connected Sync Actions
        if (cloudState.isSignedIn) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CloudSegmentedToggleCard(
                    icon = Icons.Rounded.CloudSync,
                    title = "Auto-Sync to Your Drive",
                    subtitle = "Automatically update your single Drive backup file when designs, photos, 3D scans, or settings change",
                    checked = cloudState.autoSyncEnabled,
                    onCheckedChange = onToggleAutoSync,
                    shape = segmentedVerticalShape(0, 2),
                    testTag = "cloud_auto_sync_toggle"
                )
                CloudSegmentedActionCard(
                    icon = Icons.Rounded.Tune,
                    title = "Restore Settings Only",
                    subtitle = "Apply theme, splatter, dot & AR settings from your Google Drive without modifying local designs",
                    buttonLabel = "Settings",
                    enabled = !isBusy,
                    onClick = onRestoreSettingsOnly,
                    shape = segmentedVerticalShape(1, 2),
                    testTag = "cloud_restore_settings_button"
                )
            }

            // Primary Backup & Restore Action Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onBackupNow,
                    enabled = !isBusy,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .m3SpringPress()
                        .testTag("cloud_backup_now_button")
                ) {
                    if (cloudState.isSyncing) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Back Up Now",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = { showRestoreConfirm = true },
                    enabled = !isBusy,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .m3SpringPress()
                        .testTag("cloud_restore_merge_button")
                ) {
                    if (cloudState.isRestoring) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Restore & Merge",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Disconnect Drive button
            OutlinedButton(
                onClick = { showDisconnectConfirm = true },
                enabled = !isBusy,
                shapes = ButtonDefaults.shapes(),
                border = BorderStroke(1.dp, scheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .m3SpringPress()
                    .testTag("cloud_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Disconnect Google Drive",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = scheme.onSurfaceVariant
                )
            }
        } else {
            // Privacy & Single-File Personal Google Drive Highlights
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CloudFeatureNoteRow(
                    icon = Icons.Rounded.FolderShared,
                    title = "Only One File in Your Own Google Drive",
                    subtitle = "Choose Google Drive in the file picker to save and overwrite a single Kolam Studio Backup.json file — no duplicate files and no external database.",
                    shape = segmentedVerticalShape(0, 3)
                )
                CloudFeatureNoteRow(
                    icon = Icons.Rounded.Lock,
                    title = "Private & Zero Extra Permissions",
                    subtitle = "Kolam Muggulu only accesses the single backup file you select in your Google Drive, never any of your other files.",
                    shape = segmentedVerticalShape(1, 3)
                )
                CloudFeatureNoteRow(
                    icon = Icons.Rounded.SettingsBackupRestore,
                    title = "Restore Across Android Devices",
                    subtitle = "On another phone or tablet, tap Link Existing Drive Backup and select your Kolam Studio Backup.json from Google Drive.",
                    shape = segmentedVerticalShape(2, 3)
                )
            }
        }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = scheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            icon = {
                OrionPolygonBadge(
                    icon = Icons.Rounded.CloudDownload,
                    polygon = MaterialShapes.Cookie9Sided,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 46.dp,
                    iconSize = 24.dp
                )
            },
            title = {
                Text(
                    text = "Restore from Your Google Drive?",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            },
            text = {
                Text(
                    text = "Reads your single backup file (${cloudState.backupFileName}) from your Google Drive and safely restores all Kolam designs, taken & imported photos, 3D scans, dot grids, favorites, and app preferences without duplicates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        onRestoreAndMerge()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_restore_confirm_button")
                ) {
                    Text("Restore & Merge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDisconnectConfirm) {
        AlertDialog(
            onDismissRequest = { showDisconnectConfirm = false },
            containerColor = scheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            icon = {
                OrionPolygonBadge(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    polygon = MaterialShapes.Square,
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
            },
            title = {
                Text(
                    text = "Disconnect Google Drive?",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            },
            text = {
                Text(
                    text = "Your local Kolam designs stay saved on this device and your single backup file remains untouched in your Google Drive. You can reconnect anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisconnectConfirm = false
                        onSignOut()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sign_out_confirm_button")
                ) {
                    Text("Disconnect")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisconnectConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Keep Connected")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SyncMetricCard(
    title: String,
    designCount: Int,
    photoCount: Int,
    favoriteCount: Int,
    settingsLabel: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$designCount",
                style = MaterialTheme.typography.headlineSmallEmphasized,
                color = scheme.onSurface
            )
            Text(
                text = if (designCount == 1) "Saved design" else "Saved designs",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$photoCount photo${if (photoCount == 1) "" else "s"} & file${if (photoCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = scheme.tertiary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "$favoriteCount fav · $settingsLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudSegmentedToggleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shape: Shape,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudSegmentedActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    buttonLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onClick,
                enabled = enabled,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(testTag)
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelMediumEmphasized
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CloudFeatureNoteRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    shape: Shape
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainer,
        shape = shape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun buildInitials(source: String): String {
    val parts = source.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "GD"
    }
}

private fun formatSyncTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    return when {
        diffMs < 60_000L -> "Just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L}h ago"
        else -> DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(epochMs))
    }
}

private fun formatBackupSize(bytes: Long): String? {
    if (bytes <= 0L) return null
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${(bytes + 512L) / 1024L} KB"
        else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
