package com.example.data.cloud

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

sealed interface DriveAuthStepResult {
    data class Authorized(val accessToken: String) : DriveAuthStepResult
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthStepResult
    data object Cancelled : DriveAuthStepResult
    data class Error(val message: String, val isOAuthConfigIssue: Boolean = false) : DriveAuthStepResult
}

/**
 * Pure Google Drive OAuth helper using Play Services AuthorizationClient (no Firebase).
 * Requests strictly the single least-privilege `drive.file` scope — account name and email
 * are fetched via Drive API `/drive/v3/about` using that same token.
 */
object GoogleAuthHelper {

    private const val TAG = "GoogleDriveAuth"

    const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"

    private val requestedScopes: List<Scope> = listOf(
        Scope(SCOPE_DRIVE_FILE)
    )

    private fun buildAuthorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

    suspend fun authorizeDrive(context: Context): DriveAuthStepResult {
        return try {
            val client = if (context is Activity) {
                Identity.getAuthorizationClient(context)
            } else {
                Identity.getAuthorizationClient(context)
            }
            val authResult = client
                .authorize(buildAuthorizationRequest())
                .await()

            if (authResult.hasResolution()) {
                val pendingIntent = authResult.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthStepResult.NeedsConsent(pendingIntent.intentSender)
                } else {
                    DriveAuthStepResult.Error(
                        "Google Drive permission dialog could not be opened.",
                        isOAuthConfigIssue = true
                    )
                }
            } else {
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthStepResult.Authorized(token)
                } else {
                    DriveAuthStepResult.Error(
                        "Google Drive did not return an access token. Use 'Save Backup in Google Drive' above instead.",
                        isOAuthConfigIssue = true
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            Log.w(TAG, "Drive authorization ApiException status=${e.statusCode}")
            mapApiException(e)
        } catch (e: Exception) {
            Log.w(TAG, "Drive authorization error: ${e.javaClass.simpleName}")
            DriveAuthStepResult.Error(
                "Direct Google Drive OAuth isn't available on this build. Use 'Save Backup in Google Drive' above to pick your Drive directly.",
                isOAuthConfigIssue = true
            )
        }
    }

    fun parseAuthorizationResult(context: Context, resultCode: Int, data: Intent?): DriveAuthStepResult {
        if (data != null) {
            try {
                val client = if (context is Activity) {
                    Identity.getAuthorizationClient(context)
                } else {
                    Identity.getAuthorizationClient(context)
                }
                val authResult = client.getAuthorizationResultFromIntent(data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    return DriveAuthStepResult.Authorized(token)
                }
                if (resultCode == Activity.RESULT_OK) {
                    return DriveAuthStepResult.Error(
                        "Google Drive finished without returning an access token. Verify this APK's SHA-1 and Drive API setup, or use 'Save Backup in Google Drive' above.",
                        isOAuthConfigIssue = true
                    )
                }
            } catch (e: ApiException) {
                Log.w(TAG, "Drive consent parse ApiException status=${e.statusCode}")
                return mapApiException(e)
            } catch (e: Exception) {
                Log.w(TAG, "Drive consent parse error: ${e.javaClass.simpleName}")
                if (resultCode == Activity.RESULT_OK) {
                    return DriveAuthStepResult.Error(
                        "Could not finish Google Drive authorization. Check SHA-1 / OAuth setup below or use 'Save Backup in Google Drive' above.",
                        isOAuthConfigIssue = true
                    )
                }
            }
        }
        return if (resultCode == Activity.RESULT_OK) {
            DriveAuthStepResult.Error(
                "Google Drive returned an empty sign-in result. Check SHA-1 / OAuth setup below or use 'Save Backup in Google Drive' above.",
                isOAuthConfigIssue = true
            )
        } else {
            DriveAuthStepResult.Cancelled
        }
    }

    /**
     * Reads the currently installed APK's signing certificate SHA-1 fingerprint (uppercase,
     * colon-separated) so users installing a Release/GitHub APK can register it in Google Cloud.
     */
    fun getInstalledSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = pkgInfo.signingInfo ?: return@runCatching null
                val sigs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return@runCatching null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { b -> String.format("%02X", b.toInt() and 0xFF) }
        }.getOrNull()
    }

    suspend fun disconnect(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { e ->
                Log.w(TAG, "Clear credential state skipped: ${e.javaClass.simpleName}")
            }
        }
    }

    private fun mapApiException(e: ApiException): DriveAuthStepResult {
        return when (e.statusCode) {
            CommonStatusCodes.CANCELED -> DriveAuthStepResult.Cancelled
            CommonStatusCodes.NETWORK_ERROR -> DriveAuthStepResult.Error(
                "No internet connection. Connect online to authorize Google Drive.",
                isOAuthConfigIssue = false
            )
            CommonStatusCodes.SIGN_IN_REQUIRED -> DriveAuthStepResult.Error(
                "No Google account is signed in on this device. Sign into Google Drive on your phone or use 'Save Backup in Google Drive' above.",
                isOAuthConfigIssue = false
            )
            CommonStatusCodes.DEVELOPER_ERROR,
            12500, // GoogleSignInStatusCodes.SIGN_IN_FAILED
            28444 -> DriveAuthStepResult.Error( // Play Services OAuth client / SHA-1 mismatch
                "Google rejected Drive API sign-in (code ${e.statusCode}). Register this APK's SHA-1 in Google Cloud Console & add your Gmail under OAuth Test Users, or use 'Save Backup in Google Drive' above.",
                isOAuthConfigIssue = true
            )
            CommonStatusCodes.INTERNAL_ERROR -> DriveAuthStepResult.Error(
                "Google Play Services returned an internal error (code 8) while signing in. Check your OAuth SHA-1 & Drive API setup below, or use 'Save Backup in Google Drive' above.",
                isOAuthConfigIssue = true
            )
            else -> DriveAuthStepResult.Error(
                "Google Drive API sign-in failed (code ${e.statusCode}). Check this APK's SHA-1 & OAuth setup below, or use 'Save Backup in Google Drive' above.",
                isOAuthConfigIssue = true
            )
        }
    }
}
