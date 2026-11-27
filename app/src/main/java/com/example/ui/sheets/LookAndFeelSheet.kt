package com.example.ui.sheets

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.KolamViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.CustomUiTheme
import com.example.ui.theme.M3SectionHeader
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape

/**
 * Shared expressive 5-mode brightness selector (Auto / Light / Dark / Dusk / OLED)
 * with consistent height, paired icons, and animated segmented corners.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveThemeModeBar(
    selectedMode: AppThemeMode,
    onSelectMode: (AppThemeMode) -> Unit,
    testTagPrefix: String = "theme_mode",
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val modes = AppThemeMode.entries
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_segmented_row")
    ) {
        modes.forEachIndexed { index, mode ->
            val selected = selectedMode == mode
            val segShape = rememberAnimatedSegmentedHorizontalShape(index, modes.size, selected)
            val containerColor by animateColorAsState(
                targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "theme_mode_bg_${mode.name}"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "theme_mode_fg_${mode.name}"
            )
            Surface(
                color = containerColor,
                contentColor = contentColor,
                shape = segShape,
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .m3SpringPress()
                    .clip(segShape)
                    .clickable { onSelectMode(mode) }
                    .testTag("${testTagPrefix}_${mode.name.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Icon(
                        imageVector = when (mode) {
                            AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                            AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            AppThemeMode.DUSK -> Icons.Rounded.NightsStay
                            AppThemeMode.OLED -> Icons.Rounded.Bedtime
                        },
                        contentDescription = mode.label,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = mode.shortLabel,
                        style = if (selected) {
                            MaterialTheme.typography.labelSmallEmphasized
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Shared horizontal Material 3 Expressive Theme Platter selector featuring
 * Custom UI Themes (+ Create & saved custom themes), Material You Dynamic Color (Android 12+),
 * and all curated M3E Studio Theme Platters.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemePlatterStrip(
    selectedPalette: AppThemePalette,
    dynamicColorEnabled: Boolean,
    customThemes: List<CustomUiTheme> = emptyList(),
    activeCustomThemeId: String? = null,
    onSelectDynamic: () -> Unit,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectCustomTheme: ((String) -> Unit)? = null,
    onCreateCustomTheme: (() -> Unit)? = null,
    onEditCustomTheme: ((CustomUiTheme) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasActiveCustom = activeCustomThemeId != null && customThemes.any { it.id == activeCustomThemeId }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_platter_strip")
    ) {
        if (onCreateCustomTheme != null) {
            item(key = "platter_create_custom") {
                CreateCustomThemeTile(onClick = onCreateCustomTheme)
            }
        }
        items(customThemes, key = { "custom_${it.id}" }) { custom ->
            val selected = activeCustomThemeId == custom.id
            ThemePlatterCard(
                label = custom.cleanName,
                selected = selected,
                primary = custom.primaryColor,
                secondary = custom.secondaryColor,
                tertiary = custom.tertiaryColor,
                isDynamic = false,
                isCustomEditable = selected && onEditCustomTheme != null,
                testTag = "theme_platter_custom_${custom.id}",
                onClick = {
                    if (selected && onEditCustomTheme != null) {
                        onEditCustomTheme(custom)
                    } else {
                        onSelectCustomTheme?.invoke(custom.id)
                    }
                }
            )
        }
        if (supportsDynamic) {
            item(key = "platter_dynamic") {
                ThemePlatterCard(
                    label = "Dynamic",
                    selected = !hasActiveCustom && dynamicColorEnabled,
                    primary = scheme.primary,
                    secondary = scheme.secondary,
                    tertiary = scheme.tertiary,
                    isDynamic = true,
                    testTag = "theme_platter_dynamic",
                    onClick = onSelectDynamic
                )
            }
        }
        items(AppThemePalette.entries, key = { it.name }) { palette ->
            val selected = !hasActiveCustom && (!dynamicColorEnabled || !supportsDynamic) && selectedPalette == palette
            ThemePlatterCard(
                label = palette.label,
                selected = selected,
                primary = palette.previewPrimary,
                secondary = palette.previewSecondary,
                tertiary = palette.previewTertiary,
                isDynamic = false,
                testTag = "theme_platter_${palette.name.lowercase()}",
                onClick = { onSelectPalette(palette) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CreateCustomThemeTile(
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Surface(
        color = scheme.secondaryContainer.copy(alpha = 0.72f),
        shape = shape,
        border = BorderStroke(1.2.dp, scheme.primary.copy(alpha = 0.55f)),
        modifier = Modifier
            .width(82.dp)
            .m3SpringPress()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("theme_platter_create_custom")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Surface(
                color = scheme.primary,
                contentColor = scheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create custom UI theme",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = "Custom",
                style = MaterialTheme.typography.labelSmallEmphasized,
                color = scheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemePlatterCard(
    label: String,
    selected: Boolean,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    isDynamic: Boolean,
    isCustomEditable: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val cardBg by animateColorAsState(
        targetValue = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "platter_card_bg_$label"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "platter_card_fg_$label"
    )
    val shape = RoundedCornerShape(18.dp)

    Surface(
        color = cardBg,
        shape = shape,
        border = if (selected) BorderStroke(1.8.dp, scheme.primary) else null,
        modifier = Modifier
            .width(82.dp)
            .m3SpringPress()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(40.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                ) {
                    val d = size.minDimension
                    val topLeft = Offset((size.width - d) * 0.5f, (size.height - d) * 0.5f)
                    val arcSize = Size(d, d)
                    // Top half: Primary
                    drawArc(
                        color = primary,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize
                    )
                    // Bottom-left quadrant: Secondary
                    drawArc(
                        color = secondary,
                        startAngle = 90f,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize
                    )
                    // Bottom-right quadrant: Tertiary
                    drawArc(
                        color = tertiary,
                        startAngle = 0f,
                        sweepAngle = 90f,
                        useCenter = true,
                        topLeft = topLeft,
                        size = arcSize
                    )
                }
                if (selected) {
                    Surface(
                        color = scheme.surface.copy(alpha = 0.92f),
                        shape = CircleShape,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCustomEditable) Icons.Rounded.Edit else Icons.Rounded.Check,
                                contentDescription = if (isCustomEditable) "Edit $label" else "Selected $label",
                                tint = scheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                } else if (isDynamic) {
                    Surface(
                        color = scheme.surface.copy(alpha = 0.82f),
                        shape = CircleShape,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Material You Dynamic",
                                tint = scheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = label,
                style = if (selected) {
                    MaterialTheme.typography.labelSmallEmphasized
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Orion Material 3 Expressive Appearance & Theme Platter Sheet:
 * - Brightness Mode (Auto, Light, Dark, Dusk, OLED)
 * - Theme Platter (Material You Dynamic + 7 curated M3E Studio Color Themes)
 * - Translucent Glass UI, Expressive Spring Motion, and Compact Controls
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LookAndFeelSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showCustomThemeEditor by remember { mutableStateOf(false) }
    var editingCustomTheme by remember { mutableStateOf<CustomUiTheme?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("look_and_feel_sheet")
        ) {
            item(key = "header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.Contrast,
                        polygon = MaterialShapes.Cookie6Sided,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Theme & Platter",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Brightness modes, color platters & expressive display",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "brightness_mode") {
                Surface(
                    color = colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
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
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = colorScheme.onSurface
                        )
                        ExpressiveThemeModeBar(
                            selectedMode = settings.themeMode,
                            onSelectMode = { viewModel.setThemeMode(it) },
                            testTagPrefix = "theme_mode"
                        )
                    }
                }
            }

            item(key = "theme_platter") {
                Surface(
                    color = colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Theme Platter & Custom Themes",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = colorScheme.onSurface
                                )
                                val activeCustom = settings.activeCustomTheme
                                Text(
                                    text = when {
                                        activeCustom != null -> "Custom · ${activeCustom.cleanName} (tap again to edit)"
                                        settings.materialYouEnabled && supportsDynamicColor -> "Material You Wallpaper Colors"
                                        else -> "${settings.themePalette.label} · ${settings.themePalette.subtitle}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    editingCustomTheme = null
                                    showCustomThemeEditor = true
                                },
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .m3SpringPress()
                                    .testTag("look_and_feel_new_custom_theme_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New custom theme",
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "New",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                        ThemePlatterStrip(
                            selectedPalette = settings.themePalette,
                            dynamicColorEnabled = settings.materialYouEnabled && supportsDynamicColor,
                            customThemes = settings.customThemes,
                            activeCustomThemeId = settings.activeCustomThemeId,
                            onSelectDynamic = { viewModel.setMaterialYouEnabled(true) },
                            onSelectPalette = { viewModel.setThemePalette(it) },
                            onSelectCustomTheme = { id -> viewModel.selectCustomTheme(id) },
                            onCreateCustomTheme = {
                                editingCustomTheme = null
                                showCustomThemeEditor = true
                            },
                            onEditCustomTheme = { theme ->
                                editingCustomTheme = theme
                                showCustomThemeEditor = true
                            }
                        )
                    }
                }
            }

            item(key = "display_header") {
                M3SectionHeader(
                    title = "Display & Motion",
                    icon = Icons.Rounded.Palette,
                    polygon = MaterialShapes.Clover4Leaf
                )
            }

            item(key = "appearance_toggles") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppearanceToggleRow(
                        icon = Icons.Rounded.BlurOn,
                        polygon = MaterialShapes.Sunny,
                        title = "Translucent Glass Panels",
                        subtitle = "Frosted floating toolbars over the drawing stage",
                        checked = settings.transparentThemeEnabled,
                        enabled = true,
                        shape = segmentedVerticalShape(0, 3),
                        testTag = "toggle_transparent_theme",
                        onCheckedChange = { viewModel.setTransparentThemeEnabled(it) }
                    )
                    AppearanceToggleRow(
                        icon = Icons.Rounded.Animation,
                        polygon = MaterialShapes.Flower,
                        title = "Expressive Spring Motion",
                        subtitle = "Physics springs across controls & sheets (InstantMotion when off)",
                        checked = settings.smoothMotionEnabled,
                        enabled = true,
                        shape = segmentedVerticalShape(1, 3),
                        testTag = "toggle_smooth_motion",
                        onCheckedChange = { viewModel.setSmoothMotionEnabled(it) }
                    )
                    AppearanceToggleRow(
                        icon = Icons.Rounded.ViewCompact,
                        polygon = MaterialShapes.Gem,
                        title = "Compact Controls",
                        subtitle = "Tighter toolbar spacing for a larger canvas area",
                        checked = settings.compactModeEnabled,
                        enabled = true,
                        shape = segmentedVerticalShape(2, 3),
                        testTag = "toggle_compact_mode",
                        onCheckedChange = { viewModel.setCompactModeEnabled(it) }
                    )
                }
            }

            item(key = "done") {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .m3SpringPress()
                        .testTag("look_and_feel_done")
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }

    if (showCustomThemeEditor) {
        CustomThemeEditorDialog(
            initialTheme = editingCustomTheme,
            onSave = { saved ->
                viewModel.saveCustomTheme(saved, applyImmediately = true)
                showCustomThemeEditor = false
                editingCustomTheme = null
            },
            onDelete = { id ->
                viewModel.deleteCustomTheme(id)
                showCustomThemeEditor = false
                editingCustomTheme = null
            },
            onDismiss = {
                showCustomThemeEditor = false
                editingCustomTheme = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearanceToggleRow(
    icon: ImageVector,
    polygon: RoundedPolygon,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    shape: Shape,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surfaceContainer,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            OrionPolygonBadge(
                icon = icon,
                polygon = polygon,
                containerColor = if (checked && enabled) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                contentColor = if (checked && enabled) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = if (enabled) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
