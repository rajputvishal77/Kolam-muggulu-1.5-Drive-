package com.example.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KolamPhotoAiAnalyzer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_REDRAW_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Analyzes Kolam / Muggulu photos via Firebase AI Logic (no API key required) using
 * structured JSON outputs with automatic primary-to-fallback failover (`gemini-4-hydrogen`
 * -> `gemini-3.5-flash-lite`) and optional clean line-art recreation via `gemini-nano-banana-2.1`.
 */
class KolamPhotoAiAnalyzer {

    private val extractionSchema = Schema.obj(
        properties = mapOf(
            "designName" to Schema.string(description = "Short, evocative title for the Kolam or Muggulu design (2-4 words)"),
            "category" to Schema.enumeration(
                values = listOf("Pulli/Dot", "Sikku/Chikku", "Padi", "Freehand", "Border", "Festival"),
                description = "Primary traditional category of this Kolam/Muggulu pattern"
            ),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 short lowercase keywords describing motifs, occasion, or style"
            ),
            "estimatedGrid" to Schema.obj(
                properties = mapOf(
                    "rows" to Schema.integer(description = "Estimated dot grid rows (0 if none or freehand)"),
                    "cols" to Schema.integer(description = "Estimated dot grid columns (0 if none or freehand)"),
                    "gridType" to Schema.enumeration(
                        values = listOf("square", "diamond", "none"),
                        description = "Dot grid layout type if detectable"
                    )
                )
            ),
            "symmetry" to Schema.string(description = "Dominant symmetry such as 4-way, 8-way, radial, horizontal, or freehand"),
            "colorPalette" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 hex colors (#RRGGBB): primary chalk/line color first, then accent colors"
            ),
            "extractionNotes" to Schema.string(description = "One brief practical hint for drawing or tracing this design")
        )
    )

    private fun buildAnalysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = extractionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildAnalysisConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildAnalysisConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val imageRedrawModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun analyzePhoto(photo: Bitmap): KolamExtractionMetadata {
        val safeBitmap = KolamLineExtractor.scaleDownIfNeeded(
            photo.copy(Bitmap.Config.ARGB_8888, false),
            maxDimPx = 1024
        )
        val prompt = content {
            image(safeBitmap)
            text(
                """
                Analyze this Kolam / Muggulu / Rangoli photo for an interactive dot-grid drawing & AR tracing app.
                Return strictly the requested JSON metadata:
                - designName: concise traditional or descriptive title (2-4 words).
                - category: best match among Pulli/Dot, Sikku/Chikku, Padi, Freehand, Border, Festival.
                - tags: 3-6 short keywords (no hashtags).
                - estimatedGrid: rows, cols, and gridType (square, diamond, or none if no dot grid is visible).
                  For diamond grids, rows and cols should both equal the widest middle row count (e.g., 5 for 1-3-5-3-1).
                - symmetry: 4-way, 8-way, radial, horizontal, bilateral, or freehand.
                - colorPalette: primary chalk/line hex color first, then accent hex colors (#RRGGBB).
                - extractionNotes: one concise drawing or tracing tip for the artist.
                """.trimIndent()
            )
        }

        try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response. Please retry.")
            }
            return parseMetadataJson(rawJson)
        } finally {
            if (safeBitmap !== photo && !safeBitmap.isRecycled) {
                safeBitmap.recycle()
            }
        }
    }

    /**
     * Optional AI line-art cleanup using `gemini-nano-banana-2.1` to recreate crisp white
     * Kolam lines on a pure black background (converted to transparent PNG for tracing & AR).
     * Requires Firebase Blaze plan; real errors are surfaced directly to the UI without mocking.
     */
    suspend fun redrawCleanPattern(photo: Bitmap): Bitmap {
        val safeBitmap = KolamLineExtractor.scaleDownIfNeeded(
            photo.copy(Bitmap.Config.ARGB_8888, false),
            maxDimPx = 1024
        )
        try {
            val prompt = content {
                image(safeBitmap)
                text(
                    "Recreate only the Kolam/Muggulu line pattern from this photo as crisp, " +
                        "uniform pure white vector-style chalk lines centered on a flat solid pure black (#000000) background. " +
                        "Remove all floor texture, shadows, feet, flowers, perspective tilt, and background noise. " +
                        "Keep exact symmetry and traditional pulli dots clean and minimal."
                )
            }
            val response = withTimeout(IMAGE_REDRAW_TIMEOUT_MS) {
                imageRedrawModel.generateContent(prompt)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?: throw IllegalStateException("Gemini did not return a redrawn pattern image.")
            val rawBitmap = imagePart.image
            return KolamLineExtractor.convertLineArtToTransparent(rawBitmap, whiteChalkLines = true)
        } finally {
            if (safeBitmap !== photo && !safeBitmap.isRecycled) {
                safeBitmap.recycle()
            }
        }
    }

    private fun parseMetadataJson(jsonString: String): KolamExtractionMetadata {
        val obj = JSONObject(jsonString)
        val designName = obj.optString("designName", "Extracted Kolam")
            .trim()
            .ifBlank { "Extracted Kolam" }
            .take(48)
        val category = ExtractedKolamCategory.fromApiOrStorage(obj.optString("category", "Pulli/Dot"))

        val tagsArr = obj.optJSONArray("tags")
        val tags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optString(i, "").trim().lowercase().removePrefix("#").take(24)
                    if (t.isNotEmpty() && !contains(t)) add(t)
                }
            }
        }.take(8)

        val gridObj = obj.optJSONObject("estimatedGrid")
        val gridType = gridObj?.optString("gridType", "none")?.trim()?.lowercase().orEmpty()
            .let { if (it == "square" || it == "diamond") it else "none" }
        val rows = gridObj?.optInt("rows", 0)?.coerceIn(0, 25) ?: 0
        val cols = gridObj?.optInt("cols", 0)?.coerceIn(0, 25) ?: 0
        val safeGrid = if (gridType == "none" || rows < 2 || cols < 2) {
            ExtractedGridInfo(rows = 0, cols = 0, gridType = "none")
        } else {
            ExtractedGridInfo(rows = rows, cols = cols, gridType = gridType)
        }

        val symmetry = obj.optString("symmetry", "freehand").trim().ifBlank { "freehand" }.take(32)

        val paletteArr = obj.optJSONArray("colorPalette")
        val palette = buildList {
            if (paletteArr != null) {
                for (i in 0 until paletteArr.length()) {
                    val hex = paletteArr.optString(i, "").trim().uppercase()
                    if (hex.matches(Regex("^#[0-9A-F]{6}$"))) {
                        if (!contains(hex)) add(hex)
                    }
                }
            }
        }.take(5).ifEmpty { listOf("#F8FAFC") }

        val notes = obj.optString("extractionNotes", "").trim().take(240)

        return KolamExtractionMetadata(
            designName = designName,
            category = category,
            tags = tags,
            estimatedGrid = safeGrid,
            symmetry = symmetry,
            colorPalette = palette,
            extractionNotes = notes
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
