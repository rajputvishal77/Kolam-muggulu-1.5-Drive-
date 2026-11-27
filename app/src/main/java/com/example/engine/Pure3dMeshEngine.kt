package com.example.engine

import android.graphics.Bitmap
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Controls how a scanned pure 3D model isolates the foreground subject from its background.
 */
enum class Pure3dIsolationMode(val label: String, val storageKey: String) {
    FLOATING_OBJECT("Floating Object", "FLOATING_OBJECT"),
    CLEAN_SURFACE("Clean Surface", "CLEAN_SURFACE");

    companion object {
        fun fromStorageKey(key: String?): Pure3dIsolationMode {
            if (key.isNullOrBlank()) return FLOATING_OBJECT
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) ||
                    it.storageKey.equals(key, ignoreCase = true)
            } ?: FLOATING_OBJECT
        }
    }
}

/**
 * Geometry topology for a [Pure3dMeshData] surface:
 * - [RELIEF_SURFACE]: Single-view 3D depth-displaced surface (e.g., single photo or flat Kolam relief).
 * - [OBJECT_360]: Closed 360° volumetric sculpted 3D object fused from multi-angle captures (A, B, C, D…).
 */
enum class Pure3dMeshTopology(val storageKey: String) {
    RELIEF_SURFACE("RELIEF_SURFACE"),
    OBJECT_360("OBJECT_360");

    companion object {
        fun fromStorageKey(key: String?): Pure3dMeshTopology {
            if (key.isNullOrBlank()) return RELIEF_SURFACE
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) ||
                    it.storageKey.equals(key, ignoreCase = true)
            } ?: RELIEF_SURFACE
        }
    }
}

/**
 * Dense hardware-ready pure 3D triangle mesh (zero slab base, zero walls, zero grid marks).
 *
 * Vertex grid dimensions are `(cols + 1) * (rows + 1)`.
 * - For [Pure3dMeshTopology.RELIEF_SURFACE], [baseHeights] stores normalized Z relief (`0f..1f`).
 * - For [Pure3dMeshTopology.OBJECT_360], [baseHeights] stores normalized radial silhouette profile
 *   (`0f..1f`) wrapped 360° around the vertical Y-axis with closed top & bottom caps.
 */
data class Pure3dMeshData(
    val cols: Int,
    val rows: Int,
    val aspectRatio: Float,
    val depthScaleDefault: Float,
    val isolationModeDefault: Pure3dIsolationMode,
    val baseHeights: FloatArray,
    val isolatedMask: BooleanArray,
    val fullIndices: ShortArray,
    val isolatedIndices: ShortArray,
    val topology: Pure3dMeshTopology = Pure3dMeshTopology.RELIEF_SURFACE
) {
    val vertexCount: Int get() = (cols + 1) * (rows + 1)

    fun indicesFor(mode: Pure3dIsolationMode): ShortArray {
        if (topology == Pure3dMeshTopology.OBJECT_360) {
            return fullIndices
        }
        return if (mode == Pure3dIsolationMode.FLOATING_OBJECT && isolatedIndices.isNotEmpty()) {
            isolatedIndices
        } else {
            fullIndices
        }
    }

    /**
     * Builds an interleaved OpenGL ES 2.0 vertex buffer `[x, y, z, nx, ny, nz, u, v]` (8 floats
     * per vertex) centered at the origin with smooth surface normals scaled by [depthScale].
     */
    fun buildInterleavedVertices(
        depthScale: Float,
        mode: Pure3dIsolationMode = isolationModeDefault
    ): FloatArray {
        return if (topology == Pure3dMeshTopology.OBJECT_360) {
            build360ObjectVertices(depthScale, mode)
        } else {
            buildReliefSurfaceVertices(depthScale)
        }
    }

    private fun build360ObjectVertices(
        depthScale: Float,
        mode: Pure3dIsolationMode
    ): FloatArray {
        val vxCount = cols + 1
        val vzCount = rows + 1
        val safeAspect = aspectRatio.coerceIn(0.28f, 1.85f)

        // Height vs maximum radius reflects the actual captured object proportions
        val halfH = if (safeAspect <= 1f) 0.90f else (0.90f / safeAspect).coerceIn(0.46f, 0.90f)
        val baseMaxRadius = (halfH * safeAspect * 0.92f).coerceIn(0.24f, 0.72f)
        val clampedDepth = depthScale.coerceIn(0.10f, 1.50f)
        // Volume slider scales radial fullness organically (never collapses into a flat 2D card)
        val volumeMultiplier = 0.62f + 0.38f * clampedDepth

        val positionsX = FloatArray(vertexCount)
        val positionsY = FloatArray(vertexCount)
        val positionsZ = FloatArray(vertexCount)

        // Precompute per-row mean radius for smooth cylindrical option
        val rowMeanRadius = FloatArray(vzCount)
        for (rz in 0 until vzCount) {
            var sum = 0f
            for (cx in 0 until cols) {
                sum += baseHeights.getOrElse(rz * vxCount + cx) { 0.5f }.coerceIn(0.08f, 1f)
            }
            rowMeanRadius[rz] = (sum / cols.coerceAtLeast(1).toFloat()).coerceIn(0.08f, 1f)
        }

        val smoothBlend = if (mode == Pure3dIsolationMode.CLEAN_SURFACE) 0.72f else 0.18f

        for (rz in 0 until vzCount) {
            val vNorm = rz.toFloat() / rows.toFloat()
            val yWorld = halfH - vNorm * (halfH * 2f)

            // Smooth rounded dome closure at top (rz == 0..2) and bottom (rz == rows-2..rows)
            val capScale = when {
                rz == 0 || rz == rows -> 0f
                rz == 1 || rz == rows - 1 -> 0.56f
                rz == 2 || rz == rows - 2 -> 0.86f
                else -> 1f
            }

            for (cx in 0 until vxCount) {
                val uNorm = cx.toFloat() / cols.toFloat()
                // Periodic seam: cx == cols wraps exactly onto cx == 0
                val sampleCol = if (cx == cols) 0 else cx
                val idx = rz * vxCount + cx
                val sampleIdx = rz * vxCount + sampleCol

                val rawR = baseHeights.getOrElse(sampleIdx) { 0.5f }.coerceIn(0.08f, 1f)
                val blendedR = rawR * (1f - smoothBlend) + rowMeanRadius[rz] * smoothBlend
                val radius = blendedR * baseMaxRadius * volumeMultiplier * capScale

                val theta = (uNorm * 2.0 * PI).toFloat()
                positionsX[idx] = sin(theta) * radius
                positionsY[idx] = yWorld
                positionsZ[idx] = cos(theta) * radius
            }
        }

        val out = FloatArray(vertexCount * STRIDE_FLOATS)
        for (rz in 0 until vzCount) {
            val vNorm = rz.toFloat() / rows.toFloat()
            val rPrev = (rz - 1).coerceAtLeast(0)
            val rNext = (rz + 1).coerceAtMost(rows)

            for (cx in 0 until vxCount) {
                val uNorm = cx.toFloat() / cols.toFloat()
                val idx = rz * vxCount + cx
                val base = idx * STRIDE_FLOATS

                var nx: Float
                var ny: Float
                var nz: Float
                if (rz == 0) {
                    nx = 0f; ny = 1f; nz = 0f
                } else if (rz == rows) {
                    nx = 0f; ny = -1f; nz = 0f
                } else {
                    val colWrapped = if (cx == cols) 0 else cx
                    val cPrev = (colWrapped - 1 + cols) % cols
                    val cNext = (colWrapped + 1) % cols

                    val iPrevU = rz * vxCount + cPrev
                    val iNextU = rz * vxCount + cNext
                    val iUpV = rPrev * vxCount + colWrapped
                    val iDownV = rNext * vxCount + colWrapped

                    // Tangent along increasing theta (u)
                    val tux = positionsX[iNextU] - positionsX[iPrevU]
                    val tuy = positionsY[iNextU] - positionsY[iPrevU]
                    val tuz = positionsZ[iNextU] - positionsZ[iPrevU]

                    // Tangent pointing upward (-v -> +y)
                    val tvx = positionsX[iUpV] - positionsX[iDownV]
                    val tvy = positionsY[iUpV] - positionsY[iDownV]
                    val tvz = positionsZ[iUpV] - positionsZ[iDownV]

                    // Outward normal = cross(tu, tv)
                    nx = tuy * tvz - tuz * tvy
                    ny = tuz * tvx - tux * tvz
                    nz = tux * tvy - tuy * tvx

                    val len = sqrt(nx * nx + ny * ny + nz * nz)
                    if (len > 1e-5f) {
                        nx /= len; ny /= len; nz /= len
                    } else {
                        val theta = (uNorm * 2.0 * PI).toFloat()
                        nx = sin(theta); ny = 0f; nz = cos(theta)
                    }
                }

                out[base] = positionsX[idx]
                out[base + 1] = positionsY[idx]
                out[base + 2] = positionsZ[idx]
                out[base + 3] = nx
                out[base + 4] = ny
                out[base + 5] = nz
                out[base + 6] = uNorm
                out[base + 7] = vNorm
            }
        }
        return out
    }

    private fun buildReliefSurfaceVertices(depthScale: Float): FloatArray {
        val vxCount = cols + 1
        val vzCount = rows + 1
        val safeAspect = aspectRatio.coerceIn(0.35f, 3.2f)
        val halfW: Float
        val halfH: Float
        if (safeAspect >= 1f) {
            halfW = 0.92f
            halfH = (0.92f / safeAspect).coerceIn(0.34f, 0.92f)
        } else {
            halfH = 0.92f
            halfW = (0.92f * safeAspect).coerceIn(0.34f, 0.92f)
        }

        val clampedDepth = depthScale.coerceIn(0.05f, 1.5f)
        val zAmplitude = 0.44f * clampedDepth

        val positionsX = FloatArray(vertexCount)
        val positionsY = FloatArray(vertexCount)
        val positionsZ = FloatArray(vertexCount)

        for (rz in 0 until vzCount) {
            val vNorm = rz.toFloat() / rows.toFloat()
            val yWorld = halfH - vNorm * (halfH * 2f)
            for (cx in 0 until vxCount) {
                val uNorm = cx.toFloat() / cols.toFloat()
                val xWorld = -halfW + uNorm * (halfW * 2f)
                val idx = rz * vxCount + cx
                val h = baseHeights.getOrElse(idx) { 0f }
                positionsX[idx] = xWorld
                positionsY[idx] = yWorld
                positionsZ[idx] = (h - 0.35f) * zAmplitude
            }
        }

        // Compute smooth vertex normals via central differences across neighboring mesh positions
        val out = FloatArray(vertexCount * STRIDE_FLOATS)
        val stepX = (halfW * 2f) / cols.toFloat()
        val stepY = (halfH * 2f) / rows.toFloat()

        for (rz in 0 until vzCount) {
            val vNorm = rz.toFloat() / rows.toFloat()
            val rPrev = (rz - 1).coerceAtLeast(0)
            val rNext = (rz + 1).coerceAtMost(rows)
            val dySpan = (rNext - rPrev).coerceAtLeast(1) * stepY
            for (cx in 0 until vxCount) {
                val uNorm = cx.toFloat() / cols.toFloat()
                val cPrev = (cx - 1).coerceAtLeast(0)
                val cNext = (cx + 1).coerceAtMost(cols)
                val dxSpan = (cNext - cPrev).coerceAtLeast(1) * stepX

                val idx = rz * vxCount + cx
                val dzdx = (positionsZ[rz * vxCount + cNext] - positionsZ[rz * vxCount + cPrev]) / dxSpan
                val dzdy = (positionsZ[rPrev * vxCount + cx] - positionsZ[rNext * vxCount + cx]) / dySpan

                var nx = -dzdx
                var ny = -dzdy
                var nz = 1f
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= len
                ny /= len
                nz /= len

                val base = idx * STRIDE_FLOATS
                out[base] = positionsX[idx]
                out[base + 1] = positionsY[idx]
                out[base + 2] = positionsZ[idx]
                out[base + 3] = nx
                out[base + 4] = ny
                out[base + 5] = nz
                out[base + 6] = uNorm
                out[base + 7] = vNorm
            }
        }
        return out
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Pure3dMeshData) return false
        return cols == other.cols &&
            rows == other.rows &&
            aspectRatio == other.aspectRatio &&
            depthScaleDefault == other.depthScaleDefault &&
            isolationModeDefault == other.isolationModeDefault &&
            topology == other.topology &&
            baseHeights.contentEquals(other.baseHeights) &&
            isolatedMask.contentEquals(other.isolatedMask) &&
            fullIndices.contentEquals(other.fullIndices) &&
            isolatedIndices.contentEquals(other.isolatedIndices)
    }

    override fun hashCode(): Int {
        var result = cols
        result = 31 * result + rows
        result = 31 * result + aspectRatio.hashCode()
        result = 31 * result + depthScaleDefault.hashCode()
        result = 31 * result + isolationModeDefault.hashCode()
        result = 31 * result + topology.hashCode()
        result = 31 * result + baseHeights.contentHashCode()
        return result
    }

    companion object {
        const val STRIDE_FLOATS = 8
    }
}

/**
 * Per-viewpoint foreground silhouette profile extracted from a single captured camera frame.
 * Used to crop out room backgrounds and sculpt a unified closed 360° 3D object from views A, B, C, D…
 */
data class SubjectSilhouetteProfile(
    val width: Int,
    val height: Int,
    val yTop: Int,
    val yBottom: Int,
    val rowLeftNorm: FloatArray,
    val rowRightNorm: FloatArray,
    val rowRadiusNorm: FloatArray,
    val subjectAspectRatio: Float
)

data class Pure3dReconstructionResult(
    val meshData: Pure3dMeshData,
    val isolatedBitmap: Bitmap,
    val rawBitmap: Bitmap,
    val usedHardwareDepth: Boolean,
    val capturedPointCount: Int = 1
)

/**
 * Represents a single camera viewpoint captured during a multi-point 3D scan (e.g. Point A, B, C, D).
 */
data class Pure3dScanPointCapture(
    val label: String,
    val bitmap: Bitmap,
    val yawDeg: Float,
    val pitchDeg: Float,
    val tx: Float,
    val ty: Float,
    val tz: Float,
    val depthGrid: FloatArray? = null,
    val depthCols: Int = 0,
    val depthRows: Int = 0,
    val usedHardwareDepth: Boolean = false
)

/**
 * Accumulates live ARCore 16-bit metric depth frames and 3D point-cloud projections during a
 * camera sweep so the final reconstructed 3D model reflects true captured depth.
 */
class Pure3dScanAccumulator(
    val gridCols: Int = DEFAULT_SCAN_DEPTH_COLS,
    val gridRows: Int = DEFAULT_SCAN_DEPTH_ROWS
) {
    private val depthSumMeters = FloatArray(gridCols * gridRows)
    private val depthWeight = FloatArray(gridCols * gridRows)
    private val pointDepthSum = FloatArray(gridCols * gridRows)
    private val pointDepthWeight = FloatArray(gridCols * gridRows)

    @Volatile
    var frameCount: Int = 0
        private set

    @Volatile
    var totalPointSamples: Int = 0
        private set

    @Volatile
    var hasMetricDepthFrames: Boolean = false
        private set

    fun reset() {
        depthSumMeters.fill(0f)
        depthWeight.fill(0f)
        pointDepthSum.fill(0f)
        pointDepthWeight.fill(0f)
        frameCount = 0
        totalPointSamples = 0
        hasMetricDepthFrames = false
    }

    fun addDepthGridFrame(normalizedDepthMeters: FloatArray, confidenceWeights: FloatArray) {
        if (normalizedDepthMeters.size < gridCols * gridRows || confidenceWeights.size < gridCols * gridRows) return
        var anyValid = false
        for (i in 0 until gridCols * gridRows) {
            val d = normalizedDepthMeters[i]
            val w = confidenceWeights[i]
            if (d in 0.12f..6.5f && w > 0.05f) {
                depthSumMeters[i] += d * w
                depthWeight[i] += w
                anyValid = true
            }
        }
        if (anyValid) {
            hasMetricDepthFrames = true
            frameCount++
        }
    }

    fun addPointCloudSamples(
        screenU: FloatArray,
        screenV: FloatArray,
        distancesMeters: FloatArray,
        confidences: FloatArray,
        count: Int
    ) {
        val safeCount = count.coerceAtMost(minOf(screenU.size, screenV.size, distancesMeters.size, confidences.size))
        if (safeCount <= 0) return
        var added = 0
        for (i in 0 until safeCount) {
            val u = screenU[i]
            val v = screenV[i]
            val dist = distancesMeters[i]
            val conf = confidences[i]
            if (u in 0f..1f && v in 0f..1f && dist in 0.15f..6.5f && conf > 0.15f) {
                val gx = (u * (gridCols - 1)).roundToInt().coerceIn(0, gridCols - 1)
                val gy = (v * (gridRows - 1)).roundToInt().coerceIn(0, gridRows - 1)
                val idx = gy * gridCols + gx
                pointDepthSum[idx] += dist * conf
                pointDepthWeight[idx] += conf
                added++
            }
        }
        if (added > 0) {
            totalPointSamples += added
            if (!hasMetricDepthFrames) {
                frameCount++
            }
        }
    }

    fun coverageFraction(): Float {
        val activeWeights = if (hasMetricDepthFrames) depthWeight else pointDepthWeight
        var covered = 0
        for (w in activeWeights) {
            if (w > 0.1f) covered++
        }
        return (covered.toFloat() / (gridCols * gridRows).toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Converts accumulated metric distances (nearer camera = higher 3D elevation) into a smoothed
     * normalized relief grid (`0f..1f`) suitable for [Pure3dMeshEngine.reconstructFromBitmap].
     */
    fun buildNormalizedDepthGrid(focusX: Float = 0.5f, focusY: Float = 0.5f): Pair<FloatArray, Boolean>? {
        val useMetric = hasMetricDepthFrames
        val sums = if (useMetric) depthSumMeters else pointDepthSum
        val weights = if (useMetric) depthWeight else pointDepthWeight

        val rawMeters = FloatArray(gridCols * gridRows) { -1f }
        var validCount = 0
        for (i in rawMeters.indices) {
            if (weights[i] > 0.05f) {
                rawMeters[i] = sums[i] / weights[i]
                validCount++
            }
        }
        if (validCount < 8) return null

        // Fill holes cleanly by nearest valid neighbor interpolation
        val filled = rawMeters.copyOf()
        repeat(4) {
            val next = filled.copyOf()
            for (y in 0 until gridRows) {
                for (x in 0 until gridCols) {
                    val idx = y * gridCols + x
                    if (filled[idx] > 0f) continue
                    var s = 0f
                    var c = 0
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val nx = (x + dx).coerceIn(0, gridCols - 1)
                            val ny = (y + dy).coerceIn(0, gridRows - 1)
                            val v = filled[ny * gridCols + nx]
                            if (v > 0f) {
                                s += v
                                c++
                            }
                        }
                    }
                    if (c > 0) next[idx] = s / c
                }
            }
            next.copyInto(filled)
        }

        // Anchor foreground depth near the user's focus point
        val fx = (focusX * (gridCols - 1)).roundToInt().coerceIn(0, gridCols - 1)
        val fy = (focusY * (gridRows - 1)).roundToInt().coerceIn(0, gridRows - 1)
        val centerSamples = ArrayList<Float>(9)
        for (dy in -2..2) {
            for (dx in -2..2) {
                val d = filled[(fy + dy).coerceIn(0, gridRows - 1) * gridCols + (fx + dx).coerceIn(0, gridCols - 1)]
                if (d > 0f) centerSamples.add(d)
            }
        }
        val validAll = filled.filter { it > 0f }.sorted()
        if (validAll.isEmpty()) return null
        val subjectDepth = if (centerSamples.isNotEmpty()) {
            centerSamples.sorted()[centerSamples.size / 2]
        } else {
            validAll[validAll.size / 3]
        }

        val minD = (subjectDepth - 0.55f).coerceAtLeast(validAll.first())
        val maxD = (subjectDepth + 0.70f).coerceAtMost(validAll.last().coerceAtLeast(minD + 0.12f))
        val span = (maxD - minD).coerceAtLeast(0.10f)

        val normalized = FloatArray(gridCols * gridRows) { idx ->
            val d = if (filled[idx] > 0f) filled[idx] else maxD
            // Closer to camera (smaller distance) -> higher 3D elevation (closer to 1.0f)
            (1f - ((d - minD) / span)).coerceIn(0f, 1f)
        }
        return normalized to useMetric
    }

    companion object {
        const val DEFAULT_SCAN_DEPTH_COLS = 48
        const val DEFAULT_SCAN_DEPTH_ROWS = 48
    }
}

/**
 * Pure 3D reconstruction & foreground isolation engine.
 *
 * Converts clean photos or ARCore depth captures into true floating 3D triangle meshes with:
 * - Zero architectural slab base, side walls, or wireframe lines
 * - Background removal into a transparent alpha-masked texture + pruned foreground triangle indices
 * - Compact binary serialization for Explore storage
 */
object Pure3dMeshEngine {

    const val DEFAULT_MESH_COLS = 64
    const val DEFAULT_MESH_ROWS = 64

    fun reconstructFromBitmap(
        sourceBitmap: Bitmap,
        depthGrid: FloatArray? = null,
        depthCols: Int = 0,
        depthRows: Int = 0,
        usedHardwareDepth: Boolean = false,
        focusX: Float = 0.5f,
        focusY: Float = 0.5f,
        isolationMode: Pure3dIsolationMode = Pure3dIsolationMode.FLOATING_OBJECT,
        defaultDepthScale: Float = 0.78f,
        meshCols: Int = DEFAULT_MESH_COLS,
        meshRows: Int = DEFAULT_MESH_ROWS
    ): Pure3dReconstructionResult {
        val rawCopy = scaleForTexture(sourceBitmap, maxDimPx = 1280)
        val segW = 192
        val segH = ((192f / rawCopy.width.coerceAtLeast(1) * rawCopy.height).roundToInt()).coerceIn(96, 256)
        val analysisBmp = Bitmap.createScaledBitmap(rawCopy, segW, segH, true)
        val analysisPixels = IntArray(segW * segH)
        analysisBmp.getPixels(analysisPixels, 0, segW, 0, 0, segW, segH)
        analysisBmp.recycle()

        val (fgAlpha, surfaceHeight) = computeForegroundAlphaAndHeight(
            pixels = analysisPixels,
            width = segW,
            height = segH,
            depthGrid = depthGrid,
            depthCols = depthCols,
            depthRows = depthRows,
            focusX = focusX.coerceIn(0.15f, 0.85f),
            focusY = focusY.coerceIn(0.15f, 0.85f)
        )

        val isolatedBitmap = applyAlphaMaskToBitmap(rawCopy, fgAlpha, segW, segH)
        val meshData = buildMeshFromFields(
            cols = meshCols,
            rows = meshRows,
            aspectRatio = rawCopy.width.toFloat() / rawCopy.height.coerceAtLeast(1).toFloat(),
            fgAlpha = fgAlpha,
            surfaceHeight = surfaceHeight,
            fieldW = segW,
            fieldH = segH,
            depthScaleDefault = defaultDepthScale,
            isolationModeDefault = isolationMode
        )

        return Pure3dReconstructionResult(
            meshData = meshData,
            isolatedBitmap = isolatedBitmap,
            rawBitmap = rawCopy,
            usedHardwareDepth = usedHardwareDepth,
            capturedPointCount = 1
        )
    }

    /**
     * Reconstructs a unified, closed 360° volumetric 3D object from ALL captured multi-point scan
     * viewpoints (Points A, B, C, D…).
     *
     * Instead of pasting duplicate copies of the object side-by-side onto a flat sheet, this:
     * 1. Isolates the foreground subject individually in each viewpoint (A, B, C, D…) and extracts
     *    its vertical bounds and per-row silhouette width profile (e.g., narrow cap/neck, curved waist, wider base).
     * 2. Crops out surrounding room clutter and blends the subject interiors seamlessly around 360°
     *    (`A -> B -> C -> D -> A`) into a continuous cylindrical texture atlas.
     * 3. Builds a closed, watertight 360° sculpted 3D mesh (`Pure3dMeshTopology.OBJECT_360`) with
     *    capped top & bottom ends and zero black alpha holes.
     */
    fun reconstructFromMultiPointScan(
        captures: List<Pure3dScanPointCapture>,
        focusX: Float = 0.5f,
        focusY: Float = 0.5f,
        isolationMode: Pure3dIsolationMode = Pure3dIsolationMode.FLOATING_OBJECT,
        defaultDepthScale: Float = 0.90f,
        meshCols: Int = 72,
        meshRows: Int = 56
    ): Pure3dReconstructionResult {
        require(captures.isNotEmpty()) { "At least one scan capture is required" }
        if (captures.size == 1) {
            val single = captures.first()
            return reconstructFromBitmap(
                sourceBitmap = single.bitmap,
                depthGrid = single.depthGrid,
                depthCols = single.depthCols,
                depthRows = single.depthRows,
                usedHardwareDepth = single.usedHardwareDepth,
                focusX = focusX,
                focusY = focusY,
                isolationMode = Pure3dIsolationMode.FLOATING_OBJECT,
                defaultDepthScale = defaultDepthScale,
                meshCols = DEFAULT_MESH_COLS,
                meshRows = DEFAULT_MESH_ROWS
            )
        }

        val targetFrameH = 540
        val preparedFrames = ArrayList<Triple<IntArray, Int, Int>>(captures.size)
        val profiles = ArrayList<SubjectSilhouetteProfile>(captures.size)
        val perViewHeights = ArrayList<Pair<FloatArray, Pair<Int, Int>>>(captures.size)

        val safeFocusX = focusX.coerceIn(0.18f, 0.82f)
        val safeFocusY = focusY.coerceIn(0.18f, 0.82f)

        for (cap in captures) {
            val src = cap.bitmap
            if (src.isRecycled || src.width <= 0 || src.height <= 0) continue
            val scale = targetFrameH.toFloat() / src.height.toFloat()
            val fw = (src.width * scale).roundToInt().coerceIn(96, 640)
            val scaled = if (src.width == fw && src.height == targetFrameH) {
                src
            } else {
                Bitmap.createScaledBitmap(src, fw, targetFrameH, true)
            }
            val px = IntArray(fw * targetFrameH)
            scaled.getPixels(px, 0, fw, 0, 0, fw, targetFrameH)
            if (scaled !== src) scaled.recycle()

            // Run per-frame segmentation at compact analysis resolution so each view isolates cleanly
            val segW = 144
            val segH = ((segW.toFloat() / fw.toFloat()) * targetFrameH).roundToInt().coerceIn(96, 220)
            val segPx = downsamplePixelsNearest(px, fw, targetFrameH, segW, segH)
            val (fgAlpha, surfaceHeight) = computeForegroundAlphaAndHeight(
                pixels = segPx,
                width = segW,
                height = segH,
                depthGrid = cap.depthGrid,
                depthCols = cap.depthCols,
                depthRows = cap.depthRows,
                focusX = safeFocusX,
                focusY = safeFocusY
            )
            val silhouette = extractSubjectSilhouette(
                fgAlpha = fgAlpha,
                width = segW,
                height = segH,
                focusX = safeFocusX,
                focusY = safeFocusY
            )
            preparedFrames.add(Triple(px, fw, targetFrameH))
            profiles.add(silhouette)
            perViewHeights.add(surfaceHeight to (segW to segH))
        }

        if (preparedFrames.size <= 1) {
            val single = captures.first()
            return reconstructFromBitmap(
                sourceBitmap = single.bitmap,
                depthGrid = single.depthGrid,
                depthCols = single.depthCols,
                depthRows = single.depthRows,
                usedHardwareDepth = single.usedHardwareDepth,
                focusX = focusX,
                focusY = focusY,
                isolationMode = Pure3dIsolationMode.FLOATING_OBJECT,
                defaultDepthScale = defaultDepthScale
            )
        }

        val anyHwDepth = captures.any { it.usedHardwareDepth }
        val built = build360ObjectAtlasAndMesh(
            frames = preparedFrames,
            profiles = profiles,
            viewHeights = perViewHeights,
            meshCols = meshCols,
            meshRows = meshRows,
            depthScaleDefault = defaultDepthScale,
            isolationModeDefault = isolationMode
        )

        val atlasBitmap = Bitmap.createBitmap(built.atlasW, built.atlasH, Bitmap.Config.ARGB_8888).apply {
            setPixels(built.atlasPixels, 0, built.atlasW, 0, 0, built.atlasW, built.atlasH)
        }
        val finalTexture = scaleForTexture(atlasBitmap, maxDimPx = 1440)
        if (finalTexture !== atlasBitmap) atlasBitmap.recycle()
        val isolatedCopy = finalTexture.copy(Bitmap.Config.ARGB_8888, false)

        return Pure3dReconstructionResult(
            meshData = built.meshData,
            isolatedBitmap = isolatedCopy,
            rawBitmap = finalTexture,
            usedHardwareDepth = anyHwDepth,
            capturedPointCount = preparedFrames.size
        )
    }

    internal data class Built360Object(
        val atlasPixels: IntArray,
        val atlasW: Int,
        val atlasH: Int,
        val meshData: Pure3dMeshData
    )

    private fun downsamplePixelsNearest(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int
    ): IntArray {
        val out = IntArray(dstW * dstH)
        for (y in 0 until dstH) {
            val sy = ((y + 0.5f) / dstH * srcH).toInt().coerceIn(0, srcH - 1)
            val sRow = sy * srcW
            val dRow = y * dstW
            for (x in 0 until dstW) {
                val sx = ((x + 0.5f) / dstW * srcW).toInt().coerceIn(0, srcW - 1)
                out[dRow + x] = src[sRow + sx]
            }
        }
        return out
    }

    /**
     * Extracts the central foreground object's vertical span `[yTop..yBottom]` and smoothed
     * per-row horizontal silhouette bounds `[rowLeftNorm..rowRightNorm]` + normalized radial
     * profile `rowRadiusNorm` from a single frame's alpha field.
     */
    fun extractSubjectSilhouette(
        fgAlpha: FloatArray,
        width: Int,
        height: Int,
        focusX: Float = 0.5f,
        focusY: Float = 0.5f
    ): SubjectSilhouetteProfile {
        val fx = (focusX * (width - 1)).roundToInt().coerceIn(0, width - 1)
        val leftRaw = FloatArray(height)
        val rightRaw = FloatArray(height)
        val hasRow = BooleanArray(height)

        val alphaThreshold = 0.42f
        val minSpanPx = max(4, (width * 0.08f).roundToInt())

        for (y in 0 until height) {
            val rowOff = y * width
            // Find the foreground run containing or closest to focusX so side clutter is ignored
            var bestL = -1
            var bestR = -1
            var bestDist = Int.MAX_VALUE
            var x = 0
            while (x < width) {
                if (fgAlpha[rowOff + x] >= alphaThreshold) {
                    val runStart = x
                    while (x < width && fgAlpha[rowOff + x] >= alphaThreshold) x++
                    val runEnd = x - 1
                    val runWidth = runEnd - runStart + 1
                    if (runWidth >= minSpanPx) {
                        val dist = when {
                            fx in runStart..runEnd -> 0
                            fx < runStart -> runStart - fx
                            else -> fx - runEnd
                        }
                        if (dist < bestDist || (dist == bestDist && runWidth > (bestR - bestL + 1))) {
                            bestDist = dist
                            bestL = runStart
                            bestR = runEnd
                        }
                    }
                } else {
                    x++
                }
            }
            if (bestL >= 0 && bestDist <= (width * 0.28f).roundToInt()) {
                hasRow[y] = true
                leftRaw[y] = bestL.toFloat() / (width - 1).coerceAtLeast(1).toFloat()
                rightRaw[y] = bestR.toFloat() / (width - 1).coerceAtLeast(1).toFloat()
            }
        }

        // Determine contiguous vertical span around focusY
        val fy = (focusY * (height - 1)).roundToInt().coerceIn(0, height - 1)
        var yTop = (height * 0.08f).roundToInt()
        var yBot = (height * 0.92f).roundToInt()
        val firstValid = hasRow.indexOfFirst { it }
        val lastValid = hasRow.indexOfLast { it }
        if (firstValid >= 0 && lastValid > firstValid + (height * 0.14f).roundToInt()) {
            // Walk up/down from nearest valid row to focusY allowing tiny gaps
            var anchor = fy
            if (!hasRow[anchor]) {
                var bestD = Int.MAX_VALUE
                for (y in firstValid..lastValid) {
                    if (hasRow[y] && abs(y - fy) < bestD) {
                        bestD = abs(y - fy)
                        anchor = y
                    }
                }
            }
            var topCursor = anchor
            var gap = 0
            while (topCursor > 0) {
                topCursor--
                if (hasRow[topCursor]) gap = 0 else gap++
                if (gap > max(3, height / 18)) {
                    topCursor += gap
                    break
                }
            }
            var botCursor = anchor
            gap = 0
            while (botCursor < height - 1) {
                botCursor++
                if (hasRow[botCursor]) gap = 0 else gap++
                if (gap > max(3, height / 18)) {
                    botCursor -= gap
                    break
                }
            }
            if (botCursor - topCursor >= (height * 0.16f).roundToInt()) {
                yTop = topCursor.coerceIn(0, height - 2)
                yBot = botCursor.coerceIn(yTop + 1, height - 1)
            }
        }

        // Fill any missing rows inside [yTop..yBot] by nearest valid neighbor
        val fallbackL = (focusX - 0.24f).coerceIn(0.08f, 0.45f)
        val fallbackR = (focusX + 0.24f).coerceIn(0.55f, 0.92f)
        for (y in yTop..yBot) {
            if (!hasRow[y]) {
                var foundL = fallbackL
                var foundR = fallbackR
                for (d in 1 until height) {
                    val up = y - d
                    val dn = y + d
                    if (up >= yTop && hasRow[up]) {
                        foundL = leftRaw[up]; foundR = rightRaw[up]; break
                    }
                    if (dn <= yBot && hasRow[dn]) {
                        foundL = leftRaw[dn]; foundR = rightRaw[dn]; break
                    }
                }
                leftRaw[y] = foundL
                rightRaw[y] = foundR
            }
        }

        // Smooth left/right edges vertically to eliminate jitter while keeping shape features (neck, waist, base)
        val rowCount = (yBot - yTop + 1).coerceAtLeast(2)
        val smoothL = FloatArray(rowCount)
        val smoothR = FloatArray(rowCount)
        val smoothRadius = FloatArray(rowCount)
        val win = max(2, rowCount / 22)

        var maxSpan = 0.01f
        for (i in 0 until rowCount) {
            var sumL = 0f
            var sumR = 0f
            var wSum = 0f
            for (d in -win..win) {
                val r = (yTop + i + d).coerceIn(yTop, yBot)
                val w = (win + 1 - abs(d)).toFloat()
                sumL += leftRaw[r] * w
                sumR += rightRaw[r] * w
                wSum += w
            }
            val l = (sumL / wSum).coerceIn(0.02f, 0.88f)
            val r = (sumR / wSum).coerceIn(l + 0.08f, 0.98f)
            // Inset 4% on both sides when sampling texture so background fringe stays out
            val span = (r - l).coerceAtLeast(0.08f)
            val inset = span * 0.04f
            smoothL[i] = (l + inset).coerceIn(0.02f, 0.94f)
            smoothR[i] = (r - inset).coerceIn(smoothL[i] + 0.06f, 0.98f)
            if (span > maxSpan) maxSpan = span
        }

        var meanWidthNorm = 0f
        for (i in 0 until rowCount) {
            val span = (smoothR[i] - smoothL[i]).coerceAtLeast(0.06f)
            meanWidthNorm += span
            smoothRadius[i] = (span / maxSpan).coerceIn(0.18f, 1.0f)
        }
        meanWidthNorm /= rowCount.toFloat()

        val subjectHeightPx = rowCount.toFloat()
        val subjectMaxWidthPx = maxSpan * width.toFloat()
        val subjectAspect = (subjectMaxWidthPx / subjectHeightPx.coerceAtLeast(1f)).coerceIn(0.28f, 1.80f)

        return SubjectSilhouetteProfile(
            width = width,
            height = height,
            yTop = yTop,
            yBottom = yBot,
            rowLeftNorm = smoothL,
            rowRightNorm = smoothR,
            rowRadiusNorm = smoothRadius,
            subjectAspectRatio = subjectAspect
        )
    }

    /**
     * Pure-JVM testable 360° volumetric object builder.
     *
     * Maps all captured viewpoints (A, B, C, D…) cleanly around 360° of a SINGLE unified object
     * (cropping each frame strictly to the subject silhouette so there are zero room-background
     * strips and zero side-by-side duplicate copies), and produces a closed watertight
     * [Pure3dMeshTopology.OBJECT_360] mesh.
     */
    internal fun build360ObjectAtlasAndMesh(
        frames: List<Triple<IntArray, Int, Int>>,
        profiles: List<SubjectSilhouetteProfile>,
        viewHeights: List<Pair<FloatArray, Pair<Int, Int>>>,
        meshCols: Int = 72,
        meshRows: Int = 56,
        depthScaleDefault: Float = 0.90f,
        isolationModeDefault: Pure3dIsolationMode = Pure3dIsolationMode.FLOATING_OBJECT
    ): Built360Object {
        val viewCount = frames.size.coerceAtLeast(2)
        val atlasW = (viewCount * 240).coerceIn(512, 1280)
        val atlasH = 540
        val atlasPixels = IntArray(atlasW * atlasH)

        // Blend consecutive views smoothly across periodic 360° boundaries (A->B->C->D->A)
        val overlapHalfSector = 0.28f // overlap fraction inside each angular sector
        for (y in 0 until atlasH) {
            val v = y.toFloat() / (atlasH - 1).coerceAtLeast(1).toFloat()
            val rowOff = y * atlasW

            for (x in 0 until atlasW) {
                val u = x.toFloat() / atlasW.toFloat() // 0..1 around 360°
                val sectorPos = u * viewCount.toFloat()
                val k0 = sectorPos.toInt().coerceIn(0, viewCount - 1)
                val localT = sectorPos - k0.toFloat() // 0..1 within view k0

                // Sample primary view k0 strictly inside its silhouette bounds at vertical level v
                val (r0, g0, b0) = sampleCroppedSubjectRgb(frames[k0], profiles[k0], localT, v)

                var finalR = r0
                var finalG = g0
                var finalB = b0

                if (localT < overlapHalfSector) {
                    val prevK = (k0 - 1 + viewCount) % viewCount
                    val blendT = localT / overlapHalfSector // 0 at seam, 1 at interior
                    val w0 = 0.5f + 0.5f * (0.5f - 0.5f * cos(blendT * PI).toFloat())
                    val wPrev = 1f - w0
                    val prevLocalU = (1f - (overlapHalfSector - localT) * 0.5f).coerceIn(0f, 1f)
                    val (rp, gp, bp) = sampleCroppedSubjectRgb(frames[prevK], profiles[prevK], prevLocalU, v)
                    finalR = r0 * w0 + rp * wPrev
                    finalG = g0 * w0 + gp * wPrev
                    finalB = b0 * w0 + bp * wPrev
                } else if (localT > 1f - overlapHalfSector) {
                    val nextK = (k0 + 1) % viewCount
                    val blendT = (1f - localT) / overlapHalfSector // 0 at seam, 1 at interior
                    val w0 = 0.5f + 0.5f * (0.5f - 0.5f * cos(blendT * PI).toFloat())
                    val wNext = 1f - w0
                    val nextLocalU = ((overlapHalfSector - (1f - localT)) * 0.5f).coerceIn(0f, 1f)
                    val (rn, gn, bn) = sampleCroppedSubjectRgb(frames[nextK], profiles[nextK], nextLocalU, v)
                    finalR = r0 * w0 + rn * wNext
                    finalG = g0 * w0 + gn * wNext
                    finalB = b0 * w0 + bn * wNext
                }

                val ri = finalR.roundToInt().coerceIn(0, 255)
                val gi = finalG.roundToInt().coerceIn(0, 255)
                val bi = finalB.roundToInt().coerceIn(0, 255)
                atlasPixels[rowOff + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }

        val safeCols = meshCols.coerceIn(24, 96)
        val safeRows = meshRows.coerceIn(20, 80)
        val vxCount = safeCols + 1
        val vzCount = safeRows + 1
        val radiusField = FloatArray(vxCount * vzCount)

        // Fuse per-view silhouette radii & subtle surface relief around 360° with periodic interpolation
        for (rz in 0 until vzCount) {
            val v = rz.toFloat() / safeRows.toFloat()
            for (cx in 0 until safeCols) {
                val u = cx.toFloat() / safeCols.toFloat()
                val pos = u * viewCount.toFloat()
                val k0 = pos.toInt() % viewCount
                val k1 = (k0 + 1) % viewCount
                val frac = pos - pos.toInt().toFloat()
                val smoothFrac = (0.5f - 0.5f * cos(frac * PI).toFloat()).coerceIn(0f, 1f)

                val p0 = profiles[k0]
                val p1 = profiles[k1]
                val r0 = sampleArrayLinear(p0.rowRadiusNorm, v)
                val r1 = sampleArrayLinear(p1.rowRadiusNorm, v)
                val baseSilhouetteR = r0 * (1f - smoothFrac) + r1 * smoothFrac

                // Add subtle local relief modulation from captured depth/shading of the corresponding angle
                val (hField, hDims) = viewHeights[k0]
                val rowIdx = (v * (p0.rowLeftNorm.size - 1)).roundToInt().coerceIn(0, p0.rowLeftNorm.lastIndex)
                val uInFrame = p0.rowLeftNorm[rowIdx] + (p0.rowRightNorm[rowIdx] - p0.rowLeftNorm[rowIdx]) * frac
                val vInFrame = (p0.yTop + v * (p0.yBottom - p0.yTop)) / (p0.height - 1).coerceAtLeast(1).toFloat()
                val localRelief = sampleBilinear(hField, hDims.first, hDims.second, uInFrame, vInFrame)
                val microRelief = (localRelief - 0.5f) * 0.14f

                radiusField[rz * vxCount + cx] = (baseSilhouetteR + microRelief).coerceIn(0.14f, 1.0f)
            }
            // Exact periodic seam copy
            radiusField[rz * vxCount + safeCols] = radiusField[rz * vxCount]
        }

        // Gentle periodic horizontal smoothing so 360° cross-sections are organic and crease-free
        val smoothedRadius = radiusField.copyOf()
        for (rz in 0 until vzCount) {
            val rowOff = rz * vxCount
            for (cx in 0 until safeCols) {
                val cL = (cx - 1 + safeCols) % safeCols
                val cR = (cx + 1) % safeCols
                smoothedRadius[rowOff + cx] = (
                    radiusField[rowOff + cL] * 0.25f +
                        radiusField[rowOff + cx] * 0.50f +
                        radiusField[rowOff + cR] * 0.25f
                    ).coerceIn(0.14f, 1.0f)
            }
            smoothedRadius[rowOff + safeCols] = smoothedRadius[rowOff]
        }

        val cellCount = safeCols * safeRows
        val fullList = ArrayList<Short>(cellCount * 6)
        val isolatedMask = BooleanArray(cellCount) { true }
        for (rz in 0 until safeRows) {
            for (cx in 0 until safeCols) {
                val i00 = (rz * vxCount + cx).toShort()
                val i10 = (rz * vxCount + cx + 1).toShort()
                val i01 = ((rz + 1) * vxCount + cx).toShort()
                val i11 = ((rz + 1) * vxCount + cx + 1).toShort()

                fullList.add(i00)
                fullList.add(i01)
                fullList.add(i11)
                fullList.add(i00)
                fullList.add(i11)
                fullList.add(i10)
            }
        }
        val indices = fullList.toShortArray()
        val avgAspect = profiles.map { it.subjectAspectRatio }.average().toFloat().coerceIn(0.32f, 1.75f)

        val meshData = Pure3dMeshData(
            cols = safeCols,
            rows = safeRows,
            aspectRatio = avgAspect,
            depthScaleDefault = depthScaleDefault.coerceIn(0.1f, 1.5f),
            isolationModeDefault = isolationModeDefault,
            baseHeights = smoothedRadius,
            isolatedMask = isolatedMask,
            fullIndices = indices,
            isolatedIndices = indices,
            topology = Pure3dMeshTopology.OBJECT_360
        )

        return Built360Object(
            atlasPixels = atlasPixels,
            atlasW = atlasW,
            atlasH = atlasH,
            meshData = meshData
        )
    }

    private fun sampleArrayLinear(arr: FloatArray, t: Float): Float {
        if (arr.isEmpty()) return 0.5f
        if (arr.size == 1) return arr[0]
        val pos = t.coerceIn(0f, 1f) * (arr.size - 1)
        val i0 = pos.toInt().coerceIn(0, arr.lastIndex)
        val i1 = (i0 + 1).coerceAtMost(arr.lastIndex)
        val f = pos - i0
        return arr[i0] * (1f - f) + arr[i1] * f
    }

    private fun sampleCroppedSubjectRgb(
        frame: Triple<IntArray, Int, Int>,
        profile: SubjectSilhouetteProfile,
        localU: Float,
        v: Float
    ): Triple<Float, Float, Float> {
        val (px, fw, fh) = frame
        val leftN = sampleArrayLinear(profile.rowLeftNorm, v)
        val rightN = sampleArrayLinear(profile.rowRightNorm, v)
        val uInFrame = (leftN + (rightN - leftN) * localU.coerceIn(0f, 1f)).coerceIn(0f, 1f)
        val yNormTop = profile.yTop.toFloat() / (profile.height - 1).coerceAtLeast(1).toFloat()
        val yNormBot = profile.yBottom.toFloat() / (profile.height - 1).coerceAtLeast(1).toFloat()
        val vInFrame = (yNormTop + (yNormBot - yNormTop) * v.coerceIn(0f, 1f)).coerceIn(0f, 1f)

        val fx = uInFrame * (fw - 1)
        val fy = vInFrame * (fh - 1)
        val x0 = fx.toInt().coerceIn(0, fw - 1)
        val y0 = fy.toInt().coerceIn(0, fh - 1)
        val x1 = (x0 + 1).coerceAtMost(fw - 1)
        val y1 = (y0 + 1).coerceAtMost(fh - 1)
        val tx = fx - x0
        val ty = fy - y0

        val c00 = px[y0 * fw + x0]
        val c10 = px[y0 * fw + x1]
        val c01 = px[y1 * fw + x0]
        val c11 = px[y1 * fw + x1]

        fun lerpChannel(shift: Int): Float {
            val v00 = ((c00 ushr shift) and 0xFF).toFloat()
            val v10 = ((c10 ushr shift) and 0xFF).toFloat()
            val v01 = ((c01 ushr shift) and 0xFF).toFloat()
            val v11 = ((c11 ushr shift) and 0xFF).toFloat()
            val top = v00 + (v10 - v00) * tx
            val bot = v01 + (v11 - v01) * tx
            return top + (bot - top) * ty
        }
        return Triple(lerpChannel(16), lerpChannel(8), lerpChannel(0))
    }

    /**
     * Pure-JVM testable horizontal multi-view stitcher with smooth cosine feather blending
     * across overlapping borders so ALL captured viewpoints (A, B, C, D…) are preserved.
     */
    fun stitchMultiViewPixelFrames(
        frames: List<Triple<IntArray, Int, Int>>,
        overlapFraction: Float = 0.24f
    ): Triple<IntArray, Int, Int> {
        require(frames.isNotEmpty()) { "Frames must not be empty" }
        if (frames.size == 1) {
            val (px, w, h) = frames.first()
            return Triple(px.copyOf(), w, h)
        }
        val safeOverlap = overlapFraction.coerceIn(0.05f, 0.45f)
        val outH = frames.first().third.coerceAtLeast(1)
        val offsetsX = IntArray(frames.size)
        var cursorX = 0
        for (i in frames.indices) {
            offsetsX[i] = cursorX
            val fw = frames[i].second
            val overlapPx = (fw * safeOverlap).roundToInt().coerceIn(1, (fw / 2).coerceAtLeast(1))
            cursorX += if (i == frames.lastIndex) fw else (fw - overlapPx).coerceAtLeast(1)
        }
        val totalW = cursorX.coerceAtLeast(1)

        val rAcc = FloatArray(totalW * outH)
        val gAcc = FloatArray(totalW * outH)
        val bAcc = FloatArray(totalW * outH)
        val wAcc = FloatArray(totalW * outH)

        for (i in frames.indices) {
            val (px, fw, fh) = frames[i]
            val startX = offsetsX[i]
            val overlapPx = (fw * safeOverlap).roundToInt().coerceIn(1, (fw / 2).coerceAtLeast(1))
            val hasLeftOverlap = i > 0
            val hasRightOverlap = i < frames.lastIndex

            for (y in 0 until outH) {
                val srcY = ((y.toFloat() / outH) * fh).toInt().coerceIn(0, fh - 1)
                val rowSrcOffset = srcY * fw
                val rowDstOffset = y * totalW
                for (x in 0 until fw) {
                    val dstX = startX + x
                    if (dstX !in 0 until totalW) continue

                    var w = 1f
                    if (hasLeftOverlap && x < overlapPx) {
                        val t = (x + 0.5f) / overlapPx.toFloat()
                        w *= (0.5f - 0.5f * cos(t * PI).toFloat()).coerceIn(0.01f, 1f)
                    }
                    if (hasRightOverlap && x >= fw - overlapPx) {
                        val t = ((fw - 1 - x) + 0.5f) / overlapPx.toFloat()
                        w *= (0.5f - 0.5f * cos(t * PI).toFloat()).coerceIn(0.01f, 1f)
                    }

                    val c = px[rowSrcOffset + x]
                    val r = ((c ushr 16) and 0xFF).toFloat()
                    val g = ((c ushr 8) and 0xFF).toFloat()
                    val b = (c and 0xFF).toFloat()

                    val dstIdx = rowDstOffset + dstX
                    rAcc[dstIdx] += r * w
                    gAcc[dstIdx] += g * w
                    bAcc[dstIdx] += b * w
                    wAcc[dstIdx] += w
                }
            }
        }

        val outPixels = IntArray(totalW * outH)
        for (idx in outPixels.indices) {
            val w = wAcc[idx]
            if (w > 1e-4f) {
                val r = (rAcc[idx] / w).roundToInt().coerceIn(0, 255)
                val g = (gAcc[idx] / w).roundToInt().coerceIn(0, 255)
                val b = (bAcc[idx] / w).roundToInt().coerceIn(0, 255)
                outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            } else {
                outPixels[idx] = 0xFF1A1A1A.toInt()
            }
        }
        return Triple(outPixels, totalW, outH)
    }

    /**
     * Pure-JVM testable multi-view depth field fusion across all captured points (A, B, C, D…).
     */
    fun fuseMultiViewDepthFields(
        depthGrids: List<FloatArray?>,
        cols: Int,
        rows: Int,
        overlapFraction: Float = 0.24f
    ): Pair<FloatArray, Int> {
        val safeCols = cols.coerceAtLeast(4)
        val safeRows = rows.coerceAtLeast(4)
        val count = depthGrids.size.coerceAtLeast(1)
        if (count == 1) {
            val single = depthGrids.firstOrNull()?.takeIf { it.size >= safeCols * safeRows }
                ?: FloatArray(safeCols * safeRows) { 0.55f }
            return single to safeCols
        }

        val safeOverlap = overlapFraction.coerceIn(0.05f, 0.45f)
        val overlapCols = (safeCols * safeOverlap).roundToInt().coerceIn(1, (safeCols / 2).coerceAtLeast(1))
        val stepCols = (safeCols - overlapCols).coerceAtLeast(1)
        val totalCols = stepCols * (count - 1) + safeCols

        val dAcc = FloatArray(totalCols * safeRows)
        val wAcc = FloatArray(totalCols * safeRows)

        for (i in 0 until count) {
            val grid = depthGrids[i]?.takeIf { it.size >= safeCols * safeRows }
            val startCol = i * stepCols
            val hasLeft = i > 0
            val hasRight = i < count - 1
            for (y in 0 until safeRows) {
                for (x in 0 until safeCols) {
                    var w = 1f
                    if (hasLeft && x < overlapCols) {
                        val t = (x + 0.5f) / overlapCols.toFloat()
                        w *= (0.5f - 0.5f * cos(t * PI).toFloat()).coerceIn(0.01f, 1f)
                    }
                    if (hasRight && x >= safeCols - overlapCols) {
                        val t = ((safeCols - 1 - x) + 0.5f) / overlapCols.toFloat()
                        w *= (0.5f - 0.5f * cos(t * PI).toFloat()).coerceIn(0.01f, 1f)
                    }
                    val depthVal = grid?.get(y * safeCols + x)?.coerceIn(0f, 1f) ?: 0.55f
                    val dstIdx = y * totalCols + (startCol + x)
                    dAcc[dstIdx] += depthVal * w
                    wAcc[dstIdx] += w
                }
            }
        }

        val fused = FloatArray(totalCols * safeRows) { idx ->
            val w = wAcc[idx]
            if (w > 1e-4f) (dAcc[idx] / w).coerceIn(0f, 1f) else 0.55f
        }
        return fused to totalCols
    }

    /**
     * Pure-JVM entry point for computing foreground isolation alpha (`0f..1f`) and surface relief
     * heights (`0f..1f`) from ARGB pixel arrays + optional external depth grid.
     */
    fun computeForegroundAlphaAndHeight(
        pixels: IntArray,
        width: Int,
        height: Int,
        depthGrid: FloatArray? = null,
        depthCols: Int = 0,
        depthRows: Int = 0,
        focusX: Float = 0.5f,
        focusY: Float = 0.5f
    ): Pair<FloatArray, FloatArray> {
        val total = width * height
        if (width <= 2 || height <= 2 || pixels.size < total) {
            return FloatArray(total) { 1f } to FloatArray(total) { 0.5f }
        }

        val rArr = FloatArray(total)
        val gArr = FloatArray(total)
        val bArr = FloatArray(total)
        val luma = FloatArray(total)
        for (i in 0 until total) {
            val c = pixels[i]
            val r = ((c ushr 16) and 0xFF) / 255f
            val g = ((c ushr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            rArr[i] = r
            gArr[i] = g
            bArr[i] = b
            luma[i] = 0.299f * r + 0.587f * g + 0.114f * b
        }

        // 1. Sample 8 border background clusters (4 corners + 4 edge midpoints) so multi-tone rooms
        //    (wall + floor + furniture) are recognized accurately without eating into the subject.
        val clusterAnchors = arrayOf(
            0.05f to 0.05f, 0.50f to 0.04f, 0.95f to 0.05f,
            0.04f to 0.50f, 0.96f to 0.50f,
            0.05f to 0.95f, 0.50f to 0.96f, 0.95f to 0.95f
        )
        val bgClustersR = FloatArray(clusterAnchors.size)
        val bgClustersG = FloatArray(clusterAnchors.size)
        val bgClustersB = FloatArray(clusterAnchors.size)
        val patchR = max(2, min(width, height) / 22)
        for (cIdx in clusterAnchors.indices) {
            val cx = (clusterAnchors[cIdx].first * (width - 1)).roundToInt().coerceIn(0, width - 1)
            val cy = (clusterAnchors[cIdx].second * (height - 1)).roundToInt().coerceIn(0, height - 1)
            var sr = 0f; var sg = 0f; var sb = 0f; var cnt = 0
            for (py in (cy - patchR).coerceAtLeast(0)..(cy + patchR).coerceAtMost(height - 1)) {
                for (px in (cx - patchR).coerceAtLeast(0)..(cx + patchR).coerceAtMost(width - 1)) {
                    val idx = py * width + px
                    sr += rArr[idx]; sg += gArr[idx]; sb += bArr[idx]; cnt++
                }
            }
            if (cnt > 0) {
                bgClustersR[cIdx] = sr / cnt
                bgClustersG[cIdx] = sg / cnt
                bgClustersB[cIdx] = sb / cnt
            }
        }

        // Estimate focus foreground color signature around (focusX, focusY)
        val fxPx = (focusX * (width - 1)).roundToInt().coerceIn(0, width - 1)
        val fyPx = (focusY * (height - 1)).roundToInt().coerceIn(0, height - 1)
        var fgR = 0f
        var fgG = 0f
        var fgB = 0f
        var fgCount = 0
        val radius = max(3, min(width, height) / 14)
        for (y in (fyPx - radius).coerceAtLeast(0)..(fyPx + radius).coerceAtMost(height - 1)) {
            for (x in (fxPx - radius).coerceAtLeast(0)..(fxPx + radius).coerceAtMost(width - 1)) {
                val idx = y * width + x
                fgR += rArr[idx]
                fgG += gArr[idx]
                fgB += bArr[idx]
                fgCount++
            }
        }
        if (fgCount > 0) {
            fgR /= fgCount
            fgG /= fgCount
            fgB /= fgCount
        }
        val fgChroma = maxOf(fgR, fgG, fgB) - minOf(fgR, fgG, fgB)

        val hasDepth = depthGrid != null && depthCols > 1 && depthRows > 1 && depthGrid.size >= depthCols * depthRows
        val focusDepth = if (hasDepth) {
            sampleBilinear(depthGrid!!, depthCols, depthRows, focusX, focusY)
        } else 0.5f

        val rawScore = FloatArray(total)
        val heightOut = FloatArray(total)

        for (y in 0 until height) {
            val ny = y.toFloat() / (height - 1).toFloat()
            val dy = (ny - focusY) / 0.56f
            for (x in 0 until width) {
                val nx = x.toFloat() / (width - 1).toFloat()
                val dx = (nx - focusX) / 0.46f
                val idx = y * width + x

                val pr = rArr[idx]; val pg = gArr[idx]; val pb = bArr[idx]
                var dBgMin = 2f
                for (cIdx in bgClustersR.indices) {
                    val dr = pr - bgClustersR[cIdx]
                    val dg = pg - bgClustersG[cIdx]
                    val db = pb - bgClustersB[cIdx]
                    val d = sqrt(dr * dr + dg * dg + db * db)
                    if (d < dBgMin) dBgMin = d
                }

                val dFg = sqrt(
                    (pr - fgR) * (pr - fgR) +
                        (pg - fgG) * (pg - fgG) +
                        (pb - fgB) * (pb - fgB)
                )
                val fgSimilarity = (1f - dFg * 1.65f).coerceIn(0f, 1f)
                val pixChroma = maxOf(pr, pg, pb) - minOf(pr, pg, pb)
                val chromaBonus = if (fgChroma > 0.14f) (pixChroma * 0.45f) else 0f

                val leftL = luma[y * width + (x - 1).coerceAtLeast(0)]
                val rightL = luma[y * width + (x + 1).coerceAtMost(width - 1)]
                val upL = luma[(y - 1).coerceAtLeast(0) * width + x]
                val downL = luma[(y + 1).coerceAtMost(height - 1) * width + x]
                val edge = (abs(luma[idx] - leftL) + abs(luma[idx] - rightL) +
                    abs(luma[idx] - upL) + abs(luma[idx] - downL)) * 0.25f

                val radialDist = sqrt(dx * dx + dy * dy)
                val spatialPrior = (1f - (radialDist * 0.62f)).coerceIn(0f, 1f)

                val colorContrast = (dBgMin * 1.55f + fgSimilarity * 0.48f + chromaBonus + edge * 0.70f).coerceIn(0f, 1f)

                if (hasDepth) {
                    val dSample = sampleBilinear(depthGrid!!, depthCols, depthRows, nx, ny)
                    val depthSupport = if (dSample >= focusDepth - 0.28f) {
                        ((dSample - (focusDepth - 0.32f)) / 0.36f).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    rawScore[idx] = (depthSupport * 0.52f + colorContrast * 0.30f + spatialPrior * 0.18f).coerceIn(0f, 1f)
                    heightOut[idx] = (dSample * 0.72f + luma[idx] * 0.16f + edge * 0.45f).coerceIn(0f, 1f)
                } else {
                    rawScore[idx] = (colorContrast * 0.62f + spatialPrior * 0.38f).coerceIn(0f, 1f)
                    val relief = luma[idx] * 0.54f + edge * 1.10f + spatialPrior * 0.24f
                    heightOut[idx] = relief.coerceIn(0f, 1f)
                }
            }
        }

        // 2. Border-connected exterior background flood-fill (keeps enclosed interior 100% solid & hole-free)
        val isExteriorBg = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        val bgThreshold = if (hasDepth) 0.38f else 0.36f

        fun tryEnqueueBg(idx: Int) {
            if (!isExteriorBg[idx] && rawScore[idx] < bgThreshold) {
                isExteriorBg[idx] = true
                queue[tail++] = idx
            }
        }
        for (x in 0 until width) {
            tryEnqueueBg(x)
            tryEnqueueBg((height - 1) * width + x)
        }
        for (y in 0 until height) {
            tryEnqueueBg(y * width)
            tryEnqueueBg(y * width + (width - 1))
        }
        while (head < tail) {
            val cur = queue[head++]
            val cx = cur % width
            val cy = cur / width
            if (cx > 0) tryEnqueueBg(cur - 1)
            if (cx + 1 < width) tryEnqueueBg(cur + 1)
            if (cy > 0) tryEnqueueBg(cur - width)
            if (cy + 1 < height) tryEnqueueBg(cur + width)
        }

        val binaryMask = FloatArray(total) { idx ->
            if (isExteriorBg[idx]) 0f else 1f
        }
        // Fallback safety: if segmentation wiped out too much (<12%), softly keep central subject
        val keptFraction = binaryMask.count { it > 0.5f }.toFloat() / total.toFloat()
        if (keptFraction < 0.12f) {
            for (y in 0 until height) {
                val dy = (y.toFloat() / (height - 1) - focusY) / 0.38f
                for (x in 0 until width) {
                    val dx = (x.toFloat() / (width - 1) - focusX) / 0.38f
                    if (dx * dx + dy * dy <= 1f) {
                        binaryMask[y * width + x] = 1f
                    }
                }
            }
        }

        // 3. Smooth alpha border feathering + height field smoothing
        val featheredAlpha = FloatArray(total)
        val smoothedHeight = FloatArray(total)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var aSum = 0f
                var hSum = 0f
                var wSum = 0f
                for (dy in -1..1) {
                    val ny = (y + dy).coerceIn(0, height - 1)
                    for (dx in -1..1) {
                        val nx = (x + dx).coerceIn(0, width - 1)
                        val w = if (dx == 0 && dy == 0) 4f else if (dx == 0 || dy == 0) 2f else 1f
                        val nIdx = ny * width + nx
                        aSum += binaryMask[nIdx] * w
                        hSum += heightOut[nIdx] * w
                        wSum += w
                    }
                }
                featheredAlpha[y * width + x] = (aSum / wSum).coerceIn(0f, 1f)
                smoothedHeight[y * width + x] = (hSum / wSum).coerceIn(0f, 1f)
            }
        }
        // Taper height gently near transparent outer boundaries so floating object silhouette curves cleanly
        for (i in 0 until total) {
            smoothedHeight[i] = (smoothedHeight[i] * (0.25f + 0.75f * featheredAlpha[i])).coerceIn(0f, 1f)
        }

        return featheredAlpha to smoothedHeight
    }

    fun buildMeshFromFields(
        cols: Int,
        rows: Int,
        aspectRatio: Float,
        fgAlpha: FloatArray,
        surfaceHeight: FloatArray,
        fieldW: Int,
        fieldH: Int,
        depthScaleDefault: Float = 0.78f,
        isolationModeDefault: Pure3dIsolationMode = Pure3dIsolationMode.FLOATING_OBJECT
    ): Pure3dMeshData {
        val safeCols = cols.coerceIn(12, 96)
        val safeRows = rows.coerceIn(12, 96)
        val vxCount = safeCols + 1
        val vzCount = safeRows + 1

        val vertexHeights = FloatArray(vxCount * vzCount)
        val vertexAlphas = FloatArray(vxCount * vzCount)

        for (rz in 0 until vzCount) {
            val v = rz.toFloat() / safeRows.toFloat()
            for (cx in 0 until vxCount) {
                val u = cx.toFloat() / safeCols.toFloat()
                val idx = rz * vxCount + cx
                vertexHeights[idx] = sampleBilinear(surfaceHeight, fieldW, fieldH, u, v)
                vertexAlphas[idx] = sampleBilinear(fgAlpha, fieldW, fieldH, u, v)
            }
        }

        val cellCount = safeCols * safeRows
        val isolatedMask = BooleanArray(cellCount)
        val fullList = ArrayList<Short>(cellCount * 6)
        val isolatedList = ArrayList<Short>(cellCount * 6)

        for (rz in 0 until safeRows) {
            for (cx in 0 until safeCols) {
                val i00 = (rz * vxCount + cx).toShort()
                val i10 = (rz * vxCount + cx + 1).toShort()
                val i01 = ((rz + 1) * vxCount + cx).toShort()
                val i11 = ((rz + 1) * vxCount + cx + 1).toShort()

                fullList.add(i00)
                fullList.add(i01)
                fullList.add(i11)
                fullList.add(i00)
                fullList.add(i11)
                fullList.add(i10)

                val maxCornerAlpha = maxOf(
                    vertexAlphas[i00.toInt()],
                    vertexAlphas[i10.toInt()],
                    vertexAlphas[i01.toInt()],
                    vertexAlphas[i11.toInt()]
                )
                val isForegroundCell = maxCornerAlpha >= 0.22f
                isolatedMask[rz * safeCols + cx] = isForegroundCell
                if (isForegroundCell) {
                    isolatedList.add(i00)
                    isolatedList.add(i01)
                    isolatedList.add(i11)
                    isolatedList.add(i00)
                    isolatedList.add(i11)
                    isolatedList.add(i10)
                }
            }
        }

        val finalIsolated = if (isolatedList.isNotEmpty()) isolatedList.toShortArray() else fullList.toShortArray()

        return Pure3dMeshData(
            cols = safeCols,
            rows = safeRows,
            aspectRatio = aspectRatio.coerceIn(0.35f, 3.2f),
            depthScaleDefault = depthScaleDefault.coerceIn(0.1f, 1.5f),
            isolationModeDefault = isolationModeDefault,
            baseHeights = vertexHeights,
            isolatedMask = isolatedMask,
            fullIndices = fullList.toShortArray(),
            isolatedIndices = finalIsolated
        )
    }

    private fun sampleBilinear(field: FloatArray, w: Int, h: Int, u: Float, v: Float): Float {
        if (w <= 0 || h <= 0 || field.isEmpty()) return 0f
        val x = (u.coerceIn(0f, 1f) * (w - 1)).coerceIn(0f, (w - 1).toFloat())
        val y = (v.coerceIn(0f, 1f) * (h - 1)).coerceIn(0f, (h - 1).toFloat())
        val x0 = x.toInt()
        val y0 = y.toInt()
        val x1 = (x0 + 1).coerceAtMost(w - 1)
        val y1 = (y0 + 1).coerceAtMost(h - 1)
        val fx = x - x0
        val fy = y - y0
        val v00 = field[y0 * w + x0]
        val v10 = field[y0 * w + x1]
        val v01 = field[y1 * w + x0]
        val v11 = field[y1 * w + x1]
        val top = v00 + (v10 - v00) * fx
        val bot = v01 + (v11 - v01) * fx
        return top + (bot - top) * fy
    }

    private fun scaleForTexture(source: Bitmap, maxDimPx: Int): Bitmap {
        val maxSide = max(source.width, source.height)
        if (maxSide <= maxDimPx) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = maxDimPx.toFloat() / maxSide.toFloat()
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun applyAlphaMaskToBitmap(
        rawBitmap: Bitmap,
        fgAlpha: FloatArray,
        fieldW: Int,
        fieldH: Int
    ): Bitmap {
        val w = rawBitmap.width
        val h = rawBitmap.height
        val pixels = IntArray(w * h)
        rawBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        for (y in 0 until h) {
            val v = y.toFloat() / (h - 1).coerceAtLeast(1).toFloat()
            for (x in 0 until w) {
                val u = x.toFloat() / (w - 1).coerceAtLeast(1).toFloat()
                val aFactor = sampleBilinear(fgAlpha, fieldW, fieldH, u, v)
                val idx = y * w + x
                val rgb = pixels[idx] and 0x00FFFFFF
                val newAlpha = if (aFactor < 0.14f) {
                    0
                } else {
                    (((aFactor - 0.14f) / 0.86f).coerceIn(0f, 1f) * 255f).roundToInt()
                }
                pixels[idx] = (newAlpha shl 24) or rgb
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }
}

/**
 * Compact binary serializer for [Pure3dMeshData] stored alongside texture PNGs in Explore.
 */
object Pure3dMeshCodec {
    private const val MAGIC_V1 = 0x50334D31 // "P3M1"
    private const val MAGIC_V2 = 0x50334D32 // "P3M2"

    fun writeToFile(mesh: Pure3dMeshData, file: File): Result<File> = runCatching {
        file.parentFile?.mkdirs()
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { out ->
            out.writeInt(MAGIC_V2)
            out.writeInt(mesh.cols)
            out.writeInt(mesh.rows)
            out.writeFloat(mesh.aspectRatio)
            out.writeFloat(mesh.depthScaleDefault)
            out.writeUTF(mesh.isolationModeDefault.storageKey)
            out.writeUTF(mesh.topology.storageKey)

            out.writeInt(mesh.baseHeights.size)
            for (h in mesh.baseHeights) out.writeFloat(h)

            out.writeInt(mesh.isolatedMask.size)
            for (m in mesh.isolatedMask) out.writeBoolean(m)

            out.writeInt(mesh.fullIndices.size)
            for (idx in mesh.fullIndices) out.writeShort(idx.toInt())

            out.writeInt(mesh.isolatedIndices.size)
            for (idx in mesh.isolatedIndices) out.writeShort(idx.toInt())
        }
        file
    }

    fun readFromFile(file: File): Pure3dMeshData? {
        if (!file.exists() || file.length() <= 16L) return null
        return runCatching {
            DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
                val magic = input.readInt()
                if (magic != MAGIC_V1 && magic != MAGIC_V2) return null
                val cols = input.readInt()
                val rows = input.readInt()
                val aspectRatio = input.readFloat()
                val depthScaleDefault = input.readFloat()
                val isolationMode = Pure3dIsolationMode.fromStorageKey(input.readUTF())
                val topology = if (magic == MAGIC_V2) {
                    Pure3dMeshTopology.fromStorageKey(input.readUTF())
                } else {
                    Pure3dMeshTopology.RELIEF_SURFACE
                }

                val hSize = input.readInt()
                val heights = FloatArray(hSize) { input.readFloat() }

                val mSize = input.readInt()
                val mask = BooleanArray(mSize) { input.readBoolean() }

                val fSize = input.readInt()
                val full = ShortArray(fSize) { input.readShort() }

                val iSize = input.readInt()
                val isolated = ShortArray(iSize) { input.readShort() }

                Pure3dMeshData(
                    cols = cols,
                    rows = rows,
                    aspectRatio = aspectRatio,
                    depthScaleDefault = depthScaleDefault,
                    isolationModeDefault = isolationMode,
                    baseHeights = heights,
                    isolatedMask = mask,
                    fullIndices = full,
                    isolatedIndices = isolated,
                    topology = topology
                )
            }
        }.getOrNull()
    }
}
