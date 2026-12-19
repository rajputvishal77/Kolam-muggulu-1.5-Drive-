package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import com.example.data.cloud.BackedUpExtractedDesign
import com.example.data.cloud.DriveBackupCodec
import com.example.engine.ExtractedGridInfo
import com.example.engine.ExtractedKolamCategory
import com.example.engine.KolamLineExtractor
import com.example.engine.SavedExtractedKolam
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Offline-first app-private store for Kolam/Muggulu designs extracted from photos.
 *
 * Stores compact resized images (512px WebP photo thumbnail + 768px transparent pattern overlay)
 * under `context.filesDir/extracted_kolams/` so single-file Google Drive backups stay fast and tiny.
 * Automatically integrated into [com.example.data.cloud.DriveBackupDocument] without adding
 * duplicate Export/Import buttons.
 */
object ExtractedKolamStore {
    private const val DIR_NAME = "extracted_kolams"
    private const val INDEX_FILE_NAME = "index.json"
    private const val MAX_BACKUP_ITEM_BYTES = 2 * 1024 * 1024

    private fun storeDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun indexFile(context: Context): File = File(storeDir(context), INDEX_FILE_NAME)

    fun loadAll(context: Context): List<SavedExtractedKolam> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim().takeIf { it.isNotEmpty() } ?: continue
                    val patternPath = obj.optString("extractedPatternPath").trim()
                    if (patternPath.isEmpty() || !File(patternPath).exists()) continue
                    val origPath = obj.optString("originalPhotoPath").trim()
                        .takeIf { it.isNotEmpty() && File(it).exists() }
                        ?: patternPath

                    val tagsArr = obj.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) {
                            for (t in 0 until tagsArr.length()) {
                                val tag = tagsArr.optString(t).trim()
                                if (tag.isNotEmpty()) add(tag)
                            }
                        }
                    }

                    val palArr = obj.optJSONArray("colorPalette")
                    val palette = buildList {
                        if (palArr != null) {
                            for (c in 0 until palArr.length()) {
                                val hex = palArr.optString(c).trim()
                                if (hex.startsWith("#")) add(hex)
                            }
                        }
                    }.ifEmpty { listOf("#F8FAFC") }

                    val gridObj = obj.optJSONObject("estimatedGrid")
                    val grid = ExtractedGridInfo(
                        rows = gridObj?.optInt("rows", 0) ?: 0,
                        cols = gridObj?.optInt("cols", 0) ?: 0,
                        gridType = gridObj?.optString("gridType", "none").orEmpty().ifBlank { "none" }
                    )

                    val created = obj.optLong("createdAtMs", System.currentTimeMillis())
                    add(
                        SavedExtractedKolam(
                            id = id,
                            designName = obj.optString("designName", "Extracted Kolam").ifBlank { "Extracted Kolam" },
                            category = ExtractedKolamCategory.fromApiOrStorage(obj.optString("category")),
                            tags = tags,
                            estimatedGrid = grid,
                            symmetry = obj.optString("symmetry", "freehand").ifBlank { "freehand" },
                            colorPalette = palette,
                            extractionNotes = obj.optString("extractionNotes", ""),
                            originalPhotoPath = origPath,
                            extractedPatternPath = patternPath,
                            invertedPattern = obj.optBoolean("invertedPattern", false),
                            thresholdLevel = obj.optDouble("thresholdLevel", 0.52).toFloat().coerceIn(0f, 1f),
                            contrastLevel = obj.optDouble("contrastLevel", 1.35).toFloat().coerceIn(0.5f, 2.5f),
                            createdAtMs = created,
                            updatedAtMs = obj.optLong("updatedAtMs", created)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    /**
     * Resizes and compresses both the original photo thumbnail (512px WebP) and cleaned
     * transparent pattern overlay (768px WebP-lossless/PNG), then persists metadata to `index.json`.
     */
    fun saveNew(
        context: Context,
        designName: String,
        category: ExtractedKolamCategory,
        tags: List<String>,
        estimatedGrid: ExtractedGridInfo,
        symmetry: String,
        colorPalette: List<String>,
        extractionNotes: String,
        originalPhoto: Bitmap,
        extractedPattern: Bitmap,
        invertedPattern: Boolean,
        thresholdLevel: Float,
        contrastLevel: Float
    ): Result<SavedExtractedKolam> = runCatching {
        val dir = storeDir(context)
        val now = System.currentTimeMillis()
        val id = "ext_${now}_${UUID.randomUUID().toString().replace("-", "").take(8)}"

        // Compact original photo thumbnail (max 512px WebP lossy)
        val thumbCopy = KolamLineExtractor.scaleDownIfNeeded(
            originalPhoto.copy(Bitmap.Config.ARGB_8888, false),
            maxDimPx = KolamLineExtractor.MAX_SAVED_PHOTO_DIM
        )
        val photoExt = "webp"
        val photoFile = File(dir, "${id}_orig.$photoExt")
        try {
            FileOutputStream(photoFile).use { fos ->
                val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                check(thumbCopy.compress(fmt, 78, fos)) { "Failed to compress original photo thumbnail" }
            }
        } finally {
            if (thumbCopy !== originalPhoto && !thumbCopy.isRecycled) {
                thumbCopy.recycle()
            }
        }

        // Compact cleaned transparent line overlay (max 768px PNG/lossless WebP for crisp alpha)
        val patternCopy = KolamLineExtractor.scaleDownIfNeeded(
            extractedPattern.copy(Bitmap.Config.ARGB_8888, false),
            maxDimPx = KolamLineExtractor.MAX_SAVED_OVERLAY_DIM
        )
        val patternExt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "webp" else "png"
        val patternFile = File(dir, "${id}_pattern.$patternExt")
        try {
            FileOutputStream(patternFile).use { fos ->
                val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    Bitmap.CompressFormat.PNG
                }
                check(patternCopy.compress(fmt, 100, fos)) { "Failed to compress extracted pattern overlay" }
            }
        } finally {
            if (patternCopy !== extractedPattern && !patternCopy.isRecycled) {
                patternCopy.recycle()
            }
        }

        val item = SavedExtractedKolam(
            id = id,
            designName = designName.trim().ifBlank { "Extracted Kolam" }.take(48),
            category = category,
            tags = tags.map { it.trim().lowercase().removePrefix("#").take(24) }.filter { it.isNotEmpty() }.distinct().take(8),
            estimatedGrid = estimatedGrid,
            symmetry = symmetry.trim().ifBlank { "freehand" }.take(32),
            colorPalette = colorPalette.filter { it.startsWith("#") }.take(5).ifEmpty { listOf("#F8FAFC") },
            extractionNotes = extractionNotes.trim().take(240),
            originalPhotoPath = photoFile.absolutePath,
            extractedPatternPath = patternFile.absolutePath,
            invertedPattern = invertedPattern,
            thresholdLevel = thresholdLevel.coerceIn(0f, 1f),
            contrastLevel = contrastLevel.coerceIn(0.5f, 2.5f),
            createdAtMs = now,
            updatedAtMs = now
        )

        val merged = listOf(item) + loadAll(context).filterNot { it.id == item.id }
        persistIndex(context, merged)
        item
    }

    /**
     * Removes an item from the index while optionally keeping files until Undo expires.
     */
    fun deleteById(context: Context, id: String, deleteFilesImmediately: Boolean = false): SavedExtractedKolam? {
        val current = loadAll(context)
        val target = current.firstOrNull { it.id == id } ?: return null
        val remaining = current.filterNot { it.id == id }
        persistIndex(context, remaining)
        if (deleteFilesImmediately) {
            deleteFilesQuietly(target)
        }
        return target
    }

    fun deleteFilesQuietly(item: SavedExtractedKolam) {
        ExploreThumbnailCache.invalidatePath(item.extractedPatternPath)
        ExploreThumbnailCache.invalidatePath(item.originalPhotoPath)
        runCatching { File(item.extractedPatternPath).delete() }
        if (item.originalPhotoPath != item.extractedPatternPath) {
            runCatching { File(item.originalPhotoPath).delete() }
        }
    }

    fun restoreDeleted(context: Context, item: SavedExtractedKolam) {
        if (!File(item.extractedPatternPath).exists()) return
        val existing = loadAll(context).filterNot { it.id == item.id }
        persistIndex(context, (listOf(item) + existing).sortedByDescending { it.updatedAtMs })
    }

    fun exportAllForBackup(context: Context): List<BackedUpExtractedDesign> {
        return loadAll(context).mapNotNull { item ->
            runCatching {
                val patternFile = File(item.extractedPatternPath)
                if (!patternFile.exists() || patternFile.length() !in 1L..MAX_BACKUP_ITEM_BYTES.toLong()) {
                    return@runCatching null
                }
                val patternB64 = Base64.encodeToString(patternFile.readBytes(), Base64.NO_WRAP)
                val patternExt = patternFile.extension.lowercase().ifBlank { "png" }

                val origFile = File(item.originalPhotoPath)
                val origB64: String
                val origExt: String
                if (origFile.exists() && origFile.absolutePath != patternFile.absolutePath &&
                    origFile.length() in 1L..MAX_BACKUP_ITEM_BYTES.toLong()
                ) {
                    origB64 = Base64.encodeToString(origFile.readBytes(), Base64.NO_WRAP)
                    origExt = origFile.extension.lowercase().ifBlank { "webp" }
                } else {
                    origB64 = ""
                    origExt = "webp"
                }

                BackedUpExtractedDesign(
                    id = DriveBackupCodec.sanitizeFileSegment(item.id, "ext"),
                    designName = item.designName,
                    category = item.category.name,
                    tags = item.tags,
                    gridRows = item.estimatedGrid.rows,
                    gridCols = item.estimatedGrid.cols,
                    gridType = item.estimatedGrid.gridType,
                    symmetry = item.symmetry,
                    colorPalette = item.colorPalette,
                    extractionNotes = item.extractionNotes,
                    invertedPattern = item.invertedPattern,
                    thresholdLevel = item.thresholdLevel,
                    contrastLevel = item.contrastLevel,
                    createdAtMs = item.createdAtMs,
                    updatedAtMs = item.updatedAtMs,
                    originalPhotoBase64 = origB64,
                    originalPhotoExt = origExt,
                    extractedPatternBase64 = patternB64,
                    extractedPatternExt = patternExt
                )
            }.getOrNull()
        }
    }

    fun restoreFromBackup(
        context: Context,
        items: List<BackedUpExtractedDesign>,
        preferCloudOnConflict: Boolean = false
    ): Int {
        if (items.isEmpty()) return 0
        val dir = storeDir(context)
        val canonicalRoot = dir.canonicalPath + File.separator
        val existingById = loadAll(context).associateBy { it.id }.toMutableMap()
        var restored = 0

        for (item in items) {
            val safeId = DriveBackupCodec.sanitizeFileSegment(item.id, "ext")
            val current = existingById[safeId]
            if (current != null && !preferCloudOnConflict && current.updatedAtMs >= item.updatedAtMs) {
                continue
            }
            if (item.extractedPatternBase64.isBlank()) continue
            val patternBytes = runCatching { Base64.decode(item.extractedPatternBase64, Base64.DEFAULT) }.getOrNull()
            if (patternBytes == null || patternBytes.isEmpty() || patternBytes.size > MAX_BACKUP_ITEM_BYTES) continue

            val patternExt = DriveBackupCodec.sanitizeImageExtension(item.extractedPatternExt)
            val patternFile = File(dir, "${safeId}_pattern.$patternExt")
            if (!patternFile.canonicalPath.startsWith(canonicalRoot)) continue
            runCatching { patternFile.writeBytes(patternBytes) }.onFailure { continue }

            var origPath = patternFile.absolutePath
            if (item.originalPhotoBase64.isNotBlank()) {
                val origBytes = runCatching { Base64.decode(item.originalPhotoBase64, Base64.DEFAULT) }.getOrNull()
                if (origBytes != null && origBytes.isNotEmpty() && origBytes.size <= MAX_BACKUP_ITEM_BYTES) {
                    val origExt = DriveBackupCodec.sanitizeImageExtension(item.originalPhotoExt)
                    val origFile = File(dir, "${safeId}_orig.$origExt")
                    if (origFile.canonicalPath.startsWith(canonicalRoot)) {
                        runCatching {
                            origFile.writeBytes(origBytes)
                            origPath = origFile.absolutePath
                        }
                    }
                }
            }

            ExploreThumbnailCache.invalidatePath(patternFile.absolutePath)
            ExploreThumbnailCache.invalidatePath(origPath)

            val created = item.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            val updated = item.updatedAtMs.takeIf { it > 0L } ?: created
            existingById[safeId] = SavedExtractedKolam(
                id = safeId,
                designName = item.designName.trim().ifBlank { "Extracted Kolam" }.take(48),
                category = ExtractedKolamCategory.fromApiOrStorage(item.category),
                tags = item.tags.take(8),
                estimatedGrid = ExtractedGridInfo(
                    rows = item.gridRows.coerceIn(0, 25),
                    cols = item.gridCols.coerceIn(0, 25),
                    gridType = item.gridType.lowercase().let { if (it == "square" || it == "diamond") it else "none" }
                ),
                symmetry = item.symmetry.trim().ifBlank { "freehand" }.take(32),
                colorPalette = item.colorPalette.filter { it.startsWith("#") }.take(5).ifEmpty { listOf("#F8FAFC") },
                extractionNotes = item.extractionNotes.trim().take(240),
                originalPhotoPath = origPath,
                extractedPatternPath = patternFile.absolutePath,
                invertedPattern = item.invertedPattern,
                thresholdLevel = item.thresholdLevel.coerceIn(0f, 1f),
                contrastLevel = item.contrastLevel.coerceIn(0.5f, 2.5f),
                createdAtMs = created,
                updatedAtMs = updated
            )
            restored++
        }

        if (restored > 0) {
            persistIndex(context, existingById.values.sortedByDescending { it.updatedAtMs })
        }
        return restored
    }

    private fun persistIndex(context: Context, items: List<SavedExtractedKolam>) {
        val arr = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("designName", item.designName)
                put("category", item.category.name)
                put("tags", JSONArray(item.tags))
                put(
                    "estimatedGrid",
                    JSONObject()
                        .put("rows", item.estimatedGrid.rows)
                        .put("cols", item.estimatedGrid.cols)
                        .put("gridType", item.estimatedGrid.gridType)
                )
                put("symmetry", item.symmetry)
                put("colorPalette", JSONArray(item.colorPalette))
                put("extractionNotes", item.extractionNotes)
                put("originalPhotoPath", item.originalPhotoPath)
                put("extractedPatternPath", item.extractedPatternPath)
                put("invertedPattern", item.invertedPattern)
                put("thresholdLevel", item.thresholdLevel.toDouble())
                put("contrastLevel", item.contrastLevel.toDouble())
                put("createdAtMs", item.createdAtMs)
                put("updatedAtMs", item.updatedAtMs)
            }
            arr.put(obj)
        }
        val target = indexFile(context)
        val tmp = File(target.parentFile, "$INDEX_FILE_NAME.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(arr.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
