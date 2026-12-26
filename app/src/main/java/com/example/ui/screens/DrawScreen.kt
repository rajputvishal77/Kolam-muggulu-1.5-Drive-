package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.example.engine.MarkerBrushStyle
import com.example.engine.MarkerTipPreset
import com.example.engine.PrastaramEngine
import com.example.ui.AppDestination
import com.example.ui.DotEditTool
import com.example.ui.KolamViewModel
import com.example.ui.components.ExpressiveActionMenuItem
import com.example.ui.components.ExpressiveCheckableMenuItem
import com.example.ui.components.ExpressiveMenuGroupHeader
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
    val sikkuHistory by viewModel.sikkuHistory.collectAsStateWithLifecycle()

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
    var showSikkuHistory by remember { mutableStateOf(true) }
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
        // Subtle Stitch studio radial dot-grid backdrop (kolam-grid-bg)
        val gridDotTint = colorScheme.onSurface.copy(alpha = 0.08f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 22.dp.toPx()
            val dotRadius = 1.1.dp.toPx()
            var y = stepPx * 0.5f
            while (y < size.height) {
                var x = stepPx * 0.5f
                while (x < size.width) {
                    drawCircle(color = gridDotTint, radius = dotRadius, center = Offset(x, y))
                    x += stepPx
                }
                y += stepPx
            }
        }
        val isCompactHeight = maxHeight < 500.dp
        val compactPanelMaxHeight = (maxHeight * 0.36f).coerceAtLeast(100.dp)
        val density = LocalDensity.current
        val isNarrowWidth = maxWidth < 360.dp || density.fontScale > 1.15f
        var measuredTopOverlayPx by remember { mutableIntStateOf(0) }
        var measuredBottomOverlayPx by remember { mutableIntStateOf(0) }
        val fallbackTopClearance = topBarInsetPadding.calculateTopPadding() + (if (isCompactHeight) 52.dp else 56.dp)
        val fallbackBottomClearance = bottomNavInsetPadding.calculateBottomPadding() + (if (isCompactHeight) 64.dp else 72.dp)
        val targetTopClearance = if (drawState.focusMode) {
            12.dp
        } else {
            (if (measuredTopOverlayPx > 0) with(density) { measuredTopOverlayPx.toDp() } else fallbackTopClearance) + 4.dp
        }
        val targetBottomClearance = if (drawState.focusMode) {
            12.dp
        } else {
            (if (measuredBottomOverlayPx > 0) with(density) { measuredBottomOverlayPx.toDp() } else fallbackBottomClearance) + 4.dp
        }
        val topSafeClearance by animateDpAsState(
            targetValue = targetTopClearance,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "draw_top_safe_clearance"
        )
        val bottomSafeClearance by animateDpAsState(
            targetValue = targetBottomClearance,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "draw_bottom_safe_clearance"
        )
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
            activeMarkerBrushStyle = drawState.markerBrushStyle,
            activeMarkerOpacity = drawState.markerOpacity,
            markerStabilizerEnabled = drawState.markerStabilizerEnabled,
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
            onDiagCrossTap = { center -> viewModel.cycleDiagCrossAt(center) },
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
                    .onSizeChanged { size ->
                        measuredTopOverlayPx = size.height
                    }
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(topBarInsetPadding)
                    .padding(horizontal = if (isNarrowWidth) 10.dp else 14.dp, vertical = if (isCompactHeight) 4.dp else 8.dp)
            ) {
            // Single sleek top row: Weave | Marker | Pan switcher + M3 Expressive Grouped Zoom/Info Menu
            var viewMenuExpanded by remember { mutableStateOf(false) }
            val viewChevronRotation by animateFloatAsState(
                targetValue = if (viewMenuExpanded) 180f else 0f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "draw_view_menu_chevron"
            )
            val hasPulledTips = design.vertexOffsets.isNotEmpty()
            val tipSuffix = if (hasPulledTips) {
                " · ${design.vertexOffsets.size} Tip${if (design.vertexOffsets.size == 1) "" else "s"}"
            } else {
                " · R ${String.format("%.2f", design.loopRadius)}u"
            }
            val markSuffix = if (geometry.markerStrokeMetrics.isNotEmpty()) {
                " · ${geometry.markerStrokeMetrics.size} Mark"
            } else ""
            val patternSummary = if (isSingleStrokeSikku) {
                "${design.formula} · 1-Stroke$markSuffix$tipSuffix"
            } else {
                "${design.formula} · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}$markSuffix$tipSuffix"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = panelSurfaceColor,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, borderStrokeColor),
                    tonalElevation = if (transparentTheme) 0.dp else 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("draw_tool_switcher")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp)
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
                                    containerColor = Color.Transparent,
                                    contentColor = colorScheme.onSurfaceVariant,
                                    checkedContainerColor = colorScheme.secondaryContainer,
                                    checkedContentColor = colorScheme.onSecondaryContainer
                                ),
                                contentPadding = PaddingValues(horizontal = if (isNarrowWidth) 4.dp else 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 36.dp)
                                    .m3SpringPress()
                                    .testTag(tag)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "${tool.label} tool",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(if (isNarrowWidth) 3.dp else 4.dp))
                                Text(
                                    text = tool.label,
                                    style = if (checked) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Compact Zoom + Pattern Info + Focus M3 Expressive Grouped Menu
                Box(modifier = Modifier.testTag("draw_view_menu_anchor")) {
                    Surface(
                        color = panelSurfaceColor,
                        contentColor = if (isSingleStrokeSikku) alignedEmerald else colorScheme.onSurface,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSingleStrokeSikku) alignedEmerald.copy(alpha = 0.6f) else borderStrokeColor
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .clickable { viewMenuExpanded = true }
                            .testTag("draw_zoom_reset")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = if (isNarrowWidth) 8.dp else 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${(drawState.zoom * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = RobotoMonoFontFamily,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "View, zoom, and pattern options",
                                modifier = Modifier
                                    .size(15.dp)
                                    .graphicsLayer { rotationZ = viewChevronRotation }
                            )
                        }
                    }

                    DropdownMenuPopup(
                        expanded = viewMenuExpanded,
                        onDismissRequest = { viewMenuExpanded = false }
                    ) {
                        // Group 0: Zoom Controls
                        DropdownMenuGroup(
                            shapes = MenuDefaults.groupShape(index = 0, count = 2),
                            containerColor = MenuDefaults.groupStandardContainerColor
                        ) {
                            ExpressiveMenuGroupHeader("Zoom")
                            ExpressiveActionMenuItem(
                                title = "Zoom In",
                                supportingText = "Magnify canvas (+22%)",
                                index = 0,
                                count = 3,
                                leadingIcon = Icons.Rounded.AddCircleOutline,
                                onClick = { viewModel.adjustDrawZoom(1.22f) },
                                modifier = Modifier.testTag("draw_zoom_in")
                            )
                            ExpressiveActionMenuItem(
                                title = "Reset Zoom",
                                supportingText = "Fit Kolam to 100%",
                                index = 1,
                                count = 3,
                                leadingIcon = Icons.Rounded.Refresh,
                                onClick = {
                                    viewMenuExpanded = false
                                    viewModel.adjustDrawZoom(1f, reset = true)
                                }
                            )
                            ExpressiveActionMenuItem(
                                title = "Zoom Out",
                                supportingText = "Shrink view (−18%)",
                                index = 2,
                                count = 3,
                                leadingIcon = Icons.Rounded.RemoveCircleOutline,
                                onClick = { viewModel.adjustDrawZoom(0.82f) },
                                modifier = Modifier.testTag("draw_zoom_out")
                            )
                        }

                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                        // Group 1: Pattern Info, Theme & Focus
                        DropdownMenuGroup(
                            shapes = MenuDefaults.groupShape(index = 1, count = 2),
                            containerColor = MenuDefaults.groupStandardContainerColor
                        ) {
                            ExpressiveMenuGroupHeader("Studio & Canvas")
                            ExpressiveActionMenuItem(
                                title = "Edit Dot Grid (${design.dots.size} Pulli)",
                                supportingText = patternSummary,
                                index = 0,
                                count = 4,
                                leadingIcon = Icons.Rounded.GridOn,
                                onClick = {
                                    viewMenuExpanded = false
                                    viewModel.setShowDotsSheet(true)
                                },
                                modifier = Modifier.testTag("draw_top_pattern_info")
                            )
                            ExpressiveActionMenuItem(
                                title = "Full-Screen Focus",
                                supportingText = "Hide panels while drawing",
                                index = 1,
                                count = 4,
                                leadingIcon = Icons.Rounded.Fullscreen,
                                onClick = {
                                    viewMenuExpanded = false
                                    viewModel.toggleFocusMode()
                                },
                                modifier = Modifier.testTag("draw_focus_toggle")
                            )
                            ExpressiveActionMenuItem(
                                title = "Theme & Platter",
                                supportingText = "Colors, glass & background",
                                index = 2,
                                count = 4,
                                leadingIcon = Icons.Rounded.Contrast,
                                onClick = {
                                    viewMenuExpanded = false
                                    viewModel.setShowLookAndFeelSheet(true)
                                }
                            )
                            ExpressiveActionMenuItem(
                                title = "Studio Settings",
                                supportingText = "Grid, brush & app options",
                                index = 3,
                                count = 4,
                                leadingIcon = Icons.Rounded.Settings,
                                onClick = {
                                    viewMenuExpanded = false
                                    viewModel.setShowSettingsSheet(true)
                                }
                            )
                        }
                    }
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
            val showMarkerStatusPill = drawState.activeTool == DrawCanvasTool.MARKER &&
                (drawState.markerEraserActive || design.hideAutoWeave)
            if (visibleAlignedAxis != null || drawState.panMode || showMarkerStatusPill) {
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else if (showMarkerStatusPill) {
                        val isErasing = drawState.markerEraserActive
                        Surface(
                            color = if (isErasing) colorScheme.errorContainer.copy(alpha = 0.94f) else colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, if (isErasing) colorScheme.error.copy(alpha = 0.5f) else borderStrokeColor)
                        ) {
                            Text(
                                text = if (isErasing) "Eraser · Tap or drag strokes" else "Marker · Dots Only",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isErasing) colorScheme.onErrorContainer else colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                .statusBarsPadding()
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
                .onSizeChanged { size ->
                    measuredBottomOverlayPx = size.height
                }
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(bottomNavInsetPadding)
                .imePadding()
                .padding(horizontal = if (isNarrowWidth) 8.dp else 10.dp, vertical = if (isCompactHeight) 4.dp else 6.dp)
        ) {
            var dragAccumulator by remember { mutableFloatStateOf(0f) }
            Surface(
                color = panelSurfaceColor,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, borderStrokeColor),
                tonalElevation = if (transparentTheme) 0.dp else 4.dp,
                shadowElevation = if (transparentTheme) 2.dp else 6.dp,
                modifier = Modifier
                    .widthIn(max = if (isCompactHeight) 740.dp else 640.dp)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = if (isCompactHeight) 10.dp else 12.dp, vertical = if (isCompactHeight) 4.dp else 6.dp)) {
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
                            .padding(vertical = 3.dp)
                            .testTag("draw_sheet_drag_handle")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(3.5.dp)
                                .clip(CircleShape)
                                .background(colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                        )
                    }

                    val dockIconSize = if (isNarrowWidth) 36.dp else 40.dp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrowWidth) 4.dp else 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) {
                        // Primary Quick-Play in Learn (Stitch 16.dp amber squircle) + Undo / Redo on the left
                        Surface(
                            onClick = { viewModel.playActiveDesignInLearn() },
                            color = colorScheme.primary,
                            contentColor = colorScheme.onPrimary,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .size(dockIconSize)
                                .m3SpringPress()
                                .testTag("draw_quick_play_fab")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play current Kolam in Learn mode", modifier = Modifier.size(20.dp))
                            }
                        }

                        Surface(
                            onClick = { viewModel.undo() },
                            enabled = drawState.canUndo,
                            color = colorScheme.surfaceContainer,
                            contentColor = if (drawState.canUndo) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            modifier = Modifier
                                .size(dockIconSize)
                                .m3SpringPress(enabled = drawState.canUndo)
                                .testTag("draw_undo_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                            }
                        }

                        Surface(
                            onClick = { viewModel.redo() },
                            enabled = drawState.canRedo,
                            color = colorScheme.surfaceContainer,
                            contentColor = if (drawState.canRedo) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            modifier = Modifier
                                .size(dockIconSize)
                                .m3SpringPress(enabled = drawState.canRedo)
                                .testTag("draw_redo_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        // M3 Expressive SplitButtonLayout: Save | Grouped Menu (Export, Dot Grid, Focus)
                        var saveMenuExpanded by remember { mutableStateOf(false) }
                        val saveChevronRot by animateFloatAsState(
                            targetValue = if (saveMenuExpanded) 180f else 0f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "draw_save_split_chevron"
                        )
                        val pingalaStr = PrastaramEngine.formatBigIntCompact(geometry.pingalaIndex)
                        Box(modifier = Modifier.testTag("draw_save_split_anchor")) {
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.LeadingButton(
                                        onClick = { showSaveDialog = true },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colorScheme.secondaryContainer,
                                            contentColor = colorScheme.onSecondaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = if (isNarrowWidth) 9.dp else 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = dockIconSize)
                                            .testTag("draw_save_button")
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(if (isNarrowWidth) 4.dp else 5.dp))
                                        Text("Save", style = MaterialTheme.typography.labelMediumEmphasized, maxLines = 1)
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TrailingButton(
                                        checked = saveMenuExpanded,
                                        onCheckedChange = { saveMenuExpanded = it },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colorScheme.secondaryContainer,
                                            contentColor = colorScheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = dockIconSize)
                                            .testTag("draw_save_more_menu")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Export, dots, and canvas actions",
                                            modifier = Modifier
                                                .size(18.dp)
                                                .graphicsLayer { rotationZ = saveChevronRot }
                                        )
                                    }
                                }
                            )

                            DropdownMenuPopup(
                                expanded = saveMenuExpanded,
                                onDismissRequest = { saveMenuExpanded = false }
                            ) {
                                // Group 0: Export & Dot Grid
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Share & Grid")
                                    ExpressiveActionMenuItem(
                                        title = "Export / Share Kolam",
                                        supportingText = "PNG, SVG or animated video",
                                        index = 0,
                                        count = 2,
                                        leadingIcon = Icons.Rounded.Share,
                                        onClick = {
                                            saveMenuExpanded = false
                                            viewModel.setShowShareSheet(true)
                                        },
                                        modifier = Modifier.testTag("draw_export_button")
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Muggula #$pingalaStr",
                                        supportingText = "${design.dots.size} Pulli · Tap to edit dots",
                                        index = 1,
                                        count = 2,
                                        leadingIcon = Icons.Rounded.GridOn,
                                        onClick = {
                                            saveMenuExpanded = false
                                            viewModel.setShowDotsSheet(true)
                                        },
                                        modifier = Modifier.testTag("draw_muggula_badge")
                                    )
                                }

                                Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                // Group 1: Canvas Options
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Canvas Options")
                                    ExpressiveCheckableMenuItem(
                                        checked = drawState.gridVisible,
                                        onCheckedChange = { viewModel.toggleGridVisible() },
                                        title = "Guide Grid",
                                        supportingText = "Show dot alignment lines",
                                        index = 0,
                                        count = 2,
                                        leadingIcon = Icons.Rounded.VisibilityOff,
                                        checkedLeadingIcon = Icons.Rounded.Visibility
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Full-Screen Focus",
                                        supportingText = "Hide panels while drawing",
                                        index = 1,
                                        count = 2,
                                        leadingIcon = Icons.Rounded.Fullscreen,
                                        onClick = {
                                            saveMenuExpanded = false
                                            viewModel.toggleFocusMode()
                                        }
                                    )
                                }
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { viewModel.toggleToolbarExpanded() },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (drawState.toolbarExpanded) colorScheme.primaryContainer else chipSurfaceColor,
                                contentColor = if (drawState.toolbarExpanded) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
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

                    // Upgraded Freehand Ink Marker Studio (Perfect-Freehand tapered ribbons + 1€ stabilizer)
                    AnimatedVisibility(
                        visible = drawState.activeTool == DrawCanvasTool.MARKER && !drawState.toolbarExpanded,
                        enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                        exit = M3Motion.panelExit(motionScheme, Alignment.Bottom)
                    ) {
                        var markerMenuExpanded by remember { mutableStateOf(false) }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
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
                                .padding(top = 6.dp, bottom = 2.dp)
                                .testTag("draw_marker_panel")
                        ) {
                            // Row 1: Direct 1-Tap Brush Style Pills (Ink, Chalk, Nib, Glow, Eraser) + Grouped Assist Menu
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    MarkerBrushStyle.entries.forEach { style ->
                                        val selected = !drawState.markerEraserActive && drawState.markerBrushStyle == style
                                        val styleIcon = when (style) {
                                            MarkerBrushStyle.INK -> Icons.Rounded.Edit
                                            MarkerBrushStyle.CHALK -> Icons.Rounded.Grain
                                            MarkerBrushStyle.CALLIGRAPHY -> Icons.Rounded.Brush
                                            MarkerBrushStyle.HIGHLIGHTER -> Icons.Rounded.AutoAwesome
                                        }
                                        DrawFilterChip(
                                            label = style.shortLabel,
                                            selected = selected,
                                            icon = styleIcon,
                                            transparentTheme = transparentTheme,
                                            onClick = { viewModel.setMarkerBrushStyle(style) },
                                            testTag = "draw_marker_style_${style.name.lowercase()}"
                                        )
                                    }
                                    DrawFilterChip(
                                        label = "Erase",
                                        selected = drawState.markerEraserActive,
                                        icon = Icons.Rounded.AutoFixOff,
                                        transparentTheme = transparentTheme,
                                        onClick = { viewModel.toggleMarkerEraser() },
                                        testTag = "draw_marker_erase_mode"
                                    )
                                }

                                Box(modifier = Modifier.testTag("draw_marker_split_button_anchor")) {
                                    FilledTonalIconButton(
                                        onClick = { markerMenuExpanded = !markerMenuExpanded },
                                        shapes = IconButtonDefaults.shapes(),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = if (markerMenuExpanded) colorScheme.primaryContainer else chipSurfaceColor,
                                            contentColor = if (markerMenuExpanded) colorScheme.onPrimaryContainer else colorScheme.onSurface
                                        ),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("draw_marker_split_trailing")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Open Marker assist options",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    DropdownMenuPopup(
                                        expanded = markerMenuExpanded,
                                        onDismissRequest = { markerMenuExpanded = false }
                                    ) {
                                        // Group 0: Precision Ink Engine & Smart Assist
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                            containerColor = MenuDefaults.groupStandardContainerColor
                                        ) {
                                            ExpressiveMenuGroupHeader("Ink Engine & Assist")
                                            ExpressiveCheckableMenuItem(
                                                checked = drawState.markerStabilizerEnabled,
                                                onCheckedChange = { viewModel.toggleMarkerStabilizer() },
                                                title = "1€ Ink Stabilizer",
                                                supportingText = "Smooths slow-hand wobble",
                                                index = 0,
                                                count = 5,
                                                leadingIcon = Icons.Rounded.AutoFixHigh,
                                                modifier = Modifier.testTag("draw_marker_stabilizer_toggle")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = drawState.smartLoopCloseEnabled,
                                                onCheckedChange = { viewModel.toggleSmartLoopClose() },
                                                title = "Auto-Close Loops",
                                                supportingText = "Snap near start point",
                                                index = 1,
                                                count = 5,
                                                leadingIcon = Icons.Rounded.TripOrigin,
                                                modifier = Modifier.testTag("draw_marker_auto_close")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = drawState.markerMirrorEnabled,
                                                onCheckedChange = { viewModel.toggleMarkerMirrorEnabled() },
                                                title = "Mirror Strokes",
                                                supportingText = "Axis · ${drawState.axisMode.label}",
                                                index = 2,
                                                count = 5,
                                                leadingIcon = Icons.Rounded.Flip,
                                                modifier = Modifier.testTag("draw_marker_mirror_toggle")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = drawState.markerDotClearanceEnabled,
                                                onCheckedChange = { viewModel.toggleMarkerDotClearanceEnabled() },
                                                title = "Weave Around Dots",
                                                supportingText = "Keep ink clear of Pulli",
                                                index = 3,
                                                count = 5,
                                                leadingIcon = Icons.Rounded.Adjust,
                                                modifier = Modifier.testTag("draw_marker_dot_clearance_toggle")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = design.hideAutoWeave,
                                                onCheckedChange = { viewModel.toggleHideAutoWeave() },
                                                title = "Dots Only",
                                                supportingText = "Hide auto-woven lines",
                                                index = 4,
                                                count = 5,
                                                leadingIcon = Icons.Rounded.Visibility,
                                                checkedLeadingIcon = Icons.Rounded.VisibilityOff,
                                                modifier = Modifier.testTag("draw_marker_dots_only")
                                            )
                                        }

                                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                        // Group 1: Stroke History Actions
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                            containerColor = MenuDefaults.groupStandardContainerColor
                                        ) {
                                            ExpressiveMenuGroupHeader("Stroke Actions")
                                            ExpressiveActionMenuItem(
                                                title = "Undo Last Stroke",
                                                supportingText = "Remove latest ink stroke",
                                                index = 0,
                                                count = 2,
                                                enabled = design.resolvedMarkerStrokes.isNotEmpty(),
                                                leadingIcon = Icons.AutoMirrored.Rounded.Undo,
                                                onClick = {
                                                    markerMenuExpanded = false
                                                    viewModel.undoLastMarkerStroke()
                                                },
                                                modifier = Modifier.testTag("draw_marker_undo")
                                            )
                                            ExpressiveActionMenuItem(
                                                title = "Clear All Marker",
                                                supportingText = "Reset all freehand ink",
                                                index = 1,
                                                count = 2,
                                                enabled = design.resolvedMarkerStrokes.isNotEmpty() || design.hideAutoWeave,
                                                leadingIcon = Icons.Rounded.DeleteSweep,
                                                isDestructive = true,
                                                onClick = {
                                                    markerMenuExpanded = false
                                                    viewModel.clearMarkerStrokes()
                                                },
                                                modifier = Modifier.testTag("draw_marker_clear")
                                            )
                                        }
                                    }
                                }
                            }

                            // Row 2: Rich Color Swatches + Quick Opacity Cycle Pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { viewModel.setMarkerColorHex(swatch.hex) }
                                                .testTag("draw_marker_color_${swatch.name.lowercase().replace(" ", "_")}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch.color)
                                                    .border(
                                                        width = if (selected) 2.4.dp else 1.1.dp,
                                                        color = if (selected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "${swatch.name} selected",
                                                        tint = checkTint,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Quick Opacity Cycle Pill (100% -> 75% -> 50%)
                                val opacityPct = (drawState.markerOpacity * 100f).roundToInt()
                                Surface(
                                    onClick = {
                                        val next = when {
                                            drawState.markerOpacity > 0.85f -> 0.72f
                                            drawState.markerOpacity > 0.60f -> 0.48f
                                            else -> 1.0f
                                        }
                                        viewModel.setMarkerOpacity(next)
                                    },
                                    color = chipSurfaceColor,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, borderStrokeColor),
                                    modifier = Modifier.testTag("draw_marker_opacity_pill")
                                ) {
                                    Text(
                                        text = "${opacityPct}%",
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Row 3: Live Brush Size Slider + Active Assist Chips + Quick Undo
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (drawState.markerEraserActive) {
                                    Surface(
                                        color = colorScheme.errorContainer.copy(alpha = 0.75f),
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
                                                .clip(
                                                    if (drawState.markerBrushStyle == MarkerBrushStyle.CALLIGRAPHY) {
                                                        RoundedCornerShape(3.dp)
                                                    } else {
                                                        CircleShape
                                                    }
                                                )
                                                .background(
                                                    parseHexColor(drawState.markerColorHex)
                                                        .copy(alpha = drawState.markerOpacity)
                                                )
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
                                            .size(34.dp)
                                            .m3SpringPress()
                                            .testTag("draw_marker_quick_undo")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                                            contentDescription = "Undo last marker stroke",
                                            modifier = Modifier.size(17.dp)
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
                                                (1..4).forEach { strokeTarget ->
                                                    val isMatchingStroke = geometry.loopCount == strokeTarget && design.dots.size >= 4
                                                    DrawFilterChip(
                                                        label = "$strokeTarget-Stroke",
                                                        selected = isMatchingStroke,
                                                        icon = if (strokeTarget == 1) Icons.Rounded.AutoAwesome else null,
                                                        transparentTheme = transparentTheme,
                                                        onClick = { viewModel.applyStrokeSikku(strokeTarget) },
                                                        testTag = if (strokeTarget == 1) {
                                                            "draw_single_stroke_button"
                                                        } else {
                                                            "draw_${strokeTarget}_stroke_button"
                                                        }
                                                    )
                                                }
                                                if (sikkuHistory.isNotEmpty()) {
                                                    DrawFilterChip(
                                                        label = "History (${sikkuHistory.size})",
                                                        selected = showSikkuHistory,
                                                        icon = Icons.Rounded.History,
                                                        transparentTheme = transparentTheme,
                                                        onClick = { showSikkuHistory = !showSikkuHistory },
                                                        testTag = "draw_sikku_history_toggle"
                                                    )
                                                }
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
                                            AnimatedVisibility(
                                                visible = sikkuHistory.isNotEmpty() && showSikkuHistory,
                                                enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                                                exit = M3Motion.panelExit(motionScheme, Alignment.Top)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState())
                                                        .testTag("draw_sikku_history_strip")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.History,
                                                        contentDescription = "Previous generated Sikku weaves",
                                                        tint = colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    sikkuHistory.forEach { item ->
                                                        val isCurrent = design.dots == item.dots && design.openGates == item.openGates
                                                        val chipLabel = if (item.formula == design.formula) {
                                                            "${item.loops}-stroke Sikku"
                                                        } else {
                                                            "${item.loops}-stroke Sikku · ${item.formula}"
                                                        }
                                                        DrawFilterChip(
                                                            label = chipLabel,
                                                            selected = isCurrent,
                                                            transparentTheme = transparentTheme,
                                                            onClick = { viewModel.restoreGeneratedSikku(item) },
                                                            testTag = "draw_sikku_history_item_${item.id}"
                                                        )
                                                    }
                                                    TextButton(
                                                        onClick = { viewModel.clearSikkuHistory() },
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                        modifier = Modifier.testTag("draw_sikku_history_clear")
                                                    ) {
                                                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                                                    }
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
