package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Drawing color palette mode:
 * - [STUDIO_PLATTER]: Curated traditional & modern Kolam color platters (Festival, Rice Flour, Temple, Peacock, Lotus, Moonlight).
 * - [NEW_PALETTE]: Fresh, high-clarity modern single-brush and multi-color drawing swatches.
 * - [OPPOSITE_TO_THEME]: Automatically picks high-contrast stroke and dot colors opposite
 *   to the active theme's light or dark surface luminance.
 */
enum class DrawingPaletteMode(val label: String, val shortLabel: String = label) {
    STUDIO_PLATTER("Theme Platter", "Platter"),
    NEW_PALETTE("New Palette", "Swatches"),
    OPPOSITE_TO_THEME("Opposite to Theme", "Opposite");

    companion object {
        fun fromStorageKey(key: String?): DrawingPaletteMode =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: NEW_PALETTE
    }
}

data class DrawingColorSwatch(
    val name: String,
    val hex: String
) {
    val color: Color get() = parseHexColor(hex, Color(0xFF2563EB))
}

/**
 * Curated Kolam drawing color platter (stroke cycle + coordinated Pulli dot color).
 */
data class KolamColorPlatter(
    val id: String,
    val name: String,
    val subtitle: String,
    val strokeHexes: List<String>,
    val dotHex: String
) {
    val strokeColors: List<Color> get() = strokeHexes.map { parseHexColor(it) }
    val dotColor: Color get() = parseHexColor(dotHex, Color(0xFF94A3B8))
}

val StudioKolamPlatters: List<KolamColorPlatter> = listOf(
    KolamColorPlatter(
        id = "festival_rangoli",
        name = "Festival Rangoli",
        subtitle = "Vibrant Pongal & Diwali powder cycle",
        strokeHexes = listOf("#F97316", "#EC4899", "#FACC15", "#10B981", "#38BDF8", "#A855F7"),
        dotHex = "#FDE68A"
    ),
    KolamColorPlatter(
        id = "rice_flour_classic",
        name = "Rice Flour Chalk",
        subtitle = "Pure morning courtyard Kavi & white",
        strokeHexes = listOf("#F8FAFC", "#E2E8F0", "#FEF3C7", "#FCA5A5"),
        dotHex = "#CBD5E1"
    ),
    KolamColorPlatter(
        id = "temple_kumkum",
        name = "Temple Kumkum",
        subtitle = "Vermilion, turmeric haldi & sandalwood",
        strokeHexes = listOf("#DC2626", "#F59E0B", "#EA580C", "#FEF08A", "#991B1B"),
        dotHex = "#FBBF24"
    ),
    KolamColorPlatter(
        id = "peacock_sanctuary",
        name = "Peacock Jewel",
        subtitle = "Iridescent teal, cobalt & emerald",
        strokeHexes = listOf("#0D9488", "#06B6D4", "#2563EB", "#10B981", "#6366F1"),
        dotHex = "#5EEAD4"
    ),
    KolamColorPlatter(
        id = "lotus_dawn",
        name = "Lotus Dawn",
        subtitle = "Rose petals, coral blush & twilight plum",
        strokeHexes = listOf("#DB2777", "#F43F5E", "#FB7185", "#C084FC", "#F59E0B"),
        dotHex = "#F9A8D4"
    ),
    KolamColorPlatter(
        id = "orion_midnight",
        name = "Orion Luminous",
        subtitle = "Electric indigo, neon lime & cyan",
        strokeHexes = listOf("#7478F8", "#CCFE82", "#38BDF8", "#C084FC", "#34D399"),
        dotHex = "#C0C1FF"
    )
)

fun findKolamPlatter(id: String?): KolamColorPlatter =
    StudioKolamPlatters.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: StudioKolamPlatters.first()

/**
 * Fresh, high-clarity modern drawing palette swatches.
 */
val NewDrawingSwatches: List<DrawingColorSwatch> = listOf(
    DrawingColorSwatch("Cobalt", "#2563EB"),
    DrawingColorSwatch("Teal", "#0D9488"),
    DrawingColorSwatch("Emerald", "#10B981"),
    DrawingColorSwatch("Cyan", "#06B6D4"),
    DrawingColorSwatch("Violet", "#7C3AED"),
    DrawingColorSwatch("Magenta", "#DB2777"),
    DrawingColorSwatch("Crimson", "#DC2626"),
    DrawingColorSwatch("Coral", "#EA580C"),
    DrawingColorSwatch("Amber", "#D97706"),
    DrawingColorSwatch("Lime", "#65A30D"),
    DrawingColorSwatch("Crisp White", "#F8FAFC"),
    DrawingColorSwatch("Obsidian Ink", "#18181B")
)

/**
 * High-visibility bold marker ink swatches for Freehand Marker Pen drawing on Studio grids.
 */
val MarkerPenSwatches: List<DrawingColorSwatch> = listOf(
    DrawingColorSwatch("Sun Yellow", "#FDE047"),
    DrawingColorSwatch("Kumkum Red", "#EF4444"),
    DrawingColorSwatch("Royal Blue", "#2563EB"),
    DrawingColorSwatch("Emerald", "#10B981"),
    DrawingColorSwatch("Magenta", "#EC4899"),
    DrawingColorSwatch("Marigold", "#F97316"),
    DrawingColorSwatch("Violet", "#7C3AED"),
    DrawingColorSwatch("Obsidian", "#18181B"),
    DrawingColorSwatch("Chalk White", "#F8FAFC")
)

/**
 * Default multi-color stroke cycle for the New Palette.
 */
val NewPaletteStrokeHexes: List<String> = listOf(
    "#2563EB", // Cobalt
    "#0D9488", // Teal
    "#EA580C", // Coral
    "#7C3AED", // Violet
    "#10B981", // Emerald
    "#DB2777"  // Magenta
)

val NewPaletteStrokeColors: List<Color> = NewPaletteStrokeHexes.map { parseHexColor(it) }

/**
 * High-contrast colors used when [DrawingPaletteMode.OPPOSITE_TO_THEME] is active.
 */
object OppositeToThemeColors {
    // On a light surface (luminance > 0.5) -> deep dark ink strokes for crisp visibility
    const val LIGHT_SURFACE_PRIMARY_HEX = "#14151F"
    val LIGHT_SURFACE_STROKE_HEXES = listOf("#14151F", "#1E293B", "#1E1B4B", "#0F172A")
    const val LIGHT_SURFACE_DOT_HEX = "#334155"

    // On a dark surface (luminance <= 0.5) -> bright luminous chalk strokes for crisp visibility
    const val DARK_SURFACE_PRIMARY_HEX = "#F8FAFC"
    val DARK_SURFACE_STROKE_HEXES = listOf("#F8FAFC", "#E2E8F0", "#F1F5F9", "#FFFFFF")
    const val DARK_SURFACE_DOT_HEX = "#CBD5E1"

    fun primaryStrokeHex(isLightSurface: Boolean): String =
        if (isLightSurface) LIGHT_SURFACE_PRIMARY_HEX else DARK_SURFACE_PRIMARY_HEX

    fun primaryStrokeColor(isLightSurface: Boolean): Color =
        parseHexColor(primaryStrokeHex(isLightSurface))

    fun strokeColors(isLightSurface: Boolean): List<Color> =
        (if (isLightSurface) LIGHT_SURFACE_STROKE_HEXES else DARK_SURFACE_STROKE_HEXES)
            .map { parseHexColor(it) }

    fun dotHex(isLightSurface: Boolean): String =
        if (isLightSurface) LIGHT_SURFACE_DOT_HEX else DARK_SURFACE_DOT_HEX

    fun dotColor(isLightSurface: Boolean): Color =
        parseHexColor(dotHex(isLightSurface))
}

/**
 * Resolves the active multi-color stroke list given [mode], active theme surface luminance,
 * and optional selected studio platter id.
 */
fun resolveActiveStrokeColors(
    mode: DrawingPaletteMode,
    surfaceColor: Color,
    platterId: String = StudioKolamPlatters.first().id
): List<Color> {
    return when (mode) {
        DrawingPaletteMode.STUDIO_PLATTER -> findKolamPlatter(platterId).strokeColors
        DrawingPaletteMode.NEW_PALETTE -> NewPaletteStrokeColors
        DrawingPaletteMode.OPPOSITE_TO_THEME -> {
            OppositeToThemeColors.strokeColors(isLightSurface = surfaceColor.luminance() > 0.5f)
        }
    }
}

/**
 * Resolves the active single-brush color given [mode], active theme surface luminance,
 * and the user's selected brush hex.
 */
fun resolveActiveBrushColor(
    mode: DrawingPaletteMode,
    surfaceColor: Color,
    brushColorHex: String,
    platterId: String = StudioKolamPlatters.first().id
): Color {
    return when (mode) {
        DrawingPaletteMode.STUDIO_PLATTER -> findKolamPlatter(platterId).strokeColors.first()
        DrawingPaletteMode.NEW_PALETTE -> parseHexColor(brushColorHex, NewDrawingSwatches.first().color)
        DrawingPaletteMode.OPPOSITE_TO_THEME -> {
            OppositeToThemeColors.primaryStrokeColor(isLightSurface = surfaceColor.luminance() > 0.5f)
        }
    }
}

/**
 * Resolves the active single-brush hex string given [mode], active theme surface luminance,
 * and the user's selected brush hex.
 */
fun resolveActiveBrushHex(
    mode: DrawingPaletteMode,
    surfaceColor: Color,
    brushColorHex: String,
    platterId: String = StudioKolamPlatters.first().id
): String {
    return when (mode) {
        DrawingPaletteMode.STUDIO_PLATTER -> findKolamPlatter(platterId).strokeHexes.first()
        DrawingPaletteMode.NEW_PALETTE -> brushColorHex
        DrawingPaletteMode.OPPOSITE_TO_THEME -> {
            OppositeToThemeColors.primaryStrokeHex(isLightSurface = surfaceColor.luminance() > 0.5f)
        }
    }
}

/**
 * Resolves the Pulli dot color given [mode], active theme surface luminance, and saved dot hex.
 */
fun resolveActiveDotColor(
    mode: DrawingPaletteMode,
    surfaceColor: Color,
    dotColorHex: String,
    platterId: String = StudioKolamPlatters.first().id,
    syncPlatterDot: Boolean = true
): Color {
    return when (mode) {
        DrawingPaletteMode.STUDIO_PLATTER -> {
            if (syncPlatterDot) findKolamPlatter(platterId).dotColor
            else parseHexColor(dotColorHex, Color(0xFF94A3B8))
        }
        DrawingPaletteMode.NEW_PALETTE -> parseHexColor(dotColorHex, Color(0xFF94A3B8))
        DrawingPaletteMode.OPPOSITE_TO_THEME -> {
            OppositeToThemeColors.dotColor(isLightSurface = surfaceColor.luminance() > 0.5f)
        }
    }
}
