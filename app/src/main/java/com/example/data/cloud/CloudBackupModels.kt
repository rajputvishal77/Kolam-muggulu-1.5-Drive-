package com.example.data.cloud

import android.content.IntentSender
import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.engine.DotCoord
import com.example.engine.DotShape
import com.example.engine.FloorAlignmentMode
import com.example.engine.FloorScaleUnit
import com.example.engine.FreehandMarkerStroke
import com.example.engine.GateCoord
import com.example.engine.GridFamily
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.LoopHandleKey
import com.example.engine.SplatterColorSource
import com.example.engine.SplatterGravity
import com.example.engine.SplatterShape
import com.example.engine.StepDivisionMode
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.StudioKolamPlatters
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException

enum class DriveConnectionMode {
    NONE,
    LINKED_FILE,
    OAUTH
}

data class CloudSyncUser(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String? = null
)

data class DriveBackupFileMeta(
    val id: String,
    val name: String,
    val modifiedTimeIso: String = "",
    val sizeBytes: Long = 0L,
    val isPrimaryTagged: Boolean = false
)

data class CanonicalDriveSelection(
    val primary: DriveBackupFileMeta?,
    val duplicateIdsToDelete: List<String>
)

data class DriveBackupDocument(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appName: String = "Kolam Muggulu",
    val updatedAtMs: Long = 0L,
    val deviceName: String = "",
    val accountEmail: String = "",
    val accountName: String = "",
    val autoSyncEnabled: Boolean = true,
    val settingsUpdatedAtMs: Long = 0L,
    val settings: AppSettings? = null,
    val designs: List<KolamDesign> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class DriveBackupWriteResult(
    val fileMeta: DriveBackupFileMeta,
    val uploadedDesignCount: Int,
    val uploadedFavoriteCount: Int,
    val completedAtMs: Long,
    val removedDuplicateCount: Int = 0
)

data class DriveBackupReadResult(
    val fileMeta: DriveBackupFileMeta?,
    val document: DriveBackupDocument?
)

data class CloudSyncUiState(
    val isSignedIn: Boolean = false,
    val connectionMode: DriveConnectionMode = DriveConnectionMode.NONE,
    val user: CloudSyncUser? = null,
    val autoSyncEnabled: Boolean = true,
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val isRestoring: Boolean = false,
    val cloudDesignCount: Int = 0,
    val cloudFavoriteCount: Int = 0,
    val hasCloudSettings: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val lastSyncedDevice: String = "",
    val backupFileId: String? = null,
    val linkedFileUri: String? = null,
    val backupFileName: String = CloudBackupRepository.DRIVE_BACKUP_FILE_NAME,
    val backupFileSizeBytes: Long = 0L,
    val pendingConsentIntentSender: IntentSender? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Result of merging Google Drive backup designs with local Room designs without duplicating records.
 */
data class CloudDesignMergePlan(
    val designsToUpsertLocally: List<KolamDesign>,
    val addedCount: Int,
    val updatedCount: Int,
    val favoriteChangesCount: Int
)

class DriveApiException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

fun userFriendlyCloudErrorMessage(throwable: Throwable): String {
    return when (throwable) {
        is DriveApiException -> when (throwable.statusCode) {
            401 -> "Google Drive session expired. Tap Connect Google Drive to authorize again."
            403 -> "Google Drive access was denied or quota was exceeded. Please reconnect your Google Drive."
            404 -> "No backup file was found in your Google Drive yet."
            429 -> "Google Drive is busy right now. Please try again in a moment."
            in 500..599 -> "Google Drive is temporarily unavailable. Please try again shortly."
            else -> throwable.message.ifBlank { "Google Drive sync failed. Please try again." }
        }
        is UnknownHostException -> "No internet connection. Connect online to sync with your Google Drive."
        is IOException -> "Network error while contacting your Google Drive. Please try again."
        else -> throwable.message?.takeIf { it.isNotBlank() }
            ?: "Google Drive sync could not finish. Please try again."
    }
}

object DriveBackupCodec {

    private const val MAX_DESIGNS = 500
    private const val MAX_DOTS = 1000
    private const val MAX_GATES = 2500
    private const val MAX_STROKES = 300
    private const val MAX_STROKE_POINTS = 600
    private const val MAX_OFFSETS = 1500
    private val SAFE_SYNC_ID_REGEX = Regex("^[a-zA-Z0-9_-]{1,128}$")

    fun sanitizeSyncId(raw: String, fallbackPrefix: String = "design"): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        return if (cleaned.isNotEmpty() && SAFE_SYNC_ID_REGEX.matches(cleaned)) {
            cleaned
        } else {
            "${fallbackPrefix}_${System.currentTimeMillis()}"
        }
    }

    fun normalizeHexColor(hex: String, fallback: String): String {
        val trimmed = hex.trim().take(12)
        return if (trimmed.length >= 4 && trimmed.startsWith("#")) trimmed else fallback
    }

    fun encode(document: DriveBackupDocument): String {
        val root = JSONObject()
        root.put("schemaVersion", document.schemaVersion)
        root.put("appName", document.appName.take(80))
        root.put("storageTarget", "personal_google_drive_single_file")
        root.put("updatedAtMs", document.updatedAtMs.coerceAtLeast(0L))
        root.put("deviceName", document.deviceName.trim().ifBlank { "Android Device" }.take(120))
        root.put("accountEmail", document.accountEmail.trim().take(254))
        root.put("accountName", document.accountName.trim().take(120))
        root.put("autoSyncEnabled", document.autoSyncEnabled)
        root.put("settingsUpdatedAtMs", document.settingsUpdatedAtMs.coerceAtLeast(0L))

        document.settings?.let { settings ->
            root.put("settings", encodeSettings(settings))
        }

        val designsArr = JSONArray()
        for (design in document.designs.take(MAX_DESIGNS)) {
            designsArr.put(encodeDesign(design))
        }
        root.put("designs", designsArr)
        return root.toString()
    }

    fun decode(rawJson: String): DriveBackupDocument {
        val root = JSONObject(rawJson)
        val schemaVersion = root.optInt("schemaVersion", DriveBackupDocument.CURRENT_SCHEMA_VERSION)
        val appName = root.optString("appName", "Kolam Muggulu").take(80)
        val updatedAtMs = root.optLong("updatedAtMs", 0L).coerceAtLeast(0L)
        val deviceName = root.optString("deviceName", "").take(120)
        val accountEmail = root.optString("accountEmail", "").take(254)
        val accountName = root.optString("accountName", "").take(120)
        val autoSyncEnabled = root.optBoolean("autoSyncEnabled", true)
        val settingsUpdatedAtMs = root.optLong("settingsUpdatedAtMs", updatedAtMs).coerceAtLeast(0L)

        val settingsObj = root.optJSONObject("settings")
        val settings = settingsObj?.let { decodeSettings(it) }

        val designsArr = root.optJSONArray("designs")
        val designs = buildList {
            if (designsArr != null) {
                val count = designsArr.length().coerceAtMost(MAX_DESIGNS)
                for (i in 0 until count) {
                    val item = designsArr.optJSONObject(i) ?: continue
                    add(decodeDesign(item))
                }
            }
        }.sortedByDescending { it.updatedAt }

        return DriveBackupDocument(
            schemaVersion = schemaVersion,
            appName = appName,
            updatedAtMs = updatedAtMs,
            deviceName = deviceName,
            accountEmail = accountEmail,
            accountName = accountName,
            autoSyncEnabled = autoSyncEnabled,
            settingsUpdatedAtMs = settingsUpdatedAtMs,
            settings = settings,
            designs = designs
        )
    }

    fun encodeDesign(design: KolamDesign): JSONObject {
        val obj = JSONObject()
        val syncId = sanitizeSyncId(design.cloudSyncId)
        val normalizedRotation = ((design.rotationDegrees % 360f) + 360f) % 360f

        obj.put("cloudSyncId", syncId)
        obj.put("name", design.name.trim().ifBlank { "Kolam Design" }.take(120))
        obj.put("description", design.description.trim().take(400))
        obj.put("family", design.family.name)
        obj.put("formula", design.formula.trim().take(120))
        obj.put("squareRows", design.squareRows.coerceIn(1, 30))
        obj.put("squareCols", design.squareCols.coerceIn(1, 30))
        obj.put("diamondPeak", design.diamondPeak.coerceIn(1, 30))
        obj.put("rowSequenceText", design.rowSequenceText.trim().take(160))
        obj.put("curvature", design.curvature.toDouble().coerceIn(0.0, 1.0))
        obj.put("loopRadius", design.loopRadius.toDouble().coerceIn(0.1, 0.8))
        obj.put("strokeWidth", design.strokeWidth.toDouble().coerceIn(1.0, 24.0))
        obj.put("colorMode", design.colorMode.name)
        obj.put("brushColorHex", normalizeHexColor(design.brushColorHex, "#F8FAFC"))
        obj.put("rotationDegrees", normalizedRotation.toDouble().coerceIn(-360.0, 360.0))
        obj.put("chalkGlow", design.chalkGlow)
        obj.put("hideAutoWeave", design.hideAutoWeave)
        obj.put("favorite", design.isFavorite)
        obj.put("localCreatedAtMs", design.createdAt.coerceAtLeast(0L))
        obj.put("localUpdatedAtMs", design.updatedAt.coerceAtLeast(0L))

        val dotsArr = JSONArray()
        for (dot in design.dots.take(MAX_DOTS)) {
            dotsArr.put(JSONObject().put("x2", dot.x2).put("y2", dot.y2))
        }
        obj.put("dots", dotsArr)

        val gatesArr = JSONArray()
        for ((coord, open) in design.openGates.entries.take(MAX_GATES)) {
            gatesArr.put(
                JSONObject()
                    .put("x2", coord.x2)
                    .put("y2", coord.y2)
                    .put("open", open)
            )
        }
        obj.put("openGates", gatesArr)

        val strokesArr = JSONArray()
        for (stroke in design.resolvedMarkerStrokes.take(MAX_STROKES)) {
            if (stroke.points.size < 2) continue
            val ptsArr = JSONArray()
            for (pt in stroke.points.take(MAX_STROKE_POINTS)) {
                ptsArr.put(JSONObject().put("x", pt.x.toDouble()).put("y", pt.y.toDouble()))
            }
            strokesArr.put(
                JSONObject()
                    .put("colorHex", normalizeHexColor(stroke.colorHex, "#FDE047"))
                    .put("widthDp", stroke.widthDp.toDouble().coerceIn(2.0, 24.0))
                    .put("closed", stroke.isClosed)
                    .put("points", ptsArr)
            )
        }
        obj.put("markerStrokes", strokesArr)

        val offsetsArr = JSONArray()
        for ((key, pt) in design.vertexOffsets.entries.take(MAX_OFFSETS)) {
            offsetsArr.put(
                JSONObject()
                    .put("dotX2", key.dotX2)
                    .put("dotY2", key.dotY2)
                    .put("gateX2", key.gateX2)
                    .put("gateY2", key.gateY2)
                    .put("x", pt.x.toDouble())
                    .put("y", pt.y.toDouble())
            )
        }
        obj.put("vertexOffsets", offsetsArr)

        return obj
    }

    fun decodeDesign(obj: JSONObject): KolamDesign {
        val dotsArr = obj.optJSONArray("dots")
        val parsedDots = buildList {
            if (dotsArr != null) {
                val count = dotsArr.length().coerceAtMost(MAX_DOTS)
                for (i in 0 until count) {
                    val d = dotsArr.optJSONObject(i) ?: continue
                    if (d.has("x2") && d.has("y2")) {
                        add(DotCoord(d.optInt("x2"), d.optInt("y2")))
                    }
                }
            }
        }

        val gatesArr = obj.optJSONArray("openGates")
        val parsedGates = LinkedHashMap<GateCoord, Boolean>()
        if (gatesArr != null) {
            val count = gatesArr.length().coerceAtMost(MAX_GATES)
            for (i in 0 until count) {
                val g = gatesArr.optJSONObject(i) ?: continue
                if (g.has("x2") && g.has("y2") && g.has("open")) {
                    parsedGates[GateCoord(g.optInt("x2"), g.optInt("y2"))] = g.optBoolean("open")
                }
            }
        }

        val strokesArr = obj.optJSONArray("markerStrokes")
        val parsedStrokes = buildList {
            if (strokesArr != null) {
                val count = strokesArr.length().coerceAtMost(MAX_STROKES)
                for (i in 0 until count) {
                    val s = strokesArr.optJSONObject(i) ?: continue
                    val ptsArr = s.optJSONArray("points") ?: continue
                    val pts = buildList {
                        val ptCount = ptsArr.length().coerceAtMost(MAX_STROKE_POINTS)
                        for (j in 0 until ptCount) {
                            val p = ptsArr.optJSONObject(j) ?: continue
                            add(GridPoint(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat()))
                        }
                    }
                    if (pts.size < 2) continue
                    add(
                        FreehandMarkerStroke(
                            points = pts,
                            colorHex = normalizeHexColor(s.optString("colorHex", "#FDE047"), "#FDE047"),
                            widthDp = s.optDouble("widthDp", 11.0).toFloat().coerceIn(3f, 24f),
                            isClosed = s.optBoolean("closed", false)
                        )
                    )
                }
            }
        }

        val offsetsArr = obj.optJSONArray("vertexOffsets")
        val parsedOffsets = LinkedHashMap<LoopHandleKey, GridPoint>()
        if (offsetsArr != null) {
            val count = offsetsArr.length().coerceAtMost(MAX_OFFSETS)
            for (i in 0 until count) {
                val o = offsetsArr.optJSONObject(i) ?: continue
                if (o.has("dotX2") && o.has("dotY2") && o.has("gateX2") && o.has("gateY2")) {
                    parsedOffsets[
                        LoopHandleKey(
                            dotX2 = o.optInt("dotX2"),
                            dotY2 = o.optInt("dotY2"),
                            gateX2 = o.optInt("gateX2"),
                            gateY2 = o.optInt("gateY2")
                        )
                    ] = GridPoint(o.optDouble("x", 0.0).toFloat(), o.optDouble("y", 0.0).toFloat())
                }
            }
        }

        val familyName = obj.optString("family", GridFamily.SQUARE.name)
        val colorModeName = obj.optString("colorMode", KolamColorMode.FESTIVAL.name)
        val resolvedFamily = GridFamily.entries.firstOrNull { it.name == familyName } ?: GridFamily.SQUARE
        val resolvedColorMode = KolamColorMode.entries.firstOrNull { it.name == colorModeName } ?: KolamColorMode.FESTIVAL

        val now = System.currentTimeMillis()
        val createdMs = obj.optLong("localCreatedAtMs", 0L).takeIf { it > 0L } ?: now
        val updatedMs = obj.optLong("localUpdatedAtMs", 0L).takeIf { it > 0L } ?: createdMs
        val syncId = obj.optString("cloudSyncId", "").ifBlank { obj.optString("id", "") }

        return KolamDesign(
            id = 0L,
            name = obj.optString("name", "Kolam Design").ifBlank { "Kolam Design" }.take(120),
            description = obj.optString("description", "").take(400),
            family = resolvedFamily,
            formula = obj.optString("formula", "3×3").take(120),
            squareRows = obj.optInt("squareRows", 3).coerceIn(1, 30),
            squareCols = obj.optInt("squareCols", 3).coerceIn(1, 30),
            diamondPeak = obj.optInt("diamondPeak", 5).coerceIn(1, 30),
            rowSequenceText = obj.optString("rowSequenceText", "1-3-3-1").take(160),
            dots = parsedDots,
            openGates = parsedGates,
            freehandStrokes = emptyList(),
            markerStrokes = parsedStrokes,
            vertexOffsets = parsedOffsets,
            curvature = obj.optDouble("curvature", 0.88).toFloat().coerceIn(0f, 1f),
            loopRadius = obj.optDouble("loopRadius", 0.45).toFloat().coerceIn(0.22f, 0.52f),
            strokeWidth = obj.optDouble("strokeWidth", 4.2).toFloat().coerceIn(1f, 24f),
            colorMode = resolvedColorMode,
            brushColorHex = normalizeHexColor(obj.optString("brushColorHex", "#F8FAFC"), "#F8FAFC"),
            rotationDegrees = obj.optDouble("rotationDegrees", 0.0).toFloat(),
            chalkGlow = obj.optBoolean("chalkGlow", true),
            hideAutoWeave = obj.optBoolean("hideAutoWeave", false),
            isFavorite = obj.optBoolean("favorite", false),
            isPreloaded = false,
            createdAt = createdMs,
            updatedAt = updatedMs,
            cloudSyncId = syncId
        )
    }

    fun encodeSettings(settings: AppSettings): JSONObject = JSONObject().apply {
        put("homeQuickToggleEnabled", settings.homeQuickToggleEnabled)
        put("homeStartTab", settings.homeStartTab.name)
        put("boxPlayEnabled", settings.boxPlayEnabled)
        put("boxOutsideOpacity", settings.boxOutsideOpacity.toDouble().coerceIn(0.0, 1.0))
        put("stepDivisionMode", settings.stepDivisionMode.name)
        put("stepDivideEachCount", settings.stepDivideEachCount.coerceIn(1, 32))
        put("stepDivideFullCount", settings.stepDivideFullCount.coerceIn(1, 64))
        put("compactStepBar", settings.compactStepBar)
        put("autoStopAtPart", settings.autoStopAtPart)
        put("topPatternInfo", settings.topPatternInfo)
        put("geometricAnalysis", settings.geometricAnalysis)
        put("tapHoldFullPreview", settings.tapHoldFullPreview)
        put("showGates", settings.showGates)
        put("symmetryGuides", settings.symmetryGuides)
        put("chalkGlow", settings.chalkGlow)
        put("inkSplatterEffects", settings.inkSplatterEffects)
        put("touchMagnifierLoupe", settings.touchMagnifierLoupe)
        put("hapticFeedbackEnabled", settings.hapticFeedbackEnabled)
        put("transparentThemeEnabled", settings.transparentThemeEnabled)
        put("themeMode", settings.themeMode.name)
        put("themePalette", settings.themePalette.name)
        put("materialYouEnabled", settings.materialYouEnabled)
        put("smoothMotionEnabled", settings.smoothMotionEnabled)
        put("compactModeEnabled", settings.compactModeEnabled)
        put("enable3dFeatures", settings.enable3dFeatures)
        put("arQuickPlaceFallback", settings.arQuickPlaceFallback)
        put("arFreeOverlayMode", settings.arFreeOverlayMode)
        put("arSnapToGrid", settings.arSnapToGrid)
        put("arShowFloorHeightSlider", settings.arShowFloorHeightSlider)
        put("arShowSurfaceGrid", settings.arShowSurfaceGrid)
        put("arShowStatusBanner", settings.arShowStatusBanner)
        put("arAutoTrackSurface", settings.arAutoTrackSurface)
        put("splatterShape", settings.splatterShape.name)
        put("splatterColorSource", settings.splatterColorSource.name)
        put("splatterCount", settings.splatterCount.coerceIn(1, 30))
        put("splatterSpreadDp", settings.splatterSpreadDp.toDouble().coerceIn(1.0, 80.0))
        put("splatterSizeDp", settings.splatterSizeDp.toDouble().coerceIn(0.2, 10.0))
        put("splatterDurationMs", settings.splatterDurationMs.coerceIn(50L, 2000L))
        put("splatterGravity", settings.splatterGravity.name)
        put("splatterShowRing", settings.splatterShowRing)
        put("splatterTrailEnabled", settings.splatterTrailEnabled)
        put("floorScaleEnabled", settings.floorScaleEnabled)
        put("floorScaleUnit", settings.floorScaleUnit.name)
        put("floorWidthSquares", settings.floorWidthSquares.coerceIn(1, 100))
        put("floorHeightSquares", settings.floorHeightSquares.coerceIn(1, 100))
        put("floorAlignmentMode", settings.floorAlignmentMode.name)
        put("dotSpacingPx", settings.dotSpacingPx.toDouble().coerceIn(12.0, 200.0))
        put("dotSizePx", settings.dotSizePx.toDouble().coerceIn(1.0, 24.0))
        put("gridOpacity", settings.gridOpacity.toDouble().coerceIn(0.0, 1.0))
        put("showDots", settings.showDots)
        put("dotShape", settings.dotShape.name)
        put("dotColorHex", normalizeHexColor(settings.dotColorHex, "#94A3B8"))
        put("drawingPaletteMode", settings.drawingPaletteMode.name)
        put("activeKolamPaletteId", settings.activeKolamPaletteId.ifBlank { StudioKolamPlatters.first().id }.take(64))
        put("syncPaletteDotColor", settings.syncPaletteDotColor)
        put("watermarkEnabled", settings.watermarkEnabled)
        put("shareWatermarkName", settings.shareWatermarkName.replace('\n', ' ').take(AppSettings.MAX_WATERMARK_LENGTH))
    }

    fun decodeSettings(obj: JSONObject): AppSettings {
        val defaults = AppSettings()
        val resolvedThemeMode = AppThemeMode.fromStorageKey(obj.optString("themeMode", defaults.themeMode.name))
        return AppSettings(
            homeQuickToggleEnabled = obj.optBoolean("homeQuickToggleEnabled", defaults.homeQuickToggleEnabled),
            homeStartTab = HomeStartTab.fromStorageKey(obj.optString("homeStartTab", defaults.homeStartTab.name)),
            boxPlayEnabled = obj.optBoolean("boxPlayEnabled", defaults.boxPlayEnabled),
            boxOutsideOpacity = obj.optDouble("boxOutsideOpacity", defaults.boxOutsideOpacity.toDouble()).toFloat().coerceIn(0f, 0.5f),
            stepDivisionMode = StepDivisionMode.entries.firstOrNull { it.name == obj.optString("stepDivisionMode") }
                ?: defaults.stepDivisionMode,
            stepDivideEachCount = obj.optInt("stepDivideEachCount", defaults.stepDivideEachCount).coerceIn(1, 32),
            stepDivideFullCount = obj.optInt("stepDivideFullCount", defaults.stepDivideFullCount).coerceIn(1, 64),
            compactStepBar = obj.optBoolean("compactStepBar", defaults.compactStepBar),
            autoStopAtPart = obj.optBoolean("autoStopAtPart", defaults.autoStopAtPart),
            topPatternInfo = obj.optBoolean("topPatternInfo", defaults.topPatternInfo),
            geometricAnalysis = obj.optBoolean("geometricAnalysis", defaults.geometricAnalysis),
            tapHoldFullPreview = obj.optBoolean("tapHoldFullPreview", defaults.tapHoldFullPreview),
            showGates = obj.optBoolean("showGates", defaults.showGates),
            symmetryGuides = obj.optBoolean("symmetryGuides", defaults.symmetryGuides),
            chalkGlow = obj.optBoolean("chalkGlow", defaults.chalkGlow),
            inkSplatterEffects = obj.optBoolean("inkSplatterEffects", defaults.inkSplatterEffects),
            touchMagnifierLoupe = obj.optBoolean("touchMagnifierLoupe", defaults.touchMagnifierLoupe),
            hapticFeedbackEnabled = obj.optBoolean("hapticFeedbackEnabled", defaults.hapticFeedbackEnabled),
            transparentThemeEnabled = obj.optBoolean("transparentThemeEnabled", defaults.transparentThemeEnabled),
            isDarkMode = resolvedThemeMode.isDarkFamily,
            themeMode = resolvedThemeMode,
            themePalette = AppThemePalette.fromStorageKey(obj.optString("themePalette", defaults.themePalette.name)),
            materialYouEnabled = obj.optBoolean("materialYouEnabled", defaults.materialYouEnabled),
            smoothMotionEnabled = obj.optBoolean("smoothMotionEnabled", defaults.smoothMotionEnabled),
            compactModeEnabled = obj.optBoolean("compactModeEnabled", defaults.compactModeEnabled),
            enable3dFeatures = obj.optBoolean("enable3dFeatures", defaults.enable3dFeatures),
            arQuickPlaceFallback = obj.optBoolean("arQuickPlaceFallback", defaults.arQuickPlaceFallback),
            arFreeOverlayMode = obj.optBoolean("arFreeOverlayMode", defaults.arFreeOverlayMode),
            arSnapToGrid = obj.optBoolean("arSnapToGrid", defaults.arSnapToGrid),
            arShowFloorHeightSlider = obj.optBoolean("arShowFloorHeightSlider", defaults.arShowFloorHeightSlider),
            arShowSurfaceGrid = obj.optBoolean("arShowSurfaceGrid", defaults.arShowSurfaceGrid),
            arShowStatusBanner = obj.optBoolean("arShowStatusBanner", defaults.arShowStatusBanner),
            arAutoTrackSurface = obj.optBoolean("arAutoTrackSurface", defaults.arAutoTrackSurface),
            splatterShape = SplatterShape.entries.firstOrNull { it.name == obj.optString("splatterShape") }
                ?: defaults.splatterShape,
            splatterColorSource = SplatterColorSource.entries.firstOrNull { it.name == obj.optString("splatterColorSource") }
                ?: defaults.splatterColorSource,
            splatterCount = obj.optInt("splatterCount", defaults.splatterCount).coerceIn(3, 18),
            splatterSpreadDp = obj.optDouble("splatterSpreadDp", defaults.splatterSpreadDp.toDouble()).toFloat().coerceIn(8f, 40f),
            splatterSizeDp = obj.optDouble("splatterSizeDp", defaults.splatterSizeDp.toDouble()).toFloat().coerceIn(0.8f, 4.0f),
            splatterDurationMs = obj.optLong("splatterDurationMs", defaults.splatterDurationMs).coerceIn(180L, 760L),
            splatterGravity = SplatterGravity.entries.firstOrNull { it.name == obj.optString("splatterGravity") }
                ?: defaults.splatterGravity,
            splatterShowRing = obj.optBoolean("splatterShowRing", defaults.splatterShowRing),
            splatterTrailEnabled = obj.optBoolean("splatterTrailEnabled", defaults.splatterTrailEnabled),
            floorScaleEnabled = obj.optBoolean("floorScaleEnabled", defaults.floorScaleEnabled),
            floorScaleUnit = FloorScaleUnit.entries.firstOrNull { it.name == obj.optString("floorScaleUnit") }
                ?: defaults.floorScaleUnit,
            floorWidthSquares = obj.optInt("floorWidthSquares", defaults.floorWidthSquares).coerceIn(1, 100),
            floorHeightSquares = obj.optInt("floorHeightSquares", defaults.floorHeightSquares).coerceIn(1, 100),
            floorAlignmentMode = FloorAlignmentMode.entries.firstOrNull { it.name == obj.optString("floorAlignmentMode") }
                ?: defaults.floorAlignmentMode,
            dotSpacingPx = obj.optDouble("dotSpacingPx", defaults.dotSpacingPx.toDouble()).toFloat().coerceIn(16f, 160f),
            dotSizePx = obj.optDouble("dotSizePx", defaults.dotSizePx.toDouble()).toFloat().coerceIn(1f, 20f),
            gridOpacity = obj.optDouble("gridOpacity", defaults.gridOpacity.toDouble()).toFloat().coerceIn(0f, 1f),
            showDots = obj.optBoolean("showDots", defaults.showDots),
            dotShape = DotShape.entries.firstOrNull { it.name == obj.optString("dotShape") }
                ?: defaults.dotShape,
            dotColorHex = normalizeHexColor(obj.optString("dotColorHex", defaults.dotColorHex), "#94A3B8"),
            drawingPaletteMode = DrawingPaletteMode.fromStorageKey(obj.optString("drawingPaletteMode", defaults.drawingPaletteMode.name)),
            activeKolamPaletteId = obj.optString("activeKolamPaletteId", defaults.activeKolamPaletteId)
                .ifBlank { StudioKolamPlatters.first().id },
            syncPaletteDotColor = obj.optBoolean("syncPaletteDotColor", defaults.syncPaletteDotColor),
            watermarkEnabled = obj.optBoolean("watermarkEnabled", defaults.watermarkEnabled),
            shareWatermarkName = obj.optString("shareWatermarkName", defaults.shareWatermarkName)
                .replace('\n', ' ')
                .take(AppSettings.MAX_WATERMARK_LENGTH)
        )
    }
}

/**
 * Pure, deterministic conflict-resolution & single-file Drive selection engine.
 */
object CloudSyncMerger {

    /**
     * Enforces strictly ONE canonical backup file in the user's own Google Drive.
     * Picks the primary-tagged newest file as canonical and lists any extra duplicates to delete.
     */
    fun selectCanonicalDriveFile(files: List<DriveBackupFileMeta>): CanonicalDriveSelection {
        val valid = files.filter { it.id.isNotBlank() }
        if (valid.isEmpty()) return CanonicalDriveSelection(primary = null, duplicateIdsToDelete = emptyList())

        val sorted = valid.sortedWith(
            compareByDescending<DriveBackupFileMeta> { it.isPrimaryTagged }
                .thenByDescending { it.modifiedTimeIso }
                .thenByDescending { it.sizeBytes }
        )
        val primary = sorted.first()
        val duplicates = sorted.drop(1).map { it.id }.distinct().filter { it != primary.id }
        return CanonicalDriveSelection(primary = primary, duplicateIdsToDelete = duplicates)
    }

    fun contentFingerprint(design: KolamDesign): String {
        val sortedDots = design.dots.sortedWith(compareBy<DotCoord> { it.x2 }.thenBy { it.y2 })
            .joinToString(",") { "${it.x2}:${it.y2}" }
        val openGates = design.openGates.entries
            .filter { it.value }
            .sortedWith(compareBy<Map.Entry<GateCoord, Boolean>> { it.key.x2 }.thenBy { it.key.y2 })
            .joinToString(",") { "${it.key.x2}:${it.key.y2}" }
        return "${design.name.trim().lowercase()}|${design.formula.trim().lowercase()}|$sortedDots|$openGates|${design.resolvedMarkerStrokes.size}"
    }

    /**
     * Plans which Google Drive designs need to be inserted or updated in local Room storage.
     * - Matches first by stable `cloudSyncId`.
     * - Falls back to content fingerprint so pre-sync designs on two devices never duplicate.
     * - Uses last-write-wins (`updatedAt`) when both exist, and optionally forces Drive version on manual restore.
     */
    fun planMerge(
        localDesigns: List<KolamDesign>,
        cloudDesigns: List<KolamDesign>,
        preferCloudOnConflict: Boolean = false
    ): CloudDesignMergePlan {
        val localBySyncId = localDesigns
            .filter { it.cloudSyncId.isNotBlank() }
            .associateBy { it.cloudSyncId }
        val localByFingerprint = localDesigns.associateBy { contentFingerprint(it) }

        val upserts = mutableListOf<KolamDesign>()
        var added = 0
        var updated = 0
        var favoriteChanges = 0

        for (cloud in cloudDesigns) {
            val matchedLocal = (cloud.cloudSyncId.takeIf { it.isNotBlank() }?.let { localBySyncId[it] })
                ?: localByFingerprint[contentFingerprint(cloud)]

            if (matchedLocal == null) {
                upserts.add(cloud.copy(id = 0L, isPreloaded = false))
                added++
            } else {
                val cloudIsNewer = cloud.updatedAt > matchedLocal.updatedAt
                val syncIdChanged = matchedLocal.cloudSyncId != cloud.cloudSyncId && cloud.cloudSyncId.isNotBlank()
                val favoriteDiffers = matchedLocal.isFavorite != cloud.isFavorite

                if (preferCloudOnConflict || cloudIsNewer) {
                    val merged = cloud.copy(
                        id = matchedLocal.id,
                        isPreloaded = false,
                        cloudSyncId = cloud.cloudSyncId.ifBlank { matchedLocal.cloudSyncId }
                    )
                    if (merged != matchedLocal) {
                        upserts.add(merged)
                        updated++
                        if (favoriteDiffers) favoriteChanges++
                    }
                } else if (syncIdChanged) {
                    upserts.add(matchedLocal.copy(cloudSyncId = cloud.cloudSyncId))
                    updated++
                }
            }
        }

        return CloudDesignMergePlan(
            designsToUpsertLocally = upserts,
            addedCount = added,
            updatedCount = updated,
            favoriteChangesCount = favoriteChanges
        )
    }
}
