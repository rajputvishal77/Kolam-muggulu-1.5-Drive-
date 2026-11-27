package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamCatalog
import com.example.engine.FloralRangoliEngine
import com.example.engine.PointerSegmentMode
import com.example.engine.RangoliPlaybackMath
import com.example.engine.RangoliStage
import com.example.engine.RangoliStepKind
import com.example.engine.SharpEdgePathBuilder
import com.example.engine.SharpEdgeStrokeStyle
import com.example.engine.SharpPointerVertex
import com.example.engine.VertexJoinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharpEdgeRangoliEngineTest {

    @Test
    fun pointedPetalPreservesExactSharpCuspTip() {
        val baseLeft = Offset(-0.15f, 0f)
        val tip = Offset(0f, -0.60f)
        val baseRight = Offset(0.15f, 0f)

        val stroke = SharpEdgePathBuilder()
            .pointedPetal(baseLeft, tip, baseRight, bellyWidth = 0.2f)
            .build()

        assertEquals(2, stroke.segments.size)
        assertEquals(VertexJoinType.CUSP_SHARP, stroke.segments[0].endJoin)
        assertEquals(tip, stroke.segments[0].end)
        assertEquals(tip, stroke.segments[1].start)
        assertEquals(listOf(tip), stroke.cuspVertices)
        assertTrue(stroke.totalLength > 0.5f)
    }

    @Test
    fun pointerVerticesPreserveSharpCornerWithSmoothCurveMix() {
        val v0 = SharpPointerVertex(Offset(0f, 0f), PointerSegmentMode.SHARP_CORNER)
        val v1 = SharpPointerVertex(Offset(0.3f, -0.2f), PointerSegmentMode.SMOOTH_CURVE)
        val v2 = SharpPointerVertex(Offset(0.6f, -0.6f), PointerSegmentMode.SHARP_CORNER)
        val v3 = SharpPointerVertex(Offset(0.2f, 0f), PointerSegmentMode.SHARP_CORNER)

        val built = SharpEdgePathBuilder.buildFromPointerVertices(listOf(v0, v1, v2, v3))

        assertTrue(built.cuspVertices.contains(v2.position))
        assertTrue(built.cuspVertices.contains(v3.position))
        assertEquals(v0.position, built.pointAtFraction(0f))
        assertEquals(v3.position, built.pointAtFraction(1f))
    }

    @Test
    fun sharpStrokeStyleEnforcesCrispMiterAndWidthRange() {
        val style = SharpEdgeStrokeStyle()
        assertEquals(StrokeCap.Round, style.cap)
        assertEquals(StrokeJoin.Miter, style.join)
        assertTrue(style.strokeWidthDp in 2.2f..3.0f)
    }

    @Test
    fun sixPetalPointedRangoliMatchesExactFiveStageStepOrder() {
        val design = FloralRangoliEngine.buildSixPetalPointedRangoli()

        // Step 1 (2) + Step 2 (6) + Step 3 (6) + Step 4 (12) + Step 5 (5) = 31 atomic steps
        assertEquals(31, design.totalSteps)
        assertEquals(25, design.pulliDots.size)

        val byStage = design.steps.groupBy { it.stage }
        assertEquals(2, byStage[RangoliStage.CENTER_CORE]?.size)
        assertEquals(6, byStage[RangoliStage.INNER_PETALS]?.size)
        assertEquals(6, byStage[RangoliStage.INNER_ACCENTS]?.size)
        assertEquals(12, byStage[RangoliStage.OUTER_RING]?.size)
        assertEquals(5, byStage[RangoliStage.COLOR_FILLS]?.size)

        // Verify every color fill renders strictly underneath every white outline
        val maxFillLayer = design.steps
            .filter { it.kind == RangoliStepKind.COLOR_FILL }
            .maxOf { it.renderLayer }
        val minOutlineLayer = design.steps
            .filter { it.kind == RangoliStepKind.STROKE_OUTLINE }
            .minOf { it.renderLayer }
        assertTrue("Color fills must draw below crisp white outlines", maxFillLayer < minOutlineLayer)

        // Every petal and teardrop outline must record at least one sharp cusp vertex
        val pointedSteps = design.steps.filter {
            it.stage == RangoliStage.INNER_PETALS ||
                it.stage == RangoliStage.INNER_ACCENTS ||
                it.stage == RangoliStage.OUTER_RING
        }
        assertEquals(24, pointedSteps.size)
        pointedSteps.forEach { step ->
            assertTrue("Step ${step.id} must have a sharp cusp tip", step.paths.first().cuspVertices.isNotEmpty())
        }
    }

    @Test
    fun playbackStepForwardAndBackwardStayExact() {
        assertEquals(1f, RangoliPlaybackMath.stepForward(0f, 31), 1e-4f)
        assertEquals(2f, RangoliPlaybackMath.stepForward(1.4f, 31), 1e-4f)
        assertEquals(31f, RangoliPlaybackMath.stepForward(31f, 31), 1e-4f)
        assertEquals(1f, RangoliPlaybackMath.stepBackward(1.4f), 1e-4f)
        assertEquals(0f, RangoliPlaybackMath.stepBackward(1f), 1e-4f)
        assertEquals(0f, RangoliPlaybackMath.stepBackward(0f), 1e-4f)
    }

    @Test
    fun exploreCatalogIncludesFeaturedSharpEdgeRangoli() {
        val gallery = ExploreKolamCatalog.buildCuratedGallery()
        val rangoli = gallery.firstOrNull { it.isSharpEdgeRangoli }
        assertTrue(rangoli != null)
        assertEquals(ExploreCategory.RANGOLI, rangoli!!.category)
        assertTrue(rangoli.isFeatured)
    }
}
