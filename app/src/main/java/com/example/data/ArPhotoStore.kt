package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.cloud.BackedUpArPhoto
import com.example.data.cloud.DriveBackupCodec
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class ImportedArPhoto(
    val filePath: String,
    val displayName: String
)

/**
 * Copies user-selected AR images from the Photo Album (`PickVisualMedia`) or Phone Files
 * (`OpenDocument`) into app-private storage (`filesDir/ar_photos/`) so each spawned AR photo
 * instance persists reliably across camera/lifecycle changes without storage permissions.
 */
object ArPhotoStore {
    private const val DIR_NAME = "ar_photos"
    private const val MAX_IMAGE_DIM_PX = 1600

    private fun arPhotosDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun copyImageToArPhotos(
        context: Context,
        uri: Uri
    ): Result<ImportedArPhoto> {
        return runCatching {
            val bitmap = decodeSampledBitmapFromUri(context, uri, MAX_IMAGE_DIM_PX)
                ?: throw IllegalArgumentException("Could not decode image. Please select a PNG, JPG, or WebP photo.")

            val dir = arPhotosDir(context)
            val stamp = System.currentTimeMillis()
            val hash = abs(uri.toString().hashCode())
            val hasAlpha = bitmap.hasAlpha()
            val ext = if (hasAlpha) "png" else "jpg"
            val outFile = File(dir, "ar_photo_${stamp}_${hash}.$ext")

            try {
                FileOutputStream(outFile).use { fos ->
                    val format = if (hasAlpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                    val quality = if (hasAlpha) 100 else 92
                    if (!bitmap.compress(format, quality, fos)) {
                        throw IllegalStateException("Failed to save AR photo copy.")
                    }
                }
            } finally {
                bitmap.recycle()
            }

            ImportedArPhoto(
                filePath = outFile.absolutePath,
                displayName = resolveDisplayName(context, uri)
            )
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        val rawName = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "AR Photo"

        val base = rawName.substringBeforeLast('.', rawName)
            .replace(Regex("[_\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (base.isBlank()) return "AR Photo"

        return base.split(" ")
            .joinToString(" ") { word ->
                word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
            .take(36)
    }

    private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > maxDimPx * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, opts)
            } ?: return@runCatching null

            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= maxDimPx) {
                decoded
            } else {
                val ratio = maxDimPx.toFloat() / maxSide.toFloat()
                val dstW = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val dstH = (decoded.height * ratio).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, dstW, dstH, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            }
        }.getOrNull()
    }

    private const val MAX_AR_PHOTO_BACKUP_BYTES = 6 * 1024 * 1024

    fun listSavedFiles(context: Context): List<File> {
        val dir = arPhotosDir(context)
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun exportAllForBackup(context: Context): List<BackedUpArPhoto> {
        return listSavedFiles(context).mapNotNull { file ->
            runCatching {
                if (file.length() > MAX_AR_PHOTO_BACKUP_BYTES) return@runCatching null
                val bytes = file.readBytes()
                if (bytes.isEmpty()) return@runCatching null
                BackedUpArPhoto(
                    fileName = DriveBackupCodec.sanitizeArPhotoFileName(file.name),
                    imageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
                    lastModifiedMs = file.lastModified().coerceAtLeast(0L)
                )
            }.getOrNull()
        }
    }

    fun restoreFromBackup(context: Context, items: List<BackedUpArPhoto>): Int {
        if (items.isEmpty()) return 0
        val dir = arPhotosDir(context)
        val canonicalRoot = dir.canonicalPath + File.separator
        var restored = 0
        for (item in items) {
            val safeName = DriveBackupCodec.sanitizeArPhotoFileName(item.fileName)
            val dest = File(dir, safeName)
            if (!dest.canonicalPath.startsWith(canonicalRoot)) continue
            if (dest.exists() && dest.length() > 0L) continue
            val bytes = runCatching { Base64.decode(item.imageBase64, Base64.DEFAULT) }.getOrNull()
            if (bytes == null || bytes.isEmpty() || bytes.size > MAX_AR_PHOTO_BACKUP_BYTES) continue
            if (runCatching { dest.writeBytes(bytes) }.isSuccess) {
                restored++
            }
        }
        return restored
    }
}
