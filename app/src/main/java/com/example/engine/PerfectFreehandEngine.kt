package com.example.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Open-source variable-width freehand stroke & stabilizer engine built for Kolam Muggulu.
 *
 * Combines two proven open-source algorithms:
 * 1. **1€ Filter** (Casiez, Roussel & Vogel — CHI 2012): velocity-adaptive low-latency stabilizer
 *    that removes finger jitter during slow precision curves while keeping fast flicks responsive.
 * 2. **Perfect-Freehand** (Steve Ruiz, MIT license): generates smooth variable-width polygon
 *    ribbons with simulated velocity-pressure thinning, rounded caps, and start/end tapering,
 *    extended with angled chisel Calligraphy projection and organic Rice-Chalk micro-grains.
 *
 * Operates natively on world-space [GridPoint] strokes projected to screen pixels so all strokes
 * seamlessly support pan/zoom, live 4-way/8-way mirror symmetry, Pulli dot-clearance weaving,
 * Learn step-by-step playback, AR 3D projection, and SVG/PDF export (minSdk 24+ compatible).
 */
object PerfectFreehandEngine {

    data class StrokeOptions(
        val sizePx: Float,
        val thinning: Float = 0.56f,
        val smoothing: Float = 0.55f,
        val streamline: Float = 0.48f,
        val taperStartRatio: Float = 0.14f,
        val taperEndRatio: Float = 0.22f,
        val isClosed: Boolean = false,
        val calligraphyAngleRad: Float? = null,
        val calligraphyFlatness: Float = 0.28f
    )

    data class ChalkGrain(
        val x: Float,
        val y: Float,
        val radiusPx: Float,
        val alpha: Float
    )

    private data class RibbonSample(
        val x: Float,
        val y: Float,
        val pressure: Float,
        val vectorX: Float,
        val vectorY: Float,
        val distance: Float,
        val runningLength: Float
    )

    /**
     * Online 1€ Filter for real-time low-latency touch stabilization in screen space.
     */
    class OneEuroStabilizer(
        private val minCutoff: Float = 1.6f,
        private val beta: Float = 0.012f,
        private val dCutoff: Float = 1.0f
    ) {
        private var lastX: Float = 0f
        private var lastY: Float = 0f
        private var lastDx: Float = 0f
        private var lastDy: Float = 0f
        private var lastTimeMs: Long = -1L

        fun reset() {
            lastTimeMs = -1L
            lastDx = 0f
            lastDy = 0f
        }

        fun filter(x: Float, y: Float, timestampMs: Long): Offset {
            if (lastTimeMs < 0L) {
                lastX = x
                lastY = y
                lastTimeMs = timestampMs
                return Offset(x, y)
            }
            val dt = ((timestampMs - lastTimeMs).coerceIn(4L, 100L)) / 1000f
            lastTimeMs = timestampMs

            val dx = (x - lastX) / dt
            val dy = (y - lastY) / dt
            val aD = alpha(dCutoff, dt)
            val edX = lowPass(dx, lastDx, aD)
            val edY = lowPass(dy, lastDy, aD)
            lastDx = edX
            lastDy = edY

            val speed = hypot(edX, edY)
            val cutoff = minCutoff + beta * speed
            val a = alpha(cutoff, dt)
            val fx = lowPass(x, lastX, a)
            val fy = lowPass(y, lastY, a)
            lastX = fx
            lastY = fy
            return Offset(fx, fy)
        }

        private fun alpha(cutoff: Float, dt: Float): Float {
            val tau = 1f / (2f * PI.toFloat() * cutoff)
            return 1f / (1f + tau / dt)
        }

        private fun lowPass(value: Float, prev: Float, alpha: Float): Float =
            prev + alpha * (value - prev)
    }

    /**
     * Resolves brush-specific Perfect-Freehand parameters for each [MarkerBrushStyle].
     */
    fun optionsForStyle(
        style: MarkerBrushStyle,
        widthPx: Float,
        isClosed: Boolean
    ): StrokeOptions = when (style) {
        MarkerBrushStyle.INK -> StrokeOptions(
            sizePx = widthPx,
            thinning = 0.56f,
            smoothing = 0.55f,
            streamline = 0.45f,
            taperStartRatio = if (isClosed) 0f else 0.14f,
            taperEndRatio = if (isClosed) 0f else 0.24f,
            isClosed = isClosed
        )
        MarkerBrushStyle.CHALK -> StrokeOptions(
            sizePx = widthPx * 1.04f,
            thinning = 0.30f,
            smoothing = 0.42f,
            streamline = 0.35f,
            taperStartRatio = if (isClosed) 0f else 0.08f,
            taperEndRatio = if (isClosed) 0f else 0.12f,
            isClosed = isClosed
        )
        MarkerBrushStyle.CALLIGRAPHY -> StrokeOptions(
            sizePx = widthPx * 1.18f,
            thinning = 0.42f,
            smoothing = 0.50f,
            streamline = 0.42f,
            taperStartRatio = if (isClosed) 0f else 0.06f,
            taperEndRatio = if (isClosed) 0f else 0.10f,
            isClosed = isClosed,
            calligraphyAngleRad = (38.0 * PI / 180.0).toFloat(),
            calligraphyFlatness = 0.24f
        )
        MarkerBrushStyle.HIGHLIGHTER -> StrokeOptions(
            sizePx = widthPx * 1.38f,
            thinning = 0.08f,
            smoothing = 0.40f,
            streamline = 0.50f,
            taperStartRatio = 0f,
            taperEndRatio = 0f,
            isClosed = isClosed
        )
    }

    /**
     * Generates a closed Jetpack Compose [Path] representing the variable-width tapered ink outline
     * for [screenPoints]. Returns null if fewer than 2 distinct points exist.
     */
    fun buildRibbonPath(
        screenPoints: List<Offset>,
        options: StrokeOptions
    ): Path? {
        if (screenPoints.size < 2) return null
        val outline = computeOutlinePoints(screenPoints, options)
        if (outline.size < 3) return null

        val path = Path()
        val first = outline[0]
        val second = outline[1]
        path.moveTo((first.x + second.x) * 0.5f, (first.y + second.y) * 0.5f)
        val n = outline.size
        for (i in 0 until n) {
            val curr = outline[i]
            val next = outline[(i + 1) % n]
            val midX = (curr.x + next.x) * 0.5f
            val midY = (curr.y + next.y) * 0.5f
            path.quadraticTo(curr.x, curr.y, midX, midY)
        }
        path.close()
        return path
    }

    /**
     * Deterministic organic rice-flour chalk grains scattered cleanly along [screenPoints].
     * Uses a lightweight hash (zero allocations of Random) so frames never flicker.
     */
    fun buildChalkGrains(
        screenPoints: List<Offset>,
        widthPx: Float,
        seedHash: Int
    ): List<ChalkGrain> {
        if (screenPoints.size < 2 || widthPx < 2f) return emptyList()
        val grains = ArrayList<ChalkGrain>((screenPoints.size * 2).coerceAtMost(240))
        val spacing = (widthPx * 0.65f).coerceIn(4.5f, 16f)
        var accum = 0f
        var grainIdx = 0
        for (i in 1 until screenPoints.size) {
            val a = screenPoints[i - 1]
            val b = screenPoints[i]
            val segLen = hypot(b.x - a.x, b.y - a.y)
            if (segLen < 0.5f) continue
            val nx = -(b.y - a.y) / segLen
            val ny = (b.x - a.x) / segLen
            var cursor = spacing - accum
            while (cursor <= segLen && grains.size < 240) {
                val t = cursor / segLen
                val px = a.x + (b.x - a.x) * t
                val py = a.y + (b.y - a.y) * t
                // Emit 2 crisp micro-grains around the stroke edges
                for (k in 0..1) {
                    val h1 = hashFloat(seedHash, grainIdx * 31 + k * 17 + 3)
                    val h2 = hashFloat(seedHash, grainIdx * 53 + k * 29 + 7)
                    val h3 = hashFloat(seedHash, grainIdx * 71 + k * 41 + 11)
                    val side = if (k == 0) 1f else -1f
                    val radial = widthPx * (0.28f + 0.44f * h1) * side
                    val jitterAlong = (h2 - 0.5f) * widthPx * 0.40f
                    val gx = px + nx * radial + (b.x - a.x) / segLen * jitterAlong
                    val gy = py + ny * radial + (b.y - a.y) / segLen * jitterAlong
                    val gr = (widthPx * (0.075f + 0.085f * h3)).coerceIn(0.8f, 3.0f)
                    val ga = (0.34f + 0.46f * h1).coerceIn(0.25f, 0.85f)
                    grains.add(ChalkGrain(gx, gy, gr, ga))
                }
                cursor += spacing
                grainIdx++
            }
            accum = (accum + segLen) % spacing
        }
        return grains
    }

    /**
     * Core Perfect-Freehand outline algorithm adapted for Jetpack Compose screen-space coordinates.
     */
    internal fun computeOutlinePoints(
        rawPoints: List<Offset>,
        options: StrokeOptions
    ): List<Offset> {
        val samples = buildRibbonSamples(rawPoints, options)
        if (samples.size < 2) return emptyList()

        val n = samples.size
        val totalLength = samples.last().runningLength.coerceAtLeast(1e-3f)
        val taperStartLen = if (options.isClosed) 0f else (totalLength * options.taperStartRatio).coerceAtMost(options.sizePx * 3.8f)
        val taperEndLen = if (options.isClosed) 0f else (totalLength * options.taperEndRatio).coerceAtMost(options.sizePx * 4.5f)
        val minRadius = (options.sizePx * 0.14f).coerceAtLeast(0.85f)

        val leftPts = ArrayList<Offset>(n + 4)
        val rightPts = ArrayList<Offset>(n + 4)

        val minDistSq = (options.sizePx * options.smoothing * 0.42f).pow(2)
        var prevLeft = Offset.Zero
        var prevRight = Offset.Zero
        var hasPrev = false

        val nibAngle = options.calligraphyAngleRad
        val nibCos = if (nibAngle != null) cos(nibAngle) else 0f
        val nibSin = if (nibAngle != null) sin(nibAngle) else 0f

        for (i in 0 until n) {
            val s = samples[i]
            val baseRadius = computeStrokeRadius(
                size = options.sizePx,
                thinning = options.thinning,
                pressure = s.pressure
            )

            // Smooth start & end taper easing (cubic ease-out)
            val startScale = if (taperStartLen > 0.5f && s.runningLength < taperStartLen) {
                val u = (s.runningLength / taperStartLen).coerceIn(0f, 1f)
                val eased = 1f - (1f - u) * (1f - u)
                0.24f + 0.76f * eased
            } else 1f

            val distFromEnd = (totalLength - s.runningLength).coerceAtLeast(0f)
            val endScale = if (taperEndLen > 0.5f && distFromEnd < taperEndLen) {
                val u = (distFromEnd / taperEndLen).coerceIn(0f, 1f)
                val eased = u * (2f - u)
                0.16f + 0.84f * eased
            } else 1f

            var radius = max(minRadius, baseRadius * min(startScale, endScale))

            // Unit normal perpendicular to stroke tangent
            val nx = -s.vectorY
            val ny = s.vectorX

            val offX: Float
            val offY: Float
            if (nibAngle != null) {
                // Calligraphy chisel nib: thickness peaks perpendicular to the nib edge,
                // thins dramatically when moving parallel to the nib edge.
                val cross = abs(s.vectorX * nibSin - s.vectorY * nibCos)
                val chiselScale = options.calligraphyFlatness + (1f - options.calligraphyFlatness) * cross
                radius = max(minRadius * 0.7f, radius * chiselScale)
                // Blend normal slightly toward fixed nib vector for authentic broad-edge pen flair
                val bx = nx * 0.65f + nibCos * 0.35f
                val by = ny * 0.65f + nibSin * 0.35f
                val bl = hypot(bx, by).coerceAtLeast(1e-4f)
                offX = (bx / bl) * radius
                offY = (by / bl) * radius
            } else {
                offX = nx * radius
                offY = ny * radius
            }

            val lp = Offset(s.x - offX, s.y - offY)
            val rp = Offset(s.x + offX, s.y + offY)

            if (!hasPrev || i == n - 1) {
                leftPts.add(lp)
                rightPts.add(rp)
                prevLeft = lp
                prevRight = rp
                hasPrev = true
            } else {
                val dlSq = (lp.x - prevLeft.x) * (lp.x - prevLeft.x) + (lp.y - prevLeft.y) * (lp.y - prevLeft.y)
                val drSq = (rp.x - prevRight.x) * (rp.x - prevRight.x) + (rp.y - prevRight.y) * (rp.y - prevRight.y)
                if (dlSq >= minDistSq || drSq >= minDistSq) {
                    leftPts.add(lp)
                    rightPts.add(rp)
                    prevLeft = lp
                    prevRight = rp
                }
            }
        }

        if (leftPts.size < 2 || rightPts.size < 2) return emptyList()

        val result = ArrayList<Offset>(leftPts.size + rightPts.size + 12)
        result.addAll(leftPts)

        // End cap
        if (!options.isClosed) {
            val endCenter = Offset(samples.last().x, samples.last().y)
            val endStart = leftPts.last()
            val endEnd = rightPts.last()
            appendRoundedCap(result, endCenter, endStart, endEnd, steps = 5)
        }

        // Return along right edge
        for (i in rightPts.lastIndex downTo 0) {
            result.add(rightPts[i])
        }

        // Start cap
        if (!options.isClosed) {
            val startCenter = Offset(samples.first().x, samples.first().y)
            val startStart = rightPts.first()
            val startEnd = leftPts.first()
            appendRoundedCap(result, startCenter, startStart, startEnd, steps = 5)
        }

        return result
    }

    private fun buildRibbonSamples(
        rawPoints: List<Offset>,
        options: StrokeOptions
    ): List<RibbonSample> {
        val tStream = 0.15f + (1f - options.streamline.coerceIn(0f, 1f)) * 0.85f
        val smoothed = ArrayList<Offset>(rawPoints.size)
        var prev = rawPoints[0]
        smoothed.add(prev)
        for (i in 1 until rawPoints.size) {
            val curr = rawPoints[i]
            val dist = hypot(curr.x - prev.x, curr.y - prev.y)
            if (dist < 0.75f && i < rawPoints.lastIndex) continue
            val next = if (i == rawPoints.lastIndex) {
                curr
            } else {
                Offset(
                    x = prev.x + (curr.x - prev.x) * tStream,
                    y = prev.y + (curr.y - prev.y) * tStream
                )
            }
            smoothed.add(next)
            prev = next
        }
        if (smoothed.size < 2) return emptyList()

        val n = smoothed.size
        val samples = ArrayList<RibbonSample>(n)
        var runningLength = 0f
        var prevPressure = 0.5f

        for (i in 0 until n) {
            val curr = smoothed[i]
            val prevPt = if (i > 0) smoothed[i - 1] else curr
            val nextPt = if (i < n - 1) smoothed[i + 1] else curr

            val stepDist = if (i == 0) 0f else hypot(curr.x - prevPt.x, curr.y - prevPt.y)
            runningLength += stepDist

            // Central difference tangent for smooth normals without kinks
            var tx = nextPt.x - prevPt.x
            var ty = nextPt.y - prevPt.y
            val tLen = hypot(tx, ty)
            if (tLen > 1e-4f) {
                tx /= tLen
                ty /= tLen
            } else if (samples.isNotEmpty()) {
                tx = samples.last().vectorX
                ty = samples.last().vectorY
            } else {
                tx = 1f
                ty = 0f
            }

            // Simulate natural pen pressure from step velocity (slower = heavier ink, faster = lighter)
            val velocityNorm = (stepDist / (options.sizePx * 1.15f).coerceAtLeast(6f)).coerceIn(0f, 1f)
            val targetPressure = (1f - velocityNorm * 0.75f).coerceIn(0.18f, 1f)
            val pressure = if (i == 0) 0.52f else (prevPressure * 0.72f + targetPressure * 0.28f)
            prevPressure = pressure

            samples.add(
                RibbonSample(
                    x = curr.x,
                    y = curr.y,
                    pressure = pressure,
                    vectorX = tx,
                    vectorY = ty,
                    distance = stepDist,
                    runningLength = runningLength
                )
            )
        }
        return samples
    }

    private fun computeStrokeRadius(size: Float, thinning: Float, pressure: Float): Float {
        val factor = 0.5f - thinning * (0.5f - pressure)
        return (size * 0.5f * factor.coerceIn(0.18f, 1.15f))
    }

    private fun appendRoundedCap(
        dest: MutableList<Offset>,
        center: Offset,
        from: Offset,
        to: Offset,
        steps: Int
    ) {
        val a0 = atan2(from.y - center.y, from.x - center.x)
        var a1 = atan2(to.y - center.y, to.x - center.x)
        var delta = a1 - a0
        while (delta > PI) delta -= (2.0 * PI).toFloat()
        while (delta < -PI) delta += (2.0 * PI).toFloat()
        val r0 = hypot(from.x - center.x, from.y - center.y)
        val r1 = hypot(to.x - center.x, to.y - center.y)
        for (s in 1 until steps) {
            val t = s.toFloat() / steps.toFloat()
            val ang = a0 + delta * t
            val r = r0 + (r1 - r0) * t
            dest.add(Offset(center.x + cos(ang) * r, center.y + sin(ang) * r))
        }
    }

    private fun hashFloat(seed: Int, n: Int): Float {
        var x = seed xor (n * 0x27d4eb2d)
        x = (x xor (x ushr 15)) * 0x85ebca6b.toInt()
        x = x xor (x ushr 13)
        return ((x ushr 8) and 0x00FFFFFF).toFloat() / 16777215f
    }
}
