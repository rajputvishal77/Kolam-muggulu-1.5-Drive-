package com.example

import com.example.engine.DotCoord
import com.example.engine.DrawAxisMode
import com.example.engine.GateCoord
import com.example.engine.GridPoint
import com.example.engine.PrastaramEngine
import com.example.engine.SymmetryClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class PrastaramEngineTest {

    @Test
    fun squareAndDiamondDotCountsMatchFormulas() {
        assertEquals(9, PrastaramEngine.generateSquareDots(3, 3).size)
        assertEquals(15, PrastaramEngine.generateSquareDots(5, 3).size)
        assertEquals(5, PrastaramEngine.generateDiamondDots(3).size) // 1-3-1
        assertEquals(13, PrastaramEngine.generateDiamondDots(5).size) // 1-5-1
        assertEquals(8, PrastaramEngine.dotsFromRows(listOf(1, 3, 3, 1)).size) // Srivatsa
    }

    @Test
    fun pingalaEncodeDecodeRoundTrip() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val sites = PrastaramEngine.findGateSites(dots)
        assertEquals(12, sites.size)

        // #1 Pure Weave = all open
        val allOpen = PrastaramEngine.decodePingalaIndex(sites, BigInteger.ONE)
        assertTrue(allOpen.values.all { it })
        assertEquals(BigInteger.ONE, PrastaramEngine.encodePingalaIndex(sites, allOpen))

        // Arbitrary BigInteger index #2731
        val target = BigInteger.valueOf(2731)
        val decoded = PrastaramEngine.decodePingalaIndex(sites, target)
        assertEquals(target, PrastaramEngine.encodePingalaIndex(sites, decoded))
    }

    @Test
    fun singleStrokeSikkuConvergesOnMultipleFamilies() {
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        val sikku3x3 = PrastaramEngine.findSingleStrokeSikku(dots3x3, SymmetryClass.D4, seed = 42L)
        val loops3x3 = PrastaramEngine.traceLoops(dots3x3, sikku3x3, 0.85f)
        assertEquals(1, loops3x3.size)

        val dotsSrivatsa = PrastaramEngine.dotsFromRows(listOf(1, 3, 3, 1))
        val sikkuSrivatsa = PrastaramEngine.findSingleStrokeSikku(dotsSrivatsa, SymmetryClass.MIRROR, seed = 99L)
        val loopsSrivatsa = PrastaramEngine.traceLoops(dotsSrivatsa, sikkuSrivatsa, 0.85f)
        assertEquals(1, loopsSrivatsa.size)

        val dots151 = PrastaramEngine.generateDiamondDots(5)
        val sikku151 = PrastaramEngine.findSingleStrokeSikku(dots151, SymmetryClass.D4, seed = 303L)
        val loops151 = PrastaramEngine.traceLoops(dots151, sikku151, 0.85f)
        assertEquals(1, loops151.size)
    }

    @Test
    fun nonDestructiveRingExpansionPreservesGates() {
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        val sites3x3 = PrastaramEngine.findGateSites(dots3x3)
        val gates3x3 = sites3x3.associate { it.coord to false }

        val expanded = PrastaramEngine.expandRingDots(dots3x3)
        assertTrue(expanded.size > dots3x3.size)
        val expandedSites = PrastaramEngine.findGateSites(expanded).map { it.coord }.toHashSet()
        // All original gate coordinates remain valid in expanded lattice
        assertTrue(gates3x3.keys.all { it in expandedSites })
    }

    @Test
    fun loopRadiusScalesOuterBounceVerticesWhilePinningOpenGates() {
        val singleDot = listOf(DotCoord(0, 0))
        val tightLoops = PrastaramEngine.traceLoops(singleDot, emptyMap(), curvature = 0.8f, loopRadius = 0.30f)
        assertEquals(1, tightLoops.size)
        assertEquals(4, tightLoops.first().vertices.size)
        for (v in tightLoops.first().vertices) {
            assertEquals(0.30f, hypot(v.x, v.y), 0.001f)
        }

        val wideLoops = PrastaramEngine.traceLoops(singleDot, emptyMap(), curvature = 0.8f, loopRadius = 0.50f)
        assertEquals(1, wideLoops.size)
        for (v in wideLoops.first().vertices) {
            assertEquals(0.50f, hypot(v.x, v.y), 0.001f)
        }

        // Two horizontal dots at (0,0) and (1,0) with open gate at (0.5, 0)
        val twoDots = listOf(DotCoord(0, 0), DotCoord(2, 0))
        val openGate = mapOf(GateCoord(1, 0) to true)
        val figureEight = PrastaramEngine.traceLoops(twoDots, openGate, curvature = 0.85f, loopRadius = 0.30f)
        assertEquals(1, figureEight.size)
        val verts = figureEight.first().vertices
        // Open gate crossings remain pinned at (0.5, 0)
        val gateVertices = verts.filter { abs(it.x - 0.5f) < 0.001f && abs(it.y) < 0.001f }
        assertEquals(2, gateVertices.size)
        // Outer boundary vertices scale radially to 0.30f around their owning dot
        val outerVertices = verts.filterNot { abs(it.x - 0.5f) < 0.001f && abs(it.y) < 0.001f }
        assertEquals(6, outerVertices.size)
        for (v in outerVertices) {
            val d0 = hypot(v.x - 0f, v.y - 0f)
            val d1 = hypot(v.x - 1f, v.y - 0f)
            val nearestDist = minOf(d0, d1)
            assertEquals(0.30f, nearestDist, 0.001f)
        }
    }

    @Test
    fun kambiKolamPresetsBuildValidClosedLoopsAndRespectOverrides() {
        val presets = PrastaramEngine.KambiKolamPresets
        assertTrue(presets.size >= 10)
        assertEquals(presets.size, presets.map { it.id }.toSet().size)

        for (preset in presets) {
            assertTrue("loopRadius out of range for ${preset.id}", preset.loopRadius in 0.22f..0.52f)
            assertTrue("curvature out of range for ${preset.id}", preset.curvature in 0f..1f)

            val design = PrastaramEngine.buildDesignFromPreset(preset)
            assertTrue("dots empty for ${preset.id}", design.dots.isNotEmpty())
            assertEquals(preset.loopRadius, design.loopRadius, 0.001f)
            assertEquals(preset.curvature, design.curvature, 0.001f)

            val geometry = PrastaramEngine.analyzeGeometry(design)
            assertTrue("no loops traced for ${preset.id}", geometry.loopCount >= 1)
            assertTrue("total length <= 0 for ${preset.id}", geometry.totalLength > 0f)
            assertTrue(geometry.loops.all { it.sampledPoints.size >= 3 })
        }

        val singleStrokeIds = setOf("brahma_mudichu_3x3", "lotus_sikku_151", "srivatsa_1331", "gopuram_tower_7531")
        for (id in singleStrokeIds) {
            val preset = presets.first { it.id == id }
            val geometry = PrastaramEngine.analyzeGeometry(PrastaramEngine.buildDesignFromPreset(preset))
            assertEquals("Expected 1-stroke for $id", 1, geometry.loopCount)
        }

        val crown = presets.first { it.id == "kambi_royal_crown" }
        val customized = PrastaramEngine.buildDesignFromPreset(
            preset = crown,
            overrideLoopRadius = 0.28f,
            overrideCurvature = 0.35f
        )
        assertEquals(0.28f, customized.loopRadius, 0.001f)
        assertEquals(0.35f, customized.curvature, 0.001f)
    }

    @Test
    fun enforceHandleClearanceKeepsGreenDotOutsideYellowNoTouchRingAndNeighborDots() {
        val dots = listOf(DotCoord(0, 0), DotCoord(2, 0))
        val owningDot = dots.first()
        val loopRadius = 0.38f
        val clearanceR = PrastaramEngine.computeDotClearanceRadius(loopRadius)

        // Attempt to drag directly onto the owning dot center
        val onOwning = PrastaramEngine.enforceHandleClearance(
            target = GridPoint(0.01f, 0.0f),
            owningDot = owningDot,
            dots = dots,
            loopRadius = loopRadius
        )
        assertTrue(
            "Handle must remain strictly outside owning dot clearance ring",
            hypot(onOwning.x - owningDot.worldX, onOwning.y - owningDot.worldY) >= clearanceR * 0.99f
        )

        // Attempt to drag directly onto the neighboring dot center at (1, 0)
        val onNeighbor = PrastaramEngine.enforceHandleClearance(
            target = GridPoint(1.0f, 0.02f),
            owningDot = owningDot,
            dots = dots,
            loopRadius = loopRadius
        )
        val neighborDot = dots[1]
        assertTrue(
            "Handle must remain strictly outside neighbor dot clearance ring",
            hypot(onNeighbor.x - neighborDot.worldX, onNeighbor.y - neighborDot.worldY) >= clearanceR * 0.99f
        )

        // Attempt to drag very far away (clamped within 1.85f reach)
        val farAway = PrastaramEngine.enforceHandleClearance(
            target = GridPoint(5.0f, 5.0f),
            owningDot = owningDot,
            dots = dots,
            loopRadius = loopRadius
        )
        assertTrue(
            "Handle reach must be clamped around owning dot",
            hypot(farAway.x - owningDot.worldX, farAway.y - owningDot.worldY) <= 1.86f
        )
    }

    @Test
    fun draggingGreenDotInAll8DirectionsNeverCrossesYellowNoTouchRingAndSharpensTip() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val openGates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 42L)
        val loopRadius = 0.38f
        val clearanceR = PrastaramEngine.computeDotClearanceRadius(loopRadius)

        val (baseLoops, baseHandles) = PrastaramEngine.traceLoopsWithHandles(
            dots = dots,
            openGates = openGates,
            curvature = 0.85f,
            loopRadius = loopRadius
        )
        assertTrue("Expected interactive green handles on outer loops", baseHandles.isNotEmpty())

        // Pick an outer loop handle and pull it in all 8 compass directions (including back across the owning dot!)
        val targetHandle = baseHandles.first()
        for (dir in 0 until 8) {
            val angle = dir * (PI / 4.0)
            val pullDist = 0.92f
            val rawTarget = GridPoint(
                x = targetHandle.dot.worldX + (cos(angle) * pullDist).toFloat(),
                y = targetHandle.dot.worldY + (sin(angle) * pullDist).toFloat()
            )
            val safeTarget = PrastaramEngine.enforceHandleClearance(
                target = rawTarget,
                owningDot = targetHandle.dot,
                dots = dots,
                loopRadius = loopRadius
            )
            val offsetFromDot = GridPoint(
                x = safeTarget.x - targetHandle.dot.worldX,
                y = safeTarget.y - targetHandle.dot.worldY
            )

            val (pulledLoops, pulledHandles) = PrastaramEngine.traceLoopsWithHandles(
                dots = dots,
                openGates = openGates,
                curvature = 0.85f,
                loopRadius = loopRadius,
                vertexOffsets = mapOf(targetHandle.key to offsetFromDot)
            )
            assertEquals("Loop count should remain intact while pulling tip (dir=$dir)", baseLoops.size, pulledLoops.size)

            val updatedHandle = pulledHandles.first { it.key == targetHandle.key }
            assertTrue("Pulled handle should be marked isPulled (dir=$dir)", updatedHandle.isPulled)

            // Every sampled point on every loop must stay outside EVERY Pulli dot's yellow clearance ring
            for (loop in pulledLoops) {
                assertTrue(loop.sampledPoints.size >= 3)
                for (pt in loop.sampledPoints) {
                    for (dot in dots) {
                        val dist = hypot(pt.x - dot.worldX, pt.y - dot.worldY)
                        assertTrue(
                            "Loop curve violated yellow clearance ring at dir=$dir (dist=$dist < ${clearanceR * 0.92f})",
                            dist >= clearanceR * 0.92f
                        )
                    }
                }
            }

            // Pulled loop should include a sharper tip curvature (< 0.45f) than the base curvature (0.85f)
            val minVertexCurvature = pulledLoops.flatMap { it.vertexCurvatures }.minOrNull() ?: 1f
            assertTrue(
                "Expected pulled tip to sharpen curvature at dir=$dir, got min=$minVertexCurvature",
                minVertexCurvature < 0.45f
            )
        }
    }

    @Test
    fun symmetricHandlePartnersReflectOffsetsAcrossMirrorAxes() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val openGates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 42L)
        val (_, handles) = PrastaramEngine.traceLoopsWithHandles(dots, openGates, curvature = 0.85f, loopRadius = 0.38f)
        val validKeys = handles.map { it.key }.toSet()

        // Pick a corner dot outer handle (dotX2 != 0 && dotY2 != 0)
        val cornerHandle = handles.first { it.key.dotX2 != 0 && it.key.dotY2 != 0 }
        val pull = GridPoint(0.45f, -0.30f)

        val nilPartners = PrastaramEngine.getSymmetricHandlePartners(cornerHandle.key, pull, validKeys, DrawAxisMode.NIL)
        assertEquals(1, nilPartners.size)

        val horiPartners = PrastaramEngine.getSymmetricHandlePartners(cornerHandle.key, pull, validKeys, DrawAxisMode.HORI)
        assertEquals(2, horiPartners.size)

        val vertPartners = PrastaramEngine.getSymmetricHandlePartners(cornerHandle.key, pull, validKeys, DrawAxisMode.VERT)
        assertEquals(2, vertPartners.size)

        val bothPartners = PrastaramEngine.getSymmetricHandlePartners(cornerHandle.key, pull, validKeys, DrawAxisMode.BOTH)
        assertEquals(4, bothPartners.size)

        val eightXPartners = PrastaramEngine.getSymmetricHandlePartners(cornerHandle.key, pull, validKeys, DrawAxisMode.EIGHT_X)
        assertTrue("8x mirror should yield 4 or 8 symmetric partners", eightXPartners.size == 4 || eightXPartners.size == 8)
        assertTrue("All partner keys must exist in validKeys", eightXPartners.all { it.first in validKeys })
    }

    @Test
    fun diagCrossCentersAndLoopMergingWorkForAllFourStates() {
        // 2x2 grid has 1 center at (0, 0) in centered coordinates
        val dots2x2 = PrastaramEngine.generateSquareDots(2, 2)
        val centers2x2 = PrastaramEngine.findDiagCrossCenters(dots2x2)
        assertEquals(1, centers2x2.size)
        val center = centers2x2.first()
        assertEquals(0, center.x2)
        assertEquals(0, center.y2)

        // 3x3 grid has 4 centers
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        assertEquals(4, PrastaramEngine.findDiagCrossCenters(dots3x3).size)

        val bs = GateCoord.diagBackslash(center.x2, center.y2)
        val sl = GateCoord.diagSlash(center.x2, center.y2)
        val closedOrth = PrastaramEngine.findGateSites(dots2x2).associate { it.coord to false }

        // OFF (all orthogonal blue gates closed) -> 4 loops
        val loopsOff = PrastaramEngine.traceLoops(dots2x2, closedOrth, curvature = 0.85f)
        assertEquals(4, loopsOff.size)

        // Backslash (\) -> 3 loops (TL <-> BR merged through center)
        val loopsBs = PrastaramEngine.traceLoops(dots2x2, closedOrth + (bs to true), curvature = 0.85f)
        assertEquals(3, loopsBs.size)
        assertTrue(loopsBs.all { it.sampledPoints.size >= 3 })
        assertTrue(
            "Expected backslash loop to pass through center (0, 0)",
            loopsBs.any { loop -> loop.vertices.any { abs(it.x - center.worldX) < 0.001f && abs(it.y - center.worldY) < 0.001f } }
        )

        // Slash (/) -> 3 loops (TR <-> BL merged through center)
        val loopsSl = PrastaramEngine.traceLoops(dots2x2, closedOrth + (sl to true), curvature = 0.85f)
        assertEquals(3, loopsSl.size)
        assertTrue(loopsSl.all { it.sampledPoints.size >= 3 })
        assertTrue(
            "Expected slash loop to pass through center (0, 0)",
            loopsSl.any { loop -> loop.vertices.any { abs(it.x - center.worldX) < 0.001f && abs(it.y - center.worldY) < 0.001f } }
        )

        // Both (X) -> 2 loops (two diagonal figure-8s sharing center)
        val loopsBoth = PrastaramEngine.traceLoops(dots2x2, closedOrth + mapOf(bs to true, sl to true), curvature = 0.85f)
        assertEquals(2, loopsBoth.size)
        assertTrue(loopsBoth.all { it.sampledPoints.size >= 3 })
        val loopsThroughCenter = loopsBoth.count { loop ->
            loop.vertices.any { abs(it.x - center.worldX) < 0.001f && abs(it.y - center.worldY) < 0.001f }
        }
        assertEquals(2, loopsThroughCenter)
    }

    @Test
    fun diagCross3x3ChainingAndMixedOrthogonalGatesCloseCleanly() {
        val dots3x3 = PrastaramEngine.generateSquareDots(3, 3)
        val centers = PrastaramEngine.findDiagCrossCenters(dots3x3)
        val orthSites = PrastaramEngine.findGateSites(dots3x3)

        // Activate both diagonal crosses on all 4 squares
        val allDiagGates = mutableMapOf<GateCoord, Boolean>()
        for (c in centers) {
            allDiagGates[GateCoord.diagBackslash(c.x2, c.y2)] = true
            allDiagGates[GateCoord.diagSlash(c.x2, c.y2)] = true
        }
        val diagOnlyLoops = PrastaramEngine.traceLoops(dots3x3, allDiagGates, curvature = 0.85f)
        assertTrue("Expected closed loops on 3x3 all-X weave", diagOnlyLoops.isNotEmpty())
        assertTrue(diagOnlyLoops.all { it.sampledPoints.size >= 3 })
        for (c in centers) {
            assertTrue(
                "Expected a loop passing through center $c",
                diagOnlyLoops.any { loop ->
                    loop.vertices.any { abs(it.x - c.worldX) < 0.001f && abs(it.y - c.worldY) < 0.001f }
                }
            )
        }

        // Mix diagonal crosses with open orthogonal blue gates
        val mixedGates = allDiagGates.toMutableMap()
        orthSites.take(4).forEach { mixedGates[it.coord] = true }
        val mixedLoops = PrastaramEngine.traceLoops(dots3x3, mixedGates, curvature = 0.85f)
        assertTrue("Expected valid closed loops on mixed weave", mixedLoops.isNotEmpty())
        assertTrue(mixedLoops.all { it.sampledPoints.size >= 3 })
    }

    @Test
    fun diagCrossEncodingsAreDisjointAndTransformCorrectly() {
        val testCoords = listOf(-4, -1, 0, 1, 4)
        for (x in testCoords) {
            for (y in testCoords) {
                val orth = GateCoord(x, y)
                val stag = GateCoord.staggered(x, y)
                val bs = GateCoord.diagBackslash(x, y)
                val sl = GateCoord.diagSlash(x, y)

                assertFalse(orth.isStaggered || orth.isDiagonalCross)
                assertTrue(stag.isStaggered && !stag.isDiagonalCross)
                assertTrue(bs.isDiagBackslash && bs.isDiagonalCross && !bs.isDiagSlash && !bs.isStaggered)
                assertTrue(sl.isDiagSlash && sl.isDiagonalCross && !sl.isDiagBackslash && !sl.isStaggered)

                assertEquals(x, bs.rawX2)
                assertEquals(y, bs.rawY2)
                assertEquals(x, sl.rawX2)
                assertEquals(y, sl.rawY2)
                assertFalse(bs.defaultOpen)
                assertFalse(sl.defaultOpen)

                // mirrorX / mirrorY swap backslash <-> slash
                assertTrue(bs.mirrorX().isDiagSlash)
                assertEquals(-x, bs.mirrorX().rawX2)
                assertEquals(y, bs.mirrorX().rawY2)

                assertTrue(sl.mirrorY().isDiagBackslash)
                assertEquals(x, sl.mirrorY().rawX2)
                assertEquals(-y, sl.mirrorY().rawY2)

                // mirrorBoth / swapXY preserve orientation
                assertTrue(bs.mirrorBoth().isDiagBackslash)
                assertTrue(sl.mirrorBoth().isDiagSlash)
                assertTrue(bs.swapXY().isDiagBackslash)
                assertTrue(sl.swapXY().isDiagSlash)

                // 90° CW rotation swaps backslash <-> slash; 180° preserves
                assertTrue(bs.rotateQuarterTurnsCw(1).isDiagSlash)
                assertTrue(sl.rotateQuarterTurnsCw(1).isDiagBackslash)
                assertTrue(bs.rotateQuarterTurnsCw(2).isDiagBackslash)
                assertTrue(sl.rotateQuarterTurnsCw(2).isDiagSlash)
            }
        }
    }

    @Test
    fun diagCrossFourPetalCurvesAreSeparatedAndClearOfDots() {
        val dots2x2 = PrastaramEngine.generateSquareDots(2, 2)
        val center = PrastaramEngine.findDiagCrossCenters(dots2x2).first()
        val bs = GateCoord.diagBackslash(center.x2, center.y2)
        val sl = GateCoord.diagSlash(center.x2, center.y2)
        val openOrth = PrastaramEngine.findGateSites(dots2x2).associate { it.coord to true }
        val closedOrth = PrastaramEngine.findGateSites(dots2x2).associate { it.coord to false }
        val loopRadius = 0.38f
        val clearanceR = PrastaramEngine.computeDotClearanceRadius(loopRadius)

        for ((label, base) in listOf("open" to openOrth, "closed" to closedOrth)) {
            val loops = PrastaramEngine.traceLoops(
                dots2x2,
                base + mapOf(bs to true, sl to true),
                curvature = 0.90f,
                loopRadius = loopRadius
            )
            assertEquals("Expected 2 interlocking diagonal loops ($label)", 2, loops.size)

            // Both loops must pass through the exact center (0, 0) twice each
            for (loop in loops) {
                val centerHits = loop.vertices.count {
                    abs(it.x - center.worldX) < 0.001f && abs(it.y - center.worldY) < 0.001f
                }
                assertEquals("Each loop should cross center twice ($label)", 2, centerHits)
                // Every sampled point must stay outside every dot's yellow clearance ring
                for (pt in loop.sampledPoints) {
                    for (d in dots2x2) {
                        val dist = hypot(pt.x - d.worldX, pt.y - d.worldY)
                        assertTrue(
                            "Sampled point ($pt) violated clearance ring around $d ($label: $dist < $clearanceR)",
                            dist >= clearanceR * 0.95f
                        )
                    }
                }
            }

            // Confirm the two loops separate into distinct eye-loop arcs rather than overlapping on x=0/y=0
            val l0Offsets = loops[0].vertices.filter {
                hypot(it.x, it.y) in 0.15f..0.40f
            }
            val l1Offsets = loops[1].vertices.filter {
                hypot(it.x, it.y) in 0.15f..0.40f
            }
            assertEquals("Expected 4 eye-loop control points on loop 0 ($label)", 4, l0Offsets.size)
            assertEquals("Expected 4 eye-loop control points on loop 1 ($label)", 4, l1Offsets.size)
            for (p0 in l0Offsets) {
                val minDistToOther = l1Offsets.minOf { hypot(p0.x - it.x, p0.y - it.y) }
                assertTrue(
                    "Eye-loop control points overlapped ($label): minDist=$minDistToOther",
                    minDistToOther >= 0.18f
                )
            }

            // Verify pinned closing symmetry at closed blue gates (no bounceScale skew on diagJump endpoints)
            if (label == "closed") {
                val expectedWalls = setOf(
                    GridPoint(0f, -0.5f),
                    GridPoint(0.5f, 0f),
                    GridPoint(0f, 0.5f),
                    GridPoint(-0.5f, 0f)
                )
                for (ew in expectedWalls) {
                    assertTrue(
                        "Expected exact pinned wall endpoint $ew",
                        loops.any { l -> l.vertices.any { abs(it.x - ew.x) < 0.001f && abs(it.y - ew.y) < 0.001f } }
                    )
                }
            }
        }

        // Verify the curated Red Dot Lotus Cross gallery entry traces cleanly
        val lotusEntry = com.example.engine.ExploreKolamCatalog.buildCuratedGallery()
            .first { it.id == "explore_red_dot_lotus_cross" }
        val lotusGeom = PrastaramEngine.analyzeGeometry(lotusEntry.design)
        assertTrue("Expected valid loops in Red Dot Lotus Cross", lotusGeom.loopCount >= 3)
        assertTrue(lotusGeom.loops.all { it.sampledPoints.size >= 3 })
        val centerLoops = lotusGeom.loops.count { loop ->
            loop.vertices.any { abs(it.x) < 0.001f && abs(it.y) < 0.001f }
        }
        assertEquals("Expected 2 isolated center lotus loops crossing at (0,0)", 2, centerLoops)
    }
}

