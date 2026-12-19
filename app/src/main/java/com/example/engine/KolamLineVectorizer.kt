package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Converts a cleaned transparent Kolam/Muggulu line-overlay bitmap into ordered, editable
 * vector [FreehandMarkerStroke]s so extracted photos work natively in:
 * - **Learn (Step-by-Step)** animated stroke-by-stroke playback
 * - **Draw Studio (Edit Design)** for erasing, recoloring, reshaping, adding dots/loops, & saving
 * - **Video / PDF Export** and **Google Drive Backup**
 */
object KolamLineVectorizer {

    private const val MAX_TRACE_DIM = 220
    private const val MAX_THIN_ITERATIONS = 18
    private const val MIN_STROKE_PIXELS = 6
    private const val MAX_STROKES = 180
    private const val MAX_POINTS_PER_STROKE = 85

    private val strokeCache = LruCache<String, List<FreehandMarkerStroke>>(16)

    // 8-connected neighbor offsets (ordered clockwise starting from North)
    private val dx8 = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
    private val dy8 = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)

    fun vectorizeFromPath(
        extractedPatternPath: String,
        targetDots: List<DotCoord>,
        primaryColorHex: String = "#F8FAFC",
        preferBorderOrder: Boolean = false
    ): List<FreehandMarkerStroke> {
        val file = File(extractedPatternPath)
        if (!file.exists()) return emptyList()
        val cacheKey = "${file.absolutePath}|${file.lastModified()}|${targetDots.size}|$primaryColorHex|$preferBorderOrder"
        strokeCache.get(cacheKey)?.let { return it }

        val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() ?: return emptyList()
        val result = try {
            vectorizeBitmap(
                source = decoded,
                targetDots = targetDots,
                primaryColorHex = primaryColorHex,
                preferBorderOrder = preferBorderOrder
            )
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
        if (result.isNotEmpty()) {
            strokeCache.put(cacheKey, result)
        }
        return result
    }

    fun vectorizeBitmap(
        source: Bitmap,
        targetDots: List<DotCoord>,
        primaryColorHex: String = "#F8FAFC",
        preferBorderOrder: Boolean = false
    ): List<FreehandMarkerStroke> {
        val origW = source.width
        val origH = source.height
        if (origW <= 2 || origH <= 2) return emptyList()

        val scale = MAX_TRACE_DIM.toFloat() / max(origW, origH).toFloat()
        val w = if (scale < 1f) (origW * scale).roundToInt().coerceAtLeast(16) else origW
        val h = if (scale < 1f) (origH * scale).roundToInt().coerceAtLeast(16) else origH

        val scaled = if (w != origW || h != origH) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source
        }

        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== source && !scaled.isRecycled) scaled.recycle()

        val mask = buildBinaryMask(pixels, w, h)
        var fgCount = 0
        for (b in mask) if (b.toInt() != 0) fgCount++
        if (fgCount < MIN_STROKE_PIXELS) return emptyList()

        // Thin chalk lines down to crisp 1-pixel skeletons while keeping loops intact.
        zhangSuenThinning(mask, w, h)

        // Trace connected 8-neighbor polylines.
        val rawChains = traceSkeletonChains(mask, w, h)
        if (rawChains.isEmpty()) return emptyList()

        // Compute tight foreground bounding box for clean alignment to the dot grid.
        var minPx = Float.MAX_VALUE
        var maxPx = -Float.MAX_VALUE
        var minPy = Float.MAX_VALUE
        var maxPy = -Float.MAX_VALUE
        for (chain in rawChains) {
            for (pt in chain) {
                if (pt.x < minPx) minPx = pt.x
                if (pt.x > maxPx) maxPx = pt.x
                if (pt.y < minPy) minPy = pt.y
                if (pt.y > maxPy) maxPy = pt.y
            }
        }
        val fgW = (maxPx - minPx).coerceAtLeast(1f)
        val fgH = (maxPy - minPy).coerceAtLeast(1f)
        val fgCx = (minPx + maxPx) * 0.5f
        val fgCy = (minPy + maxPy) * 0.5f

        val (targetCx, targetCy, worldScale) = if (targetDots.isNotEmpty()) {
            val dMinX = targetDots.minOf { it.worldX }
            val dMaxX = targetDots.maxOf { it.worldX }
            val dMinY = targetDots.minOf { it.worldY }
            val dMaxY = targetDots.maxOf { it.worldY }
            val spanX = (dMaxX - dMinX + 0.85f).coerceAtLeast(2.4f)
            val spanY = (dMaxY - dMinY + 0.85f).coerceAtLeast(2.4f)
            Triple(
                (dMinX + dMaxX) * 0.5f,
                (dMinY + dMaxY) * 0.5f,
                min(spanX / fgW, spanY / fgH)
            )
        } else {
            val targetSpan = 5.6f
            Triple(0f, 0f, min(targetSpan / fgW, targetSpan / fgH))
        }

        val safeColor = primaryColorHex.takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }
            ?: "#F8FAFC"

        val built = rawChains.mapNotNull { chain ->
            val simplified = simplifyRdp(chain, epsilon = 1.45f)
            if (simplified.size < 2) return@mapNotNull null

            val capped = if (simplified.size > MAX_POINTS_PER_STROKE) {
                resampleUniform(simplified, MAX_POINTS_PER_STROKE)
            } else {
                simplified
            }

            val worldPts = capped.map { pt ->
                GridPoint(
                    x = targetCx + (pt.x - fgCx) * worldScale,
                    y = targetCy + (pt.y - fgCy) * worldScale
                )
            }

            // Compute arc length & discard microscopic noise specks
            var arcLen = 0f
            for (i in 1 until worldPts.size) {
                arcLen += hypot(worldPts[i].x - worldPts[i - 1].x, worldPts[i].y - worldPts[i - 1].y)
            }
            if (arcLen < 0.08f) return@mapNotNull null

            val first = worldPts.first()
            val last = worldPts.last()
            val isClosed = worldPts.size >= 5 && hypot(first.x - last.x, first.y - last.y) < 0.22f

            val avgX = worldPts.sumOf { it.x.toDouble() }.toFloat() / worldPts.size
            val avgY = worldPts.sumOf { it.y.toDouble() }.toFloat() / worldPts.size
            val centerDist = hypot(avgX - targetCx, avgY - targetCy)

            Triple(
                FreehandMarkerStroke(
                    points = worldPts,
                    colorHex = safeColor,
                    widthDp = 6.2f,
                    isClosed = isClosed,
                    brushStyle = MarkerBrushStyle.INK,
                    opacity = 1f
                ),
                arcLen,
                if (preferBorderOrder) avgY * 2f + avgX * 0.25f else centerDist
            )
        }

        // Keep longest/most meaningful strokes if photo was noisy, then order cleanly for Step-by-Step.
        val kept = if (built.size > MAX_STROKES) {
            built.sortedByDescending { it.second }.take(MAX_STROKES)
        } else {
            built
        }

        return kept
            .sortedBy { it.third }
            .map { it.first }
    }

    private fun buildBinaryMask(pixels: IntArray, w: Int, h: Int): ByteArray {
        val size = w * h
        val mask = ByteArray(size)
        var transparentCount = 0
        for (i in 0 until size) {
            if (((pixels[i] ushr 24) and 0xFF) < 200) {
                transparentCount++
            }
        }
        val useAlpha = transparentCount > (size / 20)
        if (useAlpha) {
            for (i in 0 until size) {
                val a = (pixels[i] ushr 24) and 0xFF
                if (a > 72) mask[i] = 1
            }
        } else {
            // Fallback for opaque images: compare luminance against corner background.
            val corners = intArrayOf(0, w - 1, (h - 1) * w, size - 1)
            var cornerSum = 0.0
            for (ci in corners) {
                val p = pixels[ci]
                cornerSum += 0.299 * ((p shr 16) and 0xFF) +
                    0.587 * ((p shr 8) and 0xFF) +
                    0.114 * (p and 0xFF)
            }
            val lightBg = (cornerSum / corners.size) > 128.0
            for (i in 0 until size) {
                val p = pixels[i]
                val lum = 0.299 * ((p shr 16) and 0xFF) +
                    0.587 * ((p shr 8) and 0xFF) +
                    0.114 * (p and 0xFF)
                val isLine = if (lightBg) lum < 165.0 else lum > 95.0
                if (isLine) mask[i] = 1
            }
        }
        // Clear 1px outer frame to keep thinning neighbor lookups bounds-safe.
        for (x in 0 until w) {
            mask[x] = 0
            mask[(h - 1) * w + x] = 0
        }
        for (y in 0 until h) {
            mask[y * w] = 0
            mask[y * w + (w - 1)] = 0
        }
        return mask
    }

    private fun zhangSuenThinning(mask: ByteArray, w: Int, h: Int) {
        val toRemove = IntArray(w * h)
        repeat(MAX_THIN_ITERATIONS) {
            var changed = false
            for (step in 0..1) {
                var removeCount = 0
                for (y in 1 until h - 1) {
                    val row = y * w
                    for (x in 1 until w - 1) {
                        val idx = row + x
                        if (mask[idx].toInt() == 0) continue

                        val p2 = mask[idx - w].toInt()
                        val p3 = mask[idx - w + 1].toInt()
                        val p4 = mask[idx + 1].toInt()
                        val p5 = mask[idx + w + 1].toInt()
                        val p6 = mask[idx + w].toInt()
                        val p7 = mask[idx + w - 1].toInt()
                        val p8 = mask[idx - 1].toInt()
                        val p9 = mask[idx - w - 1].toInt()

                        val neighbors = p2 + p3 + p4 + p5 + p6 + p7 + p8 + p9
                        if (neighbors < 2 || neighbors > 6) continue

                        var transitions = 0
                        if (p2 == 0 && p3 == 1) transitions++
                        if (p3 == 0 && p4 == 1) transitions++
                        if (p4 == 0 && p5 == 1) transitions++
                        if (p5 == 0 && p6 == 1) transitions++
                        if (p6 == 0 && p7 == 1) transitions++
                        if (p7 == 0 && p8 == 1) transitions++
                        if (p8 == 0 && p9 == 1) transitions++
                        if (p9 == 0 && p2 == 1) transitions++
                        if (transitions != 1) continue

                        val cond = if (step == 0) {
                            (p2 * p4 * p6 == 0) && (p4 * p6 * p8 == 0)
                        } else {
                            (p2 * p4 * p8 == 0) && (p2 * p6 * p8 == 0)
                        }
                        if (cond) {
                            toRemove[removeCount++] = idx
                        }
                    }
                }
                if (removeCount > 0) {
                    changed = true
                    for (k in 0 until removeCount) {
                        mask[toRemove[k]] = 0
                    }
                }
            }
            if (!changed) return
        }
    }

    private fun traceSkeletonChains(mask: ByteArray, w: Int, h: Int): List<List<GridPoint>> {
        val visited = BooleanArray(w * h)
        val chains = mutableListOf<List<GridPoint>>()

        fun degree(x: Int, y: Int): Int {
            var count = 0
            for (d in 0 until 8) {
                val nx = x + dx8[d]
                val ny = y + dy8[d]
                if (nx in 0 until w && ny in 0 until h && mask[ny * w + nx].toInt() != 0) {
                    count++
                }
            }
            return count
        }

        fun traceFrom(startX: Int, startY: Int): List<GridPoint> {
            val pts = mutableListOf<GridPoint>()
            var cx = startX
            var cy = startY
            var prevDx = 0f
            var prevDy = 0f

            while (true) {
                val idx = cy * w + cx
                visited[idx] = true
                pts.add(GridPoint(cx.toFloat(), cy.toFloat()))

                // Pick best unvisited 8-neighbor, preferring straightest forward continuation
                var bestNx = -1
                var bestNy = -1
                var bestScore = -Float.MAX_VALUE
                for (d in 0 until 8) {
                    val nx = cx + dx8[d]
                    val ny = cy + dy8[d]
                    if (nx !in 0 until w || ny !in 0 until h) continue
                    val nIdx = ny * w + nx
                    if (mask[nIdx].toInt() == 0 || visited[nIdx]) continue

                    val stepDx = (nx - cx).toFloat()
                    val stepDy = (ny - cy).toFloat()
                    val stepLen = hypot(stepDx, stepDy)
                    val score = if (prevDx == 0f && prevDy == 0f) {
                        // Prefer cardinal steps first for cleaner geometry
                        if (stepDx == 0f || stepDy == 0f) 1f else 0.5f
                    } else {
                        val dot = (prevDx * stepDx + prevDy * stepDy) / stepLen
                        dot - stepLen * 0.05f
                    }
                    if (score > bestScore) {
                        bestScore = score
                        bestNx = nx
                        bestNy = ny
                    }
                }
                if (bestNx == -1) break
                val ndx = (bestNx - cx).toFloat()
                val ndy = (bestNy - cy).toFloat()
                val nLen = hypot(ndx, ndy).coerceAtLeast(1f)
                prevDx = ndx / nLen
                prevDy = ndy / nLen
                cx = bestNx
                cy = bestNy
            }
            return pts
        }

        // Pass 1: start from endpoints (degree == 1) for continuous open curves.
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                if (mask[idx].toInt() == 0 || visited[idx]) continue
                if (degree(x, y) == 1) {
                    val chain = traceFrom(x, y)
                    if (chain.size >= MIN_STROKE_PIXELS) {
                        chains.add(chain)
                    }
                }
            }
        }

        // Pass 2: capture remaining closed loops and junctions.
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                if (mask[idx].toInt() == 0 || visited[idx]) continue
                val chain = traceFrom(x, y)
                if (chain.size >= MIN_STROKE_PIXELS) {
                    chains.add(chain)
                }
            }
        }
        return chains
    }

    private fun simplifyRdp(points: List<GridPoint>, epsilon: Float): List<GridPoint> {
        if (points.size <= 2) return points
        var maxDist = 0f
        var splitIndex = 0
        val start = points.first()
        val end = points.last()

        for (i in 1 until points.lastIndex) {
            val d = perpendicularDistance(points[i], start, end)
            if (d > maxDist) {
                maxDist = d
                splitIndex = i
            }
        }

        return if (maxDist > epsilon) {
            val left = simplifyRdp(points.subList(0, splitIndex + 1), epsilon)
            val right = simplifyRdp(points.subList(splitIndex, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(start, end)
        }
    }

    private fun perpendicularDistance(p: GridPoint, a: GridPoint, b: GridPoint): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        if (dx == 0f && dy == 0f) return hypot(p.x - a.x, p.y - a.y)
        val num = abs(dy * p.x - dx * p.y + b.x * a.y - b.y * a.x)
        return num / hypot(dx, dy)
    }

    private fun resampleUniform(points: List<GridPoint>, targetCount: Int): List<GridPoint> {
        if (points.size <= targetCount || targetCount < 2) return points
        val cumLen = FloatArray(points.size)
        for (i in 1 until points.size) {
            cumLen[i] = cumLen[i - 1] + hypot(points[i].x - points[i - 1].x, points[i].y - points[i - 1].y)
        }
        val total = cumLen.last()
        if (total <= 0.001f) return points.take(targetCount)

        val out = ArrayList<GridPoint>(targetCount)
        out.add(points.first())
        var seg = 0
        for (k in 1 until targetCount - 1) {
            val targetDist = (k.toFloat() / (targetCount - 1).toFloat()) * total
            while (seg < cumLen.lastIndex - 1 && cumLen[seg + 1] < targetDist) {
                seg++
            }
            val segLen = (cumLen[seg + 1] - cumLen[seg]).coerceAtLeast(0.0001f)
            val t = ((targetDist - cumLen[seg]) / segLen).coerceIn(0f, 1f)
            val a = points[seg]
            val b = points[seg + 1]
            out.add(GridPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        }
        out.add(points.last())
        return out
    }
}
