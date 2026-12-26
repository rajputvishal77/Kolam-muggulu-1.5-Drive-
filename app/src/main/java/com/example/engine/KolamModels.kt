package com.example.engine

import java.math.BigInteger
import kotlin.math.abs

/**
 * Exact 2x integer coordinate for a Pulli dot.
 * In world/grid units, worldX = x2 / 2f, worldY = y2 / 2f.
 * Adjacent orthogonal Pulli dots have |dx2| + |dy2| == 2.
 */
data class DotCoord(val x2: Int, val y2: Int) {
    val worldX: Float get() = x2 / 2f
    val worldY: Float get() = y2 / 2f
}

/**
 * Diagonal crossing state for a Red Dot cell-center gate inside a 2×2 square of Pulli dots.
 *
 * - [NONE]: no diagonal crossing (default closed red dot).
 * - [MAIN]: `\` diagonal connecting top-left and bottom-right Pulli dots through the red dot.
 * - [ANTI]: `/` diagonal connecting top-right and bottom-left Pulli dots through the red dot.
 * - [BOTH]: `×` both diagonals crossing through the red dot.
 */
enum class DiagonalGateMode(val label: String) {
    NONE("Off"),
    MAIN("Main \\"),
    ANTI("Anti /"),
    BOTH("Cross ×");

    fun next(): DiagonalGateMode = when (this) {
        NONE -> MAIN
        MAIN -> ANTI
        ANTI -> BOTH
        BOTH -> NONE
    }
}

/**
 * Exact integer coordinate for an internal diamond gate midpoint between two adjacent Pulli dots,
 * or a Red Dot cell-center diagonal crossing gate inside a 2×2 square of Pulli dots.
 *
 * Orthogonal neighbors store 2x lattice midpoints (`x2, y2`, world = `x2/2, y2/2`).
 * Staggered (Idai Pulli) diagonal neighbors store 4x lattice midpoints biased by [STAGGERED_ORIGIN].
 * Diagonal cell-center gates store 2x lattice cell centers biased by [DIAGONAL_MAIN_ORIGIN] (`\`)
 * or [DIAGONAL_ANTI_ORIGIN] (`/`) so all gate types remain 100% compatible with existing
 * integer `(x2, y2)` storage, Room DB, JSON, and cloud backups.
 */
data class GateCoord(val x2: Int, val y2: Int) {
    val isDiagonalAnti: Boolean get() = x2 >= DIAGONAL_ANTI_THRESHOLD && y2 >= DIAGONAL_ANTI_THRESHOLD
    val isDiagonalMain: Boolean get() = !isDiagonalAnti && x2 >= DIAGONAL_MAIN_THRESHOLD && y2 >= DIAGONAL_MAIN_THRESHOLD
    val isDiagonal: Boolean get() = isDiagonalMain || isDiagonalAnti
    val isStaggered: Boolean get() = !isDiagonal && x2 >= STAGGERED_THRESHOLD && y2 >= STAGGERED_THRESHOLD

    val cellX2: Int
        get() = when {
            isDiagonalAnti -> x2 - DIAGONAL_ANTI_ORIGIN
            isDiagonalMain -> x2 - DIAGONAL_MAIN_ORIGIN
            else -> x2
        }
    val cellY2: Int
        get() = when {
            isDiagonalAnti -> y2 - DIAGONAL_ANTI_ORIGIN
            isDiagonalMain -> y2 - DIAGONAL_MAIN_ORIGIN
            else -> y2
        }

    val rawX4: Int
        get() = when {
            isDiagonal -> cellX2 * 2
            isStaggered -> x2 - STAGGERED_ORIGIN
            else -> x2 * 2
        }
    val rawY4: Int
        get() = when {
            isDiagonal -> cellY2 * 2
            isStaggered -> y2 - STAGGERED_ORIGIN
            else -> y2 * 2
        }
    val worldX: Float get() = rawX4 / 4f
    val worldY: Float get() = rawY4 / 4f
    val defaultOpen: Boolean get() = !isStaggered && !isDiagonal

    private fun flippedDiagonal(nx2: Int, ny2: Int): GateCoord =
        if (isDiagonalMain) diagonalAnti(nx2, ny2) else diagonalMain(nx2, ny2)

    private fun sameDiagonal(nx2: Int, ny2: Int): GateCoord =
        if (isDiagonalMain) diagonalMain(nx2, ny2) else diagonalAnti(nx2, ny2)

    fun mirrorX(): GateCoord = when {
        isDiagonal -> flippedDiagonal(-cellX2, cellY2)
        isStaggered -> staggered(-rawX4, rawY4)
        else -> GateCoord(-x2, y2)
    }

    fun mirrorY(): GateCoord = when {
        isDiagonal -> flippedDiagonal(cellX2, -cellY2)
        isStaggered -> staggered(rawX4, -rawY4)
        else -> GateCoord(x2, -y2)
    }

    fun mirrorBoth(): GateCoord = when {
        isDiagonal -> sameDiagonal(-cellX2, -cellY2)
        isStaggered -> staggered(-rawX4, -rawY4)
        else -> GateCoord(-x2, -y2)
    }

    fun swapXY(): GateCoord = when {
        isDiagonal -> sameDiagonal(cellY2, cellX2)
        isStaggered -> staggered(rawY4, rawX4)
        else -> GateCoord(y2, x2)
    }

    fun rotateQuarterTurnsCw(turns: Int): GateCoord = when (((turns % 4) + 4) % 4) {
        1 -> when {
            isDiagonal -> flippedDiagonal(-cellY2, cellX2)
            isStaggered -> staggered(-rawY4, rawX4)
            else -> GateCoord(-y2, x2)
        }
        2 -> mirrorBoth()
        3 -> when {
            isDiagonal -> flippedDiagonal(cellY2, -cellX2)
            isStaggered -> staggered(rawY4, -rawX4)
            else -> GateCoord(y2, -x2)
        }
        else -> this
    }

    companion object {
        const val STAGGERED_ORIGIN: Int = 1_000_000
        const val DIAGONAL_MAIN_ORIGIN: Int = 2_000_000
        const val DIAGONAL_ANTI_ORIGIN: Int = 3_000_000
        private const val STAGGERED_THRESHOLD: Int = 500_000
        private const val DIAGONAL_MAIN_THRESHOLD: Int = 1_500_000
        private const val DIAGONAL_ANTI_THRESHOLD: Int = 2_500_000

        fun staggered(x4: Int, y4: Int): GateCoord =
            GateCoord(STAGGERED_ORIGIN + x4, STAGGERED_ORIGIN + y4)

        fun diagonalMain(cx2: Int, cy2: Int): GateCoord =
            GateCoord(DIAGONAL_MAIN_ORIGIN + cx2, DIAGONAL_MAIN_ORIGIN + cy2)

        fun diagonalAnti(cx2: Int, cy2: Int): GateCoord =
            GateCoord(DIAGONAL_ANTI_ORIGIN + cx2, DIAGONAL_ANTI_ORIGIN + cy2)
    }
}

data class GateSite(
    val coord: GateCoord,
    val dotA: DotCoord,
    val dotB: DotCoord,
    val isHorizontalNeighbors: Boolean, // true if dotA and dotB differ horizontally (vertical wall)
    val isStaggered: Boolean = false,
    val isRowStaggered: Boolean = false // true if dotA (ax2, ay2) connects to dotB (ax2 ± 1, ay2 + 2)
)

/**
 * A Red Dot diagonal cross gate located at the center `(cellX2, cellY2)` of a 2×2 square of Pulli dots.
 */
data class DiagonalGateSite(
    val cellX2: Int,
    val cellY2: Int,
    val topLeft: DotCoord,
    val topRight: DotCoord,
    val bottomLeft: DotCoord,
    val bottomRight: DotCoord
) {
    val mainCoord: GateCoord get() = GateCoord.diagonalMain(cellX2, cellY2)
    val antiCoord: GateCoord get() = GateCoord.diagonalAnti(cellX2, cellY2)
    val worldX: Float get() = cellX2 / 2f
    val worldY: Float get() = cellY2 / 2f
}

data class GridPoint(val x: Float, val y: Float)

enum class GridFamily(val label: String) {
    SQUARE("Square"),
    DIAMOND("Diamond"),
    ROW_SEQUENCE("Row Seq"),
    CUSTOM("Custom")
}

enum class SymmetryClass(val label: String) {
    NONE("None"),
    MIRROR("Mirror"),
    C2("C2 (180°)"),
    C4("C4 (90°)"),
    D4("D4 (8-Way)")
}

enum class DrawAxisMode(val label: String) {
    NIL("Nil"),
    HORI("Hori"),
    VERT("Vert"),
    BOTH("Both"),
    EIGHT_X("8x")
}

enum class DotShape(val label: String) {
    CIRCLE("Circle"),
    RING("Ring"),
    DIAMOND("Diamond"),
    CROSS("Cross")
}

enum class KolamColorMode(val label: String) {
    FESTIVAL("Festival"),
    SINGLE_BRUSH("Brush")
}

enum class StepDivisionMode(val label: String) {
    DIVIDE_EACH_STROKE("Divide Each Stroke"),
    DIVIDE_FULL_DESIGN("Divide Full Design")
}

enum class FloorScaleUnit(val label: String, val unitMultiplier: Float, val suffix: String) {
    FT_1("1 ft", 1.0f, "ft"),
    FT_HALF("0.5 ft", 0.5f, "ft"),
    CM_1("1 cm", 1.0f, "cm"),
    CM_5("5 cm", 5.0f, "cm"),
    CM_10("10 cm", 10.0f, "cm"),
    CM_15("15 cm", 15.0f, "cm"),
    IN_1("1 in", 1.0f, "in"),
    IN_6("6 in", 6.0f, "in")
}

enum class FloorAlignmentMode(val label: String) {
    SQUARE_EQUALS_DOT_STEP("1 Square = 1 Dot Step"),
    FIT_KOLAM_TO_PLACE("Fit Kolam to Place")
}

enum class BoxPreset(val label: String, val gridExtent: Float?) {
    FREE("Free Square", null),
    DOT_3X3("3×3", 3.4f),
    DOT_5X5("5×5", 5.4f),
    DOT_7X7("7×7", 7.4f)
}

enum class SplatterShape(val label: String) {
    DOTS("Dots"),
    GRAINS("Grains"),
    DIAMONDS("Diamonds"),
    STARS("Stars"),
    RINGS("Rings"),
    PETALS("Lotus Petals"),
    SPARKLES("Sparkles"),
    CONFETTI("Gold Flakes"),
    SWIRLS("Swirls"),
    HEARTS("Hearts")
}

enum class SplatterColorSource(val label: String) {
    MATCH_BRUSH("Brush"),
    RICE_WHITE("Rice White"),
    ROSE_ACCENT("Lotus Rose"),
    GOLD_KUMKUM("Gold & Red"),
    HOLI_RAINBOW("Rangoli Mix"),
    PEACOCK_TEAL("Peacock Teal"),
    DIYA_EMBER("Diya Glow")
}

enum class SplatterGravity(val label: String, val factor: Float) {
    NONE("Float", 0f),
    SUBTLE("Soft", 0.45f),
    MEDIUM("Drop", 1.0f)
}

data class SplatterStyleConfig(
    val presetId: String = "fine_podi",
    val shape: SplatterShape = SplatterShape.GRAINS,
    val colorSource: SplatterColorSource = SplatterColorSource.RICE_WHITE,
    val dropletCount: Int = 7,
    val spreadDp: Float = 16f,
    val sizeDp: Float = 1.6f,
    val durationMs: Long = 380L,
    val gravity: SplatterGravity = SplatterGravity.SUBTLE,
    val showRing: Boolean = false,
    val trailEnabled: Boolean = false
)

data class SplatterPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val config: SplatterStyleConfig
)

val BuiltInSplatterPresets: List<SplatterPreset> = listOf(
    SplatterPreset(
        id = "fine_podi",
        name = "Fine Kolam Podi",
        subtitle = "Crisp, delicate rice-flour grains",
        config = SplatterStyleConfig(
            presetId = "fine_podi",
            shape = SplatterShape.GRAINS,
            colorSource = SplatterColorSource.RICE_WHITE,
            dropletCount = 7,
            spreadDp = 16f,
            sizeDp = 1.6f,
            durationMs = 380L,
            gravity = SplatterGravity.SUBTLE,
            showRing = false,
            trailEnabled = false
        )
    ),
    SplatterPreset(
        id = "minimal_mist",
        name = "Minimal Mist",
        subtitle = "Ultra-light dust puff on tap",
        config = SplatterStyleConfig(
            presetId = "minimal_mist",
            shape = SplatterShape.DOTS,
            colorSource = SplatterColorSource.MATCH_BRUSH,
            dropletCount = 5,
            spreadDp = 12f,
            sizeDp = 1.2f,
            durationMs = 280L,
            gravity = SplatterGravity.NONE,
            showRing = false,
            trailEnabled = false
        )
    ),
    SplatterPreset(
        id = "lotus_bloom",
        name = "Lotus Bloom",
        subtitle = "Floating temple petals & rose glow",
        config = SplatterStyleConfig(
            presetId = "lotus_bloom",
            shape = SplatterShape.PETALS,
            colorSource = SplatterColorSource.ROSE_ACCENT,
            dropletCount = 10,
            spreadDp = 26f,
            sizeDp = 2.4f,
            durationMs = 520L,
            gravity = SplatterGravity.NONE,
            showRing = true,
            trailEnabled = true
        )
    ),
    SplatterPreset(
        id = "rangoli_holi",
        name = "Rangoli Prism",
        subtitle = "Festive multicolor sparkles & glide",
        config = SplatterStyleConfig(
            presetId = "rangoli_holi",
            shape = SplatterShape.SPARKLES,
            colorSource = SplatterColorSource.HOLI_RAINBOW,
            dropletCount = 12,
            spreadDp = 28f,
            sizeDp = 2.5f,
            durationMs = 540L,
            gravity = SplatterGravity.SUBTLE,
            showRing = true,
            trailEnabled = true
        )
    ),
    SplatterPreset(
        id = "diya_embers",
        name = "Diya Embers",
        subtitle = "Warm golden flakes drifting softly",
        config = SplatterStyleConfig(
            presetId = "diya_embers",
            shape = SplatterShape.CONFETTI,
            colorSource = SplatterColorSource.DIYA_EMBER,
            dropletCount = 11,
            spreadDp = 24f,
            sizeDp = 2.3f,
            durationMs = 500L,
            gravity = SplatterGravity.SUBTLE,
            showRing = false,
            trailEnabled = true
        )
    ),
    SplatterPreset(
        id = "peacock_swirl",
        name = "Peacock Swirl",
        subtitle = "Emerald & teal ribbons with ring",
        config = SplatterStyleConfig(
            presetId = "peacock_swirl",
            shape = SplatterShape.SWIRLS,
            colorSource = SplatterColorSource.PEACOCK_TEAL,
            dropletCount = 9,
            spreadDp = 24f,
            sizeDp = 2.4f,
            durationMs = 520L,
            gravity = SplatterGravity.NONE,
            showRing = true,
            trailEnabled = false
        )
    ),
    SplatterPreset(
        id = "petal_spark",
        name = "Petal Spark",
        subtitle = "Diamond & lotus rose accents",
        config = SplatterStyleConfig(
            presetId = "petal_spark",
            shape = SplatterShape.DIAMONDS,
            colorSource = SplatterColorSource.ROSE_ACCENT,
            dropletCount = 9,
            spreadDp = 22f,
            sizeDp = 2.0f,
            durationMs = 460L,
            gravity = SplatterGravity.SUBTLE,
            showRing = true,
            trailEnabled = false
        )
    ),
    SplatterPreset(
        id = "festival_spray",
        name = "Festival Spray",
        subtitle = "Vibrant turmeric & kumkum stars",
        config = SplatterStyleConfig(
            presetId = "festival_spray",
            shape = SplatterShape.STARS,
            colorSource = SplatterColorSource.GOLD_KUMKUM,
            dropletCount = 12,
            spreadDp = 28f,
            sizeDp = 2.4f,
            durationMs = 560L,
            gravity = SplatterGravity.MEDIUM,
            showRing = true,
            trailEnabled = true
        )
    )
)

data class LoopHandleKey(
    val dotX2: Int,
    val dotY2: Int,
    val gateX2: Int,
    val gateY2: Int
)

data class LoopHandleInfo(
    val key: LoopHandleKey,
    val dot: DotCoord,
    val basePoint: GridPoint,
    val currentPoint: GridPoint,
    val isPulled: Boolean
)

data class KolamLoop(
    val vertices: List<GridPoint>,
    val sampledPoints: List<GridPoint>,
    val cumulativeLengths: FloatArray,
    val arcLength: Float,
    val signedArea: Float,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val colorIndex: Int,
    val vertexCurvatures: List<Float> = emptyList()
) {
    val absArea: Float get() = abs(signedArea)
}

enum class DrawCanvasTool(val label: String) {
    WEAVE("Weave"),
    MARKER("Marker"),
    PAN("Pan")
}

enum class MarkerBrushStyle(val label: String, val shortLabel: String) {
    INK("Tapered Ink", "Ink"),
    CHALK("Rice Chalk", "Chalk"),
    CALLIGRAPHY("Calligraphy", "Nib"),
    HIGHLIGHTER("Glow Ribbon", "Glow");

    companion object {
        fun fromName(name: String?): MarkerBrushStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: INK
    }
}

enum class MarkerTipPreset(
    val label: String,
    val shortLabel: String,
    val widthDp: Float,
    val description: String,
    val brushStyle: MarkerBrushStyle = MarkerBrushStyle.INK,
    val defaultOpacity: Float = 1f
) {
    FINE("Fine Ink", "Ink", 6f, "Velocity-tapered 6dp detail pen", MarkerBrushStyle.INK, 1f),
    CHALK("Rice Chalk", "Chalk", 12f, "Textured 12dp rice-flour stroke", MarkerBrushStyle.CHALK, 0.96f),
    CALLIGRAPHY("Calligraphy", "Nib", 14f, "Angled chisel-nib ribbon pen", MarkerBrushStyle.CALLIGRAPHY, 1f),
    HIGHLIGHTER("Glow Ribbon", "Glow", 16f, "Translucent luminous accent stroke", MarkerBrushStyle.HIGHLIGHTER, 0.56f),
    BOLD("Bold Brush", "Bold", 18f, "Expressive 18dp tapered brush", MarkerBrushStyle.INK, 1f);

    companion object {
        fun nearestForWidth(widthDp: Float): MarkerTipPreset =
            entries.minByOrNull { kotlin.math.abs(it.widthDp - widthDp) } ?: CHALK
    }
}

data class FreehandMarkerStroke(
    val points: List<GridPoint>,
    val colorHex: String = "#FDE047",
    val widthDp: Float = 11f,
    val isClosed: Boolean = false,
    val brushStyle: MarkerBrushStyle = MarkerBrushStyle.INK,
    val opacity: Float = 1f
)

data class SampledMarkerStroke(
    val sampledPoints: List<GridPoint>,
    val cumulativeLengths: FloatArray,
    val arcLength: Float,
    val colorHex: String,
    val widthDp: Float,
    val isClosed: Boolean = false,
    val brushStyle: MarkerBrushStyle = MarkerBrushStyle.INK,
    val opacity: Float = 1f
)

data class KolamGeometry(
    val loops: List<KolamLoop>,
    val gateSites: List<GateSite>,
    val totalLength: Float,
    val totalArea: Float,
    val loopCount: Int,
    val pingalaIndex: BigInteger,
    val totalCombinations: BigInteger,
    val symmetrySupport: List<SymmetryClass>,
    val minX: Float,
    val maxX: Float,
    val minY: Float,
    val maxY: Float,
    val loopHandles: List<LoopHandleInfo> = emptyList(),
    val markerStrokeMetrics: List<SampledMarkerStroke> = emptyList(),
    val markerTotalLength: Float = 0f,
    val diagonalGateSites: List<DiagonalGateSite> = emptyList()
) {
    val combinedDrawLength: Float
        get() = totalLength + markerTotalLength
}

data class KolamDesign(
    val id: Long = 0L,
    val name: String = "3×3 Brahma Mudichu",
    val description: String = "1-Stroke Sikku Kolam",
    val family: GridFamily = GridFamily.SQUARE,
    val formula: String = "3×3",
    val squareRows: Int = 3,
    val squareCols: Int = 3,
    val diamondPeak: Int = 5,
    val rowSequenceText: String = "1-3-3-1",
    val dots: List<DotCoord>,
    val openGates: Map<GateCoord, Boolean>,
    val freehandStrokes: List<List<GridPoint>> = emptyList(),
    val markerStrokes: List<FreehandMarkerStroke> = emptyList(),
    val vertexOffsets: Map<LoopHandleKey, GridPoint> = emptyMap(),
    val curvature: Float = 0.88f,
    val loopRadius: Float = 0.45f,
    val strokeWidth: Float = 4.2f,
    val colorMode: KolamColorMode = KolamColorMode.FESTIVAL,
    val brushColorHex: String = "#F8FAFC",
    val rotationDegrees: Float = 0f,
    val chalkGlow: Boolean = true,
    val hideAutoWeave: Boolean = false,
    val isFavorite: Boolean = false,
    val isPreloaded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val cloudSyncId: String = ""
) {
    val resolvedMarkerStrokes: List<FreehandMarkerStroke>
        get() = if (markerStrokes.isNotEmpty()) {
            markerStrokes
        } else {
            freehandStrokes.map { pts ->
                FreehandMarkerStroke(
                    points = pts,
                    colorHex = brushColorHex,
                    widthDp = 8f
                )
            }
        }
}

data class DotPreset(
    val id: Long = 0L,
    val name: String,
    val family: GridFamily,
    val formula: String,
    val dots: List<DotCoord>,
    val createdAt: Long = System.currentTimeMillis()
)
