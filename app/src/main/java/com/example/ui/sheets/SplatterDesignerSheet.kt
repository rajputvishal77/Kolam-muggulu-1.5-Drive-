package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.SplatterColorSource
import com.example.engine.SplatterGravity
import com.example.engine.SplatterShape
import com.example.engine.SplatterStyleConfig
import com.example.ui.KolamViewModel
import com.example.ui.components.drawConfiguredSplatterBurst
import com.example.ui.components.drawSplatterParticle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import kotlin.math.PI
import kotlin.math.roundToInt

private data class PreviewBurst(
    val id: Long,
    val offset: Offset,
    val createdAtMs: Long,
    val durationMs: Long,
    val isTrail: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplatterDesignerSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val config = settings.splatterConfig
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    val previewBursts = remember { mutableStateListOf<PreviewBurst>() }
    var nextPreviewId by remember { mutableLongStateOf(1L) }
    var frameNowMs by remember { mutableLongStateOf(0L) }
    var lastDragSpawnMs by remember { mutableLongStateOf(0L) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    val brushCol = remember(design.brushColorHex, settings.drawingPaletteMode, colorScheme.surface) {
        settings.brushColorForSurface(colorScheme.surface, design.brushColorHex)
    }

    fun spawnPreviewBurst(pos: Offset, isTrail: Boolean = false) {
        val now = System.currentTimeMillis()
        val life = if (isTrail) {
            (config.durationMs * 0.68f).toLong().coerceIn(150L, 440L)
        } else {
            config.durationMs.coerceIn(180L, 900L)
        }
        previewBursts.add(
            PreviewBurst(
                id = nextPreviewId++,
                offset = pos,
                createdAtMs = now,
                durationMs = life,
                isTrail = isTrail
            )
        )
        if (previewBursts.size > 32) {
            previewBursts.removeAt(0)
        }
        frameNowMs = now
    }

    fun triggerCenterBurst() {
        if (padSize.width > 0 && padSize.height > 0) {
            spawnPreviewBurst(
                pos = Offset(padSize.width * 0.5f, padSize.height * 0.46f),
                isTrail = false
            )
        }
    }

    LaunchedEffect(config.shape, config.colorSource, padSize) {
        if (padSize.width > 0 && padSize.height > 0) {
            triggerCenterBurst()
        }
    }

    LaunchedEffect(previewBursts.isNotEmpty()) {
        if (previewBursts.isEmpty()) return@LaunchedEffect
        while (previewBursts.isNotEmpty()) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                frameNowMs = now
                previewBursts.removeAll { now - it.createdAtMs >= it.durationMs }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.Grain,
                        polygon = MaterialShapes.Cookie6Sided,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column {
                        Text(
                            text = "Splatter Studio",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.inkSplatterEffects) {
                                "${config.shape.label} · ${config.colorSource.label}"
                            } else {
                                "Splatter effects paused"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = settings.inkSplatterEffects,
                    onCheckedChange = { viewModel.toggleInkSplatter() },
                    modifier = Modifier.testTag("splatter_designer_master_toggle")
                )
            }

            // Interactive Tap & Glide Live Preview Stage
            Surface(
                color = if (isDark) colorScheme.surface else colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .onSizeChanged { padSize = it }
                    .pointerInput(config) {
                        detectTapGestures { pos ->
                            spawnPreviewBurst(pos, isTrail = false)
                        }
                    }
                    .pointerInput(config) {
                        detectDragGestures(
                            onDragStart = { start ->
                                spawnPreviewBurst(start, isTrail = false)
                                lastDragSpawnMs = System.currentTimeMillis()
                            },
                            onDrag = { change, _ ->
                                val now = System.currentTimeMillis()
                                if (now - lastDragSpawnMs >= 36L) {
                                    lastDragSpawnMs = now
                                    spawnPreviewBurst(change.position, isTrail = config.trailEnabled)
                                }
                            }
                        )
                    }
                    .testTag("splatter_preview_pad")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val padColors = if (isDark) {
                        listOf(colorScheme.surfaceContainerHigh, colorScheme.surface)
                    } else {
                        listOf(colorScheme.surfaceContainerLow, colorScheme.surfaceContainerHighest)
                    }
                    val padDotColor = if (isDark) {
                        colorScheme.onSurface.copy(alpha = 0.18f)
                    } else {
                        Color(0xFF475569).copy(alpha = 0.28f)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = padColors,
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.7f
                            )
                        )
                        val cols = 6
                        val rows = 3
                        for (r in 1..rows) {
                            for (c in 1..cols) {
                                val dx = size.width * (c.toFloat() / (cols + 1))
                                val dy = size.height * (r.toFloat() / (rows + 1))
                                drawCircle(
                                    color = padDotColor,
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(dx, dy)
                                )
                            }
                        }

                        val now = if (frameNowMs > 0L) frameNowMs else System.currentTimeMillis()
                        for (b in previewBursts) {
                            val age = ((now - b.createdAtMs).coerceAtLeast(0L) / b.durationMs.toFloat()).coerceIn(0f, 1f)
                            if (age < 1f) {
                                drawConfiguredSplatterBurst(
                                    center = b.offset,
                                    rawAge = age,
                                    seedId = b.id,
                                    baseColor = brushCol,
                                    config = config,
                                    isTrail = b.isTrail,
                                    isCelebration = false
                                )
                            }
                        }
                    }

                    Surface(
                        color = colorScheme.secondaryContainer.copy(alpha = 0.92f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .m3SpringPress()
                            .clip(CircleShape)
                            .clickable { triggerCenterBurst() }
                            .testTag("splatter_test_burst_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Trigger test burst",
                                tint = colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Burst",
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Surface(
                        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        shape = CircleShape,
                        border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Tap or swipe here to preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Particle Shape
            SectionLabel(title = "Particle Shape", badge = config.shape.label)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SplatterShape.entries.forEach { shape ->
                    val active = config.shape == shape
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.updateSplatterConfig { it.copy(shape = shape) } },
                        leadingIcon = {
                            MiniShapeGlyph(
                                shape = shape,
                                tint = if (active) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(shape.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorScheme.primaryContainer,
                            selectedLabelColor = colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .m3SpringPress()
                            .testTag("splatter_shape_${shape.name.lowercase()}")
                    )
                }
            }

            // Color Source
            SectionLabel(title = "Particle Color", badge = config.colorSource.label)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SplatterColorSource.entries.forEach { source ->
                    val active = config.colorSource == source
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.updateSplatterConfig { it.copy(colorSource = source) } },
                        leadingIcon = {
                            SwatchDotsRow(colors = resolveColorSourceSwatches(source, brushCol))
                        },
                        label = { Text(source.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .m3SpringPress()
                            .testTag("splatter_color_${source.name.lowercase()}")
                    )
                }
            }

            // Tuning & Motion Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Gravity",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(64.dp)
                        )
                        val gravities = SplatterGravity.entries
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            gravities.forEachIndexed { idx, grav ->
                                val selected = config.gravity == grav
                                val segShape = rememberAnimatedSegmentedHorizontalShape(idx, gravities.size, selected)
                                Surface(
                                    color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                                    contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    shape = segShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .m3SpringPress()
                                        .clip(segShape)
                                        .clickable { viewModel.updateSplatterConfig { it.copy(gravity = grav) } }
                                        .testTag("splatter_gravity_${grav.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = grav.label,
                                            style = if (selected) {
                                                MaterialTheme.typography.labelSmallEmphasized
                                            } else {
                                                MaterialTheme.typography.labelSmall
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SplatterSliderRow(
                        label = "Droplets",
                        valueText = "${config.dropletCount}",
                        value = config.dropletCount.toFloat(),
                        range = 3f..18f,
                        onChange = { v -> viewModel.updateSplatterConfig { it.copy(dropletCount = v.roundToInt()) } }
                    )
                    SplatterSliderRow(
                        label = "Spread",
                        valueText = "${config.spreadDp.roundToInt()} dp",
                        value = config.spreadDp,
                        range = 8f..40f,
                        onChange = { v -> viewModel.updateSplatterConfig { it.copy(spreadDp = v) } }
                    )
                    SplatterSliderRow(
                        label = "Size",
                        valueText = "${"%.1f".format(config.sizeDp)} dp",
                        value = config.sizeDp,
                        range = 0.8f..4.0f,
                        onChange = { v -> viewModel.updateSplatterConfig { it.copy(sizeDp = v) } }
                    )
                    SplatterSliderRow(
                        label = "Duration",
                        valueText = "${config.durationMs} ms",
                        value = config.durationMs.toFloat(),
                        range = 180f..760f,
                        onChange = { v -> viewModel.updateSplatterConfig { it.copy(durationMs = v.roundToInt().toLong()) } }
                    )

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

                    SplatterInlineToggleRow(
                        title = "Ripple Ring",
                        subtitle = "Soft expanding halo around each burst",
                        checked = config.showRing,
                        testTag = "splatter_ring_toggle",
                        onToggle = { enabled -> viewModel.updateSplatterConfig { it.copy(showRing = enabled) } }
                    )
                    SplatterInlineToggleRow(
                        title = "Finger Glide Trail",
                        subtitle = "Sprinkle matching shapes while swiping gates",
                        checked = config.trailEnabled,
                        testTag = "splatter_trail_toggle",
                        onToggle = { enabled -> viewModel.updateSplatterConfig { it.copy(trailEnabled = enabled) } }
                    )
                }
            }

            // Footer Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp)
            ) {
                TextButton(
                    onClick = { viewModel.updateSplatterConfig { SplatterStyleConfig() } },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .m3SpringPress()
                        .testTag("splatter_reset_default")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Default")
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .height(56.dp)
                        .m3SpringPress()
                        .testTag("splatter_designer_done")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Done", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionLabel(
    title: String,
    badge: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = colorScheme.onSurface
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniShapeGlyph(
    shape: SplatterShape,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = (minOf(size.width, size.height) * 0.24f).coerceAtLeast(2.2f)
        drawSplatterParticle(
            shape = shape,
            px = cx,
            py = cy,
            r = r,
            angleDeg = -25f,
            angleRad = -25f * PI.toFloat() / 180f,
            k = 0,
            color = tint,
            fade = 1f
        )
    }
}

@Composable
private fun SwatchDotsRow(colors: List<Color>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        colors.take(3).forEach { swatch ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(swatch)
            )
        }
    }
}

private fun resolveColorSourceSwatches(source: SplatterColorSource, brushColor: Color): List<Color> = when (source) {
    SplatterColorSource.MATCH_BRUSH -> listOf(brushColor, brushColor.copy(alpha = 0.7f), Color.White)
    SplatterColorSource.RICE_WHITE -> listOf(Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFFCBD5E1))
    SplatterColorSource.ROSE_ACCENT -> listOf(RoseAccent, Color(0xFFFDA4AF), Color(0xFFF43F5E))
    SplatterColorSource.GOLD_KUMKUM -> listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFFDE047))
    SplatterColorSource.HOLI_RAINBOW -> listOf(Color(0xFFEC4899), Color(0xFF10B981), Color(0xFF38BDF8))
    SplatterColorSource.PEACOCK_TEAL -> listOf(Color(0xFF14B8A6), Color(0xFF22D3EE), Color(0xFF34D399))
    SplatterColorSource.DIYA_EMBER -> listOf(Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFEF4444))
}

@Composable
private fun SplatterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(64.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colorScheme.primary,
                activeTrackColor = colorScheme.primary,
                inactiveTrackColor = colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
        )
        Surface(
            color = colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.width(56.dp)
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SplatterInlineToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(testTag)
        )
    }
}
