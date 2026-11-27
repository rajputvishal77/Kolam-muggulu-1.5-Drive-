package com.example

import com.example.data.KolamJsonCodec
import com.example.engine.BuiltInSplatterPresets
import com.example.engine.GridFamily
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.ui.components.ArSurfaceAnalyzer
import com.example.ui.components.DetectedSurfaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioRefinementsTest {

    @Test
    fun jsonCodecRoundTripsDesignPayload() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val openAll = PrastaramEngine.findGateSites(dots).associate { it.coord to true }
        val original = KolamDesign(
            name = "Lotus 3x3",
            family = GridFamily.SQUARE,
            formula = "3×3",
            dots = dots,
            openGates = openAll,
            curvature = 0.85f
        )
        val json = KolamJsonCodec.toShareJson(original)
        val parsed = KolamJsonCodec.parseImportPayload(json)
        assertNotNull(parsed)
        assertEquals(original.name, parsed!!.name)
        assertEquals(original.dots.size, parsed.dots.size)
        assertEquals(original.curvature, parsed.curvature, 0.001f)
    }

    @Test
    fun arSurfaceAnalyzerClassifiesFloorAndWallFromGravity() {
        // Phone held upright facing a wall: gravity mostly along +Y, near-zero Z
        val (wallType, wallTilt) = ArSurfaceAnalyzer.classifyFromGravity(0f, 9.75f, 0.8f)
        assertEquals(DetectedSurfaceType.WALL, wallType)
        assertEquals(0f, wallTilt, 0.01f)

        // Phone angled downward toward the floor: strong +Z component
        val (floorType, floorTilt) = ArSurfaceAnalyzer.classifyFromGravity(0f, 5.0f, 8.4f)
        assertEquals(DetectedSurfaceType.FLOOR, floorType)
        assertTrue("Floor tilt should be between 18 and 68 deg", floorTilt in 18f..68f)
    }

    @Test
    fun arSurfaceAnalyzerSelectsFlattestCleanTileOverClutteredRegion() {
        val w = 30
        val h = 30
        val luma = FloatArray(w * h)
        // Fill entire grid with heavy high-contrast checkerboard clutter
        for (y in 0 until h) {
            for (x in 0 until w) {
                luma[y * w + x] = if ((x + y) % 2 == 0) 40f else 220f
            }
        }
        // Carve a clean, flat, well-lit patch in tile (tx = 0, ty = 0) -> x in 0..5, y in 0..5
        for (y in 0 until 6) {
            for (x in 0 until 6) {
                luma[y * w + x] = 150f
            }
        }

        val result = ArSurfaceAnalyzer.analyzeLuminanceGrid(
            luma = luma,
            gridW = w,
            gridH = h,
            surfaceType = DetectedSurfaceType.FLOOR,
            suggestedTiltDeg = 46f
        )

        assertEquals(DetectedSurfaceType.FLOOR, result.surfaceType)
        assertTrue("Expected target X in left region (< -0.15), got ${result.bestXNorm}", result.bestXNorm < -0.15f)
        assertTrue("Expected target Y in top region (< -0.15), got ${result.bestYNorm}", result.bestYNorm < -0.15f)
        assertTrue("Flat patch should yield high confidence", result.confidence > 0.85f)
    }

    @Test
    fun defaultSplatterPresetIsFineKolamPodiWithoutRingOrTrail() {
        val defaultPreset = BuiltInSplatterPresets.first()
        assertEquals("fine_podi", defaultPreset.id)
        assertFalse(defaultPreset.config.showRing)
        assertFalse(defaultPreset.config.trailEnabled)
        assertTrue(defaultPreset.config.dropletCount in 5..10)
    }
}
