package com.example.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppSettings
import com.example.engine.BoxPreset
import com.example.engine.StepDivisionMode
import com.example.ui.KolamViewModel
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsScreenCallbacks
import com.example.ui.screens.SettingsScreenUiState
import com.example.ui.theme.M3Motion
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.segmentedVerticalShape
import kotlin.math.roundToInt

private enum class SettingsSubPage(
    val title: String,
    val subtitle: String
) {
    HOME("Settings", "Customize theme, studio & sync"),
    CLOUD_BACKUP("Google Drive Backup", "Single backup file in your own Google Drive"),
    PLAYBACK("Playback & Steps", "Box Play region focus & step divisions"),
    CANVAS_GUIDES("Canvas & Guides", "HUD overlays, symmetry & chalk effects"),
    AR_CAMERA("AR Camera Placement", "Surface tracking, snap grid & AR overlays")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val startOnArCamera by viewModel.settingsStartOnArCamera.collectAsStateWithLifecycle()
    val startOnCloudBackup by viewModel.settingsStartOnCloudBackup.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    var activePage by remember(startOnArCamera, startOnCloudBackup, settings.enable3dFeatures) {
        mutableStateOf(
            when {
                startOnCloudBackup -> SettingsSubPage.CLOUD_BACKUP
                startOnArCamera && settings.enable3dFeatures -> SettingsSubPage.AR_CAMERA
                else -> SettingsSubPage.HOME
            }
        )
    }

    if (activePage != SettingsSubPage.HOME) {
        BackHandler { activePage = SettingsSubPage.HOME }
    }

    var showCustomThemeEditor by remember { mutableStateOf(false) }
    var editingCustomTheme by remember { mutableStateOf<com.example.ui.theme.CustomUiTheme?>(null) }

    // Remember stable callbacks once so SettingsScreen rows skip unnecessary recompositions
    val callbacks = remember(viewModel, onDismiss) {
        SettingsScreenCallbacks(
            onCloseAction = onDismiss,
            onToggleMirror = { viewModel.toggleMirrorEnabled() },
            onToggleHaptics = { viewModel.setHapticFeedbackEnabled(!viewModel.settings.value.hapticFeedbackEnabled) },
            onToggleSmoothMotion = { viewModel.setSmoothMotionEnabled(!viewModel.settings.value.smoothMotionEnabled) },
            onToggleCompactMode = { viewModel.setCompactModeEnabled(!viewModel.settings.value.compactModeEnabled) },
            onToggleTransparentTheme = { viewModel.setTransparentThemeEnabled(!viewModel.settings.value.transparentThemeEnabled) },
            onToggleShowGates = { viewModel.toggleGatesVisibility() },
            onToggleBoxPlay = { enabled -> viewModel.setBoxPlayEnabled(enabled) },
            onToggleHomeQuickToggle = { enabled -> viewModel.setHomeQuickToggleEnabled(enabled) },
            onSelectHomeStartTab = { tab -> viewModel.setHomeStartTab(tab) },
            onSelectThemeMode = { mode -> viewModel.setThemeMode(mode) },
            onSelectThemePalette = { palette -> viewModel.setThemePalette(palette) },
            onSelectCustomTheme = { id -> viewModel.selectCustomTheme(id) },
            onCreateCustomTheme = {
                editingCustomTheme = null
                showCustomThemeEditor = true
            },
            onEditCustomTheme = { theme ->
                editingCustomTheme = theme
                showCustomThemeEditor = true
            },
            onToggleDynamicColor = { enabled -> viewModel.setMaterialYouEnabled(enabled) },
            onOpenCourtyardGrid = {
                onDismiss()
                viewModel.setShowDotsSheet(true)
            },
            onOpenLookAndFeel = {
                onDismiss()
                viewModel.setShowLookAndFeelSheet(true)
            },
            onOpenLearnSteps = { activePage = SettingsSubPage.PLAYBACK },
            onOpenCanvasGuides = { activePage = SettingsSubPage.CANVAS_GUIDES },
            onOpenExportShare = {
                onDismiss()
                viewModel.setShowShareSheet(true)
            },
            onOpenKolamPalettes = {
                onDismiss()
                viewModel.setShowPaletteSheet(true)
            },
            onOpenChalkSplatter = {
                onDismiss()
                viewModel.setShowSplatterSheet(true)
            },
            onToggleEnable3dFeatures = { enabled -> viewModel.setEnable3dFeatures(enabled) },
            onOpenArCamera = { activePage = SettingsSubPage.AR_CAMERA },
            onToggleWatermarkEnabled = { enabled -> viewModel.setWatermarkEnabled(enabled) },
            onUpdateShareWatermarkName = { name -> viewModel.setShareWatermarkName(name) },
            onResetShareWatermarkName = { viewModel.resetShareWatermarkName() },
            onOpenCloudBackup = { activePage = SettingsSubPage.CLOUD_BACKUP },
            onResetDefaults = { viewModel.resetSettingsToDefaults() }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            AnimatedContent(
                targetState = activePage,
                transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
                label = "settings_subpage"
            ) { page ->
                if (page == SettingsSubPage.HOME) {
                    SettingsHomePage(
                        viewModel = viewModel,
                        settings = settings,
                        callbacks = callbacks
                    )
                } else {
                    val activeBadge = remember(page, settings) {
                        when (page) {
                            SettingsSubPage.CANVAS_GUIDES -> {
                                val count = countActiveCanvasGuides(settings)
                                "$count/7 On"
                            }
                            SettingsSubPage.AR_CAMERA -> {
                                val count = listOf(
                                    settings.arSnapToGrid,
                                    settings.arShowFloorHeightSlider,
                                    settings.arShowSurfaceGrid,
                                    settings.arShowStatusBanner,
                                    settings.arAutoTrackSurface,
                                    settings.arQuickPlaceFallback,
                                    settings.arFreeOverlayMode
                                ).count { it }
                                "$count/7 On"
                            }
                            else -> null
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 24.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalIconButton(
                                onClick = { activePage = SettingsSubPage.HOME },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .m3SpringPress()
                                    .testTag("settings_subpage_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Settings"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = page.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (activeBadge != null) {
                                Surface(
                                    color = scheme.primaryContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = activeBadge,
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        color = scheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        when (page) {
                            SettingsSubPage.CLOUD_BACKUP -> {
                                CloudBackupSubPageHost(viewModel = viewModel)
                            }
                            SettingsSubPage.PLAYBACK -> {
                                PlaybackSubPageHost(viewModel = viewModel, settings = settings)
                            }
                            SettingsSubPage.CANVAS_GUIDES -> {
                                CanvasGuidesSubPageContent(viewModel = viewModel, settings = settings)
                            }
                            SettingsSubPage.AR_CAMERA -> {
                                ArCameraSubPageContent(viewModel = viewModel, settings = settings)
                            }
                            SettingsSubPage.HOME -> Unit
                        }
                    }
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

@Composable
private fun SettingsHomePage(
    viewModel: KolamViewModel,
    settings: AppSettings,
    callbacks: SettingsScreenCallbacks
) {
    val scheme = MaterialTheme.colorScheme
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val drawState by viewModel.drawState.collectAsStateWithLifecycle()
    val savedDesigns by viewModel.savedDesigns.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()

    val surfaceColor = scheme.surface
    val uiState = remember(
        settings,
        drawState.mirrorEnabled,
        design.name,
        design.formula,
        design.dots.size,
        savedDesigns.size,
        cloudSyncState.isSignedIn,
        cloudSyncState.user?.displayName,
        cloudSyncState.user?.email,
        cloudSyncState.cloudDesignCount,
        cloudSyncState.cloudPhotoCount,
        cloudSyncState.isSigningIn,
        cloudSyncState.isSyncing,
        cloudSyncState.isRestoring,
        surfaceColor
    ) {
        val arOptionalCount = listOf(
            settings.arSnapToGrid,
            settings.arShowFloorHeightSlider,
            settings.arShowSurfaceGrid,
            settings.arShowStatusBanner
        ).count { it }
        val arSummary = buildList {
            if (settings.arSnapToGrid) add("Snap")
            if (settings.arShowFloorHeightSlider) add("Height")
            if (settings.arShowSurfaceGrid) add("Guides")
            if (settings.arShowStatusBanner) add("Banner")
            if (settings.arFreeOverlayMode) add("Free Overlay")
        }.takeIf { it.isNotEmpty() }?.joinToString(" · ") ?: "Snap, Height & Surface Guides"

        SettingsScreenUiState(
            mirrorEnabled = drawState.mirrorEnabled,
            hapticsEnabled = settings.hapticFeedbackEnabled,
            smoothMotionEnabled = settings.smoothMotionEnabled,
            compactModeEnabled = settings.compactModeEnabled,
            transparentThemeEnabled = settings.transparentThemeEnabled,
            showGatesEnabled = settings.showGates,
            homeQuickToggleEnabled = settings.homeQuickToggleEnabled,
            homeStartTab = settings.homeStartTab,
            designName = design.name,
            designFormula = design.formula,
            dotCount = design.dots.size,
            savedDesignCount = savedDesigns.size,
            themeMode = settings.themeMode,
            themePalette = settings.themePalette,
            activeCustomThemeId = settings.activeCustomThemeId,
            customThemes = settings.customThemes,
            dynamicColorEnabled = settings.materialYouEnabled,
            drawingPaletteMode = settings.drawingPaletteMode,
            activeKolamPaletteName = settings.activeDrawingPaletteLabel,
            kolamPaletteSwatches = settings.strokeColorsForSurface(surfaceColor),
            boxPlayEnabled = settings.boxPlayEnabled,
            stepDivisionLabel = settings.stepDivisionMode.label,
            canvasActiveCount = countActiveCanvasGuides(settings),
            splatterEnabled = settings.inkSplatterEffects,
            splatterSummary = "${settings.splatterConfig.shape.label} · ${settings.splatterConfig.dropletCount} grains",
            enable3dFeatures = settings.enable3dFeatures,
            arFreeOverlayMode = settings.arFreeOverlayMode,
            arActiveOptionalCount = arOptionalCount,
            arSummaryLabel = arSummary,
            watermarkEnabled = settings.watermarkEnabled,
            shareWatermarkName = settings.shareWatermarkName,
            cloudSignedIn = cloudSyncState.isSignedIn,
            cloudUserLabel = if (cloudSyncState.isSignedIn) {
                val name = cloudSyncState.user?.displayName.orEmpty()
                val email = cloudSyncState.user?.email.orEmpty()
                listOf(name, email).filter { it.isNotBlank() }.joinToString(" · ")
                    .ifBlank { "Your Google Drive Connected" }
            } else {
                "Optional · Backs up designs, photos & settings in 1 Drive file"
            },
            cloudStatusBadge = if (cloudSyncState.isSignedIn) {
                val totalItems = cloudSyncState.cloudDesignCount + cloudSyncState.cloudPhotoCount
                "$totalItems in Drive"
            } else {
                "Local Only"
            },
            cloudSyncBusy = cloudSyncState.isSigningIn || cloudSyncState.isSyncing || cloudSyncState.isRestoring
        )
    }

    SettingsScreen(
        state = uiState,
        callbacks = callbacks,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun CloudBackupSubPageHost(viewModel: KolamViewModel) {
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val savedDesigns by viewModel.savedDesigns.collectAsStateWithLifecycle()
    val uploadedExploreEntries by viewModel.uploadedExploreEntries.collectAsStateWithLifecycle()
    val favoriteCount = remember(savedDesigns) { savedDesigns.count { it.isFavorite } }

    LaunchedEffect(Unit) {
        viewModel.loadExploreCatalogIfNeeded()
    }

    CloudBackupSubPageContent(
        cloudState = cloudSyncState,
        localDesignCount = savedDesigns.size,
        localFavoriteCount = favoriteCount,
        localPhotoCount = uploadedExploreEntries.size,
        onCreateLinkedDriveFile = { uri -> viewModel.createLinkedDriveBackupFile(uri) },
        onLinkExistingDriveFile = { uri -> viewModel.openExistingLinkedDriveBackupFile(uri) },
        onSignInWithGoogle = { act -> viewModel.signInWithGoogleForCloudSync(act) },
        onConsumePendingConsent = { viewModel.consumePendingDriveConsent() },
        onDriveConsentResult = { act, code, data -> viewModel.handleGoogleDriveConsentResult(act, code, data) },
        onSignOut = { viewModel.signOutFromCloudSync() },
        onToggleAutoSync = { enabled -> viewModel.setCloudAutoSyncEnabled(enabled) },
        onBackupNow = { viewModel.backupAllToCloud() },
        onRestoreAndMerge = { viewModel.restoreAndMergeFromCloud() },
        onRestoreSettingsOnly = { viewModel.restoreSettingsOnlyFromCloud() },
        onDismissError = { viewModel.clearCloudSyncError() }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlaybackSubPageHost(
    viewModel: KolamViewModel,
    settings: AppSettings
) {
    val scheme = MaterialTheme.colorScheme
    val learnState by viewModel.learnState.collectAsStateWithLifecycle()

    // Smooth debounced slider state so dragging outside opacity doesn't spam DataStore writes
    var draftOpacity by remember { mutableFloatStateOf(settings.boxOutsideOpacity) }
    LaunchedEffect(settings.boxOutsideOpacity) {
        draftOpacity = settings.boxOutsideOpacity
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingsToggleRow(
            title = "Box Play Region Focus",
            subtitle = "Focus and animate strokes inside a movable square",
            checked = settings.boxPlayEnabled,
            shape = segmentedVerticalShape(0, 2),
            testTag = "setting_box_play"
        ) { v -> viewModel.setBoxPlayEnabled(v) }
        SettingsToggleRow(
            title = "Lock Box Position",
            subtitle = "Keep the Box Play square fixed while zooming or scrubbing",
            checked = learnState.boxLocked,
            shape = segmentedVerticalShape(1, 2),
            testTag = "setting_box_play_lock"
        ) { _ -> viewModel.toggleBoxLocked() }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (settings.boxPlayEnabled) 1f else 0.55f)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Box Play Focus Settings",
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = scheme.onSurface
            )
            val presets = BoxPreset.entries
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth()
            ) {
                presets.forEachIndexed { idx, preset ->
                    val selected = learnState.boxPreset == preset
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { viewModel.setBoxPreset(preset) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                            checkedContainerColor = scheme.primaryContainer,
                            checkedContentColor = scheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("setting_box_preset_${preset.name.lowercase()}")
                    ) {
                        Text(
                            text = preset.label,
                            style = if (selected) MaterialTheme.typography.labelSmallEmphasized
                            else MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Outside ${(draftOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.width(88.dp)
                )
                Slider(
                    value = draftOpacity,
                    onValueChange = { v -> draftOpacity = v.coerceIn(0f, 0.5f) },
                    onValueChangeFinished = {
                        viewModel.updateSettings { it.copy(boxOutsideOpacity = draftOpacity.coerceIn(0f, 0.5f)) }
                    },
                    valueRange = 0f..0.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = scheme.primary,
                        activeTrackColor = scheme.primary,
                        inactiveTrackColor = scheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("setting_box_outside_opacity")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { viewModel.centerBoxOnDesign() },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("setting_box_center_btn")
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = "Center box on design", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Center", style = MaterialTheme.typography.labelMediumEmphasized)
                }
                FilledTonalButton(
                    onClick = { viewModel.replayBoxPlay() },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("setting_box_replay_btn")
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = "Replay box strokes", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Replay", style = MaterialTheme.typography.labelMediumEmphasized)
                }
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Step-by-Step Division",
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = scheme.onSurface
            )
            val divModes = StepDivisionMode.entries
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth()
            ) {
                divModes.forEachIndexed { idx, mode ->
                    val selected = settings.stepDivisionMode == mode
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        divModes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = {
                            viewModel.updateSettings { it.copy(stepDivisionMode = mode) }
                        },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                            checkedContainerColor = scheme.primaryContainer,
                            checkedContentColor = scheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("setting_step_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            style = if (selected) MaterialTheme.typography.labelSmallEmphasized
                            else MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val choices = remember(settings.stepDivisionMode) {
                if (settings.stepDivisionMode == StepDivisionMode.DIVIDE_EACH_STROKE) {
                    listOf(1, 2, 3, 4, 8, 10)
                } else {
                    listOf(4, 6, 8, 10, 12, 16)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                choices.forEach { count ->
                    val active = if (settings.stepDivisionMode == StepDivisionMode.DIVIDE_EACH_STROKE) {
                        settings.stepDivideEachCount == count
                    } else {
                        settings.stepDivideFullCount == count
                    }
                    FilterChip(
                        selected = active,
                        onClick = {
                            viewModel.updateSettings {
                                if (settings.stepDivisionMode == StepDivisionMode.DIVIDE_EACH_STROKE) {
                                    it.copy(stepDivideEachCount = count)
                                } else {
                                    it.copy(stepDivideFullCount = count)
                                }
                            }
                        },
                        label = {
                            Text(
                                text = if (settings.stepDivisionMode == StepDivisionMode.DIVIDE_EACH_STROKE) "÷$count" else "${count}P"
                            )
                        },
                        modifier = Modifier.m3SpringPress()
                    )
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingsToggleRow(
            title = "Compact Step Bar",
            subtitle = "Show step scrubber above the Learn media pill",
            checked = settings.compactStepBar,
            shape = segmentedVerticalShape(0, 3)
        ) { v -> viewModel.updateSettings { it.copy(compactStepBar = v) } }
        SettingsToggleRow(
            title = "Auto-Stop at Part",
            subtitle = "Pause playback automatically at every step boundary",
            checked = settings.autoStopAtPart,
            shape = segmentedVerticalShape(1, 3)
        ) { v -> viewModel.updateSettings { it.copy(autoStopAtPart = v) } }
        SettingsToggleRow(
            title = "Tap & Hold Full Preview",
            subtitle = "Press & hold anywhere on the Learn canvas to peek finished Kolam",
            checked = settings.tapHoldFullPreview,
            shape = segmentedVerticalShape(2, 3),
            testTag = "setting_tap_hold_preview"
        ) { v -> viewModel.updateSettings { it.copy(tapHoldFullPreview = v) } }
    }
}

@Composable
private fun CanvasGuidesSubPageContent(
    viewModel: KolamViewModel,
    settings: AppSettings
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        SettingsToggleRow(
            title = "Top Pattern Info HUD",
            subtitle = "Show formula, dot count & part counter",
            checked = settings.topPatternInfo,
            shape = segmentedVerticalShape(0, 7)
        ) { v -> viewModel.updateSettings { it.copy(topPatternInfo = v) } }
        SettingsToggleRow(
            title = "Geometric Analysis",
            subtitle = "Show live arc length, loop count & area",
            checked = settings.geometricAnalysis,
            shape = segmentedVerticalShape(1, 7)
        ) { v -> viewModel.updateSettings { it.copy(geometricAnalysis = v) } }
        SettingsToggleRow(
            title = "Show Gates",
            subtitle = "Display diamond gate nodes on Draw canvas",
            checked = settings.showGates,
            shape = segmentedVerticalShape(2, 7)
        ) { v -> viewModel.updateSettings { it.copy(showGates = v) } }
        SettingsToggleRow(
            title = "Symmetry Guides",
            subtitle = "Highlight 0° / 45° / 90° axes in Draw mode",
            checked = settings.symmetryGuides,
            shape = segmentedVerticalShape(3, 7)
        ) { v -> viewModel.updateSettings { it.copy(symmetryGuides = v) } }
        SettingsToggleRow(
            title = "Chalk Glow",
            subtitle = "Luminous soft rice-flour chalk aura",
            checked = settings.chalkGlow,
            shape = segmentedVerticalShape(4, 7)
        ) { v -> viewModel.setChalkGlowEnabled(v) }
        SettingsToggleRow(
            title = "Chalk Splatter Effects",
            subtitle = "Fine rice-flour grains on Draw gate snap",
            checked = settings.inkSplatterEffects,
            shape = segmentedVerticalShape(5, 7)
        ) { v -> viewModel.setInkSplatterEnabled(v) }
        SettingsToggleRow(
            title = "Touch Magnifier Loupe",
            subtitle = "1.85× floating lens above fingertip while weaving",
            checked = settings.touchMagnifierLoupe,
            shape = segmentedVerticalShape(6, 7)
        ) { v -> viewModel.updateSettings { it.copy(touchMagnifierLoupe = v) } }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArCameraSubPageContent(
    viewModel: KolamViewModel,
    settings: AppSettings
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "AR WORKSPACE TOOLS",
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = scheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SettingsToggleRow(
                title = "Snap to Dot-Matrix Grid",
                subtitle = "Align placed Kolam & photos to the virtual Pulli dot-matrix grid in AR",
                checked = settings.arSnapToGrid,
                shape = segmentedVerticalShape(0, 4),
                testTag = "setting_ar_snap_to_grid"
            ) { v -> viewModel.setArSnapToGrid(v) }
            SettingsToggleRow(
                title = "Floor Height Vertical Slider",
                subtitle = "Show the right-edge vertical height scrubber for steps & thresholds",
                checked = settings.arShowFloorHeightSlider,
                shape = segmentedVerticalShape(1, 4),
                testTag = "setting_ar_floor_height_slider"
            ) { v -> viewModel.updateSettings { it.copy(arShowFloorHeightSlider = v) } }
            SettingsToggleRow(
                title = "Surface Alignment Guides",
                subtitle = "Show perspective floor and wall grid lines over the AR camera view",
                checked = settings.arShowSurfaceGrid,
                shape = segmentedVerticalShape(2, 4),
                testTag = "setting_ar_surface_grid"
            ) { v -> viewModel.updateSettings { it.copy(arShowSurfaceGrid = v) } }
            SettingsToggleRow(
                title = "Live AR Status Banner",
                subtitle = "Show the top surface tracking & snap readout pill above the camera",
                checked = settings.arShowStatusBanner,
                shape = segmentedVerticalShape(3, 4),
                testTag = "setting_ar_status_banner"
            ) { v -> viewModel.updateSettings { it.copy(arShowStatusBanner = v) } }
        }

        Text(
            text = "TRACKING & PLACEMENT",
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = scheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SettingsToggleRow(
                title = "Auto Surface Tracking",
                subtitle = "Automatically track floor and wall planes instead of manual placement",
                checked = settings.arAutoTrackSurface,
                shape = segmentedVerticalShape(0, 3),
                testTag = "setting_ar_auto_track"
            ) { v -> viewModel.setArAutoDetect(v) }
            SettingsToggleRow(
                title = "AR Quick Place (Any Surface)",
                subtitle = "Allow tapping to place your design in 3D even before surface scan finishes",
                checked = settings.arQuickPlaceFallback,
                shape = segmentedVerticalShape(1, 3),
                testTag = "setting_ar_quick_place"
            ) { v -> viewModel.updateSettings { it.copy(arQuickPlaceFallback = v) } }
            SettingsToggleRow(
                title = "AR Manual Overlay Fallback",
                subtitle = "Place and position your design freely over the camera view",
                checked = settings.arFreeOverlayMode,
                shape = segmentedVerticalShape(2, 3),
                testTag = "setting_ar_manual_overlay"
            ) { v -> viewModel.updateSettings { it.copy(arFreeOverlayMode = v) } }
        }
    }
}

private fun countActiveCanvasGuides(settings: AppSettings): Int =
    listOf(
        settings.topPatternInfo,
        settings.geometricAnalysis,
        settings.showGates,
        settings.symmetryGuides,
        settings.chalkGlow,
        settings.inkSplatterEffects,
        settings.touchMagnifierLoupe
    ).count { it }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: Shape = RoundedCornerShape(20.dp),
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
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
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmallEmphasized, color = scheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
            )
        }
    }
}
