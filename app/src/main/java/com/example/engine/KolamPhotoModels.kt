package com.example.engine

import android.graphics.Bitmap

enum class ExtractedKolamCategory(val label: String, val apiValue: String) {
    PULLI_DOT("Pulli / Dot", "Pulli/Dot"),
    SIKKU_CHIKKU("Sikku / Chikku", "Sikku/Chikku"),
    PADI("Padi", "Padi"),
    FREEHAND("Freehand", "Freehand"),
    BORDER("Border", "Border"),
    FESTIVAL("Festival", "Festival");

    companion object {
        fun fromApiOrStorage(raw: String?): ExtractedKolamCategory {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isEmpty()) return PULLI_DOT
            return entries.firstOrNull {
                it.name.equals(cleaned, ignoreCase = true) ||
                    it.apiValue.equals(cleaned, ignoreCase = true) ||
                    it.label.equals(cleaned, ignoreCase = true)
            } ?: when {
                cleaned.contains("sikku", ignoreCase = true) || cleaned.contains("chikku", ignoreCase = true) -> SIKKU_CHIKKU
                cleaned.contains("padi", ignoreCase = true) -> PADI
                cleaned.contains("border", ignoreCase = true) || cleaned.contains("gadapa", ignoreCase = true) -> BORDER
                cleaned.contains("festival", ignoreCase = true) || cleaned.contains("rangoli", ignoreCase = true) -> FESTIVAL
                cleaned.contains("freehand", ignoreCase = true) -> FREEHAND
                else -> PULLI_DOT
            }
        }
    }
}

data class ExtractedGridInfo(
    val rows: Int = 0,
    val cols: Int = 0,
    val gridType: String = "none" // "square", "diamond", "none"
) {
    val isDetected: Boolean
        get() = gridType != "none" && rows in 2..25 && cols in 2..25

    val badgeLabel: String
        get() = when {
            !isDetected -> "Freehand"
            gridType.equals("diamond", ignoreCase = true) -> "Diamond 1-${maxOf(rows, cols)}-1"
            else -> "${rows}×${cols} Dots"
        }
}

data class KolamExtractionMetadata(
    val designName: String = "Extracted Kolam",
    val category: ExtractedKolamCategory = ExtractedKolamCategory.PULLI_DOT,
    val tags: List<String> = emptyList(),
    val estimatedGrid: ExtractedGridInfo = ExtractedGridInfo(),
    val symmetry: String = "freehand",
    val colorPalette: List<String> = listOf("#F8FAFC"),
    val extractionNotes: String = ""
)

data class SavedExtractedKolam(
    val id: String,
    val designName: String,
    val category: ExtractedKolamCategory = ExtractedKolamCategory.PULLI_DOT,
    val tags: List<String> = emptyList(),
    val estimatedGrid: ExtractedGridInfo = ExtractedGridInfo(),
    val symmetry: String = "freehand",
    val colorPalette: List<String> = listOf("#F8FAFC"),
    val extractionNotes: String = "",
    val originalPhotoPath: String,
    val extractedPatternPath: String,
    val invertedPattern: Boolean = false,
    val thresholdLevel: Float = 0.52f,
    val contrastLevel: Float = 1.35f,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = createdAtMs
) {
    /**
     * Builds a ready-to-trace [KolamDesign] whose dot lattice aligns with the Gemini-detected
     * grid size (square or diamond) or provides a clean canvas when no dot grid is detected.
     */
    fun toTraceableDesign(): KolamDesign {
        val now = System.currentTimeMillis()
        val isDiamond = estimatedGrid.gridType.equals("diamond", ignoreCase = true) && estimatedGrid.isDetected
        val isSquare = estimatedGrid.gridType.equals("square", ignoreCase = true) && estimatedGrid.isDetected

        val family: GridFamily
        val dots: List<DotCoord>
        val squareRows: Int
        val squareCols: Int
        val diamondPeak: Int
        val formula: String

        when {
            isDiamond -> {
                family = GridFamily.DIAMOND
                val rawPeak = maxOf(estimatedGrid.rows, estimatedGrid.cols).coerceIn(3, 15)
                diamondPeak = if (rawPeak % 2 == 0) (rawPeak + 1).coerceAtMost(15) else rawPeak
                squareRows = diamondPeak
                squareCols = diamondPeak
                dots = PrastaramEngine.generateDiamondDots(diamondPeak)
                formula = "1-$diamondPeak-1"
            }
            isSquare -> {
                family = GridFamily.SQUARE
                squareRows = estimatedGrid.rows.coerceIn(2, 15)
                squareCols = estimatedGrid.cols.coerceIn(2, 15)
                diamondPeak = maxOf(squareRows, squareCols)
                dots = PrastaramEngine.generateSquareDots(squareRows, squareCols)
                formula = "${squareRows}×${squareCols}"
            }
            else -> {
                family = GridFamily.CUSTOM
                squareRows = 5
                squareCols = 5
                diamondPeak = 5
                dots = emptyList()
                formula = "Freehand Trace"
            }
        }

        val primaryHex = colorPalette.firstOrNull { it.startsWith("#") && (it.length == 7 || it.length == 9) }
            ?: "#F8FAFC"

        return KolamDesign(
            id = 0L,
            name = designName.ifBlank { "Extracted Kolam" },
            description = extractionNotes.ifBlank { "${category.label} · ${symmetry.replaceFirstChar { it.uppercase() }}" },
            family = family,
            formula = formula,
            squareRows = squareRows,
            squareCols = squareCols,
            diamondPeak = diamondPeak,
            dots = dots,
            openGates = emptyMap(),
            hideAutoWeave = true,
            colorMode = KolamColorMode.SINGLE_BRUSH,
            brushColorHex = primaryHex,
            chalkGlow = true,
            createdAt = now,
            updatedAt = now
        )
    }
}

sealed interface ExtractionRunState {
    data object Idle : ExtractionRunState
    data class Extracting(val stageLabel: String = "Analyzing Kolam geometry with Gemini…") : ExtractionRunState
    data object Ready : ExtractionRunState
    data class Error(val message: String) : ExtractionRunState
}

data class ExtractKolamSessionState(
    val isSheetOpen: Boolean = false,
    val sourceUriString: String? = null,
    val originalBitmap: Bitmap? = null,
    val extractedBitmap: Bitmap? = null,
    val runState: ExtractionRunState = ExtractionRunState.Idle,
    val isAiRedrawing: Boolean = false,
    val aiRedrawError: String? = null,
    val isSaving: Boolean = false,
    val threshold: Float = 0.52f,
    val contrast: Float = 1.35f,
    val invertForLightLines: Boolean = false,
    val highContrastWhiteChalk: Boolean = true,
    val useDarkPreviewBg: Boolean = true,
    val designName: String = "",
    val category: ExtractedKolamCategory = ExtractedKolamCategory.PULLI_DOT,
    val tags: List<String> = emptyList(),
    val estimatedGrid: ExtractedGridInfo = ExtractedGridInfo(),
    val symmetry: String = "freehand",
    val colorPalette: List<String> = listOf("#F8FAFC"),
    val extractionNotes: String = ""
)
