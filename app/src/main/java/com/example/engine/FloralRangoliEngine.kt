package com.example.engine

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The 5 exact build stages for the 6-Petal Pointed Floral Rangoli.
 */
enum class RangoliStage(
    val stageNumber: Int,
    val shortTitle: String,
    val description: String
) {
    CENTER_CORE(
        stageNumber = 1,
        shortTitle = "1 · Center",
        description = "Center focal dot and circular ring"
    ),
    INNER_PETALS(
        stageNumber = 2,
        shortTitle = "2 · Inner Petals",
        description = "6 sequential sharp-tipped inner petals"
    ),
    INNER_ACCENTS(
        stageNumber = 3,
        shortTitle = "3 · Inner Accents",
        description = "6 nested pointed teardrop accents"
    ),
    OUTER_RING(
        stageNumber = 4,
        shortTitle = "4 · Outer Ring",
        description = "6 outer sharp-tipped petals and 6 outer teardrops"
    ),
    COLOR_FILLS(
        stageNumber = 5,
        shortTitle = "5 · Color Fills",
        description = "Smooth color fill layers under crisp white borders"
    )
}

enum class RangoliStepKind {
    FOCAL_DOT,
    STROKE_OUTLINE,
    COLOR_FILL
}

/**
 * Single atomic playback step inside a [FloralRangoliDesign].
 * Every individual petal, teardrop accent, ring, dot, and color fill layer is its own
 * distinct step so Play/Pause, Step Forward (>>), Step Back (<<), and Replay (↻)
 * step cleanly through every element.
 *
 * @param renderLayer Lower values draw first (color fills at layers 0..4), higher values
 *                    draw on top (crisp white outlines at layer 10, focal center dot at 12),
 *                    guaranteeing crisp white borders always remain clear above fills.
 */
data class RangoliStep(
    val stepIndex: Int,
    val id: String,
    val stage: RangoliStage,
    val title: String,
    val kind: RangoliStepKind,
    val paths: List<SharpEdgeStrokePath> = emptyList(),
    val dotCenter: Offset? = null,
    val dotRadiusNorm: Float = 0.042f,
    val fillColor: Color = Color.Transparent,
    val strokeColor: Color = Color(0xFFFAF9F6),
    val strokeStyle: SharpEdgeStrokeStyle = SharpEdgeStrokeStyle(strokeWidthDp = 2.6f),
    val renderLayer: Int = 10
)

/**
 * Complete data model for a pointed-edge floral Rangoli pattern, including
 * compatible radial pulli guide dots and sequential step definitions.
 */
data class FloralRangoliDesign(
    val id: String,
    val title: String,
    val subtitle: String,
    val pulliDots: List<Offset>,
    val steps: List<RangoliStep>
) {
    val totalSteps: Int get() = steps.size

    fun firstStepIndexForStage(stage: RangoliStage): Int =
        steps.indexOfFirst { it.stage == stage }.coerceAtLeast(0)
}

/**
 * Part 2: 6-Petal Pointed Floral Rangoli Design & Step Sequence Engine.
 *
 * Built directly on [SharpEdgePathBuilder] so every petal tip and teardrop accent tip
 * terminates in a true sharp cusp vertex (`CUSP_SHARP`) with zero corner rounding.
 */
object FloralRangoliEngine {

    private const val PETAL_COUNT = 6

    // Normalized radii (within [-1f, 1f] canvas space)
    private const val CENTER_RING_R = 0.165f
    private const val INNER_PETAL_TIP_R = 0.565f
    private const val INNER_ACCENT_BASE_R = 0.225f
    private const val INNER_ACCENT_TIP_R = 0.455f

    private const val OUTER_PETAL_BASE_R = 0.345f
    private const val OUTER_PETAL_TIP_R = 0.935f
    private const val OUTER_ACCENT_BASE_R = 0.525f
    private const val OUTER_ACCENT_TIP_R = 0.815f

    // Vibrant traditional Rangoli palette (fills draw beneath crisp white borders)
    val ColorCenterGold = Color(0xFFF59E0B)
    val ColorInnerPetalCrimson = Color(0xFFE11D48)
    val ColorInnerAccentMarigold = Color(0xFFFACC15)
    val ColorOuterPetalLotusViolet = Color(0xFF7C3AED)
    val ColorOuterAccentEmerald = Color(0xFF10B981)
    val ColorCrispChalkWhite = Color(0xFFFAF9F6)

    /**
     * Generates the complete 31-step **6-Petal Pointed Floral Rangoli** sequence:
     * - Step 1 (2 steps): Center focal dot + circular center ring.
     * - Step 2 (6 steps): 6 sequential sharp-tipped inner petals around the center ring.
     * - Step 3 (6 steps): 6 nested inner pointed teardrop accents.
     * - Step 4 (12 steps): 6 outer sharp-tipped petals + 6 outer pointed teardrop accents.
     * - Step 5 (5 steps): 5 smooth color-fill layers (center, inner petals, inner accents,
     *   outer petals, outer accents) rendered beneath the crisp white outlines.
     */
    fun buildSixPetalPointedRangoli(): FloralRangoliDesign {
        val steps = mutableListOf<RangoliStep>()
        var nextIdx = 0

        fun addStep(
            id: String,
            stage: RangoliStage,
            title: String,
            kind: RangoliStepKind,
            paths: List<SharpEdgeStrokePath> = emptyList(),
            dotCenter: Offset? = null,
            dotRadiusNorm: Float = 0.042f,
            fillColor: Color = Color.Transparent,
            strokeWidthDp: Float = 2.6f,
            renderLayer: Int = 10
        ) {
            steps.add(
                RangoliStep(
                    stepIndex = nextIdx++,
                    id = id,
                    stage = stage,
                    title = title,
                    kind = kind,
                    paths = paths,
                    dotCenter = dotCenter,
                    dotRadiusNorm = dotRadiusNorm,
                    fillColor = fillColor,
                    strokeColor = ColorCrispChalkWhite,
                    strokeStyle = SharpEdgeStrokeStyle(strokeWidthDp = strokeWidthDp),
                    renderLayer = renderLayer
                )
            )
        }

        // Pre-build reusable closed paths for both outline drawing and Step 5 color fills
        val centerRingPath = SharpEdgePathBuilder()
            .circle(center = Offset.Zero, radius = CENTER_RING_R, startAngleDeg = -90f, sweepAngleDeg = 360f)
            .build()

        val innerPetalOutlinePaths = mutableListOf<SharpEdgeStrokePath>()
        val innerPetalFillPaths = mutableListOf<SharpEdgeStrokePath>()
        val innerAccentPaths = mutableListOf<SharpEdgeStrokePath>()
        val outerPetalOutlinePaths = mutableListOf<SharpEdgeStrokePath>()
        val outerPetalFillPaths = mutableListOf<SharpEdgeStrokePath>()
        val outerAccentPaths = mutableListOf<SharpEdgeStrokePath>()

        for (k in 0 until PETAL_COUNT) {
            // Inner petals start at 12 o'clock (-90°) every 60°
            val innerAngleDeg = -90f + k * 60f
            val innerBaseLeft = polar(CENTER_RING_R, innerAngleDeg - 27f)
            val innerBaseRight = polar(CENTER_RING_R, innerAngleDeg + 27f)
            val innerTip = polar(INNER_PETAL_TIP_R, innerAngleDeg)

            innerPetalOutlinePaths.add(
                SharpEdgePathBuilder()
                    .pointedPetal(
                        baseLeft = innerBaseLeft,
                        tip = innerTip,
                        baseRight = innerBaseRight,
                        bellyWidth = 0.165f,
                        bellyPosition = 0.42f,
                        tipPinchFraction = 0.22f,
                        closeBase = false
                    )
                    .build()
            )
            innerPetalFillPaths.add(
                SharpEdgePathBuilder()
                    .pointedPetal(
                        baseLeft = innerBaseLeft,
                        tip = innerTip,
                        baseRight = innerBaseRight,
                        bellyWidth = 0.165f,
                        bellyPosition = 0.42f,
                        tipPinchFraction = 0.22f,
                        closeBase = true
                    )
                    .build()
            )

            // Inner pointed teardrop accent nested inside inner petal k
            val innerAccBase = polar(INNER_ACCENT_BASE_R, innerAngleDeg)
            val innerAccTip = polar(INNER_ACCENT_TIP_R, innerAngleDeg)
            innerAccentPaths.add(
                SharpEdgePathBuilder()
                    .pointedTeardrop(
                        base = innerAccBase,
                        tip = innerAccTip,
                        halfWidth = 0.068f,
                        bellyPosition = 0.34f,
                        tipPinchFraction = 0.24f
                    )
                    .build()
            )

            // Outer petals sit cleanly in the 30° valleys between inner petals
            val outerAngleDeg = -60f + k * 60f
            val outerBaseLeft = polar(OUTER_PETAL_BASE_R, outerAngleDeg - 28f)
            val outerBaseRight = polar(OUTER_PETAL_BASE_R, outerAngleDeg + 28f)
            val outerTip = polar(OUTER_PETAL_TIP_R, outerAngleDeg)

            outerPetalOutlinePaths.add(
                SharpEdgePathBuilder()
                    .pointedPetal(
                        baseLeft = outerBaseLeft,
                        tip = outerTip,
                        baseRight = outerBaseRight,
                        bellyWidth = 0.255f,
                        bellyPosition = 0.45f,
                        tipPinchFraction = 0.20f,
                        closeBase = false
                    )
                    .build()
            )
            outerPetalFillPaths.add(
                SharpEdgePathBuilder()
                    .pointedPetal(
                        baseLeft = outerBaseLeft,
                        tip = outerTip,
                        baseRight = outerBaseRight,
                        bellyWidth = 0.255f,
                        bellyPosition = 0.45f,
                        tipPinchFraction = 0.20f,
                        closeBase = true
                    )
                    .build()
            )

            // Outer pointed teardrop accent nested inside outer petal k
            val outerAccBase = polar(OUTER_ACCENT_BASE_R, outerAngleDeg)
            val outerAccTip = polar(OUTER_ACCENT_TIP_R, outerAngleDeg)
            outerAccentPaths.add(
                SharpEdgePathBuilder()
                    .pointedTeardrop(
                        base = outerAccBase,
                        tip = outerAccTip,
                        halfWidth = 0.082f,
                        bellyPosition = 0.34f,
                        tipPinchFraction = 0.23f
                    )
                    .build()
            )
        }

        // =========================================================================
        // STEP 1: Center focal dot + circular ring around the center
        // =========================================================================
        addStep(
            id = "step_1_center_dot",
            stage = RangoliStage.CENTER_CORE,
            title = "Center Focal Dot",
            kind = RangoliStepKind.FOCAL_DOT,
            dotCenter = Offset.Zero,
            dotRadiusNorm = 0.044f,
            renderLayer = 12
        )
        addStep(
            id = "step_1_center_ring",
            stage = RangoliStage.CENTER_CORE,
            title = "Center Circular Ring",
            kind = RangoliStepKind.STROKE_OUTLINE,
            paths = listOf(centerRingPath),
            strokeWidthDp = 2.8f,
            renderLayer = 11
        )

        // =========================================================================
        // STEP 2: 6 Sequential sharp-tipped inner petals around the center ring
        // =========================================================================
        innerPetalOutlinePaths.forEachIndexed { idx, petalPath ->
            addStep(
                id = "step_2_inner_petal_${idx + 1}",
                stage = RangoliStage.INNER_PETALS,
                title = "Inner Pointed Petal ${idx + 1} of 6",
                kind = RangoliStepKind.STROKE_OUTLINE,
                paths = listOf(petalPath),
                strokeWidthDp = 2.7f,
                renderLayer = 10
            )
        }

        // =========================================================================
        // STEP 3: 6 Inner pointed teardrop accents nested inside each inner petal
        // =========================================================================
        innerAccentPaths.forEachIndexed { idx, accentPath ->
            addStep(
                id = "step_3_inner_accent_${idx + 1}",
                stage = RangoliStage.INNER_ACCENTS,
                title = "Inner Teardrop Accent ${idx + 1} of 6",
                kind = RangoliStepKind.STROKE_OUTLINE,
                paths = listOf(accentPath),
                strokeWidthDp = 2.3f,
                renderLayer = 10
            )
        }

        // =========================================================================
        // STEP 4: Outer ring of 6 sharp-tipped petals + 6 nested outer teardrops
        // =========================================================================
        outerPetalOutlinePaths.forEachIndexed { idx, petalPath ->
            addStep(
                id = "step_4_outer_petal_${idx + 1}",
                stage = RangoliStage.OUTER_RING,
                title = "Outer Pointed Petal ${idx + 1} of 6",
                kind = RangoliStepKind.STROKE_OUTLINE,
                paths = listOf(petalPath),
                strokeWidthDp = 2.8f,
                renderLayer = 9
            )
        }
        outerAccentPaths.forEachIndexed { idx, accentPath ->
            addStep(
                id = "step_4_outer_accent_${idx + 1}",
                stage = RangoliStage.OUTER_RING,
                title = "Outer Teardrop Accent ${idx + 1} of 6",
                kind = RangoliStepKind.STROKE_OUTLINE,
                paths = listOf(accentPath),
                strokeWidthDp = 2.3f,
                renderLayer = 9
            )
        }

        // =========================================================================
        // STEP 5: Smooth Color Fill Layers (drawn underneath crisp white borders!)
        // =========================================================================
        // Note: renderLayer order ensures outer petals tuck naturally behind inner petals
        // and the center medallion sits cleanly on top of petal bases, while ALL white
        // outline steps sit at renderLayer 9..12 above every fill!
        addStep(
            id = "step_5_fill_center",
            stage = RangoliStage.COLOR_FILLS,
            title = "Color Fill · Center Saffron Disc",
            kind = RangoliStepKind.COLOR_FILL,
            paths = listOf(centerRingPath),
            fillColor = ColorCenterGold,
            renderLayer = 4
        )
        addStep(
            id = "step_5_fill_inner_petals",
            stage = RangoliStage.COLOR_FILLS,
            title = "Color Fill · Inner Hibiscus Petals",
            kind = RangoliStepKind.COLOR_FILL,
            paths = innerPetalFillPaths,
            fillColor = ColorInnerPetalCrimson,
            renderLayer = 2
        )
        addStep(
            id = "step_5_fill_inner_accents",
            stage = RangoliStage.COLOR_FILLS,
            title = "Color Fill · Inner Marigold Teardrops",
            kind = RangoliStepKind.COLOR_FILL,
            paths = innerAccentPaths,
            fillColor = ColorInnerAccentMarigold,
            renderLayer = 3
        )
        addStep(
            id = "step_5_fill_outer_petals",
            stage = RangoliStage.COLOR_FILLS,
            title = "Color Fill · Outer Lotus Violet Petals",
            kind = RangoliStepKind.COLOR_FILL,
            paths = outerPetalFillPaths,
            fillColor = ColorOuterPetalLotusViolet,
            renderLayer = 0
        )
        addStep(
            id = "step_5_fill_outer_accents",
            stage = RangoliStage.COLOR_FILLS,
            title = "Color Fill · Outer Emerald Teardrops",
            kind = RangoliStepKind.COLOR_FILL,
            paths = outerAccentPaths,
            fillColor = ColorOuterAccentEmerald,
            renderLayer = 1
        )

        // Radial pulli guide dot matrix aligned with the 6-petal geometry
        val pulliDots = buildRadialPulliMatrix()

        return FloralRangoliDesign(
            id = "rangoli_six_petal_pointed_floral",
            title = "6-Petal Pointed Floral Rangoli",
            subtitle = "31 Steps · Crisp Sharp-Tip Petals & Layered Color Fills",
            pulliDots = pulliDots,
            steps = steps
        )
    }

    /**
     * Radial pulli dot matrix aligned to the 6-fold floral axes:
     * 1 center + 6 inner ring anchors + 6 inner petal tips + 6 outer mid-points + 6 outer petal tips = 25 dots.
     */
    fun buildRadialPulliMatrix(): List<Offset> {
        val dots = mutableListOf(Offset.Zero)
        for (k in 0 until PETAL_COUNT) {
            val innerDeg = -90f + k * 60f
            val outerDeg = -60f + k * 60f
            dots.add(polar(CENTER_RING_R, innerDeg))
            dots.add(polar(INNER_PETAL_TIP_R, innerDeg))
            dots.add(polar(OUTER_ACCENT_BASE_R, outerDeg))
            dots.add(polar(OUTER_PETAL_TIP_R, outerDeg))
        }
        return dots
    }

    private fun polar(radius: Float, angleDeg: Float): Offset {
        val rad = angleDeg * (PI / 180.0)
        return Offset(
            (radius * cos(rad)).toFloat(),
            (radius * sin(rad)).toFloat()
        )
    }
}

/**
 * Pure step-playback helper math shared by the Compose player and JVM unit tests.
 */
object RangoliPlaybackMath {
    fun stepForward(currentStepFloat: Float, totalSteps: Int): Float {
        if (totalSteps <= 0) return 0f
        val next = kotlin.math.floor(currentStepFloat + 0.001f) + 1f
        return next.coerceAtMost(totalSteps.toFloat())
    }

    fun stepBackward(currentStepFloat: Float): Float {
        val prev = kotlin.math.ceil(currentStepFloat - 0.001f) - 1f
        return prev.coerceAtLeast(0f)
    }

    fun stepProgressForIndex(currentStepFloat: Float, stepIndex: Int): Float =
        (currentStepFloat - stepIndex.toFloat()).coerceIn(0f, 1f)
}
