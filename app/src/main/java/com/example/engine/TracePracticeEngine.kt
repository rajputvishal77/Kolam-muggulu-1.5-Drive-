package com.example.engine

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class TraceMasteryTier(val label: String, val badgeText: String) {
    MASTER("Kolam Master", "90%+ Precision"),
    GREAT("Steady Hand", "75%+ Precision"),
    PRACTICE("Keep Practicing", "Trace Again")
}

data class TraceGuideSegment(
    val index: Int,
    val waypoints: List<GridPoint>,
    val isClosedLoop: Boolean,
    val colorIndex: Int,
    val markerColorHex: String? = null
)

data class TraceEvaluation(
    val coverageFraction: Float,
    val accuracyPercent: Int,
    val isOnPath: Boolean,
    val isSegmentCompleted: Boolean
)

/**
 * Resolution-independent arc-length curve tracer & accuracy evaluator for
 * Interactive Guided Trace Practice inside Learn mode.
 */
object TracePracticeEngine {

    private const val TARGET_WAYPOINT_SPACING_GRID = 0.14f
    private const val ON_PATH_TOLERANCE_GRID = 0.34f
    private const val COMPLETION_COVERAGE_THRESHOLD = 0.78f

    fun buildSegments(geometry: KolamGeometry): List<TraceGuideSegment> {
        val segments = ArrayList<TraceGuideSegment>(geometry.loops.size + geometry.markerStrokeMetrics.size)
        for (loop in geometry.loops) {
            val pts = resampleByArcLength(
                points = loop.sampledPoints,
                closed = true,
                spacing = TARGET_WAYPOINT_SPACING_GRID
            )
            if (pts.size >= 4) {
                segments.add(
                    TraceGuideSegment(
                        index = segments.size,
                        waypoints = pts,
                        isClosedLoop = true,
                        colorIndex = loop.colorIndex
                    )
                )
            }
        }
        for (marker in geometry.markerStrokeMetrics) {
            val pts = resampleByArcLength(
                points = marker.sampledPoints,
                closed = marker.isClosed,
                spacing = TARGET_WAYPOINT_SPACING_GRID
            )
            if (pts.size >= 3) {
                segments.add(
                    TraceGuideSegment(
                        index = segments.size,
                        waypoints = pts,
                        isClosedLoop = marker.isClosed,
                        colorIndex = segments.size,
                        markerColorHex = marker.colorHex
                    )
                )
            }
        }
        return segments
    }

    fun evaluateUserTrace(
        segment: TraceGuideSegment,
        userPoints: List<GridPoint>
    ): TraceEvaluation {
        val guide = segment.waypoints
        if (guide.size < 2 || userPoints.isEmpty()) {
            return TraceEvaluation(
                coverageFraction = 0f,
                accuracyPercent = 100,
                isOnPath = true,
                isSegmentCompleted = false
            )
        }

        // 1. Check whether the latest user finger point is within tolerance of the guide curve.
        val latest = userPoints.last()
        var latestMinDist = Float.MAX_VALUE
        for (wp in guide) {
            val d = hypot(latest.x - wp.x, latest.y - wp.y)
            if (d < latestMinDist) latestMinDist = d
        }
        val isOnPath = latestMinDist <= ON_PATH_TOLERANCE_GRID

        // 2. Measure mean accuracy across user trail points.
        var totalError = 0f
        for (up in userPoints) {
            var best = Float.MAX_VALUE
            for (wp in guide) {
                val d = hypot(up.x - wp.x, up.y - wp.y)
                if (d < best) best = d
            }
            totalError += best
        }
        val meanError = totalError / userPoints.size.toFloat()
        // 0.06 grid error -> 100%, 0.55 grid error -> 35%
        val rawScore = (1f - ((meanError - 0.05f).coerceAtLeast(0f) / 0.58f)).coerceIn(0.20f, 1f)
        val accuracyPercent = (rawScore * 100f).toInt().coerceIn(20, 100)

        // 3. Measure guide waypoint coverage (how much of the loop/stroke has been traced).
        var coveredCount = 0
        for (wp in guide) {
            var hit = false
            for (up in userPoints) {
                if (hypot(up.x - wp.x, up.y - wp.y) <= ON_PATH_TOLERANCE_GRID * 1.15f) {
                    hit = true
                    break
                }
            }
            if (hit) coveredCount++
        }
        val coverage = (coveredCount.toFloat() / guide.size.toFloat()).coerceIn(0f, 1f)
        val completed = coverage >= COMPLETION_COVERAGE_THRESHOLD && userPoints.size >= 6

        return TraceEvaluation(
            coverageFraction = coverage,
            accuracyPercent = accuracyPercent,
            isOnPath = isOnPath,
            isSegmentCompleted = completed
        )
    }

    fun masteryTierFor(scorePercent: Int): TraceMasteryTier = when {
        scorePercent >= 88 -> TraceMasteryTier.MASTER
        scorePercent >= 72 -> TraceMasteryTier.GREAT
        else -> TraceMasteryTier.PRACTICE
    }

    private fun resampleByArcLength(
        points: List<GridPoint>,
        closed: Boolean,
        spacing: Float
    ): List<GridPoint> {
        if (points.size < 2) return points
        val src = if (closed) points + points.first() else points
        val out = ArrayList<GridPoint>(64)
        out.add(src.first())
        var carry = 0f
        for (i in 0 until src.lastIndex) {
            val a = src[i]
            val b = src[i + 1]
            val segLen = hypot(b.x - a.x, b.y - a.y)
            if (segLen < 1e-4f) continue
            var d = spacing - carry
            while (d <= segLen) {
                val t = (d / segLen).coerceIn(0f, 1f)
                out.add(GridPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
                d += spacing
            }
            carry = (segLen - (d - spacing)).coerceIn(0f, spacing)
        }
        if (out.size > 180) {
            val step = max(1, out.size / 140)
            return out.filterIndexed { idx, _ -> idx % step == 0 || idx == out.lastIndex }
        }
        return out
    }
}
