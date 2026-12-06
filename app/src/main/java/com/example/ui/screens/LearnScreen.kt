package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Grid3x3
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
        val isCompactHeight = maxHeight < 500.dp
        val topSafeClearance = if (learnState.hideUi) {
            if (isCompactHeight) 12.dp else 24.dp
        } else if (isCompactHeight) {
            topBarInsetPadding.calculateTopPadding() + (if (isDotCounterVisible) 104.dp else 56.dp)
        } else {
            topBarInsetPadding.calculateTopPadding() +
                (if (showHudCard) 172.dp else 104.dp) +
                (if (isDotCounterVisible) 58.dp else 0.dp)
        }
        val bottomSafeClearance = if (isCompactHeight) {
            bottomNavInsetPadding.calculateBottomPadding() +
                (if (settings.boxPlayEnabled && !learnState.hideUi) 46.dp else 0.dp) + 68.dp
        } else {
            bottomNavInsetPadding.calculateBottomPadding() +
                (if (settings.boxPlayEnabled && !learnState.hideUi) 124.dp else 0.dp) +
                (if (settings.compactStepBar) 60.dp else 0.dp) + 94.dp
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
                    topPadding = PaddingValues(top = topBarInsetPadding.calculateTopPadding() + (if (isCompactHeight) 56.dp else 68.dp)),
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
                    dotCountMode = learnState.dotCountMode,
                    highlightedDotAxisIsRow = learnState.highlightedDotAxisIsRow,
                    highlightedDotLineKey = learnState.highlightedDotLineKey,
                    topSafePadding = topSafeClearance,
                    bottomSafePadding = bottomSafeClearance,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Bar: Home Quick Toggle (Learn | Explore) + Zoom (Hidden in Learn Focus Mode)
        AnimatedVisibility(
            visible = showExplore || !learnState.hideUi,
            enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
            exit = M3Motion.panelExit(motionScheme, Alignment.Top),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                .padding(topBarInsetPadding)
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 4.dp else 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (settings.homeQuickToggleEnabled) {
                    val orderedTabs = remember(settings.homeStartTab) {
                        if (settings.homeStartTab == HomeStartTab.EXPLORE) {
                            listOf(HomeStartTab.EXPLORE, HomeStartTab.LEARN)
                        } else {
                            listOf(HomeStartTab.LEARN, HomeStartTab.EXPLORE)
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .then(
                                if (isCompactHeight && !showExplore) {
                                    Modifier.widthIn(min = 160.dp, max = 210.dp)
                                } else {
                                    Modifier.weight(1f)
                                }
                            )
                            .testTag("home_quick_toggle_row")
                    ) {
                        orderedTabs.forEachIndexed { idx, tab ->
                            val isSelected = (tab == HomeStartTab.EXPLORE) == showExplore
                            val segShape = rememberAnimatedSegmentedHorizontalShape(
                                index = idx,
                                count = orderedTabs.size,
                                selected = isSelected
                            )
                            val segBg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.primaryContainer else panelSurfaceColor,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "home_toggle_bg_$idx"
                            )
                            val segFg by animateColorAsState(
                                targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                animationSpec = motionScheme.fastEffectsSpec(),
                                label = "home_toggle_fg_$idx"
                            )
                            Surface(
                                color = segBg,
                                contentColor = segFg,
                                shape = segShape,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 1.dp,
                                    color = if (isSelected) colorScheme.primary.copy(alpha = 0.6f) else borderStrokeColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isCompactHeight) 36.dp else 44.dp)
                                    .m3SpringPress()
                                    .clip(segShape)
                                    .clickable { viewModel.setHomeExploreSelected(tab == HomeStartTab.EXPLORE) }
                                    .testTag(
                                        if (tab == HomeStartTab.LEARN) "learn_mode_practice_tab" else "learn_mode_explore_tab"
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = if (isCompactHeight) 8.dp else 10.dp, vertical = if (isCompactHeight) 6.dp else 9.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tab == HomeStartTab.LEARN) Icons.Rounded.School else Icons.Rounded.Explore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tab.label,
                                        style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = panelSurfaceColor,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, borderStrokeColor)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = if (isCompactHeight) 6.dp else 9.dp)
                        ) {
                            Icon(
                                imageVector = if (showExplore) Icons.Rounded.Explore else Icons.Rounded.School,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (showExplore) "Explore" else "Learn",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                    if (!isCompactHeight || showExplore) {
                        Spacer(Modifier.weight(1f))
                    }
                }

                // In landscape/compact height, merge playback chips inline into the single top row
                if (!showExplore && isCompactHeight) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = tracePracticeState.enabled,
                            onClick = { viewModel.setTracePracticeEnabled(!tracePracticeState.enabled) },
                            label = { Text(if (tracePracticeState.enabled) "Tracing" else "Trace", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Gesture, contentDescription = "Toggle guided trace practice", modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = panelSurfaceColor,
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = colorScheme.primary
                            ),
                            modifier = Modifier.height(34.dp).testTag("learn_trace_practice_toggle")
                        )
                        if (!tracePracticeState.enabled) {
                            FilterChip(
                                selected = learnState.dotCountMode != LearnDotCountMode.OFF,
                                onClick = { viewModel.cycleLearnDotCountMode() },
                                label = {
                                    Text(
                                        text = if (learnState.dotCountMode == LearnDotCountMode.OFF) {
                                            "Dots"
                                        } else {
                                            learnState.dotCountMode.shortLabel
                                        },
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Grid3x3,
                                        contentDescription = "Count dots by row or column",
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = panelSurfaceColor,
                                    selectedContainerColor = colorScheme.tertiaryContainer,
                                    selectedLabelColor = colorScheme.onTertiaryContainer,
                                    selectedLeadingIconColor = colorScheme.tertiary
                                ),
                                modifier = Modifier.height(34.dp).testTag("learn_dot_count_toggle")
                            )
                            FilterChip(
                                selected = settings.boxPlayEnabled,
                                onClick = { viewModel.toggleBoxPlayQuick() },
                                label = { Text(if (settings.boxPlayEnabled) "Box On" else "Box", maxLines = 1) },
                                leadingIcon = { Icon(Icons.Rounded.CropFree, contentDescription = "Toggle Box Play focus", modifier = Modifier.size(15.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = panelSurfaceColor,
                                    selectedContainerColor = colorScheme.secondaryContainer,
                                    selectedLabelColor = colorScheme.onSecondaryContainer,
                                    selectedLeadingIconColor = colorScheme.primary
                                ),
                                modifier = Modifier.height(34.dp).testTag("learn_box_play_toggle")
                            )
                        val spdLabel = when {
                            learnState.speed < 0.75f -> "0.5x"
                            learnState.speed < 1.5f -> "1x"
                            else -> "2x"
                        }
                        FilterChip(
                            selected = learnState.speed != 1f,
                            onClick = { viewModel.cycleLearnSpeed() },
                            label = { Text(spdLabel, maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = panelSurfaceColor,
                                selectedContainerColor = colorScheme.secondaryContainer,
                                selectedLabelColor = colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.height(34.dp).testTag("learn_speed_button")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.rotateDesignBy(45f) },
                            label = { Text("45°", maxLines = 1) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 45 degrees", modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = panelSurfaceColor),
                            modifier = Modifier.height(34.dp).testTag("learn_rotate_45_button")
                        )
                        FilterChip(
                            selected = learnState.isLooping,
                            onClick = { viewModel.toggleLearnLoop() },
                            label = { Text(if (learnState.isLooping) "Loop On" else "Loop", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = "Toggle loop playback", modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = panelSurfaceColor,
                                selectedContainerColor = colorScheme.secondaryContainer,
                                selectedLabelColor = colorScheme.onSecondaryContainer,
                                selectedLeadingIconColor = colorScheme.primary
                            ),
                            modifier = Modifier.height(34.dp).testTag("learn_loop_toggle")
                        )
                        FilterChip(
                            selected = learnState.hideUi,
                            onClick = { viewModel.toggleLearnHideUi() },
                            label = { Text("Hide UI", maxLines = 1) },
                            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide UI", modifier = Modifier.size(15.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = panelSurfaceColor,
                                selectedContainerColor = colorScheme.secondaryContainer,
                                selectedLabelColor = colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.height(34.dp).testTag("learn_hide_ui_chip")
                        )
                        }
                    }
                }

                if (!showExplore) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SmallPillAction(
                            label = "−",
                            index = 0,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "learn_zoom_out",
                            onClick = { viewModel.adjustLearnZoom(0.85f) }
                        )
                        SmallPillAction(
                            label = "${(learnState.zoom * 100).roundToInt()}%",
                            index = 1,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "learn_zoom_reset",
                            onClick = { viewModel.adjustLearnZoom(1f, reset = true) }
                        )
                        SmallPillAction(
                            label = "+",
                            index = 2,
                            count = 3,
                            panelColor = panelSurfaceColor,
                            borderColor = borderStrokeColor,
                            testTag = "learn_zoom_in",
                            onClick = { viewModel.adjustLearnZoom(1.18f) }
                        )
                    }
                }
            }

            if (!showExplore && !isCompactHeight) {
                if (showHudCard) {
                    Surface(
                        color = panelSurfaceColor,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, borderStrokeColor),
                        tonalElevation = if (transparentTheme) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = 14.dp,
                                vertical = if (settings.compactModeEnabled) 6.dp else 8.dp
                            )
                        ) {
                            if (settings.topPatternInfo) {
                                Text(
                                    text = design.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${design.formula} · ${design.dots.size} Pulli · Part $currentPart/$totalParts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (settings.geometricAnalysis) {
                                val markPart = if (geometry.markerStrokeMetrics.isNotEmpty()) {
                                    " · Mark ${geometry.markerStrokeMetrics.size}"
                                } else ""
                                Text(
                                    text = "Len ${"%.1f".format(geometry.combinedDrawLength)} · Loops ${geometry.loopCount}$markPart · Area ${"%.1f".format(geometry.totalArea)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Playback & Trace Mode FilterChip Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = tracePracticeState.enabled,
                        onClick = { viewModel.setTracePracticeEnabled(!tracePracticeState.enabled) },
                        label = {
                            Text(
                                text = if (tracePracticeState.enabled) "Trace On" else "Trace Practice",
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Gesture,
                                contentDescription = "Toggle interactive guided trace practice",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.primaryContainer,
                            selectedLabelColor = colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = colorScheme.primary
                        ),
                        modifier = Modifier.testTag("learn_trace_practice_toggle")
                    )

                    if (!tracePracticeState.enabled) {
                    FilterChip(
                        selected = learnState.dotCountMode != LearnDotCountMode.OFF,
                        onClick = { viewModel.cycleLearnDotCountMode() },
                        label = {
                            Text(
                                text = when (learnState.dotCountMode) {
                                    LearnDotCountMode.OFF -> "Count Dots"
                                    LearnDotCountMode.ROWS -> "Dots: Rows"
                                    LearnDotCountMode.COLUMNS -> "Dots: Cols"
                                    LearnDotCountMode.BOTH -> "Dots: R+C"
                                },
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Grid3x3,
                                contentDescription = "Toggle row and column dot counter",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.tertiaryContainer,
                            selectedLabelColor = colorScheme.onTertiaryContainer,
                            selectedLeadingIconColor = colorScheme.tertiary
                        ),
                        modifier = Modifier.testTag("learn_dot_count_toggle")
                    )

                    FilterChip(
                        selected = settings.boxPlayEnabled,
                        onClick = { viewModel.toggleBoxPlayQuick() },
                        label = {
                            Text(
                                text = if (settings.boxPlayEnabled) "Box On" else "Box Play",
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CropFree,
                                contentDescription = "Toggle Box Play focus",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = colorScheme.primary
                        ),
                        modifier = Modifier.testTag("learn_box_play_toggle")
                    )

                    val spdLabel = when {
                        learnState.speed < 0.75f -> "0.5x"
                        learnState.speed < 1.5f -> "1x"
                        else -> "2x"
                    }
                    FilterChip(
                        selected = learnState.speed != 1f,
                        onClick = { viewModel.cycleLearnSpeed() },
                        label = { Text(spdLabel, maxLines = 1) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("learn_speed_button")
                    )

                    FilterChip(
                        selected = false,
                        onClick = { viewModel.rotateDesignBy(45f) },
                        label = { Text("45°", maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate 45 degrees",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(containerColor = panelSurfaceColor),
                        modifier = Modifier.testTag("learn_rotate_45_button")
                    )

                    FilterChip(
                        selected = learnState.isLooping,
                        onClick = { viewModel.toggleLearnLoop() },
                        label = {
                            Text(
                                text = if (learnState.isLooping) "Loop On" else "Loop",
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Toggle loop playback",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer,
                            selectedLeadingIconColor = colorScheme.primary
                        ),
                        modifier = Modifier.testTag("learn_loop_toggle")
                    )

                    if (settings.tapHoldFullPreview) {
                        Surface(
                            color = if (learnState.isHoldingFullPreview) colorScheme.primary else panelSurfaceColor,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (learnState.isHoldingFullPreview) colorScheme.primary else borderStrokeColor
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .clip(MaterialTheme.shapes.small)
                                .pointerInput(settings.tapHoldFullPreview) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        viewModel.setHoldingFullPreview(true)
                                        try {
                                            waitForUpOrCancellation()
                                        } finally {
                                            viewModel.setHoldingFullPreview(false)
                                        }
                                    }
                                }
                                .testTag("learn_hold_full_design_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = "Hold to view full design",
                                    tint = if (learnState.isHoldingFullPreview) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Hold Full",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (learnState.isHoldingFullPreview) colorScheme.onPrimary else colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    FilterChip(
                        selected = learnState.hideUi,
                        onClick = { viewModel.toggleLearnHideUi() },
                        label = { Text("Hide UI", maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = "Hide all UI except step-by-step playback",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = panelSurfaceColor,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("learn_hide_ui_chip")
                    )
                    }
                }

                if (learnState.isHoldingFullPreview) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = colorScheme.primaryContainer,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("learn_hold_preview_badge")
                        ) {
                            Text(
                                text = if (learnState.resumeAfterFullPreview) "Full Design · Paused" else "Full Design Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Interactive Row & Column Dot Count Inspector Bar (visible when Count Dots is enabled)
            AnimatedVisibility(
                visible = !showExplore && isDotCounterVisible && design.dots.isNotEmpty(),
                enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                exit = M3Motion.panelExit(motionScheme, Alignment.Top)
            ) {
                val activeSpotlightText = remember(
                    learnState.highlightedDotAxisIsRow,
                    learnState.highlightedDotLineKey,
                    rowDotCounts,
                    colDotCounts
                ) {
                    val key = learnState.highlightedDotLineKey ?: return@remember null
                    if (learnState.highlightedDotAxisIsRow) {
                        rowDotCounts.firstOrNull { it.lineKey == key }?.let { r ->
                            "Row ${r.index} · ${r.dots.size} Dot${if (r.dots.size == 1) "" else "s"}"
                        }
                    } else {
                        colDotCounts.firstOrNull { it.lineKey == key }?.let { c ->
                            "Col ${c.index} · ${c.dots.size} Dot${if (c.dots.size == 1) "" else "s"}"
                        }
                    }
                }

                Surface(
                    color = panelSurfaceColor,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, borderStrokeColor),
                    tonalElevation = if (transparentTheme) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("learn_dot_count_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        // Quick Axis Switcher (Rows / Cols / Both)
                        listOf(
                            LearnDotCountMode.ROWS to "Rows",
                            LearnDotCountMode.COLUMNS to "Cols",
                            LearnDotCountMode.BOTH to "Both"
                        ).forEach { (mode, label) ->
                            val selected = learnState.dotCountMode == mode
                            Surface(
                                color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                                contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                shape = CircleShape,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { viewModel.setLearnDotCountMode(mode) }
                                    .testTag("learn_dot_count_mode_${mode.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Spotlight readout or total summary pill
                        Surface(
                            color = if (activeSpotlightText != null) colorScheme.tertiaryContainer else colorScheme.surfaceContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = activeSpotlightText
                                    ?: "${rowDotCounts.size}R × ${colDotCounts.size}C · ${design.dots.size} Pulli",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (activeSpotlightText != null) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Tappable Row count chips (e.g., R1: 5)
                        if (learnState.dotCountMode == LearnDotCountMode.ROWS || learnState.dotCountMode == LearnDotCountMode.BOTH) {
                            rowDotCounts.forEach { row ->
                                val isSpot = learnState.highlightedDotAxisIsRow && learnState.highlightedDotLineKey == row.lineKey
                                Surface(
                                    color = if (isSpot) colorScheme.primary else colorScheme.surfaceContainerHigh,
                                    contentColor = if (isSpot) colorScheme.onPrimary else colorScheme.onSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSpot) colorScheme.primary else colorScheme.primary.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.toggleHighlightedDotLine(isRow = true, lineKey = row.lineKey) }
                                        .testTag("learn_row_count_chip_${row.index}")
                                ) {
                                    Text(
                                        text = "R${row.index}: ${row.dots.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Tappable Column count chips (e.g., C1: 5)
                        if (learnState.dotCountMode == LearnDotCountMode.COLUMNS || learnState.dotCountMode == LearnDotCountMode.BOTH) {
                            colDotCounts.forEach { col ->
                                val isSpot = !learnState.highlightedDotAxisIsRow && learnState.highlightedDotLineKey == col.lineKey
                                Surface(
                                    color = if (isSpot) EmeraldAligned else colorScheme.surfaceContainerHigh,
                                    contentColor = if (isSpot) Color.White else colorScheme.onSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSpot) EmeraldAligned else EmeraldAligned.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.toggleHighlightedDotLine(isRow = false, lineKey = col.lineKey) }
                                        .testTag("learn_col_count_chip_${col.index}")
                                ) {
                                    Text(
                                        text = "C${col.index}: ${col.dots.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Dismiss Dot Counter button
                        Surface(
                            color = colorScheme.surfaceContainerHigh,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.setLearnDotCountMode(LearnDotCountMode.OFF) }
                                .testTag("learn_dot_count_close_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hide dot counts",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Bottom Controls (Box Play Card + Step Scrubber + Media Playback Bar)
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
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(bottomNavInsetPadding)
                    .padding(
                        horizontal = 12.dp,
                        vertical = if (isCompactHeight) 4.dp else if (learnState.hideUi) 10.dp else 8.dp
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
                AnimatedVisibility(
                    visible = settings.boxPlayEnabled && !learnState.hideUi,
                    enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                    exit = M3Motion.panelExit(motionScheme, Alignment.Bottom)
                ) {
                    val boxStrokeCount = remember(
                        geometry,
                        learnState.boxCenterX,
                        learnState.boxCenterY,
                        learnState.boxHalfSizeGrid,
                        design.rotationDegrees
                    ) {
                        BoxPlayEngine.buildBoxPlayPlan(
                            geometry = geometry,
                            boxCenterX = learnState.boxCenterX,
                            boxCenterY = learnState.boxCenterY,
                            boxHalfSizeGrid = learnState.boxHalfSizeGrid,
                            rotationDegrees = design.rotationDegrees
                        ).runs.size
                    }
                    if (isCompactHeight) {
                        // Single-row sleek Box Focus bar in landscape so it never crowds the canvas
                        Surface(
                            color = panelSurfaceColor,
                            contentColor = colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            tonalElevation = if (transparentTheme) 0.dp else 3.dp,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CropFree,
                                    contentDescription = "Box focus",
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (boxStrokeCount > 0) "Focus · $boxStrokeCount" else "Empty",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.replayBoxPlay() },
                                    label = { Text("Replay", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Rounded.Replay, contentDescription = "Replay box strokes", modifier = Modifier.size(13.dp)) },
                                    modifier = Modifier.height(28.dp).testTag("learn_box_replay_button")
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.centerBoxOnDesign() },
                                    label = { Text("Center", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    modifier = Modifier.height(28.dp).testTag("learn_box_center_button")
                                )
                                FilterChip(
                                    selected = learnState.boxLocked,
                                    onClick = { viewModel.toggleBoxLocked() },
                                    label = { Text(if (learnState.boxLocked) "Locked" else "Lock", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (learnState.boxLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = "Lock box",
                                            modifier = Modifier.size(13.dp)
                                        )
                                    },
                                    modifier = Modifier.height(28.dp)
                                )
                                Text(
                                    text = "Dim ${(settings.boxOutsideOpacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1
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
                                        .width(96.dp)
                                        .height(24.dp)
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = panelSurfaceColor,
                            contentColor = colorScheme.onSurface,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            tonalElevation = if (transparentTheme) 0.dp else 3.dp,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    M3IconBadge(
                                        icon = Icons.Rounded.CropFree,
                                        contentDescription = "Box focus",
                                        containerColor = colorScheme.primaryContainer,
                                        contentColor = colorScheme.onPrimaryContainer,
                                        size = 30.dp,
                                        iconSize = 16.dp
                                    )
                                    Text(
                                        text = if (boxStrokeCount > 0) "Focus · $boxStrokeCount" else "Focus · Empty",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )

                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.replayBoxPlay() },
                                        label = { Text("Replay", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Replay, contentDescription = "Replay box strokes", modifier = Modifier.size(14.dp))
                                        },
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("learn_box_replay_button")
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.centerBoxOnDesign() },
                                        label = { Text("Center", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("learn_box_center_button")
                                    )
                                    FilterChip(
                                        selected = learnState.boxLocked,
                                        onClick = { viewModel.toggleBoxLocked() },
                                        label = {
                                            Text(
                                                text = if (learnState.boxLocked) "Locked" else "Lock",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (learnState.boxLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = "Lock box",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        modifier = Modifier.height(30.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Outside ${(settings.boxOutsideOpacity * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(84.dp)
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
                                            .weight(1f)
                                            .height(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }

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
                        Surface(
                            color = panelSurfaceColor,
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, borderStrokeColor),
                            tonalElevation = if (transparentTheme) 0.dp else 3.dp,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Surface(
                                    color = chipSurfaceColor,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, borderStrokeColor),
                                    modifier = Modifier
                                        .size(32.dp)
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
                                        .size(36.dp)
                                        .testTag("learn_step_minus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Remove,
                                        contentDescription = "Previous part",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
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
                                        .size(36.dp)
                                        .testTag("learn_step_plus")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Next part",
                                        tint = colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Media Dock
                    Surface(
                        color = panelSurfaceColor,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, borderStrokeColor),
                        tonalElevation = if (transparentTheme) 0.dp else 4.dp,
                        modifier = Modifier.m3SpringBounds()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                                shape = RoundedCornerShape(20.dp),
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
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("learn_favorite_button")
                            ) {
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
