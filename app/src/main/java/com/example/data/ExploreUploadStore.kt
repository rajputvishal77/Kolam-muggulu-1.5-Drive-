package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.cloud.BackedUpExploreUpload
import com.example.data.cloud.DriveBackupCodec
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.GridFamily
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.engine.SymmetryClass
import com.example.export.KolamRendererBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class ExploreImportPreview(
    val uri: Uri,
    val sourceType: ExploreUploadSource,
    val suggestedTitle: String,
    val isImage: Boolean,
    val previewBitmap: Bitmap?,
    val parsedDesign: KolamDesign?,
    val fileSummary: String,
    val errorMessage: String? = null,
    val skipAutoWatermark: Boolean = false
)

data class ExploreBatchImportPreview(
    val uris: List<Uri>,
    val sourceType: ExploreUploadSource,
    val suggestedAlbumName: String,
    val previewThumbnails: List<Bitmap>,
    val totalCount: Int
)

/**
 * Offline-first app-private storage manager for designs imported into Explore
 * from the Photo Album (`PickVisualMedia`) or Phone Files (`OpenDocument`).
 *
 * Files are copied into `context.filesDir/explore_uploads/` with a JSON index so
 * imported photos and Kolam pattern files persist reliably across restarts without
 * needing broad storage permissions or persisted URI grants.
 */
object ExploreUploadStore {
    private const val DIR_NAME = "explore_uploads"
    private const val INDEX_FILE_NAME = "index.json"
    private const val MAX_TEXT_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val MAX_IMAGE_DIM_PX = 1600

    private val accentPalette = listOf(
        Color(0xFF4C4ECD),
        Color(0xFF1A5A63),
        Color(0xFF7D2E46),
        Color(0xFF2E5E2A),
        Color(0xFF8C5319),
        Color(0xFF5A2E6E)
    )

    private fun uploadsDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun indexFile(context: Context): File = File(uploadsDir(context), INDEX_FILE_NAME)

    fun resolveDisplayName(context: Context, uri: Uri): String {
        val rawName = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val colIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (colIdx >= 0 && cursor.moveToFirst()) cursor.getString(colIdx) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "Uploaded Design"

        val base = rawName.substringBeforeLast('.', rawName)
            .replace(Regex("[_\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (base.isBlank()) return "Uploaded Design"

        return base.split(" ")
            .joinToString(" ") { word ->
                word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
            .take(40)
    }

    /**
     * Inspects a picked photo or document URI off the UI thread so the import confirmation
     * sheet can preview the image or parsed Kolam pattern and pre-fill the title.
     */
    fun inspectUri(
        context: Context,
        uri: Uri,
        sourceType: ExploreUploadSource
    ): ExploreImportPreview {
        val suggested = resolveDisplayName(context, uri)
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
        val rawName = queryRawFileName(context, uri).lowercase(Locale.US)

        val looksLikeImage = sourceType.isPhotoSource ||
            mime.startsWith("image/") ||
            rawName.endsWith(".png") ||
            rawName.endsWith(".jpg") ||
            rawName.endsWith(".jpeg") ||
            rawName.endsWith(".webp") ||
            rawName.endsWith(".heic") ||
            rawName.endsWith(".bmp")

        if (looksLikeImage) {
            val previewBmp = decodeSampledBitmapFromUri(context, uri, maxDimPx = 420)
            if (previewBmp != null) {
                return ExploreImportPreview(
                    uri = uri,
                    sourceType = sourceType,
                    suggestedTitle = suggested,
                    isImage = true,
                    previewBitmap = previewBmp,
                    parsedDesign = null,
                    fileSummary = "${sourceType.label} · Image"
                )
            }
        }

        // Try parsing as a Kolam JSON / pattern file
        val textContent = readBoundedText(context, uri)
        if (textContent != null) {
            val parsed = KolamJsonCodec.parseImportPayload(textContent)
            if (parsed != null) {
                val title = parsed.name.takeIf { it.isNotBlank() && it != "Imported Kolam" } ?: suggested
                return ExploreImportPreview(
                    uri = uri,
                    sourceType = sourceType,
                    suggestedTitle = title,
                    isImage = false,
                    previewBitmap = null,
                    parsedDesign = parsed,
                    fileSummary = "${sourceType.label} · ${parsed.formula} (${parsed.dots.size} Pulli)"
                )
            }
        }

        // Fallback: try decoding as bitmap even if MIME type was generic application/octet-stream
        val fallbackBmp = decodeSampledBitmapFromUri(context, uri, maxDimPx = 420)
        if (fallbackBmp != null) {
            return ExploreImportPreview(
                uri = uri,
                sourceType = sourceType,
                suggestedTitle = suggested,
                isImage = true,
                previewBitmap = fallbackBmp,
                parsedDesign = null,
                fileSummary = "${sourceType.label} · Image"
            )
        }

        return ExploreImportPreview(
            uri = uri,
            sourceType = sourceType,
            suggestedTitle = suggested,
            isImage = false,
            previewBitmap = null,
            parsedDesign = null,
            fileSummary = sourceType.label,
            errorMessage = "Unsupported file. Pick a photo (PNG/JPG/WebP) or a Kolam JSON/pattern file."
        )
    }

    /**
     * Copies the selected photo or pattern file into `filesDir/explore_uploads/`, creates an
     * [ExploreKolamEntry], and persists it in `index.json`.
     */
    fun importFromUri(
        context: Context,
        uri: Uri,
        sourceType: ExploreUploadSource,
        title: String,
        category: ExploreCategory,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Result<ExploreKolamEntry> {
        return runCatching {
            val now = System.currentTimeMillis()
            val entryId = "explore_upload_${now}_${abs(uri.toString().hashCode())}"
            val dir = uploadsDir(context)
            val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.IMPORTED else category
            val suggested = resolveDisplayName(context, uri)
            val cleanTitle = title.trim().ifBlank { suggested }.take(44)
            val accent = accentPalette[abs(entryId.hashCode()) % accentPalette.size]

            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
            val rawName = queryRawFileName(context, uri).lowercase(Locale.US)
            val preferImage = sourceType.isPhotoSource ||
                mime.startsWith("image/") ||
                rawName.endsWith(".png") ||
                rawName.endsWith(".jpg") ||
                rawName.endsWith(".jpeg") ||
                rawName.endsWith(".webp") ||
                rawName.endsWith(".heic") ||
                rawName.endsWith(".bmp")

            var parsedPattern: KolamDesign? = null
            var savedFile: File? = null
            var savedImagePath: String? = null

            if (preferImage) {
                val bmp = decodeSampledBitmapFromUri(context, uri, maxDimPx = MAX_IMAGE_DIM_PX)
                if (bmp != null) {
                    val outBmp = if (applyWatermark) {
                        KolamRendererBitmap.applyBrandWatermarkToBitmap(bmp, watermarkName)
                    } else {
                        bmp
                    }
                    val outFile = File(dir, "$entryId.png")
                    FileOutputStream(outFile).use { fos ->
                        val format = if (outBmp.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                        val quality = if (format == Bitmap.CompressFormat.PNG) 100 else 92
                        if (!outBmp.compress(format, quality, fos)) {
                            throw IllegalStateException("Could not save copied photo.")
                        }
                    }
                    if (outBmp !== bmp) outBmp.recycle()
                    bmp.recycle()
                    savedFile = outFile
                    savedImagePath = outFile.absolutePath
                }
            }

            if (savedFile == null) {
                val textPayload = readBoundedText(context, uri)
                if (textPayload != null) {
                    val parsed = KolamJsonCodec.parseImportPayload(textPayload)
                    if (parsed != null) {
                        val outFile = File(dir, "$entryId.json")
                        outFile.writeText(KolamJsonCodec.toShareJson(parsed.copy(name = cleanTitle)), Charsets.UTF_8)
                        savedFile = outFile
                        parsedPattern = parsed.copy(name = cleanTitle)
                    }
                }
            }

            if (savedFile == null) {
                // Final attempt to decode as image if MIME was generic
                val bmp = decodeSampledBitmapFromUri(context, uri, maxDimPx = MAX_IMAGE_DIM_PX)
                if (bmp != null) {
                    val outBmp = if (applyWatermark) {
                        KolamRendererBitmap.applyBrandWatermarkToBitmap(bmp, watermarkName)
                    } else {
                        bmp
                    }
                    val outFile = File(dir, "$entryId.png")
                    FileOutputStream(outFile).use { fos ->
                        val format = if (outBmp.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                        val quality = if (format == Bitmap.CompressFormat.PNG) 100 else 92
                        outBmp.compress(format, quality, fos)
                    }
                    if (outBmp !== bmp) outBmp.recycle()
                    bmp.recycle()
                    savedFile = outFile
                    savedImagePath = outFile.absolutePath
                }
            }

            if (savedFile == null) {
                throw IllegalArgumentException(
                    "Could not import this file. Please choose an image or a valid Kolam JSON pattern."
                )
            }

            val finalDesign = parsedPattern ?: synthesizeDesignForCategory(
                title = cleanTitle,
                category = safeCategory,
                seed = entryId.hashCode().toLong(),
                now = now
            )

            val subtitle = if (savedImagePath != null) {
                "${sourceType.label} · ${safeCategory.label} Photo"
            } else {
                "${finalDesign.formula} · ${sourceType.label}"
            }

            val entry = ExploreKolamEntry(
                id = entryId,
                title = cleanTitle,
                subtitle = subtitle,
                category = safeCategory,
                complexityLabel = if (savedImagePath != null) "Photo" else "Imported",
                cardAccentColor = accent,
                isFeatured = false,
                isNewAndComplex = false,
                design = finalDesign,
                isUserUploaded = true,
                localFilePath = savedFile.absolutePath,
                localImagePath = savedImagePath,
                sourceType = sourceType,
                createdAtMs = now
            )

            val existing = loadUploads(context).filterNot { it.id == entry.id }
            persistIndex(context, listOf(entry) + existing)
            entry
        }
    }

    /**
     * Builds a lightweight thumbnail preview for a batch of photos selected from a
     * Google Photos Album or device gallery.
     */
    fun inspectBatchUris(
        context: Context,
        uris: List<Uri>,
        sourceType: ExploreUploadSource
    ): ExploreBatchImportPreview {
        val thumbs = uris.take(6).mapNotNull { uri ->
            decodeSampledBitmapFromUri(context, uri, maxDimPx = 280)
        }
        return ExploreBatchImportPreview(
            uris = uris,
            sourceType = sourceType,
            suggestedAlbumName = "",
            previewThumbnails = thumbs,
            totalCount = uris.size
        )
    }

    /**
     * Batch-imports multiple photos picked from a Google Photos Album or gallery into
     * `filesDir/explore_uploads/` and updates `index.json` once at the end.
     */
    fun importBatchFromUris(
        context: Context,
        uris: List<Uri>,
        sourceType: ExploreUploadSource,
        albumTitlePrefix: String,
        category: ExploreCategory
    ): Result<List<ExploreKolamEntry>> {
        return runCatching {
            val cleanPrefix = albumTitlePrefix.trim().take(32)
            val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.IMPORTED else category
            val dir = uploadsDir(context)
            val addedEntries = mutableListOf<ExploreKolamEntry>()
            val baseNow = System.currentTimeMillis()

            uris.forEachIndexed { idx, uri ->
                val bmp = decodeSampledBitmapFromUri(context, uri, maxDimPx = MAX_IMAGE_DIM_PX) ?: return@forEachIndexed
                val stamp = baseNow + idx
                val entryId = "explore_upload_${stamp}_${abs(uri.toString().hashCode())}_$idx"
                val outFile = File(dir, "$entryId.png")
                FileOutputStream(outFile).use { fos ->
                    val format = if (bmp.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                    val quality = if (format == Bitmap.CompressFormat.PNG) 100 else 92
                    if (!bmp.compress(format, quality, fos)) {
                        bmp.recycle()
                        return@forEachIndexed
                    }
                }
                bmp.recycle()

                val cleanTitle = if (cleanPrefix.isNotBlank()) {
                    "$cleanPrefix ${idx + 1}".take(44)
                } else {
                    resolveDisplayName(context, uri).take(44)
                }
                val accent = accentPalette[abs(entryId.hashCode()) % accentPalette.size]
                val design = synthesizeDesignForCategory(
                    title = cleanTitle,
                    category = safeCategory,
                    seed = entryId.hashCode().toLong(),
                    now = stamp
                )
                addedEntries.add(
                    ExploreKolamEntry(
                        id = entryId,
                        title = cleanTitle,
                        subtitle = "${sourceType.label} · ${safeCategory.label} Photo",
                        category = safeCategory,
                        complexityLabel = "Photo",
                        cardAccentColor = accent,
                        isFeatured = false,
                        isNewAndComplex = false,
                        design = design,
                        isUserUploaded = true,
                        localFilePath = outFile.absolutePath,
                        localImagePath = outFile.absolutePath,
                        sourceType = sourceType,
                        createdAtMs = stamp
                    )
                )
            }

            if (addedEntries.isEmpty()) {
                throw IllegalArgumentException("Could not import the selected photos from ${sourceType.label}.")
            }

            val existing = loadUploads(context)
            val addedIds = addedEntries.mapTo(HashSet()) { it.id }
            val merged = addedEntries.reversed() + existing.filterNot { it.id in addedIds }
            persistIndex(context, merged)
            addedEntries.reversed()
        }
    }

    fun loadUploads(context: Context): List<ExploreKolamEntry> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()

        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            val loaded = mutableListOf<ExploreKolamEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = obj.optString("title", "Uploaded Design")
                val subtitle = obj.optString("subtitle", "Imported")
                val category = ExploreCategory.fromStorageKey(obj.optString("category"))
                val complexity = obj.optString("complexityLabel", "Imported")
                val accentArgb = obj.optLong("accentArgb", 0xFF4C4ECDL)
                val localFilePath = obj.optString("localFilePath").takeIf { it.isNotBlank() }
                val localImagePath = obj.optString("localImagePath").takeIf { it.isNotBlank() }
                val sourceType = ExploreUploadSource.fromStorageKey(obj.optString("sourceType"))
                val createdAtMs = obj.optLong("createdAtMs", 0L)

                if (localFilePath != null && !File(localFilePath).exists()) {
                    continue
                }

                val designJson = obj.optString("designJson")
                val design = designJson.takeIf { it.isNotBlank() }
                    ?.let { KolamJsonCodec.parseImportPayload(it) }
                    ?.copy(name = title)
                    ?: synthesizeDesignForCategory(
                        title = title,
                        category = category,
                        seed = id.hashCode().toLong(),
                        now = createdAtMs
                    )

                loaded.add(
                    ExploreKolamEntry(
                        id = id,
                        title = title,
                        subtitle = subtitle,
                        category = category,
                        complexityLabel = complexity,
                        cardAccentColor = Color(accentArgb.toInt()),
                        isFeatured = false,
                        isNewAndComplex = false,
                        design = design,
                        isUserUploaded = true,
                        localFilePath = localFilePath,
                        localImagePath = localImagePath?.takeIf { File(it).exists() },
                        sourceType = sourceType,
                        createdAtMs = createdAtMs
                    )
                )
            }
            loaded.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun deleteUpload(context: Context, entryId: String): Boolean {
        return runCatching {
            val existing = loadUploads(context)
            val target = existing.firstOrNull { it.id == entryId } ?: return false
            target.localFilePath?.let { path ->
                ExploreThumbnailCache.invalidatePath(path)
                runCatching { File(path).delete() }
            }
            target.localImagePath?.let { path ->
                ExploreThumbnailCache.invalidatePath(path)
                if (path != target.localFilePath) {
                    runCatching { File(path).delete() }
                }
            }
            val remaining = existing.filterNot { it.id == entryId }
            persistIndex(context, remaining)
            true
        }.getOrDefault(false)
    }

    /**
     * Replaces the stored photo bitmap for an existing uploaded Explore entry,
     * writing to a fresh timestamped PNG so Compose thumbnail/viewer caches refresh immediately.
     */
    fun replaceUploadBitmap(
        context: Context,
        entryId: String,
        editedBitmap: Bitmap
    ): Result<ExploreKolamEntry> = runCatching {
        val existing = loadUploads(context)
        val target = existing.firstOrNull { it.id == entryId }
            ?: error("Could not find photo entry to update")
        val now = System.currentTimeMillis()
        val destFile = File(uploadsDir(context), "${entryId}_edit_${now}.png")
        FileOutputStream(destFile).use { out ->
            check(editedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                "Failed to save edited photo"
            }
        }
        val oldPath = target.localImagePath
        val updated = target.copy(
            localImagePath = destFile.absolutePath,
            localFilePath = destFile.absolutePath
        )
        val updatedList = existing.map { if (it.id == entryId) updated else it }
        persistIndex(context, updatedList)
        ExploreThumbnailCache.invalidatePath(oldPath)
        ExploreThumbnailCache.invalidatePath(destFile.absolutePath)
        if (!oldPath.isNullOrBlank() && oldPath != destFile.absolutePath) {
            runCatching { File(oldPath).delete() }
        }
        updated
    }

    /**
     * Saves an edited bitmap (such as an edited AR snapshot or edited copy) directly into
     * Explore's offline-first uploads collection.
     */
    fun saveEditedBitmapAsNewUpload(
        context: Context,
        editedBitmap: Bitmap,
        title: String,
        category: ExploreCategory = ExploreCategory.IMPORTED,
        sourceType: ExploreUploadSource = ExploreUploadSource.CAMERA
    ): Result<ExploreKolamEntry> = runCatching {
        val now = System.currentTimeMillis()
        val id = "upload_${now}_${abs((title + now).hashCode()) % 10000}"
        val cleanTitle = title.trim().ifBlank { "Edited Photo" }.take(44)
        val destFile = File(uploadsDir(context), "$id.png")
        FileOutputStream(destFile).use { out ->
            check(editedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                "Failed to write edited photo"
            }
        }
        val design = synthesizeDesignForCategory(
            title = cleanTitle,
            category = category,
            seed = now,
            now = now
        )
        val accent = accentPalette[abs(id.hashCode()) % accentPalette.size]
        val entry = ExploreKolamEntry(
            id = id,
            title = cleanTitle,
            subtitle = "${sourceType.label} · ${category.label} Photo",
            category = category,
            complexityLabel = "Photo",
            cardAccentColor = accent,
            isFeatured = false,
            isNewAndComplex = false,
            design = design,
            isUserUploaded = true,
            localFilePath = destFile.absolutePath,
            localImagePath = destFile.absolutePath,
            sourceType = sourceType,
            createdAtMs = now
        )
        val existing = loadUploads(context)
        persistIndex(context, listOf(entry) + existing)
        entry
    }

    /**
     * Renders a crisp studio preview PNG for a Draw KolamDesign and saves both the preview image
     * and the full editable KolamDesign vector lattice directly into Explore's offline-first catalog.
     */
    fun saveKolamDesignToExplore(
        context: Context,
        design: KolamDesign,
        title: String,
        category: ExploreCategory,
        settings: AppSettings
    ): Result<ExploreKolamEntry> = runCatching {
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifBlank { design.name }.ifBlank { "My Kolam" }.take(44)
        val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.KOLAM else category
        val entryId = "draw_explore_${now}_${abs((cleanTitle + now).hashCode()) % 10000}"
        val cleanDesign = design.copy(
            name = cleanTitle,
            isPreloaded = false,
            updatedAt = now
        )
        val geometry = PrastaramEngine.analyzeGeometry(cleanDesign)

        val sizePx = 1024
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val destFile = File(uploadsDir(context), "$entryId.png")
        try {
            val canvas = Canvas(bmp)
            val bgColor = Color(0xFF0F141F)
            canvas.drawColor(bgColor.toArgb())
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.5f,
                    sizePx * 0.48f,
                    sizePx * 0.55f,
                    intArrayOf(0xFF1E2638.toInt(), bgColor.toArgb()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), glowPaint)

            val pad = sizePx * 0.09f
            val targetRect = RectF(pad, pad, sizePx - pad, sizePx - pad)
            val paletteArgb = settings.strokeColorsForSurface(bgColor).map { it.toArgb() }
            val dotColorArgb = settings.dotColorForSurface(bgColor).toArgb()
            val brushColorArgb = settings.brushColorForSurface(bgColor, cleanDesign.brushColorHex).toArgb()

            KolamRendererBitmap.drawKolamToCanvas(
                canvas = canvas,
                design = cleanDesign,
                geometry = geometry,
                targetRect = targetRect,
                includeDots = settings.showDots,
                dotShape = settings.dotShape,
                dotColorArgb = dotColorArgb,
                blackInkOnWhite = false,
                paletteColorsArgb = paletteArgb,
                overrideBrushColorArgb = brushColorArgb,
                enableGlow = cleanDesign.chalkGlow && settings.chalkGlow
            )

            FileOutputStream(destFile).use { out ->
                check(bmp.compress(Bitmap.CompressFormat.PNG, 96, out)) {
                    "Failed to write Kolam preview for Explore"
                }
            }
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }

        val loopWord = if (geometry.loopCount == 1) "Loop" else "Loops"
        val subtitle = "${cleanDesign.formula} · ${geometry.loopCount} $loopWord · Draw"
        val accent = accentPalette[abs(entryId.hashCode()) % accentPalette.size]

        val entry = ExploreKolamEntry(
            id = entryId,
            title = cleanTitle,
            subtitle = subtitle,
            category = safeCategory,
            complexityLabel = "${cleanDesign.dots.size} Pulli",
            cardAccentColor = accent,
            isFeatured = false,
            isNewAndComplex = false,
            design = cleanDesign,
            isUserUploaded = true,
            localFilePath = destFile.absolutePath,
            localImagePath = destFile.absolutePath,
            sourceType = ExploreUploadSource.DRAW_STUDIO,
            createdAtMs = now
        )
        val existing = loadUploads(context).filterNot { it.id == entry.id }
        persistIndex(context, listOf(entry) + existing)
        ExploreThumbnailCache.invalidatePath(destFile.absolutePath)
        entry
    }

    fun decodeSampledBitmapFromFile(filePath: String, maxDimPx: Int): Bitmap? {
        val file = File(filePath)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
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
            val decoded = BitmapFactory.decodeFile(filePath, opts) ?: return@runCatching null
            val orientation = runCatching {
                ExifInterface(filePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            val oriented = applyExifOrientation(decoded, orientation)
            scaleDownIfNeeded(oriented, maxDimPx)
        }.getOrNull()
    }

    private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, maxDimPx: Int): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > maxDimPx) {
                        val ratio = maxDimPx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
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
                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                val oriented = applyExifOrientation(decoded, orientation)
                scaleDownIfNeeded(oriented, maxDimPx)
            }
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) {
            bitmap.recycle()
        }
        return transformed
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimPx) return bitmap
        val ratio = maxDimPx.toFloat() / maxSide.toFloat()
        val dstW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val dstH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    private fun queryRawFileName(context: Context, uri: Uri): String {
        return runCatching {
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
        }.getOrNull() ?: uri.lastPathSegment.orEmpty()
    }

    private fun readBoundedText(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_TEXT_BYTES) return@runCatching null
                    out.write(buf, 0, n)
                }
                val bytes = out.toByteArray()
                // Reject binary streams containing null bytes
                if (bytes.any { it == 0.toByte() }) return@runCatching null
                bytes.toString(Charsets.UTF_8)
            }
        }.getOrNull()
    }

    private fun synthesizeDesignForCategory(
        title: String,
        category: ExploreCategory,
        seed: Long,
        now: Long
    ): KolamDesign {
        return when (category) {
            ExploreCategory.GADAPA -> {
                val dots = PrastaramEngine.dotsFromRows(listOf(9, 7, 9))
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Imported Gadapa threshold practice grid",
                    family = GridFamily.ROW_SEQUENCE,
                    formula = "9-7-9",
                    rowSequenceText = "9-7-9",
                    dots = dots,
                    openGates = gates,
                    curvature = 0.90f,
                    strokeWidth = 3.4f,
                    colorMode = KolamColorMode.FESTIVAL,
                    chalkGlow = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            ExploreCategory.RANGOLI -> {
                val dots = PrastaramEngine.generateDiamondDots(7)
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Imported Rangoli practice lattice",
                    family = GridFamily.DIAMOND,
                    formula = "1-7-1",
                    diamondPeak = 7,
                    dots = dots,
                    openGates = gates,
                    curvature = 0.94f,
                    strokeWidth = 3.5f,
                    colorMode = KolamColorMode.FESTIVAL,
                    chalkGlow = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            else -> {
                val dots = PrastaramEngine.generateSquareDots(5, 5)
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Imported Kolam practice grid",
                    family = GridFamily.SQUARE,
                    formula = "5×5",
                    squareRows = 5,
                    squareCols = 5,
                    dots = dots,
                    openGates = gates,
                    curvature = 0.90f,
                    strokeWidth = 3.6f,
                    colorMode = KolamColorMode.FESTIVAL,
                    chalkGlow = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
        }
    }

    private fun persistIndex(context: Context, entries: List<ExploreKolamEntry>) {
        val arr = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("title", entry.title)
                put("subtitle", entry.subtitle)
                put("category", entry.category.name)
                put("complexityLabel", entry.complexityLabel)
                put("accentArgb", entry.cardAccentColor.toArgb().toLong())
                put("localFilePath", entry.localFilePath ?: "")
                put("localImagePath", entry.localImagePath ?: "")
                put("sourceType", entry.sourceType.name)
                put("createdAtMs", entry.createdAtMs)
                put("designJson", KolamJsonCodec.toShareJson(entry.design))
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

    private const val MAX_BACKUP_FILE_BYTES = 6 * 1024 * 1024
    private const val RECOMPRESS_THRESHOLD_BYTES = 1_400_000

    /**
     * Exports all taken/imported Explore photos and uploaded Kolam pattern files
     * into self-contained payloads for the single-file Google Drive backup.
     */
    fun exportAllForBackup(context: Context): List<BackedUpExploreUpload> {
        val uploads = loadUploads(context)
        return uploads.mapNotNull { entry ->
            runCatching {
                val imgFile = entry.localImagePath?.let { File(it) }?.takeIf { it.exists() && it.isFile }
                val rawFile = entry.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.isFile }

                var imageB64 = ""
                var imageExt = "jpg"
                var fileText = ""

                if (imgFile != null) {
                    val encodedPair = encodeImageFileForBackup(imgFile)
                    if (encodedPair != null) {
                        imageB64 = encodedPair.first
                        imageExt = encodedPair.second
                    }
                } else if (rawFile != null && rawFile.length() in 1L..MAX_TEXT_BYTES.toLong()) {
                    fileText = rawFile.readText(Charsets.UTF_8)
                }

                if (imageB64.isBlank() && fileText.isBlank()) return@runCatching null

                BackedUpExploreUpload(
                    id = DriveBackupCodec.sanitizeFileSegment(entry.id, "explore_upload"),
                    title = entry.title,
                    subtitle = entry.subtitle,
                    category = entry.category.name,
                    complexityLabel = entry.complexityLabel,
                    accentArgb = entry.cardAccentColor.toArgb().toLong(),
                    sourceType = entry.sourceType.name,
                    createdAtMs = entry.createdAtMs,
                    designJson = KolamJsonCodec.toShareJson(entry.design),
                    imageBase64 = imageB64,
                    imageExtension = imageExt,
                    fileTextContent = fileText
                )
            }.getOrNull()
        }
    }

    /**
     * Restores backed-up Explore photos and files into `filesDir/explore_uploads/` with strict
     * path confinement and merges them into `index.json` without duplicating existing items.
     */
    fun restoreFromBackup(
        context: Context,
        items: List<BackedUpExploreUpload>,
        preferCloudOnConflict: Boolean = false
    ): Int {
        if (items.isEmpty()) return 0
        val dir = uploadsDir(context)
        val canonicalRoot = dir.canonicalPath + File.separator
        val existing = loadUploads(context).toMutableList()
        val existingById = existing.associateBy { it.id }.toMutableMap()
        var restoredCount = 0

        for (item in items) {
            val safeId = DriveBackupCodec.sanitizeFileSegment(item.id, "explore_upload")
            val alreadyExists = existingById[safeId]
            if (alreadyExists != null && !preferCloudOnConflict) {
                continue
            }

            val savedFile: File
            val savedImagePath: String?

            if (item.imageBase64.isNotBlank()) {
                val bytes = runCatching { Base64.decode(item.imageBase64, Base64.DEFAULT) }.getOrNull()
                if (bytes == null || bytes.isEmpty() || bytes.size > MAX_BACKUP_FILE_BYTES) continue
                val ext = DriveBackupCodec.sanitizeImageExtension(item.imageExtension)
                val dest = File(dir, "$safeId.$ext")
                if (!dest.canonicalPath.startsWith(canonicalRoot)) continue
                runCatching { dest.writeBytes(bytes) }.onFailure { continue }
                ExploreThumbnailCache.invalidatePath(dest.absolutePath)
                savedFile = dest
                savedImagePath = dest.absolutePath
            } else if (item.fileTextContent.isNotBlank()) {
                val dest = File(dir, "$safeId.json")
                if (!dest.canonicalPath.startsWith(canonicalRoot)) continue
                runCatching { dest.writeText(item.fileTextContent, Charsets.UTF_8) }.onFailure { continue }
                savedFile = dest
                savedImagePath = null
            } else {
                continue
            }

            val category = ExploreCategory.fromStorageKey(item.category)
            val sourceType = ExploreUploadSource.fromStorageKey(item.sourceType)
            val parsedDesign = item.designJson.takeIf { it.isNotBlank() }
                ?.let { KolamJsonCodec.parseImportPayload(it) }
                ?.copy(name = item.title)
                ?: synthesizeDesignForCategory(
                    title = item.title,
                    category = category,
                    seed = safeId.hashCode().toLong(),
                    now = item.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                )

            val restoredEntry = ExploreKolamEntry(
                id = safeId,
                title = item.title.trim().ifBlank { "Uploaded Photo" }.take(44),
                subtitle = item.subtitle.ifBlank { "${sourceType.label} · ${category.label} Photo" },
                category = category,
                complexityLabel = item.complexityLabel.ifBlank { if (savedImagePath != null) "Photo" else "Imported" },
                cardAccentColor = Color(item.accentArgb.toInt()),
                isFeatured = false,
                isNewAndComplex = false,
                design = parsedDesign,
                isUserUploaded = true,
                localFilePath = savedFile.absolutePath,
                localImagePath = savedImagePath,
                sourceType = sourceType,
                createdAtMs = item.createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
            existingById[safeId] = restoredEntry
            restoredCount++
        }

        if (restoredCount > 0) {
            val merged = existingById.values.sortedByDescending { it.createdAtMs }
            persistIndex(context, merged)
        }
        return restoredCount
    }

    private fun encodeImageFileForBackup(file: File): Pair<String, String>? {
        val len = file.length()
        if (len <= 0L) return null
        val fileExt = DriveBackupCodec.sanitizeImageExtension(file.extension.ifBlank { "png" })
        if (len <= RECOMPRESS_THRESHOLD_BYTES) {
            val rawBytes = runCatching { file.readBytes() }.getOrNull() ?: return null
            if (rawBytes.isEmpty()) return null
            val detectedExt = if (rawBytes.size >= 4 &&
                rawBytes[0] == 0x89.toByte() &&
                rawBytes[1] == 0x50.toByte() &&
                rawBytes[2] == 0x4E.toByte() &&
                rawBytes[3] == 0x47.toByte()
            ) "png" else if (rawBytes.size >= 2 &&
                rawBytes[0] == 0xFF.toByte() &&
                rawBytes[1] == 0xD8.toByte()
            ) "jpg" else fileExt
            return Base64.encodeToString(rawBytes, Base64.NO_WRAP) to detectedExt
        }
        // Re-compress very large raw PNG/photo files cleanly so single-file Drive sync stays fast
        val bmp = decodeSampledBitmapFromFile(file.absolutePath, MAX_IMAGE_DIM_PX)
        if (bmp != null) {
            return try {
                val out = ByteArrayOutputStream()
                val usePng = bmp.hasAlpha()
                val fmt = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val q = if (usePng) 100 else 86
                bmp.compress(fmt, q, out)
                val compressed = out.toByteArray()
                if (compressed.isEmpty() || compressed.size > MAX_BACKUP_FILE_BYTES) {
                    null
                } else {
                    Base64.encodeToString(compressed, Base64.NO_WRAP) to (if (usePng) "png" else "jpg")
                }
            } finally {
                bmp.recycle()
            }
        }
        if (len <= MAX_BACKUP_FILE_BYTES) {
            val rawBytes = runCatching { file.readBytes() }.getOrNull() ?: return null
            return Base64.encodeToString(rawBytes, Base64.NO_WRAP) to fileExt
        }
        return null
    }
}
