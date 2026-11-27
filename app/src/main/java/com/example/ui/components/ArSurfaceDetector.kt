package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class DetectedSurfaceType(val label: String) {
    SCANNING("Scanning"),
    FLOOR("Floor"),
    WALL("Wall")
}

data class ArSurfaceDetectionResult(
    val surfaceType: DetectedSurfaceType,
    val bestXNorm: Float, // -0.35f..0.35f relative to viewport center
    val bestYNorm: Float, // -0.35f..0.35f relative to viewport center
    val confidence: Float, // 0f..1f
    val suggestedTiltDeg: Float,
    val suggestedScale: Float,
    val statusLabel: String
)

/**
 * Lightweight on-device surface classifier & flat-region locator for AR Kolam placement.
 *
 * Combines:
 * 1) Device gravity/pitch orientation to automatically distinguish Floor (phone angled downward)
 *    vs. Wall/Door (phone held upright) and derive a realistic perspective floor tilt angle.
 * 2) A 5×5 luminance smoothness + edge-clutter scan over live CameraX Y-plane frames or
 *    still bitmaps to locate the cleanest, flattest unobstructed patch to place the Kolam.
 */
object ArSurfaceAnalyzer {

    /**
     * Classifies device gravity vector (gx, gy, gz) in m/s² into Floor vs Wall and computes
     * the natural perspective tilt angle for Floor 3D projection.
     *
     * When the phone is held upright facing a wall: |gy| ~ 9.8, |gz| ~ 0 -> pitchDeg ~ 0° (WALL).
     * When the phone tilts downward toward a floor: gz > 0 (back camera faces floor) -> pitchDeg > 28° (FLOOR).
     */
    fun classifyFromGravity(gx: Float, gy: Float, gz: Float): Pair<DetectedSurfaceType, Float> {
        val planar = hypot(gx.toDouble(), gy.toDouble()).toFloat().coerceAtLeast(0.001f)
        // Positive gz means screen faces up / rear camera points down toward the floor
        val downwardAngleDeg = Math.toDegrees(atan2(gz.toDouble(), planar.toDouble())).toFloat()
        return if (downwardAngleDeg >= 24f) {
            // Looking straight down (90°) -> low perspective tilt (~18°); angled ~35° -> steeper perspective (~60°)
            val perspectiveTilt = (82f - downwardAngleDeg * 0.72f).coerceIn(18f, 68f)
            DetectedSurfaceType.FLOOR to perspectiveTilt
        } else {
            DetectedSurfaceType.WALL to 0f
        }
    }

    /**
     * Analyzes a grayscale luminance grid [luma] (size [gridW] × [gridH], values 0..255)
     * to find the flattest, lowest-clutter surface patch for Kolam placement.
     */
    fun analyzeLuminanceGrid(
        luma: FloatArray,
        gridW: Int,
        gridH: Int,
        surfaceType: DetectedSurfaceType,
        suggestedTiltDeg: Float
    ): ArSurfaceDetectionResult {
        if (luma.size < gridW * gridH || gridW < 5 || gridH < 5) {
            return ArSurfaceDetectionResult(
                surfaceType = surfaceType,
                bestXNorm = 0f,
                bestYNorm = if (surfaceType == DetectedSurfaceType.FLOOR) 0.06f else 0f,
                confidence = 0.5f,
                suggestedTiltDeg = suggestedTiltDeg,
                suggestedScale = 1.0f,
                statusLabel = "${surfaceType.label} Ready"
            )
        }

        val tiles = 5
        val tileW = (gridW / tiles).coerceAtLeast(1)
        val tileH = (gridH / tiles).coerceAtLeast(1)

        var bestScore = -1f
        var bestTx = 2
        var bestTy = 2
        var bestUniformity = 0.5f

        for (ty in 0 until tiles) {
            for (tx in 0 until tiles) {
                val x0 = tx * tileW
                val y0 = ty * tileH
                val x1 = min(gridW - 1, x0 + tileW)
                val y1 = min(gridH - 1, y0 + tileH)

                var sum = 0f
                var sumSq = 0f
                var gradSum = 0f
                var gradCount = 0
                var count = 0

                for (y in y0 until y1) {
                    val rowOff = y * gridW
                    for (x in x0 until x1) {
                        val v = luma[rowOff + x]
                        sum += v
                        sumSq += v * v
                        if (x + 1 < x1 && y + 1 < y1) {
                            val dx = abs(luma[rowOff + x + 1] - v)
                            val dy = abs(luma[rowOff + gridW + x] - v)
                            gradSum += (dx + dy) * 0.5f
                            gradCount++
                        }
                        count++
                    }
                }
                if (count == 0) continue

                val mean = sum / count
                val variance = max(0f, (sumSq / count) - mean * mean)
                val stdDev = sqrt(variance)
                val meanGrad = if (gradCount > 0) gradSum / gradCount else 0f

                // Flatness score: low texture variance + low edge clutter
                val smoothness = (1f - (stdDev / 52f)).coerceIn(0f, 1f)
                val clutterFree = (1f - (meanGrad / 30f)).coerceIn(0f, 1f)
                val flatUniformity = smoothness * 0.62f + clutterFree * 0.38f

                // Penalize pitch-black shadows (< 22) or blown-out glare (> 244)
                val lightingQuality = when {
                    mean < 24f -> (mean / 24f).coerceIn(0.15f, 1f)
                    mean > 244f -> ((255f - mean) / 11f).coerceIn(0.25f, 1f)
                    else -> 1f
                }

                // Gentle compositional preference: lower-center for floors, center for walls
                val idealTx = 2.0f
                val idealTy = if (surfaceType == DetectedSurfaceType.FLOOR) 2.55f else 2.0f
                val distFromIdeal = hypot(tx - idealTx, ty - idealTy) / 3.2f
                val compositionBias = (1f - distFromIdeal * 0.24f).coerceIn(0.65f, 1f)

                val score = flatUniformity * 0.74f + lightingQuality * 0.14f + compositionBias * 0.12f
                if (score > bestScore) {
                    bestScore = score
                    bestTx = tx
                    bestTy = ty
                    bestUniformity = flatUniformity
                }
            }
        }

        // Convert winning tile center into normalized viewport offset relative to center (-0.30..0.30)
        val normX = (((bestTx + 0.5f) / tiles.toFloat()) - 0.5f).coerceIn(-0.30f, 0.30f)
        val normY = (((bestTy + 0.5f) / tiles.toFloat()) - 0.5f).coerceIn(-0.30f, 0.30f)
        val confidence = bestUniformity.coerceIn(0.18f, 0.99f)
        val pct = (confidence * 100).toInt()
        val qualityWord = when {
            confidence >= 0.72f -> "Clear"
            confidence >= 0.48f -> "Flat"
            else -> "Textured"
        }
        val label = "${surfaceType.label} Found · $pct% $qualityWord"

        // Scale slightly conservatively if the clear patch is near an edge
        val edgePenalty = max(abs(normX), abs(normY))
        val suggestedScale = (1.02f - edgePenalty * 0.55f).coerceIn(0.75f, 1.08f)

        return ArSurfaceDetectionResult(
            surfaceType = surfaceType,
            bestXNorm = normX,
            bestYNorm = normY,
            confidence = confidence,
            suggestedTiltDeg = suggestedTiltDeg,
            suggestedScale = suggestedScale,
            statusLabel = label
        )
    }

    /**
     * Downsamples a CameraX Y-plane ByteBuffer into a 30×30 upright luminance grid (accounting for
     * sensor [rotationDegrees]) and runs [analyzeLuminanceGrid].
     */
    fun analyzeYPlaneBuffer(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        rotationDegrees: Int,
        surfaceType: DetectedSurfaceType,
        suggestedTiltDeg: Float
    ): ArSurfaceDetectionResult {
        val gridW = 30
        val gridH = 30
        val luma = FloatArray(gridW * gridH)
        val limit = yBuffer.limit()

        for (gy in 0 until gridH) {
            val vNorm = (gy + 0.5f) / gridH.toFloat()
            for (gx in 0 until gridW) {
                val uNorm = (gx + 0.5f) / gridW.toFloat()
                // Map display (uNorm, vNorm) back to sensor buffer coordinates based on rotation
                val (srcU, srcV) = when (((rotationDegrees % 360) + 360) % 360) {
                    90 -> vNorm to (1f - uNorm)
                    180 -> (1f - uNorm) to (1f - vNorm)
                    270 -> (1f - vNorm) to uNorm
                    else -> uNorm to vNorm
                }
                val sx = (srcU * (width - 1)).toInt().coerceIn(0, width - 1)
                val sy = (srcV * (height - 1)).toInt().coerceIn(0, height - 1)
                val idx = sy * rowStride + sx * pixelStride
                val yVal = if (idx in 0 until limit) (yBuffer.get(idx).toInt() and 0xFF).toFloat() else 128f
                luma[gy * gridW + gx] = yVal
            }
        }
        return analyzeLuminanceGrid(luma, gridW, gridH, surfaceType, suggestedTiltDeg)
    }

    /**
     * Downsamples a static photo / courtyard Bitmap into a 30×30 luminance grid and locates the
     * cleanest flat placement area (also estimates floor vs wall from vertical brightness/texture gradient).
     */
    fun analyzeBitmapSurface(
        bitmap: Bitmap,
        preferredSurface: DetectedSurfaceType? = null
    ): ArSurfaceDetectionResult {
        val gridW = 30
        val gridH = 30
        val luma = FloatArray(gridW * gridH)
        val bw = bitmap.width.coerceAtLeast(1)
        val bh = bitmap.height.coerceAtLeast(1)

        var topVarSum = 0f
        var botVarSum = 0f

        for (gy in 0 until gridH) {
            val sy = ((gy + 0.5f) / gridH * (bh - 1)).toInt().coerceIn(0, bh - 1)
            for (gx in 0 until gridW) {
                val sx = ((gx + 0.5f) / gridW * (bw - 1)).toInt().coerceIn(0, bw - 1)
                val pixel = bitmap.getPixel(sx, sy)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val yVal = 0.299f * r + 0.587f * g + 0.114f * b
                luma[gy * gridW + gx] = yVal
                if (gx > 0) {
                    val diff = abs(yVal - luma[gy * gridW + gx - 1])
                    if (gy < gridH / 2) topVarSum += diff else botVarSum += diff
                }
            }
        }

        val resolvedType = preferredSurface ?: if (botVarSum <= topVarSum * 1.15f) {
            DetectedSurfaceType.FLOOR
        } else {
            DetectedSurfaceType.WALL
        }
        val tilt = if (resolvedType == DetectedSurfaceType.FLOOR) 46f else 0f
        return analyzeLuminanceGrid(luma, gridW, gridH, resolvedType, tilt)
    }
}
