package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Helper for creating [FileProvider]-backed [Uri] targets for [androidx.activity.result.contract.ActivityResultContracts.TakePicture].
 * Stores temporary captures inside `cacheDir/camera_captures/` (declared in `res/xml/file_paths.xml`)
 * and prunes older temporary files automatically.
 */
object CameraCaptureHelper {

    private const val CAPTURE_DIR_NAME = "camera_captures"
    private const val MAX_CACHED_CAPTURES = 10

    fun createCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, CAPTURE_DIR_NAME).apply { mkdirs() }
        pruneOldCaptures(dir)
        val file = File(dir, "kolam_camera_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    private fun pruneOldCaptures(dir: File) {
        val files = dir.listFiles() ?: return
        if (files.size <= MAX_CACHED_CAPTURES) return
        files.sortedByDescending { it.lastModified() }
            .drop(MAX_CACHED_CAPTURES)
            .forEach { runCatching { it.delete() } }
    }
}
