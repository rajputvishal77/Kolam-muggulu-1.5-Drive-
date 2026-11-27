package com.example

import com.example.data.PhotoCropRect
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
    fun computeCropRect_mapsFreeformRectAccuratelyAndClampsBounds() {
        // Full rect returns full frame
        val full = PhotoEditorEngine.computeCropRect(1600, 1200, PhotoCropRect.FULL)
        assertEquals(0, full.left)
        assertEquals(0, full.top)
        assertEquals(1600, full.width)
        assertEquals(1200, full.height)

        // Custom freeform crop (top-half drag up from bottom) maps cleanly to pixels
        val topHalf = PhotoEditorEngine.computeCropRect(
            1600,
            1200,
            PhotoCropRect(left = 0.1f, top = 0f, right = 0.9f, bottom = 0.5f)
        )
        assertEquals(160, topHalf.left)
        assertEquals(0, topHalf.top)
        assertEquals(1280, topHalf.width)
        assertEquals(600, topHalf.height)

        // Out-of-bounds or inverted coordinates clamp safely within image bounds
        val clamped = PhotoEditorEngine.computeCropRect(
            1600,
            1200,
            PhotoCropRect(left = -0.5f, top = 0.99f, right = 0.01f, bottom = 2.0f)
        )
        assertTrue(clamped.left >= 0)
        assertTrue(clamped.top >= 0)
        assertTrue(clamped.width > 0)
        assertTrue(clamped.height > 0)
        assertTrue(clamped.left + clamped.width <= 1600)
        assertTrue(clamped.top + clamped.height <= 1200)
    }

    @Test
    fun normalizedCropRect_rotationsAndFlipsPreserveVisualRegion() {
        val topHalf = PhotoCropRect(left = 0f, top = 0f, right = 1f, bottom = 0.5f)

        // Top half rotated 90° clockwise becomes right half
        val cw = topHalf.rotateClockwise90()
        assertEquals(0.5f, cw.left, 0.001f)
        assertEquals(0f, cw.top, 0.001f)
        assertEquals(1f, cw.right, 0.001f)
        assertEquals(1f, cw.bottom, 0.001f)

        // Rotating back counter-clockwise restores top half
        val back = cw.rotateCounterClockwise90()
        assertEquals(0f, back.left, 0.001f)
        assertEquals(0f, back.top, 0.001f)
        assertEquals(1f, back.right, 0.001f)
        assertEquals(0.5f, back.bottom, 0.001f)

        // Flipping vertically moves top half to bottom half
        val flippedV = topHalf.flipVertical()
        assertEquals(0.5f, flippedV.top, 0.001f)
        assertEquals(1f, flippedV.bottom, 0.001f)
    }

    @Test
    fun photoEditSpec_detectsModificationsAndClampsOutOfRangeValues() {
        val defaultSpec = PhotoEditSpec()
        assertFalse(defaultSpec.isModified(defaultWatermark = false))
        assertTrue(defaultSpec.isModified(defaultWatermark = true))

        val croppedOnly = PhotoEditSpec(
            cropRect = PhotoCropRect(0f, 0f, 1f, 0.6f)
        )
        assertTrue(croppedOnly.isModified())

        val extreme = PhotoEditSpec(
            rotationDegrees = -90,
            cropRect = PhotoCropRect(-0.4f, -0.2f, 1.5f, 1.8f),
            brightness = 2f,
            contrast = 0.1f,
            saturation = 5f,
            warmth = -2f,
            doodleStrokes = listOf(PhotoDoodleStroke(listOf(0.2f to 0.3f), 0xFFFFFFFF.toInt()))
        )
        val clean = extreme.sanitized()
        assertEquals(270, clean.rotationDegrees)
        assertEquals(PhotoCropRect.FULL, clean.cropRect)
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
