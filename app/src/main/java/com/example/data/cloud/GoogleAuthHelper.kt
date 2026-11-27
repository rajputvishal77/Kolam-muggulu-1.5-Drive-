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
 * Requests least-privilege `drive.file` access so Kolam Muggulu can only read and update
 * the single backup file it creates in the signed-in user's own Google Drive.
 */
object GoogleAuthHelper {

    private const val TAG = "GoogleDriveAuth"

    const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
    private const val SCOPE_OPENID = "openid"
    private const val SCOPE_EMAIL = "email"
    private const val SCOPE_PROFILE = "profile"

    private val requestedScopes: List<Scope> = listOf(
        Scope(SCOPE_DRIVE_FILE),
        Scope(SCOPE_OPENID),
        Scope(SCOPE_EMAIL),
        Scope(SCOPE_PROFILE)
    )

    private fun buildAuthorizationRequest(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

    /**
     * Requests an OAuth 2.0 access token for the user's own Google Drive.
     * - If the user already granted permission previously, returns [DriveAuthStepResult.Authorized]
     *   immediately without showing UI.
     * - Otherwise returns [DriveAuthStepResult.NeedsConsent] with the [IntentSender] to launch.
     */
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
                    DriveAuthStepResult.Error("Google Drive did not return an access token. Please try again.")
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
                "Could not connect to Google Drive. Make sure Google Play services is available and try again."
            )
        }
    }

    /**
     * Parses the activity result returned by the Google Drive OAuth consent dialog.
     */
    fun parseAuthorizationResult(context: Context, data: Intent?): DriveAuthStepResult {
        if (data == null) return DriveAuthStepResult.Cancelled
        return try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                DriveAuthStepResult.Authorized(token)
            } else {
                DriveAuthStepResult.Error("Google Drive authorization completed without an access token.")
            }
        } catch (e: ApiException) {
            Log.w(TAG, "Drive consent parse ApiException status=${e.statusCode}")
            mapApiException(e)
        } catch (e: Exception) {
            Log.w(TAG, "Drive consent parse error: ${e.javaClass.simpleName}")
            DriveAuthStepResult.Error("Could not finish Google Drive authorization. Please try again.")
        }
    }

    /**
     * Clears cached account selection so reconnecting lets the user pick any Google account.
     */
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
                "Add a Google account on this device to back up to your Google Drive."
            )
            CommonStatusCodes.DEVELOPER_ERROR -> DriveAuthStepResult.Error(
                "Google Drive OAuth configuration is not recognized for this build."
            )
            else -> DriveAuthStepResult.Error(
                "Google Drive sign-in could not complete (code ${e.statusCode}). Please try again."
            )
        }
    }
}
