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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.ui.sheets.ExpressiveThemeModeBar
import com.example.ui.sheets.ThemePlatterStrip
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CustomUiTheme
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.RobotoMonoFontFamily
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
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val themePalette: AppThemePalette = AppThemePalette.KOLAM_STUDIO,
    val activeCustomThemeId: String? = null,
    val customThemes: List<CustomUiTheme> = emptyList(),
    val dynamicColorEnabled: Boolean = false,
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
    CLOUD("Cloud")
}

private fun matchesSettingsQuery(query: String, vararg keywords: String): Boolean {
    if (query.isBlank()) return true
    val tokens = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
    val haystack = keywords.joinToString(" ").lowercase()
    return tokens.all { token -> haystack.contains(token) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    state: SettingsScreenUiState,
    callbacks: SettingsScreenCallbacks,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategoryFilter.ALL) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val q = searchQuery.trim()
    val isSearching = q.isNotBlank()
    val inCategory: (SettingsCategoryFilter) -> Boolean = { cat ->
        isSearching || selectedCategory == SettingsCategoryFilter.ALL || selectedCategory == cat
    }

    val showQuickGrid = !isSearching && selectedCategory == SettingsCategoryFilter.ALL

    val showAppearanceHero = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "theme", "appearance", "dark", "light", "system", "brightness", "color", "platter",
        "palette", "material you", "wallpaper", "dynamic", "custom theme", state.themePalette.label
    )
    val showKolamPalette = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "kolam", "stroke", "colors", "palette", "drawing", "chalk", state.activeKolamPaletteName
    )
    val showTransparentGlass = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "transparent", "glass", "frosted", "blur", "bars", "theme"
    )
    val showCompactMode = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "compact", "dense", "layout", "spacing", "small"
    )
    val showSmoothMotion = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "smooth", "motion", "spring", "animation", "expressive"
    )
    val showHomeQuickToggle = inCategory(SettingsCategoryFilter.APPEARANCE) && matchesSettingsQuery(
        q, "home", "explore", "learn", "toggle", "quick", "start", "tab"
    )
    val showAppearanceSection = showAppearanceHero || showKolamPalette || showTransparentGlass ||
        showCompactMode || showSmoothMotion || showHomeQuickToggle

    val showDotsRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "dots", "pulli", "grid", "lattice", "courtyard", "formula", state.designFormula
    )
    val showLearnStepsRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "learn", "step", "playback", "box play", "division", "auto-stop", state.stepDivisionLabel
    )
    val showCanvasGuidesRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "canvas", "guides", "symmetry", "loupe", "magnifier", "glow", "hud", "gates"
    )
    val showSplatterRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "chalk", "splatter", "particles", "grains", "podi", "trail", state.splatterSummary
    )
    val showMirrorRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "mirror", "symmetry", "weave", "draw"
    )
    val showGatesRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "gates", "nodes", "diamonds", "draw"
    )
    val showHapticsRow = inCategory(SettingsCategoryFilter.STUDIO) && matchesSettingsQuery(
        q, "haptics", "vibration", "tactile", "feedback"
    )
    val showStudioSection = showDotsRow || showLearnStepsRow || showCanvasGuidesRow ||
        showSplatterRow || showMirrorRow || showGatesRow || showHapticsRow

    val show3dToggleRow = inCategory(SettingsCategoryFilter.AR_3D) && matchesSettingsQuery(
        q, "3d", "ar", "camera", "projection", "floor", "wall", "enable"
    )
    val showArToolsRow = inCategory(SettingsCategoryFilter.AR_3D) && state.enable3dFeatures && matchesSettingsQuery(
        q, "ar", "camera", "snap", "grid", "height", "slider", "overlay", "surface", state.arSummaryLabel
    )
    val showArSection = show3dToggleRow || showArToolsRow

    val showCloudRow = inCategory(SettingsCategoryFilter.CLOUD) && matchesSettingsQuery(
        q, "cloud", "backup", "google", "drive", "sync", "restore", "sign in", "account"
    )
    val showWatermarkRow = inCategory(SettingsCategoryFilter.CLOUD) && matchesSettingsQuery(
        q, "watermark", "signature", "export", "share", "label", state.shareWatermarkName
    )
    val showExportRow = inCategory(SettingsCategoryFilter.CLOUD) && matchesSettingsQuery(
        q, "export", "share", "png", "svg", "pdf", "video", "print"
    )
    val showCloudShareSection = showCloudRow || showWatermarkRow || showExportRow

    val showResetSection = !isSearching && selectedCategory == SettingsCategoryFilter.ALL
    val hasAnyResults = showAppearanceSection || showStudioSection || showArSection || showCloudShareSection

    val borderStroke = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f))

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // 1. Compact Header + Close
        item(key = "settings_header", contentType = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio Settings",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.designName} · ${state.dotCount} Pulli · ${state.savedDesignCount} saved",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = RobotoMonoFontFamily,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalIconButton(
                    onClick = callbacks.onCloseAction,
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .m3SpringPress()
                        .testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Settings",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Search Bar + Compact Category Filter Row
        item(key = "settings_search_filter", contentType = "search") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search theme, steps, AR, cloud…",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.testTag("settings_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )

                val filters = SettingsCategoryFilter.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    filters.forEachIndexed { idx, filter ->
                        val selected = selectedCategory == filter && !isSearching
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            filters.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = selected,
                            onCheckedChange = {
                                selectedCategory = filter
                                if (isSearching) {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                }
                            },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = scheme.surfaceContainerLow,
                                contentColor = scheme.onSurfaceVariant,
                                checkedContainerColor = scheme.primaryContainer,
                                checkedContentColor = scheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .testTag("settings_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filter.label,
                                style = if (selected) MaterialTheme.typography.labelSmallEmphasized
                                else MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Fast 2×2 Quick Toggles Bento Grid (Zero-scroll access to daily studio toggles)
        if (showQuickGrid) {
            item(key = "settings_quick_grid", contentType = "quick_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickToggleBentoTile(
                            icon = Icons.Rounded.Flip,
                            title = "Mirror",
                            status = if (state.mirrorEnabled) "On" else "Off",
                            active = state.mirrorEnabled,
                            onClick = callbacks.onToggleMirror,
                            testTag = "setting_quick_mirror",
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleBentoTile(
                            icon = Icons.Rounded.Vibration,
                            title = "Haptics",
                            status = if (state.hapticsEnabled) "On" else "Off",
                            active = state.hapticsEnabled,
                            onClick = callbacks.onToggleHaptics,
                            testTag = "setting_quick_haptics",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickToggleBentoTile(
                            icon = Icons.Rounded.CropFree,
                            title = "Box Play",
                            status = if (state.boxPlayEnabled) "Focus" else "Full",
                            active = state.boxPlayEnabled,
                            onClick = { callbacks.onToggleBoxPlay(!state.boxPlayEnabled) },
                            testTag = "setting_quick_box_play",
                            modifier = Modifier.weight(1f)
                        )
                        QuickToggleBentoTile(
                            icon = Icons.Rounded.ViewInAr,
                            title = "3D & AR",
                            status = if (state.enable3dFeatures) "Ready" else "Off",
                            active = state.enable3dFeatures,
                            onClick = { callbacks.onToggleEnable3dFeatures(!state.enable3dFeatures) },
                            testTag = "setting_quick_3d_ar",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Empty search fallback
        if (!hasAnyResults) {
            item(key = "settings_empty_search", contentType = "empty") {
                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = RoundedCornerShape(20.dp),
                    border = borderStroke,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No settings match \"$q\"",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = scheme.onSurface
                        )
                        TextButton(onClick = { searchQuery = "" }) {
                            Text("Clear Search")
                        }
                    }
                }
            }
        }

        // 4. Appearance & Theme Section (Compact Segmented Cards with 4.dp gaps)
        if (showAppearanceSection) {
            item(key = "settings_section_appearance", contentType = "section") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsGroupLabel("APPEARANCE & THEME")

                    val rowsCount = listOf(
                        showAppearanceHero,
                        showKolamPalette,
                        showTransparentGlass,
                        showCompactMode,
                        showSmoothMotion,
                        showHomeQuickToggle
                    ).count { it }
                    var cursor = 0

                    if (showAppearanceHero) {
                        val shape = segmentedVerticalShape(cursor++, rowsCount)
                        Surface(
                            color = scheme.surfaceContainerLow,
                            shape = shape,
                            border = borderStroke,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setting_appearance_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                ExpressiveThemeModeBar(
                                    selectedMode = state.themeMode,
                                    onSelectMode = callbacks.onSelectThemeMode
                                )

                                ThemePlatterStrip(
                                    selectedPalette = state.themePalette,
                                    activeCustomThemeId = state.activeCustomThemeId,
                                    customThemes = state.customThemes,
                                    dynamicColorEnabled = state.dynamicColorEnabled,
                                    onSelectDynamic = { callbacks.onToggleDynamicColor(true) },
                                    onSelectPalette = callbacks.onSelectThemePalette,
                                    onSelectCustomTheme = callbacks.onSelectCustomTheme,
                                    onCreateCustomTheme = callbacks.onCreateCustomTheme,
                                    onEditCustomTheme = callbacks.onEditCustomTheme
                                )

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { callbacks.onToggleDynamicColor(!state.dynamicColorEnabled) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Contrast,
                                                contentDescription = null,
                                                tint = if (state.dynamicColorEnabled) scheme.primary else scheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Wallpaper Dynamic Color",
                                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                                    color = scheme.onSurface
                                                )
                                                Text(
                                                    text = "Use Android Material You tones",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = scheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = state.dynamicColorEnabled,
                                            onCheckedChange = callbacks.onToggleDynamicColor,
                                            modifier = Modifier.testTag("setting_dynamic_color_switch")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showKolamPalette) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.ColorLens,
                            title = "Kolam Stroke Palette",
                            subtitle = state.activeKolamPaletteName,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenKolamPalettes,
                            testTag = "bento_kolam_palettes",
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    state.kolamPaletteSwatches.take(4).forEach { swatch ->
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(1.dp, scheme.outlineVariant, CircleShape)
                                        )
                                    }
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }

                    if (showTransparentGlass) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.BlurOn,
                            title = "Frosted Glass Bars",
                            subtitle = "Translucent canvas overlays",
                            checked = state.transparentThemeEnabled,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = { callbacks.onToggleTransparentTheme() },
                            testTag = "setting_transparent_theme"
                        )
                    }

                    if (showCompactMode) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Compress,
                            title = "Compact Layout",
                            subtitle = "Tighter toolbar spacing",
                            checked = state.compactModeEnabled,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = { callbacks.onToggleCompactMode() },
                            testTag = "setting_compact_mode"
                        )
                    }

                    if (showSmoothMotion) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Animation,
                            title = "Expressive Motion",
                            subtitle = "Fluid M3 spring transitions",
                            checked = state.smoothMotionEnabled,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = { callbacks.onToggleSmoothMotion() },
                            testTag = "setting_smooth_motion"
                        )
                    }

                    if (showHomeQuickToggle) {
                        val shape = segmentedVerticalShape(cursor, rowsCount)
                        Surface(
                            color = scheme.surfaceContainerLow,
                            shape = shape,
                            border = borderStroke,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { callbacks.onToggleHomeQuickToggle(!state.homeQuickToggleEnabled) }
                                ) {
                                    StitchRowIcon(
                                        icon = Icons.Rounded.Home,
                                        highlighted = state.homeQuickToggleEnabled
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Home Start Tab",
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = scheme.onSurface
                                        )
                                        Text(
                                            text = if (state.homeQuickToggleEnabled) "Quick Explore/Learn switch on" else "Start directly on selected tab",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Switch(
                                        checked = state.homeQuickToggleEnabled,
                                        onCheckedChange = { callbacks.onToggleHomeQuickToggle(it) },
                                        modifier = Modifier.testTag("setting_home_quick_toggle")
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    HomeStartTab.entries.forEachIndexed { idx, tab ->
                                        val isSelected = state.homeStartTab == tab
                                        val btnShapes = if (idx == 0) {
                                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        } else {
                                            ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        }
                                        ToggleButton(
                                            checked = isSelected,
                                            onCheckedChange = { callbacks.onSelectHomeStartTab(tab) },
                                            shapes = btnShapes,
                                            colors = ToggleButtonDefaults.toggleButtonColors(
                                                containerColor = scheme.surfaceContainerHigh,
                                                contentColor = scheme.onSurfaceVariant,
                                                checkedContainerColor = scheme.primaryContainer,
                                                checkedContentColor = scheme.onPrimaryContainer
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .testTag("setting_home_start_${tab.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = if (tab == HomeStartTab.LEARN) Icons.Rounded.School else Icons.Rounded.Explore,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = tab.label,
                                                style = if (isSelected) MaterialTheme.typography.labelSmallEmphasized
                                                else MaterialTheme.typography.labelSmall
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

        // 5. Studio, Canvas & Playback Section
        if (showStudioSection) {
            item(key = "settings_section_studio", contentType = "section") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsGroupLabel("STUDIO & PLAYBACK")

                    val rowsCount = listOf(
                        showDotsRow,
                        showLearnStepsRow,
                        showCanvasGuidesRow,
                        showSplatterRow,
                        showMirrorRow && !showQuickGrid,
                        showGatesRow,
                        showHapticsRow && !showQuickGrid
                    ).count { it }
                    var cursor = 0

                    if (showDotsRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.GridOn,
                            title = "Pulli Dot Lattice",
                            subtitle = "${state.designFormula} · ${state.dotCount} Pulli dots",
                            badgeText = state.designFormula,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenCourtyardGrid,
                            testTag = "bento_courtyard_grid"
                        )
                    }

                    if (showLearnStepsRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.PlayCircle,
                            title = "Learn & Step Playback",
                            subtitle = if (state.boxPlayEnabled) "Box Play · ${state.stepDivisionLabel}" else state.stepDivisionLabel,
                            badgeText = if (state.boxPlayEnabled) "Box" else "Step",
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenLearnSteps,
                            testTag = "bento_learn_steps"
                        )
                    }

                    if (showCanvasGuidesRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Tune,
                            title = "Canvas Guides & Loupe",
                            subtitle = "Symmetry axes, glow, HUD & magnifier",
                            badgeText = "${state.canvasActiveCount}/7",
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenCanvasGuides,
                            testTag = "bento_canvas_guides"
                        )
                    }

                    if (showSplatterRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Grain,
                            title = "Chalk Splatter FX",
                            subtitle = if (state.splatterEnabled) state.splatterSummary else "Off",
                            badgeText = if (state.splatterEnabled) "On" else "Off",
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenChalkSplatter,
                            testTag = "bento_chalk_splatter"
                        )
                    }

                    if (showMirrorRow && !showQuickGrid) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Flip,
                            title = "Mirror Symmetry",
                            subtitle = "Mirror strokes across axes in Draw",
                            checked = state.mirrorEnabled,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = { callbacks.onToggleMirror() },
                            testTag = "setting_mirror_draw"
                        )
                    }

                    if (showGatesRow) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Grid4x4,
                            title = "Show Weave Gates",
                            subtitle = "Display interactive gate nodes on canvas",
                            checked = state.showGatesEnabled,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = { callbacks.onToggleShowGates() },
                            testTag = "setting_show_gates"
                        )
                    }

                    if (showHapticsRow && !showQuickGrid) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Vibration,
                            title = "Tactile Haptics",
                            subtitle = "Subtle vibration on dot snaps & steps",
                            checked = state.hapticsEnabled,
                            shape = segmentedVerticalShape(cursor, rowsCount),
                            onCheckedChange = { callbacks.onToggleHaptics() },
                            testTag = "setting_haptics"
                        )
                    }
                }
            }
        }

        // 6. 3D & AR Camera Section
        if (showArSection) {
            item(key = "settings_section_ar", contentType = "section") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsGroupLabel("3D & AR FLOOR PROJECTION")

                    val rowsCount = listOf(show3dToggleRow, showArToolsRow).count { it }
                    var cursor = 0

                    if (show3dToggleRow) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.ViewInAr,
                            title = "Enable 3D & AR Studio",
                            subtitle = "Live floor/wall projection & 3D relief",
                            checked = state.enable3dFeatures,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onCheckedChange = callbacks.onToggleEnable3dFeatures,
                            testTag = "setting_enable_3d_features"
                        )
                    }

                    if (showArToolsRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Palette,
                            title = "AR Camera & Alignment",
                            subtitle = state.arSummaryLabel,
                            badgeText = if (state.arActiveOptionalCount > 0) "${state.arActiveOptionalCount} On" else "Auto",
                            shape = segmentedVerticalShape(cursor, rowsCount),
                            onClick = callbacks.onOpenArCamera,
                            testTag = "bento_ar_camera"
                        )
                    }
                }
            }
        }

        // 7. Cloud Backup, Watermark & Export Section
        if (showCloudShareSection) {
            item(key = "settings_section_cloud", contentType = "section") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsGroupLabel("CLOUD & EXPORT")

                    val rowsCount = listOf(showCloudRow, showWatermarkRow, showExportRow).count { it }
                    var cursor = 0

                    if (showCloudRow) {
                        SettingsNavRowCard(
                            icon = if (state.cloudSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                            title = "Google Drive Backup",
                            subtitle = state.cloudUserLabel,
                            badgeText = if (state.cloudSyncBusy) "Syncing…" else state.cloudStatusBadge,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onClick = callbacks.onOpenCloudBackup,
                            testTag = "bento_cloud_backup"
                        )
                    }

                    if (showWatermarkRow) {
                        SettingsShareWatermarkCard(
                            watermarkEnabled = state.watermarkEnabled,
                            watermarkName = state.shareWatermarkName,
                            shape = segmentedVerticalShape(cursor++, rowsCount),
                            onToggleWatermarkEnabled = callbacks.onToggleWatermarkEnabled,
                            onWatermarkChange = callbacks.onUpdateShareWatermarkName,
                            onResetWatermark = callbacks.onResetShareWatermarkName
                        )
                    }

                    if (showExportRow) {
                        SettingsNavRowCard(
                            icon = Icons.Rounded.Share,
                            title = "Export & Share",
                            subtitle = "High-res PNG, Vector SVG & Printable PDF",
                            shape = segmentedVerticalShape(cursor, rowsCount),
                            onClick = callbacks.onOpenExportShare,
                            testTag = "bento_export_share"
                        )
                    }
                }
            }
        }

        // 8. Clean Preferences Reset Footer
        if (showResetSection) {
            item(key = "settings_reset_footer", contentType = "footer") {
                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showResetConfirm = true }
                        .testTag("setting_reset_defaults_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(scheme.errorContainer.copy(alpha = 0.72f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = scheme.onErrorContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reset Preferences",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Restores defaults · keeps all saved designs",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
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
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmallEmphasized,
        fontFamily = RobotoMonoFontFamily,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
    )
}

@Composable
private fun StitchRowIcon(
    icon: ImageVector,
    highlighted: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (highlighted) scheme.primaryContainer else scheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = if (highlighted) scheme.primary.copy(alpha = 0.35f) else scheme.outlineVariant.copy(alpha = 0.55f),
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickToggleBentoTile(
    icon: ImageVector,
    title: String,
    status: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = if (active) scheme.primaryContainer.copy(alpha = 0.72f) else scheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) scheme.primary.copy(alpha = 0.45f) else scheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .heightIn(min = 56.dp)
            .m3SpringPress(pressedScale = 0.97f)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (active) scheme.primary else scheme.surfaceContainerHigh)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (active) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = RobotoMonoFontFamily,
                    color = if (active) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.50f)),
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
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            StitchRowIcon(icon = icon, highlighted = checked)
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
    shape: Shape = RoundedCornerShape(18.dp),
    badgeText: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.50f)),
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
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp)
        ) {
            StitchRowIcon(icon = icon, highlighted = false)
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
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            color = scheme.secondaryContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                fontFamily = RobotoMonoFontFamily,
                                color = scheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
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
        color = scheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.50f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_share_watermark_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleWatermarkEnabled(!watermarkEnabled) }
            ) {
                StitchRowIcon(icon = Icons.Rounded.Badge, highlighted = watermarkEnabled)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export Watermark",
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (watermarkEnabled) resolvedPreview else "Off · Unmarked exports",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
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
                    shape = RoundedCornerShape(14.dp),
                    label = { Text("Watermark label") },
                    placeholder = { Text(AppSettings.DEFAULT_SHARE_WATERMARK) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    trailingIcon = {
                        if (isModified) {
                            IconButton(
                                onClick = {
                                    draftName = AppSettings.DEFAULT_SHARE_WATERMARK
                                    onResetWatermark()
                                },
                                modifier = Modifier.testTag("setting_watermark_reset_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Reset share watermark to default"
                                )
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
