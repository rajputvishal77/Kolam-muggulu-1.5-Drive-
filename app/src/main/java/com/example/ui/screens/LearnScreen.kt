package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppSettings
import com.example.data.HomeStartTab
import com.example.engine.BoxPlayEngine
import com.example.engine.FloorAlignmentMode
import com.example.engine.StepDivisionMode
import com.example.ui.KolamViewModel
import com.example.ui.LearnDotCountMode
import com.example.ui.TracePracticeUiState
import com.example.ui.components.ExploreKolamSection
import com.example.ui.components.ExpressiveActionMenuItem
import com.example.ui.components.ExpressiveCheckableMenuItem
import com.example.ui.components.ExpressiveMenuGroupHeader
import com.example.ui.components.KolamStageCanvas
import com.example.ui.components.computeColumnDotCounts
import com.example.ui.components.computeRowDotCounts
import com.example.ui.theme.EmeraldAligned
import com.example.ui.theme.M3IconBadge
import com.example.ui.theme.M3Motion
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.glassBorderColor
import com.example.ui.theme.glassChipColor
import com.example.ui.theme.glassPanelColor
import com.example.ui.theme.m3SpringBounds
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedHorizontalShape
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LearnScreen(
    viewModel: KolamViewModel,
    topBarInsetPadding: PaddingValues = PaddingValues(0.dp),
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val geometry by viewModel.geometry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val learnState by viewModel.learnState.collectAsStateWithLifecycle()
    val tracePracticeState by viewModel.tracePracticeState.collectAsStateWithLifecycle()
    val showExplore by viewModel.homeExploreSelected.collectAsStateWithLifecycle()
    val openedPracticeFromExplore by viewModel.openedPracticeFromExplore.collectAsStateWithLifecycle()
    val exploreEntries by viewModel.exploreEntries.collectAsStateWithLifecycle()
    val exploreLoading by viewModel.exploreLoading.collectAsStateWithLifecycle()
    val exploreImporting by viewModel.exploreImporting.collectAsStateWithLifecycle()

    LaunchedEffect(showExplore) {
        if (showExplore) {
            if (learnState.hideUi) viewModel.setLearnHideUi(false)
            if (tracePracticeState.enabled) viewModel.setTracePracticeEnabled(false)
            viewModel.loadExploreCatalogIfNeeded()
        }
    }

    LaunchedEffect(design.id) {
        if (tracePracticeState.enabled) {
            viewModel.restartTracePractice()
        }
    }

    BackHandler(enabled = !showExplore && tracePracticeState.enabled) {
        viewModel.setTracePracticeEnabled(false)
    }

    BackHandler(enabled = !showExplore && !tracePracticeState.enabled && learnState.hideUi) {
        viewModel.setLearnHideUi(false)
    }

    BackHandler(
        enabled = !showExplore && !tracePracticeState.enabled && !learnState.hideUi &&
            (openedPracticeFromExplore || (settings.homeQuickToggleEnabled && settings.homeStartTab == HomeStartTab.EXPLORE))
    ) {
        viewModel.setHomeExploreSelected(true)
    }

    BackHandler(enabled = showExplore && settings.homeQuickToggleEnabled && settings.homeStartTab == HomeStartTab.LEARN) {
        viewModel.setHomeExploreSelected(false)
    }

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val transparentTheme = settings.transparentThemeEnabled
    val panelSurfaceColor = glassPanelColor(transparentTheme, solidAlpha = 0.96f)
    val chipSurfaceColor = glassChipColor(transparentTheme)
    val borderStrokeColor = glassBorderColor(transparentTheme)

    val effectiveProgress = if (learnState.isHoldingFullPreview) 1f else learnState.progress
    val totalParts = viewModel.totalStepParts()
    val currentPart = (learnState.progress * totalParts).roundToInt().coerceIn(0, totalParts)

    val showHudCard = settings.topPatternInfo || settings.geometricAnalysis
    val rowDotCounts = remember(design.dots) { computeRowDotCounts(design.dots) }
    val colDotCounts = remember(design.dots) { computeColumnDotCounts(design.dots) }
    val isDotCounterVisible = learnState.dotCountMode != LearnDotCountMode.OFF && !learnState.hideUi && !tracePracticeState.enabled

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
    ) {
        // Subtle Stitch studio radial dot-grid backdrop (kolam-grid-bg)
        val gridDotTint = colorScheme.onSurface.copy(alpha = 0.07f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 24.dp.toPx()
            val dotRadius = 1.dp.toPx()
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
        val density = LocalDensity.current
        val isNarrowWidth = maxWidth < 380.dp || density.fontScale > 1.15f
        var measuredTopOverlayPx by remember { mutableIntStateOf(0) }
        var measuredBottomOverlayPx by remember { mutableIntStateOf(0) }
        val hasContextualPills = !showExplore && !learnState.hideUi && !tracePracticeState.enabled &&
            (isDotCounterVisible || settings.boxPlayEnabled || learnState.isHoldingFullPreview)

        val fallbackTopClearance = if (learnState.hideUi) {
            if (isCompactHeight) 12.dp else 20.dp
        } else {
            topBarInsetPadding.calculateTopPadding() +
                (if (isCompactHeight) 48.dp else 54.dp) +
                (if (hasContextualPills) 38.dp else 0.dp)
        }
        val fallbackBottomClearance = if (isCompactHeight) {
            bottomNavInsetPadding.calculateBottomPadding() + 66.dp
        } else {
            bottomNavInsetPadding.calculateBottomPadding() +
                (if (settings.compactStepBar) 52.dp else 0.dp) + 84.dp
        }
        val targetTopClearance = if (learnState.hideUi) {
            if (isCompactHeight) 12.dp else 20.dp
        } else if (measuredTopOverlayPx > 0) {
            with(density) { measuredTopOverlayPx.toDp() } + 4.dp
        } else {
            fallbackTopClearance
        }
        val targetBottomClearance = if (measuredBottomOverlayPx > 0) {
            with(density) { measuredBottomOverlayPx.toDp() } + 4.dp
        } else {
            fallbackBottomClearance
        }
        val topSafeClearance by animateDpAsState(
            targetValue = targetTopClearance,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_top_safe_clearance"
        )
        val bottomSafeClearance by animateDpAsState(
            targetValue = targetBottomClearance,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_bottom_safe_clearance"
        )
        val exploreTopPaddingDp = if (measuredTopOverlayPx > 0) {
            with(density) { measuredTopOverlayPx.toDp() } + 4.dp
        } else {
            topBarInsetPadding.calculateTopPadding() + (if (isCompactHeight) 56.dp else 68.dp)
        }

        AnimatedContent(
            targetState = showExplore,
            transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
            label = "learn_practice_explore_transition",
            modifier = Modifier.fillMaxSize()
        ) { isExplore ->
            if (isExplore) {
                ExploreKolamSection(
                    entries = exploreEntries,
                    isLoading = exploreLoading,
                    isImporting = exploreImporting,
                    settings = settings,
                    topPadding = PaddingValues(top = exploreTopPaddingDp),
                    bottomPadding = bottomNavInsetPadding,
                    onSelectEntry = { entry ->
                        viewModel.openExploreInPractice(entry)
                    },
                    onOpenInDraw = { entry, tracePath ->
                        viewModel.openExploreInDraw(entry, traceFramePath = tracePath ?: entry.localImagePath)
                    },
                    onPlaceInAr = { entry, framePath, viewMode, geometryType, reliefDepth ->
                        viewModel.placeExploreInAr(
                            entry = entry,
                            framePathOverride = framePath,
                            viewModeOverride = viewMode,
                            geometryTypeOverride = geometryType,
                            reliefDepthOverride = reliefDepth
                        )
                    },
                    onImportFromUri = { uri, sourceType, title, category, skipAutoWatermark, onFinished ->
                        viewModel.importExploreDesign(
                            uri = uri,
                            sourceType = sourceType,
                            title = title,
                            category = category,
                            skipAutoWatermark = skipAutoWatermark,
                            onFinished = onFinished
                        )
                    },
                    onImportBatchFromUris = { uris, sourceType, albumPrefix, category, onFinished ->
                        viewModel.importExploreBatch(
                            uris = uris,
                            sourceType = sourceType,
                            albumTitlePrefix = albumPrefix,
                            category = category,
                            onFinished = onFinished
                        )
                    },
                    onSave3dArea = { title, viewMode, category, croppedBitmap, geometryType, reliefDepth, onFinished ->
                        viewModel.saveExplore3dArea(
                            title = title,
                            viewMode = viewMode,
                            category = category,
                            croppedBitmap = croppedBitmap,
                            geometryType = geometryType,
                            reliefDepth = reliefDepth,
                            onFinished = onFinished
                        )
                    },
                    onSavePure3dModel = { title, category, isolatedBitmap, rawBitmap, meshData, isolationMode, depthScale, onFinished ->
                        viewModel.saveExplorePure3dModel(
                            title = title,
                            category = category,
                            isolatedBitmap = isolatedBitmap,
                            rawBitmap = rawBitmap,
                            meshData = meshData,
                            isolationMode = isolationMode,
                            depthScale = depthScale,
                            onFinished = onFinished
                        )
                    },
                    onUpdateExplorePhoto = { entry, editedBitmap, onFinished ->
                        viewModel.updateExplorePhotoBitmap(
                            entry = entry,
                            editedBitmap = editedBitmap,
                            onFinished = onFinished
                        )
                    },
                    onDeleteUpload = { entry ->
                        viewModel.deleteExploreUpload(entry)
                    },
                    onShowMessage = { msg ->
                        viewModel.emitMessage(msg)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                KolamStageCanvas(
                    design = design,
                    geometry = geometry,
                    settings = settings,
                    zoom = learnState.zoom,
                    panX = learnState.panX,
                    panY = learnState.panY,
                    isLearnMode = true,
                    playbackProgress = effectiveProgress,
                    boxPlayEnabled = settings.boxPlayEnabled && !learnState.isHoldingFullPreview && !tracePracticeState.enabled,
                    boxCenterX = learnState.boxCenterX,
                    boxCenterY = learnState.boxCenterY,
                    boxHalfSizeGrid = learnState.boxHalfSizeGrid,
                    boxOutsideOpacity = settings.boxOutsideOpacity,
                    boxLocked = learnState.boxLocked,
                    onMoveBox = { dx, dy -> viewModel.moveBoxBy(dx, dy) },
                    onResizeBox = { delta -> viewModel.resizeBoxBy(delta) },
                    onLongPressPreview = { holding -> viewModel.setHoldingFullPreview(holding) },
                    onStageTap = { if (!tracePracticeState.enabled) viewModel.togglePlayPause() },
                    showGridLines = true,
                    showSymmetryGuides = false,
                    onTransformGesture = { z, dx, dy, fx, fy, maxPx, maxPy ->
                        viewModel.updateLearnTransform(z, dx, dy, fx, fy, maxPx, maxPy)
                    },
                    onDoubleTapResetZoom = { viewModel.adjustLearnZoom(1f, reset = true) },
                    tracePracticeState = tracePracticeState,
                    onTracePoint = { wx, wy -> viewModel.appendTracePracticePoint(wx, wy) },
                    onTraceStrokeEnd = { viewModel.finishTracePracticeStroke() },
                    ghostGuideEnabled = learnState.ghostGuideEnabled && !learnState.isHoldingFullPreview && !tracePracticeState.enabled,
                    highlightActiveStep = learnState.highlightActiveStep && !learnState.isHoldingFullPreview && !tracePracticeState.enabled,
                    totalStepParts = totalParts,
                    dotCountMode = learnState.dotCountMode,
                    highlightedDotAxisIsRow = learnState.highlightedDotAxisIsRow,
                    highlightedDotLineKey = learnState.highlightedDotLineKey,
                    topSafePadding = topSafeClearance,
                    bottomSafePadding = bottomSafeClearance,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Bar: Compact Single-Row M3 Expressive Grouped Menus (Mode/Info + Tools + Zoom)
        AnimatedVisibility(
            visible = showExplore || !learnState.hideUi,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
            exit = M3Motion.panelExit(motionScheme, Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
        var modeMenuExpanded by remember { mutableStateOf(false) }
        var toolsMenuExpanded by remember { mutableStateOf(false) }
        var dotsMenuExpanded by remember { mutableStateOf(false) }
        var boxMenuExpanded by remember { mutableStateOf(false) }

        val modeChevronRotation by animateFloatAsState(
            targetValue = if (modeMenuExpanded) 180f else 0f,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_mode_chevron_rot"
        )
        val toolsChevronRotation by animateFloatAsState(
            targetValue = if (toolsMenuExpanded) 180f else 0f,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_tools_chevron_rot"
        )
        val dotsChevronRotation by animateFloatAsState(
            targetValue = if (dotsMenuExpanded) 180f else 0f,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_dots_chevron_rot"
        )
        val boxChevronRotation by animateFloatAsState(
            targetValue = if (boxMenuExpanded) 180f else 0f,
            animationSpec = motionScheme.fastSpatialSpec(),
            label = "learn_box_chevron_rot"
        )

        val spdLabel = when {
            learnState.speed < 0.75f -> "0.5x"
            learnState.speed < 1.5f -> "1x"
            else -> "2x"
        }
        val activeToolsCount = (if (tracePracticeState.enabled) 1 else 0) +
            (if (learnState.dotCountMode != LearnDotCountMode.OFF) 1 else 0) +
            (if (settings.boxPlayEnabled) 1 else 0) +
            (if (learnState.isLooping) 1 else 0) +
            (if (learnState.speed != 1f) 1 else 0)

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { measuredTopOverlayPx = it.height }
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .padding(topBarInsetPadding)
                .padding(horizontal = if (isNarrowWidth) 8.dp else 10.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // YELLOW ZONE OPTIMIZED: M3 Expressive SplitButton + Grouped Menu (Explore/Learn + Pattern Stats)
                Box(modifier = Modifier.testTag("home_quick_toggle_row")) {
                    val splitColors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer
                    )
                    SplitButtonLayout(
                        leadingButton = {
                            SplitButtonDefaults.LeadingButton(
                                onClick = {
                                    if (settings.homeQuickToggleEnabled) {
                                        viewModel.setHomeExploreSelected(!showExplore)
                                    } else {
                                        modeMenuExpanded = true
                                    }
                                },
                                colors = splitColors,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag(if (showExplore) "learn_mode_explore_tab" else "learn_mode_practice_tab")
                            ) {
                                Icon(
                                    imageVector = if (showExplore) Icons.Rounded.Explore else Icons.Rounded.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (showExplore) "Explore" else "Learn",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1
                                )
                            }
                        },
                        trailingButton = {
                            SplitButtonDefaults.TrailingButton(
                                checked = modeMenuExpanded,
                                onCheckedChange = { modeMenuExpanded = it },
                                colors = splitColors,
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("learn_mode_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Mode and pattern info menu",
                                    modifier = Modifier
                                        .size(SplitButtonDefaults.TrailingIconSize)
                                        .graphicsLayer { rotationZ = modeChevronRotation }
                                )
                            }
                        }
                    )

                    DropdownMenuPopup(
                        expanded = modeMenuExpanded,
                        onDismissRequest = { modeMenuExpanded = false }
                    ) {
                        val hasStatsGroup = !showExplore && showHudCard
                        val groupCount = (if (settings.homeQuickToggleEnabled) 1 else 0) + (if (hasStatsGroup) 1 else 0)
                        var gIdx = 0

                        if (settings.homeQuickToggleEnabled) {
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = gIdx++, count = groupCount.coerceAtLeast(1)),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Navigation")
                                ExpressiveCheckableMenuItem(
                                    checked = !showExplore,
                                    onCheckedChange = {
                                        modeMenuExpanded = false
                                        viewModel.setHomeExploreSelected(false)
                                    },
                                    title = "Learn Practice",
                                    supportingText = "Step-by-step Kolam player",
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.School,
                                    modifier = Modifier.testTag("learn_menu_switch_practice")
                                )
                                ExpressiveCheckableMenuItem(
                                    checked = showExplore,
                                    onCheckedChange = {
                                        modeMenuExpanded = false
                                        viewModel.setHomeExploreSelected(true)
                                    },
                                    title = "Explore Gallery",
                                    supportingText = "Browse community patterns",
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Explore,
                                    modifier = Modifier.testTag("learn_menu_switch_explore")
                                )
                            }
                        }

                        if (hasStatsGroup) {
                            if (gIdx > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                            val markPart = if (geometry.markerStrokeMetrics.isNotEmpty()) {
                                " · Mark ${geometry.markerStrokeMetrics.size}"
                            } else ""
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = gIdx, count = groupCount.coerceAtLeast(1)),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Pattern Details")
                                ExpressiveActionMenuItem(
                                    title = design.name,
                                    supportingText = "${design.formula} · ${design.dots.size} Pulli · Part $currentPart/$totalParts",
                                    extraLine = if (settings.geometricAnalysis) {
                                        "Len ${"%.1f".format(geometry.combinedDrawLength)} · Loops ${geometry.loopCount}$markPart · Area ${"%.1f".format(geometry.totalArea)}"
                                    } else null,
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Info,
                                    onClick = { modeMenuExpanded = false }
                                )
                                ExpressiveActionMenuItem(
                                    title = "Pattern Settings",
                                    supportingText = "Grid, theme & playback options",
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Settings,
                                    onClick = {
                                        modeMenuExpanded = false
                                        viewModel.setShowSettingsSheet(true)
                                    }
                                )
                            }
                        }
                    }
                }

                // RED ZONE OPTIMIZED: Single M3 Expressive Grouped Tools Menu (Practice, Dot Counts, Playback)
                if (!showExplore) {
                    Box(modifier = Modifier.testTag("learn_tools_menu_anchor")) {
                        val hasActiveTool = activeToolsCount > 0
                        Surface(
                            color = if (hasActiveTool) colorScheme.secondaryContainer else panelSurfaceColor,
                            contentColor = if (hasActiveTool) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (hasActiveTool) colorScheme.primary.copy(alpha = 0.45f) else borderStrokeColor
                            ),
                            tonalElevation = if (transparentTheme) 0.dp else 2.dp,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .m3SpringPress()
                                .clip(CircleShape)
                                .clickable { toolsMenuExpanded = true }
                                .testTag("learn_tools_menu_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Learn tools menu",
                                    tint = if (hasActiveTool) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Tools",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1
                                )
                                if (activeToolsCount > 0) {
                                    Surface(
                                        color = colorScheme.primary,
                                        contentColor = colorScheme.onPrimary,
                                        shape = CircleShape,
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "$activeToolsCount",
                                                style = MaterialTheme.typography.labelSmallEmphasized,
                                                fontFamily = RobotoMonoFontFamily,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { rotationZ = toolsChevronRotation }
                                )
                            }
                        }

                        DropdownMenuPopup(
                            expanded = toolsMenuExpanded,
                            onDismissRequest = { toolsMenuExpanded = false }
                        ) {
                            // Group 0: Practice & Focus Modes (Checkable segmented pills!)
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 0, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Practice")
                                val practiceCount = if (tracePracticeState.enabled) {
                                    1
                                } else {
                                    3 + (if (settings.tapHoldFullPreview) 1 else 0)
                                }
                                var pIdx = 0
                                ExpressiveCheckableMenuItem(
                                    checked = tracePracticeState.enabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.setTracePracticeEnabled(enabled)
                                    },
                                    title = "Trace Practice",
                                    supportingText = "Guided finger trace mode",
                                    index = pIdx++,
                                    count = practiceCount,
                                    leadingIcon = Icons.Rounded.Gesture,
                                    modifier = Modifier.testTag("learn_trace_practice_toggle")
                                )
                                if (!tracePracticeState.enabled) {
                                    ExpressiveCheckableMenuItem(
                                        checked = settings.boxPlayEnabled,
                                        onCheckedChange = { viewModel.toggleBoxPlayQuick() },
                                        title = "Box Play Focus",
                                        supportingText = "Isolate strokes inside box",
                                        index = pIdx++,
                                        count = practiceCount,
                                        leadingIcon = Icons.Rounded.CropFree,
                                        modifier = Modifier.testTag("learn_box_play_toggle")
                                    )
                                    if (settings.tapHoldFullPreview) {
                                        ExpressiveCheckableMenuItem(
                                            checked = learnState.isHoldingFullPreview,
                                            onCheckedChange = { viewModel.setHoldingFullPreview(it) },
                                            title = "Full Design Preview",
                                            supportingText = "Reveal complete weave",
                                            index = pIdx++,
                                            count = practiceCount,
                                            leadingIcon = Icons.Rounded.Visibility,
                                            modifier = Modifier.testTag("learn_hold_full_design_button")
                                        )
                                    }
                                    ExpressiveActionMenuItem(
                                        title = "Hide UI",
                                        supportingText = "Distraction-free focus view",
                                        index = pIdx,
                                        count = practiceCount,
                                        leadingIcon = Icons.Rounded.VisibilityOff,
                                        onClick = {
                                            toolsMenuExpanded = false
                                            viewModel.toggleLearnHideUi()
                                        },
                                        modifier = Modifier.testTag("learn_hide_ui_chip")
                                    )
                                }
                            }

                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                            // Group 1: Count Dots Modes (Checkable segmented pills!)
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 1, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Dot Counts")
                                val dotModes = listOf(
                                    Triple(LearnDotCountMode.OFF, "Off", "Hide row & column badges"),
                                    Triple(LearnDotCountMode.ROWS, "Rows (${rowDotCounts.size}R)", "Show dots per row"),
                                    Triple(LearnDotCountMode.COLUMNS, "Columns (${colDotCounts.size}C)", "Show dots per column"),
                                    Triple(LearnDotCountMode.BOTH, "Both (R + C)", "${design.dots.size} Pulli total")
                                )
                                dotModes.forEachIndexed { idx, (mode, title, subtitle) ->
                                    ExpressiveCheckableMenuItem(
                                        checked = learnState.dotCountMode == mode,
                                        onCheckedChange = { viewModel.setLearnDotCountMode(mode) },
                                        title = title,
                                        supportingText = subtitle,
                                        index = idx,
                                        count = dotModes.size,
                                        leadingIcon = Icons.Rounded.Grid3x3,
                                        modifier = Modifier.testTag("learn_dot_count_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }

                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                            // Group 2: Playback & Canvas Transforms
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 2, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Playback")
                                ExpressiveCheckableMenuItem(
                                    checked = learnState.isLooping,
                                    onCheckedChange = { viewModel.toggleLearnLoop() },
                                    title = "Loop Playback",
                                    supportingText = "Repeat animation continuously",
                                    index = 0,
                                    count = 3,
                                    leadingIcon = Icons.Rounded.Repeat,
                                    modifier = Modifier.testTag("learn_loop_toggle")
                                )
                                ExpressiveActionMenuItem(
                                    title = "Playback Speed · $spdLabel",
                                    supportingText = "Tap to cycle speed",
                                    index = 1,
                                    count = 3,
                                    leadingIcon = Icons.Rounded.Speed,
                                    onClick = { viewModel.cycleLearnSpeed() },
                                    modifier = Modifier.testTag("learn_speed_button")
                                )
                                ExpressiveActionMenuItem(
                                    title = "Rotate 45°",
                                    supportingText = "Turn Kolam orientation",
                                    index = 2,
                                    count = 3,
                                    leadingIcon = Icons.AutoMirrored.Rounded.RotateRight,
                                    onClick = { viewModel.rotateDesignBy(45f) },
                                    modifier = Modifier.testTag("learn_rotate_45_button")
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                if (!showExplore) {
                    if (isNarrowWidth) {
                        var zoomMenuExpanded by remember { mutableStateOf(false) }
                        val zoomChevronRotation by animateFloatAsState(
                            targetValue = if (zoomMenuExpanded) 180f else 0f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                            label = "learn_zoom_chevron_rot"
                        )
                        Box {
                            Surface(
                                color = panelSurfaceColor,
                                contentColor = colorScheme.onSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, borderStrokeColor),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .clickable { zoomMenuExpanded = true }
                                    .testTag("learn_zoom_reset")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${(learnState.zoom * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Zoom controls",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer { rotationZ = zoomChevronRotation }
                                    )
                                }
                            }
                            DropdownMenuPopup(
                                expanded = zoomMenuExpanded,
                                onDismissRequest = { zoomMenuExpanded = false }
                            ) {
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 1),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Zoom")
                                    ExpressiveActionMenuItem(
                                        title = "Zoom In",
                                        supportingText = "Magnify Kolam (+18%)",
                                        index = 0,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.Add,
                                        onClick = { viewModel.adjustLearnZoom(1.18f) },
                                        modifier = Modifier.testTag("learn_zoom_in")
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Reset Zoom (100%)",
                                        supportingText = "Fit Kolam to screen",
                                        index = 1,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.RestartAlt,
                                        onClick = {
                                            zoomMenuExpanded = false
                                            viewModel.adjustLearnZoom(1f, reset = true)
                                        }
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Zoom Out",
                                        supportingText = "Shrink view (−15%)",
                                        index = 2,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.Remove,
                                        onClick = { viewModel.adjustLearnZoom(0.85f) },
                                        modifier = Modifier.testTag("learn_zoom_out")
                                    )
                                }
                            }
                        }
                    } else {
                        // Stitch unified single CircleShape zoom pill (− | 100% | +)
                        Surface(
                            color = colorScheme.surfaceContainer,
                            contentColor = colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            modifier = Modifier.heightIn(min = 38.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.adjustLearnZoom(0.85f) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("learn_zoom_out")
                                ) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.adjustLearnZoom(1f, reset = true) }
                                        .padding(horizontal = 4.dp)
                                        .testTag("learn_zoom_reset")
                                ) {
                                    Text(
                                        text = "${(learnState.zoom * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.adjustLearnZoom(1.18f) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("learn_zoom_in")
                                ) {
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Contextual Compact Active-Tool Pills (ONLY shown when Dot Counts, Box Play, or Full Preview is active)
            if (hasContextualPills) {
                val activeSpotlightLabel = remember(
                    learnState.highlightedDotAxisIsRow,
                    learnState.highlightedDotLineKey,
                    rowDotCounts,
                    colDotCounts
                ) {
                    val key = learnState.highlightedDotLineKey ?: return@remember null
                    if (learnState.highlightedDotAxisIsRow) {
                        rowDotCounts.firstOrNull { it.lineKey == key }?.let { "R${it.index}: ${it.dots.size}" }
                    } else {
                        colDotCounts.firstOrNull { it.lineKey == key }?.let { "C${it.index}: ${it.dots.size}" }
                    }
                }
                val boxStrokeCount = remember(
                    settings.boxPlayEnabled,
                    geometry,
                    learnState.boxCenterX,
                    learnState.boxCenterY,
                    learnState.boxHalfSizeGrid,
                    design.rotationDegrees
                ) {
                    if (!settings.boxPlayEnabled) 0 else BoxPlayEngine.buildBoxPlayPlan(
                        geometry = geometry,
                        boxCenterX = learnState.boxCenterX,
                        boxCenterY = learnState.boxCenterY,
                        boxHalfSizeGrid = learnState.boxHalfSizeGrid,
                        rotationDegrees = design.rotationDegrees
                    ).runs.size
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    // Contextual Dot Counts Grouped Menu Pill (replaces full-width Red Dot Count Bar)
                    if (isDotCounterVisible && design.dots.isNotEmpty()) {
                        Box(modifier = Modifier.testTag("learn_dot_count_bar")) {
                            Surface(
                                color = colorScheme.tertiaryContainer,
                                contentColor = colorScheme.onTertiaryContainer,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { dotsMenuExpanded = true }
                                    .testTag("learn_dot_count_toggle")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Grid3x3,
                                        contentDescription = "Inspect row and column dot counts",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = activeSpotlightLabel ?: "${learnState.dotCountMode.shortLabel} · ${design.dots.size}•",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer { rotationZ = dotsChevronRotation }
                                    )
                                }
                            }

                            DropdownMenuPopup(
                                expanded = dotsMenuExpanded,
                                onDismissRequest = { dotsMenuExpanded = false }
                            ) {
                                // Group 0: Axis Mode Switcher (GroupedMenuSample style)
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Dot Axis")
                                    val axisModes = listOf(
                                        LearnDotCountMode.ROWS to "Rows (${rowDotCounts.size}R)",
                                        LearnDotCountMode.COLUMNS to "Columns (${colDotCounts.size}C)",
                                        LearnDotCountMode.BOTH to "Both (${rowDotCounts.size}R × ${colDotCounts.size}C)"
                                    )
                                    axisModes.forEachIndexed { idx, (mode, label) ->
                                        ExpressiveCheckableMenuItem(
                                            checked = learnState.dotCountMode == mode,
                                            onCheckedChange = { viewModel.setLearnDotCountMode(mode) },
                                            title = label,
                                            index = idx,
                                            count = axisModes.size + 1,
                                            leadingIcon = Icons.Rounded.Grid3x3
                                        )
                                    }
                                    ExpressiveActionMenuItem(
                                        title = "Hide Dot Counts",
                                        index = axisModes.size,
                                        count = axisModes.size + 1,
                                        leadingIcon = Icons.Rounded.Close,
                                        isDestructive = true,
                                        onClick = {
                                            dotsMenuExpanded = false
                                            viewModel.setLearnDotCountMode(LearnDotCountMode.OFF)
                                        },
                                        modifier = Modifier.testTag("learn_dot_count_close")
                                    )
                                }

                                Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                // Group 1: Spotlight Individual Row / Column (1..N numbered dots)
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Spotlight Line")
                                    val spotKey = learnState.highlightedDotLineKey
                                    val showRowsList = learnState.dotCountMode == LearnDotCountMode.ROWS || learnState.dotCountMode == LearnDotCountMode.BOTH
                                    val showColsList = learnState.dotCountMode == LearnDotCountMode.COLUMNS || learnState.dotCountMode == LearnDotCountMode.BOTH
                                    val totalLineItems = (if (spotKey != null) 1 else 0) +
                                        (if (showRowsList) rowDotCounts.size else 0) +
                                        (if (showColsList) colDotCounts.size else 0)
                                    var lineIdx = 0

                                    if (spotKey != null) {
                                        ExpressiveActionMenuItem(
                                            title = "Clear Spotlight",
                                            supportingText = "Show all lines normally",
                                            index = lineIdx++,
                                            count = totalLineItems.coerceAtLeast(1),
                                            leadingIcon = Icons.Rounded.Close,
                                            onClick = {
                                                viewModel.toggleHighlightedDotLine(
                                                    isRow = learnState.highlightedDotAxisIsRow,
                                                    lineKey = spotKey
                                                )
                                            }
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        if (showRowsList) {
                                            rowDotCounts.forEach { row ->
                                                val isSpot = learnState.highlightedDotAxisIsRow && learnState.highlightedDotLineKey == row.lineKey
                                                ExpressiveCheckableMenuItem(
                                                    checked = isSpot,
                                                    onCheckedChange = {
                                                        viewModel.toggleHighlightedDotLine(isRow = true, lineKey = row.lineKey)
                                                    },
                                                    title = "Row ${row.index}  ·  ${row.dots.size} dot${if (row.dots.size == 1) "" else "s"}",
                                                    titleFontFamily = RobotoMonoFontFamily,
                                                    index = lineIdx++,
                                                    count = totalLineItems.coerceAtLeast(1),
                                                    modifier = Modifier.testTag("learn_row_count_chip_${row.index}")
                                                )
                                            }
                                        }
                                        if (showColsList) {
                                            colDotCounts.forEach { col ->
                                                val isSpot = !learnState.highlightedDotAxisIsRow && learnState.highlightedDotLineKey == col.lineKey
                                                ExpressiveCheckableMenuItem(
                                                    checked = isSpot,
                                                    onCheckedChange = {
                                                        viewModel.toggleHighlightedDotLine(isRow = false, lineKey = col.lineKey)
                                                    },
                                                    title = "Col ${col.index}  ·  ${col.dots.size} dot${if (col.dots.size == 1) "" else "s"}",
                                                    titleFontFamily = RobotoMonoFontFamily,
                                                    index = lineIdx++,
                                                    count = totalLineItems.coerceAtLeast(1),
                                                    modifier = Modifier.testTag("learn_col_count_chip_${col.index}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // GREEN ZONE OPTIMIZED: Box Focus Grouped Menu Pill (replaces 104dp bottom Box Focus Card!)
                    if (settings.boxPlayEnabled) {
                        Box(modifier = Modifier.testTag("learn_box_menu_anchor")) {
                            Surface(
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { boxMenuExpanded = true }
                                    .testTag("learn_box_menu_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (learnState.boxLocked) Icons.Rounded.Lock else Icons.Rounded.CropFree,
                                        contentDescription = "Box Focus options",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (boxStrokeCount > 0) "Box · $boxStrokeCount" else "Box Focus",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer { rotationZ = boxChevronRotation }
                                    )
                                }
                            }

                            DropdownMenuPopup(
                                expanded = boxMenuExpanded,
                                onDismissRequest = { boxMenuExpanded = false }
                            ) {
                                // Group 0: Box Actions (Replay, Center, Lock)
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Box Controls")
                                    ExpressiveCheckableMenuItem(
                                        checked = learnState.boxLocked,
                                        onCheckedChange = { viewModel.toggleBoxLocked() },
                                        title = "Lock Position",
                                        supportingText = if (learnState.boxLocked) "Box frame is locked" else "Prevent accidental drag",
                                        index = 0,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.LockOpen,
                                        checkedLeadingIcon = Icons.Rounded.Lock
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Replay Box Strokes",
                                        supportingText = "Animate active region",
                                        index = 1,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.Replay,
                                        onClick = {
                                            boxMenuExpanded = false
                                            viewModel.replayBoxPlay()
                                        },
                                        modifier = Modifier.testTag("learn_box_replay_button")
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Center Box",
                                        supportingText = "Align box to Kolam center",
                                        index = 2,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.CropFree,
                                        onClick = {
                                            boxMenuExpanded = false
                                            viewModel.centerBoxOnDesign()
                                        },
                                        modifier = Modifier.testTag("learn_box_center_button")
                                    )
                                }

                                Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                // Group 1: Outside Dimming Slider + Turn Off
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Outside Dim")
                                    Column(
                                        modifier = Modifier
                                            .widthIn(min = 216.dp)
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "Outside Opacity · ${(settings.boxOutsideOpacity * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                        Slider(
                                            value = settings.boxOutsideOpacity,
                                            onValueChange = { v ->
                                                viewModel.updateSettings { it.copy(boxOutsideOpacity = v.coerceIn(0f, 0.5f)) }
                                            },
                                            valueRange = 0f..0.5f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = colorScheme.primary,
                                                activeTrackColor = colorScheme.primary,
                                                inactiveTrackColor = colorScheme.surfaceContainerHighest
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                        )
                                    }
                                    ExpressiveActionMenuItem(
                                        title = "Turn Off Box Focus",
                                        index = 0,
                                        count = 1,
                                        leadingIcon = Icons.Rounded.Close,
                                        isDestructive = true,
                                        onClick = {
                                            boxMenuExpanded = false
                                            viewModel.toggleBoxPlayQuick()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (learnState.isHoldingFullPreview) {
                        Surface(
                            color = colorScheme.primaryContainer,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setHoldingFullPreview(false) }
                                .testTag("learn_hold_preview_badge")
                        ) {
                            Text(
                                text = "Full Preview · Tap to exit",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
        }

        // Bottom Controls (Step Scrubber + Media Playback Bar — Box Focus moved to M3 Expressive Grouped Menu)
        AnimatedVisibility(
            visible = !showExplore,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
            exit = M3Motion.panelExit(motionScheme, Alignment.Bottom),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { measuredBottomOverlayPx = it.height }
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(bottomNavInsetPadding)
                    .padding(
                        horizontal = 12.dp,
                        vertical = if (isCompactHeight) 4.dp else if (learnState.hideUi) 8.dp else 5.dp
                    )
            ) {
                if (tracePracticeState.enabled) {
                    GuidedTracePracticeBottomCard(
                        state = tracePracticeState,
                        panelSurfaceColor = panelSurfaceColor,
                        chipSurfaceColor = chipSurfaceColor,
                        borderStrokeColor = borderStrokeColor,
                        transparentTheme = transparentTheme,
                        onResetStep = { viewModel.resetCurrentTraceStep() },
                        onHint = { viewModel.triggerTraceHintPulse() },
                        onSkipStep = { viewModel.skipCurrentTraceStep() },
                        onRestartAll = { viewModel.restartTracePractice() },
                        onShareVideo = { viewModel.setShowVideoSheet(true) },
                        onExitTrace = { viewModel.setTracePracticeEnabled(false) }
                    )
                } else {
                if (isCompactHeight) {
                    // Unified single-row landscape playback pill (combines Media Dock + Step Scrubber into ~52.dp height)
                    val favScale by animateFloatAsState(
                        targetValue = if (design.isFavorite) 1.12f else 1.0f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "learn_fav_scale_compact"
                    )
                    Surface(
                        color = panelSurfaceColor,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, borderStrokeColor),
                        tonalElevation = if (transparentTheme) 0.dp else 4.dp,
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .then(if (settings.compactStepBar) Modifier.fillMaxWidth() else Modifier)
                            .m3SpringBounds()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            FilledTonalIconToggleButton(
                                checked = learnState.hideUi,
                                onCheckedChange = { viewModel.setLearnHideUi(it) },
                                shapes = IconButtonDefaults.toggleableShapes(),
                                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurfaceVariant,
                                    checkedContainerColor = colorScheme.primaryContainer,
                                    checkedContentColor = colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("learn_hide_ui_button")
                            ) {
                                Icon(
                                    imageVector = if (learnState.hideUi) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (learnState.hideUi) "Show all Learn UI" else "Hide all UI except step-by-step playback",
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.stepBackward() },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("learn_prev_step_button")
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous step", modifier = Modifier.size(20.dp))
                            }

                            FloatingActionButton(
                                onClick = { viewModel.togglePlayPause() },
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .size(44.dp)
                                    .m3SpringPress()
                                    .testTag("learn_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (learnState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (learnState.isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.stepForward() },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("learn_next_step_button")
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next step", modifier = Modifier.size(20.dp))
                            }

                            if (settings.compactStepBar) {
                                Surface(
                                    color = chipSurfaceColor,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, borderStrokeColor),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.resetProgressToZero() }
                                        .testTag("learn_reset_zero")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("0", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurface)
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.stepBackward() },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("learn_step_minus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Remove,
                                        contentDescription = "Previous part",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Slider(
                                    value = learnState.progress,
                                    onValueChange = { viewModel.scrubToProgress(it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorScheme.primary,
                                        activeTrackColor = colorScheme.primary,
                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .testTag("learn_scrubber")
                                )

                                IconButton(
                                    onClick = { viewModel.stepForward() },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("learn_step_plus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Next part",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                val modeBadge = when (settings.stepDivisionMode) {
                                    StepDivisionMode.DIVIDE_EACH_STROKE -> "÷${settings.stepDivideEachCount}"
                                    StepDivisionMode.DIVIDE_FULL_DESIGN -> "${settings.stepDivideFullCount}P"
                                }
                                Surface(
                                    color = colorScheme.secondaryContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { viewModel.setShowSettingsSheet(true) }
                                ) {
                                    Text(
                                        text = modeBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            FilledTonalIconToggleButton(
                                checked = design.isFavorite,
                                onCheckedChange = { viewModel.toggleActiveFavorite() },
                                shapes = IconButtonDefaults.toggleableShapes(),
                                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurfaceVariant,
                                    checkedContainerColor = colorScheme.secondaryContainer,
                                    checkedContentColor = colorScheme.primary
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("learn_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite pattern",
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            scaleX = favScale
                                            scaleY = favScale
                                        }
                                )
                            }
                        }
                    }
                } else {
                    if (settings.compactStepBar) {
                        var stepMenuExpanded by remember { mutableStateOf(false) }
                        val currentStepDisplay = (learnState.progress * totalParts)
                            .roundToInt()
                            .coerceIn(0, totalParts)

                        Surface(
                            color = panelSurfaceColor,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            tonalElevation = if (transparentTheme) 0.dp else 3.dp,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                // Clear Step X/N Pill (tap resets cleanly to Step 0)
                                Surface(
                                    color = if (currentStepDisplay > 0) colorScheme.primaryContainer.copy(alpha = 0.72f) else chipSurfaceColor,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, borderStrokeColor),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(CircleShape)
                                        .clickable { viewModel.resetProgressToZero() }
                                        .testTag("learn_reset_zero")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 9.dp)
                                    ) {
                                        Text(
                                            text = "$currentStepDisplay/$totalParts",
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            fontFamily = RobotoMonoFontFamily,
                                            color = if (currentStepDisplay > 0) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { viewModel.stepBackward() },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("learn_step_minus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Remove,
                                        contentDescription = "Previous step",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Slider(
                                    value = learnState.progress,
                                    onValueChange = { viewModel.scrubToProgress(it) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorScheme.primary,
                                        activeTrackColor = colorScheme.primary,
                                        inactiveTrackColor = colorScheme.surfaceContainerHighest
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .testTag("learn_scrubber")
                                )

                                IconButton(
                                    onClick = { viewModel.stepForward() },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("learn_step_plus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Next step",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                // One-tap Replay Current Step button
                                IconButton(
                                    onClick = { viewModel.replayCurrentStep() },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("learn_replay_step_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Replay,
                                        contentDescription = "Replay current step",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                // Inline M3 Expressive Grouped Step Options Menu (no need to leave Learn for Settings!)
                                val modeBadge = when (settings.stepDivisionMode) {
                                    StepDivisionMode.DIVIDE_EACH_STROKE -> "÷${settings.stepDivideEachCount}"
                                    StepDivisionMode.DIVIDE_FULL_DESIGN -> "${settings.stepDivideFullCount}P"
                                }
                                Box(modifier = Modifier.testTag("learn_step_options_anchor")) {
                                    Surface(
                                        color = if (stepMenuExpanded || settings.autoStopAtPart) {
                                            colorScheme.primaryContainer
                                        } else {
                                            colorScheme.secondaryContainer
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.30f)),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .clip(CircleShape)
                                            .clickable { stepMenuExpanded = !stepMenuExpanded }
                                            .testTag("learn_step_division_badge")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.padding(horizontal = 9.dp)
                                        ) {
                                            Text(
                                                text = modeBadge,
                                                style = MaterialTheme.typography.labelSmallEmphasized,
                                                fontFamily = RobotoMonoFontFamily,
                                                color = if (stepMenuExpanded || settings.autoStopAtPart) {
                                                    colorScheme.onPrimaryContainer
                                                } else {
                                                    colorScheme.onSecondaryContainer
                                                },
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    DropdownMenuPopup(
                                        expanded = stepMenuExpanded,
                                        onDismissRequest = { stepMenuExpanded = false }
                                    ) {
                                        // Group 0: Step Guidance Toggles
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                            containerColor = MenuDefaults.groupStandardContainerColor
                                        ) {
                                            ExpressiveMenuGroupHeader("Step Guidance")
                                            ExpressiveCheckableMenuItem(
                                                checked = settings.autoStopAtPart,
                                                onCheckedChange = { checked ->
                                                    viewModel.updateSettings { it.copy(autoStopAtPart = checked) }
                                                },
                                                title = "Auto-Pause Each Step",
                                                supportingText = "Stop automatically at every step",
                                                index = 0,
                                                count = 3,
                                                leadingIcon = Icons.Rounded.Pause,
                                                modifier = Modifier.testTag("learn_step_auto_pause_toggle")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = learnState.ghostGuideEnabled,
                                                onCheckedChange = { viewModel.toggleGhostGuide() },
                                                title = "Ghost Blueprint",
                                                supportingText = "Show faint upcoming path ahead",
                                                index = 1,
                                                count = 3,
                                                leadingIcon = Icons.Rounded.Visibility,
                                                modifier = Modifier.testTag("learn_step_ghost_toggle")
                                            )
                                            ExpressiveCheckableMenuItem(
                                                checked = learnState.highlightActiveStep,
                                                onCheckedChange = { viewModel.toggleHighlightActiveStep() },
                                                title = "Active Step Spotlight",
                                                supportingText = "Highlight only current step curve",
                                                index = 2,
                                                count = 3,
                                                leadingIcon = Icons.Rounded.AutoAwesome,
                                                modifier = Modifier.testTag("learn_step_spotlight_toggle")
                                            )
                                        }

                                        Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                        // Group 1: Quick Step Division Presets
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                            containerColor = MenuDefaults.groupStandardContainerColor
                                        ) {
                                            ExpressiveMenuGroupHeader("Step Size")
                                            val quickDivisions = listOf(
                                                Triple("Stroke ÷1", StepDivisionMode.DIVIDE_EACH_STROKE, 1),
                                                Triple("Stroke ÷2", StepDivisionMode.DIVIDE_EACH_STROKE, 2),
                                                Triple("Stroke ÷4", StepDivisionMode.DIVIDE_EACH_STROKE, 4),
                                                Triple("Full 8 Parts", StepDivisionMode.DIVIDE_FULL_DESIGN, 8),
                                                Triple("Full 12 Parts", StepDivisionMode.DIVIDE_FULL_DESIGN, 12)
                                            )
                                            quickDivisions.forEachIndexed { idx, (label, mode, countVal) ->
                                                val isSelected = settings.stepDivisionMode == mode &&
                                                    if (mode == StepDivisionMode.DIVIDE_EACH_STROKE) {
                                                        settings.stepDivideEachCount == countVal
                                                    } else {
                                                        settings.stepDivideFullCount == countVal
                                                    }
                                                ExpressiveCheckableMenuItem(
                                                    checked = isSelected,
                                                    onCheckedChange = {
                                                        viewModel.updateSettings {
                                                            if (mode == StepDivisionMode.DIVIDE_EACH_STROKE) {
                                                                it.copy(stepDivisionMode = mode, stepDivideEachCount = countVal)
                                                            } else {
                                                                it.copy(stepDivisionMode = mode, stepDivideFullCount = countVal)
                                                            }
                                                        }
                                                    },
                                                    title = label,
                                                    supportingText = if (mode == StepDivisionMode.DIVIDE_EACH_STROKE) "Split each loop" else "Split whole design",
                                                    index = idx,
                                                    count = quickDivisions.size,
                                                    leadingIcon = Icons.Rounded.Tune,
                                                    modifier = Modifier.testTag("learn_step_div_${mode.name.lowercase()}_$countVal")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Stitch Full-Width Floating Playback Pill Bar (aligned with scrubber & bottom nav dock)
                    Surface(
                        color = panelSurfaceColor,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, borderStrokeColor),
                        tonalElevation = if (transparentTheme) 0.dp else 4.dp,
                        shadowElevation = if (transparentTheme) 2.dp else 6.dp,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .m3SpringBounds()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            FilledTonalIconToggleButton(
                                checked = learnState.hideUi,
                                onCheckedChange = { viewModel.setLearnHideUi(it) },
                                shapes = IconButtonDefaults.toggleableShapes(),
                                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurfaceVariant,
                                    checkedContainerColor = colorScheme.primaryContainer,
                                    checkedContentColor = colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("learn_hide_ui_button")
                            ) {
                                Icon(
                                    imageVector = if (learnState.hideUi) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (learnState.hideUi) "Show all Learn UI" else "Hide all UI except step-by-step playback",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.stepBackward() },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("learn_prev_step_button")
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous step", modifier = Modifier.size(22.dp))
                            }

                            FloatingActionButton(
                                onClick = { viewModel.togglePlayPause() },
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .size(56.dp)
                                    .m3SpringPress()
                                    .testTag("learn_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (learnState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (learnState.isPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.stepForward() },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = chipSurfaceColor,
                                    contentColor = colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("learn_next_step_button")
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next step", modifier = Modifier.size(22.dp))
                            }

                            val favScale by animateFloatAsState(
                                targetValue = if (design.isFavorite) 1.12f else 1.0f,
                                animationSpec = motionScheme.fastSpatialSpec(),
                                label = "learn_fav_scale"
                            )
                            val favBg by animateColorAsState(
                                targetValue = if (design.isFavorite) colorScheme.secondaryContainer else chipSurfaceColor,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "learn_fav_bg"
                            )
                            val favFg by animateColorAsState(
                                targetValue = if (design.isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "learn_fav_fg"
                            )
                            Surface(
                                onClick = { viewModel.toggleActiveFavorite() },
                                color = favBg,
                                contentColor = favFg,
                                shape = RoundedCornerShape(16.dp),
                                border = if (design.isFavorite) {
                                    BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f))
                                } else null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("learn_favorite_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite pattern",
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = favScale
                                                scaleY = favScale
                                            }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GuidedTracePracticeBottomCard(
    state: TracePracticeUiState,
    panelSurfaceColor: Color,
    chipSurfaceColor: Color,
    borderStrokeColor: Color,
    transparentTheme: Boolean,
    onResetStep: () -> Unit,
    onHint: () -> Unit,
    onSkipStep: () -> Unit,
    onRestartAll: () -> Unit,
    onShareVideo: () -> Unit,
    onExitTrace: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val totalSteps = state.segments.size.coerceAtLeast(1)
    val currentStep = (state.currentSegmentIndex + 1).coerceIn(1, totalSteps)

    Surface(
        color = panelSurfaceColor,
        contentColor = colorScheme.onSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, borderStrokeColor),
        tonalElevation = if (transparentTheme) 0.dp else 4.dp,
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .m3SpringBounds()
            .testTag("learn_trace_practice_hud")
    ) {
        if (state.isCompleted) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3IconBadge(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Trace practice complete",
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.masteryTier.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "${state.overallScorePercent}% average precision · All $totalSteps strokes mastered",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = EmeraldAligned.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${state.overallScorePercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = RobotoMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldAligned,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = onRestartAll,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("learn_trace_again_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Trace Again", maxLines = 1)
                    }
                    Button(
                        onClick = onShareVideo,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("learn_trace_share_video_button")
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Video", maxLines = 1)
                    }
                }
            }
        } else {
            val accColor = if (state.isCurrentlyOnPath) EmeraldAligned else StatusCaution
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    M3IconBadge(
                        icon = Icons.Rounded.Gesture,
                        contentDescription = "Guided trace",
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Stroke $currentStep of $totalSteps",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = if (state.userTrail.isEmpty()) {
                                "Start at the pulsing beacon and trace the dashed loop"
                            } else if (state.isCurrentlyOnPath) {
                                "Steady hand · ${(state.liveCoverage * 100f).roundToInt()}% traced"
                            } else {
                                "Drift detected · Guide back onto the dashed path"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = accColor.copy(alpha = 0.16f),
                        shape = CircleShape,
                        modifier = Modifier.testTag("learn_trace_accuracy_badge")
                    ) {
                        Text(
                            text = "${state.liveAccuracyPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = RobotoMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = accColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                LinearWavyProgressIndicator(
                    progress = { state.liveCoverage.coerceIn(0f, 1f) },
                    color = accColor,
                    trackColor = colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .testTag("learn_trace_coverage_progress")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onResetStep,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("learn_trace_reset_step_button")
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = "Reset stroke", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Reset", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onHint,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("learn_trace_hint_button")
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = "Pulse start hint", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Hint", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onSkipStep,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("learn_trace_skip_step_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Skip stroke", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Skip", maxLines = 1)
                    }
                    FilledTonalIconButton(
                        onClick = onExitTrace,
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = chipSurfaceColor,
                            contentColor = colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("learn_trace_exit_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Exit trace practice", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallPillAction(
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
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

data class FloorScaleMetrics(
    val placeWidth: Float,
    val placeHeight: Float,
    val artWidth: Float,
    val artHeight: Float,
    val cols: Int,
    val rows: Int,
    val artSpanSquaresX: Float,
    val artSpanSquaresY: Float,
    val fitsCourtyard: Boolean,
    val unitSuffix: String,
    val cellLabel: String
)

fun formatFloorMeasure(value: Float): String {
    val roundedInt = kotlin.math.round(value)
    return if (kotlin.math.abs(value - roundedInt) < 0.05f) {
        roundedInt.toInt().toString()
    } else {
        "%.1f".format(value)
    }
}

fun computeFloorScaleMetrics(
    design: com.example.engine.KolamDesign,
    geometry: com.example.engine.KolamGeometry,
    settings: AppSettings
): FloorScaleMetrics {
    val unit = settings.floorScaleUnit
    val cols = settings.floorWidthSquares.coerceIn(3, 30)
    val rows = settings.floorHeightSquares.coerceIn(3, 30)
    val placeW = cols * unit.unitMultiplier
    val placeH = rows * unit.unitMultiplier

    val rawSpanX = max(1f, geometry.maxX - geometry.minX)
    val rawSpanY = max(1f, geometry.maxY - geometry.minY)
    val rad = design.rotationDegrees * kotlin.math.PI.toFloat() / 180f
    val absCos = kotlin.math.abs(kotlin.math.cos(rad))
    val absSin = kotlin.math.abs(kotlin.math.sin(rad))
    val rotSpanX = max(1f, rawSpanX * absCos + rawSpanY * absSin)
    val rotSpanY = max(1f, rawSpanX * absSin + rawSpanY * absCos)

    val kolamW: Float
    val kolamH: Float
    val artSquaresX: Float
    val artSquaresY: Float
    val fits: Boolean

    if (settings.floorAlignmentMode == FloorAlignmentMode.SQUARE_EQUALS_DOT_STEP) {
        artSquaresX = rotSpanX
        artSquaresY = rotSpanY
        kolamW = rotSpanX * unit.unitMultiplier
        kolamH = rotSpanY * unit.unitMultiplier
        fits = rotSpanX <= cols + 0.05f && rotSpanY <= rows + 0.05f
    } else {
        val scaleToFit = minOf(cols / rotSpanX, rows / rotSpanY)
        artSquaresX = rotSpanX * scaleToFit
        artSquaresY = rotSpanY * scaleToFit
        kolamW = artSquaresX * unit.unitMultiplier
        kolamH = artSquaresY * unit.unitMultiplier
        fits = true
    }

    return FloorScaleMetrics(
        placeWidth = placeW,
        placeHeight = placeH,
        artWidth = kolamW,
        artHeight = kolamH,
        cols = cols,
        rows = rows,
        artSpanSquaresX = artSquaresX,
        artSpanSquaresY = artSquaresY,
        fitsCourtyard = fits,
        unitSuffix = unit.suffix,
        cellLabel = unit.label
    )
}

fun computeFloorBadge(
    design: com.example.engine.KolamDesign,
    geometry: com.example.engine.KolamGeometry,
    settings: AppSettings
): String {
    val m = computeFloorScaleMetrics(design, geometry, settings)
    val pW = formatFloorMeasure(m.placeWidth)
    val pH = formatFloorMeasure(m.placeHeight)
    val aW = formatFloorMeasure(m.artWidth)
    val aH = formatFloorMeasure(m.artHeight)
    return "Place ${pW}×${pH}${m.unitSuffix} · Art ${aW}×${aH}${m.unitSuffix}"
}
