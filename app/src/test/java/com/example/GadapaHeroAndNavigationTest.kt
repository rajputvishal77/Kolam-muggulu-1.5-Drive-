package com.example

import com.example.engine.DotCoord
import com.example.engine.GridFamily
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.engine.computeCenteredHeroFrameDp
import com.example.engine.computeKolamDotsAspectRatio
import com.example.engine.formatAspectRatioLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GadapaHeroAndNavigationTest {

    @Test
    fun computeCenteredHeroFrameDp_preservesPortraitAndWideAspectRatios() {
        // 9:16 portrait photo on a 380dp phone viewport
        val portrait916 = computeCenteredHeroFrameDp(
            availableWidthDp = 380f,
            rawAspectRatio = 9f / 16f
        )
        assertTrue(
            "Portrait 9:16 height (${portrait916.heroHeightDp}) should exceed width (${portrait916.heroWidthDp})",
            portrait916.heroHeightDp > portrait916.heroWidthDp
        )
        assertEquals(9f / 16f, portrait916.heroWidthDp / portrait916.heroHeightDp, 0.02f)

        // 3:4 portrait card
        val portrait34 = computeCenteredHeroFrameDp(
            availableWidthDp = 380f,
            rawAspectRatio = 0.75f
        )
        assertTrue(portrait34.heroHeightDp > portrait34.heroWidthDp)
        assertEquals(0.75f, portrait34.heroWidthDp / portrait34.heroHeightDp, 0.02f)

        // 1:1 square card
        val square = computeCenteredHeroFrameDp(
            availableWidthDp = 380f,
            rawAspectRatio = 1.0f
        )
        assertEquals(1.0f, square.heroWidthDp / square.heroHeightDp, 0.02f)

        // 16:9 wide threshold strip
        val wide169 = computeCenteredHeroFrameDp(
            availableWidthDp = 380f,
            rawAspectRatio = 16f / 9f
        )
        assertTrue(wide169.heroWidthDp > wide169.heroHeightDp)
        assertEquals(16f / 9f, wide169.heroWidthDp / wide169.heroHeightDp, 0.04f)
    }

    @Test
    fun computeCenteredHeroFrameDp_handlesInvalidAndExtremeAspectRatiosSafely() {
        val nanSpec = computeCenteredHeroFrameDp(availableWidthDp = 360f, rawAspectRatio = Float.NaN)
        assertEquals(0.75f, nanSpec.aspectRatio, 0.001f)
        assertTrue(nanSpec.heroHeightDp in 156f..388f)

        val zeroSpec = computeCenteredHeroFrameDp(availableWidthDp = 360f, rawAspectRatio = 0f)
        assertEquals(0.75f, zeroSpec.aspectRatio, 0.001f)

        val ultraTall = computeCenteredHeroFrameDp(availableWidthDp = 360f, rawAspectRatio = 0.1f)
        assertEquals(0.45f, ultraTall.aspectRatio, 0.001f)
        assertTrue(ultraTall.heroHeightDp <= 388f)
        assertTrue(ultraTall.heroWidthDp >= 172f)
    }

    @Test
    fun computeKolamDotsAspectRatio_reflectsLatticeBounds() {
        val tallDots = PrastaramEngine.generateSquareDots(rows = 7, cols = 3)
        val tallDesign = KolamDesign(
            name = "Tall Threshold",
            family = GridFamily.SQUARE,
            formula = "7x3",
            dots = tallDots,
            openGates = emptyMap()
        )
        val tallRatio = computeKolamDotsAspectRatio(tallDesign, defaultVerticalRatio = 0.75f)
        assertTrue("Tall 7x3 grid should yield vertical ratio <= 0.75, got $tallRatio", tallRatio <= 0.75f)

        val wideDots = PrastaramEngine.generateSquareDots(rows = 3, cols = 7)
        val wideDesign = KolamDesign(
            name = "Wide Gadapa",
            family = GridFamily.SQUARE,
            formula = "3x7",
            dots = wideDots,
            openGates = emptyMap()
        )
        val wideRatio = computeKolamDotsAspectRatio(wideDesign, defaultVerticalRatio = 0.75f)
        assertTrue("Wide 3x7 grid should yield landscape ratio > 1.05, got $wideRatio", wideRatio > 1.05f)

        val singleDot = KolamDesign(
            name = "Single Dot",
            family = GridFamily.SQUARE,
            formula = "1x1",
            dots = listOf(DotCoord(0, 0)),
            openGates = emptyMap()
        )
        assertEquals(0.75f, computeKolamDotsAspectRatio(singleDot, defaultVerticalRatio = 0.75f), 0.001f)
    }

    @Test
    fun formatAspectRatioLabel_mapsStandardBuckets() {
        assertEquals("9:16 Vertical", formatAspectRatioLabel(9f / 16f))
        assertEquals("3:4 Vertical", formatAspectRatioLabel(0.75f))
        assertEquals("1:1 Square", formatAspectRatioLabel(1.0f))
        assertEquals("4:3 Landscape", formatAspectRatioLabel(4f / 3f))
        assertEquals("16:9 Wide", formatAspectRatioLabel(16f / 9f))
    }
}
