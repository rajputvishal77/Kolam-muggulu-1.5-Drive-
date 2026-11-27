package com.example

import com.example.data.PhotoCropAspect
import com.example.data.PhotoDoodleStroke
import com.example.data.PhotoEditSpec
import com.example.data.PhotoEditorEngine
import com.example.data.PhotoFilterPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoEditorEngineTest {

    @Test
    fun normalizeRotation_wrapsPositiveAndNegativeAnglesToRightAngles() {
        assertEquals(0, PhotoEditorEngine.normalizeRotation(0))
        assertEquals(90, PhotoEditorEngine.normalizeRotation(90))
        assertEquals(180, PhotoEditorEngine.normalizeRotation(180))
        assertEquals(270, PhotoEditorEngine.normalizeRotation(270))
        assertEquals(0, PhotoEditorEngine.normalizeRotation(360))
        assertEquals(270, PhotoEditorEngine.normalizeRotation(-90))
        assertEquals(180, PhotoEditorEngine.normalizeRotation(-180))
        assertEquals(90, PhotoEditorEngine.normalizeRotation(450))
    }

    @Test
    fun computeOrientedDimensions_swapsWidthAndHeightOnQuarterTurns() {
        assertEquals(1200 to 800, PhotoEditorEngine.computeOrientedDimensions(1200, 800, 0))
        assertEquals(800 to 1200, PhotoEditorEngine.computeOrientedDimensions(1200, 800, 90))
        assertEquals(1200 to 800, PhotoEditorEngine.computeOrientedDimensions(1200, 800, 180))
        assertEquals(800 to 1200, PhotoEditorEngine.computeOrientedDimensions(1200, 800, 270))
    }

    @Test
    fun computeCropRect_producesValidCenteredAspectCropsAndClampsPan() {
        // Original aspect at 1x zoom returns full frame
        val full = PhotoEditorEngine.computeCropRect(1600, 1200, PhotoCropAspect.ORIGINAL, 1f, 0f, 0f)
        assertEquals(0, full.left)
        assertEquals(0, full.top)
        assertEquals(1600, full.width)
        assertEquals(1200, full.height)

        // 1:1 square crop from 1600x1200 produces 1200x1200 centered at x=200
        val square = PhotoEditorEngine.computeCropRect(1600, 1200, PhotoCropAspect.SQUARE_1_1, 1f, 0f, 0f)
        assertEquals(1200, square.width)
        assertEquals(1200, square.height)
        assertEquals(200, square.left)
        assertEquals(0, square.top)

        // Zoomed 2x + extreme pan stays strictly within image bounds
        val zoomed = PhotoEditorEngine.computeCropRect(1600, 1200, PhotoCropAspect.WIDE_16_9, 2.5f, 5f, -5f)
        assertTrue(zoomed.left >= 0)
        assertTrue(zoomed.top >= 0)
        assertTrue(zoomed.width > 0)
        assertTrue(zoomed.height > 0)
        assertTrue(zoomed.left + zoomed.width <= 1600)
        assertTrue(zoomed.top + zoomed.height <= 1200)
    }

    @Test
    fun photoEditSpec_detectsModificationsAndClampsOutOfRangeValues() {
        val defaultSpec = PhotoEditSpec()
        assertFalse(defaultSpec.isModified(defaultWatermark = false))
        assertTrue(defaultSpec.isModified(defaultWatermark = true))

        val extreme = PhotoEditSpec(
            rotationDegrees = -90,
            cropZoom = 9f,
            brightness = 2f,
            contrast = 0.1f,
            saturation = 5f,
            warmth = -2f,
            doodleStrokes = listOf(PhotoDoodleStroke(listOf(0.2f to 0.3f), 0xFFFFFFFF.toInt()))
        )
        val clean = extreme.sanitized()
        assertEquals(270, clean.rotationDegrees)
        assertEquals(3f, clean.cropZoom, 0.001f)
        assertEquals(0.4f, clean.brightness, 0.001f)
        assertEquals(0.6f, clean.contrast, 0.001f)
        assertEquals(1.8f, clean.saturation, 0.001f)
        assertEquals(-0.35f, clean.warmth, 0.001f)
        assertTrue(clean.isModified())
    }

    @Test
    fun colorMatrixBuilder_producesIdentityByDefaultAndAppliesTransforms() {
        val id = PhotoEditorEngine.buildCombinedColorMatrixValues(PhotoEditSpec())
        val expected = PhotoEditorEngine.identityMatrix()
        assertEquals(20, id.size)
        for (i in id.indices) {
            assertEquals("Mismatch at index $i", expected[i], id[i], 0.0001f)
        }

        // Brightness +0.2 shifts R/G/B offset by +51
        val bright = PhotoEditorEngine.buildCombinedColorMatrixValues(PhotoEditSpec(brightness = 0.2f))
        assertEquals(51f, bright[4], 0.5f)
        assertEquals(51f, bright[9], 0.5f)
        assertEquals(51f, bright[14], 0.5f)

        // Mono preset removes chroma (all 3 rows equal weights)
        val mono = PhotoEditorEngine.buildCombinedColorMatrixValues(
            PhotoEditSpec(filterPreset = PhotoFilterPreset.MONO_CONTRAST)
        )
        assertEquals(mono[0], mono[5], 0.001f)
        assertEquals(mono[5], mono[10], 0.001f)
    }
}
