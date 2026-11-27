package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Contiguous polyline segment of a Kolam loop clipped strictly inside the Learn Box Play region.
 */
data class BoxStrokeRun(
    val points: List<GridPoint>,
    val colorIndex: Int,
    val cumulativeLengths: FloatArray,
    val arcLength: Float,
    val overrideColorHex: String? = null,
    val overrideWidthDp: Float? = null
)

data class BoxPlayPlan(
    val runs: List<BoxStrokeRun>,
    val totalLength: Float
)

object BoxPlayEngine {

    /**
     * Clips all Kolam loop polylines and freehand marker strokes against the screen-aligned focus box centered at
     * (boxCenterX, boxCenterY) with half-extent [boxHalfSizeGrid] (accounting for [rotationDegrees])
     * so Box Play animates ONLY the strokes passing inside the focus square at constant velocity.
     */
    fun buildBoxPlayPlan(
        geometry: KolamGeometry,
        boxCenterX: Float,
        boxCenterY: Float,
        boxHalfSizeGrid: Float,
        rotationDegrees: Float
    ): BoxPlayPlan {
        if ((geometry.loops.isEmpty() && geometry.markerStrokeMetrics.isEmpty()) || boxHalfSizeGrid <= 0.05f) {
            return BoxPlayPlan(emptyList(), 0f)
        }

        val rad = rotationDegrees * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        val half = boxHalfSizeGrid

        fun worldToBoxLocal(p: GridPoint): Pair<Float, Float> {
            val dx = p.x - boxCenterX
            val dy = p.y - boxCenterY
            val lx = dx * cosR - dy * sinR
            val ly = dx * sinR + dy * cosR
            return lx to ly
        }

        fun boxLocalToWorld(lx: Float, ly: Float): GridPoint {
            val dx = lx * cosR + ly * sinR
            val dy = -lx * sinR + ly * cosR
            return GridPoint(boxCenterX + dx, boxCenterY + dy)
        }

        val runs = ArrayList<BoxStrokeRun>()
        var totalLen = 0f

        fun clipPolylineIntoRuns(
            pts: List<GridPoint>,
            colorIndex: Int,
            overrideColorHex: String?,
            overrideWidthDp: Float?
        ) {
            if (pts.size < 2) return
            var currentRun = ArrayList<GridPoint>()

            fun flushRun() {
                if (currentRun.size >= 2) {
                    val cum = FloatArray(currentRun.size)
                    var acc = 0f
                    for (i in 1 until currentRun.size) {
                        acc += hypot(
                            currentRun[i].x - currentRun[i - 1].x,
                            currentRun[i].y - currentRun[i - 1].y
                        )
                        cum[i] = acc
                    }
                    if (acc > 0.002f) {
                        runs.add(
                            BoxStrokeRun(
                                points = currentRun,
                                colorIndex = colorIndex,
                                cumulativeLengths = cum,
                                arcLength = acc,
                                overrideColorHex = overrideColorHex,
                                overrideWidthDp = overrideWidthDp
                            )
                        )
                        totalLen += acc
                    }
                }
                currentRun = ArrayList()
            }

            for (i in 0 until pts.size - 1) {
                val (x0, y0) = worldToBoxLocal(pts[i])
                val (x1, y1) = worldToBoxLocal(pts[i + 1])

                val clipped = clipSegmentLiangBarsky(x0, y0, x1, y1, -half, -half, half, half)
                if (clipped == null) {
                    flushRun()
                } else {
                    val (t0, t1) = clipped
                    val cx0 = x0 + (x1 - x0) * t0
                    val cy0 = y0 + (y1 - y0) * t0
                    val cx1 = x0 + (x1 - x0) * t1
                    val cy1 = y0 + (y1 - y0) * t1

                    val wp0 = boxLocalToWorld(cx0, cy0)
                    val wp1 = boxLocalToWorld(cx1, cy1)

                    if (currentRun.isEmpty()) {
                        currentRun.add(wp0)
                        currentRun.add(wp1)
                    } else {
                        val last = currentRun.last()
                        val gap = hypot(wp0.x - last.x, wp0.y - last.y)
                        if (gap > 0.04f) {
                            flushRun()
                            currentRun.add(wp0)
                            currentRun.add(wp1)
                        } else {
                            if (gap > 0.0005f) currentRun.add(wp0)
                            currentRun.add(wp1)
                        }
                    }

                    // If the segment exited the box before t1 == 1, end the run cleanly
                    if (t1 < 0.9999f) {
                        flushRun()
                    }
                }
            }
            flushRun()
        }

        for (loop in geometry.loops) {
            clipPolylineIntoRuns(
                pts = loop.sampledPoints,
                colorIndex = loop.colorIndex,
                overrideColorHex = null,
                overrideWidthDp = null
            )
        }
        geometry.markerStrokeMetrics.forEachIndexed { idx, marker ->
            clipPolylineIntoRuns(
                pts = marker.sampledPoints,
                colorIndex = geometry.loops.size + idx,
                overrideColorHex = marker.colorHex,
                overrideWidthDp = marker.widthDp
            )
        }

        return BoxPlayPlan(runs, totalLen)
    }

    /**
     * Computes the exact world point of the leading chalk tip at [progress] (0..1) inside [plan].
     */
    fun computeLeadingTip(plan: BoxPlayPlan, progress: Float): GridPoint? {
        if (plan.runs.isEmpty() || plan.totalLength <= 0.001f) return null
        val target = plan.totalLength * progress.coerceIn(0f, 1f)
        var remaining = target
        for (run in plan.runs) {
            if (remaining <= run.arcLength || run === plan.runs.last()) {
                return pointAlongPolyline(run.points, run.cumulativeLengths, remaining.coerceIn(0f, run.arcLength))
            }
            remaining -= run.arcLength
        }
        return plan.runs.last().points.lastOrNull()
    }

    /**
     * Computes the exact world point of the leading chalk tip at [progress] (0..1) across all loops and marker strokes.
     */
    fun computeGlobalLeadingTip(geometry: KolamGeometry, progress: Float): GridPoint? {
        val combined = geometry.combinedDrawLength
        if ((geometry.loops.isEmpty() && geometry.markerStrokeMetrics.isEmpty()) || combined <= 0.001f) return null
        var remaining = combined * progress.coerceIn(0f, 1f)
        for (loop in geometry.loops) {
            if (remaining <= loop.arcLength || (geometry.markerStrokeMetrics.isEmpty() && loop === geometry.loops.last())) {
                return pointAlongPolyline(loop.sampledPoints, loop.cumulativeLengths, remaining.coerceIn(0f, loop.arcLength))
            }
            remaining -= loop.arcLength
        }
        for (marker in geometry.markerStrokeMetrics) {
            if (remaining <= marker.arcLength || marker === geometry.markerStrokeMetrics.last()) {
                return pointAlongPolyline(marker.sampledPoints, marker.cumulativeLengths, remaining.coerceIn(0f, marker.arcLength))
            }
            remaining -= marker.arcLength
        }
        return geometry.markerStrokeMetrics.lastOrNull()?.sampledPoints?.lastOrNull()
            ?: geometry.loops.lastOrNull()?.sampledPoints?.lastOrNull()
    }

    private fun pointAlongPolyline(
        points: List<GridPoint>,
        cumLengths: FloatArray,
        distance: Float
    ): GridPoint? {
        if (points.isEmpty()) return null
        if (points.size == 1 || distance <= 0f) return points.first()
        for (i in 1 until points.size) {
            val segEnd = cumLengths[i]
            if (distance <= segEnd || i == points.size - 1) {
                val segStart = cumLengths[i - 1]
                val segLen = (segEnd - segStart).coerceAtLeast(1e-5f)
                val t = ((distance - segStart) / segLen).coerceIn(0f, 1f)
                val a = points[i - 1]
                val b = points[i]
                return GridPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            }
        }
        return points.last()
    }

    private fun clipSegmentLiangBarsky(
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float
    ): Pair<Float, Float>? {
        val dx = x1 - x0
        val dy = y1 - y0
        var t0 = 0f
        var t1 = 1f

        val p = floatArrayOf(-dx, dx, -dy, dy)
        val q = floatArrayOf(x0 - minX, maxX - x0, y0 - minY, maxY - y0)

        for (i in 0 until 4) {
            val pi = p[i]
            val qi = q[i]
            if (pi == 0f) {
                if (qi < 0f) return null
            } else {
                val r = qi / pi
                if (pi < 0f) {
                    if (r > t1) return null
                    if (r > t0) t0 = r
                } else {
                    if (r < t0) return null
                    if (r < t1) t1 = r
                }
            }
        }
        return if (t0 <= t1) t0 to t1 else null
    }
}
