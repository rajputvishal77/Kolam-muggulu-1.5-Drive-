package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.cloud.BackedUp3dArea
import com.example.data.cloud.DriveBackupCodec
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dViewMode
import com.example.engine.GridFamily
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshCodec
import com.example.engine.Pure3dMeshData
import com.example.engine.SymmetryClass
import com.example.export.KolamRendererBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class Saved3dAreaMetadata(
    val id: String,
    val title: String,
    val viewMode: Gadapa3dViewMode,
    val category: ExploreCategory,
    val imagePath: String,
    val createdAt: Long,
    val accentArgb: Long,
    val aspectRatio: Float = 1.6f,
    val defaultRotationX: Float = 32f,
    val defaultRotationY: Float = -26f,
    val geometryType: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
    val reliefDepth: Float = 0.75f,
    val meshPath: String = "",
    val rawImagePath: String = "",
    val isolationMode: String = "FLOATING_OBJECT"
)

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)

    fun clamped(): NormalizedCropRect {
        val l = left.coerceIn(0f, 0.90f)
        val t = top.coerceIn(0f, 0.90f)
        val r = right.coerceIn(l + 0.08f, 1f)
        val b = bottom.coerceIn(t + 0.08f, 1f)
        return NormalizedCropRect(l, t, r, b)
    }

    companion object {
        val GADAPA_STRIP_DEFAULT = NormalizedCropRect(
            left = 0.06f,
            top = 0.32f,
            right = 0.94f,
            bottom = 0.68f
        )
        val FREE_AREA_DEFAULT = NormalizedCropRect(
            left = 0.14f,
            top = 0.16f,
            right = 0.86f,
            bottom = 0.84f
        )
    }
}

/**
 * Offline-first local storage for single-photo cropped 3D Gadapa & Area textures.
 *
 * Persists cropped PNG bitmaps to `context.filesDir/saved_3d_areas/<id>.png` along with
 * metadata (`id`, `title`, `viewMode`, `imagePath`, `createdAt`) in `metadata.json`.
 */
object Explore3dAreaStore {
    const val AREAS_DIR_NAME = "saved_3d_areas"
    private const val METADATA_FILE_NAME = "metadata.json"
    private const val MAX_SOURCE_DECODE_DIM_PX = 2048
    private const val MAX_CROPPED_DIM_PX = 1600

    private val accentPalette = listOf(
        Color(0xFF7D2E46),
        Color(0xFF8C5319),
        Color(0xFF4C4ECD),
        Color(0xFF1A5A63),
        Color(0xFF2E5E2A),
        Color(0xFF5A2E6E)
    )

    fun areasRootDir(context: Context): File {
        val dir = File(context.filesDir, AREAS_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Decodes a single captured or picked photo URI into a display-ready, EXIF-oriented Bitmap.
     */
    fun decodeOrientedBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxDim = max(info.size.width, info.size.height)
                    if (maxDim > MAX_SOURCE_DECODE_DIM_PX) {
                        val scale = MAX_SOURCE_DECODE_DIM_PX.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                var sample = 1
                while (max(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_SOURCE_DECODE_DIM_PX * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                var bmp = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null

                val rotationDeg = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        val exif = ExifInterface(stream)
                        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    }.getOrDefault(0f)
                } ?: 0f
                if (rotationDeg != 0f) {
                    val m = Matrix().apply { postRotate(rotationDeg) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                    if (rotated != bmp) bmp.recycle()
                    bmp = rotated
                }
                bmp
            }
        }.getOrNull()
    }

    /**
     * Reads the display-oriented width/height aspect ratio of a local image file without decoding pixels.
     */
    fun readImageAspectRatioFromFile(path: String?): Float? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return@runCatching null

            val orientation = runCatching {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val swapped = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE

            val displayW = if (swapped) rawH else rawW
            val displayH = if (swapped) rawW else rawH
            (displayW.toFloat() / displayH.toFloat()).coerceIn(0.45f, 2.2f)
        }.getOrNull()
    }

    /**
     * Crops [source] using normalized coordinates [cropRect] (`0f..1f`) and scales down if larger
     * than [MAX_CROPPED_DIM_PX] so the 3D slab texture stays crisp and memory-safe.
     */
    fun cropBitmapNormalized(source: Bitmap, cropRect: NormalizedCropRect): Bitmap {
        val safe = cropRect.clamped()
        val x = (safe.left * source.width).roundToInt().coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val y = (safe.top * source.height).roundToInt().coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val w = ((safe.right - safe.left) * source.width).roundToInt().coerceIn(1, (source.width - x).coerceAtLeast(1))
        val h = ((safe.bottom - safe.top) * source.height).roundToInt().coerceIn(1, (source.height - y).coerceAtLeast(1))

        val cropped = Bitmap.createBitmap(source, x, y, w, h)
        val maxSide = max(cropped.width, cropped.height)
        if (maxSide <= MAX_CROPPED_DIM_PX) return cropped

        val ratio = MAX_CROPPED_DIM_PX.toFloat() / maxSide.toFloat()
        val dstW = (cropped.width * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (cropped.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(cropped, dstW, dstH, true)
        if (scaled !== cropped) cropped.recycle()
        return scaled
    }

    fun saveCroppedArea(
        context: Context,
        title: String,
        viewMode: Gadapa3dViewMode,
        category: ExploreCategory,
        croppedBitmap: Bitmap
    ): Result<ExploreKolamEntry> {
        return saveCroppedAreaWithEntity(
            context = context,
            title = title,
            viewMode = viewMode,
            category = category,
            croppedBitmap = croppedBitmap
        ).map { it.second }
    }

    /**
     * Writes the cropped PNG bitmap to `context.filesDir/saved_3d_areas/<id>.png`,
     * updates the local JSON mirror, and returns both the Room [Saved3dAreaEntity]
     * and the corresponding [ExploreKolamEntry].
     */
    fun saveCroppedAreaWithEntity(
        context: Context,
        title: String,
        viewMode: Gadapa3dViewMode,
        category: ExploreCategory,
        croppedBitmap: Bitmap,
        defaultRotationX: Float = 32f,
        defaultRotationY: Float = -26f,
        geometryType: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
        reliefDepth: Float = 0.75f,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Result<Pair<Saved3dAreaEntity, ExploreKolamEntry>> {
        return runCatching {
            val rootDir = areasRootDir(context)
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifBlank { "Main Entrance Gadapa" }.take(44)
            val areaId = "area_${now}_${abs(cleanTitle.hashCode())}"
            val pngFile = File(rootDir, "$areaId.png")

            val outBmp = if (applyWatermark) {
                KolamRendererBitmap.applyBrandWatermarkToBitmap(croppedBitmap, watermarkName)
            } else {
                croppedBitmap
            }
            try {
                FileOutputStream(pngFile).use { fos ->
                    if (!outBmp.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        throw IllegalStateException("Could not write cropped 3D area PNG.")
                    }
                }
            } finally {
                if (outBmp !== croppedBitmap) outBmp.recycle()
            }
            val aspectRatio = (croppedBitmap.width.toFloat() / croppedBitmap.height.coerceAtLeast(1).toFloat())
                .coerceIn(0.35f, 4.0f)
            val clampedRelief = reliefDepth.coerceIn(0f, 1f)
            val entry = saveAreaRecordToRoot(
                areasRootDir = rootDir,
                areaId = areaId,
                title = cleanTitle,
                viewMode = viewMode,
                category = category,
                imageFile = pngFile,
                createdAt = now,
                aspectRatio = aspectRatio,
                defaultRotationX = defaultRotationX,
                defaultRotationY = defaultRotationY,
                geometryType = geometryType,
                reliefDepth = clampedRelief
            ).getOrThrow()
            val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.GADAPA else category
            val accent = accentPalette[abs(areaId.hashCode()) % accentPalette.size]
            val meta = Saved3dAreaMetadata(
                id = areaId,
                title = cleanTitle,
                viewMode = viewMode,
                category = safeCategory,
                imagePath = pngFile.absolutePath,
                createdAt = now,
                accentArgb = accent.toArgb().toLong(),
                aspectRatio = aspectRatio,
                defaultRotationX = defaultRotationX,
                defaultRotationY = defaultRotationY,
                geometryType = geometryType,
                reliefDepth = clampedRelief
            )
            Saved3dAreaEntity.fromMetadata(meta, updatedAt = now) to entry
        }
    }

    /**
     * Persists a pre-written PNG file and updates `saved_3d_areas/metadata.json`.
     * Pure-JVM testable entry point.
     */
    fun saveAreaRecordToRoot(
        areasRootDir: File,
        areaId: String,
        title: String,
        viewMode: Gadapa3dViewMode,
        category: ExploreCategory,
        imageFile: File,
        createdAt: Long = System.currentTimeMillis(),
        aspectRatio: Float = 1.6f,
        defaultRotationX: Float = 32f,
        defaultRotationY: Float = -26f,
        geometryType: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
        reliefDepth: Float = 0.75f
    ): Result<ExploreKolamEntry> {
        return runCatching {
            if (!areasRootDir.exists()) areasRootDir.mkdirs()
            if (!imageFile.exists() || imageFile.length() <= 0L) {
                throw IllegalArgumentException("Cropped PNG texture file does not exist.")
            }
            val cleanTitle = title.trim().ifBlank { "Main Entrance Gadapa" }.take(44)
            val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.GADAPA else category
            val accent = accentPalette[abs(areaId.hashCode()) % accentPalette.size]
            val newMeta = Saved3dAreaMetadata(
                id = areaId,
                title = cleanTitle,
                viewMode = viewMode,
                category = safeCategory,
                imagePath = imageFile.absolutePath,
                createdAt = createdAt,
                accentArgb = accent.toArgb().toLong(),
                aspectRatio = aspectRatio,
                defaultRotationX = defaultRotationX,
                defaultRotationY = defaultRotationY,
                geometryType = geometryType,
                reliefDepth = reliefDepth.coerceIn(0f, 1f)
            )
            val existing = readMetadataList(File(areasRootDir, METADATA_FILE_NAME))
                .filterNot { it.id == areaId }
            val updated = listOf(newMeta) + existing
            writeMetadataList(File(areasRootDir, METADATA_FILE_NAME), updated)
            toExploreEntry(newMeta)
        }
    }

    /**
     * Saves a pure scanned 3D model (background-isolated texture PNG + clean raw texture PNG +
     * binary triangle mesh) to app-private Explore storage and returns its Room entity & entry.
     */
    fun savePure3dModelWithEntity(
        context: Context,
        title: String,
        category: ExploreCategory,
        isolatedBitmap: Bitmap,
        rawBitmap: Bitmap,
        meshData: Pure3dMeshData,
        isolationMode: Pure3dIsolationMode,
        depthScale: Float,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Result<Pair<Saved3dAreaEntity, ExploreKolamEntry>> {
        return runCatching {
            val rootDir = areasRootDir(context)
            val now = System.currentTimeMillis()
            val cleanTitle = title.trim().ifBlank { "3D Scan Model" }.take(44)
            val modelId = "scan3d_${now}_${abs(cleanTitle.hashCode())}"
            val texFile = File(rootDir, "${modelId}_tex.png")
            val rawFile = File(rootDir, "${modelId}_raw.png")
            val meshFile = File(rootDir, "${modelId}_mesh.bin")

            val outIso = if (applyWatermark) {
                KolamRendererBitmap.applyBrandWatermarkToBitmap(isolatedBitmap, watermarkName)
            } else {
                isolatedBitmap
            }
            val outRaw = if (applyWatermark) {
                KolamRendererBitmap.applyBrandWatermarkToBitmap(rawBitmap, watermarkName)
            } else {
                rawBitmap
            }
            try {
                FileOutputStream(texFile).use { fos ->
                    if (!outIso.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        throw IllegalStateException("Could not write isolated 3D texture PNG.")
                    }
                }
                FileOutputStream(rawFile).use { fos ->
                    if (!outRaw.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                        throw IllegalStateException("Could not write clean 3D texture PNG.")
                    }
                }
            } finally {
                if (outIso !== isolatedBitmap) outIso.recycle()
                if (outRaw !== rawBitmap) outRaw.recycle()
            }
            Pure3dMeshCodec.writeToFile(meshData, meshFile).getOrThrow()

            val primaryImagePath = if (isolationMode == Pure3dIsolationMode.FLOATING_OBJECT) {
                texFile.absolutePath
            } else {
                rawFile.absolutePath
            }
            val safeCategory = if (category == ExploreCategory.ALL) ExploreCategory.IMPORTED else category
            val accent = accentPalette[abs(modelId.hashCode()) % accentPalette.size]
            val clampedDepth = depthScale.coerceIn(0.1f, 1.5f)
            val meta = Saved3dAreaMetadata(
                id = modelId,
                title = cleanTitle,
                viewMode = Gadapa3dViewMode.SLAB_3D,
                category = safeCategory,
                imagePath = primaryImagePath,
                createdAt = now,
                accentArgb = accent.toArgb().toLong(),
                aspectRatio = meshData.aspectRatio.coerceIn(0.35f, 3.2f),
                defaultRotationX = 8f,
                defaultRotationY = -18f,
                geometryType = Gadapa3dGeometryType.SCAN_3D,
                reliefDepth = clampedDepth,
                meshPath = meshFile.absolutePath,
                rawImagePath = rawFile.absolutePath,
                isolationMode = isolationMode.storageKey
            )
            val existing = readMetadataList(File(rootDir, METADATA_FILE_NAME))
                .filterNot { it.id == modelId }
            writeMetadataList(File(rootDir, METADATA_FILE_NAME), listOf(meta) + existing)
            val entity = Saved3dAreaEntity.fromMetadata(meta, updatedAt = now)
            entity to toExploreEntry(meta)
        }
    }

    fun loadAllAreas(context: Context): List<ExploreKolamEntry> {
        return loadAllAreasFromRoot(areasRootDir(context))
    }

    fun readLegacyMetadataEntities(context: Context): List<Saved3dAreaEntity> {
        val root = areasRootDir(context)
        val metaFile = File(root, METADATA_FILE_NAME)
        if (!metaFile.exists()) return emptyList()
        return readMetadataList(metaFile)
            .filter { File(it.imagePath).exists() }
            .map { Saved3dAreaEntity.fromMetadata(it) }
    }

    fun loadAllAreasFromRoot(areasRootDir: File): List<ExploreKolamEntry> {
        if (!areasRootDir.exists() || !areasRootDir.isDirectory) return emptyList()
        val metaFile = File(areasRootDir, METADATA_FILE_NAME)
        if (!metaFile.exists()) return emptyList()
        return readMetadataList(metaFile)
            .filter { File(it.imagePath).exists() }
            .sortedByDescending { it.createdAt }
            .map { toExploreEntry(it) }
    }

    fun deleteArea(context: Context, areaId: String): Boolean {
        return deleteAreaFromRoot(areasRootDir(context), areaId)
    }

    fun deleteAreaFromRoot(areasRootDir: File, areaId: String): Boolean {
        if (areaId.isBlank()) return false
        val metaFile = File(areasRootDir, METADATA_FILE_NAME)
        val existing = readMetadataList(metaFile)
        val target = existing.firstOrNull { it.id == areaId }
        val remaining = existing.filterNot { it.id == areaId }
        if (target != null) {
            runCatching { File(target.imagePath).delete() }
            if (target.meshPath.isNotBlank()) runCatching { File(target.meshPath).delete() }
            if (target.rawImagePath.isNotBlank()) runCatching { File(target.rawImagePath).delete() }
        }
        val fallbackPng = File(areasRootDir, "$areaId.png")
        if (fallbackPng.exists()) {
            runCatching { fallbackPng.delete() }
        }
        listOf(
            File(areasRootDir, "${areaId}_tex.png"),
            File(areasRootDir, "${areaId}_raw.png"),
            File(areasRootDir, "${areaId}_mesh.bin")
        ).forEach { file ->
            if (file.exists()) runCatching { file.delete() }
        }
        writeMetadataList(metaFile, remaining)
        return target != null || !fallbackPng.exists()
    }

    private fun writeMetadataList(file: File, items: List<Saved3dAreaMetadata>) {
        val jsonText = buildString {
            append("[\n")
            items.forEachIndexed { idx, item ->
                append("  {\n")
                append("    \"id\": \"${escapeJson(item.id)}\",\n")
                append("    \"title\": \"${escapeJson(item.title)}\",\n")
                append("    \"viewMode\": \"${escapeJson(item.viewMode.storageLabel)}\",\n")
                append("    \"category\": \"${escapeJson(item.category.name)}\",\n")
                append("    \"imagePath\": \"${escapeJson(item.imagePath)}\",\n")
                append("    \"createdAt\": ${item.createdAt},\n")
                append("    \"accentArgb\": ${item.accentArgb},\n")
                append("    \"geometryType\": \"${escapeJson(item.geometryType.name)}\",\n")
                append("    \"reliefDepth\": ${item.reliefDepth},\n")
                append("    \"meshPath\": \"${escapeJson(item.meshPath)}\",\n")
                append("    \"rawImagePath\": \"${escapeJson(item.rawImagePath)}\",\n")
                append("    \"isolationMode\": \"${escapeJson(item.isolationMode)}\"\n")
                append(if (idx == items.lastIndex) "  }\n" else "  },\n")
            }
            append("]")
        }
        val tmp = File(file.parentFile, "$METADATA_FILE_NAME.tmp")
        tmp.writeText(jsonText, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(jsonText, Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun readMetadataList(file: File): List<Saved3dAreaMetadata> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val objectRegex = Regex("\\{(.*?)\\}", RegexOption.DOT_MATCHES_ALL)
            objectRegex.findAll(raw).mapNotNull { match ->
                val obj = match.value
                val id = parseJsonStringField(obj, "id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = parseJsonStringField(obj, "title") ?: "3D Gadapa"
                val viewMode = Gadapa3dViewMode.fromStorageKey(parseJsonStringField(obj, "viewMode"))
                val category = ExploreCategory.fromStorageKey(parseJsonStringField(obj, "category"))
                val imagePath = parseJsonStringField(obj, "imagePath")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val createdAt = parseJsonLongField(obj, "createdAt") ?: 0L
                val accentArgb = parseJsonLongField(obj, "accentArgb") ?: 0xFF7D2E46L
                val geometryType = Gadapa3dGeometryType.fromStorageKey(parseJsonStringField(obj, "geometryType"))
                val reliefDepth = (parseJsonFloatField(obj, "reliefDepth") ?: 0.75f).coerceIn(0f, 1.5f)
                val meshPath = parseJsonStringField(obj, "meshPath").orEmpty()
                val rawImagePath = parseJsonStringField(obj, "rawImagePath").orEmpty()
                val isolationMode = parseJsonStringField(obj, "isolationMode") ?: "FLOATING_OBJECT"
                Saved3dAreaMetadata(
                    id = id,
                    title = title,
                    viewMode = viewMode,
                    category = category,
                    imagePath = imagePath,
                    createdAt = createdAt,
                    accentArgb = accentArgb,
                    geometryType = geometryType,
                    reliefDepth = reliefDepth,
                    meshPath = meshPath,
                    rawImagePath = rawImagePath,
                    isolationMode = isolationMode
                )
            }.toList()
        }.getOrDefault(emptyList())
    }

    private fun escapeJson(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun unescapeJson(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '\\' -> { sb.append('\\'); i += 2 }
                    '"' -> { sb.append('"'); i += 2 }
                    'n' -> { sb.append('\n'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    '/' -> { sb.append('/'); i += 2 }
                    else -> { sb.append(next); i += 2 }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun parseJsonStringField(json: String, key: String): String? {
        val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val match = regex.find(json) ?: return null
        return unescapeJson(match.groupValues[1])
    }

    private fun parseJsonLongField(json: String, key: String): Long? {
        val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private fun parseJsonFloatField(json: String, key: String): Float? {
        val regex = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toFloatOrNull()
    }

    fun toExploreEntry(metadata: Saved3dAreaMetadata): ExploreKolamEntry {
        val design = synthesizeGadapaTraceDesign(
            title = metadata.title,
            category = metadata.category,
            seed = metadata.id.hashCode().toLong(),
            now = metadata.createdAt
        )
        val isPure3d = metadata.meshPath.isNotBlank()
        if (isPure3d) {
            return ExploreKolamEntry(
                id = metadata.id,
                title = metadata.title,
                subtitle = "Pure 3D Model",
                category = metadata.category,
                complexityLabel = "3D Model",
                cardAccentColor = Color(metadata.accentArgb.toInt()),
                isFeatured = false,
                isNewAndComplex = false,
                design = design,
                isUserUploaded = true,
                localFilePath = metadata.imagePath,
                localImagePath = metadata.imagePath,
                sourceType = ExploreUploadSource.PURE_3D_MODEL,
                createdAtMs = metadata.createdAt,
                area3dViewMode = Gadapa3dViewMode.SLAB_3D,
                area3dGeometryType = Gadapa3dGeometryType.SCAN_3D,
                area3dReliefDepth = metadata.reliefDepth.coerceIn(0f, 1.5f),
                pure3dMeshPath = metadata.meshPath,
                pure3dRawImagePath = metadata.rawImagePath.takeIf { it.isNotBlank() },
                pure3dIsolationMode = metadata.isolationMode
            )
        }
        val subtitleLabel = if (metadata.viewMode == Gadapa3dViewMode.SLAB_3D) {
            "${metadata.geometryType.label} · 3D Extruded"
        } else {
            "${metadata.viewMode.storageLabel} · Saved Area"
        }
        return ExploreKolamEntry(
            id = metadata.id,
            title = metadata.title,
            subtitle = subtitleLabel,
            category = metadata.category,
            complexityLabel = "3D Gadapa",
            cardAccentColor = Color(metadata.accentArgb.toInt()),
            isFeatured = false,
            isNewAndComplex = false,
            design = design,
            isUserUploaded = true,
            localFilePath = metadata.imagePath,
            localImagePath = metadata.imagePath,
            sourceType = ExploreUploadSource.GADAPA_3D_AREA,
            createdAtMs = metadata.createdAt,
            area3dViewMode = metadata.viewMode,
            area3dGeometryType = metadata.geometryType,
            area3dReliefDepth = metadata.reliefDepth.coerceIn(0f, 1f)
        )
    }

    private fun synthesizeGadapaTraceDesign(
        title: String,
        category: ExploreCategory,
        seed: Long,
        now: Long
    ): KolamDesign {
        return when (category) {
            ExploreCategory.RANGOLI -> {
                val dots = PrastaramEngine.generateDiamondDots(7)
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Traced from saved 3D Rangoli area",
                    family = GridFamily.DIAMOND,
                    formula = "1-7-1",
                    diamondPeak = 7,
                    dots = dots,
                    openGates = gates,
                    curvature = 0.92f,
                    strokeWidth = 3.5f,
                    colorMode = KolamColorMode.FESTIVAL,
                    chalkGlow = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            ExploreCategory.KOLAM -> {
                val dots = PrastaramEngine.generateSquareDots(5, 5)
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Traced from saved 3D Kolam area",
                    family = GridFamily.SQUARE,
                    formula = "5×5",
                    squareRows = 5,
                    squareCols = 5,
                    dots = dots,
                    openGates = gates,
                    curvature = 0.90f,
                    strokeWidth = 3.5f,
                    colorMode = KolamColorMode.FESTIVAL,
                    chalkGlow = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            else -> {
                val dots = PrastaramEngine.dotsFromRows(listOf(9, 7, 9))
                val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = seed)
                KolamDesign(
                    id = 0L,
                    name = title,
                    description = "Traced from saved 3D Gadapa threshold slab",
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
        }
    }

    private const val MAX_3D_BACKUP_ASSET_BYTES = 6 * 1024 * 1024

    /**
     * Exports all saved 3D Gadapa areas and Pure 3D models (including texture PNGs and binary
     * triangle mesh data) into self-contained payloads for the single-file Google Drive backup.
     */
    fun exportEntitiesForBackup(entities: List<Saved3dAreaEntity>): List<BackedUp3dArea> {
        return entities.mapNotNull { entity ->
            runCatching {
                val primaryFile = File(entity.bitmapPath)
                if (!primaryFile.exists() || !primaryFile.isFile || primaryFile.length() <= 0L || primaryFile.length() > MAX_3D_BACKUP_ASSET_BYTES) {
                    return@runCatching null
                }
                val primaryB64 = Base64.encodeToString(primaryFile.readBytes(), Base64.NO_WRAP)
                val primaryExt = DriveBackupCodec.sanitizeImageExtension(primaryFile.extension.ifBlank { "png" })

                var rawB64 = ""
                var rawExt = "png"
                if (entity.rawImagePath.isNotBlank() && entity.rawImagePath != entity.bitmapPath) {
                    val rawFile = File(entity.rawImagePath)
                    if (rawFile.exists() && rawFile.isFile && rawFile.length() in 1L..MAX_3D_BACKUP_ASSET_BYTES.toLong()) {
                        rawB64 = Base64.encodeToString(rawFile.readBytes(), Base64.NO_WRAP)
                        rawExt = DriveBackupCodec.sanitizeImageExtension(rawFile.extension.ifBlank { "png" })
                    }
                }

                var meshB64 = ""
                if (entity.meshPath.isNotBlank()) {
                    val meshFile = File(entity.meshPath)
                    if (meshFile.exists() && meshFile.isFile && meshFile.length() in 1L..MAX_3D_BACKUP_ASSET_BYTES.toLong()) {
                        meshB64 = Base64.encodeToString(meshFile.readBytes(), Base64.NO_WRAP)
                    }
                }

                BackedUp3dArea(
                    id = DriveBackupCodec.sanitizeFileSegment(entity.id, "area"),
                    title = entity.title,
                    viewMode = entity.viewMode,
                    category = entity.category,
                    accentArgb = entity.accentArgb,
                    aspectRatio = entity.aspectRatio,
                    defaultRotationX = entity.defaultRotationX,
                    defaultRotationY = entity.defaultRotationY,
                    isSlab3dDefault = entity.isSlab3dDefault,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    geometryType = entity.geometryType,
                    reliefDepth = entity.reliefDepth,
                    isolationMode = entity.isolationMode,
                    primaryImageBase64 = primaryB64,
                    primaryImageExt = primaryExt,
                    rawImageBase64 = rawB64,
                    rawImageExt = rawExt,
                    meshBase64 = meshB64
                )
            }.getOrNull()
        }
    }

    /**
     * Restores backed-up 3D Gadapa areas and Pure 3D models into `filesDir/saved_3d_areas/`
     * with strict path confinement and returns the Room entities to upsert.
     */
    fun restoreFromBackup(
        context: Context,
        items: List<BackedUp3dArea>,
        existingIds: Set<String>,
        preferCloudOnConflict: Boolean = false
    ): List<Saved3dAreaEntity> {
        if (items.isEmpty()) return emptyList()
        val rootDir = areasRootDir(context)
        val canonicalRoot = rootDir.canonicalPath + File.separator
        val metaFile = File(rootDir, METADATA_FILE_NAME)
        val existingMetaById = readMetadataList(metaFile).associateBy { it.id }.toMutableMap()
        val restoredEntities = mutableListOf<Saved3dAreaEntity>()

        for (item in items) {
            val safeId = DriveBackupCodec.sanitizeFileSegment(item.id, "area")
            if (safeId in existingIds && !preferCloudOnConflict) continue

            val primaryBytes = runCatching { Base64.decode(item.primaryImageBase64, Base64.DEFAULT) }.getOrNull()
            if (primaryBytes == null || primaryBytes.isEmpty() || primaryBytes.size > MAX_3D_BACKUP_ASSET_BYTES) continue

            val primaryExt = DriveBackupCodec.sanitizeImageExtension(item.primaryImageExt)
            val isPure3d = item.meshBase64.isNotBlank()
            val primaryFile = File(rootDir, if (isPure3d) "${safeId}_tex.$primaryExt" else "$safeId.$primaryExt")
            if (!primaryFile.canonicalPath.startsWith(canonicalRoot)) continue
            runCatching { primaryFile.writeBytes(primaryBytes) }.onFailure { continue }

            var rawPath = ""
            if (item.rawImageBase64.isNotBlank()) {
                val rawBytes = runCatching { Base64.decode(item.rawImageBase64, Base64.DEFAULT) }.getOrNull()
                if (rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= MAX_3D_BACKUP_ASSET_BYTES) {
                    val rawExt = DriveBackupCodec.sanitizeImageExtension(item.rawImageExt)
                    val rawFile = File(rootDir, "${safeId}_raw.$rawExt")
                    if (rawFile.canonicalPath.startsWith(canonicalRoot) && runCatching { rawFile.writeBytes(rawBytes) }.isSuccess) {
                        rawPath = rawFile.absolutePath
                    }
                }
            }

            var meshPath = ""
            if (item.meshBase64.isNotBlank()) {
                val meshBytes = runCatching { Base64.decode(item.meshBase64, Base64.DEFAULT) }.getOrNull()
                if (meshBytes != null && meshBytes.isNotEmpty() && meshBytes.size <= MAX_3D_BACKUP_ASSET_BYTES) {
                    val meshFile = File(rootDir, "${safeId}_mesh.bin")
                    if (meshFile.canonicalPath.startsWith(canonicalRoot) && runCatching { meshFile.writeBytes(meshBytes) }.isSuccess) {
                        meshPath = meshFile.absolutePath
                    }
                }
            }

            val created = item.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            val updated = item.updatedAt.takeIf { it > 0L } ?: created
            val entity = Saved3dAreaEntity(
                id = safeId,
                title = item.title.trim().ifBlank { "3D Scan" }.take(44),
                bitmapPath = primaryFile.absolutePath,
                viewMode = item.viewMode,
                category = item.category,
                accentArgb = item.accentArgb,
                aspectRatio = item.aspectRatio.coerceIn(0.35f, 4.0f),
                defaultRotationX = item.defaultRotationX,
                defaultRotationY = item.defaultRotationY,
                isSlab3dDefault = item.isSlab3dDefault,
                createdAt = created,
                updatedAt = updated,
                geometryType = item.geometryType,
                reliefDepth = item.reliefDepth.coerceIn(0f, 1.5f),
                meshPath = meshPath,
                rawImagePath = rawPath,
                isolationMode = item.isolationMode
            )
            restoredEntities.add(entity)
            existingMetaById[safeId] = entity.toMetadata()
        }

        if (restoredEntities.isNotEmpty()) {
            writeMetadataList(metaFile, existingMetaById.values.sortedByDescending { it.createdAt })
        }
        return restoredEntities
    }
}
