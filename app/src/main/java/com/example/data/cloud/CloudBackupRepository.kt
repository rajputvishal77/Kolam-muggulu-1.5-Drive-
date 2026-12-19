package com.example.data.cloud

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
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
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Personal Google Drive single-file backup repository (zero Firebase).
 *
 * Supports two real Google Drive paths using the exact same single JSON file format
 * (`Kolam Studio Backup.json`):
 * 1. **Linked Single Drive File (Android Storage Access Framework)**: Links directly to
 *    a single file inside the user's Google Drive app via Android's DocumentsProvider with
 *    persistable read/write permission. Works on every Android device immediately.
 * 2. **Google Drive REST API v3 (OAuth `drive.file`)**: Enforces strictly ONE canonical
 *    backup file in the signed-in user's Google Drive and cleans up duplicates.
 */
class CloudBackupRepository(
    private val httpClientOverride: OkHttpClient? = null
) {
    private val httpClient: OkHttpClient by lazy { httpClientOverride ?: defaultHttpClient() }

    companion object {
        const val DRIVE_BACKUP_FILE_NAME = "Kolam Studio Backup.json"
        const val APP_PROPERTY_KEY = "kolamStudioBackup"
        const val APP_PROPERTY_VALUE = "primary"

        private const val MAX_READ_BYTES = 80 * 1024 * 1024 // 80 MB safety cap for photo-inclusive backups
        private const val DRIVE_ABOUT_URL = "https://www.googleapis.com/drive/v3/about"
        private const val DRIVE_FILES_URL = "https://www.googleapis.com/drive/v3/files"
        private const val DRIVE_UPLOAD_FILES_URL = "https://www.googleapis.com/upload/drive/v3/files"
        private val SAFE_DRIVE_FILE_ID_REGEX = Regex("^[a-zA-Z0-9_-]{8,160}$")

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    // Serializes Drive reads/writes so concurrent auto-sync calls never corrupt or duplicate files.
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

    // ─── Linked Single File in Google Drive (Android SAF DocumentsProvider) ──

    fun queryLinkedFileDisplayInfo(context: Context, uri: Uri): Pair<String, Long> {
        var displayName = DRIVE_BACKUP_FILE_NAME
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        val candidate = cursor.getString(nameIdx)?.trim()
                        if (!candidate.isNullOrBlank()) displayName = candidate.take(120)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }
        return displayName to sizeBytes
    }

    suspend fun writeLinkedBackupFile(
        context: Context,
        uri: Uri,
        document: DriveBackupDocument
    ): Result<DriveBackupWriteResult> = withContext(Dispatchers.IO) {
        driveMutex.withLock {
            try {
                val jsonBytes = DriveBackupCodec.encode(document).toByteArray(Charsets.UTF_8)
                val outStream = runCatching { context.contentResolver.openOutputStream(uri, "rwt") }.getOrNull()
                    ?: runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                    ?: context.contentResolver.openOutputStream(uri, "w")
                    ?: throw IOException("Could not open your Google Drive backup file for writing. Re-link the file to continue.")

                outStream.use { stream ->
                    stream.write(jsonBytes)
                    stream.flush()
                }

                val (displayName, queriedSize) = queryLinkedFileDisplayInfo(context, uri)
                val finalSize = queriedSize.takeIf { it > 0L } ?: jsonBytes.size.toLong()
                val fileMeta = DriveBackupFileMeta(
                    id = uri.toString(),
                    name = displayName,
                    sizeBytes = finalSize,
                    isPrimaryTagged = true
                )
                Result.success(
                    DriveBackupWriteResult(
                        fileMeta = fileMeta,
                        uploadedDesignCount = document.designs.size,
                        uploadedFavoriteCount = document.designs.count { it.isFavorite },
                        uploadedPhotoCount = document.totalBackedUpPhotosAndFiles,
                        uploadedPresetCount = document.dotPresets.size,
                        completedAtMs = document.updatedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Result.failure(
                    IOException("Permission to update your Google Drive file expired. Tap 'Link Existing Drive File' to reconnect it.")
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun readLinkedBackupFile(
        context: Context,
        uri: Uri
    ): Result<DriveBackupReadResult> = withContext(Dispatchers.IO) {
        driveMutex.withLock {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IOException("Could not read your linked Google Drive backup file.")

                val buffer = ByteArrayOutputStream()
                inputStream.use { stream ->
                    val chunk = ByteArray(16 * 1024)
                    var totalRead = 0
                    while (true) {
                        val count = stream.read(chunk)
                        if (count < 0) break
                        totalRead += count
                        if (totalRead > MAX_READ_BYTES) {
                            throw IOException("Selected file is too large to be a Kolam Studio backup.")
                        }
                        buffer.write(chunk, 0, count)
                    }
                }

                val rawJson = buffer.toString(Charsets.UTF_8.name()).trim()
                val (displayName, queriedSize) = queryLinkedFileDisplayInfo(context, uri)
                val sizeBytes = queriedSize.takeIf { it > 0L } ?: buffer.size().toLong()
                val fileMeta = DriveBackupFileMeta(
                    id = uri.toString(),
                    name = displayName,
                    sizeBytes = sizeBytes,
                    isPrimaryTagged = true
                )
                if (rawJson.isEmpty()) {
                    return@withLock Result.success(DriveBackupReadResult(fileMeta = fileMeta, document = null))
                }
                val decoded = DriveBackupCodec.decode(rawJson)
                Result.success(DriveBackupReadResult(fileMeta = fileMeta, document = decoded))
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Result.failure(
                    IOException("Permission to read your Google Drive file expired. Re-link the file to restore.")
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    // ─── Google Drive REST API v3 (OAuth `drive.file`) ───────────────────────

    /**
     * Fetches the signed-in Google Drive owner name & email using ONLY the `drive.file` scope
     * via `/drive/v3/about?fields=user(...)` — no extra OAuth scopes required.
     */
    suspend fun fetchUserInfo(accessToken: String): Result<CloudSyncUser> = withContext(Dispatchers.IO) {
        try {
            val url = DRIVE_ABOUT_URL.toHttpUrl()
                .newBuilder()
                .addQueryParameter("fields", "user(displayName,emailAddress,photoLink,permissionId)")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val body = executeForString(request)
            val userObj = JSONObject(body).optJSONObject("user") ?: JSONObject()
            val email = userObj.optString("emailAddress", "").trim()
            val uid = userObj.optString("permissionId", "").ifBlank { email.ifBlank { "drive_user" } }
            val name = userObj.optString("displayName", "").trim()
                .ifBlank { email.substringBefore("@").ifBlank { "Google Drive User" } }
            val photo = userObj.optString("photoLink", "").trim().takeIf {
                it.startsWith("https://")
            }

            Result.success(
                CloudSyncUser(
                    uid = uid,
                    displayName = name,
                    email = email,
                    photoUrl = photo
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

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
                        uploadMultipartBackup(
                            accessToken = accessToken,
                            existingFileId = null,
                            jsonBytes = jsonBytes
                        )
                    } else {
                        throw e
                    }
                }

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
                        uploadedPhotoCount = document.totalBackedUpPhotosAndFiles,
                        uploadedPresetCount = document.dotPresets.size,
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
        val basePrefix = DRIVE_BACKUP_FILE_NAME.removeSuffix(".json")
        val query = "(appProperties has { key='$APP_PROPERTY_KEY' and value='$APP_PROPERTY_VALUE' } " +
            "or name = '$DRIVE_BACKUP_FILE_NAME' " +
            "or name contains '$basePrefix') and trashed = false"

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
