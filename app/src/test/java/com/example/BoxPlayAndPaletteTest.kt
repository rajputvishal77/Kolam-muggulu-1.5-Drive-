package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.engine.BoxPlayEngine
import com.example.engine.DotCoord
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.ui.DotEditTool
import com.example.ui.components.DotGridCanvasState
import com.example.ui.components.DotGridLatticeMode
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.NewDrawingSwatches
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.OppositeToThemeColors
import com.example.ui.theme.StudioKolamPlatters
import com.example.ui.theme.buildPaletteColorScheme
import com.example.ui.theme.findKolamPlatter
import com.example.ui.theme.isLightSurfaceColor
import com.example.ui.theme.resolveActiveBrushColor
import com.example.ui.theme.resolveActiveDotColor
import com.example.ui.theme.resolveActiveStrokeColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxPlayAndPaletteTest {

    @Test
    fun boxPlayPlan_clipsSubRegionShorterThanFullKolam() {
        val dots = PrastaramEngine.generateSquareDots(5, 5)
        val sites = PrastaramEngine.findGateSites(dots)
        val design = KolamDesign(
            name = "5x5 Pure Weave",
            formula = "5×5",
            dots = dots,
            openGates = sites.associate { it.coord to true }
        )
        val geom = PrastaramEngine.analyzeGeometry(design)
        val cx = (geom.minX + geom.maxX) * 0.5f
        val cy = (geom.minY + geom.maxY) * 0.5f

        val subPlan = BoxPlayEngine.buildBoxPlayPlan(
            geometry = geom,
            boxCenterX = cx,
            boxCenterY = cy,
            boxHalfSizeGrid = 1.25f,
            rotationDegrees = 0f
        )

        assertTrue("Sub-box should capture clipped runs", subPlan.runs.isNotEmpty())
        assertTrue(
            "Clipped box length (${subPlan.totalLength}) should be strictly shorter than full length (${geom.totalLength})",
            subPlan.totalLength > 0.1f && subPlan.totalLength < geom.totalLength
        )

        val midTip = BoxPlayEngine.computeLeadingTip(subPlan, 0.5f)
        assertNotNull("Leading chalk tip must resolve inside box plan", midTip)
        assertTrue(midTip!!.x in (cx - 1.30f)..(cx + 1.30f))
        assertTrue(midTip.y in (cy - 1.30f)..(cy + 1.30f))
    }

    @Test
    fun boxPlayPlan_supports45DegreeRotation() {
        val dots = PrastaramEngine.generateSquareDots(4, 4)
        val sites = PrastaramEngine.findGateSites(dots)
        val design = KolamDesign(
            name = "4x4 Rotated",
            formula = "4×4",
            dots = dots,
            openGates = sites.associate { it.coord to true },
            rotationDegrees = 45f
        )
        val geom = PrastaramEngine.analyzeGeometry(design)
        val cx = (geom.minX + geom.maxX) * 0.5f
        val cy = (geom.minY + geom.maxY) * 0.5f

        val rotatedPlan = BoxPlayEngine.buildBoxPlayPlan(
            geometry = geom,
            boxCenterX = cx,
            boxCenterY = cy,
            boxHalfSizeGrid = 1.4f,
            rotationDegrees = 45f
        )

        assertTrue("Rotated Box Play should produce clipped strokes", rotatedPlan.runs.isNotEmpty())
        assertTrue("Rotated Box Play length must be positive", rotatedPlan.totalLength > 0.1f)
    }

    @Test
    fun newPaletteAndOppositeToTheme_adaptToSurfaceLuminance() {
        assertTrue("New Palette should provide fresh drawing swatches", NewDrawingSwatches.size >= 10)
        assertTrue("New Palette stroke cycle should be non-empty", NewPaletteStrokeColors.size >= 6)

        val lightSurface = Color(0xFFFCF8FF)
        val darkSurface = Color(0xFF101116)
        assertTrue(isLightSurfaceColor(lightSurface))
        assertFalse(isLightSurfaceColor(darkSurface))

        // Opposite to Theme picks dark ink on light surface, bright stroke on dark surface
        val strokeOnLight = resolveActiveBrushColor(
            mode = DrawingPaletteMode.OPPOSITE_TO_THEME,
            surfaceColor = lightSurface,
            brushColorHex = "#F8FAFC"
        )
        val strokeOnDark = resolveActiveBrushColor(
            mode = DrawingPaletteMode.OPPOSITE_TO_THEME,
            surfaceColor = darkSurface,
            brushColorHex = "#14151F"
        )
        assertEquals(OppositeToThemeColors.primaryStrokeColor(isLightSurface = true), strokeOnLight)
        assertEquals(OppositeToThemeColors.primaryStrokeColor(isLightSurface = false), strokeOnDark)

        val multiOnLight = resolveActiveStrokeColors(DrawingPaletteMode.OPPOSITE_TO_THEME, lightSurface)
        val multiOnDark = resolveActiveStrokeColors(DrawingPaletteMode.OPPOSITE_TO_THEME, darkSurface)
        assertEquals(OppositeToThemeColors.primaryStrokeColor(isLightSurface = true), multiOnLight.first())
        assertEquals(OppositeToThemeColors.primaryStrokeColor(isLightSurface = false), multiOnDark.first())
    }

    @Test
    fun homeQuickToggleAndThemeModes_roundTripCleanly() {
        assertEquals(HomeStartTab.LEARN, HomeStartTab.fromStorageKey("LEARN"))
        assertEquals(HomeStartTab.EXPLORE, HomeStartTab.fromStorageKey("explore"))
        assertEquals(HomeStartTab.LEARN, HomeStartTab.fromStorageKey(null))

        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromStorageKey("SYSTEM"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorageKey("LIGHT"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorageKey("DARK"))
        assertEquals(AppThemeMode.DUSK, AppThemeMode.fromStorageKey("DUSK"))
        assertEquals(AppThemeMode.OLED, AppThemeMode.fromStorageKey("OLED"))
        assertTrue(AppThemeMode.DARK.isDarkFamily)
        assertTrue(AppThemeMode.DUSK.isDarkFamily)
        assertTrue(AppThemeMode.OLED.isDarkFamily)
        assertFalse(AppThemeMode.LIGHT.isDarkFamily)

        val defaultSettings = AppSettings()
        assertTrue(defaultSettings.homeQuickToggleEnabled)
        assertEquals(HomeStartTab.LEARN, defaultSettings.homeStartTab)
        assertEquals(DrawingPaletteMode.NEW_PALETTE, defaultSettings.drawingPaletteMode)
        assertEquals(AppThemePalette.ORION_INDIGO, defaultSettings.themePalette)
    }

    @Test
    fun savedDots_defaultsAndLatticeGeometry_workCleanly() {
        val defaultDots = com.example.engine.PresetKolamLibrary.createDefaultDotPresets()
        assertTrue("Default Saved Dots library should be seeded", defaultDots.size >= 3)
        defaultDots.forEach { preset ->
            assertTrue("Saved dot preset '${preset.name}' must have a non-blank name", preset.name.isNotBlank())
            assertTrue("Saved dot preset '${preset.name}' must contain Pulli dots", preset.dots.isNotEmpty())
            assertEquals("Saved dot preset '${preset.name}' must not have duplicate dots", preset.dots.size, preset.dots.toSet().size)
            val sites = PrastaramEngine.findGateSites(preset.dots)
            assertTrue("Saved dot preset '${preset.name}' must produce valid Prastaram gate sites", sites.isNotEmpty())
        }
    }

    @Test
    fun interactiveDotGridState_toggleAddRemoveResizeAndUndo_workCleanly() {
        val initialDots = PrastaramEngine.generateSquareDots(5, 5)
        val state = DotGridCanvasState(
            initialRows = 5,
            initialCols = 5,
            initialDots = initialDots,
            initialLatticeMode = DotGridLatticeMode.STRAIGHT,
            initialSymmetry = 4,
            initialTool = DotEditTool.TOGGLE
        )

        assertEquals(25, state.dotCount)
        assertEquals("5 × 5", state.boundingDimensionsLabel)
        assertEquals("5×5", state.derivedFormula)

        // Toggle corner with 4x symmetry removes all 4 symmetric corners
        val corner = DotCoord(-4, -4)
        val toggleRes = state.applyAt(corner)
        assertNotNull(toggleRes)
        assertFalse("Toggling an existing dot should turn it OFF", toggleRes!!.first)
        assertEquals(21, state.dotCount)
        assertFalse(DotCoord(-4, -4) in state.activeDots)
        assertFalse(DotCoord(4, -4) in state.activeDots)
        assertFalse(DotCoord(-4, 4) in state.activeDots)
        assertFalse(DotCoord(4, 4) in state.activeDots)
        assertTrue(state.canUndo)

        // Undo restores full 25 dots
        assertTrue(state.undo())
        assertEquals(25, state.dotCount)
        assertTrue(state.canRedo)

        // Redo re-removes the 4 corners
        assertTrue(state.redo())
        assertEquals(21, state.dotCount)

        // ADD tool adds the 4 corners back
        state.tool = DotEditTool.ADD
        val addRes = state.applyAt(corner)
        assertNotNull(addRes)
        assertTrue(addRes!!.first)
        assertEquals(25, state.dotCount)

        // REMOVE tool removes single center dot under 1x symmetry
        state.symmetry = 1
        state.tool = DotEditTool.REMOVE
        val removeCenter = state.applyAt(DotCoord(0, 0))
        assertNotNull(removeCenter)
        assertFalse(removeCenter!!.first)
        assertEquals(24, state.dotCount)

        // Diamond, Invert, Clear, and Fill actions
        state.fillDiamond()
        assertTrue("Diamond pattern should have fewer dots than full 5x5", state.dotCount in 1..24)
        val diamondCount = state.dotCount
        state.invertDots()
        assertEquals(25 - diamondCount, state.dotCount)
        state.clearAll()
        assertEquals(0, state.dotCount)
        assertEquals("0 × 0", state.boundingDimensionsLabel)
        state.fillAll()
        assertEquals(25, state.dotCount)

        // Resize rows x cols updates dimensions and expands full grid
        state.resizeGrid(newRows = 7, newCols = 5)
        assertEquals(7, state.rows)
        assertEquals(5, state.cols)
        assertEquals(35, state.dotCount)
        assertEquals("7×5", state.derivedFormula)

        // Switching to Staggered lattice produces valid non-empty Pulli candidates
        state.selectLatticeMode(DotGridLatticeMode.STAGGERED)
        assertEquals(DotGridLatticeMode.STAGGERED, state.latticeMode)
        assertTrue(state.dotCount > 0)
    }

    @Test
    fun themePlattersAndStudioKolamPlatters_resolveAcrossAllModes() {
        assertEquals(7, AppThemePalette.entries.size)
        val distinctPrimaries = mutableSetOf<Color>()
        for (palette in AppThemePalette.entries) {
            assertEquals(palette, AppThemePalette.fromStorageKey(palette.name))
            val light = buildPaletteColorScheme(palette, AppThemeMode.LIGHT)
            val dark = buildPaletteColorScheme(palette, AppThemeMode.DARK)
            val dusk = buildPaletteColorScheme(palette, AppThemeMode.DUSK)
            val oled = buildPaletteColorScheme(palette, AppThemeMode.OLED)

            assertTrue("${palette.label} light surface must be light", isLightSurfaceColor(light.surface))
            assertFalse("${palette.label} dark surface must be dark", isLightSurfaceColor(dark.surface))
            assertEquals("${palette.label} OLED background must be true black", Color.Black, oled.background)
            assertEquals("${palette.label} OLED surface must be true black", Color.Black, oled.surface)
            assertNotEquals("${palette.label} Dusk surface must differ from Dark", dark.surface, dusk.surface)
            distinctPrimaries.add(light.primary)
        }
        assertEquals("Every curated theme platter should have a unique primary color", 7, distinctPrimaries.size)

        assertTrue("StudioKolamPlatters should provide curated drawing platters", StudioKolamPlatters.size >= 6)
        val darkSurface = Color(0xFF101116)
        for (platter in StudioKolamPlatters) {
            assertEquals(platter, findKolamPlatter(platter.id))
            val strokes = resolveActiveStrokeColors(
                mode = DrawingPaletteMode.STUDIO_PLATTER,
                surfaceColor = darkSurface,
                platterId = platter.id
            )
            assertEquals(platter.strokeColors, strokes)
            val dotColor = resolveActiveDotColor(
                mode = DrawingPaletteMode.STUDIO_PLATTER,
                surfaceColor = darkSurface,
                dotColorHex = "#FFFFFF",
                platterId = platter.id,
                syncPlatterDot = true
            )
            assertEquals(platter.dotColor, dotColor)
        }
    }
}
