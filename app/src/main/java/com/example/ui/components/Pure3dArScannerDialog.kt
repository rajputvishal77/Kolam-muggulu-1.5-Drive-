package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshEngine
import com.example.engine.Pure3dReconstructionResult
import com.example.engine.Pure3dScanAccumulator
import com.example.engine.Pure3dScanPointCapture
import com.example.ui.theme.m3SpringPress
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

private val SCAN_POINT_LABELS = listOf("A", "B", "C", "D", "E", "F", "G", "H")
private val SCAN_POINT_ANGLE_HINTS = listOf(
    "Front", "Right", "Back", "Left", "Front-Right", "Back-Right", "Back-Left", "Front-Left"
)

/**
 * Full-screen live ARCore 3D Camera Scanner.
 *
 * Captures real metric ARCore Depth (`Config.DepthMode.AUTOMATIC`) and/or ARCore 3D feature
 * point clouds across camera frames while keeping the texture capture 100% clean and unmarked
 * (zero slabs, zero grid lines, zero watermarks, zero baked-in HUD dots).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Pure3dArScannerDialog(
    onScanReconstructed: (Pure3dReconstructionResult) -> Unit,
    onFallbackToPhotoImport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var arCoreUnavailable by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var isReconstructing by remember { mutableStateOf(false) }
    var depthSupported by remember { mutableStateOf(false) }
    var trackingReady by remember { mutableStateOf(false) }
    var scanCoverage by remember { mutableFloatStateOf(0f) }
    var capturedFrames by remember { mutableIntStateOf(0) }
    var capturedPoints by remember { mutableIntStateOf(0) }
    var focusNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val capturedKeyframes = remember { mutableStateListOf<Pure3dScanPointCapture>() }
    var isCapturingPoint by remember { mutableStateOf(false) }

    val accumulator = remember { Pure3dScanAccumulator() }

    fun clearCapturedKeyframes() {
        val snapshot = capturedKeyframes.toList()
        capturedKeyframes.clear()
        snapshot.forEach { cap ->
            if (!cap.bitmap.isRecycled) cap.bitmap.recycle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            clearCapturedKeyframes()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            errorMessage = "Camera permission is required for live 3D scanning."
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(enabled = !isReconstructing) {
        onDismiss()
    }

    Dialog(
        onDismissRequest = { if (!isReconstructing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isReconstructing,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            color = Color.Black,
            modifier = Modifier
                .fillMaxSize()
                .testTag("pure_3d_ar_scanner_dialog")
        ) {
            if (!hasCameraPermission || arCoreUnavailable) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scheme.surfaceContainerLowest)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = scheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewInAr,
                                    contentDescription = "3D Scanner",
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = if (arCoreUnavailable) {
                                "ARCore Unavailable on This Device"
                            } else {
                                "Camera Needed for 3D Scan"
                            },
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = scheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (arCoreUnavailable) {
                                "Your device could not start live ARCore depth tracking. You can still build a pure floating 3D model directly from any photo."
                            } else {
                                "Allow camera access to sweep around your object and capture real 3D depth."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (!hasCameraPermission) {
                            FilledTonalButton(
                                onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("pure_3d_grant_camera_btn")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Enable Camera", style = MaterialTheme.typography.labelLargeEmphasized)
                            }
                        }
                        FilledTonalButton(
                            onClick = onFallbackToPhotoImport,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pure_3d_fallback_photo_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Scan from Photo Instead", style = MaterialTheme.typography.labelLargeEmphasized)
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                }
                return@Surface
            }

            val latestOnStatus by rememberUpdatedState { depthOk: Boolean, tracked: Boolean, frames: Int, pts: Int, cov: Float ->
                depthSupported = depthOk
                trackingReady = tracked
                capturedFrames = frames
                capturedPoints = pts
                scanCoverage = cov
            }
            val latestOnError by rememberUpdatedState {
                arCoreUnavailable = true
            }

            val latestOnAutoKeyframe by rememberUpdatedState { capture: Pure3dScanPointCapture ->
                if (capturedKeyframes.size < SCAN_POINT_LABELS.size && !isReconstructing) {
                    val labeled = capture.copy(label = SCAN_POINT_LABELS[capturedKeyframes.size])
                    capturedKeyframes.add(labeled)
                } else {
                    if (!capture.bitmap.isRecycled) capture.bitmap.recycle()
                }
            }

            val scannerRenderer = remember(context, accumulator) {
                Pure3dArScanGlRenderer(
                    context = context,
                    accumulator = accumulator,
                    onStatusUpdate = { depthOk, tracked, frames, pts, cov ->
                        latestOnStatus(depthOk, tracked, frames, pts, cov)
                    },
                    onAutoKeyframeCaptured = { capture ->
                        latestOnAutoKeyframe(capture)
                    },
                    onSessionError = { latestOnError() }
                )
            }

            val glSurfaceView = remember(context, scannerRenderer) {
                GLSurfaceView(context).apply {
                    preserveEGLContextOnPause = true
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(scannerRenderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            }

            LaunchedEffect(isScanning) {
                scannerRenderer.setScanningActive(isScanning)
            }

            DisposableEffect(lifecycleOwner, glSurfaceView, scannerRenderer) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            if (scannerRenderer.resumeSession(context.findActivity())) {
                                glSurfaceView.onResume()
                            }
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            glSurfaceView.onPause()
                            scannerRenderer.pauseSession()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    if (scannerRenderer.resumeSession(context.findActivity())) {
                        glSurfaceView.onResume()
                    }
                }
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    glSurfaceView.onPause()
                    scannerRenderer.releaseSession()
                }
            }

            fun captureManualPoint() {
                if (isCapturingPoint || isReconstructing) return
                if (capturedKeyframes.size >= SCAN_POINT_LABELS.size) {
                    errorMessage = "Maximum ${SCAN_POINT_LABELS.size} points captured. Tap Build 3D Model."
                    return
                }
                isCapturingPoint = true
                errorMessage = null
                val nextLabel = SCAN_POINT_LABELS[capturedKeyframes.size]
                scannerRenderer.requestPointCapture(nextLabel) { captured ->
                    isCapturingPoint = false
                    if (captured != null) {
                        capturedKeyframes.add(captured)
                    } else {
                        errorMessage = "Could not capture Point $nextLabel. Hold steady and retry."
                    }
                }
            }

            fun finishAndBuild3dModel() {
                if (isReconstructing) return
                isScanning = false
                isReconstructing = true
                errorMessage = null

                val existingPoints = capturedKeyframes.toList()
                if (existingPoints.isNotEmpty()) {
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            Pure3dMeshEngine.reconstructFromMultiPointScan(
                                captures = existingPoints,
                                focusX = focusNorm.x,
                                focusY = focusNorm.y,
                                isolationMode = Pure3dIsolationMode.FLOATING_OBJECT
                            )
                        }
                        clearCapturedKeyframes()
                        isReconstructing = false
                        onScanReconstructed(result)
                    }
                    return
                }

                scannerRenderer.requestPointCapture("A") { singleCapture ->
                    if (singleCapture == null) {
                        isReconstructing = false
                        errorMessage = "Could not capture clean camera frame. Try again."
                        return@requestPointCapture
                    }
                    scope.launch {
                        val result = withContext(Dispatchers.Default) {
                            val depthBuild = accumulator.buildNormalizedDepthGrid(
                                focusX = focusNorm.x,
                                focusY = focusNorm.y
                            )
                            Pure3dMeshEngine.reconstructFromBitmap(
                                sourceBitmap = singleCapture.bitmap,
                                depthGrid = singleCapture.depthGrid ?: depthBuild?.first,
                                depthCols = if (singleCapture.depthCols > 0) singleCapture.depthCols else accumulator.gridCols,
                                depthRows = if (singleCapture.depthRows > 0) singleCapture.depthRows else accumulator.gridRows,
                                usedHardwareDepth = singleCapture.usedHardwareDepth || depthBuild?.second == true,
                                focusX = focusNorm.x,
                                focusY = focusNorm.y
                            )
                        }
                        if (!singleCapture.bitmap.isRecycled) singleCapture.bitmap.recycle()
                        isReconstructing = false
                        onScanReconstructed(result)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            focusNorm = Offset(
                                (offset.x / w).coerceIn(0.18f, 0.82f),
                                (offset.y / h).coerceIn(0.18f, 0.82f)
                            )
                        }
                    }
            ) {
                AndroidView(
                    factory = { glSurfaceView },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("pure_3d_scanner_gl_view")
                )

                // Subtle tap-to-focus target ring on viewfinder only (never baked into captured image)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * focusNorm.x
                    val cy = size.height * focusNorm.y
                    val ringRadius = if (isScanning) 44.dp.toPx() else 36.dp.toPx()
                    drawCircle(
                        color = if (isScanning) Color(0xFF34D399) else Color.White.copy(alpha = 0.78f),
                        radius = ringRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                    drawCircle(
                        color = if (isScanning) Color(0xFF34D399) else Color.White.copy(alpha = 0.90f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                // Minimal Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { if (!isReconstructing) onDismiss() },
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = scheme.surfaceContainerHigh.copy(alpha = 0.86f),
                            contentColor = scheme.onSurface
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pure_3d_scanner_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close 3D Scanner")
                    }

                    Surface(
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewInAr,
                                contentDescription = null,
                                tint = if (trackingReady) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    !trackingReady -> "Move slowly to initialize AR…"
                                    isScanning && depthSupported -> "ARCore Depth · $capturedFrames frames"
                                    isScanning -> "3D Point Cloud · $capturedPoints pts"
                                    depthSupported -> "ARCore Depth Ready"
                                    else -> "3D Point Cloud Ready"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.size(48.dp))
                }

                // Bottom Floating Scan Control Dock
                Surface(
                    color = scheme.surfaceContainerLow.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        val nextPointLabel = SCAN_POINT_LABELS.getOrElse(capturedKeyframes.size) { "Max" }
                        val nextAngleHint = SCAN_POINT_ANGLE_HINTS.getOrElse(capturedKeyframes.size) { "Angle" }
                        Text(
                            text = when {
                                capturedKeyframes.isNotEmpty() -> {
                                    val rangeLabel = if (capturedKeyframes.size == 1) {
                                        "Point ${capturedKeyframes.first().label}"
                                    } else {
                                        "Points ${capturedKeyframes.first().label}–${capturedKeyframes.last().label}"
                                    }
                                    "$rangeLabel captured (${capturedKeyframes.size}) · Rotate object/walk to $nextAngleHint ($nextPointLabel) or Build 3D"
                                }
                                isScanning -> "Walk steadily around your centered object to capture Front, Right, Back & Left"
                                else -> "Keep object centered · Tap Point A (Front), B (Right), C (Back), D (Left) for 360° 3D"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )

                        // Captured multi-point thumbnail strip (A, B, C, D...)
                        if (capturedKeyframes.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pure_3d_captured_points_strip")
                            ) {
                                itemsIndexed(
                                    items = capturedKeyframes,
                                    key = { idx, item -> "${item.label}_$idx" }
                                ) { idx, cap ->
                                    val thumbImg = remember(cap.bitmap) {
                                        if (!cap.bitmap.isRecycled) cap.bitmap.asImageBitmap() else null
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(scheme.surfaceContainerHigh)
                                            .clickable {
                                                // Tap a captured chip to remove if user wants to retake
                                                if (!isReconstructing && idx in capturedKeyframes.indices) {
                                                    val removed = capturedKeyframes.removeAt(idx)
                                                    if (!removed.bitmap.isRecycled) removed.bitmap.recycle()
                                                    // Relabel remaining points cleanly A, B, C...
                                                    for (i in capturedKeyframes.indices) {
                                                        capturedKeyframes[i] = capturedKeyframes[i].copy(label = SCAN_POINT_LABELS[i])
                                                    }
                                                }
                                            }
                                            .testTag("pure_3d_point_chip_${cap.label}")
                                    ) {
                                        if (thumbImg != null) {
                                            Image(
                                                bitmap = thumbImg,
                                                contentDescription = "Captured scan Point ${cap.label}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            color = scheme.primary.copy(alpha = 0.92f),
                                            shape = RoundedCornerShape(bottomEnd = 10.dp),
                                            modifier = Modifier.align(Alignment.TopStart)
                                        ) {
                                            Text(
                                                text = cap.label,
                                                style = MaterialTheme.typography.labelSmallEmphasized,
                                                color = scheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(3.dp)
                                                .size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isScanning,
                            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val combinedProgress = maxOf(
                                    scanCoverage,
                                    (capturedKeyframes.size / 4f).coerceIn(0f, 1f)
                                ).coerceIn(0.08f, 1f)
                                LinearWavyProgressIndicator(
                                    progress = { combinedProgress },
                                    color = scheme.primary,
                                    trackColor = scheme.surfaceContainerHighest,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Multi-Point Coverage: ${(combinedProgress * 100f).roundToInt()}% · ${capturedKeyframes.size} viewpoints",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary
                                )
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.error
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (!isScanning && capturedKeyframes.isEmpty()) {
                                OutlinedButton(
                                    onClick = { captureManualPoint() },
                                    enabled = !isReconstructing && !isCapturingPoint,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("pure_3d_capture_point_btn")
                                ) {
                                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Point A",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                FilledTonalButton(
                                    onClick = {
                                        accumulator.reset()
                                        clearCapturedKeyframes()
                                        scannerRenderer.resetMultiPointTracking()
                                        errorMessage = null
                                        isScanning = true
                                    },
                                    enabled = !isReconstructing,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = scheme.primary,
                                        contentColor = scheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .heightIn(min = 52.dp)
                                        .m3SpringPress()
                                        .testTag("pure_3d_start_scan_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = "Start Live 3D Scan",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Start 3D Scan",
                                        style = MaterialTheme.typography.labelLargeEmphasized
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        isScanning = false
                                        accumulator.reset()
                                        clearCapturedKeyframes()
                                        scannerRenderer.resetMultiPointTracking()
                                    },
                                    enabled = !isReconstructing,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("pure_3d_reset_scan_btn")
                                ) {
                                    Text("Reset", style = MaterialTheme.typography.labelLarge)
                                }

                                if (capturedKeyframes.size < SCAN_POINT_LABELS.size) {
                                    FilledTonalButton(
                                        onClick = { captureManualPoint() },
                                        enabled = !isReconstructing && !isCapturingPoint,
                                        shapes = ButtonDefaults.shapes(),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = scheme.secondaryContainer,
                                            contentColor = scheme.onSecondaryContainer
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .m3SpringPress()
                                            .testTag("pure_3d_capture_point_btn")
                                    ) {
                                        Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Point $nextPointLabel",
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            maxLines = 1
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = { finishAndBuild3dModel() },
                                    enabled = !isReconstructing,
                                    shapes = ButtonDefaults.shapes(),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = scheme.primary,
                                        contentColor = scheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .heightIn(min = 52.dp)
                                        .m3SpringPress()
                                        .testTag("pure_3d_build_model_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewInAr,
                                        contentDescription = "Build Pure 3D Model",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (capturedKeyframes.size >= 2) {
                                            "Build (${capturedKeyframes.size})"
                                        } else {
                                            "Build 3D"
                                        },
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Reconstruction Spinner Overlay
                if (isReconstructing) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.65f))
                    ) {
                        Surface(
                            color = scheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(28.dp),
                            tonalElevation = 6.dp,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp)
                            ) {
                                CircularWavyProgressIndicator(color = scheme.primary)
                                Text(
                                    text = "Building Pure 3D Model…",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private class Pure3dArScanGlRenderer(
    private val context: Context,
    private val accumulator: Pure3dScanAccumulator,
    private val onStatusUpdate: (
        depthSupported: Boolean,
        trackingReady: Boolean,
        frames: Int,
        points: Int,
        coverage: Float
    ) -> Unit,
    private val onAutoKeyframeCaptured: (Pure3dScanPointCapture) -> Unit,
    private val onSessionError: () -> Unit
) : GLSurfaceView.Renderer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionLock = Any()

    private var session: Session? = null
    private var isSessionResumed = false
    private var installRequested = false
    private var textureBound = false
    private var depthSupported = false

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var viewportChanged = true
    private var lastDisplayRotation = -1

    @Volatile private var scanningActive = false
    private val pendingPointCapture = AtomicReference<Pair<String, (Pure3dScanPointCapture?) -> Unit>?>(null)
    private var lastDepthSampleMs = 0L
    private var lastStatusEmitMs = 0L
    private var lastAutoKeyframeMs = 0L
    private var hasLastKeyframePose = false
    private var lastKeyTx = 0f
    private var lastKeyTy = 0f
    private var lastKeyTz = 0f
    private var lastKeyYawDeg = 0f
    private var autoKeyframesCount = 0

    private var cameraTextureId = -1
    private var bgProgram = 0
    private var bgPosAttr = 0
    private var bgTexAttr = 0
    private var bgSamplerUniform = 0

    private var pointProgram = 0
    private var pointPosAttr = 0
    private var pointMvpUniform = 0
    private var pointColorUniform = 0

    private val bgQuadCoords: FloatBuffer = createFloatBuffer(
        floatArrayOf(-1f, -1f, +1f, -1f, -1f, +1f, +1f, +1f)
    )
    private val bgTexCoords: FloatBuffer = createFloatBuffer(FloatArray(8))
    private var bgTexInitialized = false

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)

    // Reusable buffers for ARCore depth/point-cloud sampling on GL thread
    private val gridCols = accumulator.gridCols
    private val gridRows = accumulator.gridRows
    private val screenCoordsNorm = FloatArray(gridCols * gridRows * 2)
    private val texCoordsNorm = FloatArray(gridCols * gridRows * 2)
    private val depthSampleMeters = FloatArray(gridCols * gridRows)
    private val depthSampleWeights = FloatArray(gridCols * gridRows)

    init {
        var idx = 0
        for (ry in 0 until gridRows) {
            val v = ry.toFloat() / (gridRows - 1).toFloat()
            for (cx in 0 until gridCols) {
                val u = cx.toFloat() / (gridCols - 1).toFloat()
                screenCoordsNorm[idx++] = u
                screenCoordsNorm[idx++] = v
            }
        }
    }

    fun setScanningActive(active: Boolean) {
        scanningActive = active
    }

    fun resetMultiPointTracking() {
        hasLastKeyframePose = false
        autoKeyframesCount = 0
        lastAutoKeyframeMs = 0L
    }

    fun requestPointCapture(label: String, callback: (Pure3dScanPointCapture?) -> Unit) {
        pendingPointCapture.set(label to callback)
    }

    fun resumeSession(activity: Activity?): Boolean {
        synchronized(sessionLock) {
            try {
                if (session == null) {
                    if (activity != null) {
                        val status = ArCoreApk.getInstance().requestInstall(activity, !installRequested)
                        if (status == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                            installRequested = true
                            return false
                        }
                    }
                    val s = Session(context)
                    val supportsDepth = s.isDepthModeSupported(Config.DepthMode.AUTOMATIC)
                    depthSupported = supportsDepth
                    val config = Config(s).apply {
                        planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                        updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                        focusMode = Config.FocusMode.AUTO
                        depthMode = if (supportsDepth) Config.DepthMode.AUTOMATIC else Config.DepthMode.DISABLED
                    }
                    s.configure(config)
                    session = s
                    textureBound = false
                    if (cameraTextureId != -1) {
                        s.setCameraTextureName(cameraTextureId)
                        textureBound = true
                    }
                }
                session?.resume()
                isSessionResumed = true
                viewportChanged = true
                return true
            } catch (_: Throwable) {
                isSessionResumed = false
                mainHandler.post { onSessionError() }
                return false
            }
        }
    }

    fun pauseSession() {
        synchronized(sessionLock) {
            isSessionResumed = false
            runCatching { session?.pause() }
        }
    }

    fun releaseSession() {
        synchronized(sessionLock) {
            isSessionResumed = false
            runCatching { session?.pause() }
            runCatching { session?.close() }
            session = null
            textureBound = false
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        cameraTextureId = ids[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        bgProgram = createProgram(BG_VERTEX_SHADER, BG_FRAGMENT_SHADER)
        bgPosAttr = GLES20.glGetAttribLocation(bgProgram, "aPosition")
        bgTexAttr = GLES20.glGetAttribLocation(bgProgram, "aTexCoord")
        bgSamplerUniform = GLES20.glGetUniformLocation(bgProgram, "sTexture")

        pointProgram = createProgram(POINT_VERTEX_SHADER, POINT_FRAGMENT_SHADER)
        pointPosAttr = GLES20.glGetAttribLocation(pointProgram, "aPosition")
        pointMvpUniform = GLES20.glGetUniformLocation(pointProgram, "uMvpMatrix")
        pointColorUniform = GLES20.glGetUniformLocation(pointProgram, "uColor")

        synchronized(sessionLock) {
            session?.let {
                it.setCameraTextureName(cameraTextureId)
                textureBound = true
            }
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        viewportChanged = true
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        synchronized(sessionLock) {
            val activeSession = session
            if (activeSession == null || !isSessionResumed) return
            if (!textureBound && cameraTextureId != -1) {
                activeSession.setCameraTextureName(cameraTextureId)
                textureBound = true
            }
            val displayRotation = getDisplayRotation(context)
            if (viewportChanged || displayRotation != lastDisplayRotation) {
                activeSession.setDisplayGeometry(displayRotation, viewportWidth, viewportHeight)
                lastDisplayRotation = displayRotation
                viewportChanged = false
            }

            val frame = try {
                activeSession.update()
            } catch (_: CameraNotAvailableException) {
                return
            } catch (_: Throwable) {
                return
            }

            // 1. Render pure clean camera feed
            drawCameraBackground(frame)

            val camera = frame.camera
            val isTracking = camera.trackingState == TrackingState.TRACKING
            if (isTracking) {
                camera.getViewMatrix(viewMatrix, 0)
                camera.getProjectionMatrix(projMatrix, 0, 0.05f, 50f)
                Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)
            }

            // 2. If user tapped Capture Point (A, B, C, D) or Quick Build, grab clean pixels + pose + depth
            val pointRequest = pendingPointCapture.getAndSet(null)
            if (pointRequest != null) {
                val (label, callback) = pointRequest
                if (isTracking) {
                    sampleDepthAndPointsForFrame(frame)
                }
                val capture = buildPointCapture(frame, label, isTracking)
                if (capture != null && isTracking) {
                    recordKeyframePose(capture.tx, capture.ty, capture.tz, capture.yawDeg)
                }
                mainHandler.post { callback(capture) }
                return
            }

            if (!isTracking) {
                emitStatusThrottled(false)
                return
            }

            val now = System.currentTimeMillis()
            if (scanningActive && now - lastDepthSampleMs >= 160L) {
                lastDepthSampleMs = now
                sampleDepthAndPointsForFrame(frame)
            }

            // Auto-capture clean multi-point keyframes (A, B, C, D...) only after meaningful orbit around the object
            if (scanningActive && autoKeyframesCount < SCAN_POINT_LABELS.size && now - lastAutoKeyframeMs >= 1400L) {
                val pose = camera.pose
                val yawDeg = computeYawDegrees(pose.zAxis)
                val movedEnough = if (!hasLastKeyframePose) {
                    true
                } else {
                    val dx = pose.tx() - lastKeyTx
                    val dy = pose.ty() - lastKeyTy
                    val dz = pose.tz() - lastKeyTz
                    val distM = sqrt(dx * dx + dy * dy + dz * dz)
                    val yawDelta = abs(angleDeltaDeg(yawDeg, lastKeyYawDeg))
                    distM >= 0.24f || yawDelta >= 38f
                }
                if (movedEnough) {
                    lastAutoKeyframeMs = now
                    val autoLabel = SCAN_POINT_LABELS.getOrElse(autoKeyframesCount) { "P" }
                    val autoCapture = buildPointCapture(frame, autoLabel, isTracking = true)
                    if (autoCapture != null) {
                        recordKeyframePose(autoCapture.tx, autoCapture.ty, autoCapture.tz, autoCapture.yawDeg)
                        autoKeyframesCount++
                        mainHandler.post { onAutoKeyframeCaptured(autoCapture) }
                    }
                }
            }

            // Draw live non-baked 3D feature dots ONLY on screen during active scanning
            if (scanningActive) {
                drawLivePointCloudFeedback(frame)
            }

            emitStatusThrottled(true)
        }
    }

    private fun recordKeyframePose(tx: Float, ty: Float, tz: Float, yawDeg: Float) {
        lastKeyTx = tx
        lastKeyTy = ty
        lastKeyTz = tz
        lastKeyYawDeg = yawDeg
        hasLastKeyframePose = true
    }

    private fun computeYawDegrees(zAxis: FloatArray): Float {
        return (atan2(zAxis[0].toDouble(), zAxis[2].toDouble()) * (180.0 / PI)).toFloat()
    }

    private fun computePitchDegrees(zAxis: FloatArray): Float {
        val horiz = sqrt((zAxis[0] * zAxis[0] + zAxis[2] * zAxis[2]).toDouble()).coerceAtLeast(1e-5)
        return (atan2(zAxis[1].toDouble(), horiz) * (180.0 / PI)).toFloat()
    }

    private fun angleDeltaDeg(a: Float, b: Float): Float {
        var d = (a - b) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    private fun buildPointCapture(frame: Frame, label: String, isTracking: Boolean): Pure3dScanPointCapture? {
        val cleanBmp = readViewportPixelsCleanBitmap(viewportWidth, viewportHeight) ?: return null
        val pose = frame.camera.pose
        val zAxis = pose.zAxis
        val depthPair = if (isTracking) {
            accumulator.buildNormalizedDepthGrid(focusX = 0.5f, focusY = 0.5f)
        } else null
        // Reset per-angle accumulator after snapshotting so the next angle builds its own fresh depth map
        if (depthPair != null) {
            accumulator.reset()
        }
        return Pure3dScanPointCapture(
            label = label,
            bitmap = cleanBmp,
            yawDeg = computeYawDegrees(zAxis),
            pitchDeg = computePitchDegrees(zAxis),
            tx = pose.tx(),
            ty = pose.ty(),
            tz = pose.tz(),
            depthGrid = depthPair?.first?.copyOf(),
            depthCols = if (depthPair != null) accumulator.gridCols else 0,
            depthRows = if (depthPair != null) accumulator.gridRows else 0,
            usedHardwareDepth = depthPair?.second == true
        )
    }

    private fun sampleDepthAndPointsForFrame(frame: Frame) {
        var gotMetricDepth = false
        if (depthSupported) {
            runCatching {
                frame.acquireDepthImage16Bits().use { depthImg ->
                    frame.transformCoordinates2d(
                        Coordinates2d.VIEW_NORMALIZED,
                        screenCoordsNorm,
                        Coordinates2d.TEXTURE_NORMALIZED,
                        texCoordsNorm
                    )
                    val dw = depthImg.width
                    val dh = depthImg.height
                    val plane = depthImg.planes[0]
                    val buf = plane.buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
                    val rowStride = plane.rowStride
                    val pixelStride = plane.pixelStride

                    for (i in 0 until gridCols * gridRows) {
                        val tu = texCoordsNorm[i * 2].coerceIn(0f, 1f)
                        val tv = texCoordsNorm[i * 2 + 1].coerceIn(0f, 1f)
                        val px = (tu * (dw - 1)).roundToInt().coerceIn(0, dw - 1)
                        val py = (tv * (dh - 1)).roundToInt().coerceIn(0, dh - 1)
                        val byteOffset = py * rowStride + px * pixelStride
                        if (byteOffset + 1 < buf.limit()) {
                            val mm = buf.getShort(byteOffset).toInt() and 0xFFFF
                            val meters = mm / 1000f
                            depthSampleMeters[i] = meters
                            depthSampleWeights[i] = if (meters in 0.12f..6.5f) 1f else 0f
                        } else {
                            depthSampleMeters[i] = 0f
                            depthSampleWeights[i] = 0f
                        }
                    }
                    accumulator.addDepthGridFrame(depthSampleMeters, depthSampleWeights)
                    gotMetricDepth = true
                }
            }
        }

        // Also sample ARCore 3D PointCloud for parallax geometry & non-Depth devices
        runCatching {
            frame.acquirePointCloud().use { pc ->
                val pts = pc.points
                val count = (pts.remaining() / 4).coerceAtMost(400)
                if (count > 0) {
                    val camPos = frame.camera.pose
                    val su = FloatArray(count)
                    val sv = FloatArray(count)
                    val dists = FloatArray(count)
                    val confs = FloatArray(count)
                    val worldPt = FloatArray(4)
                    val clipPt = FloatArray(4)

                    for (i in 0 until count) {
                        val wx = pts.get(i * 4)
                        val wy = pts.get(i * 4 + 1)
                        val wz = pts.get(i * 4 + 2)
                        val conf = pts.get(i * 4 + 3)

                        worldPt[0] = wx
                        worldPt[1] = wy
                        worldPt[2] = wz
                        worldPt[3] = 1f
                        Matrix.multiplyMV(clipPt, 0, viewProjMatrix, 0, worldPt, 0)
                        if (clipPt[3] > 0.1f) {
                            val ndcX = clipPt[0] / clipPt[3]
                            val ndcY = clipPt[1] / clipPt[3]
                            su[i] = (ndcX * 0.5f + 0.5f)
                            sv[i] = (1f - (ndcY * 0.5f + 0.5f))
                            val dx = wx - camPos.tx()
                            val dy = wy - camPos.ty()
                            val dz = wz - camPos.tz()
                            dists[i] = sqrt(dx * dx + dy * dy + dz * dz)
                            confs[i] = conf
                        } else {
                            su[i] = -1f
                            sv[i] = -1f
                            dists[i] = 0f
                            confs[i] = 0f
                        }
                    }
                    if (!gotMetricDepth || accumulator.totalPointSamples < 2500) {
                        accumulator.addPointCloudSamples(su, sv, dists, confs, count)
                    }
                }
            }
        }
    }

    private fun drawLivePointCloudFeedback(frame: Frame) {
        runCatching {
            frame.acquirePointCloud().use { pc ->
                val pts = pc.points
                val count = (pts.remaining() / 4).coerceAtMost(300)
                if (count <= 0) return
                val xyz = FloatArray(count * 3)
                for (i in 0 until count) {
                    xyz[i * 3] = pts.get(i * 4)
                    xyz[i * 3 + 1] = pts.get(i * 4 + 1)
                    xyz[i * 3 + 2] = pts.get(i * 4 + 2)
                }
                val buf = createFloatBuffer(xyz)
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glUseProgram(pointProgram)
                GLES20.glUniformMatrix4fv(pointMvpUniform, 1, false, viewProjMatrix, 0)
                GLES20.glUniform4f(pointColorUniform, 0.20f, 0.83f, 0.60f, 0.85f)
                buf.position(0)
                GLES20.glEnableVertexAttribArray(pointPosAttr)
                GLES20.glVertexAttribPointer(pointPosAttr, 3, GLES20.GL_FLOAT, false, 0, buf)
                GLES20.glDrawArrays(GLES20.GL_POINTS, 0, count)
                GLES20.glDisableVertexAttribArray(pointPosAttr)
                GLES20.glDisable(GLES20.GL_BLEND)
            }
        }
    }

    private fun emitStatusThrottled(trackingReady: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastStatusEmitMs < 180L) return
        lastStatusEmitMs = now
        val dSupported = depthSupported
        val frames = accumulator.frameCount
        val pts = accumulator.totalPointSamples
        val cov = accumulator.coverageFraction()
        mainHandler.post {
            onStatusUpdate(dSupported, trackingReady, frames, pts, cov)
        }
    }

    private fun drawCameraBackground(frame: Frame) {
        if (frame.hasDisplayGeometryChanged() || !bgTexInitialized) {
            bgQuadCoords.position(0)
            frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                bgQuadCoords,
                Coordinates2d.TEXTURE_NORMALIZED,
                bgTexCoords
            )
            bgTexInitialized = true
        }
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glUseProgram(bgProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
        GLES20.glUniform1i(bgSamplerUniform, 0)

        bgQuadCoords.position(0)
        bgTexCoords.position(0)
        GLES20.glVertexAttribPointer(bgPosAttr, 2, GLES20.GL_FLOAT, false, 0, bgQuadCoords)
        GLES20.glVertexAttribPointer(bgTexAttr, 2, GLES20.GL_FLOAT, false, 0, bgTexCoords)
        GLES20.glEnableVertexAttribArray(bgPosAttr)
        GLES20.glEnableVertexAttribArray(bgTexAttr)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(bgPosAttr)
        GLES20.glDisableVertexAttribArray(bgTexAttr)
    }

    private fun readViewportPixelsCleanBitmap(w: Int, h: Int): Bitmap? {
        if (w <= 0 || h <= 0) return null
        return runCatching {
            val byteCount = w * h * 4
            val buffer = ByteBuffer.allocateDirect(byteCount).order(ByteOrder.nativeOrder())
            GLES20.glFinish()
            GLES20.glReadPixels(0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
            val src = ByteArray(byteCount)
            buffer.rewind()
            buffer.get(src)
            val rowBytes = w * 4
            val flipped = ByteArray(byteCount)
            for (y in 0 until h) {
                System.arraycopy(src, (h - 1 - y) * rowBytes, flipped, y * rowBytes, rowBytes)
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                copyPixelsFromBuffer(ByteBuffer.wrap(flipped))
            }
        }.getOrNull()
    }

    private fun getDisplayRotation(ctx: Context): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ctx.display?.rotation ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
    }

    companion object {
        private const val BG_VERTEX_SHADER = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = aPosition;
                vTexCoord = aTexCoord;
            }
        """

        private const val BG_FRAGMENT_SHADER = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTexCoord;
            uniform samplerExternalOES sTexture;
            void main() {
                gl_FragColor = texture2D(sTexture, vTexCoord);
            }
        """

        private const val POINT_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec4 aPosition;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
                gl_PointSize = 10.0;
            }
        """

        private const val POINT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5);
                if (dot(c, c) > 0.25) discard;
                gl_FragColor = uColor;
            }
        """

        private fun createFloatBuffer(data: FloatArray): FloatBuffer {
            return ByteBuffer.allocateDirect(data.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(data)
                    position(0)
                }
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            return shader
        }

        private fun createProgram(vs: String, fs: String): Int {
            val v = compileShader(GLES20.GL_VERTEX_SHADER, vs)
            val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
            return GLES20.glCreateProgram().also { p ->
                GLES20.glAttachShader(p, v)
                GLES20.glAttachShader(p, f)
                GLES20.glLinkProgram(p)
                GLES20.glDeleteShader(v)
                GLES20.glDeleteShader(f)
            }
        }
    }
}
