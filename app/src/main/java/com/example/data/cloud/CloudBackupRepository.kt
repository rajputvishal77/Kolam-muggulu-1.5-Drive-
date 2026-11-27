package com.example.data.cloud

import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Personal Google Drive REST API v3 backup repository (zero Firebase).
 *
 * Strictly enforces ONE canonical backup file (`Kolam Studio Backup.json`) inside the
 * signed-in user's own personal Google Drive. All updates overwrite that single file in-place,
 * and any accidental duplicates are automatically cleaned up.
 */
class CloudBackupRepository(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    companion object {
        const val DRIVE_BACKUP_FILE_NAME = "Kolam Studio Backup.json"
        const val APP_PROPERTY_KEY = "kolamStudioBackup"
        const val APP_PROPERTY_VALUE = "primary"

        private const val USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_FILES_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private val SAFE_DRIVE_FILE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{8,160}$")

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    // Serializes Drive reads/writes so concurrent auto-sync calls never create duplicate files.
    private val driveMutex = Mutex()

    fun currentDeviceName(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            model.isBlank() -> "Android Device"
            manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
        }
        return combined.take(120)
    }

    suspend fun fetchUserInfo(accessToken: String): Result<CloudSyncUser> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(USERINFO_URL)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val body = executeForString(request)
            val json = JSONObject(body)
            val sub = json.optString("sub", "").ifBlank { json.optString("email", "google_user") }
            val email = json.optString("email", "").trim()
            val name = json.optString("name", "").trim()
                .ifBlank { email.substringBefore("@").ifBlank { "Google Drive User" } }
            val picture = json.optString("picture", "").trim().takeIf {
                it.startsWith("https://")
            }

            Result.success(
                CloudSyncUser(
                    uid = sub,
                    displayName = name,
                    email = email,
                    photoUrl = picture
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Lists matching Kolam Studio backup files in the user's own Google Drive and resolves
     * strictly ONE canonical file (plus any duplicate IDs to clean up).
     */
    suspend fun findCanonicalBackupFile(accessToken: String): Result<CanonicalDriveSelection> =
        withContext(Dispatchers.IO) {
            try {
                val selection = findCanonicalBackupFileLocked(accessToken)
                Result.success(selection)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Saves the complete Kolam backup snapshot into strictly ONE file in the user's own Google Drive.
     * Updates the existing canonical file in-place (PATCH) or creates it once (POST), and removes
     * any extra duplicate copies so only one backup file ever lives in Drive.
     */
    suspend fun saveSingleBackup(
        accessToken: String,
        knownFileId: String?,
        document: DriveBackupDocument
    ): Result<DriveBackupWriteResult> = withContext(Dispatchers.IO) {
        driveMutex.withLock {
            try {
                val jsonBytes = DriveBackupCodec.encode(document).toByteArray(Charsets.UTF_8)
                val selection = findCanonicalBackupFileLocked(accessToken)
                val targetFileId = selection.primary?.id
                    ?: knownFileId?.takeIf { SAFE_DRIVE_FILE_ID_REGEX.matches(it) }

                val writtenMeta = try {
                    if (targetFileId != null) {
                        uploadMultipartBackup(
                            accessToken = accessToken,
                            existingFileId = targetFileId,
                            jsonBytes = jsonBytes
                        )
                    } else {
                        uploadMultipartBackup(
                            accessToken = accessToken,
                            existingFileId = null,
                            jsonBytes = jsonBytes
                        )
                    }
                } catch (e: DriveApiException) {
                    if (e.statusCode == 404 && targetFileId != null) {
                        // Cached file was manually deleted in Drive; recreate the single canonical file once.
                        uploadMultipartBackup(
                            accessToken = accessToken,
                            existingFileId = null,
                            jsonBytes = jsonBytes
                        )
                    } else {
                        throw e
                    }
                }

                // Enforce strictly one backup file in the user's Google Drive by removing any extra duplicates.
                var removedDuplicates = 0
                for (dupId in selection.duplicateIdsToDelete) {
                    if (dupId != writtenMeta.id && SAFE_DRIVE_FILE_ID_REGEX.matches(dupId)) {
                        if (deleteDriveFileQuietly(accessToken, dupId)) {
                            removedDuplicates++
                        }
                    }
                }

                Result.success(
                    DriveBackupWriteResult(
                        fileMeta = writtenMeta,
                        uploadedDesignCount = document.designs.size,
                        uploadedFavoriteCount = document.designs.count { it.isFavorite },
                        completedAtMs = document.updatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        removedDuplicateCount = removedDuplicates
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Downloads the user's single canonical backup file from their own Google Drive.
     * Returns `DriveBackupReadResult(null, null)` if the user has not backed up yet.
     */
    suspend fun downloadSingleBackup(
        accessToken: String,
        knownFileId: String?
    ): Result<DriveBackupReadResult> = withContext(Dispatchers.IO) {
        driveMutex.withLock {
            try {
                val selection = findCanonicalBackupFileLocked(accessToken)
                val primaryMeta = selection.primary ?: knownFileId
                    ?.takeIf { SAFE_DRIVE_FILE_ID_REGEX.matches(it) }
                    ?.let { fetchFileMetaById(accessToken, it) }

                if (primaryMeta == null) {
                    return@withLock Result.success(DriveBackupReadResult(fileMeta = null, document = null))
                }

                val mediaUrl = "$DRIVE_FILES_URL/${primaryMeta.id}".toHttpUrl()
                    .newBuilder()
                    .addQueryParameter("alt", "media")
                    .build()

                val request = Request.Builder()
                    .url(mediaUrl)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()

                val rawJson = executeForString(request)
                val decoded = DriveBackupCodec.decode(rawJson)
                Result.success(DriveBackupReadResult(fileMeta = primaryMeta, document = decoded))
            } catch (e: CancellationException) {
                throw e
            } catch (e: DriveApiException) {
                if (e.statusCode == 404) {
                    Result.success(DriveBackupReadResult(fileMeta = null, document = null))
                } else {
                    Result.failure(e)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun findCanonicalBackupFileLocked(accessToken: String): CanonicalDriveSelection {
        val query = "(appProperties has { key='$APP_PROPERTY_KEY' and value='$APP_PROPERTY_VALUE' } " +
            "or name = '$DRIVE_BACKUP_FILE_NAME') and trashed = false"

        val url = DRIVE_FILES_URL.toHttpUrl()
            .newBuilder()
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("q", query)
            .addQueryParameter("fields", "files(id,name,modifiedTime,size,appProperties)")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", "10")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        val body = executeForString(request)
        val root = JSONObject(body)
        val filesArr = root.optJSONArray("files")
        val metas = buildList {
            if (filesArr != null) {
                for (i in 0 until filesArr.length()) {
                    val f = filesArr.optJSONObject(i) ?: continue
                    val id = f.optString("id", "")
                    if (id.isBlank()) continue
                    val appProps = f.optJSONObject("appProperties")
                    val tagged = appProps?.optString(APP_PROPERTY_KEY) == APP_PROPERTY_VALUE
                    add(
                        DriveBackupFileMeta(
                            id = id,
                            name = f.optString("name", DRIVE_BACKUP_FILE_NAME),
                            modifiedTimeIso = f.optString("modifiedTime", ""),
                            sizeBytes = f.optString("size", "0").toLongOrNull() ?: 0L,
                            isPrimaryTagged = tagged
                        )
                    )
                }
            }
        }
        return CloudSyncMerger.selectCanonicalDriveFile(metas)
    }

    private fun fetchFileMetaById(accessToken: String, fileId: String): DriveBackupFileMeta? {
        if (!SAFE_DRIVE_FILE_ID_REGEX.matches(fileId)) return null
        val url = "$DRIVE_FILES_URL/$fileId".toHttpUrl()
            .newBuilder()
            .addQueryParameter("fields", "id,name,modifiedTime,size,trashed,appProperties")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        return try {
            val f = JSONObject(executeForString(request))
            if (f.optBoolean("trashed", false)) return null
            val appProps = f.optJSONObject("appProperties")
            DriveBackupFileMeta(
                id = f.optString("id", fileId),
                name = f.optString("name", DRIVE_BACKUP_FILE_NAME),
                modifiedTimeIso = f.optString("modifiedTime", ""),
                sizeBytes = f.optString("size", "0").toLongOrNull() ?: 0L,
                isPrimaryTagged = appProps?.optString(APP_PROPERTY_KEY) == APP_PROPERTY_VALUE
            )
        } catch (e: DriveApiException) {
            if (e.statusCode == 404) null else throw e
        }
    }

    private fun uploadMultipartBackup(
        accessToken: String,
        existingFileId: String?,
        jsonBytes: ByteArray
    ): DriveBackupFileMeta {
        val boundary = "kolam_drive_boundary_${UUID.randomUUID().toString().replace("-", "")}"
        val metadataJson = JSONObject().apply {
            put("name", DRIVE_BACKUP_FILE_NAME)
            put("mimeType", "application/json")
            put("description", "Kolam Muggulu personal single-file cloud backup")
            put(
                "appProperties",
                JSONObject()
                    .put(APP_PROPERTY_KEY, APP_PROPERTY_VALUE)
                    .put("schemaVersion", DriveBackupDocument.CURRENT_SCHEMA_VERSION.toString())
            )
        }.toString()

        val multipartPayload = buildString {
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(metadataJson).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
            append(String(jsonBytes, Charsets.UTF_8)).append("\r\n")
            append("--").append(boundary).append("--\r\n")
        }

        val mediaType = "multipart/related; boundary=$boundary".toMediaType()
        val requestBody = multipartPayload.toRequestBody(mediaType)

        val baseUrl = if (existingFileId != null) {
            "$DRIVE_UPLOAD_FILES_URL/$existingFileId"
        } else {
            DRIVE_UPLOAD_FILES_URL
        }
        val url = baseUrl.toHttpUrl()
            .newBuilder()
            .addQueryParameter("uploadType", "multipart")
            .addQueryParameter("fields", "id,name,modifiedTime,size,appProperties")
            .build()

        val requestBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")

        val request = if (existingFileId != null) {
            requestBuilder.patch(requestBody).build()
        } else {
            requestBuilder.post(requestBody).build()
        }

        val responseJson = JSONObject(executeForString(request))
        val returnedId = responseJson.optString("id", existingFileId.orEmpty())
        val sizeBytes = responseJson.optString("size", "").toLongOrNull() ?: jsonBytes.size.toLong()
        return DriveBackupFileMeta(
            id = returnedId,
            name = responseJson.optString("name", DRIVE_BACKUP_FILE_NAME),
            modifiedTimeIso = responseJson.optString("modifiedTime", ""),
            sizeBytes = sizeBytes,
            isPrimaryTagged = true
        )
    }

    private fun deleteDriveFileQuietly(accessToken: String, fileId: String): Boolean {
        return try {
            val request = Request.Builder()
                .url("$DRIVE_FILES_URL/$fileId")
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            httpClient.newCall(request).execute().use { resp ->
                resp.isSuccessful || resp.code == 404
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun executeForString(request: Request): String {
        httpClient.newCall(request).execute().use { response ->
            val responseBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsedMsg = runCatching {
                    JSONObject(responseBody)
                        .optJSONObject("error")
                        ?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                }.getOrNull()
                throw DriveApiException(
                    statusCode = response.code,
                    message = parsedMsg ?: "Google Drive request failed (HTTP ${response.code})."
                )
            }
            if (responseBody.isBlank()) {
                throw IOException("Empty response from Google Drive.")
            }
            return responseBody
        }
    }
}
