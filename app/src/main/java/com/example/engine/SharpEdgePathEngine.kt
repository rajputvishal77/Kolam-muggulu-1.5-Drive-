package com.example.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Explicit pointer/segment mode for the Sharp-Edge Kolam & Rangoli Path Builder.
 *
 * - [SHARP_CORNER]: Terminates at an exact sharp vertex (pointed petal tip, leaf tip,
 *   or angular corner) with non-collinear incoming and outgoing directions. Tangent handles
 *   are NEVER blended across this vertex, and no corner-rounding path effect is ever applied.
 * - [SMOOTH_CURVE]: Smooth quadratic/cubic Bezier weaving around pulli dots.
 */
enum class PointerSegmentMode(val label: String) {
    SHARP_CORNER("Sharp Tip"),
    SMOOTH_CURVE("Smooth Loop")
}

/**
 * Defines how a segment terminates at its endpoint.
 */
enum class VertexJoinType {
    CUSP_SHARP,
    SMOOTH_TANGENT
}

/**
 * Interactive vertex dropped by a user or algorithm on the canvas.
 */
data class SharpPointerVertex(
    val position: Offset,
    val mode: PointerSegmentMode = PointerSegmentMode.SHARP_CORNER
)

/**
 * Crisp stroke configuration for sharp-edge Rangoli & Kolam rendering.
 *
 * Renderer rule: NEVER apply CornerPathEffect or any corner-rounding pathEffect.
 * Uses [StrokeCap.Round], [StrokeJoin.Miter] with high miter limit, and clean
 * 2.2dp..3.0dp stroke width so pointed tips remain razor-sharp during both
 * step-by-step playback and full rendering.
 */
data class SharpEdgeStrokeStyle(
    val strokeWidthDp: Float = 2.6f,
    val cap: StrokeCap = StrokeCap.Round,
    val join: StrokeJoin = StrokeJoin.Miter,
    val miter: Float = 12f
) {
    fun toComposeStroke(density: Density): Stroke = Stroke(
        width = strokeWidthDp.coerceIn(2.0f, 4.0f) * density.density,
        miter = miter,
        cap = cap,
        join = join,
        pathEffect = null // Strictly prohibit CornerPathEffect on sharp-edge strokes
    )
}

/**
 * Geometry primitive inside a [SharpEdgeStrokePath].
 * All coordinates live in normalized canvas space (typically [-1f, 1f] around origin).
 */
sealed class SharpPathSegment {
    abstract val start: Offset
    abstract val end: Offset
    abstract val endJoin: VertexJoinType

    data class LineSegment(
        override val start: Offset,
        override val end: Offset,
        override val endJoin: VertexJoinType = VertexJoinType.CUSP_SHARP
    ) : SharpPathSegment()

    data class QuadBezierSegment(
        override val start: Offset,
        val control: Offset,
        override val end: Offset,
        override val endJoin: VertexJoinType = VertexJoinType.SMOOTH_TANGENT
    ) : SharpPathSegment()

    data class CubicBezierSegment(
        override val start: Offset,
        val control1: Offset,
        val control2: Offset,
        override val end: Offset,
        override val endJoin: VertexJoinType = VertexJoinType.SMOOTH_TANGENT
    ) : SharpPathSegment()

    data class CircleArcSegment(
        val center: Offset,
        val radius: Float,
        val startAngleDeg: Float,
        val sweepAngleDeg: Float,
        override val endJoin: VertexJoinType = VertexJoinType.SMOOTH_TANGENT
    ) : SharpPathSegment() {
        override val start: Offset
            get() {
                val rad = startAngleDeg * (PI / 180.0)
                return Offset(
                    center.x + radius * cos(rad).toFloat(),
                    center.y + radius * sin(rad).toFloat()
                )
            }

        override val end: Offset
            get() {
                val rad = (startAngleDeg + sweepAngleDeg) * (PI / 180.0)
                return Offset(
                    center.x + radius * cos(rad).toFloat(),
                    center.y + radius * sin(rad).toFloat()
                )
            }
    }
}

/**
 * Immutable, arc-length-indexed path preserving exact sharp cusp vertices during
 * both full rendering and progressive step-by-step animation.
 */
data class SharpEdgeStrokePath(
    val segments: List<SharpPathSegment>,
    val segmentLengths: List<Float>,
    val totalLength: Float,
    val cuspVertices: List<Offset>,
    val isClosed: Boolean
) {
    /**
     * Builds the complete Compose [Path] mapped through [transform] (normalized -> screen px).
     * Preserves every sharp cusp vertex with exact anchor coordinates and zero corner rounding.
     */
    fun buildFullPath(transform: (Offset) -> Offset): Path {
        val path = Path()
        if (segments.isEmpty()) return path

        var penMoved = false
        var lastPen: Offset? = null
        segments.forEach { seg ->
            val s = transform(seg.start)
            if (!penMoved || lastPen == null || dist(lastPen!!, s) > 0.75f) {
                path.moveTo(s.x, s.y)
                penMoved = true
            }
            appendFullSegment(path, seg, transform)
            lastPen = transform(seg.end)
        }
        if (isClosed) {
            path.close()
        }
        return path
    }

    /**
     * Builds a progressive partial Compose [Path] for step-by-step playback (`fraction` in `0f..1f`).
     *
     * Uses exact de Casteljau subdivision on the active Bezier segment so that completed
     * segments terminate cleanly on exact cusp vertices with zero rounding or overshoot.
     */
    fun buildPartialPath(fraction: Float, transform: (Offset) -> Offset): Path {
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped <= 0f || segments.isEmpty() || totalLength <= 1e-6f) return Path()
        if (clamped >= 0.9999f) return buildFullPath(transform)

        val targetLen = totalLength * clamped
        val path = Path()
        var accum = 0f
        var penMoved = false
        var lastPen: Offset? = null

        for (i in segments.indices) {
            val seg = segments[i]
            val segLen = segmentLengths[i].coerceAtLeast(1e-6f)
            val startPx = transform(seg.start)

            if (!penMoved || lastPen == null || dist(lastPen!!, startPx) > 0.75f) {
                path.moveTo(startPx.x, startPx.y)
                penMoved = true
            }

            if (accum + segLen <= targetLen) {
                appendFullSegment(path, seg, transform)
                lastPen = transform(seg.end)
                accum += segLen
            } else {
                val localFraction = ((targetLen - accum) / segLen).coerceIn(0f, 1f)
                if (localFraction > 0.0005f) {
                    appendPartialSegment(path, seg, localFraction, transform)
                }
                break
            }
        }
        return path
    }

    /**
     * Returns the exact live pointer / chalk position in normalized coordinates at [fraction].
     */
    fun pointAtFraction(fraction: Float): Offset {
        if (segments.isEmpty()) return Offset.Zero
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped <= 0f) return segments.first().start
        if (clamped >= 1f) return segments.last().end

        val targetLen = totalLength * clamped
        var accum = 0f
        for (i in segments.indices) {
            val seg = segments[i]
            val segLen = segmentLengths[i].coerceAtLeast(1e-6f)
            if (accum + segLen >= targetLen || i == segments.lastIndex) {
                val t = ((targetLen - accum) / segLen).coerceIn(0f, 1f)
                return SharpEdgePathMath.evaluateSegment(seg, t)
            }
            accum += segLen
        }
        return segments.last().end
    }

    private fun appendFullSegment(
        path: Path,
        seg: SharpPathSegment,
        transform: (Offset) -> Offset
    ) {
        when (seg) {
            is SharpPathSegment.LineSegment -> {
                val e = transform(seg.end)
                path.lineTo(e.x, e.y)
            }
            is SharpPathSegment.QuadBezierSegment -> {
                val c = transform(seg.control)
                val e = transform(seg.end)
                path.quadraticTo(c.x, c.y, e.x, e.y)
            }
            is SharpPathSegment.CubicBezierSegment -> {
                val c1 = transform(seg.control1)
                val c2 = transform(seg.control2)
                val e = transform(seg.end)
                path.cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
            }
            is SharpPathSegment.CircleArcSegment -> {
                appendArcSegment(path, seg, 1f, transform)
            }
        }
    }

    private fun appendPartialSegment(
        path: Path,
        seg: SharpPathSegment,
        t: Float,
        transform: (Offset) -> Offset
    ) {
        when (seg) {
            is SharpPathSegment.LineSegment -> {
                val p = lerpOffset(seg.start, seg.end, t)
                val px = transform(p)
                path.lineTo(px.x, px.y)
            }
            is SharpPathSegment.QuadBezierSegment -> {
                val (_, subC, subEnd) = SharpEdgePathMath.subdivideQuad(seg.start, seg.control, seg.end, t)
                val cPx = transform(subC)
                val ePx = transform(subEnd)
                path.quadraticTo(cPx.x, cPx.y, ePx.x, ePx.y)
            }
            is SharpPathSegment.CubicBezierSegment -> {
                val (_, subC1, subC2, subEnd) = SharpEdgePathMath.subdivideCubic(
                    seg.start, seg.control1, seg.control2, seg.end, t
                )
                val c1Px = transform(subC1)
                val c2Px = transform(subC2)
                val ePx = transform(subEnd)
                path.cubicTo(c1Px.x, c1Px.y, c2Px.x, c2Px.y, ePx.x, ePx.y)
            }
            is SharpPathSegment.CircleArcSegment -> {
                appendArcSegment(path, seg, t, transform)
            }
        }
    }

    private fun appendArcSegment(
        path: Path,
        seg: SharpPathSegment.CircleArcSegment,
        fraction: Float,
        transform: (Offset) -> Offset
    ) {
        val sweep = seg.sweepAngleDeg * fraction.coerceIn(0f, 1f)
        if (abs(sweep) < 0.05f) return

        // Use pure arcTo when sweep < 359.5 deg; split full 360 circle into two 180 deg arcs
        // so Android Skia Path.arcTo never collapses a 360-degree sweep into 0 degrees.
        val cPx = transform(seg.center)
        val edgePx = transform(Offset(seg.center.x + seg.radius, seg.center.y))
        val rPx = dist(cPx, edgePx)
        val oval = Rect(cPx.x - rPx, cPx.y - rPx, cPx.x + rPx, cPx.y + rPx)

        if (abs(sweep) >= 359.5f) {
            val half = sweep / 2f
            path.arcTo(oval, seg.startAngleDeg, half, false)
            path.arcTo(oval, seg.startAngleDeg + half, sweep - half, false)
        } else {
            path.arcTo(oval, seg.startAngleDeg, sweep, false)
        }
    }
}

/**
 * Fluent path builder supporting both smooth dot-loop curves and exact sharp cusp tips.
 */
class SharpEdgePathBuilder {
    private val segments = mutableListOf<SharpPathSegment>()
    private val cusps = mutableListOf<Offset>()
    private var currentPoint: Offset? = null
    private var subPathStart: Offset? = null
    private var closed: Boolean = false

    fun moveTo(point: Offset): SharpEdgePathBuilder {
        currentPoint = point
        if (subPathStart == null) subPathStart = point
        return this
    }

    /**
     * Draws a straight line to [point]. When [mode] is [PointerSegmentMode.SHARP_CORNER],
     * [point] is explicitly marked as a sharp vertex (cusp) so subsequent directions turn crisply.
     */
    fun lineTo(
        point: Offset,
        mode: PointerSegmentMode = PointerSegmentMode.SHARP_CORNER
    ): SharpEdgePathBuilder {
        val start = currentPoint ?: run {
            moveTo(point)
            return this
        }
        val join = if (mode == PointerSegmentMode.SHARP_CORNER) {
            VertexJoinType.CUSP_SHARP
        } else {
            VertexJoinType.SMOOTH_TANGENT
        }
        segments.add(SharpPathSegment.LineSegment(start, point, join))
        if (join == VertexJoinType.CUSP_SHARP) cusps.add(point)
        currentPoint = point
        return this
    }

    /**
     * Draws a quadratic Bezier curve weaving smoothly via [control] to [end].
     * Passing [PointerSegmentMode.SHARP_CORNER] locks [end] as a razor-sharp pointed tip (cusp).
     */
    fun quadTo(
        control: Offset,
        end: Offset,
        mode: PointerSegmentMode = PointerSegmentMode.SMOOTH_CURVE
    ): SharpEdgePathBuilder {
        val start = currentPoint ?: run {
            moveTo(end)
            return this
        }
        val join = if (mode == PointerSegmentMode.SHARP_CORNER) {
            VertexJoinType.CUSP_SHARP
        } else {
            VertexJoinType.SMOOTH_TANGENT
        }
        segments.add(SharpPathSegment.QuadBezierSegment(start, control, end, join))
        if (join == VertexJoinType.CUSP_SHARP) cusps.add(end)
        currentPoint = end
        return this
    }

    /**
     * Draws a cubic Bezier curve via [control1], [control2] to [end].
     * Passing [PointerSegmentMode.SHARP_CORNER] locks [end] as a sharp cusp tip with
     * zero tangent blending into the next outgoing curve.
     */
    fun cubicTo(
        control1: Offset,
        control2: Offset,
        end: Offset,
        mode: PointerSegmentMode = PointerSegmentMode.SMOOTH_CURVE
    ): SharpEdgePathBuilder {
        val start = currentPoint ?: run {
            moveTo(end)
            return this
        }
        val join = if (mode == PointerSegmentMode.SHARP_CORNER) {
            VertexJoinType.CUSP_SHARP
        } else {
            VertexJoinType.SMOOTH_TANGENT
        }
        segments.add(SharpPathSegment.CubicBezierSegment(start, control1, control2, end, join))
        if (join == VertexJoinType.CUSP_SHARP) cusps.add(end)
        currentPoint = end
        return this
    }

    /**
     * Adds a clean circular ring or arc.
     */
    fun circle(
        center: Offset,
        radius: Float,
        startAngleDeg: Float = -90f,
        sweepAngleDeg: Float = 360f
    ): SharpEdgePathBuilder {
        val arc = SharpPathSegment.CircleArcSegment(
            center = center,
            radius = radius,
            startAngleDeg = startAngleDeg,
            sweepAngleDeg = sweepAngleDeg,
            endJoin = VertexJoinType.SMOOTH_TANGENT
        )
        segments.add(arc)
        currentPoint = arc.end
        if (abs(sweepAngleDeg) >= 359.5f) {
            closed = true
        }
        return this
    }

    /**
     * Builds a classic Rangoli pointed petal from [baseLeft] up to a razor-sharp pointed tip [tip]
     * and cleanly back down to [baseRight].
     *
     * The two cubic flanks meet at [tip] with non-collinear incoming and outgoing tangents
     * (`endJoin = VertexJoinType.CUSP_SHARP`), guaranteeing an exact pointed cusp tip with
     * zero rounding.
     *
     * @param bellyWidth Half-width expansion perpendicular to the petal axis for lush floral curves.
     * @param bellyPosition Fractional distance along base->tip where the petal is widest (0.35..0.55).
     * @param tipPinchFraction Controls how tightly the curve converges into the sharp V-tip (0.12..0.32).
     * @param closeBase When true, closes the base back to [baseLeft] so the path can be cleanly filled.
     */
    fun pointedPetal(
        baseLeft: Offset,
        tip: Offset,
        baseRight: Offset,
        bellyWidth: Float,
        bellyPosition: Float = 0.44f,
        tipPinchFraction: Float = 0.22f,
        closeBase: Boolean = false
    ): SharpEdgePathBuilder {
        val baseMid = Offset((baseLeft.x + baseRight.x) * 0.5f, (baseLeft.y + baseRight.y) * 0.5f)
        val axisDx = tip.x - baseMid.x
        val axisDy = tip.y - baseMid.y
        val axisLen = hypot(axisDx, axisDy).coerceAtLeast(1e-5f)
        val ux = axisDx / axisLen
        val uy = axisDy / axisLen

        // Perpendicular oriented toward baseLeft
        var px = -uy
        var py = ux
        val leftCheck = (baseLeft.x - baseMid.x) * px + (baseLeft.y - baseMid.y) * py
        if (leftCheck < 0f) {
            px = -px
            py = -py
        }

        // Left flank: baseLeft -> tip (terminates in sharp CUSP_SHARP vertex at tip)
        val leftC1 = Offset(
            baseMid.x + ux * (axisLen * bellyPosition) + px * bellyWidth,
            baseMid.y + uy * (axisLen * bellyPosition) + py * bellyWidth
        )
        val leftC2 = Offset(
            tip.x - ux * (axisLen * tipPinchFraction) + px * (bellyWidth * 0.42f),
            tip.y - uy * (axisLen * tipPinchFraction) + py * (bellyWidth * 0.42f)
        )

        // Right flank: tip -> baseRight (departs from exact tip along mirrored acute angle)
        val rightC1 = Offset(
            tip.x - ux * (axisLen * tipPinchFraction) - px * (bellyWidth * 0.42f),
            tip.y - uy * (axisLen * tipPinchFraction) - py * (bellyWidth * 0.42f)
        )
        val rightC2 = Offset(
            baseMid.x + ux * (axisLen * bellyPosition) - px * bellyWidth,
            baseMid.y + uy * (axisLen * bellyPosition) - py * bellyWidth
        )

        moveTo(baseLeft)
        cubicTo(leftC1, leftC2, tip, mode = PointerSegmentMode.SHARP_CORNER)
        cubicTo(rightC1, rightC2, baseRight, mode = PointerSegmentMode.SMOOTH_CURVE)
        if (closeBase) {
            // Gentle inward curve along the ring/base so fills align cleanly with the center ring
            quadTo(baseMid, baseLeft, mode = PointerSegmentMode.SMOOTH_CURVE)
            closed = true
        }
        return this
    }

    /**
     * Builds a closed pointed teardrop / leaf accent starting at [base], swelling smoothly
     * to [halfWidth], converging to an exact razor-sharp cusp at [tip], and returning cleanly to [base].
     */
    fun pointedTeardrop(
        base: Offset,
        tip: Offset,
        halfWidth: Float,
        bellyPosition: Float = 0.34f,
        tipPinchFraction: Float = 0.24f
    ): SharpEdgePathBuilder {
        val dx = tip.x - base.x
        val dy = tip.y - base.y
        val len = hypot(dx, dy).coerceAtLeast(1e-5f)
        val ux = dx / len
        val uy = dy / len
        val px = -uy
        val py = ux

        // Left side: base -> tip (exact sharp cusp at tip)
        val leftC1 = Offset(
            base.x + ux * (len * bellyPosition * 0.55f) + px * (halfWidth * 1.18f),
            base.y + uy * (len * bellyPosition * 0.55f) + py * (halfWidth * 1.18f)
        )
        val leftC2 = Offset(
            tip.x - ux * (len * tipPinchFraction) + px * (halfWidth * 0.34f),
            tip.y - uy * (len * tipPinchFraction) + py * (halfWidth * 0.34f)
        )

        // Right side: tip -> base (mirrored sharp departure from tip)
        val rightC1 = Offset(
            tip.x - ux * (len * tipPinchFraction) - px * (halfWidth * 0.34f),
            tip.y - uy * (len * tipPinchFraction) - py * (halfWidth * 0.34f)
        )
        val rightC2 = Offset(
            base.x + ux * (len * bellyPosition * 0.55f) - px * (halfWidth * 1.18f),
            base.y + uy * (len * bellyPosition * 0.55f) - py * (halfWidth * 1.18f)
        )

        moveTo(base)
        cubicTo(leftC1, leftC2, tip, mode = PointerSegmentMode.SHARP_CORNER)
        cubicTo(rightC1, rightC2, base, mode = PointerSegmentMode.SMOOTH_CURVE)
        closed = true
        return this
    }

    fun close(): SharpEdgePathBuilder {
        val start = subPathStart
        val cur = currentPoint
        if (start != null && cur != null && dist(start, cur) > 1e-4f) {
            segments.add(SharpPathSegment.LineSegment(cur, start, VertexJoinType.CUSP_SHARP))
            currentPoint = start
        }
        closed = true
        return this
    }

    fun build(): SharpEdgeStrokePath {
        val lengths = segments.map { SharpEdgePathMath.approximateLength(it) }
        val total = lengths.sum()
        return SharpEdgeStrokePath(
            segments = segments.toList(),
            segmentLengths = lengths,
            totalLength = total,
            cuspVertices = cusps.toList(),
            isClosed = closed
        )
    }

    companion object {
        /**
         * Builds a [SharpEdgeStrokePath] from an interactive sequence of pointer vertices.
         *
         * - Vertices tagged [PointerSegmentMode.SHARP_CORNER] are hit directly with exact
         *   non-collinear incoming/outgoing directions (pointed V-tips, petal tips, angular turns).
         * - Consecutive [PointerSegmentMode.SMOOTH_CURVE] vertices use midpoint quadratic
         *   Beziers so dot-weaving loops stay flowing and smooth, then snap cleanly to exact
         *   vertex coordinates whenever a [PointerSegmentMode.SHARP_CORNER] vertex is placed.
         */
        fun buildFromPointerVertices(
            vertices: List<SharpPointerVertex>,
            closeLoop: Boolean = false
        ): SharpEdgeStrokePath {
            if (vertices.size < 2) {
                return SharpEdgeStrokePath(emptyList(), emptyList(), 0f, emptyList(), false)
            }

            val builder = SharpEdgePathBuilder()
            builder.moveTo(vertices.first().position)

            var i = 1
            while (i < vertices.size) {
                val prev = vertices[i - 1]
                val curr = vertices[i]

                if (curr.mode == PointerSegmentMode.SHARP_CORNER) {
                    if (prev.mode == PointerSegmentMode.SMOOTH_CURVE && i >= 2) {
                        // Previous vertex was a smooth control pass-through; curve cleanly into the sharp tip
                        builder.quadTo(prev.position, curr.position, mode = PointerSegmentMode.SHARP_CORNER)
                    } else {
                        // Direct crisp line into the sharp vertex
                        builder.lineTo(curr.position, mode = PointerSegmentMode.SHARP_CORNER)
                    }
                    i++
                } else {
                    // Smooth curve vertex: check if there is a following vertex
                    val next = vertices.getOrNull(i + 1)
                    if (next == null) {
                        // Last vertex is smooth: curve gently toward it
                        val midCtrl = Offset(
                            (prev.position.x + curr.position.x) * 0.5f,
                            (prev.position.y + curr.position.y) * 0.5f
                        )
                        builder.quadTo(midCtrl, curr.position, mode = PointerSegmentMode.SMOOTH_CURVE)
                        i++
                    } else if (next.mode == PointerSegmentMode.SHARP_CORNER) {
                        // Smooth arc peaking near `curr` and converging directly onto sharp tip `next`!
                        builder.quadTo(curr.position, next.position, mode = PointerSegmentMode.SHARP_CORNER)
                        i += 2
                    } else {
                        // Chained smooth vertices: classic midpoint quadratic weaving around pulli dots
                        val mid = Offset(
                            (curr.position.x + next.position.x) * 0.5f,
                            (curr.position.y + next.position.y) * 0.5f
                        )
                        builder.quadTo(curr.position, mid, mode = PointerSegmentMode.SMOOTH_CURVE)
                        i++
                    }
                }
            }

            if (closeLoop) {
                builder.close()
            }
            return builder.build()
        }
    }
}

/**
 * Pure mathematical utilities for arc-length evaluation and de Casteljau Bezier subdivision.
 */
object SharpEdgePathMath {
    fun evaluateSegment(segment: SharpPathSegment, tRaw: Float): Offset {
        val t = tRaw.coerceIn(0f, 1f)
        return when (segment) {
            is SharpPathSegment.LineSegment -> lerpOffset(segment.start, segment.end, t)
            is SharpPathSegment.QuadBezierSegment -> {
                val u = 1f - t
                Offset(
                    u * u * segment.start.x + 2f * u * t * segment.control.x + t * t * segment.end.x,
                    u * u * segment.start.y + 2f * u * t * segment.control.y + t * t * segment.end.y
                )
            }
            is SharpPathSegment.CubicBezierSegment -> {
                val u = 1f - t
                val u2 = u * u
                val u3 = u2 * u
                val t2 = t * t
                val t3 = t2 * t
                Offset(
                    u3 * segment.start.x + 3f * u2 * t * segment.control1.x +
                        3f * u * t2 * segment.control2.x + t3 * segment.end.x,
                    u3 * segment.start.y + 3f * u2 * t * segment.control1.y +
                        3f * u * t2 * segment.control2.y + t3 * segment.end.y
                )
            }
            is SharpPathSegment.CircleArcSegment -> {
                val angleRad = (segment.startAngleDeg + segment.sweepAngleDeg * t) * (PI / 180.0)
                Offset(
                    segment.center.x + segment.radius * cos(angleRad).toFloat(),
                    segment.center.y + segment.radius * sin(angleRad).toFloat()
                )
            }
        }
    }

    fun approximateLength(segment: SharpPathSegment, samples: Int = 24): Float {
        return when (segment) {
            is SharpPathSegment.LineSegment -> dist(segment.start, segment.end)
            is SharpPathSegment.CircleArcSegment -> {
                abs(segment.sweepAngleDeg * (PI.toFloat() / 180f)) * segment.radius
            }
            else -> {
                var sum = 0f
                var prev = segment.start
                for (i in 1..samples) {
                    val cur = evaluateSegment(segment, i.toFloat() / samples.toFloat())
                    sum += dist(prev, cur)
                    prev = cur
                }
                sum
            }
        }
    }

    /**
     * Exact de Casteljau left subdivision of a quadratic Bezier at [t].
     */
    fun subdivideQuad(
        p0: Offset,
        p1: Offset,
        p2: Offset,
        t: Float
    ): Triple<Offset, Offset, Offset> {
        val q0 = lerpOffset(p0, p1, t)
        val q1 = lerpOffset(p1, p2, t)
        val r0 = lerpOffset(q0, q1, t)
        return Triple(p0, q0, r0)
    }

    /**
     * Exact de Casteljau left subdivision of a cubic Bezier at [t].
     */
    data class CubicSubdivision(
        val p0: Offset,
        val c1: Offset,
        val c2: Offset,
        val end: Offset
    )

    fun subdivideCubic(
        p0: Offset,
        p1: Offset,
        p2: Offset,
        p3: Offset,
        t: Float
    ): CubicSubdivision {
        val q0 = lerpOffset(p0, p1, t)
        val q1 = lerpOffset(p1, p2, t)
        val q2 = lerpOffset(p2, p3, t)
        val r0 = lerpOffset(q0, q1, t)
        val r1 = lerpOffset(q1, q2, t)
        val s0 = lerpOffset(r0, r1, t)
        return CubicSubdivision(p0, q0, r0, s0)
    }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun dist(a: Offset, b: Offset): Float = hypot(b.x - a.x, b.y - a.y)
