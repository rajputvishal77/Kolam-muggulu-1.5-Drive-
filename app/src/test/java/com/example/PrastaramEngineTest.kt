package com.example

import com.example.engine.DiagonalGateMode
import com.example.engine.DotCoord
import com.example.engine.DrawAxisMode
import com.example.engine.GateCoord
import com.example.engine.GridPoint
import com.example.engine.PrastaramEngine
import com.example.engine.SymmetryClass
import org.junit.Assert.assertEquals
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
    fun diagonalRedDotGatesConnectAcross2x2SquareInAllModes() {
        val dots = PrastaramEngine.generateSquareDots(2, 2)
        val diagSites = PrastaramEngine.findDiagonalGateSites(dots)
        assertEquals(1, diagSites.size)
        val cell = diagSites.first()
        assertEquals(0, cell.cellX2)
        assertEquals(0, cell.cellY2)
        assertEquals(0f, cell.worldX, 0.001f)
        assertEquals(0f, cell.worldY, 0.001f)

        val orthoSites = PrastaramEngine.findGateSites(dots)
        val allClosed = orthoSites.associate { it.coord to false }

        // Default (NONE): 4 separate loops around the 4 dots
        assertEquals(DiagonalGateMode.NONE, PrastaramEngine.getDiagonalGateMode(cell, allClosed))
        assertEquals(4, PrastaramEngine.traceLoops(dots, allClosed).size)

        // MAIN (\): TL and BR merge into a diagonal figure-8 -> 3 loops total, crossing through (0, 0)
        val withMain = allClosed + (cell.mainCoord to true)
        assertEquals(DiagonalGateMode.MAIN, PrastaramEngine.getDiagonalGateMode(cell, withMain))
        val mainLoops = PrastaramEngine.traceLoops(dots, withMain)
        assertEquals(3, mainLoops.size)
        assertTrue(mainLoops.any { l -> l.vertices.any { abs(it.x) < 0.001f && abs(it.y) < 0.001f } })

        // ANTI (/): TR and BL merge into a diagonal figure-8 -> 3 loops total, crossing through (0, 0)
        val withAnti = allClosed + (cell.antiCoord to true)
        assertEquals(DiagonalGateMode.ANTI, PrastaramEngine.getDiagonalGateMode(cell, withAnti))
        val antiLoops = PrastaramEngine.traceLoops(dots, withAnti)
        assertEquals(3, antiLoops.size)
        assertTrue(antiLoops.any { l -> l.vertices.any { abs(it.x) < 0.001f && abs(it.y) < 0.001f } })

        // BOTH (×): both diagonals cross through (0, 0) -> 2 diagonal figure-8 loops
        val withBoth = allClosed + (cell.mainCoord to true) + (cell.antiCoord to true)
        assertEquals(DiagonalGateMode.BOTH, PrastaramEngine.getDiagonalGateMode(cell, withBoth))
        val bothLoops = PrastaramEngine.traceLoops(dots, withBoth)
        assertEquals(2, bothLoops.size)
        assertTrue(bothLoops.all { l -> l.vertices.any { abs(it.x) < 0.001f && abs(it.y) < 0.001f } })

        // Open T & B + MAIN (\) -> 1 single-stroke Sikku loop!
        val openTB = allClosed.toMutableMap().apply {
            put(GateCoord(0, -1), true)
            put(GateCoord(0, 1), true)
            put(cell.mainCoord, true)
        }
        val sikkuLoops = PrastaramEngine.traceLoops(dots, openTB)
        assertEquals(1, sikkuLoops.size)
        assertTrue(sikkuLoops.first().arcLength > 0f)
    }

    @Test
    fun diagonalGateSymmetryTransformsFlipDirectionAcrossMirrorsAndQuarterTurns() {
        val m = GateCoord.diagonalMain(-1, -1)
        assertTrue(m.isDiagonal && m.isDiagonalMain && !m.isDiagonalAnti && !m.isStaggered)
        assertEquals(-1, m.cellX2)
        assertEquals(-1, m.cellY2)

        // Mirror X flips `\` to `/` at (+1, -1)
        val mx = m.mirrorX()
        assertTrue(mx.isDiagonalAnti)
        assertEquals(1, mx.cellX2)
        assertEquals(-1, mx.cellY2)

        // Mirror Y flips `\` to `/` at (-1, +1)
        val my = m.mirrorY()
        assertTrue(my.isDiagonalAnti)
        assertEquals(-1, my.cellX2)
        assertEquals(1, my.cellY2)

        // 180° rotation preserves `\` at (+1, +1)
        val mb = m.mirrorBoth()
        assertTrue(mb.isDiagonalMain)
        assertEquals(1, mb.cellX2)
        assertEquals(1, mb.cellY2)

        // 90° CW rotation flips `\` to `/` at (+1, -1)
        val r90 = m.rotateQuarterTurnsCw(1)
        assertTrue(r90.isDiagonalAnti)
        assertEquals(1, r90.cellX2)
        assertEquals(-1, r90.cellY2)

        // Verify mode cycle order
        assertEquals(DiagonalGateMode.MAIN, DiagonalGateMode.NONE.next())
        assertEquals(DiagonalGateMode.ANTI, DiagonalGateMode.MAIN.next())
        assertEquals(DiagonalGateMode.BOTH, DiagonalGateMode.ANTI.next())
        assertEquals(DiagonalGateMode.NONE, DiagonalGateMode.BOTH.next())
    }
}

