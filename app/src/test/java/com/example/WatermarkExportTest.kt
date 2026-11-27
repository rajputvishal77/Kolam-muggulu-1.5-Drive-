package com.example

import com.example.data.AppSettings
import com.example.engine.PresetKolamLibrary
import com.example.export.KolamSvgExporter
import com.example.export.SvgBackgroundStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkExportTest {

    @Test
    fun resolvedShareWatermark_defaultsWhenBlankOrEmpty() {
        assertEquals(AppSettings.DEFAULT_SHARE_WATERMARK, AppSettings().resolvedShareWatermark)
        assertEquals(AppSettings.DEFAULT_SHARE_WATERMARK, AppSettings(shareWatermarkName = "").resolvedShareWatermark)
        assertEquals(AppSettings.DEFAULT_SHARE_WATERMARK, AppSettings(shareWatermarkName = "   \n  ").resolvedShareWatermark)
    }

    @Test
    fun resolvedShareWatermark_sanitizesNewlinesTrimsAndCapsLength() {
        val raw = "  Lakshmi\nHeritage  "
        assertEquals("Lakshmi Heritage", AppSettings(shareWatermarkName = raw).resolvedShareWatermark)

        val overlong = "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890"
        val resolved = AppSettings(shareWatermarkName = overlong).resolvedShareWatermark
        assertEquals(AppSettings.MAX_WATERMARK_LENGTH, resolved.length)
        assertEquals(overlong.take(AppSettings.MAX_WATERMARK_LENGTH), resolved)
    }

    @Test
    fun svgGenerate_embedsCustomAndXmlEscapedWatermarkInDesc() {
        val design = PresetKolamLibrary.createFastInitialDesign()
        val settings = AppSettings(shareWatermarkName = "Meera & Sons Kolam")

        val svg = KolamSvgExporter.generateSvg(
            design = design,
            settings = settings,
            includeDots = true,
            backgroundStyle = SvgBackgroundStyle.PRINT_WHITE
        )

        assertTrue(svg.contains("Exported from Meera &amp; Sons Kolam"))
        assertFalse(svg.contains("Exported from Kolam Studio"))
    }

    @Test
    fun watermarkEnabled_defaultsTrueAndOmitsWatermarkFromSvgWhenOff() {
        assertTrue(AppSettings().watermarkEnabled)

        val design = PresetKolamLibrary.createFastInitialDesign()
        val disabledSettings = AppSettings(
            watermarkEnabled = false,
            shareWatermarkName = "My Brand"
        )
        val svg = KolamSvgExporter.generateSvg(
            design = design,
            settings = disabledSettings,
            includeDots = true,
            backgroundStyle = SvgBackgroundStyle.PRINT_WHITE
        )

        assertFalse("Disabled watermark must not include 'Exported from'", svg.contains("Exported from"))
        assertFalse("Disabled watermark must not include custom brand label", svg.contains("My Brand"))
    }
}
