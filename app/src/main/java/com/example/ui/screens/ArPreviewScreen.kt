package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppSettings
import com.example.data.CameraCaptureHelper
import com.example.data.Explore3dAreaStore
import com.example.data.PhotoShareHelper
import com.example.engine.ArDotMatrixSnapper
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.KolamDesign
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dReconstructionResult
import com.example.export.KolamRendererBitmap
import com.example.ui.KolamViewModel
import com.example.ui.components.AugmentedRealityCamera
import com.example.ui.components.DetectedSurfaceType
import com.example.ui.components.ExploreDesignThumbnail
import com.example.ui.components.ExpressiveActionMenuItem
import com.example.ui.components.ExpressiveCheckableMenuItem
import com.example.ui.components.ExpressiveMenuGroupHeader
import com.example.ui.components.PhotoEditorDialog
import com.example.ui.components.Pure3dModelPreviewAndSaveDialog
import com.example.ui.components.Pure3dPhotoPrepareDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.EmeraldAlignedDark
import com.example.ui.theme.KolamStudioTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3IconBadge
import com.example.ui.theme.M3Motion
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.StageCharcoal
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusSafe
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArPreviewScreen(
    viewModel: KolamViewModel,
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDarkTheme = LocalIsDarkTheme.current

    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val arState by viewModel.arState.collectAsStateWithLifecycle()
    val savedDesigns by viewModel.savedDesigns.collectAsStateWithLifecycle()
    val exploreEntries by viewModel.exploreEntries.collectAsStateWithLifecycle()
    val exploreLoading by viewModel.exploreLoading.collectAsStateWithLifecycle()
    val exploreImporting by viewModel.exploreImporting.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraHasFlash by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    val showSurfaceGrid = settings.arShowSurfaceGrid
    val showFloorHeightPanel = settings.arShowFloorHeightSlider
    val showStatusBanner = settings.arShowStatusBanner
    var controlsExpanded by remember { mutableStateOf(false) }
    var activeControlTab by remember { mutableStateOf(0) } // 0 = Transform, 1 = 3D Perspective
    var showAddDesignSheet by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var arCoreCaptureProvider by remember { mutableStateOf<(((Bitmap?) -> Unit) -> Unit)?>(null) }
    var arCoreCleanCaptureProvider by remember { mutableStateOf<(((Bitmap?) -> Unit) -> Unit)?>(null) }
    var selectedPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingArCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingArScanBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingArPure3dSave by remember { mutableStateOf<Triple<Pure3dReconstructionResult, Pure3dIsolationMode, String>?>(null) }
    var capturedArPhoto by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    var editingCapturedArPhoto by remember { mutableStateOf(false) }

    val selectedInstance = arState.selectedInstance
    val selectedIds = arState.effectiveSelectedIds
    val selectedCount = selectedIds.size
    val activeIsFloor3d = selectedInstance?.isFloor3d ?: true
    val activeScale = selectedInstance?.scale ?: 1.0f
    val activeRotation = selectedInstance?.rotationDeg ?: 0f
    val activeOpacity = selectedInstance?.opacity ?: 0.90f
    val activeTilt = selectedInstance?.floorTiltDeg ?: 52f
    val activeYaw = selectedInstance?.perspectiveYawDeg ?: 0f
    val activeDepth = selectedInstance?.perspectiveDepth ?: 0.62f
    val activeFloorHeightMeters = selectedInstance?.floorHeightOffsetMeters ?: 0f
    val activeLayerLabel = remember(selectedInstance, selectedCount, arState.instances) {
        when {
            selectedCount > 1 -> "$selectedCount designs selected"
            selectedInstance == null -> "None selected"
            else -> {
                val idx = arState.instances.indexOfFirst { it.id == selectedInstance.id }.coerceAtLeast(0)
                "#${idx + 1} ${selectedInstance.design.name}"
            }
        }
    }
    val activeGridStepNorm = remember(settings.dotSpacingPx) {
        ArDotMatrixSnapper.gridStepNorm(settings.dotSpacingPx)
    }
    val activeGridCoords = remember(selectedInstance?.offsetX, selectedInstance?.offsetZ, activeGridStepNorm) {
        selectedInstance?.let { inst ->
            ArDotMatrixSnapper.gridCoordinates(inst.offsetX, inst.offsetZ, activeGridStepNorm)
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            viewModel.setArCourtyardFallback(true)
            viewModel.emitMessage("Camera denied — using courtyard surface")
        } else {
            viewModel.setArCourtyardFallback(false)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setArPhotoUri(uri)
            viewModel.setArCourtyardFallback(false)
        }
    }

    // Direct camera photo capture spawning an independent AR photo instance
    val arTakePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val capturedUri = pendingArCameraUri
        pendingArCameraUri = null
        if (saved && capturedUri != null) {
            viewModel.addArPhotoFromUri(capturedUri, sourceLabel = "Camera Photo")
        }
    }

    fun startArCameraPhotoCapture() {
        runCatching {
            val (uri, _) = CameraCaptureHelper.createCaptureUri(context)
            pendingArCameraUri = uri
            arTakePictureLauncher.launch(uri)
        }.onFailure {
            pendingArCameraUri = null
            viewModel.emitMessage("Could not launch camera on this device")
        }
    }

    val arCameraImportPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            startArCameraPhotoCapture()
        } else {
            viewModel.emitMessage("Camera permission is needed to take a photo")
        }
    }

    val launchArCameraPhoto: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startArCameraPhotoCapture()
        } else {
            arCameraImportPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Zero-permission Android Photo Picker (Google Photos & Gallery)
    val arPhotoAlbumLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addArPhotoFromUri(uri, sourceLabel = "Google Photos")
        }
    }

    // Zero-permission Phone Files picker (image/*)
    val arPhotoFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addArPhotoFromUri(uri, sourceLabel = "Phone Files")
        }
    }

    val launchArPhotoAlbum: () -> Unit = {
        runCatching {
            arPhotoAlbumLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            viewModel.emitMessage("Could not open Google Photos & Gallery")
        }
    }

    val launchArPhotoFiles: () -> Unit = {
        runCatching {
            arPhotoFilesLauncher.launch(arrayOf("image/*"))
        }.onFailure {
            viewModel.emitMessage("Could not open Phone Files")
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && arState.customPhotoUri == null && !arState.useCourtyardFallback) {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(arState.customPhotoUri) {
        val uri = arState.customPhotoUri
        if (uri == null) {
            selectedPhotoBitmap = null
        } else {
            selectedPhotoBitmap = withContext(Dispatchers.IO) {
                Explore3dAreaStore.decodeOrientedBitmapFromUri(context, uri)
            }
        }
    }

    BackHandler(enabled = arState.hideUi) {
        viewModel.toggleArHideUi()
    }

    val navBottomInset = bottomNavInsetPadding.calculateBottomPadding()
    val bottomDockClearance = if (navBottomInset > 0.dp) {
        (navBottomInset - 6.dp).coerceAtLeast(10.dp)
    } else {
        10.dp
    }

    // Full-bleed AR viewport so the live camera extends seamlessly edge-to-edge with zero UI gaps
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StageCharcoal)
    ) {
        val isCompactHeight = maxHeight < 500.dp
        val compactDockPanelMaxHeight = (maxHeight * 0.34f).coerceAtLeast(96.dp)
        // 1. Full-bleed AR Camera Viewport
        AugmentedRealityCamera(
            instances = arState.instances,
            selectedInstanceId = arState.selectedInstanceId,
            selectedInstanceIds = selectedIds,
            multiSelectMode = arState.multiSelectMode,
            onSelectInstance = { viewModel.selectArInstance(it) },
            settings = settings,
            hasCameraPermission = hasCameraPermission,
            useCourtyardFallback = arState.useCourtyardFallback,
            customPhotoBitmap = selectedPhotoBitmap,
            useFrontCamera = useFrontCamera,
            torchEnabled = torchEnabled,
            showSurfaceGrid = showSurfaceGrid && !arState.hideUi,
            snapToGridEnabled = arState.snapToGridEnabled,
            showSnapGridOverlay = arState.snapToGridEnabled && !arState.hideUi,
            autoDetectEnabled = arState.autoDetectEnabled,
            surfaceLocked = arState.surfaceLocked,
            detectedSpotXNorm = arState.targetSpotXNorm,
            detectedSpotYNorm = arState.targetSpotYNorm,
            onSurfaceDetected = { viewModel.onArSurfaceDetected(it) },
            onTransformDelta = { dxNorm, dyNorm, zoomFactor, rotateDelta ->
                viewModel.applyArTransformDelta(
                    dxNorm = dxNorm,
                    dyNorm = dyNorm,
                    zoomFactor = zoomFactor,
                    rotateDeltaDeg = rotateDelta
                )
            },
            onPreviewViewReady = { previewViewRef = it },
            onCameraAvailabilityChange = { _, hasFlash -> cameraHasFlash = hasFlash },
            resetNonce = arState.arResetNonce,
            onAnchorPlaced = { instanceId, isFloor, label ->
                viewModel.onArAnchorPlaced(instanceId, isFloor, label)
            },
            onArCoreCaptureProviderReady = { arCoreCaptureProvider = it },
            onArCoreCleanCaptureProviderReady = { arCoreCleanCaptureProvider = it },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Stitch Minimal Floating Top Bar: Emerald Status Pill + Circular Surface/Reset/Menu Buttons
        if (!arState.hideUi) {
            var arMenuExpanded by remember { mutableStateOf(false) }
            val isDetected = arState.detectedSurfaceType != DetectedSurfaceType.SCANNING
            val isEmeraldLocked = !settings.arFreeOverlayMode && (
                arState.surfaceLocked ||
                    (arState.autoDetectEnabled && isDetected && arState.detectedConfidence >= 0.45f)
                )
            val surfaceLabel = if (activeIsFloor3d) "Floor" else "Wall"
            val compactStatusText = when {
                settings.arFreeOverlayMode && selectedPhotoBitmap == null && !arState.useCourtyardFallback ->
                    "Free Overlay"
                arState.surfaceLocked -> "$surfaceLabel Locked"
                showStatusBanner -> arState.detectedStatusLabel
                isDetected -> "$surfaceLabel Ready"
                else -> "Scanning $surfaceLabel…"
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ar_top_tools_row")
                ) {
                    // Left: Stitch Emerald Monospace Status Pill (tap to lock/unlock)
                    Surface(
                        onClick = { viewModel.toggleArSurfaceLock() },
                        color = if (isEmeraldLocked) {
                            colorScheme.tertiaryContainer.copy(alpha = 0.94f)
                        } else {
                            colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
                        },
                        contentColor = if (isEmeraldLocked) {
                            colorScheme.onTertiaryContainer
                        } else {
                            colorScheme.onSurface
                        },
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (isEmeraldLocked) {
                                colorScheme.tertiary.copy(alpha = 0.60f)
                            } else {
                                colorScheme.outlineVariant
                            }
                        ),
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .weight(1f, fill = false)
                            .m3SpringPress(0.97f)
                            .testTag("ar_surface_status_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = if (isEmeraldLocked) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = if (arState.surfaceLocked) "Surface locked" else "AR surface status",
                                tint = if (isEmeraldLocked) colorScheme.tertiary else StatusCaution,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = compactStatusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = RobotoMonoFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (arState.snapToGridEnabled) {
                                val snapBadgeColor = if (isDarkTheme) StatusSafe else EmeraldAlignedDark
                                Surface(
                                    color = snapBadgeColor.copy(alpha = 0.18f),
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("ar_status_snap_badge")
                                ) {
                                    Text(
                                        text = activeGridCoords?.let { (c, r) -> "$c,$r" } ?: "Grid",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = snapBadgeColor,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Right: Stitch Floating Circular Buttons (Surface Layers, Reset Anchor, Grouped Tools Menu)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { viewModel.setArFloorMode(!activeIsFloor3d) },
                            color = if (!activeIsFloor3d) colorScheme.secondaryContainer else colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                            contentColor = if (!activeIsFloor3d) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (!activeIsFloor3d) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant),
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .m3SpringPress()
                                .testTag("ar_mode_floor")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Layers,
                                    contentDescription = if (activeIsFloor3d) "Switch to wall projection" else "Switch to floor projection",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.resetArView() },
                            color = colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                            contentColor = colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant),
                            tonalElevation = 3.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .m3SpringPress()
                                .testTag("ar_reset_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset AR anchor",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Box {
                            Surface(
                                onClick = { arMenuExpanded = true },
                                color = colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                                contentColor = colorScheme.onSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                                tonalElevation = 3.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("ar_tools_menu_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "AR camera & studio tools",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            DropdownMenuPopup(
                                expanded = arMenuExpanded,
                                onDismissRequest = { arMenuExpanded = false }
                            ) {
                                // Group 0: Camera & Backdrop
                                val hasCamSwitch = hasCameraPermission && !arState.useCourtyardFallback && selectedPhotoBitmap == null
                                val hasFlash = cameraHasFlash && !useFrontCamera && !arState.useCourtyardFallback && selectedPhotoBitmap == null
                                val cameraGroupCount = 3 + (if (hasCamSwitch) 1 else 0) + (if (hasFlash) 1 else 0)
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 3),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("Camera & Surface")
                                    var g0Idx = 0
                                    ExpressiveCheckableMenuItem(
                                        title = if (activeIsFloor3d) "Floor Plane (Active)" else "Wall Plane (Active)",
                                        checked = !activeIsFloor3d,
                                        index = g0Idx++,
                                        count = cameraGroupCount,
                                        leadingIcon = Icons.Rounded.Layers,
                                        onCheckedChange = {
                                            viewModel.setArFloorMode(!activeIsFloor3d)
                                            arMenuExpanded = false
                                        }
                                    )
                                    ExpressiveCheckableMenuItem(
                                        title = if (arState.useCourtyardFallback) "Courtyard Mode" else "Live Camera",
                                        checked = arState.useCourtyardFallback,
                                        index = g0Idx++,
                                        count = cameraGroupCount,
                                        leadingIcon = if (arState.useCourtyardFallback) Icons.Rounded.Landscape else Icons.Rounded.CameraAlt,
                                        onCheckedChange = {
                                            if (hasCameraPermission && !arState.useCourtyardFallback && arState.customPhotoUri == null) {
                                                viewModel.setArCourtyardFallback(true)
                                            } else if (hasCameraPermission) {
                                                viewModel.setArCourtyardFallback(false)
                                                viewModel.setArPhotoUri(null)
                                            } else {
                                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                            arMenuExpanded = false
                                        }
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "Pick Photo Backdrop",
                                        index = g0Idx++,
                                        count = cameraGroupCount,
                                        leadingIcon = Icons.Rounded.PhotoLibrary,
                                        onClick = {
                                            arMenuExpanded = false
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    )
                                    if (hasCamSwitch) {
                                        ExpressiveCheckableMenuItem(
                                            title = "Front Camera",
                                            checked = useFrontCamera,
                                            index = g0Idx++,
                                            count = cameraGroupCount,
                                            leadingIcon = Icons.Rounded.Cameraswitch,
                                            onCheckedChange = {
                                                useFrontCamera = !useFrontCamera
                                                if (useFrontCamera) torchEnabled = false
                                                arMenuExpanded = false
                                            }
                                        )
                                    }
                                    if (hasFlash) {
                                        ExpressiveCheckableMenuItem(
                                            title = "Flashlight",
                                            checked = torchEnabled,
                                            index = g0Idx++,
                                            count = cameraGroupCount,
                                            leadingIcon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                            onCheckedChange = {
                                                torchEnabled = !torchEnabled
                                                arMenuExpanded = false
                                            }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                // Group 1: Studio & 3D
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 1, count = 3),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveMenuGroupHeader("3D & Studio")
                                    ExpressiveActionMenuItem(
                                        title = "3D Photo Scan",
                                        index = 0,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.CameraAlt,
                                        onClick = {
                                            arMenuExpanded = false
                                            viewModel.hapticDoubleClick()
                                            val cleanProvider = arCoreCleanCaptureProvider
                                            if (cleanProvider != null &&
                                                selectedPhotoBitmap == null &&
                                                !arState.useCourtyardFallback &&
                                                !useFrontCamera
                                            ) {
                                                cleanProvider { cleanFrame ->
                                                    if (cleanFrame != null) {
                                                        pendingArScanBitmap = cleanFrame
                                                    } else {
                                                        viewModel.emitMessage("Could not capture clean frame for 3D Scan")
                                                    }
                                                }
                                            } else {
                                                val cleanBmp = selectedPhotoBitmap?.let { src ->
                                                    src.copy(src.config ?: Bitmap.Config.ARGB_8888, false)
                                                } ?: previewViewRef?.bitmap
                                                    ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_terracotta_courtyard)
                                                if (cleanBmp != null) {
                                                    pendingArScanBitmap = cleanBmp
                                                } else {
                                                    viewModel.emitMessage("Could not capture clean frame for 3D Scan")
                                                }
                                            }
                                        }
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "3D Perspective Sliders",
                                        index = 1,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.ViewInAr,
                                        onClick = {
                                            arMenuExpanded = false
                                            activeControlTab = 1
                                            controlsExpanded = true
                                        }
                                    )
                                    ExpressiveActionMenuItem(
                                        title = "AR & Camera Settings",
                                        index = 2,
                                        count = 3,
                                        leadingIcon = Icons.Rounded.Settings,
                                        onClick = {
                                            arMenuExpanded = false
                                            viewModel.openArCameraSettings()
                                        }
                                    )
                                }

                                Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                                // Group 2: Viewport
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 2, count = 3),
                                    containerColor = MenuDefaults.groupStandardContainerColor
                                ) {
                                    ExpressiveActionMenuItem(
                                        title = "Hide AR Controls",
                                        index = 0,
                                        count = 1,
                                        leadingIcon = Icons.Rounded.VisibilityOff,
                                        onClick = {
                                            arMenuExpanded = false
                                            viewModel.toggleArHideUi()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = arState.instances.size > 1 || selectedIds.isEmpty(),
                    enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                    exit = M3Motion.panelExit(motionScheme, Alignment.Top),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ArInstanceLayerStrip(
                        instances = arState.instances,
                        selectedInstanceIds = selectedIds,
                        multiSelectMode = arState.multiSelectMode,
                        onSelectInstance = { viewModel.selectArInstance(it) },
                        onToggleInstanceSelection = { viewModel.toggleArInstanceSelection(it) },
                        onToggleMultiSelectMode = { viewModel.toggleArMultiSelectMode() },
                        onSelectAll = { viewModel.selectAllArInstances() },
                        onDuplicateSelected = { viewModel.duplicateSelectedArInstance() },
                        onRemoveInstance = { viewModel.removeArInstance(it) }
                    )
                }
            }
        }

        // 3. Right-edge Floor Height Vertical Slider
        androidx.compose.animation.AnimatedVisibility(
            visible = !arState.hideUi && showFloorHeightPanel,
            enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInHorizontally(motionScheme.defaultSpatialSpec()) { it / 2 },
            exit = fadeOut(motionScheme.fastEffectsSpec()) + slideOutHorizontally(motionScheme.fastSpatialSpec()) { it / 2 },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
        ) {
            ArFloorHeightControl(
                floorHeightOffsetMeters = activeFloorHeightMeters,
                enabled = selectedCount > 0,
                instanceBadge = when {
                    selectedCount > 1 -> "${selectedCount}×"
                    selectedInstance != null -> {
                        val idx = arState.instances.indexOfFirst { it.id == selectedInstance.id }.coerceAtLeast(0)
                        "#${idx + 1}"
                    }
                    else -> null
                },
                onHeightChange = { viewModel.setArFloorHeightOffset(it) },
                onNudgeHeight = { viewModel.nudgeArFloorHeightOffset(it) },
                onResetHeight = { viewModel.resetArFloorHeightOffset() }
            )
        }

        // 4. Floating Show UI Pill when AR Hide UI focus mode is active
        if (arState.hideUi) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
            ) {
                ArIconCircleButton(
                    icon = Icons.Rounded.Visibility,
                    contentDescription = "Show AR controls",
                    active = true,
                    testTag = "ar_show_ui",
                    onClick = { viewModel.toggleArHideUi() }
                )
            }
        }

        // 5. Floating Bottom AR Controls Dock (seamless above floating nav dock, zero dead-space gap)
        if (!arState.hideUi) {
            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(bottom = if (isCompactHeight) 4.dp else bottomDockClearance)
                    .padding(horizontal = 10.dp)
            ) {
                Surface(
                    color = colorScheme.surfaceContainerLow.copy(alpha = 0.95f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.85f)),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .widthIn(max = if (isCompactHeight) 720.dp else 600.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 5.dp else 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (isCompactHeight) 6.dp else 10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = controlsExpanded,
                            enter = M3Motion.panelEnter(motionScheme, Alignment.Bottom),
                            exit = M3Motion.panelExit(motionScheme, Alignment.Bottom)
                        ) {
                            Surface(
                                color = colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ar_primary_transform_row")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isCompactHeight) {
                                                Modifier
                                                    .heightIn(max = compactDockPanelMaxHeight)
                                                    .verticalScroll(rememberScrollState())
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 6.dp else 10.dp)
                                ) {
                                    if (selectedInstance == null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "No design selected — tap a placed design",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp)
                                            )
                                            arState.instances.firstOrNull()?.let { first ->
                                                Button(
                                                    onClick = { viewModel.selectArInstance(first.id) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("ar_reselect_first_button")
                                                ) {
                                                    Text(
                                                        text = "Select #1",
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Editing $activeLayerLabel",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = colorScheme.secondaryContainer,
                                                contentColor = colorScheme.onSecondaryContainer,
                                                shape = MaterialTheme.shapes.medium,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .m3SpringPress(0.95f)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .clickable { viewModel.duplicateSelectedArInstance() }
                                                    .testTag("ar_duplicate_selected_button")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Duplicate selected design",
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = "Dup",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = colorScheme.surfaceContainerHigh,
                                                contentColor = colorScheme.onSurfaceVariant,
                                                shape = MaterialTheme.shapes.medium,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .m3SpringPress(0.95f)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .clickable { viewModel.selectArInstance(null) }
                                                    .testTag("ar_deselect_button")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp)
                                                ) {
                                                    Text(
                                                        text = "Deselect",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))

                                        val arTabTransform = M3Motion.expressiveScreenTransform(motionScheme)
                                        AnimatedContent(
                                            targetState = activeControlTab,
                                            transitionSpec = { arTabTransform },
                                            label = "ar_control_tab_content"
                                        ) { tabIdx ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (tabIdx == 0) {
                                                    ArSliderRow("Rotate", "${activeRotation.roundToInt()}°", activeRotation, 0f..360f) {
                                                        viewModel.setArRotation(it)
                                                    }
                                                    ArSliderRow("Scale", "${(activeScale * 100).roundToInt()}%", activeScale, 0.25f..2.0f) {
                                                        viewModel.setArScale(it)
                                                    }
                                                    ArSliderRow("Opacity", "${(activeOpacity * 100).roundToInt()}%", activeOpacity, 0.30f..1.0f) {
                                                        viewModel.setArOpacity(it)
                                                    }
                                                } else {
                                                    ArSliderRow("Tilt X", "${activeTilt.roundToInt()}°", activeTilt, -75f..75f) {
                                                        viewModel.setArTilt(it)
                                                    }
                                                    ArSliderRow("Angle Y", "${activeYaw.roundToInt()}°", activeYaw, -65f..65f) {
                                                        viewModel.setArPerspectiveYaw(it)
                                                    }
                                                    ArSliderRow("Depth", "${(activeDepth * 100).roundToInt()}%", activeDepth, 0f..1f) {
                                                        viewModel.setArPerspectiveDepth(it)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Stitch Quick Transform Row: Scale Pill | Rotate Pill | Inline Opacity Slider | Lock Circle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ar_secondary_utility_row")
                        ) {
                            Surface(
                                onClick = {
                                    if (controlsExpanded && activeControlTab == 0) {
                                        controlsExpanded = false
                                    } else {
                                        activeControlTab = 0
                                        controlsExpanded = true
                                    }
                                },
                                color = if (controlsExpanded && activeControlTab == 0) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                                contentColor = if (controlsExpanded && activeControlTab == 0) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (controlsExpanded && activeControlTab == 0) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .m3SpringPress()
                                    .testTag("ar_tab_transform")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomOutMap,
                                        contentDescription = "Scale projection",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1fx", activeScale),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (controlsExpanded && activeControlTab == 1) {
                                        controlsExpanded = false
                                    } else {
                                        activeControlTab = 1
                                        controlsExpanded = true
                                    }
                                },
                                color = if (controlsExpanded && activeControlTab == 1) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                                contentColor = if (controlsExpanded && activeControlTab == 1) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (controlsExpanded && activeControlTab == 1) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .m3SpringPress()
                                    .testTag("ar_tab_perspective")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RotateRight,
                                        contentDescription = "Rotate & 3D tilt projection",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${activeRotation.roundToInt()}°",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = RobotoMonoFontFamily,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Opacity,
                                    contentDescription = "Kolam chalk opacity",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Slider(
                                    value = activeOpacity,
                                    onValueChange = { viewModel.setArOpacity(it) },
                                    valueRange = 0.30f..1.0f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorScheme.primary,
                                        activeTrackColor = colorScheme.primary,
                                        inactiveTrackColor = colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Surface(
                                onClick = { viewModel.toggleArSurfaceLock() },
                                color = if (arState.surfaceLocked) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                                contentColor = if (arState.surfaceLocked) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (arState.surfaceLocked) colorScheme.primary.copy(alpha = 0.45f) else colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .m3SpringPress()
                                    .testTag("ar_surface_lock_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (arState.surfaceLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = if (arState.surfaceLocked) "Unlock floor anchor" else "Lock floor anchor",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Stitch Primary Action Row: Add Layer Pill + Prominent Amber Capture Photo Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ar_primary_action_row")
                        ) {
                            Surface(
                                onClick = {
                                    viewModel.loadExploreCatalogIfNeeded()
                                    showAddDesignSheet = true
                                },
                                color = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .heightIn(min = 46.dp)
                                    .m3SpringPress()
                                    .testTag("ar_add_design_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add another Kolam or photo design to AR",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (arState.instances.size <= 1) "Add" else "Add (${arState.instances.size})",
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.hapticDoubleClick()
                                    val liveArCoreCapture = arCoreCaptureProvider
                                    if (liveArCoreCapture != null &&
                                        selectedPhotoBitmap == null &&
                                        !arState.useCourtyardFallback &&
                                        !useFrontCamera
                                    ) {
                                        liveArCoreCapture { captured ->
                                            if (captured == null) {
                                                viewModel.emitMessage("Could not capture AR frame")
                                            } else {
                                                scope.launch {
                                                    val title = "${design.name}_AR"
                                                    val (outputBmp, savedUri) = withContext(Dispatchers.IO) {
                                                        val out = if (settings.watermarkEnabled) {
                                                            KolamRendererBitmap.applyBrandWatermarkToBitmap(
                                                                captured,
                                                                settings.resolvedShareWatermark
                                                            )
                                                        } else {
                                                            captured
                                                        }
                                                        val uri = KolamRendererBitmap.saveBitmapToPhotos(
                                                            context,
                                                            out,
                                                            title
                                                        )
                                                        if (out !== captured) captured.recycle()
                                                        out to uri
                                                    }
                                                    capturedArPhoto?.first?.let { prev ->
                                                        if (!prev.isRecycled && prev !== outputBmp) prev.recycle()
                                                    }
                                                    capturedArPhoto = outputBmp to title
                                                    if (savedUri != null) {
                                                        viewModel.emitMessage("Captured & saved — edit or share below")
                                                    } else {
                                                        viewModel.emitMessage("Captured AR photo — edit or share below")
                                                    }
                                                }
                                            }
                                        }
                                        return@Button
                                    }

                                    val bgBitmap = selectedPhotoBitmap
                                        ?: previewViewRef?.bitmap
                                        ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_terracotta_courtyard)

                                    scope.launch {
                                        val title = "${design.name}_AR"
                                        val (composite, savedUri) = withContext(Dispatchers.Default) {
                                            val out = KolamRendererBitmap.renderArCompositeBitmap(
                                                background = bgBitmap,
                                                settings = settings,
                                                instances = arState.instances
                                            )
                                            val uri = KolamRendererBitmap.saveBitmapToPhotos(context, out, title)
                                            out to uri
                                        }
                                        capturedArPhoto?.first?.let { prev ->
                                            if (!prev.isRecycled && prev !== composite) prev.recycle()
                                        }
                                        capturedArPhoto = composite to title
                                        if (savedUri != null) {
                                            viewModel.emitMessage("Captured & saved — edit or share below")
                                        } else {
                                            viewModel.emitMessage("Captured AR photo — edit or share below")
                                        }
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .m3SpringPress()
                                    .testTag("ar_capture_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Capture AR snapshot",
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Capture Photo",
                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDesignSheet) {
        AddArDesignPickerSheet(
            activeDesign = design,
            savedDesigns = savedDesigns,
            exploreEntries = exploreEntries,
            exploreLoading = exploreLoading,
            settings = settings,
            onAddDesign = { chosen, overlayPath ->
                viewModel.addArDesignInstance(chosen, overlayImagePath = overlayPath)
                showAddDesignSheet = false
            },
            onTakePhoto = {
                showAddDesignSheet = false
                launchArCameraPhoto()
            },
            onPickPhotoFromAlbum = {
                showAddDesignSheet = false
                launchArPhotoAlbum()
            },
            onPickPhotoFromFiles = {
                showAddDesignSheet = false
                launchArPhotoFiles()
            },
            onDismiss = { showAddDesignSheet = false }
        )
    }

    capturedArPhoto?.let { (bmp, photoTitle) ->
        if (!editingCapturedArPhoto && !bmp.isRecycled) {
            val reviewSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = {
                    capturedArPhoto = null
                },
                sheetState = reviewSheetState,
                sheetMaxWidth = 640.dp,
                containerColor = colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .padding(bottom = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.CameraAlt,
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo Captured",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Saved to Pictures/Kolam Studio · Ready to edit or share",
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val previewImg = remember(bmp) {
                        if (!bmp.isRecycled) bmp.asImageBitmap() else null
                    }
                    if (previewImg != null) {
                        Surface(
                            color = colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .aspectRatio(
                                    (previewImg.width.toFloat() / previewImg.height.toFloat().coerceAtLeast(1f))
                                        .coerceIn(0.6f, 1.8f)
                                )
                        ) {
                            Image(
                                bitmap = previewImg,
                                contentDescription = "Captured AR photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = { editingCapturedArPhoto = true },
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .m3SpringPress()
                                .testTag("ar_captured_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Edit captured AR photo",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        PhotoShareHelper.shareBitmap(
                                            context = context,
                                            bitmap = bmp,
                                            title = photoTitle,
                                            applyWatermark = false,
                                            watermarkName = settings.resolvedShareWatermark
                                        )
                                    }
                                    if (!ok) {
                                        viewModel.emitMessage("Could not share captured photo")
                                    }
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .m3SpringPress()
                                .testTag("ar_captured_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share captured AR photo",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Share Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            viewModel.saveEditedPhotoToExplore(
                                editedBitmap = bmp,
                                title = photoTitle.replace("_", " "),
                                category = ExploreCategory.IMPORTED,
                                sourceType = ExploreUploadSource.CAMERA
                            )
                        },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colorScheme.secondaryContainer,
                            contentColor = colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .m3SpringPress()
                            .testTag("ar_captured_save_explore_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Save captured photo to Explore",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Save to Explore", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        }
    }

    if (editingCapturedArPhoto) {
        val target = capturedArPhoto
        if (target != null && !target.first.isRecycled) {
            PhotoEditorDialog(
                title = target.second.replace("_", " "),
                settings = settings,
                sourceBitmap = target.first,
                defaultWatermark = false,
                primarySaveLabel = "Save",
                onSaveEdited = { editedBitmap, _ ->
                    scope.launch {
                        val savedUri = withContext(Dispatchers.IO) {
                            KolamRendererBitmap.saveBitmapToPhotos(
                                context,
                                editedBitmap,
                                "${target.second}_edited"
                            )
                        }
                        if (!target.first.isRecycled && target.first !== editedBitmap) {
                            target.first.recycle()
                        }
                        capturedArPhoto = editedBitmap to target.second
                        editingCapturedArPhoto = false
                        viewModel.emitMessage(
                            if (savedUri != null) "Saved edited AR photo to Pictures/Kolam Studio"
                            else "Applied photo edits"
                        )
                    }
                },
                onSaveToExplore = { editedBitmap ->
                    viewModel.saveEditedPhotoToExplore(
                        editedBitmap = editedBitmap,
                        title = target.second.replace("_", " "),
                        category = ExploreCategory.IMPORTED,
                        sourceType = ExploreUploadSource.CAMERA
                    ) {
                        editedBitmap.recycle()
                    }
                },
                onShowMessage = { viewModel.emitMessage(it) },
                onDismiss = { editingCapturedArPhoto = false }
            )
        } else {
            editingCapturedArPhoto = false
        }
    }

    pendingArScanBitmap?.let { cleanScanBmp ->
        if (pendingArPure3dSave == null) {
            Pure3dPhotoPrepareDialog(
                sourceBitmap = cleanScanBmp,
                suggestedTitle = "AR 3D Scan",
                onModelBuilt = { result, isoMode, title ->
                    pendingArPure3dSave = Triple(result, isoMode, title)
                },
                onDismiss = {
                    pendingArScanBitmap = null
                }
            )
        }
    }

    pendingArPure3dSave?.let { (result, initialIsoMode, suggestedTitle) ->
        Pure3dModelPreviewAndSaveDialog(
            reconstruction = result,
            initialTitle = suggestedTitle,
            initialIsolationMode = initialIsoMode,
            isSaving = exploreImporting,
            onSaveToExplore = { finalTitle, category, isolationMode, depthScale ->
                viewModel.saveExplorePure3dModel(
                    title = finalTitle,
                    category = category,
                    isolatedBitmap = result.isolatedBitmap,
                    rawBitmap = result.rawBitmap,
                    meshData = result.meshData,
                    isolationMode = isolationMode,
                    depthScale = depthScale
                ) { success ->
                    if (success) {
                        pendingArPure3dSave = null
                        pendingArScanBitmap = null
                    }
                }
            },
            onDismiss = {
                pendingArPure3dSave = null
                pendingArScanBitmap = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArInstanceLayerStrip(
    instances: List<com.example.ui.ArDesignInstance>,
    selectedInstanceIds: Set<String>,
    multiSelectMode: Boolean,
    onSelectInstance: (String?) -> Unit,
    onToggleInstanceSelection: (String) -> Unit,
    onToggleMultiSelectMode: () -> Unit,
    onSelectAll: () -> Unit,
    onDuplicateSelected: () -> Unit,
    onRemoveInstance: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isMultiActive = multiSelectMode || selectedInstanceIds.size > 1
    val allSelected = instances.size > 1 && selectedInstanceIds.size == instances.size

    Surface(
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(
            width = if (isMultiActive) 1.2.dp else 1.dp,
            color = if (isMultiActive) colorScheme.primary.copy(alpha = 0.65f) else colorScheme.outlineVariant
        ),
        modifier = modifier.testTag("ar_layer_strip")
    ) {
        LazyRow(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            item(key = "layers_icon") {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "Placed AR designs",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (instances.size > 1) {
                item(key = "multi_select_toggle") {
                    val multiBg by animateColorAsState(
                        targetValue = if (isMultiActive) colorScheme.tertiaryContainer else colorScheme.surfaceContainer,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "ar_multi_bg"
                    )
                    val multiFg by animateColorAsState(
                        targetValue = if (isMultiActive) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "ar_multi_fg"
                    )
                    Surface(
                        color = multiBg,
                        contentColor = multiFg,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = if (isMultiActive) 1.2.dp else 0.8.dp,
                            color = if (isMultiActive) colorScheme.tertiary else colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress(0.95f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onToggleMultiSelectMode)
                            .testTag("ar_multi_select_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = if (isMultiActive) "Disable multi-select" else "Select 2 or more AR elements",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (selectedInstanceIds.size > 1) "${selectedInstanceIds.size} Sel" else "Multi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                item(key = "select_all_toggle") {
                    Surface(
                        color = if (allSelected) colorScheme.primaryContainer else colorScheme.surfaceContainer,
                        contentColor = if (allSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = if (allSelected) 1.2.dp else 0.8.dp,
                            color = if (allSelected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress(0.95f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                if (allSelected) {
                                    onSelectInstance(null)
                                } else {
                                    onSelectAll()
                                }
                            }
                            .testTag("ar_select_all_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = if (allSelected) "Deselect all AR elements" else "Select all AR elements",
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (allSelected) "Clear" else "All",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            lazyRowItemsIndexed(instances, key = { _, inst -> inst.id }) { idx, inst ->
                val isSelected = inst.id in selectedInstanceIds
                val heightSuffix = if (abs(inst.floorHeightOffsetMeters) >= 0.005f) {
                    val cm = (inst.floorHeightOffsetMeters * 100f).roundToInt()
                    val sign = if (cm > 0) "+" else ""
                    " · ${sign}${cm}cm"
                } else {
                    ""
                }
                ArLayerChip(
                    label = "#${idx + 1} ${inst.design.name}$heightSuffix",
                    isPhoto = inst.overlayImagePath != null,
                    selected = isSelected,
                    multiSelectActive = isMultiActive,
                    onSelect = {
                        if (isMultiActive) {
                            onToggleInstanceSelection(inst.id)
                        } else if (isSelected && instances.size > 1) {
                            onSelectInstance(null)
                        } else {
                            onSelectInstance(inst.id)
                        }
                    },
                    onToggleMultiAdd = if (instances.size > 1 && !isMultiActive && !isSelected) {
                        { onToggleInstanceSelection(inst.id) }
                    } else {
                        null
                    },
                    onRemove = if (instances.size > 1) {
                        { onRemoveInstance(inst.id) }
                    } else {
                        null
                    },
                    testTag = "ar_layer_${inst.id}"
                )
            }
            if (selectedInstanceIds.isNotEmpty()) {
                item(key = "dup_selected") {
                    Surface(
                        color = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress(0.95f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onDuplicateSelected)
                            .testTag("ar_strip_duplicate")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Duplicate selected AR designs",
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (selectedInstanceIds.size > 1) "Dup ${selectedInstanceIds.size}" else "Dup",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArFloorHeightControl(
    floorHeightOffsetMeters: Float,
    enabled: Boolean,
    instanceBadge: String?,
    onHeightChange: (Float) -> Unit,
    onNudgeHeight: (Float) -> Unit,
    onResetHeight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val clampedMeters = floorHeightOffsetMeters.coerceIn(-0.50f, 0.50f)
    val cmValue = clampedMeters * 100f
    val isNonZero = abs(clampedMeters) >= 0.004f
    val cmText = remember(cmValue) {
        val sign = if (cmValue > 0.05f) "+" else ""
        String.format(Locale.US, "%s%.1f cm", sign, cmValue)
    }
    val metersText = remember(clampedMeters) {
        val sign = if (clampedMeters > 0.004f) "+" else ""
        String.format(Locale.US, "%s%.2f m", sign, clampedMeters)
    }

    val startInteractionSource = remember { MutableInteractionSource() }
    val endInteractionSource = remember { MutableInteractionSource() }
    val activeRange = remember(clampedMeters) {
        if (clampedMeters >= 0f) 0f..clampedMeters else clampedMeters..0f
    }
    val sliderColors = SliderDefaults.colors(
        thumbColor = colorScheme.primary,
        activeTrackColor = colorScheme.primary,
        inactiveTrackColor = colorScheme.surfaceContainerHighest,
        activeTickColor = colorScheme.onPrimary.copy(alpha = 0.65f),
        inactiveTickColor = colorScheme.outline.copy(alpha = 0.45f)
    )

    Surface(
        color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        contentColor = colorScheme.onSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isNonZero && enabled) colorScheme.primary.copy(alpha = 0.7f) else colorScheme.outlineVariant
        ),
        tonalElevation = 4.dp,
        modifier = modifier
            .width(76.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .testTag("ar_floor_height_control")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Height,
                contentDescription = "Adjust Floor Height",
                tint = if (isNonZero && enabled) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (instanceBadge != null) "Floor $instanceBadge" else "Floor",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Surface(
                color = if (isNonZero && enabled) colorScheme.primaryContainer else colorScheme.surfaceContainer,
                contentColor = if (isNonZero && enabled) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (enabled) cmText else "Select",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("ar_floor_height_cm_readout")
                    )
                    if (enabled) {
                        Text(
                            text = metersText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNonZero) colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            FilledTonalIconButton(
                onClick = { onNudgeHeight(0.01f) },
                enabled = enabled && clampedMeters < 0.50f,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .size(48.dp)
                    .m3SpringPress(0.95f, enabled = enabled)
                    .testTag("ar_floor_height_plus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Raise floor height by 1 cm",
                    modifier = Modifier.size(20.dp)
                )
            }

            // Vertical RangeSlider with simple CustomComponents (custom start/end thumbs + custom track)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(52.dp)
                    .height(182.dp)
            ) {
                RangeSlider(
                    value = activeRange,
                    onValueChange = { nextRange ->
                        val nextMeters = when {
                            clampedMeters >= 0f && nextRange.start < -0.002f -> nextRange.start
                            clampedMeters < 0f && nextRange.endInclusive > 0.002f -> nextRange.endInclusive
                            clampedMeters >= 0f -> nextRange.endInclusive
                            else -> nextRange.start
                        }
                        onHeightChange(nextMeters.coerceIn(-0.50f, 0.50f))
                    },
                    valueRange = -0.50f..0.50f,
                    enabled = enabled,
                    startInteractionSource = startInteractionSource,
                    endInteractionSource = endInteractionSource,
                    colors = sliderColors,
                    startThumb = {
                        if (clampedMeters < -0.004f) {
                            ArFloorElevationThumb(
                                enabled = enabled,
                                active = true,
                                isAnchor = false
                            )
                        } else if (clampedMeters > 0.004f) {
                            ArFloorElevationThumb(
                                enabled = enabled,
                                active = false,
                                isAnchor = true
                            )
                        } else {
                            // Centered at 0 cm: keep start thumb minimal so end thumb renders cleanly alone
                            Box(modifier = Modifier.size(4.dp))
                        }
                    },
                    endThumb = {
                        if (clampedMeters < -0.004f) {
                            ArFloorElevationThumb(
                                enabled = enabled,
                                active = false,
                                isAnchor = true
                            )
                        } else {
                            ArFloorElevationThumb(
                                enabled = enabled,
                                active = isNonZero,
                                isAnchor = false
                            )
                        }
                    },
                    track = { rangeSliderState ->
                        SliderDefaults.Track(
                            rangeSliderState = rangeSliderState,
                            enabled = enabled,
                            colors = sliderColors,
                            drawStopIndicator = null,
                            modifier = Modifier.height(10.dp)
                        )
                    },
                    modifier = Modifier
                        .graphicsLayer {
                            rotationZ = 270f
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(
                                Constraints(
                                    minWidth = constraints.minHeight,
                                    maxWidth = constraints.maxHeight,
                                    minHeight = constraints.minWidth,
                                    maxHeight = constraints.maxWidth
                                )
                            )
                            layout(placeable.height, placeable.width) {
                                placeable.place(-placeable.width, 0)
                            }
                        }
                        .width(178.dp)
                        .height(48.dp)
                        .testTag("ar_floor_height_slider")
                )
            }

            FilledTonalIconButton(
                onClick = { onNudgeHeight(-0.01f) },
                enabled = enabled && clampedMeters > -0.50f,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .size(48.dp)
                    .m3SpringPress(0.95f, enabled = enabled)
                    .testTag("ar_floor_height_minus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Lower floor height by 1 cm",
                    modifier = Modifier.size(20.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onResetHeight,
                enabled = enabled && isNonZero,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colorScheme.surfaceContainer,
                    contentColor = colorScheme.primary
                ),
                modifier = Modifier
                    .size(48.dp)
                    .m3SpringPress(0.95f, enabled = enabled && isNonZero)
                    .testTag("ar_floor_height_reset")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset floor height to 0.0 cm",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "0.0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ArFloorElevationThumb(
    enabled: Boolean,
    active: Boolean,
    isAnchor: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    if (isAnchor) {
        // Simple crisp baseline marker at 0.0 cm floor reference
        Surface(
            color = if (enabled) scheme.secondary else scheme.outlineVariant,
            shape = CircleShape,
            border = BorderStroke(1.5.dp, scheme.surfaceContainerHigh),
            modifier = Modifier
                .width(6.dp)
                .height(22.dp)
        ) {}
    } else {
        // Simple expressive pill thumb for active floor elevation handle
        Surface(
            color = when {
                !enabled -> scheme.outlineVariant
                active -> scheme.primary
                else -> scheme.secondaryContainer
            },
            contentColor = when {
                !enabled -> scheme.onSurfaceVariant
                active -> scheme.onPrimary
                else -> scheme.onSecondaryContainer
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, scheme.surfaceContainerHigh),
            shadowElevation = if (enabled) 2.dp else 0.dp,
            modifier = Modifier
                .width(16.dp)
                .height(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Height,
                    contentDescription = null,
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer { rotationZ = 90f }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AddArDesignPickerSheet(
    activeDesign: KolamDesign,
    savedDesigns: List<KolamDesign>,
    exploreEntries: List<ExploreKolamEntry>,
    exploreLoading: Boolean,
    settings: AppSettings,
    onAddDesign: (KolamDesign, String?) -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhotoFromAlbum: () -> Unit,
    onPickPhotoFromFiles: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sourceTab by remember { mutableStateOf(0) } // 0 = Saved, 1 = Explore, 2 = Import

    val previewSurface = colorScheme.surfaceContainerLowest
    val paletteColors = settings.strokeColorsForSurface(previewSurface)
    val dotColor = settings.dotColorForSurface(previewSurface)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                M3IconBadge(
                    icon = Icons.Rounded.ViewInAr,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Design to AR",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Place a Kolam, take a photo, or import from Google Photos",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .m3SpringPress()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onAddDesign(activeDesign, null) }
                        .testTag("ar_picker_duplicate_active")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate active Kolam in AR",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Duplicate",
                            style = MaterialTheme.typography.labelMediumEmphasized
                        )
                    }
                }
            }

            val tabs = listOf(
                "Saved (${savedDesigns.size})" to "ar_picker_tab_saved",
                "Explore (${exploreEntries.size})" to "ar_picker_tab_explore",
                "Import" to "ar_picker_tab_import"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { idx, (label, tag) ->
                    val isSelected = sourceTab == idx
                    val segShape = rememberAnimatedSegmentedHorizontalShape(idx, tabs.size, isSelected)
                    val segBg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "ar_picker_tab_bg_$idx"
                    )
                    val segFg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "ar_picker_tab_fg_$idx"
                    )
                    Surface(
                        color = segBg,
                        contentColor = segFg,
                        shape = segShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .m3SpringPress()
                            .clip(segShape)
                            .clickable { sourceTab = idx }
                            .testTag(tag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (sourceTab == 2) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val cameraShape = segmentedVerticalShape(index = 0, count = 3)
                    Surface(
                        color = colorScheme.surfaceContainer,
                        shape = cameraShape,
                        border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .m3SpringPress(0.97f)
                            .clip(cameraShape)
                            .clickable(onClick = onTakePhoto)
                            .testTag("ar_picker_camera_photo")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            M3IconBadge(
                                icon = Icons.Rounded.CameraAlt,
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Take Photo (Camera)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Capture a new photo directly to place in AR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val albumShape = segmentedVerticalShape(index = 1, count = 3)
                    Surface(
                        color = colorScheme.surfaceContainer,
                        shape = albumShape,
                        border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .m3SpringPress(0.97f)
                            .clip(albumShape)
                            .clickable(onClick = onPickPhotoFromAlbum)
                            .testTag("ar_picker_photo_album")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            M3IconBadge(
                                icon = Icons.Rounded.Collections,
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Photos & Gallery",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Pick an image from Google Photos or device gallery",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val filesShape = segmentedVerticalShape(index = 2, count = 3)
                    Surface(
                        color = colorScheme.surfaceContainer,
                        shape = filesShape,
                        border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .m3SpringPress(0.97f)
                            .clip(filesShape)
                            .clickable(onClick = onPickPhotoFromFiles)
                            .testTag("ar_picker_phone_files")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            M3IconBadge(
                                icon = Icons.Rounded.FolderOpen,
                                containerColor = colorScheme.tertiaryContainer,
                                contentColor = colorScheme.onTertiaryContainer,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Phone Files",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "Choose an image file from device storage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (sourceTab == 1 && exploreLoading && exploreEntries.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    CircularWavyProgressIndicator(color = colorScheme.primary)
                }
            } else {
                val itemsList: List<Triple<String, KolamDesign, String?>> = remember(sourceTab, savedDesigns, exploreEntries) {
                    if (sourceTab == 0) {
                        savedDesigns.map { Triple(it.name, it, null) }
                    } else {
                        exploreEntries.map { Triple(it.title, it.design, it.localImagePath) }
                    }
                }
                if (itemsList.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        Text(
                            text = "No designs available yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        itemsIndexed(itemsList, key = { i, it -> "${it.second.id}_${it.first}_$i" }) { _, (title, itemDesign, imagePath) ->
                            Surface(
                                color = colorScheme.surfaceContainer,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(0.8.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .m3SpringPress(0.96f)
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable { onAddDesign(itemDesign, imagePath) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(previewSurface)
                                            .padding(6.dp)
                                    ) {
                                        ExploreDesignThumbnail(
                                            design = itemDesign,
                                            localImagePath = imagePath,
                                            title = title,
                                            showDots = settings.showDots,
                                            dotShape = settings.dotShape,
                                            paletteColors = paletteColors,
                                            dotColor = dotColor,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun ArLayerChip(
    label: String,
    isPhoto: Boolean = false,
    selected: Boolean,
    multiSelectActive: Boolean = false,
    onSelect: () -> Unit,
    onToggleMultiAdd: (() -> Unit)? = null,
    onRemove: (() -> Unit)?,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val cornerDp by animateDpAsState(
        targetValue = if (selected) 20.dp else 14.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "ar_layer_corner"
    )
    val chipBg by animateColorAsState(
        targetValue = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainer,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "ar_layer_bg"
    )
    val chipFg by animateColorAsState(
        targetValue = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "ar_layer_fg"
    )
    val safeCorner = cornerDp.coerceAtLeast(0.dp)
    Surface(
        color = chipBg,
        contentColor = chipFg,
        shape = RoundedCornerShape(safeCorner),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.7.dp,
            color = if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .m3SpringPress()
            .clip(RoundedCornerShape(safeCorner))
            .clickable(onClick = onSelect)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 12.dp, end = if (onRemove != null || onToggleMultiAdd != null) 6.dp else 12.dp)
        ) {
            if (multiSelectActive && selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected in multi-select",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            } else if (isPhoto) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = "Photo AR instance",
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 132.dp)
            )
            if (onToggleMultiAdd != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colorScheme.secondaryContainer.copy(alpha = 0.8f))
                        .clickable(onClick = onToggleMultiAdd)
                        .testTag("${testTag}_multi_add")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add $label to multi-selection",
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (onRemove != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove AR design layer",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArDockTogglePill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 16.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "ar_dock_pill_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "ar_dock_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "ar_dock_pill_fg"
    )
    val safeCorner = cornerRadius.coerceAtLeast(0.dp)
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(safeCorner),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.9.dp,
            color = if (selected) colorScheme.primary.copy(alpha = 0.65f) else colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .m3SpringPress()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArIconCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    FilledTonalIconToggleButton(
        checked = active,
        onCheckedChange = { onClick() },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
            containerColor = colorScheme.surfaceContainerHigh,
            contentColor = colorScheme.onSurface,
            checkedContainerColor = colorScheme.secondaryContainer,
            checkedContentColor = colorScheme.onSecondaryContainer
        ),
        modifier = Modifier
            .size(48.dp)
            .m3SpringPress()
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ArSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colorScheme.primary,
                activeTrackColor = colorScheme.primary,
                inactiveTrackColor = colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurface,
            modifier = Modifier.width(42.dp)
        )
    }
}

@Preview(name = "AR Floor Height — Dark", showBackground = true)
@Composable
fun ArFloorHeightControlDarkPreview() {
    var heightMeters by remember { mutableFloatStateOf(0.14f) }
    KolamStudioTheme(themeMode = AppThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                ArFloorHeightControl(
                    floorHeightOffsetMeters = heightMeters,
                    enabled = true,
                    instanceBadge = "#1",
                    onHeightChange = { heightMeters = it },
                    onNudgeHeight = { heightMeters = (heightMeters + it).coerceIn(-0.50f, 0.50f) },
                    onResetHeight = { heightMeters = 0f }
                )
            }
        }
    }
}

@Preview(name = "AR Floor Height — Light", showBackground = true)
@Composable
fun ArFloorHeightControlLightPreview() {
    var heightMeters by remember { mutableFloatStateOf(-0.08f) }
    KolamStudioTheme(themeMode = AppThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(16.dp)) {
                ArFloorHeightControl(
                    floorHeightOffsetMeters = heightMeters,
                    enabled = true,
                    instanceBadge = "#2",
                    onHeightChange = { heightMeters = it },
                    onNudgeHeight = { heightMeters = (heightMeters + it).coerceIn(-0.50f, 0.50f) },
                    onResetHeight = { heightMeters = 0f }
                )
            }
        }
    }
}
