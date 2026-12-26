package com.example.engine

import androidx.compose.ui.graphics.Color

enum class ExploreCategory(val label: String) {
    ALL("All"),
    KOLAM("Kolam"),
    GADAPA("Gadapa"),
    RANGOLI("Rangoli"),
    IMPORTED("Imported");

    companion object {
        val uploadAssignable: List<ExploreCategory> = listOf(KOLAM, GADAPA, RANGOLI, IMPORTED)

        fun fromStorageKey(key: String?): ExploreCategory =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: IMPORTED
    }
}

enum class ExploreUploadSource(val label: String) {
    CURATED("Curated"),
    CAMERA("Camera Photo"),
    GOOGLE_PHOTOS("Google Photos"),
    PHOTO_ALBUM("Photo Album"),
    PHONE_FILE("Phone File"),
    GADAPA_3D_AREA("3D Gadapa"),
    PURE_3D_MODEL("3D Model"),
    DRAW_STUDIO("Draw Studio");

    val isPhotoSource: Boolean
        get() = this == CAMERA || this == GOOGLE_PHOTOS || this == PHOTO_ALBUM

    val is3dAreaSource: Boolean
        get() = this == GADAPA_3D_AREA

    val isPure3dModelSource: Boolean
        get() = this == PURE_3D_MODEL

    companion object {
        fun fromStorageKey(key: String?): ExploreUploadSource =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PHONE_FILE
    }
}

enum class Gadapa3dViewMode(val storageLabel: String, val shortLabel: String) {
    SLAB_3D("3D Threshold Slab", "3D Slab"),
    FLAT_2D("Flat 2D Crop", "Flat 2D");

    companion object {
        fun fromStorageKey(key: String?): Gadapa3dViewMode {
            if (key.isNullOrBlank()) return SLAB_3D
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) ||
                    it.storageLabel.equals(key, ignoreCase = true)
            } ?: SLAB_3D
        }
    }
}

data class ExploreKolamEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: ExploreCategory,
    val complexityLabel: String,
    val cardAccentColor: Color,
    val isFeatured: Boolean,
    val isNewAndComplex: Boolean,
    val design: KolamDesign,
    val isUserUploaded: Boolean = false,
    val localFilePath: String? = null,
    val localImagePath: String? = null,
    val sourceType: ExploreUploadSource = ExploreUploadSource.CURATED,
    val createdAtMs: Long = 0L,
    val isSharpEdgeRangoli: Boolean = false,
    val area3dViewMode: Gadapa3dViewMode? = null,
    val area3dGeometryType: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
    val area3dReliefDepth: Float = 0.75f,
    val pure3dMeshPath: String? = null,
    val pure3dRawImagePath: String? = null,
    val pure3dIsolationMode: String? = null
) {
    val isPure3dModel: Boolean
        get() = sourceType == ExploreUploadSource.PURE_3D_MODEL || !pure3dMeshPath.isNullOrBlank()

    val is3dGadapaArea: Boolean
        get() = !isPure3dModel && (sourceType == ExploreUploadSource.GADAPA_3D_AREA || area3dViewMode != null)
}

data class GadapaHeroFrameSpec(
    val heroWidthDp: Float,
    val heroHeightDp: Float,
    val aspectRatio: Float
)

/**
 * Computes responsive vertical/aspect-ratio-matched dimensions for the Material 3
 * Centered Hero Carousel so vertical Gadapa threshold photos and wide strips preserve their
 * proportions while leaving room on both sides for neighboring peek items.
 */
fun computeCenteredHeroFrameDp(
    availableWidthDp: Float,
    rawAspectRatio: Float,
    minHeightDp: Float = 156f,
    maxHeightDp: Float = 388f
): GadapaHeroFrameSpec {
    val safeContainerWidth = availableWidthDp.coerceAtLeast(240f)
    val aspect = rawAspectRatio.takeIf { it.isFinite() && it > 0f }?.coerceIn(0.45f, 2.2f) ?: 0.75f
    val horizontalOverhead = 48f // horizontal contentPadding (32dp) + itemSpacing (16dp)
    val usableWidth = (safeContainerWidth - horizontalOverhead).coerceAtLeast(180f)
    val maxHeroWidth = if (aspect >= 1.35f) {
        (usableWidth * 0.84f).coerceIn(210f, 400f)
    } else {
        (usableWidth * 0.78f).coerceIn(176f, 360f)
    }

    val initialTargetWidth = when {
        aspect < 0.95f -> (usableWidth * 0.68f).coerceIn(184f, 300f)
        aspect <= 1.15f -> (usableWidth * 0.72f).coerceIn(200f, 320f)
        else -> maxHeroWidth
    }
    val idealHeight = initialTargetWidth / aspect
    val clampedHeight = idealHeight.coerceIn(minHeightDp, maxHeightDp)
    val adjustedWidth = (clampedHeight * aspect).coerceIn(172f, maxHeroWidth)
    val finalHeight = (adjustedWidth / aspect).coerceIn(minHeightDp, maxHeightDp)
    return GadapaHeroFrameSpec(
        heroWidthDp = adjustedWidth,
        heroHeightDp = finalHeight,
        aspectRatio = aspect
    )
}

fun computeKolamDotsAspectRatio(design: KolamDesign, defaultVerticalRatio: Float = 0.75f): Float {
    val dots = design.dots
    if (dots.size < 2) return defaultVerticalRatio
    var minX = Int.MAX_VALUE
    var maxX = Int.MIN_VALUE
    var minY = Int.MAX_VALUE
    var maxY = Int.MIN_VALUE
    for (dot in dots) {
        if (dot.x2 < minX) minX = dot.x2
        if (dot.x2 > maxX) maxX = dot.x2
        if (dot.y2 < minY) minY = dot.y2
        if (dot.y2 > maxY) maxY = dot.y2
    }
    val spanX = (maxX - minX).toFloat().coerceAtLeast(1f)
    val spanY = (maxY - minY).toFloat().coerceAtLeast(1f)
    // Favor vertical portrait showcase proportions for threshold/Gadapa cards unless clearly wide
    val raw = (spanX / spanY).coerceIn(0.62f, 1.35f)
    return if (raw > 1.05f) raw else minOf(raw, defaultVerticalRatio)
}

fun formatAspectRatioLabel(aspectRatio: Float): String {
    val r = aspectRatio.coerceIn(0.45f, 2.2f)
    return when {
        r <= 0.63f -> "9:16 Vertical"
        r <= 0.84f -> "3:4 Vertical"
        r <= 1.12f -> "1:1 Square"
        r <= 1.48f -> "4:3 Landscape"
        else -> "16:9 Wide"
    }
}

object ExploreKolamCatalog {

    /**
     * Generates a curated gallery of traditional & complex Kolam, Gadapa, and Rangoli patterns.
     * Call from Dispatchers.Default so complex Sikku search stays off the UI thread.
     */
    fun buildCuratedGallery(): List<ExploreKolamEntry> {
        val now = System.currentTimeMillis()
        val entries = mutableListOf<ExploreKolamEntry>()

        fun addPattern(
            id: String,
            title: String,
            subtitle: String,
            category: ExploreCategory,
            complexityLabel: String,
            cardAccentColor: Color,
            isFeatured: Boolean = false,
            isNewAndComplex: Boolean = false,
            isSharpEdgeRangoli: Boolean = false,
            family: GridFamily,
            formula: String,
            dots: List<DotCoord>,
            gates: Map<GateCoord, Boolean>,
            squareRows: Int = 5,
            squareCols: Int = 5,
            diamondPeak: Int = 5,
            rowSequenceText: String = "",
            curvature: Float = 0.90f,
            strokeWidth: Float = 3.6f,
            brushColorHex: String = "#F8FAFC",
            rotationDegrees: Float = 0f
        ) {
            entries.add(
                ExploreKolamEntry(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    category = category,
                    complexityLabel = complexityLabel,
                    cardAccentColor = cardAccentColor,
                    isFeatured = isFeatured,
                    isNewAndComplex = isNewAndComplex,
                    isSharpEdgeRangoli = isSharpEdgeRangoli,
                    design = KolamDesign(
                        id = 0L,
                        name = title,
                        description = subtitle,
                        family = family,
                        formula = formula,
                        squareRows = squareRows,
                        squareCols = squareCols,
                        diamondPeak = diamondPeak,
                        rowSequenceText = rowSequenceText,
                        dots = dots,
                        openGates = gates,
                        curvature = curvature,
                        strokeWidth = strokeWidth,
                        rotationDegrees = rotationDegrees,
                        colorMode = KolamColorMode.FESTIVAL,
                        brushColorHex = brushColorHex,
                        chalkGlow = true,
                        isFavorite = false,
                        isPreloaded = false,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            )
        }

        // 1. Margazhi Mandalam (Featured Hero #1 — Kolam)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(9, 7, 5, 7, 9))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 901L)
            addPattern(
                id = "explore_margazhi_mandalam",
                title = "Margazhi Mandalam",
                subtitle = "9-7-5-7-9 · Royal 1-Stroke Sikku",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Master",
                cardAccentColor = Color(0xFF2E5E2A),
                isFeatured = true,
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "9-7-5-7-9",
                rowSequenceText = "9-7-5-7-9",
                dots = dots,
                gates = gates,
                curvature = 0.92f,
                strokeWidth = 3.2f
            )
        }

        // 2. Royal Lotus Chariot (Featured Hero #2 — Rangoli)
        run {
            val dots = PrastaramEngine.generateDiamondDots(9)
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 902L)
            addPattern(
                id = "explore_royal_lotus",
                title = "Royal Lotus 1-9-1",
                subtitle = "1-9-1 · 41 Pulli Floral Rangoli",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Master",
                cardAccentColor = Color(0xFF1A4F78),
                isFeatured = true,
                isNewAndComplex = true,
                isSharpEdgeRangoli = true,
                family = GridFamily.DIAMOND,
                formula = "1-9-1",
                diamondPeak = 9,
                dots = dots,
                gates = gates,
                curvature = 0.95f,
                strokeWidth = 3.1f
            )
        }

        // 3. Subha Gadapa Threshold (Featured Hero #3 — Gadapa)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(11, 9, 11))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 921L)
            addPattern(
                id = "explore_subha_gadapa",
                title = "Subha Gadapa Border",
                subtitle = "11-9-11 · Auspicious Threshold Band",
                category = ExploreCategory.GADAPA,
                complexityLabel = "Traditional",
                cardAccentColor = Color(0xFF8C5319),
                isFeatured = true,
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "11-9-11",
                rowSequenceText = "11-9-11",
                dots = dots,
                gates = gates,
                curvature = 0.88f,
                strokeWidth = 3.2f
            )
        }

        // 4. Chakravyuha 7x7 (Featured Hero #4 — Kolam)
        run {
            val dots = PrastaramEngine.generateSquareDots(7, 7)
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 903L)
            addPattern(
                id = "explore_chakravyuha_7x7",
                title = "Chakravyūha Knot",
                subtitle = "7×7 · 49 Pulli Continuous Labyrinth",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Master",
                cardAccentColor = Color(0xFF5A2E6E),
                isFeatured = true,
                isNewAndComplex = true,
                family = GridFamily.SQUARE,
                formula = "7×7",
                squareRows = 7,
                squareCols = 7,
                dots = dots,
                gates = gates,
                curvature = 0.88f,
                strokeWidth = 3.1f
            )
        }

        // 5. Temple Gopuram Arch (Kolam)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(1, 3, 5, 7, 9, 7, 5, 3, 1))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.MIRROR, seed = 904L)
            addPattern(
                id = "explore_gopuram_arch",
                title = "Gopuram Sanctum",
                subtitle = "1-3-5-7-9-7-5-3-1 · Temple Crest",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Complex",
                cardAccentColor = Color(0xFF755A19),
                family = GridFamily.ROW_SEQUENCE,
                formula = "1-3-5-7-9-7-5-3-1",
                rowSequenceText = "1-3-5-7-9-7-5-3-1",
                dots = dots,
                gates = gates,
                curvature = 0.90f,
                strokeWidth = 3.1f
            )
        }

        // 6. Lakshmi Gadapa Toranam (Gadapa)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(9, 7, 9))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 922L)
            addPattern(
                id = "explore_lakshmi_gadapa",
                title = "Lakshmi Gadapa Toranam",
                subtitle = "9-7-9 · Doorstep Garland Weave",
                category = ExploreCategory.GADAPA,
                complexityLabel = "Traditional",
                cardAccentColor = Color(0xFF7D2E46),
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "9-7-9",
                rowSequenceText = "9-7-9",
                dots = dots,
                gates = gates,
                curvature = 0.92f,
                strokeWidth = 3.4f
            )
        }

        // 7. Pasupu Kumkuma Gadapa (Gadapa)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(7, 5, 7))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 923L)
            addPattern(
                id = "explore_pasupu_gadapa",
                title = "Pasupu Kumkuma Step",
                subtitle = "7-5-7 · Crisp Threshold Lattice",
                category = ExploreCategory.GADAPA,
                complexityLabel = "Classic",
                cardAccentColor = Color(0xFF8A6518),
                family = GridFamily.ROW_SEQUENCE,
                formula = "7-5-7",
                rowSequenceText = "7-5-7",
                dots = dots,
                gates = gates,
                curvature = 0.22f,
                strokeWidth = 3.5f
            )
        }

        // 8. Nakshatra 7-Point Diamond (Rangoli)
        run {
            val dots = PrastaramEngine.generateDiamondDots(7)
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 905L)
            addPattern(
                id = "explore_nakshatra_star",
                title = "Nakshatra Star",
                subtitle = "1-7-1 · Symmetric Celestial Rangoli",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Complex",
                cardAccentColor = Color(0xFF1A5A63),
                isNewAndComplex = true,
                family = GridFamily.DIAMOND,
                formula = "1-7-1",
                diamondPeak = 7,
                dots = dots,
                gates = gates,
                curvature = 0.94f,
                strokeWidth = 3.5f
            )
        }

        // 9. Pongal Sunburst (Rangoli)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(5, 7, 9, 7, 5))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 906L)
            addPattern(
                id = "explore_pongal_sunburst",
                title = "Pongal Sunburst",
                subtitle = "5-7-9-7-5 · Harvest Courtyard Rangoli",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Complex",
                cardAccentColor = Color(0xFF7A3828),
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "5-7-9-7-5",
                rowSequenceText = "5-7-9-7-5",
                dots = dots,
                gates = gates,
                curvature = 0.92f,
                strokeWidth = 3.4f
            )
        }

        // 10. Aishwarya 6x6 Sikku (Kolam)
        run {
            val dots = PrastaramEngine.generateSquareDots(6, 6)
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 907L)
            addPattern(
                id = "explore_aishwarya_6x6",
                title = "Aishwarya Weave",
                subtitle = "6×6 · Auspicious 1-Stroke Knot",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Complex",
                cardAccentColor = Color(0xFF28337A),
                isNewAndComplex = true,
                family = GridFamily.SQUARE,
                formula = "6×6",
                squareRows = 6,
                squareCols = 6,
                dots = dots,
                gates = gates,
                curvature = 0.88f,
                strokeWidth = 3.5f
            )
        }

        // 11. Peacock Plume (Rangoli)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(3, 5, 7, 9, 7, 5, 3))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.MIRROR, seed = 908L)
            addPattern(
                id = "explore_peacock_plume",
                title = "Mayil Peacock Plume",
                subtitle = "3-5-7-9-7-5-3 · Flowing Feather Braid",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Master",
                cardAccentColor = Color(0xFF1B6644),
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "3-5-7-9-7-5-3",
                rowSequenceText = "3-5-7-9-7-5-3",
                dots = dots,
                gates = gates,
                curvature = 0.95f,
                strokeWidth = 3.2f
            )
        }

        // 12. Kambi Royal Crown (Gadapa)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(7, 5, 3, 5, 7))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 909L)
            addPattern(
                id = "explore_kambi_crown",
                title = "Kambi Royal Crown",
                subtitle = "7-5-3-5-7 · Crisp Geometric Border",
                category = ExploreCategory.GADAPA,
                complexityLabel = "Complex",
                cardAccentColor = Color(0xFF6B2848),
                family = GridFamily.ROW_SEQUENCE,
                formula = "7-5-3-5-7",
                rowSequenceText = "7-5-3-5-7",
                dots = dots,
                gates = gates,
                curvature = 0.14f,
                strokeWidth = 3.5f
            )
        }

        // 13. Twin Lotus Garland (Rangoli)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(3, 5, 7, 5, 3))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 910L)
            addPattern(
                id = "explore_twin_lotus",
                title = "Twin Lotus Garland",
                subtitle = "3-5-7-5-3 · 23 Pulli Floral Loop",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Traditional",
                cardAccentColor = Color(0xFF5D4622),
                family = GridFamily.ROW_SEQUENCE,
                formula = "3-5-7-5-3",
                rowSequenceText = "3-5-7-5-3",
                dots = dots,
                gates = gates,
                curvature = 0.94f,
                strokeWidth = 3.6f
            )
        }

        // 14. Navagraha 5x5 Sikku (Kolam)
        run {
            val dots = PrastaramEngine.generateSquareDots(5, 5)
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 911L)
            addPattern(
                id = "explore_navagraha_5x5",
                title = "Navagraha Knot",
                subtitle = "5×5 · Nine-Chamber Temple Weave",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Traditional",
                cardAccentColor = Color(0xFF2E3B59),
                family = GridFamily.SQUARE,
                formula = "5×5",
                squareRows = 5,
                squareCols = 5,
                dots = dots,
                gates = gates,
                curvature = 0.90f,
                strokeWidth = 3.8f
            )
        }

        // 15. Diwali Deepam Star (Rangoli)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(1, 3, 5, 7, 5, 3, 1))
            val gates = PrastaramEngine.findSingleStrokeSikku(dots, SymmetryClass.D4, seed = 912L)
            addPattern(
                id = "explore_diwali_deepam",
                title = "Diwali Deepam",
                subtitle = "1-3-5-7-5-3-1 · Lamp Radiance Loop",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Traditional",
                cardAccentColor = Color(0xFF734419),
                family = GridFamily.ROW_SEQUENCE,
                formula = "1-3-5-7-5-3-1",
                rowSequenceText = "1-3-5-7-5-3-1",
                dots = dots,
                gates = gates,
                curvature = 0.93f,
                strokeWidth = 3.6f
            )
        }

        // 16. Sankranti Grand Diamond 1-11-1 (Rangoli)
        run {
            val dots = PrastaramEngine.generateDiamondDots(11)
            val gates = PrastaramEngine.findGateSites(dots).associate { it.coord to true }
            addPattern(
                id = "explore_sankranti_11",
                title = "Sankranti Grand Star",
                subtitle = "1-11-1 · 61 Pulli Master Lattice",
                category = ExploreCategory.RANGOLI,
                complexityLabel = "Grand Master",
                cardAccentColor = Color(0xFF392B6B),
                isNewAndComplex = true,
                family = GridFamily.DIAMOND,
                formula = "1-11-1",
                diamondPeak = 11,
                dots = dots,
                gates = gates,
                curvature = 0.90f,
                strokeWidth = 2.8f
            )
        }

        // 17. Padi Courtyard 8x8 Pure Weave (Kolam)
        run {
            val dots = PrastaramEngine.generateSquareDots(8, 8)
            val gates = PrastaramEngine.findGateSites(dots).associate { it.coord to true }
            addPattern(
                id = "explore_padi_8x8",
                title = "Grand Padi Courtyard",
                subtitle = "8×8 · 64 Pulli Classic Interlace",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Grand Master",
                cardAccentColor = Color(0xFF1F4D4A),
                isNewAndComplex = true,
                family = GridFamily.SQUARE,
                formula = "8×8",
                squareRows = 8,
                squareCols = 8,
                dots = dots,
                gates = gates,
                curvature = 0.86f,
                strokeWidth = 2.8f
            )
        }

        // 18. Red Dot Lotus Cross (2-4-6-8-8-6-4-2 · Center ✕ Diagonal Cross)
        run {
            val dots = PrastaramEngine.dotsFromRows(listOf(2, 4, 6, 8, 8, 6, 4, 2))
            val gates = PrastaramEngine.findGateSites(dots).associate { it.coord to true }.toMutableMap()
            // Isolate the center 2×2 flower ring so the 4-petal Red Dot ✕ lotus stands out cleanly
            val centerRingGates = listOf(
                GateCoord(-1, -2), GateCoord(1, -2),
                GateCoord(-1, 2), GateCoord(1, 2),
                GateCoord(-2, -1), GateCoord(-2, 1),
                GateCoord(2, -1), GateCoord(2, 1)
            )
            for (g in centerRingGates) {
                if (g in gates) gates[g] = false
            }
            gates[GateCoord.diagBackslash(0, 0)] = true
            gates[GateCoord.diagSlash(0, 0)] = true
            addPattern(
                id = "explore_red_dot_lotus_cross",
                title = "Red Dot Lotus Cross",
                subtitle = "2-4-6-8-8-6-4-2 · Center ✕ Petal Weave",
                category = ExploreCategory.KOLAM,
                complexityLabel = "Featured",
                cardAccentColor = Color(0xFF5A1F1F),
                isFeatured = true,
                isNewAndComplex = true,
                family = GridFamily.ROW_SEQUENCE,
                formula = "2-4-6-8-8-6-4-2",
                rowSequenceText = "2-4-6-8-8-6-4-2",
                dots = dots,
                gates = gates,
                curvature = 0.90f,
                strokeWidth = 3.2f,
                brushColorHex = "#F8FAFC"
            )
        }

        return entries
    }
}
