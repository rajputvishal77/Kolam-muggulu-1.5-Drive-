package com.example.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.export.KolamRendererBitmap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Curated Kolam-friendly photo filter presets modeled as 4x5 RGBA color matrices.
 */
enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    CHALK_CRISP("Chalk Crisp"),
    WARM_COURTYARD("Courtyard"),
    VIVID_RANGOLI("Rangoli"),
    TEMPLE_GOLD("Temple Gold"),
    MONO_CONTRAST("Crisp B&W")
}

/**
 * Aspect ratio presets for cropping captured or imported Kolam photos.
 */
enum class PhotoCropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE_1_1("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    LANDSCAPE_4_3("4:3", 4f / 3f),
    WIDE_16_9("16:9", 16f / 9f)
}

/**
 * A single freehand chalk/highlight stroke stored in normalized [0f..1f] coordinates
 * relative to the visible cropped photo frame.
 */
data class PhotoDoodleStroke(
    val points: List<Pair<Float, Float>>,
    val colorArgb: Int,
    val widthFraction: Float = 0.012f
)

/**
 * Complete non-destructive edit specification for the in-app Photo Editor.
 */
data class PhotoEditSpec(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropAspect: PhotoCropAspect = PhotoCropAspect.ORIGINAL,
    val cropZoom: Float = 1f,
    val cropPanX: Float = 0f,
    val cropPanY: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val filterPreset: PhotoFilterPreset = PhotoFilterPreset.ORIGINAL,
    val applyWatermark: Boolean = false,
    val watermarkText: String = AppSettings.DEFAULT_SHARE_WATERMARK,
    val doodleStrokes: List<PhotoDoodleStroke> = emptyList()
) {
    fun sanitized(): PhotoEditSpec = copy(
        rotationDegrees = PhotoEditorEngine.normalizeRotation(rotationDegrees),
        cropZoom = cropZoom.coerceIn(1f, 3f),
        cropPanX = cropPanX.coerceIn(-1f, 1f),
        cropPanY = cropPanY.coerceIn(-1f, 1f),
        brightness = brightness.coerceIn(-0.4f, 0.4f),
        contrast = contrast.coerceIn(0.6f, 1.6f),
        saturation = saturation.coerceIn(0f, 1.8f),
        warmth = warmth.coerceIn(-0.35f, 0.35f)
    )

    fun isModified(defaultWatermark: Boolean = false): Boolean {
        val clean = sanitized()
        return clean.rotationDegrees != 0 ||
            clean.flipHorizontal ||
            clean.flipVertical ||
            clean.cropAspect != PhotoCropAspect.ORIGINAL ||
            abs(clean.cropZoom - 1f) > 0.01f ||
            abs(clean.cropPanX) > 0.005f ||
            abs(clean.cropPanY) > 0.005f ||
            abs(clean.brightness) > 0.005f ||
            abs(clean.contrast - 1f) > 0.005f ||
            abs(clean.saturation - 1f) > 0.005f ||
            abs(clean.warmth) > 0.005f ||
            clean.filterPreset != PhotoFilterPreset.ORIGINAL ||
            clean.applyWatermark != defaultWatermark ||
            clean.doodleStrokes.isNotEmpty()
    }
}

/**
 * Pure integer pixel rectangle produced by [PhotoEditorEngine.computeCropRect].
 */
data class CropRectSpec(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

/**
 * Pure photo processing engine (crop, rotate, flip, color-matrix filters, adjustments,
 * chalk annotation strokes, and optional watermark) plus safe FileProvider sharing.
 */
object PhotoEditorEngine {

    fun normalizeRotation(degrees: Int): Int {
        val mod = ((degrees % 360) + 360) % 360
        return when (mod) {
            in 45 until 135 -> 90
            in 135 until 225 -> 180
            in 225 until 315 -> 270
            else -> 0
        }
    }

    fun computeOrientedDimensions(srcW: Int, srcH: Int, rotationDegrees: Int): Pair<Int, Int> {
        val w = srcW.coerceAtLeast(1)
        val h = srcH.coerceAtLeast(1)
        return when (normalizeRotation(rotationDegrees)) {
            90, 270 -> h to w
            else -> w to h
        }
    }

    fun computeCropRect(
        orientedW: Int,
        orientedH: Int,
        aspect: PhotoCropAspect,
        zoom: Float,
        panX: Float,
        panY: Float
    ): CropRectSpec {
        val w = orientedW.coerceAtLeast(1)
        val h = orientedH.coerceAtLeast(1)
        val clampedZoom = zoom.coerceIn(1f, 3f)
        val clampedPanX = panX.coerceIn(-1f, 1f)
        val clampedPanY = panY.coerceIn(-1f, 1f)

        val baseRatio = w.toFloat() / h.toFloat()
        val targetRatio = aspect.ratio ?: baseRatio

        val baseCropW: Float
        val baseCropH: Float
        if (baseRatio > targetRatio) {
            baseCropH = h.toFloat()
            baseCropW = baseCropH * targetRatio
        } else {
            baseCropW = w.toFloat()
            baseCropH = baseCropW / targetRatio
        }

        val cropW = (baseCropW / clampedZoom).roundToInt().coerceIn(1, w)
        val cropH = (baseCropH / clampedZoom).roundToInt().coerceIn(1, h)

        val maxOffsetX = ((w - cropW) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((h - cropH) / 2f).coerceAtLeast(0f)

        val centerX = w / 2f - clampedPanX * maxOffsetX
        val centerY = h / 2f - clampedPanY * maxOffsetY

        val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, (w - cropW).coerceAtLeast(0))
        val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, (h - cropH).coerceAtLeast(0))

        return CropRectSpec(left = left, top = top, width = cropW, height = cropH)
    }

    /**
     * Returns the 20-element 4x5 RGBA color matrix for a preset alone (for live filter thumbnails).
     */
    fun presetMatrixValues(preset: PhotoFilterPreset): FloatArray = when (preset) {
        PhotoFilterPreset.ORIGINAL -> identityMatrix()
        PhotoFilterPreset.CHALK_CRISP -> floatArrayOf(
            1.16f, 0f, 0f, 0f, 10f,
            0f, 1.16f, 0f, 0f, 10f,
            0f, 0f, 1.18f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.WARM_COURTYARD -> floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.90f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.VIVID_RANGOLI -> {
            val sat = saturationMatrix(1.38f)
            val con = contrastMatrix(1.10f)
            multiplyColorMatrices(con, sat)
        }
        PhotoFilterPreset.TEMPLE_GOLD -> floatArrayOf(
            1.20f, 0.08f, 0f, 0f, 8f,
            0.04f, 1.08f, 0.02f, 0f, 4f,
            0f, 0.02f, 0.82f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        )
        PhotoFilterPreset.MONO_CONTRAST -> {
            val gray = saturationMatrix(0f)
            val con = contrastMatrix(1.26f)
            multiplyColorMatrices(con, gray)
        }
    }

    /**
     * Pure 4x5 RGBA matrix combining preset, saturation, warmth, contrast, and brightness.
     * Compatible with both Compose `ColorMatrix(values)` and Android `android.graphics.ColorMatrix(values)`.
     */
    fun buildCombinedColorMatrixValues(spec: PhotoEditSpec): FloatArray {
        val clean = spec.sanitized()
        var m = presetMatrixValues(clean.filterPreset)

        if (abs(clean.saturation - 1f) > 0.001f) {
            m = multiplyColorMatrices(saturationMatrix(clean.saturation), m)
        }
        if (abs(clean.warmth) > 0.001f) {
            m = multiplyColorMatrices(warmthMatrix(clean.warmth), m)
        }
        if (abs(clean.contrast - 1f) > 0.001f) {
            m = multiplyColorMatrices(contrastMatrix(clean.contrast), m)
        }
        if (abs(clean.brightness) > 0.001f) {
            m = multiplyColorMatrices(brightnessMatrix(clean.brightness), m)
        }
        return m
    }

    fun identityMatrix(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    fun saturationMatrix(sat: Float): FloatArray {
        val s = sat.coerceIn(0f, 2f)
        val inv = 1f - s
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv
        return floatArrayOf(
            r + s, g, b, 0f, 0f,
            r, g + s, b, 0f, 0f,
            r, g, b + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    fun contrastMatrix(contrast: Float): FloatArray {
        val c = contrast.coerceIn(0.4f, 2f)
        val t = (-0.5f * c + 0.5f) * 255f
        return floatArrayOf(
            c, 0f, 0f, 0f, t,
            0f, c, 0f, 0f, t,
            0f, 0f, c, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    }

    fun brightnessMatrix(brightness: Float): FloatArray {
        val offset = brightness.coerceIn(-0.5f, 0.5f) * 255f
        return floatArrayOf(
            1f, 0f, 0f, 0f, offset,
            0f, 1f, 0f, 0f, offset,
            0f, 0f, 1f, 0f, offset,
            0f, 0f, 0f, 1f, 0f
        )
    }

    fun warmthMatrix(warmth: Float): FloatArray {
        val w = warmth.coerceIn(-0.4f, 0.4f)
        val rScale = (1f + w * 0.45f).coerceIn(0.75f, 1.30f)
        val gScale = (1f + w * 0.12f).coerceIn(0.88f, 1.15f)
        val bScale = (1f - w * 0.45f).coerceIn(0.70f, 1.30f)
        return floatArrayOf(
            rScale, 0f, 0f, 0f, 0f,
            0f, gScale, 0f, 0f, 0f,
            0f, 0f, bScale, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    }

    /**
     * Computes `post * pre` for two 4x5 color matrices (applying `pre` first, then `post`).
     */
    fun multiplyColorMatrices(post: FloatArray, pre: FloatArray): FloatArray {
        val out = FloatArray(20)
        for (row in 0 until 4) {
            val rOff = row * 5
            for (col in 0 until 4) {
                out[rOff + col] =
                    post[rOff + 0] * pre[0 * 5 + col] +
                    post[rOff + 1] * pre[1 * 5 + col] +
                    post[rOff + 2] * pre[2 * 5 + col] +
                    post[rOff + 3] * pre[3 * 5 + col]
            }
            out[rOff + 4] =
                post[rOff + 0] * pre[4] +
                post[rOff + 1] * pre[9] +
                post[rOff + 2] * pre[14] +
                post[rOff + 3] * pre[19] +
                post[rOff + 4]
        }
        return out
    }

    /**
     * Renders a full-resolution edited bitmap off the main thread.
     * Caller owns the returned Bitmap; [source] is never recycled by this method.
     */
    fun renderEditedBitmap(
        source: Bitmap,
        spec: PhotoEditSpec,
        maxOutputDim: Int = 2048
    ): Bitmap {
        val clean = spec.sanitized()
        val srcW = source.width.coerceAtLeast(1)
        val srcH = source.height.coerceAtLeast(1)

        // 1. Apply rotation and flips into an oriented bitmap
        val orientedBitmap: Bitmap = if (clean.rotationDegrees == 0 && !clean.flipHorizontal && !clean.flipVertical) {
            source
        } else {
            val matrix = Matrix().apply {
                postTranslate(-srcW / 2f, -srcH / 2f)
                if (clean.rotationDegrees != 0) {
                    postRotate(clean.rotationDegrees.toFloat())
                }
                if (clean.flipHorizontal || clean.flipVertical) {
                    postScale(
                        if (clean.flipHorizontal) -1f else 1f,
                        if (clean.flipVertical) -1f else 1f
                    )
                }
            }
            val (outW, outH) = computeOrientedDimensions(srcW, srcH, clean.rotationDegrees)
            matrix.postTranslate(outW / 2f, outH / 2f)
            val rotated = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val c = Canvas(rotated)
            c.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            rotated
        }

        // 2. Compute crop rect on oriented bitmap and clamp output resolution
        val crop = computeCropRect(
            orientedW = orientedBitmap.width,
            orientedH = orientedBitmap.height,
            aspect = clean.cropAspect,
            zoom = clean.cropZoom,
            panX = clean.cropPanX,
            panY = clean.cropPanY
        )

        val longest = max(crop.width, crop.height)
        val downscale = if (longest > maxOutputDim) maxOutputDim.toFloat() / longest.toFloat() else 1f
        val targetW = (crop.width * downscale).roundToInt().coerceAtLeast(1)
        val targetH = (crop.height * downscale).roundToInt().coerceAtLeast(1)

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // 3. Draw cropped region with combined ColorMatrix adjustments + preset
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix(buildCombinedColorMatrixValues(clean)))
        }
        val srcRect = android.graphics.Rect(
            crop.left,
            crop.top,
            crop.left + crop.width,
            crop.top + crop.height
        )
        val dstRect = android.graphics.Rect(0, 0, targetW, targetH)
        canvas.drawBitmap(orientedBitmap, srcRect, dstRect, paint)

        if (orientedBitmap !== source) {
            orientedBitmap.recycle()
        }

        // 4. Draw user freehand chalk / highlight strokes in normalized crop coordinates
        if (clean.doodleStrokes.isNotEmpty()) {
            val minSide = min(targetW, targetH).toFloat().coerceAtLeast(1f)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            for (stroke in clean.doodleStrokes) {
                if (stroke.points.isEmpty()) continue
                strokePaint.color = stroke.colorArgb
                strokePaint.strokeWidth = (stroke.widthFraction * minSide).coerceAtLeast(2.5f)
                if (stroke.points.size == 1) {
                    val (nx, ny) = stroke.points.first()
                    canvas.drawPoint(nx * targetW, ny * targetH, strokePaint)
                } else {
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(first.first * targetW, first.second * targetH)
                    for (i in 1 until stroke.points.size) {
                        val prev = stroke.points[i - 1]
                        val curr = stroke.points[i]
                        val midX = ((prev.first + curr.first) * 0.5f) * targetW
                        val midY = ((prev.second + curr.second) * 0.5f) * targetH
                        path.quadTo(prev.first * targetW, prev.second * targetH, midX, midY)
                    }
                    val last = stroke.points.last()
                    path.lineTo(last.first * targetW, last.second * targetH)
                    canvas.drawPath(path, strokePaint)
                }
            }
        }

        // 5. Optional brand watermark
        if (clean.applyWatermark) {
            val watermarked = KolamRendererBitmap.applyBrandWatermarkToBitmap(output, clean.watermarkText)
            if (watermarked !== output) {
                output.recycle()
                return watermarked
            }
        }
        return output
    }
}

/**
 * Reliable, zero-permission photo sharing & temporary edited-photo URI helper
 * backed by FileProvider (`cacheDir/exports/`).
 */
object PhotoShareHelper {

    fun writeBitmapToTempUri(
        context: Context,
        bitmap: Bitmap,
        prefix: String = "kolam_edited"
    ): Result<Uri> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(16)
            ?.forEach { runCatching { it.delete() } }

        val cleanPrefix = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "kolam_photo" }
        val file = File(dir, "${cleanPrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                "Failed to encode edited photo"
            }
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        title: String,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Boolean {
        return runCatching {
            val exportBmp = if (applyWatermark) {
                KolamRendererBitmap.applyBrandWatermarkToBitmap(bitmap, watermarkName)
            } else {
                bitmap
            }
            val uri = try {
                writeBitmapToTempUri(context, exportBmp, prefix = title).getOrThrow()
            } finally {
                if (exportBmp !== bitmap) exportBmp.recycle()
            }
            launchImageShareChooser(context, uri, title, watermarkName)
            true
        }.getOrDefault(false)
    }

    fun sharePhotoFile(
        context: Context,
        filePath: String,
        title: String,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Boolean {
        return runCatching {
            val srcFile = File(filePath)
            if (!srcFile.exists()) return false
            val decoded = ExploreUploadStore.decodeSampledBitmapFromFile(filePath, maxDimPx = 2048)
                ?: return false
            try {
                shareBitmap(
                    context = context,
                    bitmap = decoded,
                    title = title,
                    applyWatermark = applyWatermark,
                    watermarkName = watermarkName
                )
            } finally {
                decoded.recycle()
            }
        }.getOrDefault(false)
    }

    fun sharePhotoUri(
        context: Context,
        uri: Uri,
        title: String,
        applyWatermark: Boolean = false,
        watermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK
    ): Boolean {
        return runCatching {
            val decoded = Explore3dAreaStore.decodeOrientedBitmapFromUri(context, uri)
                ?: return false
            try {
                shareBitmap(
                    context = context,
                    bitmap = decoded,
                    title = title,
                    applyWatermark = applyWatermark,
                    watermarkName = watermarkName
                )
            } finally {
                decoded.recycle()
            }
        }.getOrDefault(false)
    }

    fun resolveWatermarkLabel(raw: String): String =
        raw.trim().ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }

    private fun launchImageShareChooser(
        context: Context,
        uri: Uri,
        title: String,
        watermarkName: String
    ) {
        val brand = resolveWatermarkLabel(watermarkName)
        val safeTitle = title.trim().ifBlank { "Kolam Photo" }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$safeTitle — $brand")
            putExtra(Intent.EXTRA_TEXT, "$safeTitle · Captured with $brand")
            clipData = ClipData.newUri(context.contentResolver, safeTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Photo").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }
}
