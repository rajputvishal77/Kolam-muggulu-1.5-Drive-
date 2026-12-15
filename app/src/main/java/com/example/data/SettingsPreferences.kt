package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.DotShape
import com.example.engine.FloorAlignmentMode
import com.example.engine.FloorScaleUnit
import com.example.engine.SplatterColorSource
import com.example.engine.SplatterGravity
import com.example.engine.SplatterShape
import com.example.engine.SplatterStyleConfig
import com.example.engine.StepDivisionMode
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CustomUiTheme
import com.example.ui.theme.CustomUiThemeCodec
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.StudioKolamPlatters
import com.example.ui.theme.findKolamPlatter
import com.example.ui.theme.resolveActiveBrushColor
import com.example.ui.theme.resolveActiveBrushHex
import com.example.ui.theme.resolveActiveDotColor
import com.example.ui.theme.resolveActiveStrokeColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.kolamDataStore: DataStore<Preferences> by preferencesDataStore(name = "kolam_studio_prefs")

/**
 * Controls which section appears first on the Home screen when switching between Learn and Explore.
 */
enum class HomeStartTab(val label: String) {
    LEARN("Learn"),
    EXPLORE("Explore");

    companion object {
        fun fromStorageKey(key: String?): HomeStartTab =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: LEARN
    }
}

@Immutable
data class AppSettings(
    // Home Quick Toggle (Learn / Explore)
    val homeQuickToggleEnabled: Boolean = true,
    val homeStartTab: HomeStartTab = HomeStartTab.LEARN,

    // Playback & Learning Controls
    val boxPlayEnabled: Boolean = false,
    val boxOutsideOpacity: Float = 0.22f,
    val stepDivisionMode: StepDivisionMode = StepDivisionMode.DIVIDE_EACH_STROKE,
    val stepDivideEachCount: Int = 2,
    val stepDivideFullCount: Int = 8,
    val compactStepBar: Boolean = true,
    val autoStopAtPart: Boolean = false,
    val topPatternInfo: Boolean = true,
    val geometricAnalysis: Boolean = true,
    val tapHoldFullPreview: Boolean = true,
    val showGates: Boolean = true,
    val symmetryGuides: Boolean = true,
    val chalkGlow: Boolean = true,
    val inkSplatterEffects: Boolean = true,
    val touchMagnifierLoupe: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val transparentThemeEnabled: Boolean = false,

    // Kolam Studio Material 3 Expressive Theme (System, Light, Dark, Dusk, OLED + Theme Platter + Custom Themes + Material You)
    val isDarkMode: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val themePalette: AppThemePalette = AppThemePalette.KOLAM_STUDIO,
    val activeCustomThemeId: String? = null,
    val customThemes: List<CustomUiTheme> = emptyList(),
    val materialYouEnabled: Boolean = false,
    val smoothMotionEnabled: Boolean = true,
    val compactModeEnabled: Boolean = false,

    // 3D & AR Features Master Toggle
    val enable3dFeatures: Boolean = true,

    // AR Camera Controls
    val arQuickPlaceFallback: Boolean = true,
    val arFreeOverlayMode: Boolean = false,
    val arSnapToGrid: Boolean = false,
    val arShowFloorHeightSlider: Boolean = false,
    val arShowSurfaceGrid: Boolean = false,
    val arShowStatusBanner: Boolean = false,
    val arAutoTrackSurface: Boolean = true,

    // Custom Splatter Designer Settings
    val splatterShape: SplatterShape = SplatterShape.GRAINS,
    val splatterColorSource: SplatterColorSource = SplatterColorSource.RICE_WHITE,
    val splatterCount: Int = 7,
    val splatterSpreadDp: Float = 16f,
    val splatterSizeDp: Float = 1.6f,
    val splatterDurationMs: Long = 380L,
    val splatterGravity: SplatterGravity = SplatterGravity.SUBTLE,
    val splatterShowRing: Boolean = false,
    val splatterTrailEnabled: Boolean = false,

    // Floor Scale
    val floorScaleEnabled: Boolean = false,
    val floorScaleUnit: FloorScaleUnit = FloorScaleUnit.FT_1,
    val floorWidthSquares: Int = 10,
    val floorHeightSquares: Int = 10,
    val floorAlignmentMode: FloorAlignmentMode = FloorAlignmentMode.SQUARE_EQUALS_DOT_STEP,

    // Dot Styling & Drawing Color Palette Mode (Theme Platter / New Palette / Opposite to Theme)
    val dotSpacingPx: Float = 48f,
    val dotSizePx: Float = 3.6f,
    val gridOpacity: Float = 0.35f,
    val showDots: Boolean = true,
    val dotShape: DotShape = DotShape.CIRCLE,
    val dotColorHex: String = "#94A3B8",
    val drawingPaletteMode: DrawingPaletteMode = DrawingPaletteMode.NEW_PALETTE,
    val activeKolamPaletteId: String = StudioKolamPlatters.first().id,
    val syncPaletteDotColor: Boolean = true,

    // Share & Export Branding
    val watermarkEnabled: Boolean = true,
    val shareWatermarkName: String = DEFAULT_SHARE_WATERMARK
) {
    companion object {
        const val DEFAULT_SHARE_WATERMARK = "KOLAM STUDIO"
        const val MAX_WATERMARK_LENGTH = 28
    }

    val activeCustomTheme: CustomUiTheme?
        get() = activeCustomThemeId
            ?.takeIf { it.isNotBlank() }
            ?.let { targetId -> customThemes.firstOrNull { it.id == targetId } }

    val resolvedShareWatermark: String
        get() = shareWatermarkName
            .replace('\n', ' ')
            .trim()
            .take(MAX_WATERMARK_LENGTH)
            .ifBlank { DEFAULT_SHARE_WATERMARK }
    val splatterConfig: SplatterStyleConfig
        get() = SplatterStyleConfig(
            presetId = "custom",
            shape = splatterShape,
            colorSource = splatterColorSource,
            dropletCount = splatterCount.coerceIn(3, 18),
            spreadDp = splatterSpreadDp.coerceIn(8f, 40f),
            sizeDp = splatterSizeDp.coerceIn(0.8f, 4.0f),
            durationMs = splatterDurationMs.coerceIn(180L, 760L),
            gravity = splatterGravity,
            showRing = splatterShowRing,
            trailEnabled = splatterTrailEnabled
        )

    val splatterDisplayName: String
        get() = "${splatterShape.label} · ${splatterColorSource.label}"

    val activeDrawingPaletteLabel: String
        get() = when (drawingPaletteMode) {
            DrawingPaletteMode.STUDIO_PLATTER -> findKolamPlatter(activeKolamPaletteId).name
            DrawingPaletteMode.NEW_PALETTE -> drawingPaletteMode.label
            DrawingPaletteMode.OPPOSITE_TO_THEME -> drawingPaletteMode.label
        }

    fun strokeColorsForSurface(surfaceColor: Color): List<Color> =
        resolveActiveStrokeColors(drawingPaletteMode, surfaceColor, activeKolamPaletteId)

    fun brushColorForSurface(surfaceColor: Color, brushHex: String): Color =
        resolveActiveBrushColor(drawingPaletteMode, surfaceColor, brushHex, activeKolamPaletteId)

    fun brushHexForSurface(surfaceColor: Color, brushHex: String): String =
        resolveActiveBrushHex(drawingPaletteMode, surfaceColor, brushHex, activeKolamPaletteId)

    fun dotColorForSurface(surfaceColor: Color): Color =
        resolveActiveDotColor(drawingPaletteMode, surfaceColor, dotColorHex, activeKolamPaletteId, syncPaletteDotColor)
}

@Immutable
data class DriveSessionMetadata(
    val connected: Boolean = false,
    val connectionMode: String = "",
    val linkedFileUri: String = "",
    val accountEmail: String = "",
    val accountName: String = "",
    val accountPhotoUrl: String = "",
    val backupFileId: String = "",
    val backupFileName: String = "Kolam Studio Backup.json",
    val backupFileSizeBytes: Long = 0L
)

class SettingsPreferences(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.kolamDataStore

    companion object {
        private const val STARTUP_CACHE_NAME = "kolam_startup_cache"
        private const val CACHE_HOME_START_TAB = "home_start_tab"
        private const val CACHE_HOME_QUICK_TOGGLE = "home_quick_toggle_enabled"
        private const val CACHE_THEME_MODE = "theme_mode"
        private const val CACHE_THEME_PALETTE = "theme_palette"
        private const val CACHE_ACTIVE_CUSTOM_THEME_ID = "active_custom_theme_id"
        private const val CACHE_CUSTOM_THEMES_JSON = "custom_themes_json"
        private const val CACHE_MATERIAL_YOU = "material_you_enabled"
        private const val CACHE_TRANSPARENT_THEME = "transparent_theme"
        private const val CACHE_SMOOTH_MOTION = "smooth_motion_enabled"
        private const val CACHE_ENABLE_3D = "enable_3d_features"
        private const val CACHE_STITCH_MIGRATED_V1 = "stitch_theme_v1_migrated"

        /**
         * Reads a tiny synchronous snapshot of startup-visible settings so Frame 1 opens directly
         * on the user's saved Home Start Tab and theme without a Learn → Explore flash.
         */
        fun readStartupSnapshot(context: Context): AppSettings {
            val sp = context.applicationContext.getSharedPreferences(STARTUP_CACHE_NAME, Context.MODE_PRIVATE)
            val migrated = sp.getBoolean(CACHE_STITCH_MIGRATED_V1, false)
            val themeMode = if (migrated) {
                AppThemeMode.fromStorageKey(sp.getString(CACHE_THEME_MODE, null))
            } else {
                AppThemeMode.DARK
            }
            val themePalette = if (migrated) {
                AppThemePalette.fromStorageKey(sp.getString(CACHE_THEME_PALETTE, null))
            } else {
                AppThemePalette.KOLAM_STUDIO
            }
            val materialYou = if (migrated) sp.getBoolean(CACHE_MATERIAL_YOU, false) else false
            if (!migrated) {
                sp.edit()
                    .putString(CACHE_THEME_MODE, themeMode.name)
                    .putString(CACHE_THEME_PALETTE, themePalette.name)
                    .putBoolean(CACHE_MATERIAL_YOU, false)
                    .putBoolean(CACHE_STITCH_MIGRATED_V1, true)
                    .apply()
            }
            val customThemes = CustomUiThemeCodec.decodeList(sp.getString(CACHE_CUSTOM_THEMES_JSON, null))
            val activeCustomId = if (migrated) {
                sp.getString(CACHE_ACTIVE_CUSTOM_THEME_ID, null)
                    ?.takeIf { id -> id.isNotBlank() && customThemes.any { it.id == id } }
            } else null
            return AppSettings(
                homeQuickToggleEnabled = sp.getBoolean(CACHE_HOME_QUICK_TOGGLE, true),
                homeStartTab = HomeStartTab.fromStorageKey(sp.getString(CACHE_HOME_START_TAB, null)),
                isDarkMode = themeMode.isDarkFamily,
                themeMode = themeMode,
                themePalette = themePalette,
                activeCustomThemeId = activeCustomId,
                customThemes = customThemes,
                materialYouEnabled = materialYou,
                transparentThemeEnabled = sp.getBoolean(CACHE_TRANSPARENT_THEME, false),
                smoothMotionEnabled = sp.getBoolean(CACHE_SMOOTH_MOTION, true),
                enable3dFeatures = sp.getBoolean(CACHE_ENABLE_3D, true)
            )
        }

        fun writeStartupSnapshot(context: Context, settings: AppSettings) {
            val sp = context.applicationContext.getSharedPreferences(STARTUP_CACHE_NAME, Context.MODE_PRIVATE)
            sp.edit()
                .putString(CACHE_HOME_START_TAB, settings.homeStartTab.name)
                .putBoolean(CACHE_HOME_QUICK_TOGGLE, settings.homeQuickToggleEnabled)
                .putString(CACHE_THEME_MODE, settings.themeMode.name)
                .putString(CACHE_THEME_PALETTE, settings.themePalette.name)
                .putString(CACHE_ACTIVE_CUSTOM_THEME_ID, settings.activeCustomThemeId.orEmpty())
                .putString(CACHE_CUSTOM_THEMES_JSON, CustomUiThemeCodec.encodeList(settings.customThemes))
                .putBoolean(CACHE_MATERIAL_YOU, settings.materialYouEnabled)
                .putBoolean(CACHE_TRANSPARENT_THEME, settings.transparentThemeEnabled)
                .putBoolean(CACHE_SMOOTH_MOTION, settings.smoothMotionEnabled)
                .putBoolean(CACHE_ENABLE_3D, settings.enable3dFeatures)
                .putBoolean(CACHE_STITCH_MIGRATED_V1, true)
                .apply()
        }
    }

    private object Keys {
        val HOME_QUICK_TOGGLE_ENABLED = booleanPreferencesKey("home_quick_toggle_enabled")
        val HOME_START_TAB = stringPreferencesKey("home_start_tab")
        val DRAWING_PALETTE_MODE = stringPreferencesKey("drawing_palette_mode")

        val BOX_PLAY_ENABLED = booleanPreferencesKey("box_play_enabled")
        val BOX_OUTSIDE_OPACITY = floatPreferencesKey("box_outside_opacity")
        val STEP_DIVISION_MODE = stringPreferencesKey("step_division_mode")
        val STEP_DIVIDE_EACH = intPreferencesKey("step_divide_each")
        val STEP_DIVIDE_FULL = intPreferencesKey("step_divide_full")
        val COMPACT_STEP_BAR = booleanPreferencesKey("compact_step_bar")
        val AUTO_STOP_AT_PART = booleanPreferencesKey("auto_stop_at_part")
        val TOP_PATTERN_INFO = booleanPreferencesKey("top_pattern_info")
        val GEOMETRIC_ANALYSIS = booleanPreferencesKey("geometric_analysis")
        val TAP_HOLD_FULL = booleanPreferencesKey("tap_hold_full")
        val SHOW_GATES = booleanPreferencesKey("show_gates")
        val SYMMETRY_GUIDES = booleanPreferencesKey("symmetry_guides")
        val CHALK_GLOW = booleanPreferencesKey("chalk_glow")
        val INK_SPLATTER = booleanPreferencesKey("ink_splatter")
        val TOUCH_MAGNIFIER = booleanPreferencesKey("touch_magnifier")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val TRANSPARENT_THEME = booleanPreferencesKey("transparent_theme")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val ACTIVE_CUSTOM_THEME_ID = stringPreferencesKey("active_custom_theme_id")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val MATERIAL_YOU = booleanPreferencesKey("material_you_enabled")
        val STITCH_THEME_MIGRATED_V1 = booleanPreferencesKey("stitch_theme_v1_migrated")
        val SMOOTH_MOTION = booleanPreferencesKey("smooth_motion_enabled")
        val COMPACT_MODE = booleanPreferencesKey("compact_mode_enabled")
        val ENABLE_3D_FEATURES = booleanPreferencesKey("enable_3d_features")
        val AR_QUICK_PLACE_FALLBACK = booleanPreferencesKey("ar_quick_place_fallback")
        val AR_FREE_OVERLAY_MODE = booleanPreferencesKey("ar_free_overlay_mode")
        val AR_SNAP_TO_GRID = booleanPreferencesKey("ar_snap_to_grid")
        val AR_SHOW_FLOOR_HEIGHT_SLIDER = booleanPreferencesKey("ar_show_floor_height_slider")
        val AR_SHOW_SURFACE_GRID = booleanPreferencesKey("ar_show_surface_grid")
        val AR_SHOW_STATUS_BANNER = booleanPreferencesKey("ar_show_status_banner")
        val AR_AUTO_TRACK_SURFACE = booleanPreferencesKey("ar_auto_track_surface")
        val HAS_SEEDED_DEFAULTS = booleanPreferencesKey("has_seeded_defaults")
        val LAST_ACTIVE_DESIGN_ID = longPreferencesKey("last_active_design_id")

        val SPLATTER_SHAPE = stringPreferencesKey("splatter_shape")
        val SPLATTER_COLOR_SOURCE = stringPreferencesKey("splatter_color_source")
        val SPLATTER_COUNT = intPreferencesKey("splatter_count")
        val SPLATTER_SPREAD_DP = floatPreferencesKey("splatter_spread_dp")
        val SPLATTER_SIZE_DP = floatPreferencesKey("splatter_size_dp")
        val SPLATTER_DURATION_MS = longPreferencesKey("splatter_duration_ms")
        val SPLATTER_GRAVITY = stringPreferencesKey("splatter_gravity")
        val SPLATTER_SHOW_RING = booleanPreferencesKey("splatter_show_ring")
        val SPLATTER_TRAIL_ENABLED = booleanPreferencesKey("splatter_trail_enabled")

        val FLOOR_SCALE_ENABLED = booleanPreferencesKey("floor_scale_enabled")
        val FLOOR_SCALE_UNIT = stringPreferencesKey("floor_scale_unit")
        val FLOOR_WIDTH_SQ = intPreferencesKey("floor_width_sq")
        val FLOOR_HEIGHT_SQ = intPreferencesKey("floor_height_sq")
        val FLOOR_ALIGN_MODE = stringPreferencesKey("floor_align_mode")

        val DOT_SPACING_PX = floatPreferencesKey("dot_spacing_px")
        val DOT_SIZE_PX = floatPreferencesKey("dot_size_px")
        val GRID_OPACITY = floatPreferencesKey("grid_opacity")
        val SHOW_DOTS = booleanPreferencesKey("show_dots")
        val DOT_SHAPE = stringPreferencesKey("dot_shape")
        val DOT_COLOR_HEX = stringPreferencesKey("dot_color_hex")
        val ACTIVE_KOLAM_PALETTE_ID = stringPreferencesKey("active_kolam_palette_id")
        val SYNC_PALETTE_DOT_COLOR = booleanPreferencesKey("sync_palette_dot_color")
        val WATERMARK_ENABLED = booleanPreferencesKey("watermark_enabled")
        val SHARE_WATERMARK_NAME = stringPreferencesKey("share_watermark_name")
        val CLOUD_AUTO_SYNC_ENABLED = booleanPreferencesKey("cloud_auto_sync_enabled")
        val LAST_CLOUD_SYNC_AT_MS = longPreferencesKey("last_cloud_sync_at_ms")
        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val DRIVE_CONNECTION_MODE = stringPreferencesKey("drive_connection_mode")
        val DRIVE_LINKED_FILE_URI = stringPreferencesKey("drive_linked_file_uri")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val DRIVE_ACCOUNT_NAME = stringPreferencesKey("drive_account_name")
        val DRIVE_ACCOUNT_PHOTO_URL = stringPreferencesKey("drive_account_photo_url")
        val DRIVE_BACKUP_FILE_ID = stringPreferencesKey("drive_backup_file_id")
        val DRIVE_BACKUP_FILE_NAME = stringPreferencesKey("drive_backup_file_name")
        val DRIVE_BACKUP_FILE_SIZE_BYTES = longPreferencesKey("drive_backup_file_size_bytes")
    }

    private fun readSettings(prefs: Preferences): AppSettings {
        val stitchMigrated = prefs[Keys.STITCH_THEME_MIGRATED_V1] == true
        val resolvedThemeMode = if (stitchMigrated) {
            AppThemeMode.fromStorageKey(prefs[Keys.THEME_MODE])
        } else {
            AppThemeMode.DARK
        }
        val resolvedPalette = if (stitchMigrated) {
            AppThemePalette.fromStorageKey(prefs[Keys.THEME_PALETTE])
        } else {
            AppThemePalette.KOLAM_STUDIO
        }
        val resolvedMaterialYou = if (stitchMigrated) (prefs[Keys.MATERIAL_YOU] ?: false) else false
        val parsedCustomThemes = CustomUiThemeCodec.decodeList(prefs[Keys.CUSTOM_THEMES_JSON])
        val resolvedCustomId = if (stitchMigrated) {
            prefs[Keys.ACTIVE_CUSTOM_THEME_ID]
                ?.takeIf { id -> id.isNotBlank() && parsedCustomThemes.any { it.id == id } }
        } else null
        return AppSettings(
            homeQuickToggleEnabled = prefs[Keys.HOME_QUICK_TOGGLE_ENABLED] ?: true,
            homeStartTab = HomeStartTab.fromStorageKey(prefs[Keys.HOME_START_TAB]),
            drawingPaletteMode = DrawingPaletteMode.fromStorageKey(prefs[Keys.DRAWING_PALETTE_MODE]),
            boxPlayEnabled = prefs[Keys.BOX_PLAY_ENABLED] ?: false,
            boxOutsideOpacity = prefs[Keys.BOX_OUTSIDE_OPACITY] ?: 0.22f,
            stepDivisionMode = runCatching {
                StepDivisionMode.valueOf(prefs[Keys.STEP_DIVISION_MODE] ?: StepDivisionMode.DIVIDE_EACH_STROKE.name)
            }.getOrDefault(StepDivisionMode.DIVIDE_EACH_STROKE),
            stepDivideEachCount = prefs[Keys.STEP_DIVIDE_EACH] ?: 2,
            stepDivideFullCount = prefs[Keys.STEP_DIVIDE_FULL] ?: 8,
            compactStepBar = prefs[Keys.COMPACT_STEP_BAR] ?: true,
            autoStopAtPart = prefs[Keys.AUTO_STOP_AT_PART] ?: false,
            topPatternInfo = prefs[Keys.TOP_PATTERN_INFO] ?: true,
            geometricAnalysis = prefs[Keys.GEOMETRIC_ANALYSIS] ?: true,
            tapHoldFullPreview = prefs[Keys.TAP_HOLD_FULL] ?: true,
            showGates = prefs[Keys.SHOW_GATES] ?: true,
            symmetryGuides = prefs[Keys.SYMMETRY_GUIDES] ?: true,
            chalkGlow = prefs[Keys.CHALK_GLOW] ?: true,
            inkSplatterEffects = prefs[Keys.INK_SPLATTER] ?: true,
            touchMagnifierLoupe = prefs[Keys.TOUCH_MAGNIFIER] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            transparentThemeEnabled = prefs[Keys.TRANSPARENT_THEME] ?: false,
            isDarkMode = resolvedThemeMode.isDarkFamily,
            themeMode = resolvedThemeMode,
            themePalette = resolvedPalette,
            activeCustomThemeId = resolvedCustomId,
            customThemes = parsedCustomThemes,
            materialYouEnabled = resolvedMaterialYou,
            smoothMotionEnabled = prefs[Keys.SMOOTH_MOTION] ?: true,
            compactModeEnabled = prefs[Keys.COMPACT_MODE] ?: false,
            enable3dFeatures = prefs[Keys.ENABLE_3D_FEATURES] ?: true,
            arQuickPlaceFallback = prefs[Keys.AR_QUICK_PLACE_FALLBACK] ?: true,
            arFreeOverlayMode = prefs[Keys.AR_FREE_OVERLAY_MODE] ?: false,
            arSnapToGrid = prefs[Keys.AR_SNAP_TO_GRID] ?: false,
            arShowFloorHeightSlider = prefs[Keys.AR_SHOW_FLOOR_HEIGHT_SLIDER] ?: false,
            arShowSurfaceGrid = prefs[Keys.AR_SHOW_SURFACE_GRID] ?: false,
            arShowStatusBanner = prefs[Keys.AR_SHOW_STATUS_BANNER] ?: false,
            arAutoTrackSurface = prefs[Keys.AR_AUTO_TRACK_SURFACE] ?: true,
            splatterShape = runCatching {
                SplatterShape.valueOf(prefs[Keys.SPLATTER_SHAPE] ?: SplatterShape.GRAINS.name)
            }.getOrDefault(SplatterShape.GRAINS),
            splatterColorSource = runCatching {
                SplatterColorSource.valueOf(prefs[Keys.SPLATTER_COLOR_SOURCE] ?: SplatterColorSource.RICE_WHITE.name)
            }.getOrDefault(SplatterColorSource.RICE_WHITE),
            splatterCount = (prefs[Keys.SPLATTER_COUNT] ?: 7).coerceIn(3, 18),
            splatterSpreadDp = (prefs[Keys.SPLATTER_SPREAD_DP] ?: 16f).coerceIn(8f, 40f),
            splatterSizeDp = (prefs[Keys.SPLATTER_SIZE_DP] ?: 1.6f).coerceIn(0.8f, 4.0f),
            splatterDurationMs = (prefs[Keys.SPLATTER_DURATION_MS] ?: 380L).coerceIn(180L, 760L),
            splatterGravity = runCatching {
                SplatterGravity.valueOf(prefs[Keys.SPLATTER_GRAVITY] ?: SplatterGravity.SUBTLE.name)
            }.getOrDefault(SplatterGravity.SUBTLE),
            splatterShowRing = prefs[Keys.SPLATTER_SHOW_RING] ?: false,
            splatterTrailEnabled = prefs[Keys.SPLATTER_TRAIL_ENABLED] ?: false,
            floorScaleEnabled = prefs[Keys.FLOOR_SCALE_ENABLED] ?: false,
            floorScaleUnit = runCatching {
                FloorScaleUnit.valueOf(prefs[Keys.FLOOR_SCALE_UNIT] ?: FloorScaleUnit.FT_1.name)
            }.getOrDefault(FloorScaleUnit.FT_1),
            floorWidthSquares = prefs[Keys.FLOOR_WIDTH_SQ] ?: 10,
            floorHeightSquares = prefs[Keys.FLOOR_HEIGHT_SQ] ?: 10,
            floorAlignmentMode = runCatching {
                FloorAlignmentMode.valueOf(prefs[Keys.FLOOR_ALIGN_MODE] ?: FloorAlignmentMode.SQUARE_EQUALS_DOT_STEP.name)
            }.getOrDefault(FloorAlignmentMode.SQUARE_EQUALS_DOT_STEP),
            dotSpacingPx = prefs[Keys.DOT_SPACING_PX] ?: 48f,
            dotSizePx = prefs[Keys.DOT_SIZE_PX] ?: 3.6f,
            gridOpacity = prefs[Keys.GRID_OPACITY] ?: 0.35f,
            showDots = prefs[Keys.SHOW_DOTS] ?: true,
            dotShape = runCatching {
                DotShape.valueOf(prefs[Keys.DOT_SHAPE] ?: DotShape.CIRCLE.name)
            }.getOrDefault(DotShape.CIRCLE),
            dotColorHex = prefs[Keys.DOT_COLOR_HEX] ?: "#94A3B8",
            activeKolamPaletteId = prefs[Keys.ACTIVE_KOLAM_PALETTE_ID] ?: StudioKolamPlatters.first().id,
            syncPaletteDotColor = prefs[Keys.SYNC_PALETTE_DOT_COLOR] ?: true,
            watermarkEnabled = prefs[Keys.WATERMARK_ENABLED] ?: true,
            shareWatermarkName = prefs[Keys.SHARE_WATERMARK_NAME] ?: AppSettings.DEFAULT_SHARE_WATERMARK
        )
    }

    val settingsFlow: Flow<AppSettings> = dataStore.data
        .map { readSettings(it) }
        .distinctUntilChanged()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        dataStore.edit { prefs ->
            val current = readSettings(prefs)
            val rawUpdated = transform(current)
            val updated = rawUpdated.copy(
                isDarkMode = rawUpdated.themeMode.isDarkFamily,
                splatterCount = rawUpdated.splatterCount.coerceIn(3, 18),
                splatterSpreadDp = rawUpdated.splatterSpreadDp.coerceIn(8f, 40f),
                splatterSizeDp = rawUpdated.splatterSizeDp.coerceIn(0.8f, 4.0f),
                splatterDurationMs = rawUpdated.splatterDurationMs.coerceIn(180L, 760L),
                shareWatermarkName = rawUpdated.shareWatermarkName
                    .replace('\n', ' ')
                    .take(AppSettings.MAX_WATERMARK_LENGTH)
            )
            if (updated == current && prefs[Keys.STITCH_THEME_MIGRATED_V1] == true) return@edit
            if (prefs[Keys.STITCH_THEME_MIGRATED_V1] != true) {
                prefs[Keys.STITCH_THEME_MIGRATED_V1] = true
                prefs[Keys.THEME_MODE] = updated.themeMode.name
                prefs[Keys.THEME_PALETTE] = updated.themePalette.name
                prefs[Keys.MATERIAL_YOU] = updated.materialYouEnabled
                prefs[Keys.IS_DARK_MODE] = updated.isDarkMode
            }

            if (updated.homeQuickToggleEnabled != current.homeQuickToggleEnabled) prefs[Keys.HOME_QUICK_TOGGLE_ENABLED] = updated.homeQuickToggleEnabled
            if (updated.homeStartTab != current.homeStartTab) prefs[Keys.HOME_START_TAB] = updated.homeStartTab.name
            if (updated.drawingPaletteMode != current.drawingPaletteMode) prefs[Keys.DRAWING_PALETTE_MODE] = updated.drawingPaletteMode.name
            if (updated.boxPlayEnabled != current.boxPlayEnabled) prefs[Keys.BOX_PLAY_ENABLED] = updated.boxPlayEnabled
            if (updated.boxOutsideOpacity != current.boxOutsideOpacity) prefs[Keys.BOX_OUTSIDE_OPACITY] = updated.boxOutsideOpacity
            if (updated.stepDivisionMode != current.stepDivisionMode) prefs[Keys.STEP_DIVISION_MODE] = updated.stepDivisionMode.name
            if (updated.stepDivideEachCount != current.stepDivideEachCount) prefs[Keys.STEP_DIVIDE_EACH] = updated.stepDivideEachCount
            if (updated.stepDivideFullCount != current.stepDivideFullCount) prefs[Keys.STEP_DIVIDE_FULL] = updated.stepDivideFullCount
            if (updated.compactStepBar != current.compactStepBar) prefs[Keys.COMPACT_STEP_BAR] = updated.compactStepBar
            if (updated.autoStopAtPart != current.autoStopAtPart) prefs[Keys.AUTO_STOP_AT_PART] = updated.autoStopAtPart
            if (updated.topPatternInfo != current.topPatternInfo) prefs[Keys.TOP_PATTERN_INFO] = updated.topPatternInfo
            if (updated.geometricAnalysis != current.geometricAnalysis) prefs[Keys.GEOMETRIC_ANALYSIS] = updated.geometricAnalysis
            if (updated.tapHoldFullPreview != current.tapHoldFullPreview) prefs[Keys.TAP_HOLD_FULL] = updated.tapHoldFullPreview
            if (updated.showGates != current.showGates) prefs[Keys.SHOW_GATES] = updated.showGates
            if (updated.symmetryGuides != current.symmetryGuides) prefs[Keys.SYMMETRY_GUIDES] = updated.symmetryGuides
            if (updated.chalkGlow != current.chalkGlow) prefs[Keys.CHALK_GLOW] = updated.chalkGlow
            if (updated.inkSplatterEffects != current.inkSplatterEffects) prefs[Keys.INK_SPLATTER] = updated.inkSplatterEffects
            if (updated.touchMagnifierLoupe != current.touchMagnifierLoupe) prefs[Keys.TOUCH_MAGNIFIER] = updated.touchMagnifierLoupe
            if (updated.hapticFeedbackEnabled != current.hapticFeedbackEnabled) prefs[Keys.HAPTIC_FEEDBACK] = updated.hapticFeedbackEnabled
            if (updated.transparentThemeEnabled != current.transparentThemeEnabled) prefs[Keys.TRANSPARENT_THEME] = updated.transparentThemeEnabled
            if (updated.themeMode != current.themeMode) {
                prefs[Keys.THEME_MODE] = updated.themeMode.name
                prefs[Keys.IS_DARK_MODE] = updated.themeMode.isDarkFamily
            }
            if (updated.themePalette != current.themePalette) prefs[Keys.THEME_PALETTE] = updated.themePalette.name
            if (updated.activeCustomThemeId != current.activeCustomThemeId) {
                prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = updated.activeCustomThemeId.orEmpty()
            }
            if (updated.customThemes != current.customThemes) {
                prefs[Keys.CUSTOM_THEMES_JSON] = CustomUiThemeCodec.encodeList(updated.customThemes)
            }
            if (updated.materialYouEnabled != current.materialYouEnabled) prefs[Keys.MATERIAL_YOU] = updated.materialYouEnabled
            if (updated.smoothMotionEnabled != current.smoothMotionEnabled) prefs[Keys.SMOOTH_MOTION] = updated.smoothMotionEnabled
            if (updated.compactModeEnabled != current.compactModeEnabled) prefs[Keys.COMPACT_MODE] = updated.compactModeEnabled
            if (updated.enable3dFeatures != current.enable3dFeatures) prefs[Keys.ENABLE_3D_FEATURES] = updated.enable3dFeatures
            if (updated.arQuickPlaceFallback != current.arQuickPlaceFallback) prefs[Keys.AR_QUICK_PLACE_FALLBACK] = updated.arQuickPlaceFallback
            if (updated.arFreeOverlayMode != current.arFreeOverlayMode) prefs[Keys.AR_FREE_OVERLAY_MODE] = updated.arFreeOverlayMode
            if (updated.arSnapToGrid != current.arSnapToGrid) prefs[Keys.AR_SNAP_TO_GRID] = updated.arSnapToGrid
            if (updated.arShowFloorHeightSlider != current.arShowFloorHeightSlider) prefs[Keys.AR_SHOW_FLOOR_HEIGHT_SLIDER] = updated.arShowFloorHeightSlider
            if (updated.arShowSurfaceGrid != current.arShowSurfaceGrid) prefs[Keys.AR_SHOW_SURFACE_GRID] = updated.arShowSurfaceGrid
            if (updated.arShowStatusBanner != current.arShowStatusBanner) prefs[Keys.AR_SHOW_STATUS_BANNER] = updated.arShowStatusBanner
            if (updated.arAutoTrackSurface != current.arAutoTrackSurface) prefs[Keys.AR_AUTO_TRACK_SURFACE] = updated.arAutoTrackSurface
            if (updated.splatterShape != current.splatterShape) prefs[Keys.SPLATTER_SHAPE] = updated.splatterShape.name
            if (updated.splatterColorSource != current.splatterColorSource) prefs[Keys.SPLATTER_COLOR_SOURCE] = updated.splatterColorSource.name
            if (updated.splatterCount != current.splatterCount) prefs[Keys.SPLATTER_COUNT] = updated.splatterCount
            if (updated.splatterSpreadDp != current.splatterSpreadDp) prefs[Keys.SPLATTER_SPREAD_DP] = updated.splatterSpreadDp
            if (updated.splatterSizeDp != current.splatterSizeDp) prefs[Keys.SPLATTER_SIZE_DP] = updated.splatterSizeDp
            if (updated.splatterDurationMs != current.splatterDurationMs) prefs[Keys.SPLATTER_DURATION_MS] = updated.splatterDurationMs
            if (updated.splatterGravity != current.splatterGravity) prefs[Keys.SPLATTER_GRAVITY] = updated.splatterGravity.name
            if (updated.splatterShowRing != current.splatterShowRing) prefs[Keys.SPLATTER_SHOW_RING] = updated.splatterShowRing
            if (updated.splatterTrailEnabled != current.splatterTrailEnabled) prefs[Keys.SPLATTER_TRAIL_ENABLED] = updated.splatterTrailEnabled
            if (updated.floorScaleEnabled != current.floorScaleEnabled) prefs[Keys.FLOOR_SCALE_ENABLED] = updated.floorScaleEnabled
            if (updated.floorScaleUnit != current.floorScaleUnit) prefs[Keys.FLOOR_SCALE_UNIT] = updated.floorScaleUnit.name
            if (updated.floorWidthSquares != current.floorWidthSquares) prefs[Keys.FLOOR_WIDTH_SQ] = updated.floorWidthSquares
            if (updated.floorHeightSquares != current.floorHeightSquares) prefs[Keys.FLOOR_HEIGHT_SQ] = updated.floorHeightSquares
            if (updated.floorAlignmentMode != current.floorAlignmentMode) prefs[Keys.FLOOR_ALIGN_MODE] = updated.floorAlignmentMode.name
            if (updated.dotSpacingPx != current.dotSpacingPx) prefs[Keys.DOT_SPACING_PX] = updated.dotSpacingPx
            if (updated.dotSizePx != current.dotSizePx) prefs[Keys.DOT_SIZE_PX] = updated.dotSizePx
            if (updated.gridOpacity != current.gridOpacity) prefs[Keys.GRID_OPACITY] = updated.gridOpacity
            if (updated.showDots != current.showDots) prefs[Keys.SHOW_DOTS] = updated.showDots
            if (updated.dotShape != current.dotShape) prefs[Keys.DOT_SHAPE] = updated.dotShape.name
            if (updated.dotColorHex != current.dotColorHex) prefs[Keys.DOT_COLOR_HEX] = updated.dotColorHex
            if (updated.activeKolamPaletteId != current.activeKolamPaletteId) prefs[Keys.ACTIVE_KOLAM_PALETTE_ID] = updated.activeKolamPaletteId
            if (updated.syncPaletteDotColor != current.syncPaletteDotColor) prefs[Keys.SYNC_PALETTE_DOT_COLOR] = updated.syncPaletteDotColor
            if (updated.watermarkEnabled != current.watermarkEnabled) prefs[Keys.WATERMARK_ENABLED] = updated.watermarkEnabled
            if (updated.shareWatermarkName != current.shareWatermarkName) prefs[Keys.SHARE_WATERMARK_NAME] = updated.shareWatermarkName
            writeStartupSnapshot(appContext, updated)
        }
    }

    val hasSeededDefaultsFlow: Flow<Boolean> = dataStore.data
        .map { it[Keys.HAS_SEEDED_DEFAULTS] ?: false }
        .distinctUntilChanged()

    suspend fun markDefaultsSeeded() {
        dataStore.edit { prefs ->
            if (prefs[Keys.HAS_SEEDED_DEFAULTS] != true) {
                prefs[Keys.HAS_SEEDED_DEFAULTS] = true
            }
        }
    }

    val lastActiveDesignIdFlow: Flow<Long> = dataStore.data
        .map { it[Keys.LAST_ACTIVE_DESIGN_ID] ?: 0L }
        .distinctUntilChanged()

    suspend fun setLastActiveDesignId(id: Long) {
        dataStore.edit { prefs ->
            if (prefs[Keys.LAST_ACTIVE_DESIGN_ID] != id) {
                prefs[Keys.LAST_ACTIVE_DESIGN_ID] = id
            }
        }
    }

    val cloudAutoSyncEnabledFlow: Flow<Boolean> = dataStore.data
        .map { it[Keys.CLOUD_AUTO_SYNC_ENABLED] ?: true }
        .distinctUntilChanged()

    suspend fun setCloudAutoSyncEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            if (prefs[Keys.CLOUD_AUTO_SYNC_ENABLED] != enabled) {
                prefs[Keys.CLOUD_AUTO_SYNC_ENABLED] = enabled
            }
        }
    }

    val lastCloudSyncAtMsFlow: Flow<Long> = dataStore.data
        .map { it[Keys.LAST_CLOUD_SYNC_AT_MS] ?: 0L }
        .distinctUntilChanged()

    suspend fun setLastCloudSyncAtMs(epochMs: Long) {
        val safe = epochMs.coerceAtLeast(0L)
        dataStore.edit { prefs ->
            if (prefs[Keys.LAST_CLOUD_SYNC_AT_MS] != safe) {
                prefs[Keys.LAST_CLOUD_SYNC_AT_MS] = safe
            }
        }
    }

    val driveSessionMetadataFlow: Flow<DriveSessionMetadata> = dataStore.data
        .map { prefs ->
            DriveSessionMetadata(
                connected = prefs[Keys.DRIVE_CONNECTED] ?: false,
                connectionMode = prefs[Keys.DRIVE_CONNECTION_MODE] ?: "",
                linkedFileUri = prefs[Keys.DRIVE_LINKED_FILE_URI] ?: "",
                accountEmail = prefs[Keys.DRIVE_ACCOUNT_EMAIL] ?: "",
                accountName = prefs[Keys.DRIVE_ACCOUNT_NAME] ?: "",
                accountPhotoUrl = prefs[Keys.DRIVE_ACCOUNT_PHOTO_URL] ?: "",
                backupFileId = prefs[Keys.DRIVE_BACKUP_FILE_ID] ?: "",
                backupFileName = prefs[Keys.DRIVE_BACKUP_FILE_NAME] ?: "Kolam Studio Backup.json",
                backupFileSizeBytes = prefs[Keys.DRIVE_BACKUP_FILE_SIZE_BYTES] ?: 0L
            )
        }
        .distinctUntilChanged()

    suspend fun saveDriveSessionMetadata(metadata: DriveSessionMetadata) {
        dataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = metadata.connected
            prefs[Keys.DRIVE_CONNECTION_MODE] = metadata.connectionMode.take(32)
            prefs[Keys.DRIVE_LINKED_FILE_URI] = metadata.linkedFileUri.take(1024)
            prefs[Keys.DRIVE_ACCOUNT_EMAIL] = metadata.accountEmail.take(254)
            prefs[Keys.DRIVE_ACCOUNT_NAME] = metadata.accountName.take(120)
            prefs[Keys.DRIVE_ACCOUNT_PHOTO_URL] = metadata.accountPhotoUrl.take(512)
            prefs[Keys.DRIVE_BACKUP_FILE_ID] = metadata.backupFileId.take(160)
            prefs[Keys.DRIVE_BACKUP_FILE_NAME] = metadata.backupFileName.ifBlank { "Kolam Studio Backup.json" }.take(120)
            prefs[Keys.DRIVE_BACKUP_FILE_SIZE_BYTES] = metadata.backupFileSizeBytes.coerceAtLeast(0L)
        }
    }

    suspend fun clearDriveSessionMetadata() {
        dataStore.edit { prefs ->
            prefs[Keys.DRIVE_CONNECTED] = false
            prefs.remove(Keys.DRIVE_CONNECTION_MODE)
            prefs.remove(Keys.DRIVE_LINKED_FILE_URI)
            prefs.remove(Keys.DRIVE_ACCOUNT_EMAIL)
            prefs.remove(Keys.DRIVE_ACCOUNT_NAME)
            prefs.remove(Keys.DRIVE_ACCOUNT_PHOTO_URL)
            prefs.remove(Keys.DRIVE_BACKUP_FILE_ID)
            prefs.remove(Keys.DRIVE_BACKUP_FILE_SIZE_BYTES)
        }
    }
}
