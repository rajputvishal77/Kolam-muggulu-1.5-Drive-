package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.ui.sheets.ExpressiveThemeModeBar
import com.example.ui.sheets.ThemePlatterStrip
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CustomUiTheme
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.M3SectionHeader
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.segmentedVerticalShape

@Immutable
data class SettingsScreenUiState(
    val mirrorEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val smoothMotionEnabled: Boolean = true,
    val compactModeEnabled: Boolean = false,
    val transparentThemeEnabled: Boolean = false,
    val showGatesEnabled: Boolean = true,
    val homeQuickToggleEnabled: Boolean = true,
    val homeStartTab: HomeStartTab = HomeStartTab.LEARN,
    val designName: String = "3×3 Brahma Mudichu",
    val designFormula: String = "3×3",
    val dotCount: Int = 9,
    val savedDesignCount: Int = 1,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.ORION_INDIGO,
    val activeCustomThemeId: String? = null,
    val customThemes: List<CustomUiTheme> = emptyList(),
    val dynamicColorEnabled: Boolean = true,
    val drawingPaletteMode: DrawingPaletteMode = DrawingPaletteMode.NEW_PALETTE,
    val activeKolamPaletteName: String = "New Palette",
    val kolamPaletteSwatches: List<Color> = NewPaletteStrokeColors.take(5),
    val boxPlayEnabled: Boolean = false,
    val stepDivisionLabel: String = "Full Kolam",
    val canvasActiveCount: Int = 7,
    val splatterEnabled: Boolean = true,
    val splatterSummary: String = "Fine Dots · 18 grains",
    val enable3dFeatures: Boolean = true,
    val arFreeOverlayMode: Boolean = false,
    val arActiveOptionalCount: Int = 0,
    val arSummaryLabel: String = "Snap, Height & Guides",
    val watermarkEnabled: Boolean = true,
    val shareWatermarkName: String = AppSettings.DEFAULT_SHARE_WATERMARK,
    val cloudSignedIn: Boolean = false,
    val cloudUserLabel: String = "Optional · Sign in with Google",
    val cloudStatusBadge: String = "Local Only",
    val cloudSyncBusy: Boolean = false
)

@Immutable
data class SettingsScreenCallbacks(
    val onCloseAction: () -> Unit = {},
    val onToggleMirror: () -> Unit = {},
    val onToggleHaptics: () -> Unit = {},
    val onToggleSmoothMotion: () -> Unit = {},
    val onToggleCompactMode: () -> Unit = {},
    val onToggleTransparentTheme: () -> Unit = {},
    val onToggleShowGates: () -> Unit = {},
    val onToggleBoxPlay: (Boolean) -> Unit = {},
    val onToggleHomeQuickToggle: (Boolean) -> Unit = {},
    val onSelectHomeStartTab: (HomeStartTab) -> Unit = {},
    val onSelectThemeMode: (AppThemeMode) -> Unit = {},
    val onSelectThemePalette: (AppThemePalette) -> Unit = {},
    val onSelectCustomTheme: (String) -> Unit = {},
    val onCreateCustomTheme: () -> Unit = {},
    val onEditCustomTheme: (CustomUiTheme) -> Unit = {},
    val onToggleDynamicColor: (Boolean) -> Unit = {},
    val onOpenCourtyardGrid: () -> Unit = {},
    val onOpenLookAndFeel: () -> Unit = {},
    val onOpenLearnSteps: () -> Unit = {},
    val onOpenCanvasGuides: () -> Unit = {},
    val onOpenExportShare: () -> Unit = {},
    val onOpenKolamPalettes: () -> Unit = {},
    val onOpenChalkSplatter: () -> Unit = {},
    val onToggleEnable3dFeatures: (Boolean) -> Unit = {},
    val onOpenArCamera: () -> Unit = {},
    val onToggleWatermarkEnabled: (Boolean) -> Unit = {},
    val onUpdateShareWatermarkName: (String) -> Unit = {},
    val onResetShareWatermarkName: () -> Unit = {},
    val onOpenCloudBackup: () -> Unit = {},
    val onResetDefaults: () -> Unit = {}
)

private enum class SettingsCategoryFilter(val label: String) {
    ALL("All"),
    APPEARANCE("Theme"),
    STUDIO("Studio"),
    AR_3D("3D & AR"),
    CLOUD_SHARE("Cloud")
}

private fun matchesKeywords(query: String, vararg terms: String): Boolean {
    if (query.isEmpty()) return true
    return terms.any { it.contains(query, ignoreCase = true) }
}

/**
 * High-clarity, fast Material 3 Expressive Settings screen:
 * - Instant live search and connected ToggleButton category filters to reach any setting in 1 tap.
 * - Immutable state & remembered callbacks for minimal recompositions and smooth 120fps scrolling.
 * - Clear live status summaries, consistent 48dp+ touch targets, and segmented card grouping.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: SettingsScreenUiState,
    callbacks: SettingsScreenCallbacks,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val sectionGap = if (state.compactModeEnabled) 12.dp else 16.dp
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(SettingsCategoryFilter.ALL) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val normalizedQuery = remember(searchQuery) { searchQuery.trim() }
    val isSearching = normalizedQuery.isNotEmpty()

    // Precompute section visibility cleanly so LazyColumn skips non-matching sections
    val showCloudSection = remember(selectedFilter, normalizedQuery) {
        val catOk = isSearching || selectedFilter == SettingsCategoryFilter.ALL || selectedFilter == SettingsCategoryFilter.CLOUD_SHARE
        catOk && matchesKeywords(
            normalizedQuery,
            "cloud", "backup", "sync", "google", "drive", "account", "restore", "sign in", "single"
        )
    }
    val showAppearanceSection = remember(selectedFilter, normalizedQuery) {
        val catOk = isSearching || selectedFilter == SettingsCategoryFilter.ALL || selectedFilter == SettingsCategoryFilter.APPEARANCE
        catOk && matchesKeywords(
            normalizedQuery,
            "theme", "platter", "appearance", "dark", "light", "dusk", "oled", "system",
            "dynamic", "material you", "color", "palette", "drawing", "glass", "translucent",
            "transparent", "motion", "spring", "animation", "compact"
        )
    }
    val showHomeSection = remember(selectedFilter, normalizedQuery) {
        val catOk = isSearching || selectedFilter == SettingsCategoryFilter.ALL || selectedFilter == SettingsCategoryFilter.APPEARANCE
        catOk && matchesKeywords(
            normalizedQuery,
            "home", "navigation", "quick toggle", "learn", "explore", "start tab", "default tab"
        )
    }
    val showDrawingSection = remember(selectedFilter, normalizedQuery) {
        val catOk = isSearching || selectedFilter == SettingsCategoryFilter.ALL || selectedFilter == SettingsCategoryFilter.STUDIO
        catOk && matchesKeywords(
            normalizedQuery,
            "drawing", "feedback", "mirror", "symmetry", "gates", "haptic", "vibration", "tactile",
            "pulli", "grid", "dots", "saved", "canvas", "guides", "hud", "chalk", "glow",
            "magnifier", "loupe", "splatter", "box play", "playback", "steps", "division"
        )
    }
    val showArAndShareSection = remember(selectedFilter, normalizedQuery) {
        val catOk = isSearching ||
            selectedFilter == SettingsCategoryFilter.ALL ||
            selectedFilter == SettingsCategoryFilter.AR_3D ||
            selectedFilter == SettingsCategoryFilter.CLOUD_SHARE
        catOk && matchesKeywords(
            normalizedQuery,
            "3d", "ar", "camera", "scanner", "placement", "snap", "floor", "height", "guides",
            "watermark", "brand", "export", "share", "png", "svg", "pdf"
        )
    }
    val showResetSection = !isSearching && selectedFilter == SettingsCategoryFilter.ALL
    val anyVisible = showCloudSection || showAppearanceSection || showHomeSection || showDrawingSection || showArAndShareSection

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(sectionGap),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_screen_root")
    ) {
        // 1. Expressive Header
        item(key = "settings_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.Settings,
                    polygon = MaterialShapes.Cookie6Sided,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp,
                    contentDescription = "Settings"
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.themeMode.label} · ${state.activeKolamPaletteName} · ${if (state.enable3dFeatures) "3D On" else "3D Off"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalIconButton(
                    onClick = callbacks.onCloseAction,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier
                        .size(48.dp)
                        .m3SpringPress()
                        .testTag("settings_header_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Settings"
                    )
                }
            }
        }

        // 1b. Instant Search & Category Quick-Filter Bar
        item(key = "settings_search_filter", contentType = "search") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(40) },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Search theme, AR, watermark, haptics, cloud…",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search settings",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.testTag("settings_search_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear settings search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerHigh,
                        unfocusedContainerColor = scheme.surfaceContainer,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )

                // Connected M3 Expressive Category Filter Bar
                if (!isSearching) {
                    val filters = SettingsCategoryFilter.entries
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_category_filter_row")
                    ) {
                        filters.forEachIndexed { idx, filter ->
                            val selected = selectedFilter == filter
                            val shapes = when (idx) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                filters.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = selected,
                                onCheckedChange = { selectedFilter = filter },
                                shapes = shapes,
                                colors = ToggleButtonDefaults.toggleButtonColors(
                                    containerColor = scheme.surfaceContainer,
                                    contentColor = scheme.onSurfaceVariant,
                                    checkedContainerColor = scheme.primaryContainer,
                                    checkedContentColor = scheme.onPrimaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = filter.label,
                                    style = if (selected) MaterialTheme.typography.labelMediumEmphasized
                                    else MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!anyVisible) {
            item(key = "settings_search_empty", contentType = "empty") {
                Surface(
                    color = scheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No settings match \"$normalizedQuery\"",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = scheme.onSurface
                        )
                        FilledTonalButton(
                            onClick = { searchQuery = "" },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_search_empty_clear")
                        ) {
                            Text("Clear Search")
                        }
                    }
                }
            }
        }

        // 2. Section: Cloud Backup & Sync
        if (showCloudSection) {
            item(key = "cloud_backup_section", contentType = "section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3SectionHeader(
                        title = "Google Drive Backup",
                        subtitle = "Single backup file saved only in your own Google Drive",
                        icon = if (state.cloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                        polygon = MaterialShapes.Cookie9Sided
                    )
                    SettingsNavRowCard(
                        icon = if (state.cloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                        polygon = MaterialShapes.Cookie9Sided,
                        title = if (state.cloudSignedIn) "Your Google Drive" else "Connect Your Google Drive",
                        subtitle = state.cloudUserLabel,
                        badgeText = if (state.cloudSyncBusy) "Syncing…" else state.cloudStatusBadge,
                        shape = RoundedCornerShape(22.dp),
                        onClick = callbacks.onOpenCloudBackup,
                        testTag = "setting_cloud_backup_card"
                    )
                }
            }
        }

        // 3. Section: Appearance & Theme Platter
        if (showAppearanceSection) {
            item(key = "appearance_section", contentType = "section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeCustomTheme = state.activeCustomThemeId?.let { id ->
                        state.customThemes.firstOrNull { it.id == id }
                    }
                    M3SectionHeader(
                        title = "Theme & Appearance",
                        subtitle = when {
                            activeCustomTheme != null -> "${state.themeMode.label} · Custom: ${activeCustomTheme.cleanName}"
                            state.dynamicColorEnabled && supportsDynamic -> "${state.themeMode.label} · Material You Dynamic"
                            else -> "${state.themeMode.label} · ${state.themePalette.label}"
                        },
                        icon = Icons.Rounded.Contrast,
                        polygon = MaterialShapes.Flower,
                        trailing = {
                            Surface(
                                color = scheme.secondaryContainer,
                                shape = CircleShape,
                                modifier = Modifier
                                    .m3SpringPress()
                                    .clip(CircleShape)
                                    .clickable(onClick = callbacks.onOpenLookAndFeel)
                                    .testTag("bento_look_and_feel")
                            ) {
                                Text(
                                    text = "Full View",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Top segmented card: Brightness Mode + Theme Platter (tonal layering, no HorizontalDivider)
                        Surface(
                            color = scheme.surfaceContainer,
                            shape = segmentedVerticalShape(0, 5),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "Brightness Mode",
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    color = scheme.onSurfaceVariant
                                )
                                ExpressiveThemeModeBar(
                                    selectedMode = state.themeMode,
                                    onSelectMode = callbacks.onSelectThemeMode,
                                    testTagPrefix = "settings_theme"
                                )
                                Surface(
                                    color = scheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Color Platter",
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            color = scheme.onSurfaceVariant
                                        )
                                        ThemePlatterStrip(
                                            selectedPalette = state.themePalette,
                                            dynamicColorEnabled = state.dynamicColorEnabled && supportsDynamic,
                                            customThemes = state.customThemes,
                                            activeCustomThemeId = state.activeCustomThemeId,
                                            onSelectDynamic = { callbacks.onToggleDynamicColor(true) },
                                            onSelectPalette = callbacks.onSelectThemePalette,
                                            onSelectCustomTheme = callbacks.onSelectCustomTheme,
                                            onCreateCustomTheme = callbacks.onCreateCustomTheme,
                                            onEditCustomTheme = callbacks.onEditCustomTheme
                                        )
                                    }
                                }
                            }
                        }

                        SettingsNavRowCard(
                            icon = Icons.Rounded.ColorLens,
                            polygon = MaterialShapes.Sunny,
                            title = "Drawing Color Platter",
                            subtitle = state.activeKolamPaletteName,
                            shape = segmentedVerticalShape(1, 5),
                            onClick = callbacks.onOpenKolamPalettes,
                            testTag = "setting_color_palettes_card",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    state.kolamPaletteSwatches.take(4).forEach { col ->
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(0.75.dp, scheme.outlineVariant, CircleShape)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.BlurOn,
                            polygon = MaterialShapes.Cookie6Sided,
                            title = "Translucent Glass Panels",
                            subtitle = "Frosted floating surfaces over the Kolam canvas",
                            checked = state.transparentThemeEnabled,
                            shape = segmentedVerticalShape(2, 5),
                            onCheckedChange = { callbacks.onToggleTransparentTheme() },
                            testTag = "quick_toggle_transparent_theme"
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Animation,
                            polygon = MaterialShapes.Clover4Leaf,
                            title = "Expressive Spring Motion",
                            subtitle = "Physics springs across controls, tabs & sheets",
                            checked = state.smoothMotionEnabled,
                            shape = segmentedVerticalShape(3, 5),
                            onCheckedChange = { callbacks.onToggleSmoothMotion() },
                            testTag = "quick_toggle_smooth_motion"
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Compress,
                            polygon = MaterialShapes.Gem,
                            title = "Compact Controls",
                            subtitle = "Tighter vertical density across toolbars and lists",
                            checked = state.compactModeEnabled,
                            shape = segmentedVerticalShape(4, 5),
                            onCheckedChange = { callbacks.onToggleCompactMode() },
                            testTag = "quick_toggle_compact"
                        )
                    }
                }
            }
        }

        // 4. Section: Home & Navigation
        if (showHomeSection) {
            item(key = "home_section", contentType = "section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3SectionHeader(
                        title = "Home & Navigation",
                        subtitle = "Choose which section opens first on Home",
                        icon = Icons.Rounded.Home,
                        polygon = MaterialShapes.Sunny
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Explore,
                            polygon = MaterialShapes.Cookie6Sided,
                            title = "Home Quick Toggle",
                            subtitle = "Show an instant Learn / Explore switcher at the top",
                            checked = state.homeQuickToggleEnabled,
                            shape = segmentedVerticalShape(0, 2),
                            onCheckedChange = callbacks.onToggleHomeQuickToggle,
                            testTag = "setting_home_quick_toggle"
                        )
                        Surface(
                            color = scheme.surfaceContainer,
                            shape = segmentedVerticalShape(1, 2),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = "Show First on Home",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = scheme.onSurface
                                )
                                val startTabs = HomeStartTab.entries
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    startTabs.forEachIndexed { idx, tab ->
                                        val selected = state.homeStartTab == tab
                                        val shapes = when (idx) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            startTabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        }
                                        ToggleButton(
                                            checked = selected,
                                            onCheckedChange = { callbacks.onSelectHomeStartTab(tab) },
                                            shapes = shapes,
                                            colors = ToggleButtonDefaults.toggleButtonColors(
                                                containerColor = scheme.surfaceContainerHigh,
                                                contentColor = scheme.onSurfaceVariant,
                                                checkedContainerColor = scheme.primaryContainer,
                                                checkedContentColor = scheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("setting_home_start_${tab.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = if (tab == HomeStartTab.LEARN) Icons.Rounded.School else Icons.Rounded.Explore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = tab.label,
                                                style = if (selected) MaterialTheme.typography.labelLargeEmphasized
                                                else MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Section: Studio, Drawing & Learn
        if (showDrawingSection) {
            item(key = "studio_drawing_section", contentType = "section") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3SectionHeader(
                        title = "Studio, Drawing & Learn",
                        subtitle = "Dot grids, guides, symmetry, haptics & playback",
                        icon = Icons.Rounded.Palette,
                        polygon = MaterialShapes.Gem
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Flip,
                            polygon = MaterialShapes.Clover4Leaf,
                            title = "Mirror Symmetry",
                            subtitle = "Reflect drawn strokes automatically across symmetry axes",
                            checked = state.mirrorEnabled,
                            shape = segmentedVerticalShape(0, 8),
                            onCheckedChange = { callbacks.onToggleMirror() },
                            testTag = "quick_toggle_mirror"
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.GridOn,
                            polygon = MaterialShapes.Cookie6Sided,
                            title = "Show Gate Nodes",
                            subtitle = "Display interactive gate toggles on the Draw canvas",
                            checked = state.showGatesEnabled,
                            shape = segmentedVerticalShape(1, 8),
                            onCheckedChange = { callbacks.onToggleShowGates() },
                            testTag = "quick_toggle_gates"
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Vibration,
                            polygon = MaterialShapes.Sunny,
                            title = "Haptic Feedback",
                            subtitle = "Subtle tactile ticks on dot & gate snaps",
                            checked = state.hapticsEnabled,
                            shape = segmentedVerticalShape(2, 8),
                            onCheckedChange = { callbacks.onToggleHaptics() },
                            testTag = "setting_haptic_vibration"
                        )
                        SettingsSwitchRow(
                            icon = Icons.Rounded.CropFree,
                            polygon = MaterialShapes.Cookie6Sided,
                            title = "Box Play Focus",
                            subtitle = if (state.boxPlayEnabled) {
                                "Active · Animate strokes inside a movable focus box"
                            } else {
                                "Focus Learn playback inside a resizable square region"
                            },
                            checked = state.boxPlayEnabled,
                            shape = segmentedVerticalShape(3, 8),
                            onCheckedChange = callbacks.onToggleBoxPlay,
                            testTag = "setting_box_play_main_toggle"
                        )
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Grid4x4,
                            polygon = MaterialShapes.Cookie6Sided,
                            title = "Pulli Grid & Saved Dots",
                            subtitle = "${state.designName} · ${state.designFormula} (${state.dotCount} dots)",
                            badgeText = "${state.savedDesignCount} saved",
                            shape = segmentedVerticalShape(4, 8),
                            onClick = callbacks.onOpenCourtyardGrid,
                            testTag = "bento_courtyard_grid"
                        )
                        SettingsNavRowCard(
                            icon = Icons.Rounded.PlayCircle,
                            polygon = MaterialShapes.Sunny,
                            title = "Learn, Box Play & Steps",
                            subtitle = if (state.boxPlayEnabled) {
                                "Box Play On · ${state.stepDivisionLabel}"
                            } else {
                                "Step divisions (${state.stepDivisionLabel}) & playback rules"
                            },
                            badgeText = if (state.boxPlayEnabled) "Box On" else null,
                            shape = segmentedVerticalShape(5, 8),
                            onClick = callbacks.onOpenLearnSteps,
                            testTag = "bento_playback"
                        )
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Tune,
                            polygon = MaterialShapes.Clover4Leaf,
                            title = "Canvas & Guides",
                            subtitle = "HUD, symmetry guides, chalk glow & magnifier loupe",
                            badgeText = "${state.canvasActiveCount}/7 On",
                            shape = segmentedVerticalShape(6, 8),
                            onClick = callbacks.onOpenCanvasGuides,
                            testTag = "bento_canvas_guides"
                        )
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Grain,
                            polygon = MaterialShapes.Flower,
                            title = "Chalk Splatter Effects",
                            subtitle = if (state.splatterEnabled) state.splatterSummary else "Paused · Tap to customize grains",
                            badgeText = if (state.splatterEnabled) "On" else "Off",
                            shape = segmentedVerticalShape(7, 8),
                            onClick = callbacks.onOpenChalkSplatter,
                            testTag = "setting_custom_splatter_card"
                        )
                    }
                }
            }
        }

        // 6. Section: 3D, AR & Export
        if (showArAndShareSection) {
            item(key = "ar_export_section", contentType = "section") {
                val showArRows = isSearching || selectedFilter != SettingsCategoryFilter.CLOUD_SHARE
                val showShareRows = isSearching || selectedFilter != SettingsCategoryFilter.AR_3D

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3SectionHeader(
                        title = when {
                            showArRows && showShareRows -> "3D, AR & Export"
                            showArRows -> "3D & AR Features"
                            else -> "Watermark & Export"
                        },
                        subtitle = if (showArRows) {
                            "3D/AR tools, camera placement, watermark & exports"
                        } else {
                            "Brand watermark badge & PNG / SVG / PDF export"
                        },
                        icon = if (showArRows) Icons.Rounded.ViewInAr else Icons.Rounded.Share,
                        polygon = MaterialShapes.Cookie9Sided
                    )

                    val rowCount = (if (showArRows) (if (state.enable3dFeatures) 2 else 1) else 0) +
                        (if (showShareRows) 2 else 0)
                    var cursor = 0

                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (showArRows) {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.ViewInAr,
                                polygon = MaterialShapes.Cookie9Sided,
                                title = "3D & AR Features",
                                subtitle = if (state.enable3dFeatures) {
                                    "On · AR camera tab, 3D scanner & Pure 3D models"
                                } else {
                                    "Off · All 3D scanner & AR camera tools hidden"
                                },
                                checked = state.enable3dFeatures,
                                shape = segmentedVerticalShape(cursor++, rowCount),
                                onCheckedChange = callbacks.onToggleEnable3dFeatures,
                                testTag = "setting_enable_3d_features"
                            )
                            if (state.enable3dFeatures) {
                                SettingsNavRowCard(
                                    icon = Icons.Rounded.ViewInAr,
                                    polygon = MaterialShapes.Gem,
                                    title = "AR Camera Placement",
                                    subtitle = state.arSummaryLabel,
                                    badgeText = if (state.arActiveOptionalCount > 0) "${state.arActiveOptionalCount} On" else "Default",
                                    shape = segmentedVerticalShape(cursor++, rowCount),
                                    onClick = callbacks.onOpenArCamera,
                                    testTag = "bento_ar_camera"
                                )
                            }
                        }

                        if (showShareRows) {
                            SettingsShareWatermarkCard(
                                watermarkEnabled = state.watermarkEnabled,
                                watermarkName = state.shareWatermarkName,
                                shape = segmentedVerticalShape(cursor++, rowCount),
                                onToggleWatermarkEnabled = callbacks.onToggleWatermarkEnabled,
                                onWatermarkChange = callbacks.onUpdateShareWatermarkName,
                                onResetWatermark = callbacks.onResetShareWatermarkName
                            )
                            SettingsNavRowCard(
                                icon = Icons.Rounded.Share,
                                polygon = MaterialShapes.Cookie6Sided,
                                title = "Export & Share",
                                subtitle = "High-res PNG, Vector SVG & Printable A4 PDF",
                                shape = segmentedVerticalShape(cursor, rowCount),
                                onClick = callbacks.onOpenExportShare,
                                testTag = "bento_export_share"
                            )
                        }
                    }
                }
            }
        }

        // 7. Clean Preferences Reset Footer
        if (showResetSection) {
            item(key = "settings_reset_footer", contentType = "footer") {
                Surface(
                    color = scheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showResetConfirm = true }
                        .testTag("setting_reset_defaults_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OrionPolygonBadge(
                            icon = Icons.Rounded.RestartAlt,
                            polygon = MaterialShapes.Cookie6Sided,
                            containerColor = scheme.errorContainer.copy(alpha = 0.72f),
                            contentColor = scheme.onErrorContainer,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset Preferences to Defaults",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Restores theme, guides & AR toggles — keeps all saved designs",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = scheme.primary
                )
            },
            title = { Text("Reset Preferences?") },
            text = {
                Text(
                    "This restores theme, canvas guides, playback, AR, and watermark settings to their defaults. Your saved Kolam designs, uploaded photos, and cloud backups will not be touched."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        callbacks.onResetDefaults()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.testTag("setting_reset_defaults_confirm")
                ) {
                    Text("Reset Defaults")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirm = false },
                    modifier = Modifier.testTag("setting_reset_defaults_cancel")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OrionPolygonBadge(
                icon = icon,
                polygon = polygon,
                containerColor = if (checked) scheme.primaryContainer else scheme.surfaceContainerHigh,
                contentColor = if (checked) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsNavRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    polygon: RoundedPolygon = MaterialShapes.Cookie6Sided,
    shape: Shape = RoundedCornerShape(20.dp),
    badgeText: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainer,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .m3SpringPress(pressedScale = 0.985f)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OrionPolygonBadge(
                icon = icon,
                polygon = polygon,
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            color = scheme.primaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsShareWatermarkCard(
    watermarkEnabled: Boolean,
    watermarkName: String,
    shape: Shape,
    onToggleWatermarkEnabled: (Boolean) -> Unit,
    onWatermarkChange: (String) -> Unit,
    onResetWatermark: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val focusManager = LocalFocusManager.current
    var draftName by remember { mutableStateOf(watermarkName) }
    LaunchedEffect(watermarkName) {
        if (watermarkName != draftName) {
            draftName = watermarkName
        }
    }
    val resolvedPreview = draftName
        .replace('\n', ' ')
        .trim()
        .take(AppSettings.MAX_WATERMARK_LENGTH)
        .ifBlank { AppSettings.DEFAULT_SHARE_WATERMARK }
    val isModified = draftName.trim() != AppSettings.DEFAULT_SHARE_WATERMARK

    Surface(
        color = scheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_share_watermark_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleWatermarkEnabled(!watermarkEnabled) }
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.Badge,
                    polygon = MaterialShapes.Cookie9Sided,
                    containerColor = if (watermarkEnabled) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    contentColor = if (watermarkEnabled) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Watermark",
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (watermarkEnabled) {
                            "On · Camera photos, 3D captures & exports"
                        } else {
                            "Off · Clean unmarked photos, 3D & exports"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = watermarkEnabled,
                    onCheckedChange = onToggleWatermarkEnabled,
                    modifier = Modifier.testTag("setting_watermark_enabled_switch")
                )
            }

            AnimatedVisibility(
                visible = watermarkEnabled,
                enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec())
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { incoming ->
                            val cleaned = incoming
                                .replace('\n', ' ')
                                .take(AppSettings.MAX_WATERMARK_LENGTH)
                            draftName = cleaned
                            onWatermarkChange(cleaned)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Watermark label") },
                        placeholder = { Text(AppSettings.DEFAULT_SHARE_WATERMARK) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        trailingIcon = {
                            if (draftName.isNotEmpty() && draftName != AppSettings.DEFAULT_SHARE_WATERMARK) {
                                IconButton(
                                    onClick = {
                                        draftName = ""
                                        onWatermarkChange("")
                                    },
                                    modifier = Modifier.testTag("setting_watermark_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear watermark text"
                                    )
                                }
                            }
                        },
                        supportingText = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Preview badge:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isModified) {
                                        Surface(
                                            color = scheme.secondaryContainer,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .m3SpringPress()
                                                .clip(CircleShape)
                                                .clickable {
                                                    draftName = AppSettings.DEFAULT_SHARE_WATERMARK
                                                    onResetWatermark()
                                                }
                                                .testTag("setting_watermark_reset_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Replay,
                                                    contentDescription = "Reset share watermark to default",
                                                    tint = scheme.onSecondaryContainer,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Reset",
                                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                                    color = scheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        color = scheme.primaryContainer,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = resolvedPreview,
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            fontWeight = FontWeight.Bold,
                                            color = scheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setting_watermark_name_input")
                    )
                }
            }
        }
    }
}
