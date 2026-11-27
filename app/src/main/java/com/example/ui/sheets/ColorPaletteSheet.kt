package com.example.ui.sheets

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.KolamColorMode
import com.example.ui.KolamViewModel
import com.example.ui.components.KolamMiniPreviewCanvas
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.M3Motion
import com.example.ui.theme.NewDrawingSwatches
import com.example.ui.theme.OppositeToThemeColors
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.StudioKolamPlatters
import com.example.ui.theme.findKolamPlatter
import com.example.ui.theme.isLightSurfaceColor
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape

/**
 * Orion Material 3 Expressive Drawing Colors & Platter Sheet offering:
 * - **Theme Platter**: Curated traditional & modern multi-color Kolam platters with coordinated Pulli dots.
 * - **New Palette**: Fresh, high-clarity modern color swatches (Single Brush or Multi-Color).
 * - **Opposite to Theme**: Automatically selects high-contrast ink/chalk strokes opposite to the
 *   active Light, Dark, Dusk, or OLED surface luminance.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ColorPaletteSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isLightSurface = isLightSurfaceColor(colorScheme.surface)

    val activeStrokeColors = settings.strokeColorsForSurface(colorScheme.surface)
    val activeBrushColor = settings.brushColorForSurface(colorScheme.surface, design.brushColorHex)
    val activeDotColor = settings.dotColorForSurface(colorScheme.surface)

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
                .testTag("color_palette_sheet")
        ) {
            item(key = "header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.Palette,
                        polygon = MaterialShapes.Cookie6Sided,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Drawing Color Platter",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Curated Kolam platters, modern swatches & auto-contrast",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "palette_mode_selector") {
                val modes = DrawingPaletteMode.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("palette_mode_segmented_row")
                ) {
                    modes.forEachIndexed { index, mode ->
                        val selected = settings.drawingPaletteMode == mode
                        val segShape = rememberAnimatedSegmentedHorizontalShape(index, modes.size, selected)
                        Surface(
                            color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            shape = segShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .m3SpringPress()
                                .clip(segShape)
                                .clickable { viewModel.setDrawingPaletteMode(mode) }
                                .testTag("palette_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = when (mode) {
                                        DrawingPaletteMode.STUDIO_PLATTER -> Icons.Rounded.AutoAwesome
                                        DrawingPaletteMode.NEW_PALETTE -> Icons.Rounded.ColorLens
                                        DrawingPaletteMode.OPPOSITE_TO_THEME -> Icons.Rounded.Contrast
                                    },
                                    contentDescription = mode.label,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = mode.shortLabel,
                                    style = if (selected) {
                                        MaterialTheme.typography.labelMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item(key = "live_preview") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        OrionThumbnailContainer(
                            size = 88.dp,
                            containerColor = colorScheme.surface
                        ) {
                            KolamMiniPreviewCanvas(
                                design = design,
                                showDots = settings.showDots,
                                dotShape = settings.dotShape,
                                paletteColors = activeStrokeColors,
                                dotColor = activeDotColor,
                                overrideBrushColor = activeBrushColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = settings.activeDrawingPaletteLabel,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = when (settings.drawingPaletteMode) {
                                    DrawingPaletteMode.STUDIO_PLATTER -> findKolamPlatter(settings.activeKolamPaletteId).subtitle
                                    DrawingPaletteMode.OPPOSITE_TO_THEME -> if (isLightSurface) {
                                        "Light surface · Deep ink strokes"
                                    } else {
                                        "Dark surface · Bright chalk strokes"
                                    }
                                    DrawingPaletteMode.NEW_PALETTE -> if (design.colorMode == KolamColorMode.FESTIVAL) {
                                        "Multi-Color cycle across loops"
                                    } else {
                                        "Single Brush · ${design.brushColorHex.uppercase()}"
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val previewDots = if (settings.drawingPaletteMode == DrawingPaletteMode.NEW_PALETTE &&
                                    design.colorMode == KolamColorMode.SINGLE_BRUSH
                                ) {
                                    listOf(activeBrushColor, activeDotColor)
                                } else {
                                    activeStrokeColors.take(6)
                                }
                                previewDots.forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(1.dp, colorScheme.outlineVariant, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "mode_details") {
                AnimatedContent(
                    targetState = settings.drawingPaletteMode,
                    transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
                    label = "palette_mode_content"
                ) { mode ->
                    when (mode) {
                        DrawingPaletteMode.STUDIO_PLATTER -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    StudioKolamPlatters.forEachIndexed { idx, platter ->
                                        val isSelected = settings.activeKolamPaletteId == platter.id
                                        val shape = segmentedVerticalShape(idx, StudioKolamPlatters.size, isSelected)
                                        Surface(
                                            color = if (isSelected) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                                            shape = shape,
                                            border = if (isSelected) BorderStroke(1.5.dp, colorScheme.primary) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .m3SpringPress(pressedScale = 0.98f)
                                                .clip(shape)
                                                .clickable { viewModel.selectKolamPlatter(platter.id) }
                                                .testTag("kolam_platter_${platter.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = platter.name,
                                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                                        color = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = platter.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (isSelected) {
                                                            colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                                        } else {
                                                            colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    platter.strokeColors.take(5).forEach { col ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(col)
                                                                .border(0.75.dp, colorScheme.outlineVariant, CircleShape)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    color = colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Match Pulli Dot Color",
                                                style = MaterialTheme.typography.titleSmallEmphasized,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Coordinate dot tint with the active platter",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = settings.syncPaletteDotColor,
                                            onCheckedChange = { viewModel.setSyncPaletteDotColor(it) },
                                            modifier = Modifier.testTag("palette_sync_dots_switch")
                                        )
                                    }
                                }
                            }
                        }

                        DrawingPaletteMode.NEW_PALETTE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                val options = listOf(
                                    KolamColorMode.FESTIVAL to "Multi-Color",
                                    KolamColorMode.SINGLE_BRUSH to "Single Brush"
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("palette_color_application_row")
                                ) {
                                    options.forEachIndexed { idx, (colorMode, title) ->
                                        val active = design.colorMode == colorMode
                                        val segShape = rememberAnimatedSegmentedHorizontalShape(idx, options.size, active)
                                        Surface(
                                            color = if (active) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
                                            contentColor = if (active) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                            shape = segShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .m3SpringPress()
                                                .clip(segShape)
                                                .clickable { viewModel.setColorMode(colorMode) }
                                                .testTag("palette_apply_${colorMode.name.lowercase()}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = title,
                                                    style = if (active) {
                                                        MaterialTheme.typography.labelLargeEmphasized
                                                    } else {
                                                        MaterialTheme.typography.labelLarge
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "New Palette Swatches",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = colorScheme.onSurface
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    NewDrawingSwatches.chunked(4).forEach { rowSwatches ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            rowSwatches.forEach { swatch ->
                                                val isSelected = design.colorMode == KolamColorMode.SINGLE_BRUSH &&
                                                    design.brushColorHex.equals(swatch.hex, ignoreCase = true)
                                                val swatchColor = swatch.color
                                                val checkTint = if (swatchColor.luminance() > 0.55f) {
                                                    Color(0xFF111827)
                                                } else {
                                                    Color.White
                                                }
                                                Surface(
                                                    color = if (isSelected) {
                                                        colorScheme.primaryContainer
                                                    } else {
                                                        colorScheme.surfaceContainer
                                                    },
                                                    shape = RoundedCornerShape(16.dp),
                                                    border = if (isSelected) BorderStroke(1.8.dp, colorScheme.primary) else null,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 68.dp)
                                                        .m3SpringPress()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .clickable {
                                                            viewModel.selectNewPaletteSwatch(swatch.hex)
                                                        }
                                                        .testTag("new_palette_swatch_${swatch.name.lowercase().replace(" ", "_")}")
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center,
                                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                                    ) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(30.dp)
                                                                .clip(CircleShape)
                                                                .background(swatchColor)
                                                                .border(1.dp, colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                                                        ) {
                                                            if (isSelected) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = "Selected ${swatch.name}",
                                                                    tint = checkTint,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = swatch.name,
                                                            style = if (isSelected) {
                                                                MaterialTheme.typography.labelSmallEmphasized
                                                            } else {
                                                                MaterialTheme.typography.labelSmall
                                                            },
                                                            color = if (isSelected) {
                                                                colorScheme.onPrimaryContainer
                                                            } else {
                                                                colorScheme.onSurface
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(4 - rowSwatches.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        DrawingPaletteMode.OPPOSITE_TO_THEME -> {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = colorScheme.secondaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("opposite_theme_info_card")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Contrast,
                                            contentDescription = "Opposite to Theme",
                                            tint = colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "Automatic High-Contrast Mode",
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            color = colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = "Stroke and Pulli dot colors automatically adapt to the opposite luminance of your active theme — crisp dark ink on Light surfaces, luminous light chalk on Dark, Dusk, and OLED surfaces.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSecondaryContainer
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(OppositeToThemeColors.primaryStrokeColor(isLightSurface))
                                                        .border(1.dp, colorScheme.outlineVariant, CircleShape)
                                                )
                                                Text(
                                                    text = "Stroke: ${OppositeToThemeColors.primaryStrokeHex(isLightSurface)}",
                                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                                    color = colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Surface(
                                            color = colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(OppositeToThemeColors.dotColor(isLightSurface))
                                                        .border(1.dp, colorScheme.outlineVariant, CircleShape)
                                                )
                                                Text(
                                                    text = "Dots: ${OppositeToThemeColors.dotHex(isLightSurface)}",
                                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                                    color = colorScheme.onSurface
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

            item(key = "done_button") {
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .m3SpringPress()
                        .testTag("palette_done_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brush,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Done", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}
