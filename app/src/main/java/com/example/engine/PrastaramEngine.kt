package com.example.engine

import android.graphics.Path as AndroidPath
import androidx.compose.ui.graphics.Path
import java.math.BigInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Muggula Prastāram mirror-curve combinatorial engine.
 *
 * Pulli dots lie on 2x integer lattice coordinates (DotCoord(x2, y2)), where unit spacing = 2.
 * Internal gates sit at midpoints GateCoord((x2a + x2b)/2, (y2a + y2b)/2).
 *
 * Open gate (true): strands cross diagonally through the gate midpoint.
 * Closed gate (false): strands bounce off the mirror wall at the gate midpoint,
 * scaled around each Pulli dot by [loopRadius] in [0.22f..0.52f].
 */
object PrastaramEngine {

    fun generateSquareDots(rows: Int, cols: Int): List<DotCoord> {
        val r = rows.coerceIn(2, 25)
        val c = cols.coerceIn(2, 25)
        val list = ArrayList<DotCoord>(r * c)
        for (row in 0 until r) {
            val y2 = -(r - 1) + 2 * row
            for (col in 0 until c) {
                val x2 = -(c - 1) + 2 * col
                list.add(DotCoord(x2, y2))
            }
        }
        return list
    }

    fun generateDiamondDots(peak: Int): List<DotCoord> {
        val p = peak.coerceIn(3, 21).let { if (it % 2 == 0) it + 1 else it }
        val radius = (p - 1) / 2
        val list = ArrayList<DotCoord>()
        for (ry in -radius..radius) {
            val maxRx = radius - abs(ry)
            for (rx in -maxRx..maxRx) {
                list.add(DotCoord(rx * 2, ry * 2))
            }
        }
        return list
    }

    fun parseRowFormula(formula: String): List<Int> {
        val nums = formula.split(Regex("[^0-9]+"))
            .mapNotNull { it.toIntOrNull()?.coerceIn(1, 25) }
        return if (nums.isEmpty()) listOf(1, 3, 3, 1) else nums
    }

    /**
     * Generates parity-aligned Pulli coordinates from a row sequence (e.g. 1-3-3-1, 3-5-3, 7-5-3-1).
     * Automatically centers each row; if adjacent rows share parity, dots align orthogonally with dx2=2, dy2=2.
     */
    fun dotsFromRows(rows: List<Int>): List<DotCoord> {
        val clean = rows.ifEmpty { listOf(1, 3, 3, 1) }
        val list = ArrayList<DotCoord>()
        val rowCount = clean.size
        for (r in 0 until rowCount) {
            val count = clean[r].coerceIn(1, 25)
            val y2 = -(rowCount - 1) + 2 * r
            for (i in 0 until count) {
                val x2 = -(count - 1) + 2 * i
                list.add(DotCoord(x2, y2))
            }
        }
        return list
    }

    fun customSeedDots(seed: String): List<DotCoord> = when (seed) {
        "Blank" -> emptyList()
        "3×3" -> generateSquareDots(3, 3)
        "5×5" -> generateSquareDots(5, 5)
        "1-5-1" -> generateDiamondDots(5)
        "1-3-3-1" -> dotsFromRows(listOf(1, 3, 3, 1))
        else -> generateSquareDots(3, 3)
    }

    /**
     * Non-destructively expands a concentric ring of Pulli dots around the existing lattice.
     */
    fun expandRingDots(existing: List<DotCoord>): List<DotCoord> {
        if (existing.isEmpty()) return generateSquareDots(3, 3)
        val set = existing.toHashSet()
        val additions = HashSet<DotCoord>()
        val offsets = listOf(-2 to 0, 2 to 0, 0 to -2, 0 to 2)
        for (d in existing) {
            for ((dx, dy) in offsets) {
                val candidate = DotCoord(d.x2 + dx, d.y2 + dy)
                if (candidate !in set) {
                    additions.add(candidate)
                }
            }
        }
        return (set + additions).sortedWith(compareBy({ it.y2 }, { it.x2 }))
    }

    fun isGateOpen(coord: GateCoord, openGates: Map<GateCoord, Boolean>): Boolean =
        openGates[coord] ?: coord.defaultOpen

    fun findGateSites(dots: List<DotCoord>): List<GateSite> {
        if (dots.isEmpty()) return emptyList()
        val dotSet = dots.toHashSet()
        val sites = ArrayList<GateSite>(dots.size * 3)
        for (d in dots) {
            val right = DotCoord(d.x2 + 2, d.y2)
            val hasRight = right in dotSet
            if (hasRight) {
                sites.add(
                    GateSite(
                        coord = GateCoord(d.x2 + 1, d.y2),
                        dotA = d,
                        dotB = right,
                        isHorizontalNeighbors = true
                    )
                )
            }
            val down = DotCoord(d.x2, d.y2 + 2)
            val hasDown = down in dotSet
            if (hasDown) {
                sites.add(
                    GateSite(
                        coord = GateCoord(d.x2, d.y2 + 1),
                        dotA = d,
                        dotB = down,
                        isHorizontalNeighbors = false
                    )
                )
            } else {
                // Staggered (Idai Pulli) adjacent-row neighbors: (x2 - 1, y2 + 2) and (x2 + 1, y2 + 2)
                val downLeft = DotCoord(d.x2 - 1, d.y2 + 2)
                if (downLeft in dotSet && DotCoord(d.x2 - 1, d.y2) !in dotSet) {
                    sites.add(
                        GateSite(
                            coord = GateCoord.staggered(d.x2 + downLeft.x2, d.y2 + downLeft.y2),
                            dotA = d,
                            dotB = downLeft,
                            isHorizontalNeighbors = false,
                            isStaggered = true,
                            isRowStaggered = true
                        )
                    )
                }
                val downRight = DotCoord(d.x2 + 1, d.y2 + 2)
                if (downRight in dotSet && DotCoord(d.x2 + 1, d.y2) !in dotSet) {
                    sites.add(
                        GateSite(
                            coord = GateCoord.staggered(d.x2 + downRight.x2, d.y2 + downRight.y2),
                            dotA = d,
                            dotB = downRight,
                            isHorizontalNeighbors = false,
                            isStaggered = true,
                            isRowStaggered = true
                        )
                    )
                }
            }
            if (!hasRight) {
                // Staggered adjacent-column neighbors: (x2 + 2, y2 - 1) and (x2 + 2, y2 + 1)
                val rightUp = DotCoord(d.x2 + 2, d.y2 - 1)
                if (rightUp in dotSet && DotCoord(d.x2, d.y2 - 1) !in dotSet) {
                    sites.add(
                        GateSite(
                            coord = GateCoord.staggered(d.x2 + rightUp.x2, d.y2 + rightUp.y2),
                            dotA = d,
                            dotB = rightUp,
                            isHorizontalNeighbors = true,
                            isStaggered = true,
                            isRowStaggered = false
                        )
                    )
                }
                val rightDown = DotCoord(d.x2 + 2, d.y2 + 1)
                if (rightDown in dotSet && DotCoord(d.x2, d.y2 + 1) !in dotSet) {
                    sites.add(
                        GateSite(
                            coord = GateCoord.staggered(d.x2 + rightDown.x2, d.y2 + rightDown.y2),
                            dotA = d,
                            dotB = rightDown,
                            isHorizontalNeighbors = true,
                            isStaggered = true,
                            isRowStaggered = false
                        )
                    )
                }
            }
        }
        return sites.sortedWith(compareBy({ it.coord.rawY4 }, { it.coord.rawX4 }))
    }

    /**
     * Returns the exact 2× integer center `(cx2, cy2)` of every 2×2 square of Pulli dots
     * `(TL, TR, BL, BR)` in [dots]. Each center hosts a tappable "Red Dot" diagonal cross gate
     * supporting `\` (`TL↔BR`), `/` (`TR↔BL`), or both (`✕`).
     */
    fun findDiagCrossCenters(dots: List<DotCoord>): List<DotCoord> {
        if (dots.size < 4) return emptyList()
        val dotSet = dots.toHashSet()
        val centers = ArrayList<DotCoord>(dots.size)
        for (tl in dots) {
            val tr = DotCoord(tl.x2 + 2, tl.y2)
            val bl = DotCoord(tl.x2, tl.y2 + 2)
            val br = DotCoord(tl.x2 + 2, tl.y2 + 2)
            if (tr in dotSet && bl in dotSet && br in dotSet) {
                centers.add(DotCoord(tl.x2 + 1, tl.y2 + 1))
            }
        }
        return centers.sortedWith(compareBy({ it.y2 }, { it.x2 }))
    }

    private data class DiagJump(
        val targetWall: GateCoord,
        val arrivalDirX: Int,
        val arrivalDirY: Int,
        val arrivalDot: DotCoord,
        val depControl: GridPoint,
        val midPoint: GridPoint,
        val arrControl: GridPoint
    )

    /**
     * Returns the two dot-wall coordinates `(wallOnDotA, wallOnDotB)` bridged by a staggered [site].
     */
    private fun staggeredWallEndpoints(site: GateSite): Pair<GateCoord, GateCoord> {
        return if (site.isRowStaggered) {
            GateCoord(site.dotA.x2, site.dotA.y2 + 1) to GateCoord(site.dotB.x2, site.dotB.y2 - 1)
        } else {
            GateCoord(site.dotA.x2 + 1, site.dotA.y2) to GateCoord(site.dotB.x2 - 1, site.dotB.y2)
        }
    }

    /**
     * Returns any other staggered gates in [allSites] that share an endpoint wall with [target].
     * Opening [target] closes these conflicting staggered bridges so every dot wall stays 4-regular.
     */
    fun conflictingStaggeredGates(target: GateSite, allSites: List<GateSite>): List<GateCoord> {
        if (!target.isStaggered) return emptyList()
        val (wA, wB) = staggeredWallEndpoints(target)
        return allSites.asSequence()
            .filter { it.isStaggered && it.coord != target.coord }
            .filter { other ->
                val (oA, oB) = staggeredWallEndpoints(other)
                oA == wA || oA == wB || oB == wA || oB == wB
            }
            .map { it.coord }
            .toList()
    }

    private data class EdgeKey(val x4: Int, val y4: Int, val dirX: Int, val dirY: Int)

    /**
     * Traces all closed Kolam loops across the Pulli lattice using mirror-reflection physics.
     *
     * Open internal gates remain pinned at exact midpoints `(x4/2, y4/2)` so crossing strands
     * intersect cleanly, while closed gates and outer boundary bounce vertices scale radially
     * around their owning Pulli dot according to [loopRadius] (`0.22f..0.52f` grid units).
     */
    /**
     * Protective clearance radius (the "yellow no-touch ring") around every Pulli dot
     * in grid units. Kolam loops and dragged green control handles stay strictly outside
     * this ring so strokes never touch or cut across a Pulli dot.
     */
    fun computeDotClearanceRadius(loopRadius: Float): Float {
        val r = loopRadius.coerceIn(0.22f, 0.52f)
        return min(r * 0.70f, 0.27f).coerceAtLeast(0.15f)
    }

    /**
     * Clamps a dragged green control handle so it stays outside its owning Pulli dot's
     * yellow clearance circle (and every neighboring Pulli dot's yellow clearance circle)
     * while staying within a generous reach radius from its owning dot.
     */
    fun enforceHandleClearance(
        target: GridPoint,
        owningDot: DotCoord,
        dots: List<DotCoord>,
        loopRadius: Float
    ): GridPoint {
        val clearanceR = computeDotClearanceRadius(loopRadius)
        val minOwnDist = clearanceR + 0.045f
        val maxOwnDist = 1.85f
        val minOtherDist = clearanceR + 0.04f

        var x = target.x
        var y = target.y

        // 1. Keep outside owning dot's yellow circle and within max pull reach
        var dx = x - owningDot.worldX
        var dy = y - owningDot.worldY
        var dist = hypot(dx, dy)
        if (dist < 1e-4f) {
            dx = minOwnDist
            dy = 0f
            dist = minOwnDist
        }
        if (dist < minOwnDist) {
            val scale = minOwnDist / dist
            x = owningDot.worldX + dx * scale
            y = owningDot.worldY + dy * scale
        } else if (dist > maxOwnDist) {
            val scale = maxOwnDist / dist
            x = owningDot.worldX + dx * scale
            y = owningDot.worldY + dy * scale
        }

        // 2. Push outside any other Pulli dot's yellow clearance circle (2 relaxation passes)
        repeat(2) {
            for (d in dots) {
                if (d == owningDot) continue
                val ox = x - d.worldX
                val oy = y - d.worldY
                val od = hypot(ox, oy)
                if (od < minOtherDist) {
                    if (od < 1e-4f) {
                        val awayX = owningDot.worldX - d.worldX
                        val awayY = owningDot.worldY - d.worldY
                        val awayD = hypot(awayX, awayY).coerceAtLeast(1e-4f)
                        x = d.worldX + (awayX / awayD) * minOtherDist
                        y = d.worldY + (awayY / awayD) * minOtherDist
                    } else {
                        val s = minOtherDist / od
                        x = d.worldX + ox * s
                        y = d.worldY + oy * s
                    }
                }
            }
            // Re-enforce owning dot clearance after neighbor push
            val rdx = x - owningDot.worldX
            val rdy = y - owningDot.worldY
            val rd = hypot(rdx, rdy)
            if (rd < minOwnDist && rd > 1e-4f) {
                val s = minOwnDist / rd
                x = owningDot.worldX + rdx * s
                y = owningDot.worldY + rdy * s
            }
        }
        return GridPoint(x, y)
    }

    private data class TracedLoopNode(
        val point: GridPoint,
        val basePoint: GridPoint,
        val owningDot: DotCoord,
        val isPulled: Boolean,
        val cornerCurvature: Float
    )

    private fun normalizeDirectedAngle(delta: Float, sign: Float): Float {
        val twoPi = (2.0 * PI).toFloat()
        var d = delta * sign
        while (d < 0f) d += twoPi
        while (d >= twoPi) d -= twoPi
        return d
    }

    private fun closestDistanceToSegment(
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        px: Float,
        py: Float
    ): Pair<Float, Float> {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-6f) {
            return hypot(px - ax, py - ay) to 0f
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val qx = ax + t * abx
        val qy = ay + t * aby
        return hypot(px - qx, py - qy) to t
    }

    /**
     * Inserts smooth tangent/arc waypoints around any Pulli dot's yellow clearance ring
     * whenever a pulled green-dot segment would otherwise dip too close to a Pulli dot.
     */
    private fun expandLoopWithDotClearance(
        nodes: List<TracedLoopNode>,
        dots: List<DotCoord>,
        baseCurvature: Float,
        loopRadius: Float
    ): Pair<List<GridPoint>, List<Float>> {
        val k = nodes.size
        if (k < 3 || nodes.none { it.isPulled }) {
            return nodes.map { it.point } to nodes.map { it.cornerCurvature }
        }

        val clearanceR = computeDotClearanceRadius(loopRadius)
        // Route slightly outside clearanceR so quadratic Bezier corner rounding stays outside clearanceR
        val routeR = clearanceR * 1.18f
        val arcCurvature = max(baseCurvature, 0.90f)

        val outPoints = ArrayList<GridPoint>(k * 2)
        val outCurvatures = ArrayList<Float>(k * 2)

        for (i in 0 until k) {
            val nodeA = nodes[i]
            val nodeB = nodes[(i + 1) % k]
            outPoints.add(nodeA.point)
            outCurvatures.add(nodeA.cornerCurvature)

            if (!nodeA.isPulled && !nodeB.isPulled) continue

            val segMinX = min(nodeA.point.x, nodeB.point.x) - routeR - 0.1f
            val segMaxX = max(nodeA.point.x, nodeB.point.x) + routeR + 0.1f
            val segMinY = min(nodeA.point.y, nodeB.point.y) - routeR - 0.1f
            val segMaxY = max(nodeA.point.y, nodeB.point.y) + routeR + 0.1f

            val obstructing = ArrayList<Pair<DotCoord, Float>>(2)
            for (d in dots) {
                val dx = d.worldX
                val dy = d.worldY
                if (dx < segMinX || dx > segMaxX || dy < segMinY || dy > segMaxY) continue
                val (dist, t) = closestDistanceToSegment(
                    nodeA.point.x, nodeA.point.y,
                    nodeB.point.x, nodeB.point.y,
                    dx, dy
                )
                if (dist < routeR - 0.004f && t > 0.001f && t < 0.999f) {
                    obstructing.add(d to t)
                }
            }
            if (obstructing.isEmpty()) continue
            obstructing.sortBy { it.second }

            var segStart = nodeA.point
            for ((dot, _) in obstructing.take(2)) {
                val dx = dot.worldX
                val dy = dot.worldY
                val (curDist, curT) = closestDistanceToSegment(
                    segStart.x, segStart.y,
                    nodeB.point.x, nodeB.point.y,
                    dx, dy
                )
                if (curDist >= routeR - 0.004f || curT <= 0.001f || curT >= 0.999f) continue

                val ax = segStart.x - dx
                val ay = segStart.y - dy
                val bx = nodeB.point.x - dx
                val by = nodeB.point.y - dy
                val distA = hypot(ax, ay).coerceAtLeast(1e-4f)
                val distB = hypot(bx, by).coerceAtLeast(1e-4f)

                val sign: Float = if (dot == nodeA.owningDot || dot == nodeB.owningDot) {
                    val origCross = (nodeA.basePoint.x - dx) * (nodeB.basePoint.y - dy) -
                        (nodeA.basePoint.y - dy) * (nodeB.basePoint.x - dx)
                    if (abs(origCross) > 1e-4f) {
                        if (origCross > 0f) 1f else -1f
                    } else {
                        val curCross = ax * by - ay * bx
                        if (curCross >= 0f) 1f else -1f
                    }
                } else {
                    val curCross = ax * by - ay * bx
                    if (curCross >= 0f) 1f else -1f
                }

                val angA = atan2(ay, ax)
                val angB = atan2(by, bx)
                val rawDelta = normalizeDirectedAngle(angB - angA, sign)

                val alphaA = if (distA > routeR) acos((routeR / distA).coerceIn(-1f, 1f)) else 0f
                val alphaB = if (distB > routeR) acos((routeR / distB).coerceIn(-1f, 1f)) else 0f
                val arcSpan = rawDelta - alphaA - alphaB

                if (arcSpan > 0.08f) {
                    val steps = max(2, ceil(arcSpan / 0.50f).toInt()).coerceAtMost(8)
                    val startTheta = angA + sign * alphaA
                    for (s in 0 until steps) {
                        val frac = if (steps == 1) 0.5f else s.toFloat() / (steps - 1).toFloat()
                        val theta = startTheta + sign * arcSpan * frac
                        val wp = GridPoint(dx + cos(theta) * routeR, dy + sin(theta) * routeR)
                        outPoints.add(wp)
                        outCurvatures.add(arcCurvature)
                        segStart = wp
                    }
                } else {
                    val midTheta = angA + sign * (rawDelta * 0.5f)
                    val wp = GridPoint(
                        dx + cos(midTheta) * (routeR * 1.04f),
                        dy + sin(midTheta) * (routeR * 1.04f)
                    )
                    outPoints.add(wp)
                    outCurvatures.add(arcCurvature)
                    segStart = wp
                }
            }
        }

        return outPoints to outCurvatures
    }

    /**
     * Exact Prastāram bounce-ray loop tracer with continuous [loopRadius] scaling,
     * interactive green-dot [vertexOffsets] control points, and yellow no-touch dot clearance.
     */
    fun traceLoops(
        dots: List<DotCoord>,
        openGates: Map<GateCoord, Boolean>,
        curvature: Float = 0.88f,
        loopRadius: Float = 0.45f,
        vertexOffsets: Map<LoopHandleKey, GridPoint> = emptyMap()
    ): List<KolamLoop> = traceLoopsWithHandles(
        dots = dots,
        openGates = openGates,
        curvature = curvature,
        loopRadius = loopRadius,
        vertexOffsets = vertexOffsets
    ).first

    fun traceLoopsWithHandles(
        dots: List<DotCoord>,
        openGates: Map<GateCoord, Boolean>,
        curvature: Float = 0.88f,
        loopRadius: Float = 0.45f,
        vertexOffsets: Map<LoopHandleKey, GridPoint> = emptyMap()
    ): Pair<List<KolamLoop>, List<LoopHandleInfo>> {
        if (dots.isEmpty()) return emptyList<KolamLoop>() to emptyList()
        val dotSet = dots.toHashSet()
        val sites = findGateSites(dots)
        val siteMap = sites.filterNot { it.isStaggered }.associateBy { it.coord }

        // Build non-conflicting bijective staggered wall bridges for active open Idai Pulli gates.
        val staggeredWallBridge = HashMap<GateCoord, Pair<GateCoord, GridPoint>>()
        for (site in sites) {
            if (!site.isStaggered) continue
            if (!isGateOpen(site.coord, openGates)) continue
            val (wallA, wallB) = staggeredWallEndpoints(site)
            if (wallA in staggeredWallBridge || wallB in staggeredWallBridge) continue
            if (wallA in siteMap || wallB in siteMap) continue
            val bridgeMid = GridPoint(site.coord.worldX, site.coord.worldY)
            staggeredWallBridge[wallA] = wallB to bridgeMid
            staggeredWallBridge[wallB] = wallA to bridgeMid
        }

        val clampedRadius = loopRadius.coerceIn(0.22f, 0.52f)
        val bounceScale = clampedRadius / 0.5f

        // Build exact 4-regular diagonal cross bridges through active "Red Dot" centers.
        val diagCenters = findDiagCrossCenters(dots)
        val diagBridge = HashMap<EdgeKey, DiagJump>()
        if (diagCenters.isNotEmpty() && openGates.isNotEmpty()) {
            for (c in diagCenters) {
                val cx2 = c.x2
                val cy2 = c.y2
                val bsOpen = isGateOpen(GateCoord.diagBackslash(cx2, cy2), openGates)
                val slOpen = isGateOpen(GateCoord.diagSlash(cx2, cy2), openGates)
                if (!bsOpen && !slOpen) continue
                val tl = DotCoord(cx2 - 1, cy2 - 1)
                val tr = DotCoord(cx2 + 1, cy2 - 1)
                val br = DotCoord(cx2 + 1, cy2 + 1)
                val bl = DotCoord(cx2 - 1, cy2 + 1)
                val wallT = GateCoord(cx2, cy2 - 1)
                val wallR = GateCoord(cx2 + 1, cy2)
                val wallB = GateCoord(cx2, cy2 + 1)
                val wallL = GateCoord(cx2 - 1, cy2)
                val mid = GridPoint(cx2 / 2f, cy2 / 2f)
                // Offset control points along a smooth S-ribbon so `\` and `/` form
                // distinct, plump 4-petal eye-loops around the Red Dot instead of overlapping `+` bars.
                val a = 0.265f
                val b = 0.125f
                if (bsOpen) {
                    diagBridge[EdgeKey(wallL.x2, wallL.y2, 1, -1)] = DiagJump(
                        targetWall = wallR, arrivalDirX = 1, arrivalDirY = -1, arrivalDot = br,
                        depControl = GridPoint(mid.x - a, mid.y - b),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x + a, mid.y + b)
                    )
                    diagBridge[EdgeKey(wallR.x2, wallR.y2, -1, 1)] = DiagJump(
                        targetWall = wallL, arrivalDirX = -1, arrivalDirY = 1, arrivalDot = tl,
                        depControl = GridPoint(mid.x + a, mid.y + b),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x - a, mid.y - b)
                    )
                    diagBridge[EdgeKey(wallT.x2, wallT.y2, -1, 1)] = DiagJump(
                        targetWall = wallB, arrivalDirX = -1, arrivalDirY = 1, arrivalDot = br,
                        depControl = GridPoint(mid.x - b, mid.y - a),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x + b, mid.y + a)
                    )
                    diagBridge[EdgeKey(wallB.x2, wallB.y2, 1, -1)] = DiagJump(
                        targetWall = wallT, arrivalDirX = 1, arrivalDirY = -1, arrivalDot = tl,
                        depControl = GridPoint(mid.x + b, mid.y + a),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x - b, mid.y - a)
                    )
                }
                if (slOpen) {
                    diagBridge[EdgeKey(wallT.x2, wallT.y2, 1, 1)] = DiagJump(
                        targetWall = wallB, arrivalDirX = 1, arrivalDirY = 1, arrivalDot = bl,
                        depControl = GridPoint(mid.x + b, mid.y - a),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x - b, mid.y + a)
                    )
                    diagBridge[EdgeKey(wallB.x2, wallB.y2, -1, -1)] = DiagJump(
                        targetWall = wallT, arrivalDirX = -1, arrivalDirY = -1, arrivalDot = tr,
                        depControl = GridPoint(mid.x - b, mid.y + a),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x + b, mid.y - a)
                    )
                    diagBridge[EdgeKey(wallR.x2, wallR.y2, -1, -1)] = DiagJump(
                        targetWall = wallL, arrivalDirX = -1, arrivalDirY = -1, arrivalDot = bl,
                        depControl = GridPoint(mid.x + a, mid.y - b),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x - a, mid.y + b)
                    )
                    diagBridge[EdgeKey(wallL.x2, wallL.y2, 1, 1)] = DiagJump(
                        targetWall = wallR, arrivalDirX = 1, arrivalDirY = 1, arrivalDot = tr,
                        depControl = GridPoint(mid.x - a, mid.y + b),
                        midPoint = mid,
                        arrControl = GridPoint(mid.x + a, mid.y - b)
                    )
                }
            }
        }

        val visited = HashSet<EdgeKey>(dots.size * 4)
        val loops = ArrayList<KolamLoop>()
        val handleMap = LinkedHashMap<LoopHandleKey, LoopHandleInfo>()

        val sortedDots = dots.sortedWith(compareBy({ it.y2 }, { it.x2 }))
        for (dot in sortedDots) {
            val startingRays = listOf(
                EdgeKey(dot.x2, dot.y2 - 1, 1, 1),
                EdgeKey(dot.x2 + 1, dot.y2, -1, 1),
                EdgeKey(dot.x2, dot.y2 + 1, -1, -1),
                EdgeKey(dot.x2 - 1, dot.y2, 1, -1)
            )
            for (startRay in startingRays) {
                if (startRay in visited) continue

                val tracedNodes = ArrayList<TracedLoopNode>()
                var curr = startRay
                var guard = 0
                var prevWasDiagJump = false
                val maxSteps = dots.size * 4 + 8

                while (curr !in visited && guard < maxSteps) {
                    visited.add(curr)
                    val diagJump = diagBridge[curr]
                    if (diagJump != null) {
                        val reverseJumpKey = EdgeKey(
                            diagJump.targetWall.x2,
                            diagJump.targetWall.y2,
                            -diagJump.arrivalDirX,
                            -diagJump.arrivalDirY
                        )
                        visited.add(reverseJumpKey)
                        val depPt = GridPoint(curr.x4 / 2f, curr.y4 / 2f)
                        val depDot1 = DotCoord(curr.x4, curr.y4 + curr.dirY)
                        val depDot2 = DotCoord(curr.x4 + curr.dirX, curr.y4)
                        val depDot = if (depDot1 in dotSet) depDot1 else depDot2
                        val ctrlCurvature = max(curvature, 0.85f)
                        tracedNodes.add(
                            TracedLoopNode(
                                point = depPt,
                                basePoint = depPt,
                                owningDot = depDot,
                                isPulled = false,
                                cornerCurvature = curvature
                            )
                        )
                        tracedNodes.add(
                            TracedLoopNode(
                                point = diagJump.depControl,
                                basePoint = diagJump.depControl,
                                owningDot = depDot,
                                isPulled = false,
                                cornerCurvature = ctrlCurvature
                            )
                        )
                        tracedNodes.add(
                            TracedLoopNode(
                                point = diagJump.midPoint,
                                basePoint = diagJump.midPoint,
                                owningDot = depDot,
                                isPulled = false,
                                cornerCurvature = 0f
                            )
                        )
                        tracedNodes.add(
                            TracedLoopNode(
                                point = diagJump.arrControl,
                                basePoint = diagJump.arrControl,
                                owningDot = diagJump.arrivalDot,
                                isPulled = false,
                                cornerCurvature = ctrlCurvature
                            )
                        )
                        val arrivalGate = diagJump.targetWall
                        val site = siteMap[arrivalGate]
                        val arrStaggered = staggeredWallBridge[arrivalGate]
                        val hitVerticalWall = (diagJump.arrivalDot.y2 == arrivalGate.y2)
                        val isGateOpen = site != null && isGateOpen(arrivalGate, openGates)
                        curr = when {
                            arrStaggered != null -> {
                                val targetWall = arrStaggered.first
                                EdgeKey(targetWall.x2, targetWall.y2, diagJump.arrivalDirX, diagJump.arrivalDirY)
                            }
                            isGateOpen -> EdgeKey(arrivalGate.x2, arrivalGate.y2, diagJump.arrivalDirX, diagJump.arrivalDirY)
                            hitVerticalWall -> EdgeKey(arrivalGate.x2, arrivalGate.y2, -diagJump.arrivalDirX, diagJump.arrivalDirY)
                            else -> EdgeKey(arrivalGate.x2, arrivalGate.y2, diagJump.arrivalDirX, -diagJump.arrivalDirY)
                        }
                        prevWasDiagJump = true
                        guard++
                        continue
                    }

                    val ex2 = curr.x4 + curr.dirX
                    val ey2 = curr.y4 + curr.dirY
                    val reverseKey = EdgeKey(ex2, ey2, -curr.dirX, -curr.dirY)
                    visited.add(reverseKey)

                    val candDot1 = DotCoord(curr.x4, ey2)
                    val candDot2 = DotCoord(ex2, curr.y4)
                    val currentDot = if (candDot1 in dotSet) candDot1 else candDot2

                    val departureGate = GateCoord(curr.x4, curr.y4)
                    val departureSite = siteMap[departureGate]
                    val depStaggered = staggeredWallBridge[departureGate]
                    val isDepartureOpen = prevWasDiagJump || depStaggered != null ||
                        (departureSite != null && isGateOpen(departureGate, openGates))
                    prevWasDiagJump = false

                    val rawX = curr.x4 / 2f
                    val rawY = curr.y4 / 2f
                    if (isDepartureOpen) {
                        val pt = depStaggered?.second ?: GridPoint(rawX, rawY)
                        tracedNodes.add(
                            TracedLoopNode(
                                point = pt,
                                basePoint = pt,
                                owningDot = currentDot,
                                isPulled = false,
                                cornerCurvature = curvature
                            )
                        )
                    } else {
                        val basePoint = if (abs(bounceScale - 1f) < 0.001f) {
                            GridPoint(rawX, rawY)
                        } else {
                            GridPoint(
                                x = currentDot.worldX + (rawX - currentDot.worldX) * bounceScale,
                                y = currentDot.worldY + (rawY - currentDot.worldY) * bounceScale
                            )
                        }
                        val handleKey = LoopHandleKey(
                            dotX2 = currentDot.x2,
                            dotY2 = currentDot.y2,
                            gateX2 = curr.x4,
                            gateY2 = curr.y4
                        )
                        val relOffset = vertexOffsets[handleKey]
                        val finalPoint = if (relOffset != null) {
                            enforceHandleClearance(
                                target = GridPoint(
                                    x = currentDot.worldX + relOffset.x,
                                    y = currentDot.worldY + relOffset.y
                                ),
                                owningDot = currentDot,
                                dots = dots,
                                loopRadius = clampedRadius
                            )
                        } else {
                            basePoint
                        }
                        val pullDist = hypot(finalPoint.x - basePoint.x, finalPoint.y - basePoint.y)
                        val isPulled = relOffset != null && pullDist > 0.025f
                        val tipCurvature = if (isPulled) {
                            val pullT = ((pullDist - 0.025f) / 0.26f).coerceIn(0f, 1f)
                            (curvature * (1f - 0.90f * pullT)).coerceAtLeast(0.04f)
                        } else {
                            curvature
                        }

                        handleMap[handleKey] = LoopHandleInfo(
                            key = handleKey,
                            dot = currentDot,
                            basePoint = basePoint,
                            currentPoint = finalPoint,
                            isPulled = isPulled
                        )

                        tracedNodes.add(
                            TracedLoopNode(
                                point = finalPoint,
                                basePoint = basePoint,
                                owningDot = currentDot,
                                isPulled = isPulled,
                                cornerCurvature = tipCurvature
                            )
                        )
                    }

                    val arrivalGate = GateCoord(ex2, ey2)
                    val site = siteMap[arrivalGate]
                    val arrStaggered = staggeredWallBridge[arrivalGate]
                    val hitVerticalWall = (currentDot.y2 == ey2)
                    val isGateOpen = site != null && isGateOpen(arrivalGate, openGates)

                    curr = when {
                        arrStaggered != null -> {
                            val targetWall = arrStaggered.first
                            EdgeKey(targetWall.x2, targetWall.y2, curr.dirX, curr.dirY)
                        }
                        isGateOpen -> EdgeKey(ex2, ey2, curr.dirX, curr.dirY)
                        hitVerticalWall -> EdgeKey(ex2, ey2, -curr.dirX, curr.dirY)
                        else -> EdgeKey(ex2, ey2, curr.dirX, -curr.dirY)
                    }
                    guard++
                }

                if (prevWasDiagJump && tracedNodes.isNotEmpty()) {
                    val closingPt = GridPoint(curr.x4 / 2f, curr.y4 / 2f)
                    tracedNodes[0] = tracedNodes[0].copy(
                        point = closingPt,
                        basePoint = closingPt,
                        isPulled = false,
                        cornerCurvature = curvature
                    )
                }

                if (tracedNodes.size >= 3) {
                    val (expandedVerts, expandedCurvatures) = expandLoopWithDotClearance(
                        nodes = tracedNodes,
                        dots = dots,
                        baseCurvature = curvature,
                        loopRadius = clampedRadius
                    )
                    loops.add(
                        buildLoopMetrics(
                            vertices = expandedVerts,
                            curvature = curvature,
                            colorIndex = loops.size,
                            vertexCurvatures = expandedCurvatures
                        )
                    )
                }
            }
        }
        return loops to handleMap.values.toList()
    }

    fun buildLoopMetrics(
        vertices: List<GridPoint>,
        curvature: Float,
        colorIndex: Int,
        vertexCurvatures: List<Float>? = null
    ): KolamLoop {
        val sampled = sampleLoopPolyline(vertices, curvature, samplesPerCorner = 8, vertexCurvatures = vertexCurvatures)
        val n = sampled.size
        val cumLen = FloatArray(n + 1)
        var totalLen = 0f
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var areaSum = 0f

        for (i in 0 until n) {
            val p1 = sampled[i]
            val p2 = sampled[(i + 1) % n]
            minX = min(minX, p1.x)
            maxX = max(maxX, p1.x)
            minY = min(minY, p1.y)
            maxY = max(maxY, p1.y)
            val seg = hypot(p2.x - p1.x, p2.y - p1.y)
            totalLen += seg
            cumLen[i + 1] = totalLen
            areaSum += (p1.x * p2.y - p2.x * p1.y)
        }
        return KolamLoop(
            vertices = vertices,
            sampledPoints = sampled,
            cumulativeLengths = cumLen,
            arcLength = totalLen,
            signedArea = areaSum * 0.5f,
            minX = if (n > 0) minX else 0f,
            maxX = if (n > 0) maxX else 0f,
            minY = if (n > 0) minY else 0f,
            maxY = if (n > 0) maxY else 0f,
            colorIndex = colorIndex,
            vertexCurvatures = vertexCurvatures ?: emptyList()
        )
    }

    /**
     * Samples the quadratic Bezier smoothed closed loop using per-vertex corner factor
     * f_i = clamp(vertexCurvatures[i] ?: curvature, 0..1) / 2.
     */
    fun sampleLoopPolyline(
        vertices: List<GridPoint>,
        curvature: Float,
        samplesPerCorner: Int = 8,
        vertexCurvatures: List<Float>? = null
    ): List<GridPoint> {
        val k = vertices.size
        if (k < 3) return vertices
        val hasPerVertex = vertexCurvatures != null && vertexCurvatures.size == k
        if (!hasPerVertex && curvature.coerceIn(0f, 1f) / 2f <= 0.001f) return vertices

        val out = ArrayList<GridPoint>(k * (samplesPerCorner + 1))
        for (i in 0 until k) {
            val prev = vertices[(i - 1 + k) % k]
            val curr = vertices[i]
            val next = vertices[(i + 1) % k]
            val c = (if (hasPerVertex) vertexCurvatures!![i] else curvature).coerceIn(0f, 1f)
            val f = c / 2f

            if (f <= 0.001f) {
                out.add(curr)
                continue
            }

            val pInX = curr.x + (prev.x - curr.x) * f
            val pInY = curr.y + (prev.y - curr.y) * f
            val pOutX = curr.x + (next.x - curr.x) * f
            val pOutY = curr.y + (next.y - curr.y) * f

            for (s in 0 until samplesPerCorner) {
                val t = s.toFloat() / samplesPerCorner.toFloat()
                val u = 1f - t
                val x = u * u * pInX + 2f * u * t * curr.x + t * t * pOutX
                val y = u * u * pInY + 2f * u * t * curr.y + t * t * pOutY
                out.add(GridPoint(x, y))
            }
        }
        return out
    }

    /**
     * Builds a Compose UI Path for a closed Kolam loop using exact quadratic Bezier corners
     * with per-vertex corner factor f_i = clamp(vertexCurvatures[i] ?: curvature, 0..1) / 2.
     */
    fun buildSmoothLoopComposePath(
        vertices: List<GridPoint>,
        curvature: Float,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f,
        vertexCurvatures: List<Float>? = null
    ): Path {
        val path = Path()
        val k = vertices.size
        if (k < 3) return path
        val hasPerVertex = vertexCurvatures != null && vertexCurvatures.size == k
        val defaultF = curvature.coerceIn(0f, 1f) / 2f
        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)

        fun tx(gx: Float, gy: Float): Float = centerX + (gx * cosR - gy * sinR) * scalePx
        fun ty(gx: Float, gy: Float): Float = centerY + (gx * sinR + gy * cosR) * scalePx

        if (!hasPerVertex && defaultF <= 0.001f) {
            path.moveTo(tx(vertices[0].x, vertices[0].y), ty(vertices[0].x, vertices[0].y))
            for (i in 1 until k) {
                path.lineTo(tx(vertices[i].x, vertices[i].y), ty(vertices[i].x, vertices[i].y))
            }
            path.close()
            return path
        }

        for (i in 0 until k) {
            val prev = vertices[(i - 1 + k) % k]
            val curr = vertices[i]
            val next = vertices[(i + 1) % k]
            val f = (if (hasPerVertex) vertexCurvatures!![i] else curvature).coerceIn(0f, 1f) / 2f

            if (f <= 0.001f) {
                val sx = tx(curr.x, curr.y)
                val sy = ty(curr.x, curr.y)
                if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                continue
            }

            val pInX = curr.x + (prev.x - curr.x) * f
            val pInY = curr.y + (prev.y - curr.y) * f
            val pOutX = curr.x + (next.x - curr.x) * f
            val pOutY = curr.y + (next.y - curr.y) * f

            val sxIn = tx(pInX, pInY)
            val syIn = ty(pInX, pInY)
            val sxCtrl = tx(curr.x, curr.y)
            val syCtrl = ty(curr.x, curr.y)
            val sxOut = tx(pOutX, pOutY)
            val syOut = ty(pOutX, pOutY)

            if (i == 0) {
                path.moveTo(sxIn, syIn)
            } else {
                path.lineTo(sxIn, syIn)
            }
            path.quadraticTo(sxCtrl, syCtrl, sxOut, syOut)
        }
        path.close()
        return path
    }

    /**
     * Builds an Android native Path (used for offscreen Bitmap PNG, AR composite, and A4 PDF export).
     */
    fun buildSmoothLoopAndroidPath(
        vertices: List<GridPoint>,
        curvature: Float,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f,
        vertexCurvatures: List<Float>? = null
    ): AndroidPath {
        val path = AndroidPath()
        val k = vertices.size
        if (k < 3) return path
        val hasPerVertex = vertexCurvatures != null && vertexCurvatures.size == k
        val defaultF = curvature.coerceIn(0f, 1f) / 2f
        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)

        fun tx(gx: Float, gy: Float): Float = centerX + (gx * cosR - gy * sinR) * scalePx
        fun ty(gx: Float, gy: Float): Float = centerY + (gx * sinR + gy * cosR) * scalePx

        if (!hasPerVertex && defaultF <= 0.001f) {
            path.moveTo(tx(vertices[0].x, vertices[0].y), ty(vertices[0].x, vertices[0].y))
            for (i in 1 until k) {
                path.lineTo(tx(vertices[i].x, vertices[i].y), ty(vertices[i].x, vertices[i].y))
            }
            path.close()
            return path
        }

        for (i in 0 until k) {
            val prev = vertices[(i - 1 + k) % k]
            val curr = vertices[i]
            val next = vertices[(i + 1) % k]
            val f = (if (hasPerVertex) vertexCurvatures!![i] else curvature).coerceIn(0f, 1f) / 2f

            if (f <= 0.001f) {
                val sx = tx(curr.x, curr.y)
                val sy = ty(curr.x, curr.y)
                if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                continue
            }

            val pInX = curr.x + (prev.x - curr.x) * f
            val pInY = curr.y + (prev.y - curr.y) * f
            val pOutX = curr.x + (next.x - curr.x) * f
            val pOutY = curr.y + (next.y - curr.y) * f

            val sxIn = tx(pInX, pInY)
            val syIn = ty(pInX, pInY)
            val sxCtrl = tx(curr.x, curr.y)
            val syCtrl = ty(curr.x, curr.y)
            val sxOut = tx(pOutX, pOutY)
            val syOut = ty(pOutX, pOutY)

            if (i == 0) {
                path.moveTo(sxIn, syIn)
            } else {
                path.lineTo(sxIn, syIn)
            }
            path.quadTo(sxCtrl, syCtrl, sxOut, syOut)
        }
        path.close()
        return path
    }

    /**
     * Builds a partial Compose Path along a loop's arc length [0..targetFraction].
     */
    fun buildPartialLoopComposePath(
        loop: KolamLoop,
        fraction: Float,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f
    ): Path {
        val path = Path()
        val pts = loop.sampledPoints
        if (pts.size < 2 || fraction <= 0f) return path
        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        fun tx(gx: Float, gy: Float): Float = centerX + (gx * cosR - gy * sinR) * scalePx
        fun ty(gx: Float, gy: Float): Float = centerY + (gx * sinR + gy * cosR) * scalePx

        val targetLen = (loop.arcLength * fraction.coerceIn(0f, 1f))
        val cum = loop.cumulativeLengths
        path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
        val n = pts.size
        for (i in 0 until n) {
            val nextPt = pts[(i + 1) % n]
            val endLen = cum[i + 1]
            if (endLen <= targetLen) {
                path.lineTo(tx(nextPt.x, nextPt.y), ty(nextPt.x, nextPt.y))
            } else {
                val startLen = cum[i]
                val segLen = (endLen - startLen).coerceAtLeast(1e-5f)
                val t = ((targetLen - startLen) / segLen).coerceIn(0f, 1f)
                val curPt = pts[i]
                val ix = curPt.x + (nextPt.x - curPt.x) * t
                val iy = curPt.y + (nextPt.y - curPt.y) * t
                path.lineTo(tx(ix, iy), ty(ix, iy))
                break
            }
        }
        return path
    }

    fun buildPartialLoopAndroidPath(
        loop: KolamLoop,
        fraction: Float,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f
    ): AndroidPath {
        val path = AndroidPath()
        val pts = loop.sampledPoints
        if (pts.size < 2 || fraction <= 0f) return path
        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        fun tx(gx: Float, gy: Float): Float = centerX + (gx * cosR - gy * sinR) * scalePx
        fun ty(gx: Float, gy: Float): Float = centerY + (gx * sinR + gy * cosR) * scalePx

        val targetLen = loop.arcLength * fraction.coerceIn(0f, 1f)
        val cum = loop.cumulativeLengths
        path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
        val n = pts.size
        for (i in 0 until n) {
            val nextPt = pts[(i + 1) % n]
            val endLen = cum[i + 1]
            if (endLen <= targetLen) {
                path.lineTo(tx(nextPt.x, nextPt.y), ty(nextPt.x, nextPt.y))
            } else {
                val startLen = cum[i]
                val segLen = (endLen - startLen).coerceAtLeast(1e-5f)
                val t = ((targetLen - startLen) / segLen).coerceIn(0f, 1f)
                val curPt = pts[i]
                val ix = curPt.x + (nextPt.x - curPt.x) * t
                val iy = curPt.y + (nextPt.y - curPt.y) * t
                path.lineTo(tx(ix, iy), ty(ix, iy))
                break
            }
        }
        return path
    }

    /**
     * Encodes the gate configuration as a 1-based BigInteger Piṅgala index in [1 .. 2^N].
     * #1 = All Open (Pure Weave), 2^N = All Closed.
     */
    fun encodePingalaIndex(sites: List<GateSite>, openGates: Map<GateCoord, Boolean>): BigInteger {
        var mask = BigInteger.ZERO
        for (i in sites.indices) {
            val isOpen = isGateOpen(sites[i].coord, openGates)
            if (!isOpen) {
                mask = mask.setBit(i)
            }
        }
        return mask.add(BigInteger.ONE)
    }

    fun decodePingalaIndex(sites: List<GateSite>, index: BigInteger): Map<GateCoord, Boolean> {
        val clamped = if (index < BigInteger.ONE) BigInteger.ONE else index
        val mask = clamped.subtract(BigInteger.ONE)
        val result = LinkedHashMap<GateCoord, Boolean>(sites.size)
        for (i in sites.indices) {
            val isClosed = mask.testBit(i)
            result[sites[i].coord] = !isClosed
        }
        return result
    }

    /**
     * Smooths a hand-drawn polyline using Chaikin corner-cutting.
     * Open strokes preserve endpoints; closed loops smooth cyclically across the seam.
     */
    fun smoothMarkerPolyline(
        rawPoints: List<GridPoint>,
        passes: Int = 2,
        isClosed: Boolean = false
    ): List<GridPoint> {
        if (rawPoints.size <= 2) return rawPoints
        var pts = if (isClosed && rawPoints.size >= 4) {
            val endDist = hypot(rawPoints.last().x - rawPoints.first().x, rawPoints.last().y - rawPoints.first().y)
            if (endDist < 0.05f) rawPoints.dropLast(1) else rawPoints
        } else {
            rawPoints
        }
        repeat(passes.coerceIn(1, 4)) {
            if (pts.size <= 2) return pts
            if (isClosed && pts.size >= 3) {
                val next = ArrayList<GridPoint>(pts.size * 2)
                for (i in pts.indices) {
                    val a = pts[i]
                    val b = pts[(i + 1) % pts.size]
                    next.add(GridPoint(a.x * 0.75f + b.x * 0.25f, a.y * 0.75f + b.y * 0.25f))
                    next.add(GridPoint(a.x * 0.25f + b.x * 0.75f, a.y * 0.25f + b.y * 0.75f))
                }
                pts = next
            } else {
                val next = ArrayList<GridPoint>(pts.size * 2)
                next.add(pts.first())
                for (i in 0 until pts.size - 1) {
                    val a = pts[i]
                    val b = pts[i + 1]
                    next.add(GridPoint(a.x * 0.75f + b.x * 0.25f, a.y * 0.75f + b.y * 0.25f))
                    next.add(GridPoint(a.x * 0.25f + b.x * 0.75f, a.y * 0.25f + b.y * 0.75f))
                }
                next.add(pts.last())
                pts = next
            }
        }
        return pts
    }

    /**
     * Filters high-frequency touch jitter, optionally enforces Pulli dot clearance,
     * and applies Chaikin corner-cutting for clean hand-drawn marker curves.
     */
    fun refineMarkerStrokePoints(
        rawPoints: List<GridPoint>,
        dots: List<DotCoord>,
        loopRadius: Float,
        strokeWidthDp: Float,
        isClosed: Boolean = false,
        dotClearanceEnabled: Boolean = true,
        smoothingPasses: Int = 2
    ): List<GridPoint> {
        if (rawPoints.size < 2) return rawPoints
        val minSpacing = 0.032f
        val filtered = ArrayList<GridPoint>(rawPoints.size)
        filtered.add(rawPoints.first())
        for (i in 1 until rawPoints.size) {
            val prev = filtered.last()
            val cur = rawPoints[i]
            if (hypot(cur.x - prev.x, cur.y - prev.y) >= minSpacing || i == rawPoints.lastIndex) {
                filtered.add(cur)
            }
        }
        val base = if (filtered.size >= 2) filtered else rawPoints
        val closeLoop = isClosed && base.size >= 4
        if (!dotClearanceEnabled || dots.isEmpty()) {
            return smoothMarkerPolyline(base, passes = smoothingPasses, isClosed = closeLoop)
        }
        val clearanceR = computeMarkerDotClearanceRadius(
            loopRadius = loopRadius,
            strokeWidthDp = strokeWidthDp
        )
        val clearedRaw = enforceMarkerDotClearance(
            points = base,
            dots = dots,
            clearanceRadius = clearanceR,
            isClosed = closeLoop
        )
        val smoothed = smoothMarkerPolyline(clearedRaw, passes = smoothingPasses, isClosed = closeLoop)
        return enforceMarkerDotClearance(
            points = smoothed,
            dots = dots,
            clearanceRadius = clearanceR,
            isClosed = closeLoop && smoothed.size >= 3
        )
    }

    /**
     * Expands a single marker stroke polyline across the active symmetry axes in [axisMode],
     * deduplicating branches that overlap onto an axis of symmetry.
     */
    fun expandSymmetricMarkerStrokes(
        points: List<GridPoint>,
        axisMode: DrawAxisMode
    ): List<List<GridPoint>> {
        if (points.size < 2 || axisMode == DrawAxisMode.NIL) return listOf(points)
        val transforms: List<(GridPoint) -> GridPoint> = when (axisMode) {
            DrawAxisMode.NIL -> listOf { p -> p }
            DrawAxisMode.HORI -> listOf(
                { p -> p },
                { p -> GridPoint(p.x, -p.y) }
            )
            DrawAxisMode.VERT -> listOf(
                { p -> p },
                { p -> GridPoint(-p.x, p.y) }
            )
            DrawAxisMode.BOTH -> listOf(
                { p -> p },
                { p -> GridPoint(-p.x, p.y) },
                { p -> GridPoint(p.x, -p.y) },
                { p -> GridPoint(-p.x, -p.y) }
            )
            DrawAxisMode.EIGHT_X -> listOf(
                { p -> p },
                { p -> GridPoint(-p.x, p.y) },
                { p -> GridPoint(p.x, -p.y) },
                { p -> GridPoint(-p.x, -p.y) },
                { p -> GridPoint(p.y, p.x) },
                { p -> GridPoint(-p.y, p.x) },
                { p -> GridPoint(p.y, -p.x) },
                { p -> GridPoint(-p.y, -p.x) }
            )
        }
        val results = ArrayList<List<GridPoint>>(transforms.size)
        for (tx in transforms) {
            val branch = points.map(tx)
            val isDuplicate = results.any { existing ->
                existing.size == branch.size &&
                    existing.indices.all { idx ->
                        hypot(existing[idx].x - branch[idx].x, existing[idx].y - branch[idx].y) < 0.04f
                    }
            }
            if (!isDuplicate) {
                results.add(branch)
            }
        }
        return results
    }

    /**
     * Protective no-touch clearance radius around every Pulli dot (in grid units) for freehand marker lines.
     * Ensures strokes curve cleanly around placed dots without touching or crossing over them.
     */
    fun computeMarkerDotClearanceRadius(
        loopRadius: Float,
        strokeWidthDp: Float = 12f
    ): Float {
        val baseClearance = computeDotClearanceRadius(loopRadius)
        val strokeHalfGrid = strokeWidthDp.coerceIn(4f, 24f) * 0.0085f
        return max(baseClearance + 0.06f, 0.22f + strokeHalfGrid).coerceIn(0.24f, 0.39f)
    }

    /**
     * Pushes vertices and deflects straight segments (including the closing edge if [isClosed])
     * strictly outside [clearanceRadius] around every dot in [dots].
     */
    fun enforceMarkerDotClearance(
        points: List<GridPoint>,
        dots: List<DotCoord>,
        clearanceRadius: Float,
        isClosed: Boolean = false
    ): List<GridPoint> {
        if (points.isEmpty() || dots.isEmpty()) return points
        val safeR = clearanceRadius.coerceIn(0.18f, 0.44f)

        fun pushPointOut(p: GridPoint, hintDirX: Float, hintDirY: Float): GridPoint {
            var x = p.x
            var y = p.y
            repeat(2) {
                for (dot in dots) {
                    val dx = x - dot.worldX
                    val dy = y - dot.worldY
                    val d = hypot(dx, dy)
                    if (d < safeR) {
                        val pushR = safeR + 0.004f
                        if (d > 1e-4f) {
                            val s = pushR / d
                            x = dot.worldX + dx * s
                            y = dot.worldY + dy * s
                        } else {
                            val hl = hypot(hintDirX, hintDirY)
                            val nx = if (hl > 1e-4f) -hintDirY / hl else 1f
                            val ny = if (hl > 1e-4f) hintDirX / hl else 0f
                            x = dot.worldX + nx * pushR
                            y = dot.worldY + ny * pushR
                        }
                    }
                }
            }
            return GridPoint(x, y)
        }

        // 1. Ensure all existing vertices sit outside every dot's clearance circle
        val pushed = ArrayList<GridPoint>(points.size)
        for (i in points.indices) {
            val prev = if (i > 0) points[i - 1] else points.getOrNull(i + 1)
            val hx = if (prev != null) points[i].x - prev.x else 1f
            val hy = if (prev != null) points[i].y - prev.y else 0f
            pushed.add(pushPointOut(points[i], hx, hy))
        }
        if (pushed.size < 2) return pushed

        // 2. Deflect any segment (A -> B) whose interior passes closer than safeR to any dot
        val routeR = safeR * 1.07f
        val deflected = ArrayList<GridPoint>(pushed.size * 2)
        val segCount = if (isClosed && pushed.size >= 3) pushed.size else pushed.size - 1

        for (i in 0 until segCount) {
            val a = pushed[i]
            val b = pushed[(i + 1) % pushed.size]
            if (i == 0) deflected.add(a)

            val segMinX = min(a.x, b.x) - routeR - 0.08f
            val segMaxX = max(a.x, b.x) + routeR + 0.08f
            val segMinY = min(a.y, b.y) - routeR - 0.08f
            val segMaxY = max(a.y, b.y) + routeR + 0.08f

            val obstructing = ArrayList<Pair<DotCoord, Float>>(2)
            for (dot in dots) {
                val dx = dot.worldX
                val dy = dot.worldY
                if (dx < segMinX || dx > segMaxX || dy < segMinY || dy > segMaxY) continue
                val (dist, t) = closestDistanceToSegment(a.x, a.y, b.x, b.y, dx, dy)
                if (dist < safeR - 0.002f && t > 0.001f && t < 0.999f) {
                    obstructing.add(dot to t)
                }
            }
            if (obstructing.isNotEmpty()) {
                obstructing.sortBy { it.second }
                var curStart = a
                for ((dot, _) in obstructing.take(3)) {
                    val dx = dot.worldX
                    val dy = dot.worldY
                    val (curDist, curT) = closestDistanceToSegment(curStart.x, curStart.y, b.x, b.y, dx, dy)
                    if (curDist >= safeR - 0.002f || curT <= 0.001f || curT >= 0.999f) continue

                    val ax = curStart.x - dx
                    val ay = curStart.y - dy
                    val bx = b.x - dx
                    val by = b.y - dy
                    val distA = hypot(ax, ay).coerceAtLeast(1e-4f)
                    val distB = hypot(bx, by).coerceAtLeast(1e-4f)

                    val cross = ax * by - ay * bx
                    val sign = if (cross >= 0f) 1f else -1f
                    val angA = atan2(ay, ax)
                    val angB = atan2(by, bx)
                    val rawDelta = normalizeDirectedAngle(angB - angA, sign)

                    val alphaA = if (distA > routeR) acos((routeR / distA).coerceIn(-1f, 1f)) else 0f
                    val alphaB = if (distB > routeR) acos((routeR / distB).coerceIn(-1f, 1f)) else 0f
                    val arcSpan = rawDelta - alphaA - alphaB

                    if (arcSpan > 0.08f) {
                        val steps = max(2, ceil(arcSpan / 0.42f).toInt()).coerceAtMost(7)
                        val startTheta = angA + sign * alphaA
                        for (s in 0 until steps) {
                            val frac = if (steps == 1) 0.5f else s.toFloat() / (steps - 1).toFloat()
                            val theta = startTheta + sign * arcSpan * frac
                            val wp = pushPointOut(
                                GridPoint(dx + cos(theta) * routeR, dy + sin(theta) * routeR),
                                b.x - curStart.x,
                                b.y - curStart.y
                            )
                            deflected.add(wp)
                            curStart = wp
                        }
                    } else {
                        val midTheta = angA + sign * (rawDelta * 0.5f)
                        val wp = pushPointOut(
                            GridPoint(dx + cos(midTheta) * (routeR * 1.03f), dy + sin(midTheta) * (routeR * 1.03f)),
                            b.x - curStart.x,
                            b.y - curStart.y
                        )
                        deflected.add(wp)
                        curStart = wp
                    }
                }
            }

            if (i < pushed.size - 1) {
                deflected.add(b)
            }
        }
        return deflected
    }

    /**
     * Re-projects all marker strokes around the current [dots] whenever Pulli dots are added or moved,
     * ensuring no line touches or passes across any placed dot.
     */
    fun reprojectMarkerStrokesAroundDots(
        strokes: List<FreehandMarkerStroke>,
        dots: List<DotCoord>,
        loopRadius: Float
    ): List<FreehandMarkerStroke> {
        if (strokes.isEmpty() || dots.isEmpty()) return strokes
        return strokes.map { stroke ->
            if (stroke.points.size < 2) {
                stroke
            } else {
                val clearanceR = computeMarkerDotClearanceRadius(loopRadius, stroke.widthDp)
                val projected = enforceMarkerDotClearance(
                    points = stroke.points,
                    dots = dots,
                    clearanceRadius = clearanceR,
                    isClosed = stroke.isClosed
                )
                stroke.copy(points = projected)
            }
        }
    }

    /**
     * Computes arc-length sampled representation for an open or closed freehand marker stroke.
     */
    fun sampleOpenMarkerStroke(
        stroke: FreehandMarkerStroke,
        dots: List<DotCoord> = emptyList(),
        loopRadius: Float = 0.45f
    ): SampledMarkerStroke {
        val clearedInput = if (dots.isNotEmpty() && stroke.points.size >= 2) {
            val clearanceR = computeMarkerDotClearanceRadius(loopRadius, stroke.widthDp)
            enforceMarkerDotClearance(
                points = stroke.points,
                dots = dots,
                clearanceRadius = clearanceR,
                isClosed = stroke.isClosed
            )
        } else {
            stroke.points
        }
        val smoothedBase = smoothMarkerPolyline(clearedInput, passes = 2, isClosed = stroke.isClosed)
        val safeSmoothed = if (dots.isNotEmpty() && smoothedBase.size >= 2) {
            val clearanceR = computeMarkerDotClearanceRadius(loopRadius, stroke.widthDp)
            enforceMarkerDotClearance(
                points = smoothedBase,
                dots = dots,
                clearanceRadius = clearanceR,
                isClosed = stroke.isClosed && smoothedBase.size >= 3
            )
        } else {
            smoothedBase
        }
        val closedFlag = stroke.isClosed && safeSmoothed.size >= 3
        val smoothed = if (closedFlag) {
            safeSmoothed + safeSmoothed.first()
        } else {
            safeSmoothed
        }
        val n = smoothed.size
        if (n < 2) {
            return SampledMarkerStroke(
                sampledPoints = smoothed,
                cumulativeLengths = FloatArray(n),
                arcLength = 0f,
                colorHex = stroke.colorHex,
                widthDp = stroke.widthDp.coerceIn(3f, 24f),
                isClosed = false,
                brushStyle = stroke.brushStyle,
                opacity = stroke.opacity.coerceIn(0.2f, 1f)
            )
        }
        val cum = FloatArray(n)
        var total = 0f
        for (i in 1 until n) {
            val prev = smoothed[i - 1]
            val cur = smoothed[i]
            total += hypot(cur.x - prev.x, cur.y - prev.y)
            cum[i] = total
        }
        return SampledMarkerStroke(
            sampledPoints = smoothed,
            cumulativeLengths = cum,
            arcLength = total,
            colorHex = stroke.colorHex,
            widthDp = stroke.widthDp.coerceIn(3f, 24f),
            isClosed = closedFlag,
            brushStyle = stroke.brushStyle,
            opacity = stroke.opacity.coerceIn(0.2f, 1f)
        )
    }

    /**
     * Finds the topmost marker stroke hit near [worldX], [worldY] for tap-to-erase.
     */
    fun findNearestMarkerStrokeIndex(
        worldX: Float,
        worldY: Float,
        strokes: List<FreehandMarkerStroke>,
        maxBaseDistGrid: Float = 0.28f,
        scalePx: Float = 52f,
        densityPx: Float = 2.5f
    ): Int? {
        if (strokes.isEmpty()) return null
        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (idx in strokes.indices.reversed()) {
            val s = strokes[idx]
            val pts = s.points
            if (pts.size < 2) continue
            val strokeHitRadius = max(
                maxBaseDistGrid,
                ((s.widthDp * 0.55f + 12f) * densityPx) / scalePx.coerceAtLeast(16f)
            )
            var minStrokeDist = Float.MAX_VALUE
            for (i in 0 until pts.size - 1) {
                val d = distancePointToSegment(
                    px = worldX,
                    py = worldY,
                    ax = pts[i].x,
                    ay = pts[i].y,
                    bx = pts[i + 1].x,
                    by = pts[i + 1].y
                )
                if (d < minStrokeDist) minStrokeDist = d
            }
            if (s.isClosed && pts.size >= 3) {
                val closeDist = distancePointToSegment(
                    px = worldX,
                    py = worldY,
                    ax = pts.last().x,
                    ay = pts.last().y,
                    bx = pts.first().x,
                    by = pts.first().y
                )
                if (closeDist < minStrokeDist) minStrokeDist = closeDist
            }
            if (minStrokeDist <= strokeHitRadius && minStrokeDist < bestDist) {
                bestDist = minStrokeDist
                bestIdx = idx
            }
        }
        return bestIdx
    }

    private fun distancePointToSegment(
        px: Float,
        py: Float,
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq <= 1e-7f) return hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cy = ay + aby * t
        return hypot(px - cx, py - cy)
    }

    fun buildOpenMarkerComposePath(
        sampled: SampledMarkerStroke,
        fraction: Float = 1f,
        gridCenterX: Float = 0f,
        gridCenterY: Float = 0f,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f
    ): Path {
        val path = Path()
        val pts = sampled.sampledPoints
        val clampedFrac = fraction.coerceIn(0f, 1f)
        if (pts.size < 2 || clampedFrac <= 0.0005f) return path

        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        fun tx(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerX + (dx * cosR - dy * sinR) * scalePx
        }
        fun ty(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerY + (dx * sinR + dy * cosR) * scalePx
        }

        if (clampedFrac >= 0.999f && sampled.isClosed && pts.size >= 4) {
            val m = pts.size - 1
            val startMidX = (pts[m - 1].x + pts[0].x) * 0.5f
            val startMidY = (pts[m - 1].y + pts[0].y) * 0.5f
            path.moveTo(tx(startMidX, startMidY), ty(startMidX, startMidY))
            for (i in 0 until m) {
                val curr = pts[i]
                val next = pts[(i + 1) % m]
                val midX = (curr.x + next.x) * 0.5f
                val midY = (curr.y + next.y) * 0.5f
                path.quadraticTo(tx(curr.x, curr.y), ty(curr.x, curr.y), tx(midX, midY), ty(midX, midY))
            }
            path.close()
            return path
        }

        if (clampedFrac >= 0.999f && pts.size >= 3) {
            path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
            for (i in 1 until pts.size - 1) {
                val curr = pts[i]
                val next = pts[i + 1]
                val midX = (curr.x + next.x) * 0.5f
                val midY = (curr.y + next.y) * 0.5f
                path.quadraticTo(tx(curr.x, curr.y), ty(curr.x, curr.y), tx(midX, midY), ty(midX, midY))
            }
            val last = pts.last()
            path.lineTo(tx(last.x, last.y), ty(last.x, last.y))
            return path
        }

        val targetLen = sampled.arcLength * clampedFrac
        val cum = sampled.cumulativeLengths
        path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
        for (i in 1 until pts.size) {
            val endLen = cum[i]
            val nextPt = pts[i]
            if (endLen <= targetLen || clampedFrac >= 0.999f) {
                path.lineTo(tx(nextPt.x, nextPt.y), ty(nextPt.x, nextPt.y))
            } else {
                val startLen = cum[i - 1]
                val segLen = (endLen - startLen).coerceAtLeast(1e-5f)
                val t = ((targetLen - startLen) / segLen).coerceIn(0f, 1f)
                val curPt = pts[i - 1]
                val ix = curPt.x + (nextPt.x - curPt.x) * t
                val iy = curPt.y + (nextPt.y - curPt.y) * t
                path.lineTo(tx(ix, iy), ty(ix, iy))
                break
            }
        }
        return path
    }

    fun buildOpenMarkerAndroidPath(
        sampled: SampledMarkerStroke,
        fraction: Float = 1f,
        gridCenterX: Float = 0f,
        gridCenterY: Float = 0f,
        scalePx: Float,
        centerX: Float,
        centerY: Float,
        rotationDeg: Float = 0f
    ): AndroidPath {
        val path = AndroidPath()
        val pts = sampled.sampledPoints
        val clampedFrac = fraction.coerceIn(0f, 1f)
        if (pts.size < 2 || clampedFrac <= 0.0005f) return path

        val rad = rotationDeg * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)
        fun tx(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerX + (dx * cosR - dy * sinR) * scalePx
        }
        fun ty(gx: Float, gy: Float): Float {
            val dx = gx - gridCenterX
            val dy = gy - gridCenterY
            return centerY + (dx * sinR + dy * cosR) * scalePx
        }

        if (clampedFrac >= 0.999f && sampled.isClosed && pts.size >= 4) {
            val m = pts.size - 1
            val startMidX = (pts[m - 1].x + pts[0].x) * 0.5f
            val startMidY = (pts[m - 1].y + pts[0].y) * 0.5f
            path.moveTo(tx(startMidX, startMidY), ty(startMidX, startMidY))
            for (i in 0 until m) {
                val curr = pts[i]
                val next = pts[(i + 1) % m]
                val midX = (curr.x + next.x) * 0.5f
                val midY = (curr.y + next.y) * 0.5f
                path.quadTo(tx(curr.x, curr.y), ty(curr.x, curr.y), tx(midX, midY), ty(midX, midY))
            }
            path.close()
            return path
        }

        if (clampedFrac >= 0.999f && pts.size >= 3) {
            path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
            for (i in 1 until pts.size - 1) {
                val curr = pts[i]
                val next = pts[i + 1]
                val midX = (curr.x + next.x) * 0.5f
                val midY = (curr.y + next.y) * 0.5f
                path.quadTo(tx(curr.x, curr.y), ty(curr.x, curr.y), tx(midX, midY), ty(midX, midY))
            }
            val last = pts.last()
            path.lineTo(tx(last.x, last.y), ty(last.x, last.y))
            return path
        }

        val targetLen = sampled.arcLength * clampedFrac
        val cum = sampled.cumulativeLengths
        path.moveTo(tx(pts[0].x, pts[0].y), ty(pts[0].x, pts[0].y))
        for (i in 1 until pts.size) {
            val endLen = cum[i]
            val nextPt = pts[i]
            if (endLen <= targetLen || clampedFrac >= 0.999f) {
                path.lineTo(tx(nextPt.x, nextPt.y), ty(nextPt.x, nextPt.y))
            } else {
                val startLen = cum[i - 1]
                val segLen = (endLen - startLen).coerceAtLeast(1e-5f)
                val t = ((targetLen - startLen) / segLen).coerceIn(0f, 1f)
                val curPt = pts[i - 1]
                val ix = curPt.x + (nextPt.x - curPt.x) * t
                val iy = curPt.y + (nextPt.y - curPt.y) * t
                path.lineTo(tx(ix, iy), ty(ix, iy))
                break
            }
        }
        return path
    }

    fun analyzeGeometry(design: KolamDesign): KolamGeometry {
        val sites = findGateSites(design.dots)
        val (loops, loopHandles) = if (design.hideAutoWeave) {
            emptyList<KolamLoop>() to emptyList()
        } else {
            traceLoopsWithHandles(
                dots = design.dots,
                openGates = design.openGates,
                curvature = design.curvature,
                loopRadius = design.loopRadius,
                vertexOffsets = design.vertexOffsets
            )
        }
        val markerMetrics = design.resolvedMarkerStrokes
            .filter { it.points.size >= 2 }
            .map { sampleOpenMarkerStroke(it, dots = design.dots, loopRadius = design.loopRadius) }
            .filter { it.arcLength > 0.002f }
        val markerTotalLen = markerMetrics.sumOf { it.arcLength.toDouble() }.toFloat()

        val totalLen = loops.sumOf { it.arcLength.toDouble() }.toFloat()
        val totalArea = loops.sumOf { it.absArea.toDouble() }.toFloat()
        val totalComb = if (sites.size <= 1024) BigInteger.ONE.shiftLeft(sites.size) else BigInteger.ONE.shiftLeft(1024)
        val pingala = encodePingalaIndex(sites, design.openGates)
        val symList = detectSupportedSymmetries(design.dots, sites, design.openGates)

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (d in design.dots) {
            minX = min(minX, d.worldX - 0.65f)
            maxX = max(maxX, d.worldX + 0.65f)
            minY = min(minY, d.worldY - 0.65f)
            maxY = max(maxY, d.worldY + 0.65f)
        }
        for (l in loops) {
            minX = min(minX, l.minX)
            maxX = max(maxX, l.maxX)
            minY = min(minY, l.minY)
            maxY = max(maxY, l.maxY)
        }
        for (m in markerMetrics) {
            for (pt in m.sampledPoints) {
                minX = min(minX, pt.x - 0.35f)
                maxX = max(maxX, pt.x + 0.35f)
                minY = min(minY, pt.y - 0.35f)
                maxY = max(maxY, pt.y + 0.35f)
            }
        }
        if (minX == Float.MAX_VALUE) {
            minX = -1f; maxX = 1f; minY = -1f; maxY = 1f
        }

        return KolamGeometry(
            loops = loops,
            gateSites = sites,
            totalLength = totalLen,
            totalArea = totalArea,
            loopCount = loops.size,
            pingalaIndex = pingala,
            totalCombinations = totalComb,
            symmetrySupport = symList,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            loopHandles = loopHandles,
            markerStrokeMetrics = markerMetrics,
            markerTotalLength = markerTotalLen,
            diagCrossCenters = findDiagCrossCenters(design.dots)
        )
    }

    fun detectSupportedSymmetries(
        dots: List<DotCoord>,
        sites: List<GateSite>,
        openGates: Map<GateCoord, Boolean>
    ): List<SymmetryClass> {
        if (dots.isEmpty()) return emptyList()
        val dotSet = dots.toHashSet()
        val siteSet = sites.map { it.coord }.toHashSet()
        fun isOpen(g: GateCoord): Boolean = isGateOpen(g, openGates)

        val hasMirrorH = dots.all { DotCoord(it.x2, -it.y2) in dotSet } &&
            sites.all { g ->
                val p = g.coord.mirrorY()
                p in siteSet && isOpen(g.coord) == isOpen(p)
            }
        val hasMirrorV = dots.all { DotCoord(-it.x2, it.y2) in dotSet } &&
            sites.all { g ->
                val p = g.coord.mirrorX()
                p in siteSet && isOpen(g.coord) == isOpen(p)
            }
        val hasC2 = dots.all { DotCoord(-it.x2, -it.y2) in dotSet } &&
            sites.all { g ->
                val p = g.coord.mirrorBoth()
                p in siteSet && isOpen(g.coord) == isOpen(p)
            }
        val hasC4 = dots.all { DotCoord(-it.y2, it.x2) in dotSet } &&
            sites.all { g ->
                val p = g.coord.rotateQuarterTurnsCw(1)
                p in siteSet && isOpen(g.coord) == isOpen(p)
            }
        val hasDiag = dots.all { DotCoord(it.y2, it.x2) in dotSet } &&
            sites.all { g ->
                val p = g.coord.swapXY()
                p in siteSet && isOpen(g.coord) == isOpen(p)
            }

        val list = ArrayList<SymmetryClass>()
        if (hasC4 && hasMirrorH && hasMirrorV && hasDiag) list.add(SymmetryClass.D4)
        if (hasC4) list.add(SymmetryClass.C4)
        if (hasC2) list.add(SymmetryClass.C2)
        if (hasMirrorH || hasMirrorV) list.add(SymmetryClass.MIRROR)
        return list
    }

    fun getSymmetricPartnerCoords(
        gate: GateCoord,
        validSites: Set<GateCoord>,
        axisMode: DrawAxisMode
    ): List<GateCoord> {
        val candidates = when (axisMode) {
            DrawAxisMode.NIL -> listOf(gate)
            DrawAxisMode.HORI -> listOf(gate, gate.mirrorY())
            DrawAxisMode.VERT -> listOf(gate, gate.mirrorX())
            DrawAxisMode.BOTH -> listOf(
                gate,
                gate.mirrorX(),
                gate.mirrorY(),
                gate.mirrorBoth()
            )
            DrawAxisMode.EIGHT_X -> listOf(
                gate,
                gate.mirrorX(),
                gate.mirrorY(),
                gate.mirrorBoth(),
                gate.swapXY(),
                gate.swapXY().mirrorX(),
                gate.swapXY().mirrorY(),
                gate.swapXY().mirrorBoth()
            )
        }
        return candidates.distinct().filter { it in validSites }
    }

    /**
     * Maps a green-dot handle key and its relative offset (from its owning Pulli dot)
     * to all symmetric partner handles under [axisMode], filtered to existing [validKeys].
     */
    fun getSymmetricHandlePartners(
        key: LoopHandleKey,
        offsetFromDot: GridPoint,
        validKeys: Set<LoopHandleKey>,
        axisMode: DrawAxisMode
    ): List<Pair<LoopHandleKey, GridPoint>> {
        val ox = offsetFromDot.x
        val oy = offsetFromDot.y
        val raw: List<Pair<LoopHandleKey, GridPoint>> = when (axisMode) {
            DrawAxisMode.NIL -> listOf(key to offsetFromDot)
            DrawAxisMode.HORI -> listOf(
                key to GridPoint(ox, oy),
                LoopHandleKey(key.dotX2, -key.dotY2, key.gateX2, -key.gateY2) to GridPoint(ox, -oy)
            )
            DrawAxisMode.VERT -> listOf(
                key to GridPoint(ox, oy),
                LoopHandleKey(-key.dotX2, key.dotY2, -key.gateX2, key.gateY2) to GridPoint(-ox, oy)
            )
            DrawAxisMode.BOTH -> listOf(
                key to GridPoint(ox, oy),
                LoopHandleKey(-key.dotX2, key.dotY2, -key.gateX2, key.gateY2) to GridPoint(-ox, oy),
                LoopHandleKey(key.dotX2, -key.dotY2, key.gateX2, -key.gateY2) to GridPoint(ox, -oy),
                LoopHandleKey(-key.dotX2, -key.dotY2, -key.gateX2, -key.gateY2) to GridPoint(-ox, -oy)
            )
            DrawAxisMode.EIGHT_X -> listOf(
                key to GridPoint(ox, oy),
                LoopHandleKey(-key.dotX2, key.dotY2, -key.gateX2, key.gateY2) to GridPoint(-ox, oy),
                LoopHandleKey(key.dotX2, -key.dotY2, key.gateX2, -key.gateY2) to GridPoint(ox, -oy),
                LoopHandleKey(-key.dotX2, -key.dotY2, -key.gateX2, -key.gateY2) to GridPoint(-ox, -oy),
                LoopHandleKey(key.dotY2, key.dotX2, key.gateY2, key.gateX2) to GridPoint(oy, ox),
                LoopHandleKey(-key.dotY2, key.dotX2, -key.gateY2, key.gateX2) to GridPoint(-oy, ox),
                LoopHandleKey(key.dotY2, -key.dotX2, key.gateY2, -key.gateX2) to GridPoint(oy, -ox),
                LoopHandleKey(-key.dotY2, -key.dotX2, -key.gateY2, -key.gateX2) to GridPoint(-oy, -ox)
            )
        }
        val dedup = LinkedHashMap<LoopHandleKey, GridPoint>(raw.size)
        for ((k, off) in raw) {
            if (k in validKeys && k !in dedup) {
                dedup[k] = off
            }
        }
        return dedup.entries.map { it.key to it.value }
    }

    fun getSymmetricDotPartners(dot: DotCoord, symmetryCount: Int): List<DotCoord> {
        val candidates = when (symmetryCount) {
            4 -> listOf(
                dot,
                DotCoord(-dot.x2, dot.y2),
                DotCoord(dot.x2, -dot.y2),
                DotCoord(-dot.x2, -dot.y2)
            )
            8 -> listOf(
                dot,
                DotCoord(-dot.x2, dot.y2),
                DotCoord(dot.x2, -dot.y2),
                DotCoord(-dot.x2, -dot.y2),
                DotCoord(dot.y2, dot.x2),
                DotCoord(-dot.y2, dot.x2),
                DotCoord(dot.y2, -dot.x2),
                DotCoord(-dot.y2, -dot.x2)
            )
            else -> listOf(dot)
        }
        return candidates.distinct()
    }

    private fun buildOrbits(sites: List<GateSite>, symmetry: SymmetryClass): List<List<GateCoord>> {
        val siteSet = sites.map { it.coord }.toHashSet()
        val visited = HashSet<GateCoord>()
        val orbits = ArrayList<List<GateCoord>>()
        for (site in sites) {
            val g = site.coord
            if (g in visited) continue
            val group = when (symmetry) {
                SymmetryClass.NONE -> listOf(g)
                SymmetryClass.MIRROR -> listOf(g, g.mirrorX(), g.mirrorY(), g.mirrorBoth())
                SymmetryClass.C2 -> listOf(g, g.mirrorBoth())
                SymmetryClass.C4 -> listOf(
                    g,
                    g.rotateQuarterTurnsCw(1),
                    g.mirrorBoth(),
                    g.rotateQuarterTurnsCw(3)
                )
                SymmetryClass.D4 -> listOf(
                    g,
                    g.mirrorX(),
                    g.mirrorY(),
                    g.mirrorBoth(),
                    g.swapXY(),
                    g.swapXY().mirrorX(),
                    g.swapXY().mirrorY(),
                    g.swapXY().mirrorBoth()
                )
            }.distinct().filter { it in siteSet }
            group.forEach { visited.add(it) }
            orbits.add(group)
        }
        return orbits
    }

    fun generateRandomPattern(
        dots: List<DotCoord>,
        symmetry: SymmetryClass = SymmetryClass.D4,
        seed: Long = System.nanoTime()
    ): Map<GateCoord, Boolean> {
        val sites = findGateSites(dots)
        val orbits = buildOrbits(sites, symmetry)
        val rng = Random(seed)
        val map = LinkedHashMap<GateCoord, Boolean>(sites.size)
        for (orbit in orbits) {
            val open = rng.nextFloat() > 0.35f
            for (g in orbit) map[g] = open
        }
        return map
    }

    /**
     * Generates a 1-Stroke Sikku Kolam respecting the requested symmetry using greedy loop-merging
     * across symmetry orbits. Guaranteed fast even on 25×25 lattices.
     */
    fun findSingleStrokeSikku(
        dots: List<DotCoord>,
        symmetry: SymmetryClass = SymmetryClass.D4,
        seed: Long = System.nanoTime()
    ): Map<GateCoord, Boolean> {
        return searchConstrained(dots, targetStrokes = 1, symmetry = symmetry, seed = seed)
    }

    fun searchConstrained(
        dots: List<DotCoord>,
        targetStrokes: Int,
        symmetry: SymmetryClass = SymmetryClass.D4,
        seed: Long = System.nanoTime()
    ): Map<GateCoord, Boolean> {
        val sites = findGateSites(dots)
        if (sites.isEmpty()) return emptyMap()

        val dotSet = dots.toHashSet()
        val supportsD4 = dots.all { DotCoord(-it.y2, it.x2) in dotSet && DotCoord(-it.x2, it.y2) in dotSet }
        val supportsC4 = dots.all { DotCoord(-it.y2, it.x2) in dotSet }
        val supportsMirror = dots.all { DotCoord(-it.x2, it.y2) in dotSet || DotCoord(it.x2, -it.y2) in dotSet }
        val supportsC2 = dots.all { DotCoord(-it.x2, -it.y2) in dotSet }

        val effectiveSym = when (symmetry) {
            SymmetryClass.D4 -> when {
                supportsD4 -> SymmetryClass.D4
                supportsC4 -> SymmetryClass.C4
                supportsMirror -> SymmetryClass.MIRROR
                supportsC2 -> SymmetryClass.C2
                else -> SymmetryClass.NONE
            }
            SymmetryClass.C4 -> when {
                supportsC4 -> SymmetryClass.C4
                supportsC2 -> SymmetryClass.C2
                supportsMirror -> SymmetryClass.MIRROR
                else -> SymmetryClass.NONE
            }
            SymmetryClass.MIRROR -> if (supportsMirror) SymmetryClass.MIRROR else SymmetryClass.NONE
            SymmetryClass.C2 -> if (supportsC2) SymmetryClass.C2 else SymmetryClass.NONE
            SymmetryClass.NONE -> SymmetryClass.NONE
        }

        val fallbackChain = listOf(effectiveSym, SymmetryClass.C2, SymmetryClass.NONE).distinct()
        val rng = Random(seed)

        var bestMap: Map<GateCoord, Boolean> = sites.associate { it.coord to true }
        var bestDiff = Int.MAX_VALUE

        for (symLevel in fallbackChain) {
            val orbits = buildOrbits(sites, symLevel)
            val attempts = if (dots.size > 100) 4 else 14
            for (attempt in 0 until attempts) {
                val current = LinkedHashMap<GateCoord, Boolean>(sites.size)
                for (orbit in orbits) {
                    val open = if (attempt == 0) true else rng.nextBoolean()
                    for (g in orbit) current[g] = open
                }

                var currentLoops = traceLoops(dots, current, 0.5f).size
                var diff = abs(currentLoops - targetStrokes)
                if (diff < bestDiff) {
                    bestDiff = diff
                    bestMap = current.toMap()
                }
                if (currentLoops == targetStrokes) return current

                val shuffledOrbits = orbits.shuffled(rng)
                var improved = true
                var pass = 0
                while (improved && pass < 8 && currentLoops != targetStrokes) {
                    improved = false
                    pass++
                    for (orbit in shuffledOrbits) {
                        val prevState = current[orbit.first()] ?: true
                        for (g in orbit) current[g] = !prevState
                        val newLoops = traceLoops(dots, current, 0.5f).size
                        val newDiff = abs(newLoops - targetStrokes)
                        if (newDiff < diff || (newDiff == diff && rng.nextFloat() < 0.25f)) {
                            currentLoops = newLoops
                            diff = newDiff
                            improved = true
                            if (diff < bestDiff) {
                                bestDiff = diff
                                bestMap = current.toMap()
                            }
                            if (currentLoops == targetStrokes) return current
                        } else {
                            for (g in orbit) current[g] = prevState
                        }
                    }
                }
            }
            if (bestDiff == 0) return bestMap
        }
        return bestMap
    }

    fun rotateDotsAndGates(
        dots: List<DotCoord>,
        gates: Map<GateCoord, Boolean>,
        quarterTurnsClockwise: Int
    ): Pair<List<DotCoord>, Map<GateCoord, Boolean>> {
        val turns = ((quarterTurnsClockwise % 4) + 4) % 4
        if (turns == 0) return dots to gates
        fun rot(x2: Int, y2: Int): Pair<Int, Int> = when (turns) {
            1 -> -y2 to x2
            2 -> -x2 to -y2
            3 -> y2 to -x2
            else -> x2 to y2
        }
        val newDots = dots.map { d ->
            val (rx, ry) = rot(d.x2, d.y2)
            DotCoord(rx, ry)
        }
        val newGates = LinkedHashMap<GateCoord, Boolean>(gates.size)
        for ((g, v) in gates) {
            newGates[g.rotateQuarterTurnsCw(turns)] = v
        }
        return newDots to newGates
    }

    /**
     * Infers gate open/closed states from saved or imported polylines by testing whether
     * segments cross near each gate midpoint vs bouncing away from it.
     */
    fun inferGatesFromStrokes(
        dots: List<DotCoord>,
        strokes: List<List<GridPoint>>
    ): Map<GateCoord, Boolean> {
        val sites = findGateSites(dots)
        val result = LinkedHashMap<GateCoord, Boolean>(sites.size)
        if (strokes.isEmpty()) {
            sites.forEach { result[it.coord] = true }
            return result
        }

        for (site in sites) {
            val gx = site.coord.worldX
            val gy = site.coord.worldY
            var crossScore = 0
            for (stroke in strokes) {
                for (i in 0 until stroke.size - 1) {
                    val p1 = stroke[i]
                    val p2 = stroke[i + 1]
                    val midX = (p1.x + p2.x) * 0.5f
                    val midY = (p1.y + p2.y) * 0.5f
                    val dist = hypot(midX - gx, midY - gy)
                    if (dist < 0.25f) {
                        val dx = abs(p2.x - p1.x)
                        val dy = abs(p2.y - p1.y)
                        if (site.isHorizontalNeighbors && dx > 0.15f) crossScore++
                        if (!site.isHorizontalNeighbors && dy > 0.15f) crossScore++
                    }
                }
            }
            result[site.coord] = crossScore > 0
        }
        return result
    }

    fun formatBigIntCompact(value: BigInteger): String {
        val str = value.toString()
        return if (str.length <= 9) {
            str
        } else {
            val exp = str.length - 1
            "${str[0]}.${str.substring(1, 3)}×10^$exp"
        }
    }

    // ============================================================================================
    // Kambi Kolam Preset Selection Library (Grid Size + Loop Radius + Curvature)
    // ============================================================================================

    enum class KambiPresetCategory(val label: String) {
        ALL("All"),
        SQUARE("Square"),
        DIAMOND("Diamond"),
        ROW_SEQ("Row Seq"),
        SHARP_KAMBI("Sharp Kambi")
    }

    data class KambiKolamPreset(
        val id: String,
        val name: String,
        val subtitle: String,
        val category: KambiPresetCategory,
        val gridLabel: String,
        val family: GridFamily,
        val squareRows: Int = 3,
        val squareCols: Int = 3,
        val diamondPeak: Int = 5,
        val rowSequenceText: String = "1-3-3-1",
        val loopRadius: Float = 0.45f,
        val curvature: Float = 0.88f,
        val strokeWidth: Float = 4.0f,
        val useAllOpenGates: Boolean = false,
        val symmetry: SymmetryClass = SymmetryClass.D4,
        val seed: Long = 101L,
        val isSharpKambi: Boolean = false
    ) {
        fun matchesCategory(filter: KambiPresetCategory): Boolean = when (filter) {
            KambiPresetCategory.ALL -> true
            KambiPresetCategory.SQUARE -> category == KambiPresetCategory.SQUARE || family == GridFamily.SQUARE
            KambiPresetCategory.DIAMOND -> category == KambiPresetCategory.DIAMOND || family == GridFamily.DIAMOND
            KambiPresetCategory.ROW_SEQ -> category == KambiPresetCategory.ROW_SEQ || family == GridFamily.ROW_SEQUENCE
            KambiPresetCategory.SHARP_KAMBI -> isSharpKambi || curvature <= 0.35f
        }
    }

    val KambiKolamPresets: List<KambiKolamPreset> = listOf(
        KambiKolamPreset(
            id = "brahma_mudichu_3x3",
            name = "3×3 Brahma Mudichu",
            subtitle = "Classic continuous 1-stroke square Sikku knot",
            category = KambiPresetCategory.SQUARE,
            gridLabel = "3×3 Square",
            family = GridFamily.SQUARE,
            squareRows = 3,
            squareCols = 3,
            loopRadius = 0.46f,
            curvature = 0.92f,
            strokeWidth = 4.4f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 101L
        ),
        KambiKolamPreset(
            id = "kambi_star_4x4",
            name = "4×4 Kambi Star",
            subtitle = "Crisp sharp-corner architectural Kambi weave",
            category = KambiPresetCategory.SQUARE,
            gridLabel = "4×4 Square",
            family = GridFamily.SQUARE,
            squareRows = 4,
            squareCols = 4,
            loopRadius = 0.34f,
            curvature = 0.20f,
            strokeWidth = 4.0f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 404L,
            isSharpKambi = true
        ),
        KambiKolamPreset(
            id = "padi_kambi_5x5",
            name = "5×5 Padi Kambi Weave",
            subtitle = "Tight-loop 1-stroke courtyard Kambi border",
            category = KambiPresetCategory.SQUARE,
            gridLabel = "5×5 Square",
            family = GridFamily.SQUARE,
            squareRows = 5,
            squareCols = 5,
            loopRadius = 0.42f,
            curvature = 0.85f,
            strokeWidth = 3.8f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 505L
        ),
        KambiKolamPreset(
            id = "pure_weave_5x5",
            name = "5×5 Pure Weave (#1)",
            subtitle = "Piṅgala #1 all-open interlocking lattice",
            category = KambiPresetCategory.SQUARE,
            gridLabel = "5×5 Pure",
            family = GridFamily.SQUARE,
            squareRows = 5,
            squareCols = 5,
            loopRadius = 0.42f,
            curvature = 0.85f,
            strokeWidth = 3.8f,
            useAllOpenGates = true,
            symmetry = SymmetryClass.D4,
            seed = 515L
        ),
        KambiKolamPreset(
            id = "sapta_mandapa_7x7",
            name = "7×7 Sapta Mandapa Kambi",
            subtitle = "Dense 49-Pulli symmetrical temple Kambi grid",
            category = KambiPresetCategory.SQUARE,
            gridLabel = "7×7 Square",
            family = GridFamily.SQUARE,
            squareRows = 7,
            squareCols = 7,
            loopRadius = 0.40f,
            curvature = 0.88f,
            strokeWidth = 3.5f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 707L
        ),
        KambiKolamPreset(
            id = "lotus_sikku_151",
            name = "1-5-1 Lotus Sikku",
            subtitle = "13-Pulli diamond lotus petal braid",
            category = KambiPresetCategory.DIAMOND,
            gridLabel = "1-5-1 Diamond",
            family = GridFamily.DIAMOND,
            diamondPeak = 5,
            loopRadius = 0.48f,
            curvature = 0.95f,
            strokeWidth = 4.0f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 303L
        ),
        KambiKolamPreset(
            id = "sapta_ratna_171",
            name = "1-7-1 Sapta-Pulli Ratna",
            subtitle = "25-Pulli jewel diamond Kambi weave",
            category = KambiPresetCategory.DIAMOND,
            gridLabel = "1-7-1 Diamond",
            family = GridFamily.DIAMOND,
            diamondPeak = 7,
            loopRadius = 0.44f,
            curvature = 0.92f,
            strokeWidth = 3.8f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 717L
        ),
        KambiKolamPreset(
            id = "royal_chariot_191",
            name = "1-9-1 Royal Lotus Chariot",
            subtitle = "41-Pulli grand diamond mandalam loop",
            category = KambiPresetCategory.DIAMOND,
            gridLabel = "1-9-1 Diamond",
            family = GridFamily.DIAMOND,
            diamondPeak = 9,
            loopRadius = 0.45f,
            curvature = 0.94f,
            strokeWidth = 3.5f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 919L
        ),
        KambiKolamPreset(
            id = "srivatsa_1331",
            name = "1-3-3-1 Śrīvatsa Knot",
            subtitle = "Traditional 8-Pulli auspicious temple emblem",
            category = KambiPresetCategory.ROW_SEQ,
            gridLabel = "1-3-3-1",
            family = GridFamily.ROW_SEQUENCE,
            rowSequenceText = "1-3-3-1",
            loopRadius = 0.44f,
            curvature = 0.88f,
            strokeWidth = 4.2f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.MIRROR,
            seed = 202L
        ),
        KambiKolamPreset(
            id = "kambi_royal_crown",
            name = "7-5-3-5-7 Kambi Royal Crown",
            subtitle = "Crisp diamond hourglass with tight 0.32u collars",
            category = KambiPresetCategory.SHARP_KAMBI,
            gridLabel = "7-5-3-5-7",
            family = GridFamily.ROW_SEQUENCE,
            rowSequenceText = "7-5-3-5-7",
            loopRadius = 0.32f,
            curvature = 0.14f,
            strokeWidth = 3.8f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 753L,
            isSharpKambi = true
        ),
        KambiKolamPreset(
            id = "threshold_muggu_353",
            name = "3-5-3 Threshold Muggu",
            subtitle = "Symmetrical doorway Muggulu loop",
            category = KambiPresetCategory.ROW_SEQ,
            gridLabel = "3-5-3",
            family = GridFamily.ROW_SEQUENCE,
            rowSequenceText = "3-5-3",
            loopRadius = 0.44f,
            curvature = 0.90f,
            strokeWidth = 4.0f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.MIRROR,
            seed = 353L
        ),
        KambiKolamPreset(
            id = "gopuram_tower_7531",
            name = "7-5-3-1 Gopuram Tower",
            subtitle = "Tapering temple spire Pulli sequence",
            category = KambiPresetCategory.ROW_SEQ,
            gridLabel = "7-5-3-1",
            family = GridFamily.ROW_SEQUENCE,
            rowSequenceText = "7-5-3-1",
            loopRadius = 0.41f,
            curvature = 0.86f,
            strokeWidth = 3.8f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.MIRROR,
            seed = 606L
        ),
        KambiKolamPreset(
            id = "margazhi_mandalam_97579",
            name = "9-7-5-7-9 Margazhi Mandalam",
            subtitle = "Grand 37-Pulli festival threshold mandalam",
            category = KambiPresetCategory.ROW_SEQ,
            gridLabel = "9-7-5-7-9",
            family = GridFamily.ROW_SEQUENCE,
            rowSequenceText = "9-7-5-7-9",
            loopRadius = 0.43f,
            curvature = 0.92f,
            strokeWidth = 3.5f,
            useAllOpenGates = false,
            symmetry = SymmetryClass.D4,
            seed = 975L
        )
    )

    fun buildDesignFromPreset(
        preset: KambiKolamPreset,
        overrideLoopRadius: Float? = null,
        overrideCurvature: Float? = null,
        baseDesign: KolamDesign? = null
    ): KolamDesign {
        val dots = when (preset.family) {
            GridFamily.SQUARE -> generateSquareDots(preset.squareRows, preset.squareCols)
            GridFamily.DIAMOND -> generateDiamondDots(preset.diamondPeak)
            GridFamily.ROW_SEQUENCE -> dotsFromRows(parseRowFormula(preset.rowSequenceText))
            GridFamily.CUSTOM -> generateSquareDots(preset.squareRows, preset.squareCols)
        }
        val gates = if (preset.useAllOpenGates) {
            findGateSites(dots).associate { it.coord to it.coord.defaultOpen }
        } else {
            findSingleStrokeSikku(dots, preset.symmetry, seed = preset.seed)
        }
        val radius = (overrideLoopRadius ?: preset.loopRadius).coerceIn(0.22f, 0.52f)
        val curve = (overrideCurvature ?: preset.curvature).coerceIn(0f, 1f)
        val formula = when (preset.family) {
            GridFamily.SQUARE -> "${preset.squareRows}×${preset.squareCols}"
            GridFamily.DIAMOND -> "1-${preset.diamondPeak}-1"
            GridFamily.ROW_SEQUENCE -> preset.rowSequenceText
            GridFamily.CUSTOM -> preset.gridLabel
        }
        return KolamDesign(
            id = 0L,
            name = preset.name,
            description = preset.subtitle,
            family = preset.family,
            formula = formula,
            squareRows = preset.squareRows,
            squareCols = preset.squareCols,
            diamondPeak = preset.diamondPeak,
            rowSequenceText = preset.rowSequenceText,
            dots = dots,
            openGates = gates,
            freehandStrokes = emptyList(),
            curvature = curve,
            loopRadius = radius,
            strokeWidth = preset.strokeWidth.coerceIn(2f, 8f),
            colorMode = baseDesign?.colorMode ?: KolamColorMode.FESTIVAL,
            brushColorHex = baseDesign?.brushColorHex ?: "#F8FAFC",
            rotationDegrees = 0f,
            chalkGlow = baseDesign?.chalkGlow ?: true,
            isFavorite = false,
            isPreloaded = false
        )
    }
}
