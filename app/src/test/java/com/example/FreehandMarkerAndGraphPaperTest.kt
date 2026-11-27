package com.example

import com.example.data.AppSettings
import com.example.data.KolamEntity
import com.example.data.KolamJsonCodec
import com.example.engine.BoxPlayEngine
import com.example.engine.DrawAxisMode
import com.example.engine.FreehandMarkerStroke
import com.example.engine.GridFamily
import com.example.engine.GridPoint
import com.example.engine.KolamDesign
import com.example.engine.MarkerTipPreset
import com.example.engine.PrastaramEngine
import com.example.export.KolamPdfExporter
import com.example.export.KolamSvgExporter
import com.example.export.SvgBackgroundStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreehandMarkerAndGraphPaperTest {

    private fun sampleMarkerStrokes(): List<FreehandMarkerStroke> = listOf(
        FreehandMarkerStroke(
            points = listOf(
                GridPoint(-1.2f, 0.0f),
                GridPoint(-0.5f, -0.8f),
                GridPoint(0.2f, 0.0f),
                GridPoint(-0.5f, 0.8f),
                GridPoint(-1.2f, 0.0f)
            ),
            colorHex = "#FDE047",
            widthDp = 12f
        ),
        FreehandMarkerStroke(
            points = listOf(
                GridPoint(0.0f, -1.2f),
                GridPoint(0.9f, -0.4f),
                GridPoint(0.4f, 0.9f)
            ),
            colorHex = "#EF4444",
            widthDp = 9f
        )
    )

    @Test
    fun smoothMarkerPolylinePreservesEndpointsAndExpandsCurve() {
        val raw = listOf(
            GridPoint(0f, 0f),
            GridPoint(1f, 0f),
            GridPoint(1f, 1f)
        )
        val smoothed = PrastaramEngine.smoothMarkerPolyline(raw, passes = 2)
        assertTrue(smoothed.size > raw.size)
        assertEquals(0f, smoothed.first().x, 1e-4f)
        assertEquals(0f, smoothed.first().y, 1e-4f)
        assertEquals(1f, smoothed.last().x, 1e-4f)
        assertEquals(1f, smoothed.last().y, 1e-4f)
    }

    @Test
    fun analyzeGeometrySupportsHybridAndDotsOnlyMarkerModes() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val gates = PrastaramEngine.findGateSites(dots).associate { it.coord to true }
        val markers = sampleMarkerStrokes()

        val hybrid = KolamDesign(
            dots = dots,
            openGates = gates,
            markerStrokes = markers,
            hideAutoWeave = false
        )
        val hybridGeom = PrastaramEngine.analyzeGeometry(hybrid)
        assertTrue(hybridGeom.loopCount > 0)
        assertEquals(2, hybridGeom.markerStrokeMetrics.size)
        assertTrue(hybridGeom.markerTotalLength > 0.5f)
        assertEquals(
            hybridGeom.totalLength + hybridGeom.markerTotalLength,
            hybridGeom.combinedDrawLength,
            1e-3f
        )

        val dotsOnly = hybrid.copy(hideAutoWeave = true)
        val dotsOnlyGeom = PrastaramEngine.analyzeGeometry(dotsOnly)
        assertEquals(0, dotsOnlyGeom.loopCount)
        assertEquals(0f, dotsOnlyGeom.totalLength, 1e-4f)
        assertEquals(2, dotsOnlyGeom.markerStrokeMetrics.size)
        assertEquals(dotsOnlyGeom.markerTotalLength, dotsOnlyGeom.combinedDrawLength, 1e-3f)
    }

    @Test
    fun resolvedMarkerStrokesAndMarkerSwatchesPreserveColorsAndHideAutoWeave() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val legacy = listOf(
            listOf(GridPoint(-1f, -1f), GridPoint(0f, 0f), GridPoint(1f, 1f))
        )
        val legacyDesign = KolamDesign(
            name = "Legacy Freehand",
            dots = dots,
            openGates = emptyMap(),
            freehandStrokes = legacy,
            brushColorHex = "#2563EB"
        )
        assertEquals(1, legacyDesign.resolvedMarkerStrokes.size)
        assertEquals("#2563EB", legacyDesign.resolvedMarkerStrokes[0].colorHex)
        assertEquals(8f, legacyDesign.resolvedMarkerStrokes[0].widthDp, 1e-3f)
        assertFalse(legacyDesign.hideAutoWeave)

        val richDesign = KolamDesign(
            name = "Yellow Loop Sketch",
            family = GridFamily.SQUARE,
            formula = "3×3",
            dots = dots,
            openGates = emptyMap(),
            markerStrokes = sampleMarkerStrokes(),
            hideAutoWeave = true
        )
        assertTrue(richDesign.hideAutoWeave)
        assertEquals(2, richDesign.resolvedMarkerStrokes.size)
        assertEquals("#FDE047", richDesign.resolvedMarkerStrokes[0].colorHex)
        assertEquals(12f, richDesign.resolvedMarkerStrokes[0].widthDp, 1e-3f)
        assertEquals("#EF4444", richDesign.resolvedMarkerStrokes[1].colorHex)
        assertEquals(9f, richDesign.resolvedMarkerStrokes[1].widthDp, 1e-3f)
        assertEquals("#FDE047", com.example.ui.theme.MarkerPenSwatches.first().hex)
    }

    @Test
    fun playbackAndBoxPlayAdvanceThroughMarkerStrokesCleanly() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val design = KolamDesign(
            dots = dots,
            openGates = emptyMap(),
            markerStrokes = sampleMarkerStrokes(),
            hideAutoWeave = true
        )
        val geom = PrastaramEngine.analyzeGeometry(design)

        assertTrue(KolamPdfExporter.computeLoopsAtProgress(geom, 0.5f).isEmpty())
        val halfMarkers = KolamPdfExporter.computeMarkerStrokesAtProgress(geom, 0.5f)
        assertTrue(halfMarkers.isNotEmpty())
        val tip = BoxPlayEngine.computeGlobalLeadingTip(geom, 0.5f)
        assertNotNull(tip)

        val plan = BoxPlayEngine.buildBoxPlayPlan(
            geometry = geom,
            boxCenterX = 0f,
            boxCenterY = 0f,
            boxHalfSizeGrid = 1.5f,
            rotationDegrees = 0f
        )
        assertTrue(plan.runs.isNotEmpty())
        assertTrue(plan.runs.any { it.overrideColorHex == "#FDE047" })
        assertFalse(plan.runs.any { it.overrideColorHex == null })
    }

    @Test
    fun svgExporterPreservesMarkerColorsAndLayers() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val design = KolamDesign(
            name = "Yellow Loop Sketch",
            dots = dots,
            openGates = emptyMap(),
            markerStrokes = sampleMarkerStrokes(),
            hideAutoWeave = true
        )
        val svg = KolamSvgExporter.generateSvg(
            design = design,
            settings = AppSettings(),
            includeDots = true,
            backgroundStyle = SvgBackgroundStyle.DARK_STAGE
        )
        assertFalse(svg.contains("id=\"graph-paper-grid\""))
        assertTrue(svg.contains("#FDE047"))
        assertTrue(svg.contains("#EF4444"))
        assertTrue(svg.contains("id=\"freehand-strokes\""))
    }

    @Test
    fun closedLoopSmoothingAndSvgClosureWorkSeamlessly() {
        val rawSquareLoop = listOf(
            GridPoint(-1f, -1f),
            GridPoint(1f, -1f),
            GridPoint(1f, 1f),
            GridPoint(-1f, 1f)
        )
        val closedStroke = FreehandMarkerStroke(
            points = rawSquareLoop,
            colorHex = "#FDE047",
            widthDp = 12f,
            isClosed = true
        )
        val sampled = PrastaramEngine.sampleOpenMarkerStroke(closedStroke)
        assertTrue(sampled.isClosed)
        assertTrue(sampled.sampledPoints.size > rawSquareLoop.size)
        assertEquals(sampled.sampledPoints.first().x, sampled.sampledPoints.last().x, 1e-4f)
        assertEquals(sampled.sampledPoints.first().y, sampled.sampledPoints.last().y, 1e-4f)

        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val design = KolamDesign(
            name = "Closed Yellow Loop",
            dots = dots,
            openGates = emptyMap(),
            markerStrokes = listOf(closedStroke),
            hideAutoWeave = true
        )
        val svg = KolamSvgExporter.generateSvg(
            design = design,
            settings = AppSettings(),
            includeDots = true,
            backgroundStyle = SvgBackgroundStyle.DARK_STAGE
        )
        assertTrue(svg.contains(" Z\""))
    }

    @Test
    fun findNearestMarkerStrokeIndexTargetsExactStrokeForEraser() {
        val leftStroke = FreehandMarkerStroke(
            points = listOf(GridPoint(-1.5f, -1f), GridPoint(-1.5f, 1f)),
            colorHex = "#FDE047",
            widthDp = 12f
        )
        val rightStroke = FreehandMarkerStroke(
            points = listOf(GridPoint(1.5f, -1f), GridPoint(1.5f, 1f)),
            colorHex = "#EF4444",
            widthDp = 12f
        )
        val strokes = listOf(leftStroke, rightStroke)

        val hitLeft = PrastaramEngine.findNearestMarkerStrokeIndex(-1.45f, 0.2f, strokes)
        assertEquals(0, hitLeft)

        val hitRight = PrastaramEngine.findNearestMarkerStrokeIndex(1.48f, -0.3f, strokes)
        assertEquals(1, hitRight)

        val miss = PrastaramEngine.findNearestMarkerStrokeIndex(0.0f, 0.0f, strokes)
        assertEquals(null, miss)
    }

    @Test
    fun enforceMarkerDotClearanceDeflectsStrokeAroundDots() {
        val dots = PrastaramEngine.generateSquareDots(3, 3)
        val clearanceR = PrastaramEngine.computeMarkerDotClearanceRadius(loopRadius = 0.45f, strokeWidthDp = 12f)
        val rawThroughCenterDot = listOf(
            GridPoint(-1.5f, 0f),
            GridPoint(0f, 0f),
            GridPoint(1.5f, 0f)
        )
        val cleared = PrastaramEngine.enforceMarkerDotClearance(
            points = rawThroughCenterDot,
            dots = dots,
            clearanceRadius = clearanceR,
            isClosed = false
        )
        assertTrue(cleared.size > rawThroughCenterDot.size)
        for (dot in dots) {
            for (pt in cleared) {
                val d = kotlin.math.hypot(pt.x - dot.worldX, pt.y - dot.worldY)
                assertTrue("Point $pt touched dot $dot (d=$d < $clearanceR)", d >= clearanceR - 0.01f)
            }
            for (i in 0 until cleared.size - 1) {
                val a = cleared[i]
                val b = cleared[i + 1]
                val segD = segmentDistanceToPoint(a.x, a.y, b.x, b.y, dot.worldX, dot.worldY)
                assertTrue("Segment $a->$b crossed dot $dot (d=$segD < $clearanceR)", segD >= clearanceR - 0.015f)
            }
        }
    }

    @Test
    fun placingNewDotReprojectsExistingMarkerLinesOutsideDot() {
        val lineThroughOrigin = FreehandMarkerStroke(
            points = listOf(GridPoint(-1.5f, 0f), GridPoint(1.5f, 0f)),
            colorHex = "#FDE047",
            widthDp = 12f,
            isClosed = false
        )
        val placedDot = listOf(com.example.engine.DotCoord(0, 0))
        val reprojected = PrastaramEngine.reprojectMarkerStrokesAroundDots(
            strokes = listOf(lineThroughOrigin),
            dots = placedDot,
            loopRadius = 0.45f
        )
        val clearanceR = PrastaramEngine.computeMarkerDotClearanceRadius(loopRadius = 0.45f, strokeWidthDp = 12f)
        val sampled = PrastaramEngine.sampleOpenMarkerStroke(reprojected.first(), dots = placedDot, loopRadius = 0.45f)
        assertTrue(sampled.sampledPoints.size >= 3)
        for (i in 0 until sampled.sampledPoints.size - 1) {
            val a = sampled.sampledPoints[i]
            val b = sampled.sampledPoints[i + 1]
            val segD = segmentDistanceToPoint(a.x, a.y, b.x, b.y, 0f, 0f)
            assertTrue("Line touched newly placed dot (d=$segD < $clearanceR)", segD >= clearanceR - 0.015f)
        }
    }

    @Test
    fun appSettings3dFeaturesToggleDefaultsOnAndUpdatesCleanly() {
        val defaultSettings = AppSettings()
        assertTrue(defaultSettings.enable3dFeatures)

        val disabled = defaultSettings.copy(enable3dFeatures = false)
        assertFalse(disabled.enable3dFeatures)
    }

    @Test
    fun markerTipPresetAndSymmetricExpansionWorkAcrossAxes() {
        assertEquals(MarkerTipPreset.FINE, MarkerTipPreset.nearestForWidth(5.5f))
        assertEquals(MarkerTipPreset.CHALK, MarkerTipPreset.nearestForWidth(12f))
        assertEquals(MarkerTipPreset.BOLD, MarkerTipPreset.nearestForWidth(19f))

        val quadrantStroke = listOf(
            GridPoint(0.4f, 0.2f),
            GridPoint(0.8f, 0.5f),
            GridPoint(1.1f, 0.3f)
        )
        assertEquals(1, PrastaramEngine.expandSymmetricMarkerStrokes(quadrantStroke, DrawAxisMode.NIL).size)
        assertEquals(2, PrastaramEngine.expandSymmetricMarkerStrokes(quadrantStroke, DrawAxisMode.HORI).size)
        assertEquals(2, PrastaramEngine.expandSymmetricMarkerStrokes(quadrantStroke, DrawAxisMode.VERT).size)
        assertEquals(4, PrastaramEngine.expandSymmetricMarkerStrokes(quadrantStroke, DrawAxisMode.BOTH).size)
        assertEquals(8, PrastaramEngine.expandSymmetricMarkerStrokes(quadrantStroke, DrawAxisMode.EIGHT_X).size)

        // Stroke lying directly on X axis should deduplicate its horizontal reflection
        val onHorizontalAxis = listOf(GridPoint(0.2f, 0f), GridPoint(1.2f, 0f))
        assertEquals(1, PrastaramEngine.expandSymmetricMarkerStrokes(onHorizontalAxis, DrawAxisMode.HORI).size)
    }

    @Test
    fun refineMarkerStrokePointsRespectsDotClearanceToggle() {
        val centerDot = listOf(com.example.engine.DotCoord(0, 0))
        val rawThroughCenter = listOf(
            GridPoint(-1.2f, 0f),
            GridPoint(-1.195f, 0.002f), // jitter point filtered
            GridPoint(0f, 0f),
            GridPoint(1.2f, 0f)
        )
        val withClearance = PrastaramEngine.refineMarkerStrokePoints(
            rawPoints = rawThroughCenter,
            dots = centerDot,
            loopRadius = 0.45f,
            strokeWidthDp = 12f,
            dotClearanceEnabled = true
        )
        val clearanceR = PrastaramEngine.computeMarkerDotClearanceRadius(0.45f, 12f)
        assertTrue(withClearance.all { kotlin.math.hypot(it.x, it.y) >= clearanceR - 0.01f })

        val freeOverDots = PrastaramEngine.refineMarkerStrokePoints(
            rawPoints = rawThroughCenter,
            dots = centerDot,
            loopRadius = 0.45f,
            strokeWidthDp = 12f,
            dotClearanceEnabled = false
        )
        val minDistToCenter = (0 until freeOverDots.size - 1).minOf { i ->
            val a = freeOverDots[i]
            val b = freeOverDots[i + 1]
            segmentDistanceToPoint(a.x, a.y, b.x, b.y, 0f, 0f)
        }
        assertTrue("Expected free marker stroke to pass through origin, minDist=$minDistToCenter", minDistToCenter < 0.05f)
    }

    private fun segmentDistanceToPoint(
        ax: Float,
        ay: Float,
        bx: Float,
        by: Float,
        px: Float,
        py: Float
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-6f) return kotlin.math.hypot(px - ax, py - ay)
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + abx * t
        val cy = ay + aby * t
        return kotlin.math.hypot(px - cx, py - cy)
    }
}
