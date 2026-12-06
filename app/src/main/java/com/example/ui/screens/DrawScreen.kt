package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExploreUploadStore
import com.example.engine.DrawCanvasTool
import com.example.engine.ExploreCategory
import com.example.engine.KolamColorMode
import com.example.engine.MarkerTipPreset
import com.example.engine.PrastaramEngine
import com.example.ui.AppDestination
import com.example.ui.DotEditTool
import com.example.ui.KolamViewModel
import com.example.ui.components.KolamStageCanvas
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.EmeraldAlignedDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3Motion
import com.example.ui.theme.MarkerPenSwatches
import com.example.ui.theme.NewDrawingSwatches
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusSafe
import com.example.ui.theme.StudioKolamPlatters
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassChipColor
import com.example.ui.theme.glassPanelColor
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedHorizontalShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DrawScreen(
    viewModel: KolamViewModel,
    topBarInsetPadding: PaddingValues = PaddingValues(0.dp),
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val geometry by viewModel.geometry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val drawState by viewModel.drawState.collectAsStateWithLifecycle()

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDarkTheme = LocalIsDarkTheme.current
    val transparentTheme = settings.transparentThemeEnabled
    val panelSurfaceColor = glassPanelColor(transparentTheme, solidAlpha = 0.98f)
    val chipSurfaceColor = glassChipColor(transparentTheme)
    val borderStrokeColor = glassBorderColor(transparentTheme)
    val alignedEmerald = if (isDarkTheme) StatusSafe else EmeraldAlignedDark

    var alignedAxis by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var activeDockTab by remember { mutableIntStateOf(0) } // 0 = Weave, 1 = Style, 2 = Canvas

    LaunchedEffect(settings.symmetryGuides) {
        if (!settings.symmetryGuides) {
            alignedAxis = null
        }
    }

    val traceReferenceBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = drawState.traceReferenceImagePath
    ) {
        value = drawState.traceReferenceImagePath?.let { path ->
            withContext(Dispatchers.IO) {
                ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = 1280)?.asImageBitmap()
            }
        }
    }

    val isSingleStrokeSikku = geometry.loopCount == 1 && design.dots.size >= 4

    BackHandler(enabled = drawState.focusMode) {
        viewModel.setFocusMode(false)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
    ) {
        val isCompactHeight = maxHeight < 500.dp
        val compactPanelMaxHeight = (maxHeight * 0.36f).coerceAtLeast(100.dp)
        val topSafeClearance = if (drawState.focusMode) {
            12.dp
        } else if (isCompactHeight) {
            topBarInsetPadding.calculateTopPadding() + (if (drawState.onCanvasEditMode) 96.dp else 52.dp)
        } else {
            topBarInsetPadding.calculateTopPadding() + (if (drawState.onCanvasEditMode) 152.dp else 106.dp)
        }
        val bottomSafeClearance = if (drawState.focusMode) {
            12.dp
        } else if (isCompactHeight) {
            bottomNavInsetPadding.calculateBottomPadding() +
                when {
                    drawState.toolbarExpanded || drawState.activeTool == DrawCanvasTool.MARKER -> 156.dp
                    else -> 64.dp
                }
        } else {
            bottomNavInsetPadding.calculateBottomPadding() +
                when {
                    drawState.toolbarExpanded && drawState.activeTool == DrawCanvasTool.MARKER -> 304.dp
                    drawState.toolbarExpanded -> 244.dp
                    drawState.activeTool == DrawCanvasTool.MARKER -> 152.dp
                    else -> 82.dp
                }
        }
        // 1. Full-bleed Interactive Prastaram Canvas Stage
        KolamStageCanvas(
            design = design,
            geometry = geometry,
            settings = settings,
            zoom = drawState.zoom,
            panX = drawState.panX,
            panY = drawState.panY,
            isLearnMode = false,
            showGridLines = drawState.gridVisible,
            showSymmetryGuides = settings.symmetryGuides,
            axisMode = drawState.axisMode,
            mirrorEnabled = drawState.mirrorEnabled,
            onCanvasEditMode = drawState.onCanvasEditMode,
            panMode = drawState.panMode,
            activeTool = drawState.activeTool,
            activeMarkerColorHex = drawState.markerColorHex,
            activeMarkerWidthDp = drawState.markerWidthDp,
            markerEraserActive = drawState.markerEraserActive,
            smartLoopCloseEnabled = drawState.smartLoopCloseEnabled,
            markerMirrorEnabled = drawState.markerMirrorEnabled,
            markerDotClearanceEnabled = drawState.markerDotClearanceEnabled,
            onCommitMarkerStroke = { pts, isClosed -> viewModel.commitFreehandMarkerStroke(pts, isClosed) },
            onEraseMarkerStrokeAt = { wx, wy, scalePx, densityPx, recordUndo ->
                viewModel.eraseMarkerStrokeAt(wx, wy, scalePx, densityPx, recordUndo)
            },
            onDrawGestureStart = { viewModel.onCanvasDrawGestureStart() },
            tipEditMode = drawState.tipEditMode,
            dotEditTool = drawState.dotEditTool,
            dotEditSymmetry = drawState.dotEditSymmetry,
            particles = drawState.particles,
            onTransformGesture = { z, dx, dy, fx, fy, maxPx, maxPy ->
                viewModel.updateDrawTransform(z, dx, dy, fx, fy, maxPx, maxPy)
            },
            onDoubleTapResetZoom = { viewModel.adjustDrawZoom(1f, reset = true) },
            onGateInteract = { gate, forceState -> viewModel.interactGateOnCanvas(gate, forceState) },
            onBeginHandleDrag = { viewModel.beginVertexHandleDrag() },
            onMoveHandle = { key, wx, wy -> viewModel.moveVertexHandle(key, wx, wy) },
            onEndHandleDrag = { viewModel.endVertexHandleDrag() },
            onResetHandle = { key -> viewModel.resetVertexHandle(key) },
            onChalkTrail = { wx, wy -> viewModel.spawnChalkTrail(wx, wy) },
            onDotTap = { dot -> viewModel.toggleDotAt(dot) },
            onPointerAlignmentChange = { alignedAxis = it },
            traceReferenceImage = traceReferenceBitmap,
            traceReferenceOpacity = drawState.traceReferenceOpacity,
            topSafePadding = topSafeClearance,
            bottomSafePadding = bottomSafeClearance,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Floating Top Studio Header
        AnimatedVisibility(
            visible = !drawState.focusMode,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
            exit = M3Motion.panelExit(motionScheme, Alignment.Top),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(topBarInsetPadding)
                    .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 4.dp else 8.dp)
            ) {
            if (!isCompactHeight) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (settings.topPatternInfo) {
                    val hasPulledTips = design.vertexOffsets.isNotEmpty()
                    Surface(
                        color = panelSurfaceColor,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(
                            width = 1.dp,
                            color = when {
                                isSingleStrokeSikku -> alignedEmerald.copy(alpha = 0.7f)
                                hasPulledTips -> alignedEmerald.copy(alpha = 0.55f)
                                else -> borderStrokeColor
                            }
                        ),
                        tonalElevation = if (transparentTheme) 0.dp else 2.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { viewModel.setShowDotsSheet(true) }
                            .testTag("draw_top_pattern_info")
                    ) {
                        val tipSuffix = if (hasPulledTips) {
                            " · ${design.vertexOffsets.size} Tip${if (design.vertexOffsets.size == 1) "" else "s"}"
                        } else {
                            " · R ${String.format("%.2f", design.loopRadius)}u"
                        }
                        val markSuffix = if (geometry.markerStrokeMetrics.isNotEmpty()) {
                            " · ${geometry.markerStrokeMetrics.size} Mark"
                        } else ""
                        Text(
                            text = if (isSingleStrokeSikku) {
                                "${design.formula} · 1-Stroke$markSuffix$tipSuffix"
                            } else {
                                "${design.formula} · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markSuffix$tipSuffix"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSingleStrokeSikku) alignedEmerald else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DrawZoomChip(
                        label = "−",
                        index = 0,
                        count = 3,
                        panelColor = panelSurfaceColor,
                        borderColor = borderStrokeColor,
                        testTag = "draw_zoom_out",
                        onClick = { viewModel.adjustDrawZoom(0.82f) }
                    )
                    DrawZoomChip(
                        label = "${(drawState.zoom * 100).roundToInt()}%",
                        index = 1,
                        count = 3,
                        panelColor = panelSurfaceColor,
                        borderColor = borderStrokeColor,
                        testTag = "draw_zoom_reset",
                        onClick = { viewModel.adjustDrawZoom(1f, reset = true) }
                    )
                    DrawZoomChip(
                        label = "+",
                        index = 2,
                        count = 3,
                        panelColor = panelSurfaceColor,
                        borderColor = borderStrokeColor,
                        testTag = "draw_zoom_in",
                        onClick = { viewModel.adjustDrawZoom(1.22f) }
                    )
                }
            }
            }

            // Expressive Weave | Marker | Pan Tool Switcher + (Inline Zoom in landscape) + Focus Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("draw_tool_switcher")
                ) {
                    val toolItems = listOf(
                        Triple(DrawCanvasTool.WEAVE, Icons.Rounded.AutoFixHigh, "draw_tool_weave"),
                        Triple(DrawCanvasTool.MARKER, Icons.Rounded.Edit, "draw_tool_marker"),
                        Triple(DrawCanvasTool.PAN, Icons.Rounded.OpenWith, "draw_pan_toggle")
                    )
                    toolItems.forEachIndexed { idx, (tool, icon, tag) ->
                        val checked = drawState.activeTool == tool
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            toolItems.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = checked,
                            onCheckedChange = { viewModel.setDrawTool(tool) },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = panelSurfaceColor,
                                contentColor = colorScheme.onSurfaceVariant,
                                checkedContainerColor = colorScheme.primaryContainer,
                                checkedContentColor = colorScheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .m3SpringPress()
                                .testTag(tag)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = "${tool.label} tool",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tool.label,
                                style = if (checked) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (isCompactHeight) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DrawZoomChip(
                            label = "−",
                            index = 0,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "draw_zoom_out",
                            onClick = { viewModel.adjustDrawZoom(0.82f) }
                        )
                        DrawZoomChip(
                            label = "${(drawState.zoom * 100).roundToInt()}%",
                            index = 1,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "draw_zoom_reset",
                            onClick = { viewModel.adjustDrawZoom(1f, reset = true) }
                        )
                        DrawZoomChip(
                            label = "+",
                            index = 2,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "draw_zoom_in",
                            onClick = { viewModel.adjustDrawZoom(1.22f) }
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { viewModel.toggleFocusMode() },
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = panelSurfaceColor,
                        contentColor = colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .m3SpringPress()
                        .testTag("draw_focus_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Enter full-screen focus mode",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (traceReferenceBitmap != null) {
                Surface(
                    color = panelSurfaceColor,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("draw_trace_reference_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Tracing reference underlay",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Trace",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = colorScheme.onSurface
                        )
                        Slider(
                            value = drawState.traceReferenceOpacity,
                            onValueChange = { viewModel.setTraceReferenceOpacity(it) },
                            valueRange = 0.08f..0.75f,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = { viewModel.clearTraceReference() },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("draw_trace_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear tracing underlay",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (drawState.onCanvasEditMode) {
                Surface(
                    color = panelSurfaceColor,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        val isRemoveDots = drawState.dotEditTool == DotEditTool.REMOVE
                        ToggleButton(
                            checked = isRemoveDots,
                            onCheckedChange = { removeChecked ->
                                viewModel.setDotEditTool(
                                    if (removeChecked) DotEditTool.REMOVE else DotEditTool.ADD
                                )
                            },
                            shapes = ToggleButtonDefaults.shapesFor(40.dp),
                            colors = ToggleButtonDefaults.toggleButtonColors(
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                checkedContainerColor = colorScheme.errorContainer,
                                checkedContentColor = colorScheme.onErrorContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .m3SpringPress()
                                .testTag("draw_dot_edit_add_remove_toggle")
                        ) {
                            Icon(
                                imageVector = if (isRemoveDots) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.AddCircleOutline,
                                contentDescription = if (isRemoveDots) "Remove dots mode" else "Add dots mode",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRemoveDots) "Remove" else "Add",
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Switch Add or Remove",
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DrawFilterChip(
                            label = "+Ring",
                            selected = false,
                            transparentTheme = transparentTheme,
                            onClick = { viewModel.expandRingNonDestructive() }
                        )
                        DrawFilterChip(
                            label = "${drawState.dotEditSymmetry}×",
                            selected = drawState.dotEditSymmetry > 1,
                            transparentTheme = transparentTheme,
                            onClick = { viewModel.cycleDotEditSymmetry() }
                        )
                        Button(
                            onClick = { viewModel.setOnCanvasEditMode(false) },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .m3SpringPress()
                                .testTag("dot_edit_done_button")
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Done editing dots", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Done")
                        }
                    }
                }
            }

            val visibleAlignedAxis = if (settings.symmetryGuides) alignedAxis else null
            if (visibleAlignedAxis != null || drawState.panMode || drawState.activeTool == DrawCanvasTool.MARKER) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (visibleAlignedAxis != null) {
                        Surface(
                            color = alignedEmerald.copy(alpha = 0.18f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, alignedEmerald)
                        ) {
                            Text(
                                text = "Aligned · $visibleAlignedAxis",
                                style = MaterialTheme.typography.labelSmall,
                                color = alignedEmerald,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (drawState.activeTool == DrawCanvasTool.MARKER) {
                        val isErasing = drawState.markerEraserActive
                        Surface(
                            color = if (isErasing) colorScheme.errorContainer.copy(alpha = 0.94f) else colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, if (isErasing) colorScheme.error.copy(alpha = 0.5f) else borderStrokeColor)
                        ) {
                            Text(
                                text = when {
                                    isErasing -> "Eraser · Tap or drag strokes to erase"
                                    design.hideAutoWeave -> "Marker Pen · Dots Only"
                                    else -> "Marker Pen · Draw freely around dots"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isErasing) colorScheme.onErrorContainer else colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (drawState.panMode) {
                        Surface(
                            color = colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { viewModel.setDrawTool(DrawCanvasTool.WEAVE) }
                        ) {
                            Text(
                                text = "Pan Mode · Tap to Weave",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
        }

        // 2b. Minimal Full-Screen Focus HUD Pill (when panels are hidden)
        AnimatedVisibility(
            visible = drawState.focusMode,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
            exit = M3Motion.panelExit(motionScheme, Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(topBarInsetPadding)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                color = panelSurfaceColor,
                shape = CircleShape,
                border = BorderStroke(1.dp, borderStrokeColor),
                shadowElevation = 4.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    if (drawState.activeTool == DrawCanvasTool.MARKER) {
                        FilledTonalIconButton(
                            onClick = { viewModel.setMarkerEraserActive(!drawState.markerEraserActive) },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (drawState.markerEraserActive) colorScheme.errorContainer else colorScheme.primaryContainer,
                                contentColor = if (drawState.markerEraserActive) colorScheme.onErrorContainer else colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("draw_focus_eraser_toggle")
                        ) {
                            Icon(
                                imageVector = if (drawState.markerEraserActive) Icons.Rounded.AutoFixOff else Icons.Rounded.Edit,
                                contentDescription = if (drawState.markerEraserActive) "Switch to Marker Pen" else "Switch to Stroke Eraser",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (drawState.canUndo) {
                        FilledTonalIconButton(
                            onClick = { viewModel.undo() },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = chipSurfaceColor,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("draw_focus_undo")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { viewModel.setFocusMode(false) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .m3SpringPress()
                            .testTag("draw_exit_focus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = "Exit full-screen focus mode",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Exit Focus", style = MaterialTheme.typography.labelMediumEmphasized, maxLines = 1)
                    }
                }
            }
        }

        // 3. Bottom Stack: Quick Export + Quick-Play FAB + Studio Dock
        AnimatedVisibility(
            visible = !drawState.focusMode,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
            exit = M3Motion.panelExit(motionScheme, Alignment.Bottom),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(bottomNavInsetPadding)
                .imePadding()
                .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 4.dp else 6.dp)
        ) {
            if (!isCompactHeight) {
            Box(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp, start = 4.dp, end = 4.dp)
            ) {
                Surface(
                    color = panelSurfaceColor,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, borderStrokeColor),
                    shadowElevation = if (transparentTheme) 2.dp else 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .clickable { viewModel.setShowShareSheet(true) }
                        .testTag("draw_export_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Export or share current Kolam",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Export",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface
                        )
                    }
                }

                FloatingActionButton(
                    onClick = { viewModel.playActiveDesignInLearn() },
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(52.dp)
                        .testTag("draw_quick_play_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play current Kolam in Learn mode",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            }

            var dragAccumulator by remember { mutableFloatStateOf(0f) }
            Surface(
                color = panelSurfaceColor,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, borderStrokeColor),
                tonalElevation = if (transparentTheme) 0.dp else 4.dp,
                shadowElevation = if (transparentTheme) 2.dp else 6.dp,
                modifier = Modifier
                    .widthIn(max = if (isCompactHeight) 740.dp else 640.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = if (isCompactHeight) 10.dp else 14.dp, vertical = if (isCompactHeight) 5.dp else 8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { viewModel.toggleToolbarExpanded() }
                            .pointerInput(drawState.toolbarExpanded) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccumulator = 0f },
                                    onVerticalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                                    onDragEnd = {
                                        if (dragAccumulator > 28f && drawState.toolbarExpanded) {
                                            viewModel.toggleToolbarExpanded()
                                        } else if (dragAccumulator < -28f && !drawState.toolbarExpanded) {
                                            viewModel.toggleToolbarExpanded()
                                        }
                                        dragAccumulator = 0f
                                    }
                                )
                            }
                            .padding(vertical = 4.dp)
                            .testTag("draw_sheet_drag_handle")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        val pingalaStr = PrastaramEngine.formatBigIntCompact(geometry.pingalaIndex)
                        Surface(
                            color = colorScheme.secondaryContainer.copy(alpha = 0.85f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { viewModel.setShowDotsSheet(true) }
                                .testTag("draw_muggula_badge")
                        ) {
                            Text(
                                text = "Muggula #$pingalaStr · ${design.dots.size} Pulli",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }

                        if (isCompactHeight) {
                            FilledTonalIconButton(
                                onClick = { viewModel.setShowShareSheet(true) },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.primary
                                ),
                                modifier = Modifier
                                    .size(36.dp)
                                    .m3SpringPress()
                                    .testTag("draw_export_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Export or share current Kolam", modifier = Modifier.size(17.dp))
                            }
                            FilledTonalIconButton(
                                onClick = { viewModel.playActiveDesignInLearn() },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .size(36.dp)
                                    .m3SpringPress()
                                    .testTag("draw_quick_play_fab")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play current Kolam in Learn mode", modifier = Modifier.size(19.dp))
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { viewModel.undo() },
                            enabled = drawState.canUndo,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = chipSurfaceColor,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .m3SpringPress(enabled = drawState.canUndo)
                                .testTag("draw_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                        }

                        FilledTonalIconButton(
                            onClick = { viewModel.redo() },
                            enabled = drawState.canRedo,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = chipSurfaceColor,
                                contentColor = colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .m3SpringPress(enabled = drawState.canRedo)
                                .testTag("draw_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                        }

                        FilledTonalButton(
                            onClick = { showSaveDialog = true },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .m3SpringPress()
                                .testTag("draw_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save", style = MaterialTheme.typography.labelMediumEmphasized, maxLines = 1)
                        }

                        FilledTonalIconButton(
                            onClick = { viewModel.toggleToolbarExpanded() },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = chipSurfaceColor,
                                contentColor = colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .m3SpringPress()
                                .testTag("draw_toolbar_collapse")
                        ) {
                            Icon(
                                imageVector = if (drawState.toolbarExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                contentDescription = if (drawState.toolbarExpanded) "Collapse toolbar" else "Expand toolbar",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = drawState.activeTool == DrawCanvasTool.MARKER,
                        enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                        exit = M3Motion.panelExit(motionScheme, Alignment.Bottom)
                    ) {
                        var markerMenuExpanded by remember { mutableStateOf(false) }
                        val markerChevronRotation by animateFloatAsState(
                            targetValue = if (markerMenuExpanded) 180f else 0f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "marker_split_chevron_rot"
                        )
                        val splitButtonColors = if (drawState.markerEraserActive) {
                            ButtonDefaults.buttonColors(
                                containerColor = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isCompactHeight) {
                                        Modifier
                                            .heightIn(max = compactPanelMaxHeight)
                                            .verticalScroll(rememberScrollState())
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(top = 8.dp, bottom = 2.dp)
                                .testTag("draw_marker_panel")
                        ) {
                            Spacer(modifier = Modifier.height(2.dp))

                            // Row 1: M3 Expressive SplitButtonLayout with Grouped Dropdown Menu + Marker Swatches
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.testTag("draw_marker_split_button_anchor")) {
                                    SplitButtonLayout(
                                        leadingButton = {
                                            SplitButtonDefaults.LeadingButton(
                                                onClick = { viewModel.toggleMarkerEraser() },
                                                colors = splitButtonColors,
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 42.dp)
                                                    .testTag("draw_marker_split_leading")
                                            ) {
                                                Icon(
                                                    imageVector = if (drawState.markerEraserActive) {
                                                        Icons.Rounded.AutoFixOff
                                                    } else {
                                                        Icons.Rounded.Edit
                                                    },
                                                    contentDescription = if (drawState.markerEraserActive) {
                                                        "Switch back to Marker Pen"
                                                    } else {
                                                        "Switch to Stroke Eraser"
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (drawState.markerEraserActive) {
                                                        "Eraser"
                                                    } else {
                                                        drawState.markerPreset.shortLabel
                                                    },
                                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                                    maxLines = 1
                                                )
                                            }
                                        },
                                        trailingButton = {
                                            SplitButtonDefaults.TrailingButton(
                                                checked = markerMenuExpanded,
                                                onCheckedChange = { markerMenuExpanded = it },
                                                colors = splitButtonColors,
                                                modifier = Modifier
                                                    .heightIn(min = 42.dp)
                                                    .testTag("draw_marker_split_trailing")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = "Open Marker options menu",
                                                    modifier = Modifier
                                                        .size(SplitButtonDefaults.TrailingIconSize)
                                                        .graphicsLayer { rotationZ = markerChevronRotation }
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("draw_marker_split_button")
                                    )

                                    DropdownMenuPopup(
                                        expanded = markerMenuExpanded,
                                        onDismissRequest = { markerMenuExpanded = false }
                                    ) {
                                        // Group 0: Marker Tip Presets & Eraser
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 0, count = 3)
                                        ) {
                                            MarkerTipPreset.entries.forEach { preset ->
                                                val isPresetSelected = !drawState.markerEraserActive &&
                                                    drawState.markerPreset == preset
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text(
                                                                text = preset.label,
                                                                style = if (isPresetSelected) {
                                                                    MaterialTheme.typography.labelLargeEmphasized
                                                                } else {
                                                                    MaterialTheme.typography.labelLarge
                                                                }
                                                            )
                                                            Text(
                                                                text = preset.description,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = when (preset) {
                                                                MarkerTipPreset.FINE -> Icons.Rounded.Edit
                                                                MarkerTipPreset.CHALK -> Icons.Rounded.Grain
                                                                MarkerTipPreset.BOLD -> Icons.Rounded.Brush
                                                            },
                                                            contentDescription = null,
                                                            tint = if (isPresetSelected) colorScheme.primary else colorScheme.onSurfaceVariant
                                                        )
                                                    },
                                                    trailingIcon = if (isPresetSelected) {
                                                        {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "${preset.label} active",
                                                                tint = colorScheme.primary,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    } else {
                                                        null
                                                    },
                                                    onClick = {
                                                        markerMenuExpanded = false
                                                        viewModel.selectMarkerPreset(preset)
                                                    },
                                                    modifier = Modifier.testTag("draw_marker_preset_${preset.name.lowercase()}")
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Stroke Eraser",
                                                        color = if (drawState.markerEraserActive) colorScheme.error else colorScheme.onSurface,
                                                        style = if (drawState.markerEraserActive) {
                                                            MaterialTheme.typography.labelLargeEmphasized
                                                        } else {
                                                            MaterialTheme.typography.labelLarge
                                                        }
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AutoFixOff,
                                                        contentDescription = null,
                                                        tint = if (drawState.markerEraserActive) colorScheme.error else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                trailingIcon = if (drawState.markerEraserActive) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Stroke Eraser active",
                                                            tint = colorScheme.error,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    markerMenuExpanded = false
                                                    viewModel.setMarkerEraserActive(true)
                                                },
                                                modifier = Modifier.testTag("draw_marker_erase_mode")
                                            )
                                        }

                                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                        // Group 1: Smart Marker Behavior & Symmetry
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 1, count = 3)
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Auto-Close Loops",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TripOrigin,
                                                        contentDescription = null,
                                                        tint = if (drawState.smartLoopCloseEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                trailingIcon = if (drawState.smartLoopCloseEnabled) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Auto-Close enabled",
                                                            tint = colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    viewModel.toggleSmartLoopClose()
                                                },
                                                modifier = Modifier.testTag("draw_marker_auto_close")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Mirror Strokes (${drawState.axisMode.label})",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Flip,
                                                        contentDescription = null,
                                                        tint = if (drawState.markerMirrorEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                trailingIcon = if (drawState.markerMirrorEnabled) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Mirror Strokes enabled",
                                                            tint = colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    viewModel.toggleMarkerMirrorEnabled()
                                                },
                                                modifier = Modifier.testTag("draw_marker_mirror_toggle")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Weave Around Dots",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Adjust,
                                                        contentDescription = null,
                                                        tint = if (drawState.markerDotClearanceEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                trailingIcon = if (drawState.markerDotClearanceEnabled) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Weave Around Dots enabled",
                                                            tint = colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    viewModel.toggleMarkerDotClearanceEnabled()
                                                },
                                                modifier = Modifier.testTag("draw_marker_dot_clearance_toggle")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Dots Only (Hide Weave)",
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (design.hideAutoWeave) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = null,
                                                        tint = if (design.hideAutoWeave) colorScheme.primary else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                trailingIcon = if (design.hideAutoWeave) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = "Dots Only enabled",
                                                            tint = colorScheme.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                                onClick = {
                                                    viewModel.toggleHideAutoWeave()
                                                },
                                                modifier = Modifier.testTag("draw_marker_dots_only")
                                            )
                                        }

                                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                        // Group 2: Stroke History Actions
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 2, count = 3)
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Undo Last Stroke") },
                                                enabled = design.resolvedMarkerStrokes.isNotEmpty(),
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    markerMenuExpanded = false
                                                    viewModel.undoLastMarkerStroke()
                                                },
                                                modifier = Modifier.testTag("draw_marker_undo")
                                            )
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Clear All Marker",
                                                        color = if (design.resolvedMarkerStrokes.isNotEmpty() || design.hideAutoWeave) {
                                                            colorScheme.error
                                                        } else {
                                                            colorScheme.onSurface.copy(alpha = 0.38f)
                                                        }
                                                    )
                                                },
                                                enabled = design.resolvedMarkerStrokes.isNotEmpty() || design.hideAutoWeave,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteSweep,
                                                        contentDescription = null,
                                                        tint = if (design.resolvedMarkerStrokes.isNotEmpty() || design.hideAutoWeave) {
                                                            colorScheme.error
                                                        } else {
                                                            colorScheme.onSurface.copy(alpha = 0.38f)
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    markerMenuExpanded = false
                                                    viewModel.clearMarkerStrokes()
                                                },
                                                modifier = Modifier.testTag("draw_marker_clear")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    MarkerPenSwatches.forEach { swatch ->
                                        val selected = !drawState.markerEraserActive &&
                                            drawState.markerColorHex.equals(swatch.hex, ignoreCase = true)
                                        val checkTint = if (swatch.color.luminance() > 0.6f) Color(0xFF18181B) else Color.White
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.setMarkerColorHex(swatch.hex) }
                                                .testTag("draw_marker_color_${swatch.name.lowercase().replace(" ", "_")}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.color)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.2.dp,
                                                        color = if (selected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "${swatch.name} selected",
                                                        tint = checkTint,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Row 2: Precision Stroke Slider + Live Mode Badges + Quick Undo
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (drawState.markerEraserActive) {
                                    Surface(
                                        color = colorScheme.errorContainer.copy(alpha = 0.7f),
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoFixOff,
                                                contentDescription = null,
                                                tint = colorScheme.onErrorContainer,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Drag over any marker stroke to erase",
                                                style = MaterialTheme.typography.labelSmallEmphasized,
                                                color = colorScheme.onErrorContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    val previewDotSize = (drawState.markerWidthDp * 0.9f).coerceIn(8f, 20f).dp
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(previewDotSize)
                                                .clip(CircleShape)
                                                .background(parseHexColor(drawState.markerColorHex))
                                                .border(1.dp, colorScheme.outline.copy(alpha = 0.45f), CircleShape)
                                        )
                                    }
                                    Slider(
                                        value = drawState.markerWidthDp,
                                        onValueChange = { viewModel.setMarkerWidthDp(it) },
                                        valueRange = 4f..22f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colorScheme.primary,
                                            activeTrackColor = colorScheme.primary,
                                            inactiveTrackColor = colorScheme.surfaceContainerHighest
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(24.dp)
                                            .testTag("draw_marker_width_slider")
                                    )
                                    Text(
                                        text = "${drawState.markerWidthDp.roundToInt()}dp",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                    if (drawState.markerMirrorEnabled) {
                                        Surface(
                                            color = colorScheme.secondaryContainer,
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = drawState.axisMode.label,
                                                style = MaterialTheme.typography.labelSmallEmphasized,
                                                color = colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (design.resolvedMarkerStrokes.isNotEmpty()) {
                                    FilledTonalIconButton(
                                        onClick = { viewModel.undoLastMarkerStroke() },
                                        shapes = IconButtonDefaults.shapes(),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = chipSurfaceColor,
                                            contentColor = colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .m3SpringPress()
                                            .testTag("draw_marker_quick_undo")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                                            contentDescription = "Undo last marker stroke",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = drawState.toolbarExpanded,
                        enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                        exit = M3Motion.panelExit(motionScheme, Alignment.Bottom)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .then(
                                    if (isCompactHeight) {
                                        Modifier
                                            .heightIn(max = compactPanelMaxHeight)
                                            .verticalScroll(rememberScrollState())
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(top = 8.dp, bottom = 2.dp)
                        ) {
                            Spacer(modifier = Modifier.height(2.dp))

                            val dockTabs = listOf(
                                Triple("Weave", Icons.Rounded.AutoFixHigh, "draw_tab_weave"),
                                Triple("Style", Icons.Rounded.Brush, "draw_tab_style"),
                                Triple("Canvas", Icons.Rounded.Tune, "draw_tab_canvas")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                dockTabs.forEachIndexed { idx, (label, icon, tag) ->
                                    val isSelected = activeDockTab == idx
                                    val segShape = rememberAnimatedSegmentedHorizontalShape(idx, dockTabs.size, isSelected)
                                    val segBg by animateColorAsState(
                                        targetValue = if (isSelected) colorScheme.primaryContainer else chipSurfaceColor,
                                        animationSpec = motionScheme.fastEffectsSpec(),
                                        label = "draw_dock_bg_$idx"
                                    )
                                    val segFg by animateColorAsState(
                                        targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                        animationSpec = motionScheme.fastEffectsSpec(),
                                        label = "draw_dock_fg_$idx"
                                    )
                                    Surface(
                                        color = segBg,
                                        contentColor = segFg,
                                        shape = segShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .m3SpringPress()
                                            .clip(segShape)
                                            .clickable {
                                                viewModel.hapticTick()
                                                activeDockTab = idx
                                            }
                                            .testTag(tag)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                label,
                                                style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = activeDockTab,
                                transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
                                label = "draw_dock_tab_content"
                            ) { tabIndex ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    when (tabIndex) {
                                        0 -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                DrawFilterChip(
                                                    label = if (drawState.tipEditMode) "Green Dots On" else "Green Dots",
                                                    selected = drawState.tipEditMode,
                                                    icon = Icons.Rounded.Adjust,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleTipEditMode() },
                                                    testTag = "draw_tip_edit_toggle"
                                                )
                                                if (design.vertexOffsets.isNotEmpty()) {
                                                    FilledTonalButton(
                                                        onClick = { viewModel.resetAllVertexHandles() },
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                        modifier = Modifier
                                                            .height(34.dp)
                                                            .testTag("draw_reset_tips_button")
                                                    ) {
                                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text("Reset Tips", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                    }
                                                }
                                                DrawFilterChip(
                                                    label = if (drawState.mirrorEnabled) "Mirror On" else "Mirror Off",
                                                    selected = drawState.mirrorEnabled,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleMirrorEnabled() },
                                                    testTag = "draw_mirror_toggle"
                                                )
                                                DrawFilterChip(
                                                    label = "Axis: ${drawState.axisMode.label}",
                                                    selected = drawState.mirrorEnabled,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.cycleAxisMode() },
                                                    testTag = "draw_axis_cycle"
                                                )
                                                DrawFilterChip(
                                                    label = "1-Stroke",
                                                    selected = isSingleStrokeSikku,
                                                    icon = Icons.Rounded.AutoAwesome,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.applySingleStrokeSikku() },
                                                    testTag = "draw_single_stroke_button"
                                                )
                                                FilledTonalButton(
                                                    onClick = { viewModel.applyAllOpenPureWeave() },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("draw_pure_weave")
                                                ) {
                                                    Text("#1 Weave", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                                FilledTonalButton(
                                                    onClick = { viewModel.applyRandomGates() },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("draw_random_gates")
                                                ) {
                                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("Random", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                                DrawFilterChip(
                                                    label = "Dot Edit",
                                                    selected = drawState.onCanvasEditMode,
                                                    icon = Icons.Rounded.AddCircleOutline,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.setOnCanvasEditMode(!drawState.onCanvasEditMode) }
                                                )
                                                FilledTonalButton(
                                                    onClick = { showClearConfirm = true },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("draw_clear_button")
                                                ) {
                                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("Clear", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                            }
                                            Text(
                                                text = "Drag green dots to shape loops · Double-tap a green dot to reset · Swipe between dots to weave",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        1 -> {
                                            // Palette Mode Switcher: New Palette vs Opposite to Theme
                                            val paletteModes = DrawingPaletteMode.entries
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("draw_palette_mode_selector")
                                            ) {
                                                paletteModes.forEachIndexed { idx, mode ->
                                                    val isSelected = settings.drawingPaletteMode == mode
                                                    val segShape = rememberAnimatedSegmentedHorizontalShape(idx, paletteModes.size, isSelected)
                                                    val segBg by animateColorAsState(
                                                        targetValue = if (isSelected) colorScheme.primaryContainer else chipSurfaceColor,
                                                        animationSpec = motionScheme.fastEffectsSpec(),
                                                        label = "draw_palette_mode_bg_$idx"
                                                    )
                                                    val segFg by animateColorAsState(
                                                        targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                                        animationSpec = motionScheme.fastEffectsSpec(),
                                                        label = "draw_palette_mode_fg_$idx"
                                                    )
                                                    Surface(
                                                        color = segBg,
                                                        contentColor = segFg,
                                                        shape = segShape,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 36.dp)
                                                            .m3SpringPress()
                                                            .clip(segShape)
                                                            .clickable { viewModel.setDrawingPaletteMode(mode) }
                                                            .testTag("draw_palette_mode_${mode.name.lowercase()}")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.Center,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = when (mode) {
                                                                    DrawingPaletteMode.STUDIO_PLATTER -> Icons.Rounded.AutoAwesome
                                                                    DrawingPaletteMode.NEW_PALETTE -> Icons.Rounded.Palette
                                                                    DrawingPaletteMode.OPPOSITE_TO_THEME -> Icons.Rounded.Contrast
                                                                },
                                                                contentDescription = null,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                mode.shortLabel,
                                                                style = if (isSelected) MaterialTheme.typography.labelSmallEmphasized else MaterialTheme.typography.labelSmall,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                FilledTonalButton(
                                                    onClick = { viewModel.setShowPaletteSheet(true) },
                                                    shapes = ButtonDefaults.shapes(),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .m3SpringPress()
                                                        .testTag("draw_palette_manager_button")
                                                ) {
                                                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("Platter", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }

                                                when (settings.drawingPaletteMode) {
                                                    DrawingPaletteMode.STUDIO_PLATTER -> {
                                                        StudioKolamPlatters.forEach { platter ->
                                                            val selected = settings.activeKolamPaletteId == platter.id
                                                            DrawFilterChip(
                                                                label = platter.name.substringBefore(" "),
                                                                selected = selected,
                                                                transparentTheme = transparentTheme,
                                                                onClick = { viewModel.selectKolamPlatter(platter.id) }
                                                            )
                                                        }
                                                    }
                                                    DrawingPaletteMode.NEW_PALETTE -> {
                                                        DrawFilterChip(
                                                            label = if (design.colorMode == KolamColorMode.FESTIVAL) "Multi" else "Brush",
                                                            selected = design.colorMode == KolamColorMode.FESTIVAL,
                                                            transparentTheme = transparentTheme,
                                                            onClick = {
                                                                val next = if (design.colorMode == KolamColorMode.FESTIVAL) {
                                                                    KolamColorMode.SINGLE_BRUSH
                                                                } else {
                                                                    KolamColorMode.FESTIVAL
                                                                }
                                                                viewModel.setColorMode(next)
                                                            }
                                                        )
                                                        NewDrawingSwatches.forEach { swatch ->
                                                            val selected = design.colorMode == KolamColorMode.SINGLE_BRUSH &&
                                                                design.brushColorHex.equals(swatch.hex, ignoreCase = true)
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(30.dp)
                                                                    .clip(CircleShape)
                                                                    .background(swatch.color)
                                                                    .border(
                                                                        width = if (selected) 2.5.dp else 1.2.dp,
                                                                        color = if (selected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.55f),
                                                                        shape = CircleShape
                                                                    )
                                                                    .clickable { viewModel.selectNewPaletteSwatch(swatch.hex) }
                                                            )
                                                        }
                                                    }
                                                    DrawingPaletteMode.OPPOSITE_TO_THEME -> {
                                                        val autoColor = settings.brushColorForSurface(colorScheme.surface, design.brushColorHex)
                                                        Surface(
                                                            color = colorScheme.secondaryContainer,
                                                            shape = CircleShape
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(14.dp)
                                                                        .clip(CircleShape)
                                                                        .background(autoColor)
                                                                        .border(1.dp, colorScheme.outline, CircleShape)
                                                                )
                                                                Text(
                                                                    text = "Auto Contrast Active",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = colorScheme.onSecondaryContainer
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                val glowActive = settings.chalkGlow && design.chalkGlow
                                                DrawFilterChip(
                                                    label = if (glowActive) "Glow" else "Glow Off",
                                                    selected = glowActive,
                                                    icon = Icons.Rounded.AutoAwesome,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleChalkGlow() }
                                                )
                                                DrawFilterChip(
                                                    label = if (settings.inkSplatterEffects) "Splatter" else "Splatter Off",
                                                    selected = settings.inkSplatterEffects,
                                                    icon = Icons.Rounded.Grain,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleInkSplatter() },
                                                    testTag = "draw_splatter_toggle"
                                                )
                                                FilledTonalButton(
                                                    onClick = { viewModel.setShowSplatterSheet(true) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("draw_splatter_customize")
                                                ) {
                                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("My Splatter", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Loop ${String.format("%.2f", design.loopRadius)}u",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontFamily = RobotoMonoFontFamily,
                                                    color = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(74.dp)
                                                )
                                                Slider(
                                                    value = design.loopRadius,
                                                    onValueChange = { viewModel.setLoopRadius(it) },
                                                    valueRange = 0.22f..0.52f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = colorScheme.primary,
                                                        activeTrackColor = colorScheme.primary,
                                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(24.dp)
                                                        .testTag("draw_loop_radius_slider")
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Curve ${(design.curvature * 100).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(74.dp)
                                                )
                                                Slider(
                                                    value = design.curvature,
                                                    onValueChange = { viewModel.setCurvature(it) },
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = colorScheme.primary,
                                                        activeTrackColor = colorScheme.primary,
                                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(24.dp)
                                                        .testTag("draw_curvature_slider")
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                val previewBrush = settings.brushColorForSurface(colorScheme.surface, design.brushColorHex)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.width(74.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(16.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size((design.strokeWidth * 1.9f).dp)
                                                                .clip(CircleShape)
                                                                .background(previewBrush)
                                                                .border(0.8.dp, colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                                        )
                                                    }
                                                    Text(
                                                        text = "${design.strokeWidth.roundToInt()}px",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Slider(
                                                    value = design.strokeWidth,
                                                    onValueChange = { viewModel.setStrokeWidth(it) },
                                                    valueRange = 2f..8f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = colorScheme.primary,
                                                        activeTrackColor = colorScheme.primary,
                                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(26.dp)
                                                )
                                            }
                                        }

                                        else -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                DrawFilterChip(
                                                    label = if (settings.inkSplatterEffects) "Splatter On" else "Splatter Off",
                                                    selected = settings.inkSplatterEffects,
                                                    icon = Icons.Rounded.Grain,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleInkSplatter() },
                                                    testTag = "draw_canvas_splatter_toggle"
                                                )
                                                FilledTonalButton(
                                                    onClick = { viewModel.setShowSplatterSheet(true) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .testTag("draw_canvas_splatter_customize")
                                                ) {
                                                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("My Splatter", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                                DrawFilterChip(
                                                    label = "Guides",
                                                    selected = settings.symmetryGuides,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleSymmetryGuides() }
                                                )
                                                DrawFilterChip(
                                                    label = "Grid",
                                                    selected = drawState.gridVisible,
                                                    icon = Icons.Rounded.GridOn,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleGridVisible() }
                                                )
                                                DrawFilterChip(
                                                    label = if (settings.touchMagnifierLoupe) "Loupe On" else "Loupe Off",
                                                    selected = settings.touchMagnifierLoupe,
                                                    icon = Icons.Rounded.Search,
                                                    transparentTheme = transparentTheme,
                                                    onClick = { viewModel.toggleTouchMagnifier() }
                                                )
                                            }

                                            val rotInt = ((design.rotationDegrees.roundToInt() % 360) + 360) % 360
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("draw_compact_rotate_row")
                                            ) {
                                                Surface(
                                                    color = chipSurfaceColor,
                                                    contentColor = colorScheme.onSurface,
                                                    shape = MaterialTheme.shapes.medium,
                                                    border = BorderStroke(0.8.dp, borderStrokeColor),
                                                    modifier = Modifier
                                                        .size(width = 36.dp, height = 32.dp)
                                                        .clip(MaterialTheme.shapes.medium)
                                                        .clickable { viewModel.rotateDesignBy(-45f) }
                                                        .testTag("draw_rotate_ccw")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.RotateLeft,
                                                            contentDescription = "Rotate counter-clockwise 45 degrees",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }

                                                Slider(
                                                    value = design.rotationDegrees,
                                                    onValueChange = { viewModel.setDesignRotation(it) },
                                                    valueRange = 0f..360f,
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = colorScheme.primary,
                                                        activeTrackColor = colorScheme.primary,
                                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(24.dp)
                                                        .testTag("draw_rotate_slider")
                                                )

                                                Surface(
                                                    color = chipSurfaceColor,
                                                    contentColor = colorScheme.onSurface,
                                                    shape = MaterialTheme.shapes.medium,
                                                    border = BorderStroke(0.8.dp, borderStrokeColor),
                                                    modifier = Modifier
                                                        .size(width = 36.dp, height = 32.dp)
                                                        .clip(MaterialTheme.shapes.medium)
                                                        .clickable { viewModel.rotateDesignBy(45f) }
                                                        .testTag("draw_rotate_cw")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.RotateRight,
                                                            contentDescription = "Rotate clockwise 45 degrees",
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }

                                                val rotActive = rotInt != 0
                                                val rotChipBg by animateColorAsState(
                                                    targetValue = if (rotActive) colorScheme.secondaryContainer else chipSurfaceColor,
                                                    animationSpec = motionScheme.fastEffectsSpec(),
                                                    label = "draw_rot_bg"
                                                )
                                                Surface(
                                                    color = rotChipBg,
                                                    contentColor = if (rotActive) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                                    shape = MaterialTheme.shapes.medium,
                                                    border = BorderStroke(
                                                        width = 0.8.dp,
                                                        color = if (rotActive) colorScheme.primary.copy(alpha = 0.55f) else borderStrokeColor
                                                    ),
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .widthIn(min = 46.dp)
                                                        .clip(MaterialTheme.shapes.medium)
                                                        .clickable(enabled = rotActive) { viewModel.setDesignRotation(0f) }
                                                        .testTag("draw_rotate_reset")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 7.dp)
                                                    ) {
                                                        Text(
                                                            text = "${rotInt}°",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = RobotoMonoFontFamily,
                                                            fontWeight = if (rotActive) FontWeight.Bold else FontWeight.Medium,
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
                }
            }
        }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Reset Weave?", style = MaterialTheme.typography.titleLargeEmphasized, color = colorScheme.onSurface) },
            text = {
                Text(
                    "This resets the weave on the current ${design.formula} lattice back to #1 Pure Weave.",
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = {
                        viewModel.clearDesignToWeave()
                        showClearConfirm = false
                    }
                ) {
                    Text("Reset Weave")
                }
            },
            dismissButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = { showClearConfirm = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSaveDialog) {
        var nameInput by remember(design.name) { mutableStateOf(design.name) }
        var selectedExploreCategory by remember { mutableStateOf(ExploreCategory.KOLAM) }
        val exploreCategories = remember {
            listOf(ExploreCategory.KOLAM, ExploreCategory.GADAPA, ExploreCategory.RANGOLI)
        }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Save Kolam Design", style = MaterialTheme.typography.titleLargeEmphasized, color = colorScheme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Design Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("draw_save_name_input")
                    )
                    val markSummary = if (geometry.markerStrokeMetrics.isNotEmpty()) {
                        " · ${geometry.markerStrokeMetrics.size} Mark"
                    } else ""
                    Text(
                        text = "${design.formula} · ${design.dots.size} Pulli · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markSummary",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )

                    // Save directly into Explore catalog with category choice
                    Surface(
                        color = colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Also add to Explore",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                exploreCategories.forEach { cat ->
                                    val isSelected = selectedExploreCategory == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedExploreCategory = cat },
                                        label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colorScheme.primaryContainer,
                                            selectedLabelColor = colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("draw_save_explore_cat_${cat.name.lowercase()}")
                                    )
                                }
                            }
                            FilledTonalButton(
                                shapes = ButtonDefaults.shapes(),
                                onClick = {
                                    viewModel.saveActiveDesignToExplore(
                                        name = nameInput,
                                        category = selectedExploreCategory
                                    )
                                    showSaveDialog = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("draw_save_to_explore_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Explore,
                                    contentDescription = "Save to Explore",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Save to Explore",
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (design.id != 0L && !design.isPreloaded) {
                        OutlinedButton(
                            shapes = ButtonDefaults.shapes(),
                            onClick = {
                                viewModel.saveActiveDesign(nameInput, saveAsNew = false)
                                showSaveDialog = false
                            },
                            modifier = Modifier.testTag("draw_save_update_btn")
                        ) {
                            Text("Update")
                        }
                    }
                    Button(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            viewModel.saveActiveDesign(nameInput, saveAsNew = true)
                            showSaveDialog = false
                        },
                        modifier = Modifier.testTag("draw_save_new_btn")
                    ) {
                        Text("Save New")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = { showSaveDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DrawZoomChip(
    label: String,
    index: Int,
    count: Int,
    panelColor: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val segShape = segmentedHorizontalShape(index = index, count = count, selected = false)
    Surface(
        color = panelColor,
        shape = segShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .clip(segShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontFamily = RobotoMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DrawFilterChip(
    label: String,
    selected: Boolean,
    icon: ImageVector? = null,
    transparentTheme: Boolean = true,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        },
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = glassChipColor(transparentTheme),
            labelColor = colorScheme.onSurface,
            iconColor = colorScheme.onSurfaceVariant,
            selectedContainerColor = colorScheme.secondaryContainer,
            selectedLabelColor = colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = colorScheme.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = glassBorderColor(transparentTheme),
            selectedBorderColor = colorScheme.primary.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .height(34.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    )
}
