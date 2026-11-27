package com.example

import com.example.engine.ArDotMatrixSnapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class ArDotMatrixSnapperTest {

    @Test
    fun gridStepNormScalesWithDotSpacingAndClampsSafely() {
        assertEquals(0.08f, ArDotMatrixSnapper.gridStepNorm(48f), 1e-4f)
        assertTrue(ArDotMatrixSnapper.gridStepNorm(24f) >= ArDotMatrixSnapper.MIN_GRID_STEP_NORM)
        assertTrue(ArDotMatrixSnapper.gridStepNorm(96f) <= ArDotMatrixSnapper.MAX_GRID_STEP_NORM)
        assertTrue(ArDotMatrixSnapper.gridStepNorm(64f) > ArDotMatrixSnapper.gridStepNorm(36f))
    }

    @Test
    fun snapOffsetAlignsArbitraryOffsetsToExactVirtualDotMatrixNodes() {
        val step = ArDotMatrixSnapper.gridStepNorm(48f) // 0.08f
        val (sx, sz) = ArDotMatrixSnapper.snapOffset(rawX = 0.13f, rawZ = -0.21f, stepNorm = step)
        assertEquals(0.16f, sx, 1e-4f)
        assertEquals(-0.24f, sz, 1e-4f)

        val (col, row) = ArDotMatrixSnapper.gridCoordinates(sx, sz, step)
        assertEquals(2, col)
        assertEquals(-3, row)
    }

    @Test
    fun snapOffsetAtBoundaryRemainsStrictlyOnGrid() {
        val step = 0.08f
        val (sx, sz) = ArDotMatrixSnapper.snapOffset(rawX = 0.99f, rawZ = -0.99f, stepNorm = step, limit = 0.55f)
        assertTrue(abs(sx) <= 0.55f + 1e-4f)
        assertTrue(abs(sz) <= 0.55f + 1e-4f)
        assertEquals(sx / step, (sx / step).roundToInt().toFloat(), 1e-4f)
        assertEquals(sz / step, (sz / step).roundToInt().toFloat(), 1e-4f)
    }

    @Test
    fun snapRotationDegLocksToSymmetryAxesAndWrapsCleanly() {
        assertEquals(0f, ArDotMatrixSnapper.snapRotationDeg(4f), 1e-4f)
        assertEquals(15f, ArDotMatrixSnapper.snapRotationDeg(14f), 1e-4f)
        assertEquals(45f, ArDotMatrixSnapper.snapRotationDeg(49f), 1e-4f)
        assertEquals(0f, ArDotMatrixSnapper.snapRotationDeg(358f), 1e-4f)
        assertEquals(345f, ArDotMatrixSnapper.snapRotationDeg(-12f), 1e-4f)
    }

    @Test
    fun adjacentGridOffsetPlacesImportedDesignsDirectlyOnGridIntersections() {
        val step = 0.08f
        val (x1, z1) = ArDotMatrixSnapper.adjacentGridOffset(0f, 0f, instanceIndex = 1, stepNorm = step)
        val (x2, z2) = ArDotMatrixSnapper.adjacentGridOffset(0f, 0f, instanceIndex = 2, stepNorm = step)
        assertEquals(0.16f, x1, 1e-4f)
        assertEquals(-0.16f, z1, 1e-4f)
        assertEquals(-0.16f, x2, 1e-4f)
        assertEquals(-0.16f, z2, 1e-4f)
    }
}
