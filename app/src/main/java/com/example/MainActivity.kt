package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KolamJsonCodec
import com.example.engine.KolamDesign
import com.example.ui.AppDestination
import com.example.ui.KolamViewModel
import com.example.ui.components.ExpressiveActionMenuItem
import com.example.ui.components.ExpressiveMenuGroupHeader
import com.example.ui.screens.ArPreviewScreen
import com.example.ui.screens.DrawScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.sheets.ColorPaletteSheet
import com.example.ui.sheets.CustomizeDotsSheet
import com.example.ui.sheets.ExtractKolamSheet
import com.example.ui.sheets.LookAndFeelSheet
import com.example.ui.sheets.PdfExportSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.sheets.ShareExportSheet
import com.example.ui.sheets.SplatterDesignerSheet
import com.example.ui.sheets.VideoExportSheet
import com.example.ui.theme.KolamStudioTheme
import com.example.ui.theme.M3Motion
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.m3SpringPress
import com.example.ui.util.configureAppCheck

class MainActivity : ComponentActivity() {
    private val viewModel: KolamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                viewModel.attemptSilentCloudSignIn(this@MainActivity)
            }
            KolamStudioTheme(
                themeMode = settings.themeMode,
                themePalette = settings.themePalette,
                activeCustomTheme = settings.activeCustomTheme,
                materialYouEnabled = settings.materialYouEnabled,
                transparentThemeEnabled = settings.transparentThemeEnabled,
                smoothMotionEnabled = settings.smoothMotionEnabled
            ) {
                KolamStudioApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val dataStr = intent?.dataString
        if (!dataStr.isNullOrBlank()) {
            viewModel.handleIncomingDeepLink(dataStr)
        }
    }
}

private data class NavTabSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val PrimaryNavTabs = listOf(
    NavTabSpec(AppDestination.LEARN, "Home", Icons.Rounded.School, Icons.Outlined.School, "nav_learn"),
    NavTabSpec(AppDestination.DRAW, "Draw", Icons.Rounded.Draw, Icons.Outlined.Draw, "nav_draw"),
    NavTabSpec(AppDestination.AR, "AR", Icons.Rounded.ViewInAr, Icons.Outlined.ViewInAr, "nav_ar"),
    NavTabSpec(AppDestination.GALLERY, "Saved", Icons.Rounded.Collections, Icons.Outlined.Collections, "nav_gallery")
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KolamStudioApp(viewModel: KolamViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val homeExploreSelected by viewModel.homeExploreSelected.collectAsStateWithLifecycle()
    val activeDesign by viewModel.activeDesign.collectAsStateWithLifecycle()
    val geometry by viewModel.geometry.collectAsStateWithLifecycle()
    val learnState by viewModel.learnState.collectAsStateWithLifecycle()
    val arState by viewModel.arState.collectAsStateWithLifecycle()
    val showDotsSheet by viewModel.showDotsSheet.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showShareSheet by viewModel.showShareSheet.collectAsStateWithLifecycle()
    val showPdfSheet by viewModel.showPdfSheet.collectAsStateWithLifecycle()
    val showVideoSheet by viewModel.showVideoSheet.collectAsStateWithLifecycle()
    val showPaletteSheet by viewModel.showPaletteSheet.collectAsStateWithLifecycle()
    val showSplatterSheet by viewModel.showSplatterSheet.collectAsStateWithLifecycle()
    val showLookAndFeelSheet by viewModel.showLookAndFeelSheet.collectAsStateWithLifecycle()
    val extractSession by viewModel.extractSession.collectAsStateWithLifecycle()
    val importDialogInput by viewModel.importDialogInput.collectAsStateWithLifecycle()

    val visibleNavTabs = remember(settings.enable3dFeatures) {
        if (settings.enable3dFeatures) PrimaryNavTabs else PrimaryNavTabs.filter { it.destination != AppDestination.AR }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val learnFocusHidden = (currentTab == AppDestination.LEARN && learnState.hideUi && !homeExploreSelected) ||
        (currentTab == AppDestination.AR && arState.hideUi)
    val anyModalOpen = showDotsSheet || showSettingsSheet || showShareSheet ||
        showPdfSheet || showVideoSheet || showPaletteSheet || showSplatterSheet ||
        showLookAndFeelSheet || extractSession.isSheetOpen || importDialogInput != null

    BackHandler(
        enabled = currentTab != AppDestination.LEARN &&
            !anyModalOpen &&
            !(currentTab == AppDestination.AR && arState.hideUi)
    ) {
        viewModel.selectTab(AppDestination.LEARN)
    }

    LaunchedEffect(currentTab, settings.enable3dFeatures) {
        if (!settings.enable3dFeatures && currentTab == AppDestination.AR) {
            viewModel.selectTab(AppDestination.LEARN)
        }
        if (currentTab != AppDestination.LEARN && learnState.hideUi) {
            viewModel.setLearnHideUi(false)
        }
        if (currentTab != AppDestination.AR && arState.hideUi) {
            viewModel.toggleArHideUi()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.undoDeleteExtractedEvents.collect { deleted ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Deleted \"${deleted.designName}\"",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteExtractedKolam(deleted)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val useNavRail = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 500.dp
        val isNarrowWidth = maxWidth < 360.dp || density.fontScale > 1.2f

        val topBar: @Composable () -> Unit = {
            if (!learnFocusHidden && currentTab == AppDestination.LEARN) {
                StudioTopBar(
                    activeDesign = activeDesign,
                    loopCount = geometry.loopCount,
                    currentTab = currentTab,
                    compactHeight = isCompactHeight,
                    narrowWidth = isNarrowWidth,
                    onOpenDots = { viewModel.setShowDotsSheet(true) },
                    onOpenShare = { viewModel.setShowShareSheet(true) },
                    onOpenLookAndFeel = { viewModel.setShowLookAndFeelSheet(true) },
                    onOpenSettings = { viewModel.setShowSettingsSheet(true) }
                )
            }
        }

        val snackHost: @Composable () -> Unit = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary,
                    shape = RoundedCornerShape(28.dp)
                )
            }
        }

        if (useNavRail) {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (!learnFocusHidden) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxHeight()
                                .displayCutoutPadding()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .testTag("studio_navigation_rail")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 2.dp else 6.dp),
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = if (isCompactHeight) 4.dp else 12.dp)
                            ) {
                                visibleNavTabs.forEach { tab ->
                                    val selected = currentTab == tab.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab.destination) },
                                        icon = {
                                            ExpressiveNavIcon(
                                                selected = selected,
                                                selectedIcon = tab.selectedIcon,
                                                unselectedIcon = tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = if (isCompactHeight) null else {
                                            {
                                                Text(
                                                    text = tab.label,
                                                    style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                                if (!isCompactHeight) {
                                    Spacer(Modifier.weight(1f))
                                }
                                IconButton(
                                    onClick = { viewModel.setShowSettingsSheet(true) },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .padding(top = if (isCompactHeight) 4.dp else 0.dp, bottom = if (isCompactHeight) 4.dp else 12.dp)
                                        .m3SpringPress()
                                        .testTag("rail_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        }
                    }

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.surface,
                        topBar = topBar,
                        snackbarHost = snackHost,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        modifier = Modifier.weight(1f)
                    ) { innerPadding ->
                        StudioTabHost(
                            currentTab = currentTab,
                            enable3dFeatures = settings.enable3dFeatures,
                            viewModel = viewModel,
                            contentPadding = innerPadding,
                            bottomNavClearance = PaddingValues(0.dp)
                        )
                    }
                }
            }
        } else {
            val effectiveDockVisible = !learnFocusHidden
            val motionScheme = MaterialTheme.motionScheme
            var measuredDockHeightPx by remember { mutableIntStateOf(0) }
            val resolvedDockClearanceDp = if (!effectiveDockVisible) {
                0.dp
            } else if (measuredDockHeightPx > 0) {
                with(density) { measuredDockHeightPx.toDp() }
            } else {
                86.dp
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = topBar,
                    snackbarHost = {
                        Box(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = if (effectiveDockVisible) resolvedDockClearanceDp + 6.dp else 14.dp)
                        ) {
                            snackHost()
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    StudioTabHost(
                        currentTab = currentTab,
                        enable3dFeatures = settings.enable3dFeatures,
                        viewModel = viewModel,
                        contentPadding = innerPadding,
                        bottomNavClearance = PaddingValues(bottom = resolvedDockClearanceDp)
                    )
                }

                // Persistent M3 Expressive HorizontalFloatingToolbar Navigation Dock
                AnimatedVisibility(
                    visible = effectiveDockVisible,
                    enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                    exit = M3Motion.panelExit(motionScheme, Alignment.Bottom),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .onSizeChanged { measuredDockHeightPx = it.height }
                            .padding(horizontal = if (isNarrowWidth) 10.dp else 16.dp, vertical = if (isCompactHeight) 6.dp else 10.dp)
                    ) {
                        ExpressiveFloatingBottomDock(
                            tabs = visibleNavTabs,
                            currentTab = currentTab,
                            compactWidth = isNarrowWidth,
                            onSelectTab = { dest -> viewModel.selectTab(dest) }
                        )
                    }
                }
            }
        }
    }

    if (showDotsSheet) {
        CustomizeDotsSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowDotsSheet(false) }
        )
    }
    if (showSettingsSheet) {
        SettingsSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowSettingsSheet(false) }
        )
    }
    if (showShareSheet) {
        ShareExportSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowShareSheet(false) }
        )
    }
    if (showPdfSheet) {
        PdfExportSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowPdfSheet(false) }
        )
    }
    if (showVideoSheet) {
        VideoExportSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowVideoSheet(false) }
        )
    }
    if (showPaletteSheet) {
        ColorPaletteSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowPaletteSheet(false) }
        )
    }
    if (showSplatterSheet) {
        SplatterDesignerSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowSplatterSheet(false) }
        )
    }
    if (showLookAndFeelSheet) {
        LookAndFeelSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowLookAndFeelSheet(false) }
        )
    }
    if (extractSession.isSheetOpen) {
        ExtractKolamSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.closeExtractKolamSheet() }
        )
    }
    if (importDialogInput != null) {
        ImportKolamDialog(
            initialText = importDialogInput ?: "",
            onImport = { payload ->
                val parsed = KolamJsonCodec.parseImportPayload(payload)
                if (parsed != null) {
                    viewModel.saveImportedPattern(parsed)
                } else {
                    viewModel.emitMessage("Could not read Kolam link or JSON")
                }
            },
            onDismiss = { viewModel.closeImportDialog() }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveFloatingBottomDock(
    tabs: List<NavTabSpec>,
    currentTab: AppDestination,
    compactWidth: Boolean = false,
    onSelectTab: (AppDestination) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = cs.surfaceContainerLow.copy(alpha = 0.96f),
            toolbarContentColor = cs.onSurface
        ),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = if (compactWidth) 4.dp else 6.dp, vertical = if (compactWidth) 4.dp else 5.dp),
        expandedShadowElevation = 8.dp,
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.85f), CircleShape)
            .testTag("studio_navigation_bar")
    ) {
        tabs.forEach { tab ->
            val selected = currentTab == tab.destination
            val pillBg by animateColorAsState(
                targetValue = if (selected) cs.secondaryContainer else cs.surfaceContainerLow.copy(alpha = 0f),
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "dock_pill_bg_${tab.label}"
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "dock_pill_fg_${tab.label}"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .m3SpringPress()
                    .clip(CircleShape)
                    .background(pillBg)
                    .clickable { onSelectTab(tab.destination) }
                    .padding(horizontal = if (compactWidth) 3.dp else 6.dp, vertical = 5.dp)
                    .testTag(tab.testTag)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ExpressiveNavIcon(
                        selected = selected,
                        selectedIcon = tab.selectedIcon,
                        unselectedIcon = tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) cs.onSecondaryContainer else fgColor
                    )
                    Text(
                        text = tab.label,
                        style = if (selected) {
                            MaterialTheme.typography.labelSmallEmphasized
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fgColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveNavIcon(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified
) {
    val squash = remember { Animatable(1f) }
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(selected) {
        if (selected) {
            squash.snapTo(0.7f)
            squash.animateTo(1f, animationSpec = fastSpatial)
        } else {
            squash.snapTo(1f)
        }
    }
    Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(22.dp)
            .graphicsLayer {
                scaleX = squash.value
                scaleY = squash.value
            }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTabHost(
    currentTab: AppDestination,
    enable3dFeatures: Boolean,
    viewModel: KolamViewModel,
    contentPadding: PaddingValues,
    bottomNavClearance: PaddingValues
) {
    val motionScheme = MaterialTheme.motionScheme
    val zeroPadding = PaddingValues(0.dp)
    val effectiveTab = if (currentTab == AppDestination.AR && !enable3dFeatures) AppDestination.LEARN else currentTab
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        AnimatedContent(
            targetState = effectiveTab,
            transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
            label = "studio_tab_transition"
        ) { target ->
            when (target) {
                AppDestination.LEARN -> LearnScreen(
                    viewModel = viewModel,
                    topBarInsetPadding = zeroPadding,
                    bottomNavInsetPadding = bottomNavClearance,
                    modifier = Modifier.fillMaxSize()
                )
                AppDestination.DRAW -> DrawScreen(
                    viewModel = viewModel,
                    topBarInsetPadding = zeroPadding,
                    bottomNavInsetPadding = bottomNavClearance,
                    modifier = Modifier.fillMaxSize()
                )
                AppDestination.AR -> ArPreviewScreen(
                    viewModel = viewModel,
                    bottomNavInsetPadding = bottomNavClearance,
                    modifier = Modifier.fillMaxSize()
                )
                AppDestination.GALLERY -> GalleryScreen(
                    viewModel = viewModel,
                    bottomNavInsetPadding = bottomNavClearance,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StitchTopBarActionButton(
    icon: ImageVector,
    contentDescription: String,
    compact: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = cs.surfaceContainerLow,
        contentColor = cs.onSurfaceVariant,
        shape = CircleShape,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.85f)),
        modifier = Modifier
            .size(if (compact) 36.dp else 40.dp)
            .m3SpringPress()
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StudioTopBar(
    activeDesign: KolamDesign,
    loopCount: Int,
    currentTab: AppDestination,
    compactHeight: Boolean = false,
    narrowWidth: Boolean = false,
    onOpenDots: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenLookAndFeel: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var overflowExpanded by remember { mutableStateOf(false) }
    Surface(
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (narrowWidth) 6.dp else 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .heightIn(min = if (compactHeight) 46.dp else 56.dp)
                .padding(horizontal = if (narrowWidth) 12.dp else 16.dp, vertical = if (compactHeight) 4.dp else 8.dp)
        ) {
            if (compactHeight) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = activeDesign.name,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!narrowWidth) {
                        Text(
                            text = "· ${activeDesign.formula} · ${activeDesign.dots.size} Pulli",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = RobotoMonoFontFamily,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = activeDesign.name,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeDesign.formula} · ${activeDesign.dots.size} Pulli · $loopCount loop${if (loopCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = RobotoMonoFontFamily,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (narrowWidth) 6.dp else 8.dp)
            ) {
                if (narrowWidth) {
                    if (currentTab != AppDestination.AR) {
                        StitchTopBarActionButton(
                            icon = Icons.Rounded.GridOn,
                            contentDescription = "Interactive Pulli Grid & Saved Dots",
                            compact = compactHeight,
                            testTag = "topbar_dots_button",
                            onClick = onOpenDots
                        )
                    }
                    Box {
                        StitchTopBarActionButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "More studio actions",
                            compact = compactHeight,
                            testTag = "topbar_overflow_button",
                            onClick = { overflowExpanded = true }
                        )
                        DropdownMenuPopup(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                        ) {
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 0, count = 2),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Studio")
                                ExpressiveActionMenuItem(
                                    title = "Theme & Platter",
                                    supportingText = "Colors, glass & background",
                                    index = 0,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Contrast,
                                    onClick = {
                                        overflowExpanded = false
                                        onOpenLookAndFeel()
                                    },
                                    modifier = Modifier.testTag("topbar_theme_button")
                                )
                                ExpressiveActionMenuItem(
                                    title = "Share & Export",
                                    supportingText = "PNG, SVG, PDF or video",
                                    index = 1,
                                    count = 2,
                                    leadingIcon = Icons.Rounded.Share,
                                    onClick = {
                                        overflowExpanded = false
                                        onOpenShare()
                                    },
                                    modifier = Modifier.testTag("topbar_share_button")
                                )
                            }
                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 1, count = 2),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Preferences")
                                ExpressiveActionMenuItem(
                                    title = "Settings",
                                    supportingText = "App & canvas controls",
                                    index = 0,
                                    count = 1,
                                    leadingIcon = Icons.Rounded.Settings,
                                    onClick = {
                                        overflowExpanded = false
                                        onOpenSettings()
                                    },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                )
                            }
                        }
                    }
                } else {
                    if (currentTab != AppDestination.AR) {
                        StitchTopBarActionButton(
                            icon = Icons.Rounded.GridOn,
                            contentDescription = "Interactive Pulli Grid & Saved Dots",
                            compact = compactHeight,
                            testTag = "topbar_dots_button",
                            onClick = onOpenDots
                        )
                    }
                    StitchTopBarActionButton(
                        icon = Icons.Rounded.Contrast,
                        contentDescription = "Theme & Platter",
                        compact = compactHeight,
                        testTag = "topbar_theme_button",
                        onClick = onOpenLookAndFeel
                    )
                    StitchTopBarActionButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = "Share and export",
                        compact = compactHeight,
                        testTag = "topbar_share_button",
                        onClick = onOpenShare
                    )
                    StitchTopBarActionButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        compact = compactHeight,
                        testTag = "topbar_settings_button",
                        onClick = onOpenSettings
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportKolamDialog(
    initialText: String,
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var payloadText by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        icon = {
            OrionPolygonBadge(
                icon = Icons.Rounded.AutoAwesome,
                polygon = MaterialShapes.Cookie6Sided,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                size = 44.dp,
                iconSize = 22.dp
            )
        },
        title = {
            Text(
                text = "Import Kolam Link or JSON",
                style = MaterialTheme.typography.titleLargeEmphasized
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a kolamstudio:// deep link or exported JSON to open it immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = payloadText,
                    onValueChange = { payloadText = it },
                    placeholder = { Text("kolamstudio://import?data=...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_payload_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(payloadText) },
                enabled = payloadText.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .m3SpringPress()
                    .testTag("import_confirm_button")
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
        }
    )
}
