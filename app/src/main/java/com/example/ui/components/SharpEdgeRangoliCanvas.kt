package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.engine.FloralRangoliDesign
import com.example.engine.FloralRangoliEngine
import com.example.engine.PointerSegmentMode
import com.example.engine.RangoliPlaybackMath
import com.example.engine.RangoliStage
import com.example.engine.RangoliStep
import com.example.engine.RangoliStepKind
import com.example.engine.SharpEdgePathBuilder
import com.example.engine.SharpEdgeStrokePath
import com.example.engine.SharpEdgeStrokeStyle
import com.example.engine.SharpPointerVertex
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3IconBadge
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassChipColor
import com.example.ui.theme.glassPanelColor
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private enum class RangoliWorkspaceTab(val label: String) {
    GUIDED_FLORAL("6-Petal Floral"),
    SHARP_POINTER_PAD("Sharp Pointer")
}

@Composable
fun FloralRangoliPreviewCanvas(
    modifier: Modifier = Modifier,
    showDots: Boolean = true
) {
    val design = remember { FloralRangoliEngine.buildSixPetalPointedRangoli() }
    val isDark = LocalIsDarkTheme.current
    val backdropStart = if (isDark) Color(0xFF141422) else Color(0xFF1E1B3A)
    val backdropEnd = if (isDark) Color(0xFF0A0A12) else Color(0xFF141328)

    Canvas(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Brush.radialGradient(listOf(backdropStart, backdropEnd)))
    ) {
        val radiusPx = min(size.width, size.height) * 0.44f
        val centerPx = Offset(size.width * 0.5f, size.height * 0.5f)
        drawRangoliDesign(
            design = design,
            progressSteps = design.totalSteps.toFloat(),
            centerPx = centerPx,
            radiusPx = radiusPx,
            showDots = showDots,
            showGhostGuide = false,
            showCuspMarkers = false,
            strokeScale = 0.72f
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SharpEdgeRangoliStudioView(
    settings: AppSettings,
    topBarInsetPadding: PaddingValues,
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val transparentTheme = settings.transparentThemeEnabled
    val panelSurfaceColor = glassPanelColor(transparentTheme, solidAlpha = 0.96f)
    val chipSurfaceColor = glassChipColor(transparentTheme)
    val borderStrokeColor = glassBorderColor(transparentTheme)

    val design = remember { FloralRangoliEngine.buildSixPetalPointedRangoli() }
    var workspaceTab by remember { mutableStateOf(RangoliWorkspaceTab.GUIDED_FLORAL) }
    var showDots by remember { mutableStateOf(settings.showDots) }
    var showCuspMarkers by remember { mutableStateOf(true) }
    var showGhostGuide by remember { mutableStateOf(true) }

    var guidedStepFloat by remember { mutableFloatStateOf(design.totalSteps.toFloat()) }
    var guidedPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var activePointerMode by remember { mutableStateOf(PointerSegmentMode.SHARP_CORNER) }
    var radialSixFold by remember { mutableStateOf(true) }
    var snapToPulli by remember { mutableStateOf(true) }
    val committedStrokes = remember { mutableStateListOf<List<SharpPointerVertex>>() }
    val activeVertices = remember { mutableStateListOf<SharpPointerVertex>() }
    var padPlaybackStepFloat by remember { mutableFloatStateOf(0f) }
    var padPlaying by remember { mutableStateOf(false) }

    val allPadStrokePaths = remember(committedStrokes.toList(), activeVertices.toList(), radialSixFold) {
        buildPadStrokePaths(
            committed = committedStrokes.toList(),
            active = activeVertices.toList(),
            sixFoldSymmetry = radialSixFold
        )
    }

    LaunchedEffect(allPadStrokePaths.size) {
        if (!padPlaying) {
            padPlaybackStepFloat = allPadStrokePaths.size.toFloat()
        }
    }

    LaunchedEffect(guidedPlaying, playbackSpeed, workspaceTab) {
        if (!guidedPlaying || workspaceTab != RangoliWorkspaceTab.GUIDED_FLORAL) return@LaunchedEffect
        if (guidedStepFloat >= design.totalSteps.toFloat() - 0.001f) {
            guidedStepFloat = 0f
        }
        var lastNanos = 0L
        while (guidedPlaying && workspaceTab == RangoliWorkspaceTab.GUIDED_FLORAL) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val curIdx = floor(guidedStepFloat).toInt().coerceIn(0, design.steps.lastIndex)
                    val curStep = design.steps[curIdx]
                    val stepsPerSec = when (curStep.kind) {
                        RangoliStepKind.FOCAL_DOT -> 2.1f
                        RangoliStepKind.STROKE_OUTLINE -> 1.15f
                        RangoliStepKind.COLOR_FILL -> 0.95f
                    } * playbackSpeed
                    val next = guidedStepFloat + dtSec * stepsPerSec
                    if (next >= design.totalSteps.toFloat()) {
                        guidedStepFloat = design.totalSteps.toFloat()
                        guidedPlaying = false
                    } else {
                        guidedStepFloat = next
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    LaunchedEffect(padPlaying, playbackSpeed, allPadStrokePaths.size, workspaceTab) {
        if (!padPlaying || workspaceTab != RangoliWorkspaceTab.SHARP_POINTER_PAD) return@LaunchedEffect
        val total = allPadStrokePaths.size
        if (total == 0) {
            padPlaying = false
            return@LaunchedEffect
        }
        if (padPlaybackStepFloat >= total.toFloat() - 0.001f) {
            padPlaybackStepFloat = 0f
        }
        var lastNanos = 0L
        while (padPlaying && workspaceTab == RangoliWorkspaceTab.SHARP_POINTER_PAD) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val next = padPlaybackStepFloat + dtSec * 1.35f * playbackSpeed
                    if (next >= total.toFloat()) {
                        padPlaybackStepFloat = total.toFloat()
                        padPlaying = false
                    } else {
                        padPlaybackStepFloat = next
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    val currentStepNumber = floor(guidedStepFloat - 0.0001f).toInt().coerceIn(-1, design.steps.lastIndex) + 1
    val activeGuidedStep = if (currentStepNumber > 0) design.steps[(currentStepNumber - 1).coerceIn(0, design.steps.lastIndex)] else design.steps.first()

    val topOffset = topBarInsetPadding.calculateTopPadding() + 58.dp
    val bottomOffset = bottomNavInsetPadding.calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
    ) {
        val courtyardCenterColor = Color(0xFF1A182D)
        val courtyardEdgeColor = Color(0xFF0D0D16)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(courtyardCenterColor, courtyardEdgeColor)))
        ) {
            if (workspaceTab == RangoliWorkspaceTab.GUIDED_FLORAL) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = topOffset + 96.dp,
                            bottom = bottomOffset + 168.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                        .testTag("rangoli_guided_canvas")
                ) {
                    val radiusPx = min(size.width, size.height) * 0.47f
                    val centerPx = Offset(size.width * 0.5f, size.height * 0.5f)
                    drawRangoliDesign(
                        design = design,
                        progressSteps = guidedStepFloat,
                        centerPx = centerPx,
                        radiusPx = radiusPx,
                        showDots = showDots,
                        showGhostGuide = showGhostGuide,
                        showCuspMarkers = showCuspMarkers,
                        strokeScale = 1.0f
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = topOffset + 96.dp,
                            bottom = bottomOffset + 178.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                        .pointerInput(snapToPulli, activePointerMode) {
                            detectTapGestures { tapOffset ->
                                val radiusPx = min(size.width, size.height) * 0.47f
                                val centerPx = Offset(size.width * 0.5f, size.height * 0.5f)
                                if (radiusPx <= 1f) return@detectTapGestures
                                val rawNorm = Offset(
                                    ((tapOffset.x - centerPx.x) / radiusPx).coerceIn(-1.02f, 1.02f),
                                    ((tapOffset.y - centerPx.y) / radiusPx).coerceIn(-1.02f, 1.02f)
                                )
                                val snappedNorm = if (snapToPulli) {
                                    snapToNearestPulli(rawNorm, design.pulliDots, threshold = 0.11f)
                                } else {
                                    rawNorm
                                }
                                padPlaying = false
                                activeVertices.add(SharpPointerVertex(snappedNorm, activePointerMode))
                            }
                        }
                        .testTag("rangoli_pointer_pad_canvas")
                ) {
                    val radiusPx = min(size.width, size.height) * 0.47f
                    val centerPx = Offset(size.width * 0.5f, size.height * 0.5f)
                    val toPx: (Offset) -> Offset = { n ->
                        Offset(centerPx.x + n.x * radiusPx, centerPx.y + n.y * radiusPx)
                    }

                    drawCircle(color = Color.White.copy(alpha = 0.08f), radius = radiusPx * 0.165f, center = centerPx, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = Color.White.copy(alpha = 0.07f), radius = radiusPx * 0.565f, center = centerPx, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = Color.White.copy(alpha = 0.06f), radius = radiusPx * 0.935f, center = centerPx, style = Stroke(width = 1.dp.toPx()))

                    if (showDots) {
                        design.pulliDots.forEach { dot ->
                            drawCircle(
                                color = Color(0xFFE2E8F0).copy(alpha = 0.55f),
                                radius = 3.2.dp.toPx(),
                                center = toPx(dot)
                            )
                        }
                    }

                    val crispStyle = SharpEdgeStrokeStyle(strokeWidthDp = 2.6f).toComposeStroke(this)
                    allPadStrokePaths.forEachIndexed { idx, strokePath ->
                        val frac = RangoliPlaybackMath.stepProgressForIndex(padPlaybackStepFloat, idx)
                        if (frac > 0.001f) {
                            val composePath = strokePath.buildPartialPath(frac, toPx)
                            drawPath(
                                path = composePath,
                                color = FloralRangoliEngine.ColorCrispChalkWhite,
                                style = crispStyle
                            )
                            if (showCuspMarkers && frac >= 0.999f) {
                                strokePath.cuspVertices.forEach { cusp ->
                                    drawCuspDiamond(toPx(cusp), radiusPx = 4.2.dp.toPx(), color = Color(0xFFFACC15))
                                }
                            }
                            if (frac in 0.01f..0.99f) {
                                val tipPx = toPx(strokePath.pointAtFraction(frac))
                                drawCircle(color = Color(0xFFFACC15), radius = 5.dp.toPx(), center = tipPx)
                            }
                        }
                    }

                    activeVertices.forEach { v ->
                        val pt = toPx(v.position)
                        if (v.mode == PointerSegmentMode.SHARP_CORNER) {
                            drawCuspDiamond(pt, radiusPx = 5.8.dp.toPx(), color = Color(0xFFFACC15))
                        } else {
                            drawCircle(color = Color(0xFF38BDF8), radius = 4.8.dp.toPx(), center = pt)
                        }
                    }
                }
            }
        }

        // Top Sub-Controls
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topOffset, start = 12.dp, end = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = RangoliWorkspaceTab.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val isSelected = workspaceTab == tab
                        val segShape = rememberAnimatedSegmentedHorizontalShape(idx, tabs.size, isSelected)
                        val segBg by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.primaryContainer else panelSurfaceColor,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "rangoli_tab_bg_$idx"
                        )
                        val segFg by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "rangoli_tab_fg_$idx"
                        )
                        Surface(
                            color = segBg,
                            contentColor = segFg,
                            shape = segShape,
                            border = BorderStroke(1.dp, if (isSelected) colorScheme.primary.copy(alpha = 0.55f) else borderStrokeColor),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .m3SpringPress()
                                .clip(segShape)
                                .clickable {
                                    guidedPlaying = false
                                    padPlaying = false
                                    workspaceTab = tab
                                }
                                .testTag("rangoli_subtab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (tab == RangoliWorkspaceTab.GUIDED_FLORAL) {
                                        Icons.Rounded.LocalFlorist
                                    } else {
                                        Icons.Rounded.ChangeHistory
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    tab.label,
                                    style = if (isSelected) MaterialTheme.typography.labelSmallEmphasized else MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                FilterChip(
                    selected = showDots,
                    onClick = { showDots = !showDots },
                    label = { Text("Pulli", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = "Toggle Pulli dots", modifier = Modifier.size(14.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = panelSurfaceColor,
                        selectedContainerColor = colorScheme.primaryContainer,
                        selectedLabelColor = colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("rangoli_toggle_dots")
                )

                FilterChip(
                    selected = showCuspMarkers,
                    onClick = { showCuspMarkers = !showCuspMarkers },
                    label = { Text("Tips", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Highlight sharp cusp tips", modifier = Modifier.size(14.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = panelSurfaceColor,
                        selectedContainerColor = colorScheme.tertiaryContainer,
                        selectedLabelColor = colorScheme.onTertiaryContainer
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("rangoli_toggle_cusps")
                )
            }

            if (workspaceTab == RangoliWorkspaceTab.GUIDED_FLORAL) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    RangoliStage.entries.forEach { stage ->
                        val isCurrentStage = currentStepNumber > 0 && activeGuidedStep.stage == stage
                        FilterChip(
                            selected = isCurrentStage,
                            onClick = {
                                guidedPlaying = false
                                val stageStart = design.firstStepIndexForStage(stage)
                                guidedStepFloat = (stageStart + 1).toFloat().coerceAtMost(design.totalSteps.toFloat())
                            },
                            label = { Text(stage.shortTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = panelSurfaceColor,
                                selectedContainerColor = colorScheme.primary,
                                selectedLabelColor = colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("rangoli_stage_${stage.stageNumber}")
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val modes = PointerSegmentMode.entries
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        modes.forEachIndexed { idx, mode ->
                            val isSelected = activePointerMode == mode
                            val segShape = rememberAnimatedSegmentedHorizontalShape(idx, modes.size, isSelected)
                            val segBg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.primaryContainer else panelSurfaceColor,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "pointer_mode_bg_$idx"
                            )
                            val segFg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "pointer_mode_fg_$idx"
                            )
                            Surface(
                                color = segBg,
                                contentColor = segFg,
                                shape = segShape,
                                border = BorderStroke(1.dp, if (isSelected) colorScheme.primary.copy(alpha = 0.55f) else borderStrokeColor),
                                modifier = Modifier
                                    .heightIn(min = 34.dp)
                                    .m3SpringPress()
                                    .clip(segShape)
                                    .clickable { activePointerMode = mode }
                                    .testTag("pointer_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mode == PointerSegmentMode.SHARP_CORNER) Icons.Rounded.ChangeHistory else Icons.Rounded.Gesture,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        mode.label,
                                        style = if (isSelected) MaterialTheme.typography.labelSmallEmphasized else MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    FilterChip(
                        selected = radialSixFold,
                        onClick = { radialSixFold = !radialSixFold },
                        label = { Text("6× Petal", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("pointer_pad_radial_toggle")
                    )

                    FilterChip(
                        selected = snapToPulli,
                        onClick = { snapToPulli = !snapToPulli },
                        label = { Text("Snap", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("pointer_pad_snap_toggle")
                    )

                    if (activeVertices.size >= 2) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                committedStrokes.add(activeVertices.toList())
                                activeVertices.clear()
                            },
                            label = { Text("Finish", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Rounded.Check, contentDescription = "Finish stroke", modifier = Modifier.size(14.dp)) },
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("pointer_pad_finish_stroke")
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (activeVertices.isNotEmpty()) {
                                activeVertices.removeAt(activeVertices.lastIndex)
                            } else if (committedStrokes.isNotEmpty()) {
                                committedStrokes.removeAt(committedStrokes.lastIndex)
                            }
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("pointer_pad_undo")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo vertex", modifier = Modifier.size(16.dp))
                    }

                    FilledTonalIconButton(
                        onClick = {
                            padPlaying = false
                            activeVertices.clear()
                            committedStrokes.clear()
                            padPlaybackStepFloat = 0f
                        },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("pointer_pad_clear")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear pointer pad", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Bottom Step-by-Step Playback Card
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = bottomOffset + 8.dp, start = 12.dp, end = 12.dp)
        ) {
            val isGuided = workspaceTab == RangoliWorkspaceTab.GUIDED_FLORAL
            val totalSteps = if (isGuided) design.totalSteps else allPadStrokePaths.size
            val activeStepFloat = if (isGuided) guidedStepFloat else padPlaybackStepFloat
            val isPlaying = if (isGuided) guidedPlaying else padPlaying

            Surface(
                color = panelSurfaceColor,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, borderStrokeColor),
                tonalElevation = if (transparentTheme) 0.dp else 3.dp,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        M3IconBadge(
                            icon = if (isGuided) Icons.Rounded.LocalFlorist else Icons.Rounded.ChangeHistory,
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            size = 32.dp,
                            iconSize = 16.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGuided) {
                                    if (currentStepNumber == 0) "Ready · Tap Play or Step Forward" else activeGuidedStep.title
                                } else {
                                    if (allPadStrokePaths.isEmpty()) {
                                        "Tap dots to drop ${activePointerMode.label} vertices"
                                    } else {
                                        "Custom Sharp-Edge Path · ${allPadStrokePaths.size} Strokes"
                                    }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGuided) {
                                    "Step $currentStepNumber / ${design.totalSteps} · ${activeGuidedStep.stage.description}"
                                } else {
                                    "Mode: ${activePointerMode.label} · Crisp Miter Join"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isGuided) {
                            Surface(
                                color = colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { showGhostGuide = !showGhostGuide }
                            ) {
                                Text(
                                    text = if (showGhostGuide) "Guide On" else "Guide Off",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (totalSteps > 0) {
                        Slider(
                            value = activeStepFloat.coerceIn(0f, totalSteps.toFloat()),
                            onValueChange = { v ->
                                if (isGuided) {
                                    guidedPlaying = false
                                    guidedStepFloat = v
                                } else {
                                    padPlaying = false
                                    padPlaybackStepFloat = v
                                }
                            },
                            valueRange = 0f..totalSteps.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colorScheme.primary,
                                activeTrackColor = colorScheme.primary,
                                inactiveTrackColor = colorScheme.surfaceContainerHighest
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .testTag("rangoli_step_scrubber")
                        )
                    }
                }
            }

            Surface(
                color = panelSurfaceColor,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, borderStrokeColor),
                tonalElevation = if (transparentTheme) 0.dp else 4.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (isGuided) {
                                guidedStepFloat = 0f
                                guidedPlaying = true
                            } else if (totalSteps > 0) {
                                padPlaybackStepFloat = 0f
                                padPlaying = true
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = chipSurfaceColor,
                            contentColor = colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("rangoli_replay_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = "Replay from step 1", modifier = Modifier.size(21.dp))
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (isGuided) {
                                guidedPlaying = false
                                guidedStepFloat = RangoliPlaybackMath.stepBackward(guidedStepFloat)
                            } else {
                                padPlaying = false
                                padPlaybackStepFloat = RangoliPlaybackMath.stepBackward(padPlaybackStepFloat)
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = chipSurfaceColor,
                            contentColor = colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("rangoli_step_back_button")
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Step back", modifier = Modifier.size(22.dp))
                    }

                    FloatingActionButton(
                        onClick = {
                            if (isGuided) {
                                if (!guidedPlaying && guidedStepFloat >= design.totalSteps.toFloat() - 0.01f) {
                                    guidedStepFloat = 0f
                                }
                                guidedPlaying = !guidedPlaying
                            } else if (totalSteps > 0) {
                                if (!padPlaying && padPlaybackStepFloat >= totalSteps.toFloat() - 0.01f) {
                                    padPlaybackStepFloat = 0f
                                }
                                padPlaying = !padPlaying
                            }
                        },
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("rangoli_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause playback" else "Play step-by-step",
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            if (isGuided) {
                                guidedPlaying = false
                                guidedStepFloat = RangoliPlaybackMath.stepForward(guidedStepFloat, design.totalSteps)
                            } else {
                                padPlaying = false
                                padPlaybackStepFloat = RangoliPlaybackMath.stepForward(padPlaybackStepFloat, totalSteps)
                            }
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = chipSurfaceColor,
                            contentColor = colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("rangoli_step_forward_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Step forward", modifier = Modifier.size(22.dp))
                    }

                    val speedText = when {
                        playbackSpeed < 0.75f -> "0.5×"
                        playbackSpeed < 1.25f -> "1×"
                        playbackSpeed < 1.75f -> "1.5×"
                        else -> "2×"
                    }
                    Surface(
                        color = chipSurfaceColor,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, borderStrokeColor),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialTheme.shapes.large)
                            .clickable {
                                playbackSpeed = when {
                                    playbackSpeed < 0.75f -> 1.0f
                                    playbackSpeed < 1.25f -> 1.5f
                                    playbackSpeed < 1.75f -> 2.0f
                                    else -> 0.5f
                                }
                            }
                            .testTag("rangoli_speed_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Rounded.Speed,
                                contentDescription = "Playback speed",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = speedText,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = RobotoMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawRangoliDesign(
    design: FloralRangoliDesign,
    progressSteps: Float,
    centerPx: Offset,
    radiusPx: Float,
    showDots: Boolean,
    showGhostGuide: Boolean,
    showCuspMarkers: Boolean,
    strokeScale: Float
) {
    val toPx: (Offset) -> Offset = { norm ->
        Offset(centerPx.x + norm.x * radiusPx, centerPx.y + norm.y * radiusPx)
    }

    if (showGhostGuide) {
        val ghostStroke = Stroke(
            width = (1.1f * strokeScale).dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Miter,
            miter = 12f
        )
        design.steps
            .filter { it.kind == RangoliStepKind.STROKE_OUTLINE }
            .forEach { step ->
                step.paths.forEach { p ->
                    drawPath(
                        path = p.buildFullPath(toPx),
                        color = Color.White.copy(alpha = 0.10f),
                        style = ghostStroke
                    )
                }
            }
    }

    if (showDots) {
        val dotR = (2.6f * strokeScale).dp.toPx()
        design.pulliDots.forEach { dot ->
            drawCircle(
                color = Color(0xFFCBD5E1).copy(alpha = 0.45f),
                radius = dotR,
                center = toPx(dot)
            )
        }
    }

    val orderedSteps = design.steps.sortedWith(compareBy<RangoliStep> { it.renderLayer }.thenBy { it.stepIndex })
    var activeStylusPos: Offset? = null

    orderedSteps.forEach { step ->
        val localFrac = RangoliPlaybackMath.stepProgressForIndex(progressSteps, step.stepIndex)
        if (localFrac <= 0.0005f) return@forEach

        when (step.kind) {
            RangoliStepKind.COLOR_FILL -> {
                val eased = FastOutSlowInEasing.transform(localFrac)
                val fillAlpha = 0.92f * eased
                step.paths.forEach { fillPath ->
                    val scale = 0.86f + 0.14f * eased
                    val scaledTransform: (Offset) -> Offset = { norm ->
                        Offset(centerPx.x + norm.x * radiusPx * scale, centerPx.y + norm.y * radiusPx * scale)
                    }
                    drawPath(
                        path = fillPath.buildFullPath(scaledTransform),
                        color = step.fillColor.copy(alpha = fillAlpha),
                        style = Fill
                    )
                }
            }

            RangoliStepKind.STROKE_OUTLINE -> {
                val crispStroke = Stroke(
                    width = (step.strokeStyle.strokeWidthDp * strokeScale).dp.toPx(),
                    miter = step.strokeStyle.miter,
                    cap = step.strokeStyle.cap,
                    join = step.strokeStyle.join,
                    pathEffect = null
                )
                step.paths.forEach { strokePath ->
                    val composePath = strokePath.buildPartialPath(localFrac, toPx)
                    drawPath(
                        path = composePath,
                        color = step.strokeColor,
                        style = crispStroke
                    )
                    if (localFrac in 0.01f..0.99f) {
                        activeStylusPos = toPx(strokePath.pointAtFraction(localFrac))
                    }
                    if (showCuspMarkers && localFrac >= 0.995f) {
                        strokePath.cuspVertices.forEach { cusp ->
                            drawCuspDiamond(
                                center = toPx(cusp),
                                radiusPx = (3.6f * strokeScale).dp.toPx(),
                                color = Color(0xFFFACC15)
                            )
                        }
                    }
                }
            }

            RangoliStepKind.FOCAL_DOT -> {
                val dotCenter = step.dotCenter ?: Offset.Zero
                val eased = FastOutSlowInEasing.transform(localFrac)
                drawCircle(
                    color = step.strokeColor,
                    radius = radiusPx * step.dotRadiusNorm * eased,
                    center = toPx(dotCenter)
                )
            }
        }
    }

    activeStylusPos?.let { head ->
        drawCircle(color = Color(0xFFFACC15).copy(alpha = 0.30f), radius = 10.dp.toPx(), center = head)
        drawCircle(color = Color(0xFFFACC15), radius = 4.5.dp.toPx(), center = head)
    }
}

private fun DrawScope.drawCuspDiamond(center: Offset, radiusPx: Float, color: Color) {
    val diamond = Path().apply {
        moveTo(center.x, center.y - radiusPx)
        lineTo(center.x + radiusPx, center.y)
        lineTo(center.x, center.y + radiusPx)
        lineTo(center.x - radiusPx, center.y)
        close()
    }
    drawPath(diamond, color = color, style = Fill)
}

private fun snapToNearestPulli(raw: Offset, dots: List<Offset>, threshold: Float): Offset {
    var best = raw
    var bestDist = threshold
    dots.forEach { dot ->
        val d = hypot(raw.x - dot.x, raw.y - dot.y)
        if (d < bestDist) {
            bestDist = d
            best = dot
        }
    }
    return best
}

private fun buildPadStrokePaths(
    committed: List<List<SharpPointerVertex>>,
    active: List<SharpPointerVertex>,
    sixFoldSymmetry: Boolean
): List<SharpEdgeStrokePath> {
    val allRaw = buildList {
        addAll(committed)
        if (active.size >= 2) add(active)
    }
    val result = mutableListOf<SharpEdgeStrokePath>()
    val folds = if (sixFoldSymmetry) 6 else 1
    allRaw.forEach { verts ->
        for (k in 0 until folds) {
            val angleRad = (k * 60.0) * (PI / 180.0)
            val c = cos(angleRad).toFloat()
            val s = sin(angleRad).toFloat()
            val rotated = verts.map { v ->
                v.copy(
                    position = Offset(
                        v.position.x * c - v.position.y * s,
                        v.position.x * s + v.position.y * c
                    )
                )
            }
            val built = SharpEdgePathBuilder.buildFromPointerVertices(rotated)
            if (built.segments.isNotEmpty()) {
                result.add(built)
            }
        }
    }
    return result
}
