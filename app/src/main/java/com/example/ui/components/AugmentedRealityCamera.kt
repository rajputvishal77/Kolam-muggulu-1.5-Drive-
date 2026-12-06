package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AppSettings
import com.example.data.ExploreUploadStore
import com.example.engine.ArDotMatrixSnapper
import com.example.engine.PrastaramEngine
import com.example.ui.ArDesignInstance
import com.example.ui.theme.EmeraldAligned
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.StageCharcoal
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.parseHexColor
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * AugmentedRealityCamera overlays independent, interactive [ArDesignInstance] Kolam designs onto
 * physical surfaces using ARCore 3D world-locked planes or CameraX / photo / courtyard overlays,
 * supporting per-instance transforms, vertical floor height offsets, and live Grid Scale projection.
 */
@Composable
fun AugmentedRealityCamera(
    instances: List<ArDesignInstance>,
    selectedInstanceId: String?,
    selectedInstanceIds: Set<String> = setOfNotNull(selectedInstanceId),
    multiSelectMode: Boolean = false,
    onSelectInstance: (String?) -> Unit,
    settings: AppSettings,
    hasCameraPermission: Boolean,
    useCourtyardFallback: Boolean,
    customPhotoBitmap: Bitmap?,
    useFrontCamera: Boolean = false,
    torchEnabled: Boolean = false,
    showSurfaceGrid: Boolean = true,
    snapToGridEnabled: Boolean = false,
    showSnapGridOverlay: Boolean = snapToGridEnabled,
    autoDetectEnabled: Boolean = true,
    surfaceLocked: Boolean = false,
    detectedSpotXNorm: Float = 0f,
    detectedSpotYNorm: Float = 0.04f,
    onSurfaceDetected: (ArSurfaceDetectionResult) -> Unit = {},
    onTransformDelta: (dxNorm: Float, dyNorm: Float, zoomFactor: Float, rotateDeltaDeg: Float) -> Unit,
    onPreviewViewReady: (PreviewView?) -> Unit = {},
    onCameraAvailabilityChange: (available: Boolean, hasFlash: Boolean) -> Unit = { _, _ -> },
    resetNonce: Int = 0,
    onAnchorPlaced: (instanceId: String?, isFloor: Boolean, statusLabel: String) -> Unit = { _, _, _ -> },
    onArCoreCaptureProviderReady: ((((Bitmap?) -> Unit) -> Unit)?) -> Unit = {},
    onArCoreCleanCaptureProviderReady: ((((Bitmap?) -> Unit) -> Unit)?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var cameraAvailable by remember { mutableStateOf(true) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusIndicator by remember { mutableStateOf<Offset?>(null) }
    var arCoreSupported by remember { mutableStateOf<Boolean?>(null) }
    var arCoreFailed by remember { mutableStateOf(false) }

    val latestOnTransform by rememberUpdatedState(onTransformDelta)
    val latestOnSurfaceDetected by rememberUpdatedState(onSurfaceDetected)
    val latestOnSelectInstance by rememberUpdatedState(onSelectInstance)
    val latestInstances by rememberUpdatedState(instances)
    val latestSelectedId by rememberUpdatedState(selectedInstanceId)
    val latestSelectedIds by rememberUpdatedState(selectedInstanceIds)
    val latestMultiSelectMode by rememberUpdatedState(multiSelectMode)
    val latestUseFront by rememberUpdatedState(useFrontCamera)
    val latestAutoDetect by rememberUpdatedState(autoDetectEnabled)
    val latestSurfaceLocked by rememberUpdatedState(surfaceLocked)

    LaunchedEffect(context) {
        val pm = context.packageManager
        val hasArCoreApk = runCatching {
            pm.getPackageInfo("com.google.ar.core", 0)
            true
        }.getOrDefault(false)
        val hasPlayInstallService = runCatching {
            val intent = Intent("com.android.play.core.install.BIND_INSTALL_SERVICE")
                .setPackage("com.android.vending")
            pm.resolveService(intent, 0) != null
        }.getOrDefault(false)

        if (!hasArCoreApk && !hasPlayInstallService) {
            arCoreSupported = false
            return@LaunchedEffect
        }

        var resolved = false
        for (attempt in 0 until 6) {
            val availability = runCatching {
                ArCoreApk.getInstance().checkAvailability(context)
            }.getOrNull() ?: break
            if (!availability.isTransient) {
                resolved = when {
                    availability == ArCoreApk.Availability.SUPPORTED_INSTALLED -> true
                    availability.isSupported && hasPlayInstallService -> true
                    else -> false
                }
                break
            }
            delay(200L)
        }
        arCoreSupported = resolved
    }

    val showLiveCameraTop = customPhotoBitmap == null &&
        hasCameraPermission &&
        !useCourtyardFallback &&
        cameraAvailable
    val useWorldLockedArCore = showLiveCameraTop &&
        !useFrontCamera &&
        !settings.arFreeOverlayMode &&
        arCoreSupported == true &&
        !arCoreFailed

    val liveOrientationRef = remember {
        AtomicReference(DetectedSurfaceType.FLOOR to 48f)
    }

    DisposableEffect(context, autoDetectEnabled, useWorldLockedArCore) {
        if (!autoDetectEnabled || useWorldLockedArCore) {
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.values.size >= 3) {
                    val classified = ArSurfaceAnalyzer.classifyFromGravity(
                        gx = event.values[0],
                        gy = event.values[1],
                        gz = event.values[2]
                    )
                    liveOrientationRef.set(classified)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    LaunchedEffect(boundCamera, torchEnabled, useFrontCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit() && !useFrontCamera) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    LaunchedEffect(focusIndicator) {
        if (focusIndicator != null) {
            delay(900L)
            focusIndicator = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(StageCharcoal)
            .testTag("ar_camera_viewport")
    ) {
        val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val overlayBaseDp = (min(maxWidth.value, maxHeight.value) * 0.72f).coerceIn(190f, 340f).dp
        val overlayBasePx = with(density) { overlayBaseDp.toPx() }

        val showLiveCamera = showLiveCameraTop

        val snapGridStepNorm = ArDotMatrixSnapper.gridStepNorm(settings.dotSpacingPx)

        if (useWorldLockedArCore) {
            LaunchedEffect(Unit) {
                onPreviewViewReady(null)
                onCameraAvailabilityChange(true, false)
            }
            ArCoreWorldSurface(
                instances = instances,
                selectedInstanceId = selectedInstanceId,
                selectedInstanceIds = selectedInstanceIds,
                multiSelectMode = multiSelectMode,
                onSelectInstance = onSelectInstance,
                settings = settings,
                showSurfaceGrid = showSurfaceGrid,
                surfaceLocked = surfaceLocked,
                snapToGridEnabled = showSnapGridOverlay,
                snapGridStepNorm = snapGridStepNorm,
                allowQuickPlaceFallback = settings.arQuickPlaceFallback,
                resetNonce = resetNonce,
                onSurfaceDetected = onSurfaceDetected,
                onAnchorPlaced = onAnchorPlaced,
                onTransformDelta = onTransformDelta,
                onCaptureProviderReady = onArCoreCaptureProviderReady,
                onCleanCaptureProviderReady = onArCoreCleanCaptureProviderReady,
                onArCoreUnavailable = { arCoreFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            return@BoxWithConstraints
        }

        val waitingForArCoreProbe = showLiveCamera && !useFrontCamera && !settings.arFreeOverlayMode && arCoreSupported == null

        LaunchedEffect(customPhotoBitmap, useCourtyardFallback, showLiveCamera, autoDetectEnabled, surfaceLocked) {
            if (!showLiveCamera && autoDetectEnabled && !surfaceLocked) {
                val result = withContext(Dispatchers.Default) {
                    val bmp = customPhotoBitmap
                        ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_terracotta_courtyard)
                    if (bmp != null) {
                        val preferred = if (customPhotoBitmap == null) DetectedSurfaceType.FLOOR else null
                        ArSurfaceAnalyzer.analyzeBitmapSurface(bmp, preferredSurface = preferred)
                    } else {
                        null
                    }
                }
                if (result != null) {
                    latestOnSurfaceDetected(result)
                }
            }
        }

        when {
            customPhotoBitmap != null -> {
                LaunchedEffect(Unit) { onPreviewViewReady(null) }
                val safePhoto = remember(customPhotoBitmap) {
                    if (!customPhotoBitmap.isRecycled) customPhotoBitmap.asImageBitmap() else null
                }
                if (safePhoto != null) {
                    Image(
                        bitmap = safePhoto,
                        contentDescription = "Selected physical surface photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            waitingForArCoreProbe -> {
                Box(modifier = Modifier.fillMaxSize().background(StageCharcoal))
            }
            showLiveCamera -> {
                val previewView = remember(context) {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                }

                DisposableEffect(lifecycleOwner, previewView, useFrontCamera) {
                    previewViewRef = previewView
                    onPreviewViewReady(previewView)

                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    val mainExecutor = ContextCompat.getMainExecutor(context)
                    val analysisExecutor = Executors.newSingleThreadExecutor()
                    var activeProvider: ProcessCameraProvider? = null
                    var lastAnalyzeMs = 0L

                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            activeProvider = provider
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }

                            val analysisResolution = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(640, 480),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(analysisResolution)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            val now = System.currentTimeMillis()
                                            if (latestAutoDetect && !latestSurfaceLocked && now - lastAnalyzeMs >= 180L) {
                                                lastAnalyzeMs = now
                                                val yPlane = imageProxy.planes.firstOrNull()
                                                if (yPlane != null) {
                                                    val (surfaceType, suggestedTilt) = liveOrientationRef.get()
                                                    val res = ArSurfaceAnalyzer.analyzeYPlaneBuffer(
                                                        yBuffer = yPlane.buffer.duplicate(),
                                                        width = imageProxy.width,
                                                        height = imageProxy.height,
                                                        rowStride = yPlane.rowStride,
                                                        pixelStride = yPlane.pixelStride,
                                                        rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                                        surfaceType = surfaceType,
                                                        suggestedTiltDeg = suggestedTilt
                                                    )
                                                    mainExecutor.execute {
                                                        latestOnSurfaceDetected(res)
                                                    }
                                                }
                                            }
                                        } catch (_: Throwable) {
                                            // Keep camera stream smooth
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }

                            val preferredSelector = if (latestUseFront) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            val selector = when {
                                provider.hasCamera(preferredSelector) -> preferredSelector
                                provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                                provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                                else -> null
                            }

                            if (selector == null) {
                                cameraAvailable = false
                                boundCamera = null
                                onCameraAvailabilityChange(false, false)
                            } else {
                                provider.unbindAll()
                                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                                boundCamera = cam
                                cameraAvailable = true
                                val hasFlash = cam.cameraInfo.hasFlashUnit() && selector == CameraSelector.DEFAULT_BACK_CAMERA
                                onCameraAvailabilityChange(true, hasFlash)
                            }
                        }.onFailure {
                            cameraAvailable = false
                            boundCamera = null
                            onCameraAvailabilityChange(false, false)
                        }
                    }, mainExecutor)

                    onDispose {
                        runCatching { activeProvider?.unbindAll() }
                        runCatching { analysisExecutor.shutdown() }
                        boundCamera = null
                        onPreviewViewReady(null)
                    }
                }

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ar_camerax_preview")
                )
            }
            else -> {
                LaunchedEffect(Unit) { onPreviewViewReady(null) }
                Image(
                    painter = painterResource(id = R.drawable.img_terracotta_courtyard),
                    contentDescription = "Terracotta courtyard surface",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 2. Interactive Surface Plane Alignment Guides & Independent Kolam Instances
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boxW, boxH, overlayBasePx) {
                    // On initial pointer-down in single-select mode, immediately select whichever
                    // placed design was touched so dragging affects ONLY that instance.
                    // In multi-select mode (or when touching an already-selected item), preserve
                    // the active multi-selection so dragging transforms ALL selected items together.
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        if (!latestMultiSelectMode) {
                            val hit = hitTestOverlayInstance(
                                touch = down.position,
                                boxW = boxW,
                                boxH = boxH,
                                basePx = overlayBasePx,
                                instances = latestInstances
                            )
                            if (hit.first && hit.second != null && hit.second !in latestSelectedIds && hit.second != latestSelectedId) {
                                latestOnSelectInstance(hit.second)
                            }
                        }
                    }
                }
                .pointerInput(boxW, boxH) {
                    detectTransformGestures { _, pan, zoom, rotate ->
                        if (latestSelectedIds.isEmpty() && latestSelectedId == null) return@detectTransformGestures
                        val dx = if (!latestSurfaceLocked) pan.x / boxW else 0f
                        val dy = if (!latestSurfaceLocked) pan.y / boxH else 0f
                        if (dx != 0f || dy != 0f || zoom != 1f || rotate != 0f) {
                            latestOnTransform(dx, dy, zoom, rotate)
                        }
                    }
                }
                .pointerInput(showLiveCamera, boxW, boxH, overlayBasePx) {
                    detectTapGestures { tapOffset ->
                        val hit = hitTestOverlayInstance(
                            touch = tapOffset,
                            boxW = boxW,
                            boxH = boxH,
                            basePx = overlayBasePx,
                            instances = latestInstances
                        )
                        if (hit.first) {
                            latestOnSelectInstance(hit.second)
                            return@detectTapGestures
                        }
                        // Tapping empty background cleanly deselects in single-select multi-design scenes
                        if (!latestMultiSelectMode && latestInstances.size > 1 && (latestSelectedIds.isNotEmpty() || latestSelectedId != null)) {
                            latestOnSelectInstance(null)
                        }
                        if (showLiveCamera) {
                            val pv = previewViewRef
                            val cam = boundCamera
                            if (pv != null && cam != null) {
                                val point = pv.meteringPointFactory.createPoint(tapOffset.x, tapOffset.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                runCatching { cam.cameraControl.startFocusAndMetering(action) }
                                focusIndicator = tapOffset
                            }
                        }
                    }
                }
        ) {
            val activeSelectionIds = selectedInstanceIds.ifEmpty { setOfNotNull(selectedInstanceId) }

            // Virtual Pulli Dot-Matrix Alignment Grid when Snap to Grid is enabled
            if (showSnapGridOverlay) {
                ArVirtualDotMatrixOverlay(
                    stepNorm = snapGridStepNorm,
                    instances = instances,
                    selectedInstanceIds = activeSelectionIds,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("ar_virtual_dot_matrix_overlay")
                )
            }

            if (autoDetectEnabled && !surfaceLocked && showSurfaceGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f + detectedSpotXNorm * size.width
                    val cy = size.height * 0.5f + detectedSpotYNorm * size.height
                    val radius = 22.dp.toPx()
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    drawCircle(
                        color = EmeraldAligned.copy(alpha = 0.65f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.8.dp.toPx(), pathEffect = dash)
                    )
                    drawCircle(
                        color = EmeraldAligned.copy(alpha = 0.85f),
                        radius = 3.2.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }

            // Ground-plane elevation indicator for all selected instances with non-zero floorHeightOffsetMeters
            val elevatedSelected = instances.filter { it.id in activeSelectionIds && abs(it.floorHeightOffsetMeters) > 0.004f }
            if (elevatedSelected.isNotEmpty() && showSurfaceGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    elevatedSelected.forEach { selectedInst ->
                        val baseX = size.width * 0.5f + selectedInst.offsetX * size.width
                        val baseY = size.height * 0.5f + selectedInst.offsetZ * size.height
                        val liftedY = baseY - selectedInst.floorHeightOffsetMeters * (size.height * 0.42f)
                        drawLine(
                            color = StatusCaution.copy(alpha = 0.85f),
                            start = Offset(baseX, baseY),
                            end = Offset(baseX, liftedY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = dash
                        )
                        drawCircle(
                            color = StatusCaution.copy(alpha = 0.65f),
                            radius = 10.dp.toPx(),
                            center = Offset(baseX, baseY),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }

            val hasMultiple = instances.size > 1
            instances.forEach { inst ->
                val isSelected = inst.id in activeSelectionIds
                ArKolamOverlayNode(
                    instance = inst,
                    settings = settings,
                    overlayBaseDp = overlayBaseDp,
                    boxW = boxW,
                    boxH = boxH,
                    showSurfaceGrid = showSurfaceGrid && isSelected,
                    isSelectedHighlight = isSelected && (hasMultiple || activeSelectionIds.size > 1),
                    onTapSelect = { onSelectInstance(inst.id) }
                )
            }

            focusIndicator?.let { pt ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = RoseAccent.copy(alpha = 0.85f),
                        radius = 26.dp.toPx(),
                        center = pt,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.7f),
                        radius = 4.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}

private fun hitTestOverlayInstance(
    touch: Offset,
    boxW: Float,
    boxH: Float,
    basePx: Float,
    instances: List<ArDesignInstance>
): Pair<Boolean, String?> {
    for (idx in instances.indices.reversed()) {
        val inst = instances[idx]
        val cx = boxW * 0.5f + inst.offsetX * boxW
        val heightShiftPx = -inst.floorHeightOffsetMeters * (boxH * 0.42f)
        val cy = boxH * 0.5f + inst.offsetZ * boxH + heightShiftPx
        val effectiveScale = inst.scale.coerceIn(0.18f, 3.6f)
        val half = (basePx * effectiveScale * 0.5f).coerceAtLeast(48f)
        if (abs(touch.x - cx) <= half && abs(touch.y - cy) <= half) {
            return true to inst.id
        }
    }
    return false to null
}

@Composable
private fun ArKolamOverlayNode(
    instance: ArDesignInstance,
    settings: AppSettings,
    overlayBaseDp: Dp,
    boxW: Float,
    boxH: Float,
    showSurfaceGrid: Boolean,
    isSelectedHighlight: Boolean,
    onTapSelect: () -> Unit
) {
    val arStageSurface = StageCharcoal
    val paletteColors = settings.strokeColorsForSurface(arStageSurface)
    val dotColor = settings.dotColorForSurface(arStageSurface)
    val latestOnTapSelect by rememberUpdatedState(onTapSelect)
    val heightShiftPx = -instance.floorHeightOffsetMeters * (boxH * 0.42f)
    val heightScaleBoost = (1f + instance.floorHeightOffsetMeters * 0.12f).coerceIn(0.85f, 1.18f)
    val effectiveScale = (instance.scale * heightScaleBoost).coerceIn(0.18f, 3.8f)

    val rawOverlayBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = instance.overlayImagePath
    ) {
        value = instance.overlayImagePath?.let { path ->
            withContext(Dispatchers.IO) {
                ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = 960)
            }
        }
    }
    val overlayImageBitmap = remember(rawOverlayBitmap) {
        rawOverlayBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (instance.offsetX * boxW).roundToInt(),
                    y = (instance.offsetZ * boxH + heightShiftPx).roundToInt()
                )
            }
            .size(overlayBaseDp)
            .graphicsLayer {
                scaleX = effectiveScale
                scaleY = effectiveScale
                rotationZ = instance.rotationDeg
                rotationX = instance.floorTiltDeg
                rotationY = instance.perspectiveYawDeg
                cameraDistance = (14f - instance.perspectiveDepth * 8.5f).coerceAtLeast(4f) * density
                alpha = instance.opacity
            }
            .pointerInput(instance.id) {
                detectTapGestures { latestOnTapSelect() }
            }
    ) {
        if (showSurfaceGrid) {
            ArSurfaceAlignmentPlane(
                isFloor3d = instance.isFloor3d,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (isSelectedHighlight) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                drawRoundRect(
                    color = EmeraldAligned.copy(alpha = 0.85f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx(), pathEffect = dash)
                )
            }
        }
        val overlayImg = overlayImageBitmap
        if (overlayImg != null) {
            Image(
                bitmap = overlayImg,
                contentDescription = instance.design.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val cachedGeometry = remember(instance.design) {
                PrastaramEngine.analyzeGeometry(instance.design)
            }
            KolamMiniPreviewCanvas(
                design = instance.design,
                paletteColors = paletteColors,
                showDots = settings.showDots,
                dotShape = settings.dotShape,
                dotColor = dotColor,
                precomputedGeometry = cachedGeometry,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ArSurfaceAlignmentPlane(
    isFloor3d: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val accent = if (isFloor3d) Color(0xFF38BDF8) else RoseAccent
        val gridCol = accent.copy(alpha = 0.24f)
        val borderCol = accent.copy(alpha = 0.55f)
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        val step = size.width / 4f

        for (i in 1..3) {
            val pos = step * i
            drawLine(gridCol, Offset(pos, 0f), Offset(pos, size.height), strokeWidth = 1.2f, pathEffect = dash)
            drawLine(gridCol, Offset(0f, pos), Offset(size.width, pos), strokeWidth = 1.2f, pathEffect = dash)
        }

        val corner = size.width * 0.09f
        val sw = 2.4.dp.toPx()
        drawLine(borderCol, Offset(0f, 0f), Offset(corner, 0f), sw)
        drawLine(borderCol, Offset(0f, 0f), Offset(0f, corner), sw)
        drawLine(borderCol, Offset(size.width, 0f), Offset(size.width - corner, 0f), sw)
        drawLine(borderCol, Offset(size.width, 0f), Offset(size.width, corner), sw)
        drawLine(borderCol, Offset(0f, size.height), Offset(corner, size.height), sw)
        drawLine(borderCol, Offset(0f, size.height), Offset(0f, size.height - corner), sw)
        drawLine(borderCol, Offset(size.width, size.height), Offset(size.width - corner, size.height), sw)
        drawLine(borderCol, Offset(size.width, size.height), Offset(size.width, size.height - corner), sw)
    }
}

@Composable
private fun ArVirtualDotMatrixOverlay(
    stepNorm: Float,
    instances: List<ArDesignInstance>,
    selectedInstanceIds: Set<String>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val safeStep = stepNorm.coerceIn(
            ArDotMatrixSnapper.MIN_GRID_STEP_NORM,
            ArDotMatrixSnapper.MAX_GRID_STEP_NORM
        )
        val stepX = size.width * safeStep
        val stepY = size.height * safeStep
        if (stepX < 8f || stepY < 8f) return@Canvas

        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f
        val maxCols = (centerX / stepX).toInt().coerceAtMost(14)
        val maxRows = (centerY / stepY).toInt().coerceAtMost(14)

        val lineColor = EmeraldAligned.copy(alpha = 0.14f)
        val axisColor = EmeraldAligned.copy(alpha = 0.28f)
        val dotColor = EmeraldAligned.copy(alpha = 0.55f)
        val originColor = EmeraldAligned.copy(alpha = 0.88f)
        val dotRadius = 2.6.dp.toPx()

        // Hairline virtual lattice lines
        for (col in -maxCols..maxCols) {
            val x = centerX + col * stepX
            drawLine(
                color = if (col == 0) axisColor else lineColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = if (col == 0) 1.4.dp.toPx() else 0.8.dp.toPx()
            )
        }
        for (row in -maxRows..maxRows) {
            val y = centerY + row * stepY
            drawLine(
                color = if (row == 0) axisColor else lineColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = if (row == 0) 1.4.dp.toPx() else 0.8.dp.toPx()
            )
        }

        // Virtual Pulli dots at every matrix intersection
        for (col in -maxCols..maxCols) {
            val x = centerX + col * stepX
            for (row in -maxRows..maxRows) {
                val y = centerY + row * stepY
                val isOrigin = col == 0 && row == 0
                drawCircle(
                    color = if (isOrigin) originColor else dotColor,
                    radius = if (isOrigin) dotRadius * 1.35f else dotRadius,
                    center = Offset(x, y)
                )
            }
        }

        // Highlight the exact snapped dot-matrix node under each placed AR instance
        instances.forEach { inst ->
            val isSelected = inst.id in selectedInstanceIds
            val px = centerX + inst.offsetX * size.width
            val py = centerY + inst.offsetZ * size.height
            val ringRadius = if (isSelected) 13.dp.toPx() else 8.dp.toPx()
            val ringAlpha = if (isSelected) 0.92f else 0.52f
            drawCircle(
                color = EmeraldAligned.copy(alpha = ringAlpha * 0.22f),
                radius = ringRadius,
                center = Offset(px, py)
            )
            drawCircle(
                color = EmeraldAligned.copy(alpha = ringAlpha),
                radius = ringRadius,
                center = Offset(px, py),
                style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.4.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha),
                radius = 3.2.dp.toPx(),
                center = Offset(px, py)
            )
        }
    }
}
