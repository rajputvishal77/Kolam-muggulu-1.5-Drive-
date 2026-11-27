package com.example.ui.sheets

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CustomUiTheme
import com.example.ui.theme.LocalThemeMode
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.buildCustomColorScheme
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

private enum class ThemeColorRole(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    TERTIARY("Tertiary")
}

private val QuickAccentSwatches = listOf(
    "#4C4ECD", "#2563EB", "#006874", "#0D9488",
    "#136D4B", "#65A30D", "#D97706", "#EA580C",
    "#C2410C", "#DC2626", "#BE185D", "#9333EA",
    "#6B3EC4", "#475569"
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomThemeEditorDialog(
    initialTheme: CustomUiTheme?,
    onSave: (CustomUiTheme) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val isEditing = initialTheme != null
    val base = remember(initialTheme) {
        initialTheme ?: CustomUiTheme(
            name = "My Studio Theme",
            primaryHex = "#B34124",
            secondaryHex = "#D6942A",
            tertiaryHex = "#006874",
            surfaceTintStrength = 0.08f
        )
    }

    var themeName by remember(base.id) { mutableStateOf(base.name) }
    var primaryHex by remember(base.id) { mutableStateOf(base.primaryHex) }
    var secondaryHex by remember(base.id) { mutableStateOf(base.secondaryHex) }
    var tertiaryHex by remember(base.id) { mutableStateOf(base.tertiaryHex) }
    var surfaceTint by remember(base.id) { mutableFloatStateOf(base.surfaceTintStrength) }
    var activeRole by remember { mutableStateOf(ThemeColorRole.PRIMARY) }

    val activeHex = when (activeRole) {
        ThemeColorRole.PRIMARY -> primaryHex
        ThemeColorRole.SECONDARY -> secondaryHex
        ThemeColorRole.TERTIARY -> tertiaryHex
    }
    var hexInputText by remember(activeRole, activeHex) { mutableStateOf(activeHex) }

    fun updateActiveHex(nextHex: String) {
        val clean = CustomUiTheme.normalizeHex(nextHex, activeHex)
        when (activeRole) {
            ThemeColorRole.PRIMARY -> primaryHex = clean
            ThemeColorRole.SECONDARY -> secondaryHex = clean
            ThemeColorRole.TERTIARY -> tertiaryHex = clean
        }
        hexInputText = clean
    }

    val activeColor = remember(activeHex) { parseHexColor(activeHex, Color(0xFF4C4ECD)) }
    val activeHsv = remember(activeColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(activeColor.toArgb(), it) }
    }

    val draftTheme = remember(base.id, themeName, primaryHex, secondaryHex, tertiaryHex, surfaceTint) {
        base.copy(
            name = themeName.trim().take(CustomUiTheme.MAX_NAME_LENGTH).ifBlank { "Custom Theme" },
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            tertiaryHex = tertiaryHex,
            surfaceTintStrength = surfaceTint
        )
    }

    val effectiveMode = LocalThemeMode.current
    val previewMode = if (effectiveMode == AppThemeMode.SYSTEM) AppThemeMode.DARK else effectiveMode
    val previewScheme = remember(draftTheme, previewMode) {
        buildCustomColorScheme(draftTheme, previewMode)
    }

    val hostScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = hostScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, hostScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("custom_theme_editor_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.Palette,
                        polygon = MaterialShapes.Cookie6Sided,
                        containerColor = previewScheme.primaryContainer,
                        contentColor = previewScheme.onPrimaryContainer,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Edit Custom Theme" else "Create Custom Theme",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = hostScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tune colors & surface tint with live UI preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = hostScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .size(48.dp)
                            .m3SpringPress()
                            .testTag("custom_theme_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close custom theme editor"
                        )
                    }
                }

                // Live Preview Card rendered inside the draft MaterialExpressiveTheme
                MaterialExpressiveTheme(
                    colorScheme = previewScheme,
                    motionScheme = motionScheme,
                    typography = MaterialTheme.typography,
                    shapes = MaterialTheme.shapes
                ) {
                    val ps = MaterialTheme.colorScheme
                    Surface(
                        color = ps.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.2.dp, ps.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_theme_live_preview")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draftTheme.cleanName,
                                        style = MaterialTheme.typography.titleMediumEmphasized,
                                        color = ps.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Live ${previewMode.label} preview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ps.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(ps.primary, ps.secondary, ps.tertiary).forEach { dot ->
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(dot)
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = ps.surfaceContainerHigh,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp)
                                ) {
                                    Surface(
                                        color = ps.primary,
                                        contentColor = ps.onPrimary,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "Primary",
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        color = ps.secondaryContainer,
                                        contentColor = ps.onSecondaryContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "Secondary",
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        color = ps.tertiaryContainer,
                                        contentColor = ps.onTertiaryContainer,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "Accent",
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Theme Name Field
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it.take(CustomUiTheme.MAX_NAME_LENGTH) },
                    label = { Text("Theme Name") },
                    placeholder = { Text("e.g. Temple Sunset") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_theme_name_input")
                )

                // Role Selector (Material 3 Expressive ButtonGroup + ToggleButton)
                val roles = ThemeColorRole.entries
                @Suppress("DEPRECATION")
                ButtonGroup(
                    overflowIndicator = {},
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_theme_role_group")
                ) {
                    roles.forEachIndexed { idx, role ->
                        val checked = activeRole == role
                        val roleColor = when (role) {
                            ThemeColorRole.PRIMARY -> parseHexColor(primaryHex, Color(0xFF4C4ECD))
                            ThemeColorRole.SECONDARY -> parseHexColor(secondaryHex, Color(0xFF7478F8))
                            ThemeColorRole.TERTIARY -> parseHexColor(tertiaryHex, Color(0xFF00897B))
                        }
                        customItem(
                            buttonGroupContent = {
                                val roleShapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    roles.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = checked,
                                    onCheckedChange = { if (it) activeRole = role },
                                    shapes = roleShapes,
                                    colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("custom_theme_role_${role.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(roleColor)
                                            .border(1.dp, hostScheme.outlineVariant, CircleShape)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = role.label,
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            menuContent = {}
                        )
                    }
                }

                // Quick Swatches + Auto-Harmonize
                Surface(
                    color = hostScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${activeRole.label} Color",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = hostScheme.onSurface
                            )
                            FilledTonalButton(
                                onClick = {
                                    val (sec, ter) = CustomUiTheme.harmonizeFromPrimary(primaryHex)
                                    secondaryHex = sec
                                    tertiaryHex = ter
                                },
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .m3SpringPress()
                                    .testTag("custom_theme_harmonize_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Auto-harmonize colors",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Auto-Harmonize",
                                    style = MaterialTheme.typography.labelMediumEmphasized
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(QuickAccentSwatches, key = { it }) { swatchHex ->
                                val swatchColor = parseHexColor(swatchHex)
                                val isSelected = activeHex.equals(swatchHex, ignoreCase = true)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .m3SpringPress()
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) hostScheme.onSurface else hostScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { updateActiveHex(swatchHex) }
                                        .testTag("custom_swatch_${swatchHex.removePrefix("#")}")
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected swatch $swatchHex",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Hue Spectrum Slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Hue",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hostScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${activeHsv[0].roundToInt()}°",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = hostScheme.onSurface
                                )
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape)
                                ) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Red, Color.Yellow, Color.Green,
                                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                            )
                                        )
                                    )
                                }
                                Slider(
                                    value = activeHsv[0].coerceIn(0f, 360f),
                                    onValueChange = { nextHue ->
                                        val c = Color(
                                            AndroidColor.HSVToColor(
                                                floatArrayOf(
                                                    nextHue.coerceIn(0f, 359.9f),
                                                    activeHsv[1].coerceAtLeast(0.25f),
                                                    activeHsv[2].coerceAtLeast(0.30f)
                                                )
                                            )
                                        )
                                        updateActiveHex(CustomUiTheme.colorToHexRgb(c))
                                    },
                                    valueRange = 0f..359.9f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = activeColor,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_theme_hue_slider")
                                )
                            }
                        }

                        // Saturation & Brightness
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Vibrance ${(activeHsv[1] * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hostScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = activeHsv[1].coerceIn(0.10f, 1f),
                                    onValueChange = { nextSat ->
                                        val c = Color(
                                            AndroidColor.HSVToColor(
                                                floatArrayOf(activeHsv[0], nextSat, activeHsv[2])
                                            )
                                        )
                                        updateActiveHex(CustomUiTheme.colorToHexRgb(c))
                                    },
                                    valueRange = 0.10f..1f,
                                    modifier = Modifier.testTag("custom_theme_sat_slider")
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tone ${(activeHsv[2] * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hostScheme.onSurfaceVariant
                                )
                                Slider(
                                    value = activeHsv[2].coerceIn(0.22f, 0.96f),
                                    onValueChange = { nextVal ->
                                        val c = Color(
                                            AndroidColor.HSVToColor(
                                                floatArrayOf(activeHsv[0], activeHsv[1], nextVal)
                                            )
                                        )
                                        updateActiveHex(CustomUiTheme.colorToHexRgb(c))
                                    },
                                    valueRange = 0.22f..0.96f,
                                    modifier = Modifier.testTag("custom_theme_val_slider")
                                )
                            }
                        }

                        // Direct Hex Input
                        OutlinedTextField(
                            value = hexInputText,
                            onValueChange = { typed ->
                                val filtered = typed.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                                hexInputText = filtered
                                val stripped = filtered.removePrefix("#")
                                if (stripped.length == 6) {
                                    updateActiveHex("#$stripped")
                                }
                            },
                            label = { Text("Hex Code (${activeRole.label})") },
                            singleLine = true,
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(activeColor)
                                        .border(1.dp, hostScheme.outlineVariant, CircleShape)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_theme_hex_input")
                        )
                    }
                }

                // Surface Tint Slider
                Surface(
                    color = hostScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Surface Tint Strength",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = hostScheme.onSurface
                            )
                            Text(
                                text = if (surfaceTint <= 0.01f) "Neutral" else "${(surfaceTint / 0.22f * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = hostScheme.primary
                            )
                        }
                        Slider(
                            value = surfaceTint,
                            onValueChange = { surfaceTint = it.coerceIn(0f, 0.22f) },
                            valueRange = 0f..0.22f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_theme_tint_slider")
                        )
                    }
                }

                // Footer Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isEditing && onDelete != null) {
                        OutlinedButton(
                            onClick = { onDelete(base.id) },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = hostScheme.error),
                            border = BorderStroke(1.dp, hostScheme.error.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .height(52.dp)
                                .m3SpringPress()
                                .testTag("custom_theme_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete custom theme",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = { onSave(draftTheme) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .m3SpringPress()
                            .testTag("custom_theme_save_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Save and apply custom theme",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEditing) "Update & Apply" else "Save & Apply",
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    }
                }
            }
        }
    }
}
