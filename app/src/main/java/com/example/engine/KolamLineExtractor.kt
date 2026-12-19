package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure Kotlin/Android image processor that isolates Kolam / Muggulu chalk or ink lines
 * from arbitrary real-world photos onto a crisp, transparent RGBA overlay suitable for
 * both the interactive dot-grid tracing canvas and live AR floor/wall projection.
 */
object KolamLineExtractor {

    const val MAX_PREVIEW_DIM = 960
    const val MAX_SAVED_OVERLAY_DIM = 768
    const val MAX_SAVED_PHOTO_DIM = 512

    fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimPx: Int = MAX_PREVIEW_DIM): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxSide = max(info.size.width, info.size.height)
                    if (maxSide > maxDimPx) {
                        val scale = maxDimPx.toFloat() / maxSide.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                var sample = 1
                while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDimPx * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null

                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    runCatching {
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
                scaleDownIfNeeded(applyExifOrientation(decoded, orientation), maxDimPx)
            }
        }.getOrNull()
    }

    /**
     * Automatically guesses whether the input photo has dark ink lines on bright paper
     * (needs inversion to produce luminous white chalk lines for AR) or light chalk lines
     * on a darker floor/terracotta background.
     */
    fun shouldInvertForChalk(source: Bitmap): Boolean {
        val w = source.width
        val h = source.height
        val stepX = max(1, w / 48)
        val stepY = max(1, h / 48)
        var sum = 0.0
        var count = 0
        for (y in 0 until h step stepY) {
            for (x in 0 until w step stepX) {
                val p = source.getPixel(x, y)
                val lum = 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
                sum += lum
                count++
            }
        }
        val avgLum = if (count > 0) sum / count else 128.0
        // Bright background (> 150 avg luminance) usually means paper/screen with dark ink strokes.
        return avgLum > 150.0
    }

    /**
     * Extracts clean Kolam/Muggulu line work onto a transparent background using fast
     * integral-image local background subtraction (adaptive illumination normalization).
     *
     * @param source Input bitmap (ARGB_8888 preferred).
     * @param threshold Normalized threshold 0f..1f (higher = cleaner/stricter lines).
     * @param contrast Edge sharpness multiplier 0.5f..2.5f.
     * @param invert When true, extracts dark strokes against a bright background.
     * @param highContrastWhiteChalk When true, outputs crisp white/ivory lines ideal for AR.
     *                               When false, preserves original vibrant chalk/rangoli colors.
     * @param maxOutputDim Caps output dimensions for snappy preview and tiny backups.
     */
    fun extractLinePattern(
        source: Bitmap,
        threshold: Float = 0.52f,
        contrast: Float = 1.35f,
        invert: Boolean = false,
        highContrastWhiteChalk: Boolean = true,
        maxOutputDim: Int = MAX_SAVED_OVERLAY_DIM
    ): Bitmap {
        val working = if (max(source.width, source.height) > maxOutputDim) {
            val scale = maxOutputDim.toFloat() / max(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).roundToInt().coerceAtLeast(1),
                (source.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }

        val w = working.width
        val h = working.height
        val size = w * h
        val srcPixels = IntArray(size)
        working.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val luma = IntArray(size)
        for (i in 0 until size) {
            val p = srcPixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            luma[i] = (77 * r + 150 * g + 29 * b) shr 8
        }

        // Integral image for fast O(1) local illumination mean estimation.
        val stride = w + 1
        val integral = LongArray(stride * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            val intRow = (y + 1) * stride
            val prevIntRow = y * stride
            for (x in 0 until w) {
                rowSum += luma[rowOff + x]
                integral[intRow + x + 1] = integral[prevIntRow + x + 1] + rowSum
            }
        }

        // Radius covers uneven lighting/shadows without swallowing thick rangoli bands.
        val radius = max(14, min(w, h) / 14)
        // Map threshold (0f..1f) into local luminance delta sensitivity (8..72)
        val deltaCut = (8f + threshold.coerceIn(0f, 1f) * 62f)
        val softBand = (16f / contrast.coerceIn(0.5f, 2.5f)).coerceIn(4f, 36f)
        val invSoftBand = 1f / softBand

        val outPixels = IntArray(size)
        for (y in 0 until h) {
            val y0 = max(0, y - radius)
            val y1 = min(h - 1, y + radius)
            val rowOff = y * w
            val intY0 = y0 * stride
            val intY1 = (y1 + 1) * stride
            for (x in 0 until w) {
                val x0 = max(0, x - radius)
                val x1 = min(w - 1, x + radius)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val sum = integral[intY1 + x1 + 1] -
                    integral[intY0 + x1 + 1] -
                    integral[intY1 + x0] +
                    integral[intY0 + x0]
                val localMean = sum.toFloat() / area.toFloat()

                val idx = rowOff + x
                val pxLum = luma[idx].toFloat()

                // Local contrast score: positive where stroke stands out from surrounding surface.
                val rawDiff = if (invert) (localMean - pxLum) else (pxLum - localMean)

                // Mild global saturation boost for colorful rangoli powders on neutral floors.
                val p = srcPixels[idx]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val chroma = max(r, max(g, b)) - min(r, min(g, b))
                val signal = if (!highContrastWhiteChalk && chroma > 38) {
                    rawDiff + (chroma - 38) * 0.42f
                } else {
                    rawDiff
                }

                val alphaNorm = ((signal - deltaCut) * invSoftBand).coerceIn(0f, 1f)
                // Smoothstep for clean anti-aliased chalk edges
                val smoothAlpha = alphaNorm * alphaNorm * (3f - 2f * alphaNorm)
                val alphaByte = (smoothAlpha * 255f).roundToInt().coerceIn(0, 255)

                if (alphaByte <= 8) {
                    outPixels[idx] = 0
                } else if (highContrastWhiteChalk) {
                    // Pure crisp white chalk with subtle alpha anti-aliasing for AR & dark grids
                    outPixels[idx] = (alphaByte shl 24) or 0x00FFFFFF
                } else {
                    // Preserve original vivid pigment color while stripping background
                    val boost = contrast.coerceIn(0.8f, 1.8f)
                    val outR = (128f + (r - 128f) * boost).roundToInt().coerceIn(0, 255)
                    val outG = (128f + (g - 128f) * boost).roundToInt().coerceIn(0, 255)
                    val outB = (128f + (b - 128f) * boost).roundToInt().coerceIn(0, 255)
                    outPixels[idx] = (alphaByte shl 24) or (outR shl 16) or (outG shl 8) or outB
                }
            }
        }

        if (working !== source && !working.isRecycled) {
            working.recycle()
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Converts an AI-redrawn line art image (often white-on-black or black-on-white) into a
     * crisp transparent-background overlay bitmap.
     */
    fun convertLineArtToTransparent(source: Bitmap, whiteChalkLines: Boolean = true): Bitmap {
        val w = source.width
        val h = source.height
        val size = w * h
        val pixels = IntArray(size)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Check corner pixels to detect whether background is light or dark.
        val cornerIndices = intArrayOf(0, w - 1, (h - 1) * w, size - 1)
        var cornerLumSum = 0.0
        for (ci in cornerIndices) {
            val cp = pixels[ci]
            cornerLumSum += 0.299 * ((cp shr 16) and 0xFF) +
                0.587 * ((cp shr 8) and 0xFF) +
                0.114 * (cp and 0xFF)
        }
        val lightBackground = (cornerLumSum / cornerIndices.size) > 128.0

        val out = IntArray(size)
        for (i in 0 until size) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val lum = (0.299f * r + 0.587f * g + 0.114f * b)
            val inkStrength = if (lightBackground) 255f - lum else lum
            val alphaNorm = ((inkStrength - 28f) / 165f).coerceIn(0f, 1f)
            val alpha = (alphaNorm * 255f).roundToInt().coerceIn(0, 255)
            out[i] = if (alpha <= 6) {
                0
            } else if (whiteChalkLines) {
                (alpha shl 24) or 0x00FFFFFF
            } else {
                (alpha shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Scales a bitmap down proportionally so its longest side is at most [maxDimPx].
     */
    fun scaleDownIfNeeded(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDimPx) return bitmap
        val ratio = maxDimPx.toFloat() / longest.toFloat()
        val dstW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
        if (scaled !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return scaled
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
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return rotated
    }
}
