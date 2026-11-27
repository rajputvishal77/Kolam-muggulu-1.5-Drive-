package com.example.data.cloud

import android.content.Context
import android.content.Intent
import android.content.IntentSender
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

sealed interface DriveAuthStepResult {
    data class Authorized(val accessToken: String) : DriveAuthStepResult
    data class NeedsConsent(val intentSender: IntentSender) : DriveAuthStepResult
    data object Cancelled : DriveAuthStepResult
    data class Error(val message: String) : DriveAuthStepResult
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
            val authResult = Identity.getAuthorizationClient(context)
                .authorize(buildAuthorizationRequest())
                .await()

            if (authResult.hasResolution()) {
                val pendingIntent = authResult.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthStepResult.NeedsConsent(pendingIntent.intentSender)
                } else {
                    DriveAuthStepResult.Error("Google Drive permission dialog could not be opened.")
                }
            } else {
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    DriveAuthStepResult.Authorized(token)
                } else {
                    DriveAuthStepResult.Error("Google Drive did not return an access token. Use 'Save Backup in Google Drive' above instead.")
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
                "Direct Google Drive OAuth isn't available on this build. Use 'Save Backup in Google Drive' above to pick your Drive directly."
            )
        }
    }

    fun parseAuthorizationResult(context: Context, data: Intent?): DriveAuthStepResult {
        if (data == null) return DriveAuthStepResult.Cancelled
        return try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthStepResult.Authorized(token)
            } else {
                DriveAuthStepResult.Error("Google Drive authorization finished without an access token.")
            }
        } catch (e: ApiException) {
            Log.w(TAG, "Drive consent parse ApiException status=${e.statusCode}")
            mapApiException(e)
        } catch (e: Exception) {
            Log.w(TAG, "Drive consent parse error: ${e.javaClass.simpleName}")
            DriveAuthStepResult.Error("Could not finish Google Drive authorization. Try 'Save Backup in Google Drive' above.")
        }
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
                "No internet connection. Connect online to authorize Google Drive."
            )
            CommonStatusCodes.SIGN_IN_REQUIRED -> DriveAuthStepResult.Error(
                "No Google account is signed in on this device. Sign into Google Drive on your phone or use 'Save Backup in Google Drive' above."
            )
            CommonStatusCodes.DEVELOPER_ERROR -> DriveAuthStepResult.Error(
                "Direct Drive OAuth requires this APK's SHA-1 to be registered in Google Cloud (code 10). Use 'Save Backup in Google Drive' above — it works immediately with your Google Drive app."
            )
            else -> DriveAuthStepResult.Error(
                "Direct Drive OAuth failed (code ${e.statusCode}). Use 'Save Backup in Google Drive' above to save directly to your own Google Drive."
            )
        }
    }
}
