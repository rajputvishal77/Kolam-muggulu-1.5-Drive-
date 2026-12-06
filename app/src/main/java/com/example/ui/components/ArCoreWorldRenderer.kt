package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AppSettings
import com.example.data.ExploreUploadStore
import com.example.engine.ArDotMatrixSnapper
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.export.KolamRendererBitmap
import com.example.ui.ArDesignInstance
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.StageCharcoal
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.InstantPlacementPoint
import com.google.ar.core.LightEstimate
import com.google.ar.core.Plane
import com.google.ar.core.Point
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Resolves the hosting [Activity] from a Compose [Context], if available.
 */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * World-locked ARCore 3D camera view using OpenGL ES 2.0.
 *
 * - Configures ARCore with [Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL] for both floors and walls.
 * - Gives every placed [ArDesignInstance] its own independent world-locked [Anchor], texture,
 *   transform (`offsetX`, `offsetZ`, `rotationDeg`, `scale`, `gridScale`), and vertical
 *   `floorHeightOffsetMeters` elevation above/below the detected floor plane.
 * - Supports direct touch-to-select and tap-to-select per instance so editing, dragging, rotating,
 *   or elevating one design never shifts any other placed design in the scene.
 */
@Composable
fun ArCoreWorldSurface(
    instances: List<ArDesignInstance>,
    selectedInstanceId: String?,
    selectedInstanceIds: Set<String> = setOfNotNull(selectedInstanceId),
    multiSelectMode: Boolean = false,
    onSelectInstance: (String?) -> Unit,
    settings: AppSettings,
    showSurfaceGrid: Boolean,
    surfaceLocked: Boolean,
    snapToGridEnabled: Boolean = false,
    snapGridStepNorm: Float = ArDotMatrixSnapper.BASE_GRID_STEP_NORM,
    allowQuickPlaceFallback: Boolean,
    resetNonce: Int,
    onSurfaceDetected: (ArSurfaceDetectionResult) -> Unit,
    onAnchorPlaced: (instanceId: String?, isFloor: Boolean, statusLabel: String) -> Unit,
    onTransformDelta: (dxNorm: Float, dyNorm: Float, zoomFactor: Float, rotateDeltaDeg: Float) -> Unit,
    onCaptureProviderReady: ((((Bitmap?) -> Unit) -> Unit)?) -> Unit,
    onCleanCaptureProviderReady: ((((Bitmap?) -> Unit) -> Unit)?) -> Unit = {},
    onArCoreUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val latestOnSurfaceDetected by rememberUpdatedState(onSurfaceDetected)
    val latestOnAnchorPlaced by rememberUpdatedState(onAnchorPlaced)
    val latestOnSelectInstance by rememberUpdatedState(onSelectInstance)
    val latestOnTransform by rememberUpdatedState(onTransformDelta)
    val latestOnUnavailable by rememberUpdatedState(onArCoreUnavailable)
    val latestOnCaptureReady by rememberUpdatedState(onCaptureProviderReady)
    val latestOnCleanCaptureReady by rememberUpdatedState(onCleanCaptureProviderReady)
    val latestSurfaceLocked by rememberUpdatedState(surfaceLocked)
    val latestInstances by rememberUpdatedState(instances)
    val latestSelectedId by rememberUpdatedState(selectedInstanceId)
    val latestSelectedIds by rememberUpdatedState(selectedInstanceIds)
    val latestMultiSelectMode by rememberUpdatedState(multiSelectMode)
    val suppressNextTap = remember { AtomicBoolean(false) }

    val renderer = remember(context) {
        ArCoreWorldGlRenderer(
            context = context,
            onSurfaceStatus = { result -> latestOnSurfaceDetected(result) },
            onAnchorPlaced = { instId, isFloor, label -> latestOnAnchorPlaced(instId, isFloor, label) },
            onSelectInstance = { instId -> latestOnSelectInstance(instId) },
            onSessionError = { latestOnUnavailable() }
        )
    }

    val glSurfaceView = remember(context, renderer) {
        GLSurfaceView(context).apply {
            preserveEGLContextOnPause = true
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    // Keep live per-instance controls synced to each anchored 3D quad node
    LaunchedEffect(
        instances,
        selectedInstanceId,
        selectedInstanceIds,
        multiSelectMode,
        showSurfaceGrid,
        surfaceLocked,
        snapToGridEnabled,
        snapGridStepNorm,
        allowQuickPlaceFallback,
        resetNonce
    ) {
        renderer.updateControls(
            showSurfaceGrid = showSurfaceGrid,
            surfaceLocked = surfaceLocked,
            snapToGridEnabled = snapToGridEnabled,
            snapGridStepNorm = snapGridStepNorm,
            allowQuickPlaceFallback = allowQuickPlaceFallback,
            resetNonce = resetNonce,
            selectedInstanceId = selectedInstanceId,
            selectedInstanceIds = selectedInstanceIds,
            multiSelectMode = multiSelectMode,
            instanceTransforms = instances.map { inst ->
                ArInstanceTransform(
                    id = inst.id,
                    isFloor3d = inst.isFloor3d,
                    scale = inst.scale,
                    rotationDeg = inst.rotationDeg,
                    opacity = inst.opacity,
                    offsetX = inst.offsetX,
                    offsetZ = inst.offsetZ,
                    floorHeightOffsetMeters = inst.floorHeightOffsetMeters
                )
            }
        )
    }

    // Render high-resolution transparent Kolam (or uploaded photo) textures only for changed instances/visual settings
    val visualSettingsKey = remember(
        settings.showDots,
        settings.dotShape,
        settings.dotColorHex,
        settings.drawingPaletteMode,
        settings.activeKolamPaletteId,
        settings.chalkGlow
    ) {
        listOf(
            settings.showDots,
            settings.dotShape,
            settings.dotColorHex,
            settings.drawingPaletteMode,
            settings.activeKolamPaletteId,
            settings.chalkGlow
        )
    }
    val instanceDesignKeys = remember(instances, visualSettingsKey) {
        instances.map { inst ->
            inst.id to listOf(
                inst.design,
                inst.overlayImagePath,
                if (inst.overlayImagePath == null) visualSettingsKey else null
            )
        }
    }
    val renderedTextureCache = remember { HashMap<String, Pair<Any, Bitmap>>() }
    LaunchedEffect(instanceDesignKeys) {
        val snapshotInstances = instances.toList()
        val snapshotSettings = settings
        val snapshotKeyMap = instanceDesignKeys.toMap()
        val bitmaps = withContext(Dispatchers.Default) {
            val activeIds = snapshotInstances.mapTo(HashSet()) { it.id }
            val result = LinkedHashMap<String, Bitmap>(snapshotInstances.size)
            for (inst in snapshotInstances) {
                val key = snapshotKeyMap[inst.id] ?: continue
                val cached = renderedTextureCache[inst.id]
                val bmp = if (cached != null && cached.first == key && !cached.second.isRecycled) {
                    cached.second
                } else {
                    val fresh = inst.overlayImagePath?.let { path ->
                        renderUploadedPhotoTextureBitmap(path)
                    } ?: renderKolamTextureBitmap(inst.design, snapshotSettings)
                    renderedTextureCache[inst.id] = key to fresh
                    fresh
                }
                result[inst.id] = bmp
            }
            renderedTextureCache.keys.retainAll(activeIds)
            result
        }
        renderer.setInstanceBitmaps(bitmaps)
    }

    // Expose PixelCopy capture lambda so the Capture button grabs the live 3D AR frame
    DisposableEffect(glSurfaceView) {
        val mainHandler = Handler(Looper.getMainLooper())
        val captureProvider: ((Bitmap?) -> Unit) -> Unit = { callback ->
            val w = glSurfaceView.width
            val h = glSurfaceView.height
            if (w <= 0 || h <= 0) {
                callback(null)
            } else {
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                try {
                    PixelCopy.request(
                        glSurfaceView,
                        bitmap,
                        { result ->
                            if (result == PixelCopy.SUCCESS) {
                                callback(bitmap)
                            } else {
                                bitmap.recycle()
                                callback(null)
                            }
                        },
                        mainHandler
                    )
                } catch (_: Throwable) {
                    bitmap.recycle()
                    callback(null)
                }
            }
        }
        latestOnCaptureReady(captureProvider)
        val cleanCaptureProvider: ((Bitmap?) -> Unit) -> Unit = { callback ->
            renderer.requestCleanCameraFrame(callback)
        }
        latestOnCleanCaptureReady(cleanCaptureProvider)
        onDispose {
            latestOnCaptureReady(null)
            latestOnCleanCaptureReady(null)
        }
    }

    // Manage ARCore Session + GLSurfaceView lifecycle cleanly
    DisposableEffect(lifecycleOwner, glSurfaceView, renderer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val ok = renderer.resumeSession(context.findActivity())
                    if (ok) {
                        glSurfaceView.onResume()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glSurfaceView.onPause()
                    renderer.pauseSession()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            val ok = renderer.resumeSession(context.findActivity())
            if (ok) {
                glSurfaceView.onResume()
            }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
            renderer.releaseSession()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(renderer) {
                // On pointer-down, immediately select whichever placed 3D design was touched
                // so dragging moves/rotates ONLY that instance while leaving others untouched.
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    if (latestInstances.isNotEmpty() && !latestMultiSelectMode) {
                        val hit = renderer.hitTestProjectedInstance(down.position.x, down.position.y)
                        if (hit.first && hit.second != null && hit.second !in latestSelectedIds && hit.second != latestSelectedId) {
                            suppressNextTap.set(true)
                            latestOnSelectInstance(hit.second)
                        } else {
                            suppressNextTap.set(false)
                        }
                    } else {
                        suppressNextTap.set(false)
                    }
                }
            }
            .pointerInput(renderer) {
                detectTransformGestures { _, pan, zoom, rotate ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val dxNorm = if (!latestSurfaceLocked) pan.x / w else 0f
                    val dyNorm = if (!latestSurfaceLocked) pan.y / h else 0f
                    if (dxNorm != 0f || dyNorm != 0f || zoom != 1f || rotate != 0f) {
                        latestOnTransform(dxNorm, dyNorm, zoom, rotate)
                    }
                }
            }
            .pointerInput(renderer) {
                detectTapGestures { tapOffset ->
                    if (!suppressNextTap.getAndSet(false)) {
                        renderer.enqueueTap(tapOffset.x, tapOffset.y)
                    }
                }
            }
    ) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("ar_core_gl_surface")
        )
    }
}

private fun renderKolamTextureBitmap(design: KolamDesign, settings: AppSettings): Bitmap {
    val sizePx = 1024
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val geometry = PrastaramEngine.analyzeGeometry(design)
    val pad = sizePx * 0.06f
    val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)

    KolamRendererBitmap.drawKolamToCanvas(
        canvas = canvas,
        design = design,
        geometry = geometry,
        targetRect = rect,
        includeDots = settings.showDots,
        dotShape = settings.dotShape,
        dotColorArgb = settings.dotColorForSurface(StageCharcoal).toArgb(),
        blackInkOnWhite = false,
        paletteColorsArgb = settings.strokeColorsForSurface(StageCharcoal).map { it.toArgb() },
        overrideBrushColorArgb = if (settings.drawingPaletteMode == DrawingPaletteMode.OPPOSITE_TO_THEME) {
            settings.brushColorForSurface(StageCharcoal, design.brushColorHex).toArgb()
        } else null,
        enableGlow = settings.chalkGlow && design.chalkGlow
    )
    return bitmap
}

private fun renderUploadedPhotoTextureBitmap(filePath: String): Bitmap? {
    val decoded = ExploreUploadStore.decodeSampledBitmapFromFile(filePath, maxDimPx = 960) ?: return null
    val sizePx = 1024
    val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val pad = sizePx * 0.05f
    val avail = sizePx - pad * 2f
    val scale = kotlin.math.min(avail / decoded.width.coerceAtLeast(1), avail / decoded.height.coerceAtLeast(1))
    val drawW = decoded.width * scale
    val drawH = decoded.height * scale
    val left = (sizePx - drawW) * 0.5f
    val top = (sizePx - drawH) * 0.5f
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(decoded, null, RectF(left, top, left + drawW, top + drawH), paint)
    decoded.recycle()
    return out
}

private data class ArInstanceTransform(
    val id: String,
    val isFloor3d: Boolean,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val offsetX: Float,
    val offsetZ: Float,
    val floorHeightOffsetMeters: Float
)

private data class AnchoredInstancePose(
    val anchor: Anchor,
    val planeType: Plane.Type,
    val initialFloorYawDeg: Float
)

/**
 * Native OpenGL ES 2.0 renderer for ARCore camera background, detected horizontal/vertical
 * surface meshes, and independent world-locked textured Kolam quads with per-instance anchors,
 * vertical floor height offsets, and synced/overridden grid scale.
 */
private class ArCoreWorldGlRenderer(
    private val context: Context,
    private val onSurfaceStatus: (ArSurfaceDetectionResult) -> Unit,
    private val onAnchorPlaced: (instanceId: String?, isFloor: Boolean, statusLabel: String) -> Unit,
    private val onSelectInstance: (String?) -> Unit,
    private val onSessionError: () -> Unit
) : GLSurfaceView.Renderer {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionLock = Any()

    private var session: Session? = null
    private var isSessionResumed = false
    private var installRequested = false
    private var textureBoundToSession = false

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var viewportChanged = true
    private var lastDisplayRotation = -1

    // Independent world-locked anchor state per placed instance ID (accessed on GL thread under sessionLock)
    private val instanceAnchors = LinkedHashMap<String, AnchoredInstancePose>()
    private var lastProcessedResetNonce: Int = 0
    private var lastStatusEmitMs: Long = 0L

    // Live UI control values mirrored atomically for the GL thread
    @Volatile private var currentShowGrid: Boolean = true
    @Volatile private var currentSurfaceLocked: Boolean = false
    @Volatile private var currentSnapToGrid: Boolean = false
    @Volatile private var currentSnapGridStepNorm: Float = ArDotMatrixSnapper.BASE_GRID_STEP_NORM
    @Volatile private var currentAllowQuickPlaceFallback: Boolean = true
    @Volatile private var currentResetNonce: Int = 0
    @Volatile private var currentSelectedInstanceId: String? = null
    @Volatile private var currentSelectedInstanceIds: Set<String> = emptySet()
    @Volatile private var currentMultiSelectMode: Boolean = false
    @Volatile private var currentInstanceTransforms: List<ArInstanceTransform> = emptyList()

    private val pendingTap = AtomicReference<Pair<Float, Float>?>(null)
    private val pendingCleanFrameCallback = AtomicReference<((Bitmap?) -> Unit)?>(null)
    // Screen-space projected bounds per placed instance (topmost first) for main-thread touch-down selection
    private val projectedInstanceBounds = AtomicReference<List<Pair<String, RectF>>>(emptyList())

    private val kolamBitmapLock = Any()
    private var activeInstanceBitmaps: Map<String, Bitmap> = emptyMap()
    private var instanceTexturesDirty = false
    private val instanceTextureIds = LinkedHashMap<String, Int>()

    // GL handles
    private var cameraTextureId = -1

    private var bgProgram = 0
    private var bgPosAttr = 0
    private var bgTexAttr = 0
    private var bgSamplerUniform = 0

    private var colorProgram = 0
    private var colorPosAttr = 0
    private var colorMvpUniform = 0
    private var colorUniform = 0

    private var quadProgram = 0
    private var quadPosAttr = 0
    private var quadUvAttr = 0
    private var quadMvpUniform = 0
    private var quadTexUniform = 0
    private var quadOpacityUniform = 0
    private var quadLightColorUniform = 0

    // Smoothed ARCore environmental lighting color (RGB multiplier for natural floor/wall integration)
    private val smoothedLightRgb = floatArrayOf(1f, 1f, 1f)
    private val lightColorScratch = FloatArray(4)

    // Reusable GL-thread scratch buffers to avoid per-frame native/heap allocations
    private var planeVertsScratch = FloatArray(192)
    private var planeVertsBuffer: FloatBuffer = createFloatBuffer(planeVertsScratch)
    private val quadCornerVectors = arrayOf(
        floatArrayOf(-BASE_HALF_EXTENT_METERS, 0f, -BASE_HALF_EXTENT_METERS, 1f),
        floatArrayOf(+BASE_HALF_EXTENT_METERS, 0f, -BASE_HALF_EXTENT_METERS, 1f),
        floatArrayOf(+BASE_HALF_EXTENT_METERS, 0f, +BASE_HALF_EXTENT_METERS, 1f),
        floatArrayOf(-BASE_HALF_EXTENT_METERS, 0f, +BASE_HALF_EXTENT_METERS, 1f)
    )
    private val clipScratch = FloatArray(4)

    // Reusable buffers & matrices (GL thread only)
    private val bgQuadCoords: FloatBuffer = createFloatBuffer(
        floatArrayOf(
            -1f, -1f,
            +1f, -1f,
            -1f, +1f,
            +1f, +1f
        )
    )
    private val bgTexCoordsTransformed: FloatBuffer = createFloatBuffer(FloatArray(8))
    private var bgTexCoordsInitialized = false

    // Flat 0.60m x 0.60m quad in local X-Z plane (Y = 0, outward normal = +Y)
    private val kolamQuadPos: FloatBuffer = createFloatBuffer(
        floatArrayOf(
            -BASE_HALF_EXTENT_METERS, 0f, -BASE_HALF_EXTENT_METERS, // Top-Left
            -BASE_HALF_EXTENT_METERS, 0f, +BASE_HALF_EXTENT_METERS, // Bottom-Left
            +BASE_HALF_EXTENT_METERS, 0f, -BASE_HALF_EXTENT_METERS, // Top-Right
            +BASE_HALF_EXTENT_METERS, 0f, +BASE_HALF_EXTENT_METERS  // Bottom-Right
        )
    )
    private val kolamQuadUv: FloatBuffer = createFloatBuffer(
        floatArrayOf(
            0f, 0f,
            0f, 1f,
            1f, 0f,
            1f, 1f
        )
    )

    // Corner alignment frame around anchored quad
    private val frameLinesPos: FloatBuffer = createFloatBuffer(buildCornerFrameVertices(BASE_HALF_EXTENT_METERS))

    // Center targeting reticle ring (0.065m radius in local X-Z plane)
    private val reticleRingPos: FloatBuffer = createFloatBuffer(buildCircleVertices(0.065f, 32))

    // Elevation drop-line buffer (updated dynamically when floorHeightOffsetMeters != 0)
    private val heightLinePos: FloatBuffer = createFloatBuffer(FloatArray(6))

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val groundMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Cached 3D virtual dot-matrix lattice line buffer (rebuilt only when grid step changes)
    private var cachedDotMatrixStepMeters: Float = -1f
    private var dotMatrixLinesPos: FloatBuffer? = null
    private var dotMatrixLineVertexCount: Int = 0
    private var dotMatrixCrossPos: FloatBuffer? = null
    private var dotMatrixCrossVertexCount: Int = 0

    fun updateControls(
        showSurfaceGrid: Boolean,
        surfaceLocked: Boolean,
        snapToGridEnabled: Boolean,
        snapGridStepNorm: Float,
        allowQuickPlaceFallback: Boolean,
        resetNonce: Int,
        selectedInstanceId: String?,
        selectedInstanceIds: Set<String>,
        multiSelectMode: Boolean,
        instanceTransforms: List<ArInstanceTransform>
    ) {
        currentShowGrid = showSurfaceGrid
        currentSurfaceLocked = surfaceLocked
        currentSnapToGrid = snapToGridEnabled
        currentSnapGridStepNorm = snapGridStepNorm
        currentAllowQuickPlaceFallback = allowQuickPlaceFallback
        currentResetNonce = resetNonce
        currentSelectedInstanceId = selectedInstanceId
        currentSelectedInstanceIds = selectedInstanceIds
        currentMultiSelectMode = multiSelectMode
        currentInstanceTransforms = instanceTransforms
    }

    fun setInstanceBitmaps(bitmaps: Map<String, Bitmap>) {
        synchronized(kolamBitmapLock) {
            val oldBitmaps = activeInstanceBitmaps
            activeInstanceBitmaps = bitmaps
            instanceTexturesDirty = true
            oldBitmaps.values.forEach { old ->
                if (!old.isRecycled && bitmaps.values.none { it === old }) {
                    old.recycle()
                }
            }
        }
    }

    fun enqueueTap(x: Float, y: Float) {
        pendingTap.set(x to y)
    }

    fun requestCleanCameraFrame(callback: (Bitmap?) -> Unit) {
        pendingCleanFrameCallback.set(callback)
    }

    fun hitTestProjectedInstance(x: Float, y: Float): Pair<Boolean, String?> {
        val bounds = projectedInstanceBounds.get()
        for ((instId, rect) in bounds) {
            if (rect.contains(x, y)) {
                return true to instId
            }
        }
        return false to null
    }

    fun resumeSession(activity: Activity?): Boolean {
        synchronized(sessionLock) {
            try {
                if (session == null) {
                    if (activity != null) {
                        val installStatus = ArCoreApk.getInstance().requestInstall(activity, !installRequested)
                        if (installStatus == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                            installRequested = true
                            return false
                        }
                    }
                    val newSession = Session(context)
                    val config = Config(newSession).apply {
                        planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                        updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                        focusMode = Config.FocusMode.AUTO
                        lightEstimationMode = Config.LightEstimationMode.AMBIENT_INTENSITY
                        instantPlacementMode = Config.InstantPlacementMode.LOCAL_Y_UP
                    }
                    newSession.configure(config)
                    session = newSession
                    textureBoundToSession = false
                    if (cameraTextureId != -1) {
                        newSession.setCameraTextureName(cameraTextureId)
                        textureBoundToSession = true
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
            if (isSessionResumed) {
                runCatching { session?.pause() }
                isSessionResumed = false
            }
        }
    }

    fun releaseSession() {
        synchronized(sessionLock) {
            instanceAnchors.values.forEach { entry ->
                runCatching { entry.anchor.detach() }
            }
            instanceAnchors.clear()
            if (isSessionResumed) {
                runCatching { session?.pause() }
                isSessionResumed = false
            }
            runCatching { session?.close() }
            session = null
            textureBoundToSession = false
        }
        synchronized(kolamBitmapLock) {
            activeInstanceBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }
            activeInstanceBitmaps = emptyMap()
            instanceTexturesDirty = false
            instanceTextureIds.clear()
        }
        projectedInstanceBounds.set(emptyList())
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.08f, 0.09f, 0.11f, 1.0f)

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        cameraTextureId = texIds[0]

        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

        instanceTextureIds.clear()
        synchronized(kolamBitmapLock) {
            if (activeInstanceBitmaps.isNotEmpty()) {
                instanceTexturesDirty = true
            }
        }

        bgProgram = createProgram(BG_VERTEX_SHADER, BG_FRAGMENT_SHADER)
        bgPosAttr = GLES20.glGetAttribLocation(bgProgram, "aPosition")
        bgTexAttr = GLES20.glGetAttribLocation(bgProgram, "aTexCoord")
        bgSamplerUniform = GLES20.glGetUniformLocation(bgProgram, "sTexture")

        colorProgram = createProgram(COLOR_VERTEX_SHADER, COLOR_FRAGMENT_SHADER)
        colorPosAttr = GLES20.glGetAttribLocation(colorProgram, "aPosition")
        colorMvpUniform = GLES20.glGetUniformLocation(colorProgram, "uMvpMatrix")
        colorUniform = GLES20.glGetUniformLocation(colorProgram, "uColor")

        quadProgram = createProgram(QUAD_VERTEX_SHADER, QUAD_FRAGMENT_SHADER)
        quadPosAttr = GLES20.glGetAttribLocation(quadProgram, "aPosition")
        quadUvAttr = GLES20.glGetAttribLocation(quadProgram, "aTexCoord")
        quadMvpUniform = GLES20.glGetUniformLocation(quadProgram, "uMvpMatrix")
        quadTexUniform = GLES20.glGetUniformLocation(quadProgram, "uTexture")
        quadOpacityUniform = GLES20.glGetUniformLocation(quadProgram, "uOpacity")
        quadLightColorUniform = GLES20.glGetUniformLocation(quadProgram, "uLightColor")

        bgTexCoordsInitialized = false

        synchronized(sessionLock) {
            session?.let {
                it.setCameraTextureName(cameraTextureId)
                textureBoundToSession = true
            }
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        viewportChanged = true
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        uploadPendingInstanceTexturesIfNeeded()

        synchronized(sessionLock) {
            val activeSession = session ?: return
            if (!isSessionResumed) return

            if (!textureBoundToSession && cameraTextureId != -1) {
                activeSession.setCameraTextureName(cameraTextureId)
                textureBoundToSession = true
            }

            val displayRotation = getDisplayRotation(context)
            if (viewportChanged || displayRotation != lastDisplayRotation) {
                activeSession.setDisplayGeometry(displayRotation, viewportWidth, viewportHeight)
                lastDisplayRotation = displayRotation
                viewportChanged = false
            }

            // Handle Reset button by detaching all world anchors
            val targetResetNonce = currentResetNonce
            if (targetResetNonce != lastProcessedResetNonce) {
                lastProcessedResetNonce = targetResetNonce
                instanceAnchors.values.forEach { entry ->
                    runCatching { entry.anchor.detach() }
                }
                instanceAnchors.clear()
            }

            // Prune anchors for removed instances so deleted designs never leak ARCore anchors
            val instances = currentInstanceTransforms
            val activeIds = instances.mapTo(HashSet()) { it.id }
            val staleKeys = instanceAnchors.keys.filter { it !in activeIds }
            for (staleKey in staleKeys) {
                runCatching { instanceAnchors.remove(staleKey)?.anchor?.detach() }
            }

            val frame = try {
                activeSession.update()
            } catch (_: CameraNotAvailableException) {
                return
            } catch (_: Throwable) {
                return
            }

            // 1. Draw live ARCore camera feed
            drawCameraBackground(frame)

            // Capture pure unmarked camera frame immediately before any AR planes, reticle, grid, or Kolam overlays
            pendingCleanFrameCallback.getAndSet(null)?.let { callback ->
                val cleanBmp = readViewportPixelsCleanBitmap(viewportWidth, viewportHeight)
                mainHandler.post { callback(cleanBmp) }
            }

            val camera = frame.camera
            if (camera.trackingState != TrackingState.TRACKING) {
                emitScanStatusThrottled(
                    surfaceType = DetectedSurfaceType.SCANNING,
                    confidence = 0.25f,
                    label = "Move phone slowly to track surface…"
                )
                return
            }

            camera.getViewMatrix(viewMatrix, 0)
            camera.getProjectionMatrix(projMatrix, 0, 0.05f, 100.0f)
            Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // Smoothly adapt Kolam chalk tint/brightness to real room lighting while keeping chalk crisp
            val lightEstimate = frame.lightEstimate
            if (lightEstimate.state == LightEstimate.State.VALID) {
                lightEstimate.getColorCorrection(lightColorScratch, 0)
                val targetR = (0.55f + lightColorScratch[0] * 0.48f).coerceIn(0.78f, 1.14f)
                val targetG = (0.55f + lightColorScratch[1] * 0.48f).coerceIn(0.78f, 1.14f)
                val targetB = (0.55f + lightColorScratch[2] * 0.48f).coerceIn(0.78f, 1.14f)
                smoothedLightRgb[0] += (targetR - smoothedLightRgb[0]) * 0.12f
                smoothedLightRgb[1] += (targetG - smoothedLightRgb[1]) * 0.12f
                smoothedLightRgb[2] += (targetB - smoothedLightRgb[2]) * 0.12f
            }

            // Auto-materialize independent world anchors for newly added/duplicated instances
            val referenceEntry = instanceAnchors.values.firstOrNull {
                it.anchor.trackingState == TrackingState.TRACKING
            }
            if (referenceEntry != null) {
                for (inst in instances) {
                    if (inst.id !in instanceAnchors) {
                        val clonedAnchor = runCatching {
                            activeSession.createAnchor(referenceEntry.anchor.pose)
                        }.getOrNull()
                        if (clonedAnchor != null) {
                            instanceAnchors[inst.id] = AnchoredInstancePose(
                                anchor = clonedAnchor,
                                planeType = referenceEntry.planeType,
                                initialFloorYawDeg = referenceEntry.initialFloorYawDeg
                            )
                        }
                    }
                }
            }

            // 2. Process taps: select tapped unselected instance; otherwise anchor ONLY selectedInstanceId
            val tap = pendingTap.getAndSet(null)
            if (tap != null) {
                val tappedOther = if (instanceAnchors.isNotEmpty()) {
                    findTappedUnselectedInstance(tap.first, tap.second, instances)
                } else {
                    null
                }
                if (tappedOther != null) {
                    currentSelectedInstanceId = tappedOther
                    mainHandler.post { onSelectInstance(tappedOther) }
                    val targetEntry = instanceAnchors[tappedOther]
                    val surfType = if (targetEntry?.planeType == Plane.Type.VERTICAL) {
                        DetectedSurfaceType.WALL
                    } else {
                        DetectedSurfaceType.FLOOR
                    }
                    emitScanStatusImmediate(
                        surfaceType = surfType,
                        confidence = 1.0f,
                        label = "Design selected · Drag or tap surface to move"
                    )
                } else {
                    val targetId = currentSelectedInstanceId?.takeIf { it in activeIds }
                        ?: if (instanceAnchors.isEmpty()) instances.firstOrNull()?.id else null
                    if (targetId == null) {
                        emitScanStatusImmediate(
                            surfaceType = DetectedSurfaceType.FLOOR,
                            confidence = 1.0f,
                            label = "Tap any placed design to select & move"
                        )
                    } else {
                        val existingTarget = instanceAnchors[targetId]
                        if (existingTarget == null || !currentSurfaceLocked) {
                            handleTapHitTest(
                                activeSession = activeSession,
                                frame = frame,
                                tapX = tap.first,
                                tapY = tap.second,
                                cameraPose = camera.pose,
                                targetInstanceId = targetId
                            )
                        } else {
                            emitScanStatusImmediate(
                                surfaceType = if (existingTarget.planeType == Plane.Type.VERTICAL) {
                                    DetectedSurfaceType.WALL
                                } else {
                                    DetectedSurfaceType.FLOOR
                                },
                                confidence = 1.0f,
                                label = "Locked · Tap Lock icon to move"
                            )
                        }
                    }
                }
            }

            val trackedPlanes = activeSession.getAllTrackables(Plane::class.java)
                .filter { it.trackingState == TrackingState.TRACKING && it.subsumedBy == null }

            // 3. Emit live floor/wall plane detection status when awaiting initial placement
            if (instanceAnchors.isEmpty()) {
                val primaryFloorMode = instances.firstOrNull()?.isFloor3d ?: true
                val hasFloor = trackedPlanes.any { it.type != Plane.Type.VERTICAL }
                val hasWall = trackedPlanes.any { it.type == Plane.Type.VERTICAL }
                when {
                    hasFloor && hasWall -> emitScanStatusThrottled(
                        DetectedSurfaceType.FLOOR,
                        0.92f,
                        "Floor & wall ready · Tap surface to place"
                    )
                    hasFloor -> emitScanStatusThrottled(
                        DetectedSurfaceType.FLOOR,
                        0.90f,
                        "Floor detected · Tap to place"
                    )
                    hasWall -> emitScanStatusThrottled(
                        DetectedSurfaceType.WALL,
                        0.90f,
                        "Wall detected · Tap to place"
                    )
                    currentAllowQuickPlaceFallback -> emitScanStatusThrottled(
                        if (primaryFloorMode) DetectedSurfaceType.FLOOR else DetectedSurfaceType.WALL,
                        0.72f,
                        "Quick Place ready · Tap anywhere to place"
                    )
                    else -> emitScanStatusThrottled(
                        DetectedSurfaceType.SCANNING,
                        0.30f,
                        "Scan floor or wall slowly · Tap when detected"
                    )
                }
            }

            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glEnable(GLES20.GL_BLEND)

            // 4. Render detected planes & center reticle while scanning/unlocked
            val showPlaneGuides = currentShowGrid && (instanceAnchors.isEmpty() || !currentSurfaceLocked)
            if (showPlaneGuides && trackedPlanes.isNotEmpty()) {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                for (plane in trackedPlanes) {
                    drawDetectedPlane(plane)
                }
                drawCenterTargetReticle(frame)
            }

            // 5. Render 3D virtual Pulli dot-matrix alignment grid when Snap to Grid is enabled
            val selectedId = currentSelectedInstanceId?.takeIf { it in activeIds }
            if (currentSnapToGrid) {
                val activePose = (selectedId?.let { instanceAnchors[it] } ?: referenceEntry)
                    ?.takeIf { it.anchor.trackingState == TrackingState.TRACKING }
                if (activePose != null) {
                    val selectedInst = selectedId?.let { sid -> instances.firstOrNull { it.id == sid } }
                    drawSnapDotMatrixGrid(
                        anchoredPose = activePose,
                        selectedInstance = selectedInst
                    )
                }
            }

            // 6. Render each world-locked 3D Kolam instance from its own independent Anchor & transforms
            val hasMultiple = instances.size > 1
            val selectedIds = currentSelectedInstanceIds.filterTo(HashSet()) { it in activeIds }
                .ifEmpty { setOfNotNull(selectedId) }
            val frameBounds = ArrayList<Pair<String, RectF>>(instances.size)

            for (inst in instances) {
                val texId = instanceTextureIds[inst.id] ?: continue
                val instPose = instanceAnchors[inst.id] ?: referenceEntry ?: continue
                if (instPose.anchor.trackingState != TrackingState.TRACKING) continue
                val isSelected = inst.id in selectedIds
                drawAnchoredKolamQuad(
                    anchoredPose = instPose,
                    textureId = texId,
                    instance = inst,
                    drawGridFrame = currentShowGrid && (isSelected || (!hasMultiple && selectedIds.isNotEmpty())),
                    highlightSelected = hasMultiple && isSelected
                )?.let { rect -> frameBounds.add(inst.id to rect) }
            }
            projectedInstanceBounds.set(frameBounds.asReversed())

            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun findTappedUnselectedInstance(
        tapX: Float,
        tapY: Float,
        instances: List<ArInstanceTransform>
    ): String? {
        val selectedId = currentSelectedInstanceId
        val multiMode = currentMultiSelectMode
        val fallbackEntry = instanceAnchors.values.firstOrNull {
            it.anchor.trackingState == TrackingState.TRACKING
        }
        for (idx in instances.indices.reversed()) {
            val inst = instances[idx]
            if (!multiMode && inst.id == selectedId) continue
            val poseEntry = instanceAnchors[inst.id] ?: fallbackEntry ?: continue
            if (poseEntry.anchor.trackingState != TrackingState.TRACKING) continue
            if (isTapInsideAnchoredQuad(poseEntry, inst, tapX, tapY)) {
                return inst.id
            }
        }
        return null
    }

    private fun isTapInsideAnchoredQuad(
        anchoredPose: AnchoredInstancePose,
        inst: ArInstanceTransform,
        tapX: Float,
        tapY: Float
    ): Boolean {
        val isWall = anchoredPose.planeType == Plane.Type.VERTICAL
        buildInstanceModelMatrix(anchoredPose, inst, isWall, modelMatrix)
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        val rect = computeProjectedQuadRect(mvpMatrix) ?: return false
        return rect.contains(tapX, tapY)
    }

    private fun buildInstanceModelMatrix(
        anchoredPose: AnchoredInstancePose,
        inst: ArInstanceTransform,
        isWall: Boolean,
        outMatrix: FloatArray
    ) {
        buildSurfaceAlignedMatrix(
            pose = anchoredPose.anchor.pose,
            isVerticalWall = isWall,
            initialYawDeg = anchoredPose.initialFloorYawDeg,
            outMatrix = outMatrix
        )
        val dragSpanMeters = 1.35f
        val localX = inst.offsetX * dragSpanMeters
        val localY = if (!isWall) {
            SURFACE_NORMAL_OFFSET_METERS + inst.floorHeightOffsetMeters
        } else {
            SURFACE_NORMAL_OFFSET_METERS
        }
        val localZ = if (!isWall) {
            inst.offsetZ * dragSpanMeters
        } else {
            inst.offsetZ * dragSpanMeters - inst.floorHeightOffsetMeters
        }
        Matrix.translateM(outMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(outMatrix, 0, -inst.rotationDeg, 0f, 1f, 0f)
        val effectiveScale = inst.scale.coerceIn(0.15f, 4.0f)
        Matrix.scaleM(outMatrix, 0, effectiveScale, 1f, effectiveScale)
    }

    private fun handleTapHitTest(
        activeSession: Session,
        frame: Frame,
        tapX: Float,
        tapY: Float,
        cameraPose: Pose,
        targetInstanceId: String
    ) {
        val hitResults = frame.hitTest(tapX, tapY)

        // Tier 1: Exact tracked ARCore Floor or Wall Plane hit
        val planeHit = selectBestPlaneHit(hitResults)
        if (planeHit != null) {
            val plane = planeHit.trackable as Plane
            val newAnchor = runCatching { planeHit.createAnchor() }.getOrNull() ?: return
            commitWorldAnchor(
                targetInstanceId = targetInstanceId,
                anchor = newAnchor,
                planeType = plane.type,
                cameraPose = cameraPose,
                statusLabel = if (plane.type != Plane.Type.VERTICAL) "Locked on Floor (3D)" else "Locked on Wall (3D)"
            )
            return
        }

        if (!currentAllowQuickPlaceFallback) {
            emitScanStatusImmediate(
                surfaceType = DetectedSurfaceType.SCANNING,
                confidence = 0.35f,
                label = "Move phone slowly to detect surface, or enable Quick Place in Settings"
            )
            return
        }

        // Tier 2: Feature Point hit with estimated surface normal
        val pointHit = hitResults.firstOrNull { hit ->
            val trackable = hit.trackable
            trackable is Point &&
                trackable.trackingState == TrackingState.TRACKING &&
                trackable.orientationMode == Point.OrientationMode.ESTIMATED_SURFACE_NORMAL
        }
        if (pointHit != null) {
            val ny = abs(pointHit.hitPose.yAxis[1])
            val resolvedType = if (ny >= 0.65f) Plane.Type.HORIZONTAL_UPWARD_FACING else Plane.Type.VERTICAL
            val newAnchor = runCatching { pointHit.createAnchor() }.getOrNull()
            if (newAnchor != null) {
                commitWorldAnchor(
                    targetInstanceId = targetInstanceId,
                    anchor = newAnchor,
                    planeType = resolvedType,
                    cameraPose = cameraPose,
                    statusLabel = if (resolvedType != Plane.Type.VERTICAL) "Quick-Locked on Floor (3D)" else "Quick-Locked on Wall (3D)"
                )
                return
            }
        }

        val desiredFloor = currentInstanceTransforms.firstOrNull { it.id == targetInstanceId }?.isFloor3d ?: true

        // Tier 3: ARCore Instant Placement raycast (~1.5m)
        val instantHits = runCatching { frame.hitTestInstantPlacement(tapX, tapY, 1.5f) }.getOrNull().orEmpty()
        val instantHit = instantHits.firstOrNull { it.trackable is InstantPlacementPoint }
        if (instantHit != null) {
            val pos = instantHit.hitPose.translation
            val newAnchor = if (desiredFloor) {
                runCatching { instantHit.createAnchor() }.getOrNull()
            } else {
                val wallPose = buildWallFacingPose(pos, cameraPose.translation)
                runCatching { activeSession.createAnchor(wallPose) }.getOrNull()
            }
            if (newAnchor != null) {
                commitWorldAnchor(
                    targetInstanceId = targetInstanceId,
                    anchor = newAnchor,
                    planeType = if (desiredFloor) Plane.Type.HORIZONTAL_UPWARD_FACING else Plane.Type.VERTICAL,
                    cameraPose = cameraPose,
                    statusLabel = if (desiredFloor) "Quick-Locked on Floor (3D)" else "Quick-Locked on Wall (3D)"
                )
                return
            }
        }

        // Tier 4: Direct world-locked Anchor 1.45m in front of camera
        val camPos = cameraPose.translation
        val zAxis = cameraPose.zAxis
        val distanceMeters = 1.45f
        val targetPos = floatArrayOf(
            camPos[0] - zAxis[0] * distanceMeters,
            camPos[1] - zAxis[1] * distanceMeters,
            camPos[2] - zAxis[2] * distanceMeters
        )
        val fallbackPose = if (desiredFloor) {
            Pose(targetPos, floatArrayOf(0f, 0f, 0f, 1f))
        } else {
            buildWallFacingPose(targetPos, camPos)
        }
        val fallbackAnchor = runCatching { activeSession.createAnchor(fallbackPose) }.getOrNull() ?: return
        commitWorldAnchor(
            targetInstanceId = targetInstanceId,
            anchor = fallbackAnchor,
            planeType = if (desiredFloor) Plane.Type.HORIZONTAL_UPWARD_FACING else Plane.Type.VERTICAL,
            cameraPose = cameraPose,
            statusLabel = if (desiredFloor) "Quick-Locked on Floor (3D)" else "Quick-Locked on Wall (3D)"
        )
    }

    private fun commitWorldAnchor(
        targetInstanceId: String,
        anchor: Anchor,
        planeType: Plane.Type,
        cameraPose: Pose,
        statusLabel: String
    ) {
        // Detach ONLY the previous anchor for this specific instance; leave all other instances untouched.
        runCatching { instanceAnchors[targetInstanceId]?.anchor?.detach() }

        val initialYawDeg = if (planeType != Plane.Type.VERTICAL) {
            val camInAnchor = anchor.pose.inverse().transformPoint(cameraPose.translation)
            val dx = camInAnchor[0]
            val dz = camInAnchor[2]
            if (dx * dx + dz * dz > 1e-5f) {
                Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
            } else {
                0f
            }
        } else {
            0f
        }

        instanceAnchors[targetInstanceId] = AnchoredInstancePose(
            anchor = anchor,
            planeType = planeType,
            initialFloorYawDeg = initialYawDeg
        )

        val isFloor = planeType != Plane.Type.VERTICAL
        mainHandler.post {
            onAnchorPlaced(targetInstanceId, isFloor, statusLabel)
        }
    }

    private fun buildWallFacingPose(position: FloatArray, cameraPos: FloatArray): Pose {
        val nx = cameraPos[0] - position[0]
        val nz = cameraPos[2] - position[2]
        val yaw = if (nx * nx + nz * nz > 1e-5f) atan2(nx.toDouble(), nz.toDouble()) else 0.0
        val halfYaw = yaw * 0.5
        val s45 = sqrt(0.5).toFloat()
        val cy = cos(halfYaw).toFloat()
        val sy = sin(halfYaw).toFloat()
        val q = floatArrayOf(cy * s45, sy * s45, -sy * s45, cy * s45)
        return Pose(position, q)
    }

    private fun emitScanStatusImmediate(
        surfaceType: DetectedSurfaceType,
        confidence: Float,
        label: String
    ) {
        lastStatusEmitMs = System.currentTimeMillis()
        val refScale = currentInstanceTransforms.firstOrNull()?.scale ?: 1.0f
        val result = ArSurfaceDetectionResult(
            surfaceType = surfaceType,
            confidence = confidence,
            bestXNorm = 0f,
            bestYNorm = 0f,
            suggestedTiltDeg = if (surfaceType == DetectedSurfaceType.WALL) 0f else 52f,
            suggestedScale = refScale,
            statusLabel = label
        )
        mainHandler.post { onSurfaceStatus(result) }
    }

    private fun selectBestPlaneHit(hitResults: List<HitResult>): HitResult? {
        var extentFallback: HitResult? = null
        for (hit in hitResults) {
            val trackable = hit.trackable
            if (trackable is Plane &&
                trackable.trackingState == TrackingState.TRACKING &&
                trackable.subsumedBy == null
            ) {
                if (trackable.isPoseInPolygon(hit.hitPose)) {
                    return hit
                }
                if (extentFallback == null && trackable.isPoseInExtents(hit.hitPose)) {
                    extentFallback = hit
                }
            }
        }
        return extentFallback
    }

    private fun drawCameraBackground(frame: Frame) {
        if (!bgTexCoordsInitialized || frame.hasDisplayGeometryChanged()) {
            bgQuadCoords.position(0)
            bgTexCoordsTransformed.position(0)
            frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                bgQuadCoords,
                Coordinates2d.TEXTURE_NORMALIZED,
                bgTexCoordsTransformed
            )
            bgTexCoordsInitialized = true
        }

        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_BLEND)

        GLES20.glUseProgram(bgProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
        GLES20.glUniform1i(bgSamplerUniform, 0)

        bgQuadCoords.position(0)
        bgTexCoordsTransformed.position(0)
        GLES20.glVertexAttribPointer(bgPosAttr, 2, GLES20.GL_FLOAT, false, 0, bgQuadCoords)
        GLES20.glVertexAttribPointer(bgTexAttr, 2, GLES20.GL_FLOAT, false, 0, bgTexCoordsTransformed)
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

    private fun drawDetectedPlane(plane: Plane) {
        val polygon = plane.polygon ?: return
        val vertexCount = polygon.limit() / 2
        if (vertexCount < 3) return

        val neededFloats = (vertexCount + 2) * 3
        if (planeVertsScratch.size < neededFloats) {
            planeVertsScratch = FloatArray(neededFloats)
            planeVertsBuffer = ByteBuffer.allocateDirect(neededFloats * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
        }
        val verts = planeVertsScratch
        verts[0] = 0f
        verts[1] = 0.0005f
        verts[2] = 0f
        for (i in 0 until vertexCount) {
            val base = (i + 1) * 3
            verts[base] = polygon.get(i * 2)
            verts[base + 1] = 0.0005f
            verts[base + 2] = polygon.get(i * 2 + 1)
        }
        val closeBase = (vertexCount + 1) * 3
        verts[closeBase] = polygon.get(0)
        verts[closeBase + 1] = 0.0005f
        verts[closeBase + 2] = polygon.get(1)

        val buf = planeVertsBuffer
        buf.clear()
        buf.put(verts, 0, neededFloats)
        buf.position(0)
        plane.centerPose.toMatrix(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)

        val isFloor = plane.type != Plane.Type.VERTICAL
        val r = if (isFloor) 0.22f else 0.91f
        val g = if (isFloor) 0.74f else 0.12f
        val b = if (isFloor) 0.97f else 0.39f

        GLES20.glUseProgram(colorProgram)
        GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
        GLES20.glEnableVertexAttribArray(colorPosAttr)

        buf.position(0)
        GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, buf)
        GLES20.glUniform4f(colorUniform, r, g, b, 0.14f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, vertexCount + 2)

        GLES20.glLineWidth(2.5f)
        buf.position(3)
        GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, buf)
        GLES20.glUniform4f(colorUniform, r, g, b, 0.58f)
        GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(colorPosAttr)
    }

    private fun drawCenterTargetReticle(frame: Frame) {
        val hit = selectBestPlaneHit(frame.hitTest(viewportWidth * 0.5f, viewportHeight * 0.5f)) ?: return
        val plane = hit.trackable as Plane
        buildSurfaceAlignedMatrix(
            pose = hit.hitPose,
            isVerticalWall = plane.type == Plane.Type.VERTICAL,
            initialYawDeg = 0f,
            outMatrix = modelMatrix
        )
        Matrix.translateM(modelMatrix, 0, 0f, SURFACE_NORMAL_OFFSET_METERS, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)

        GLES20.glUseProgram(colorProgram)
        GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(colorUniform, 0.06f, 0.73f, 0.51f, 0.90f)
        GLES20.glLineWidth(4f)
        reticleRingPos.position(0)
        GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, reticleRingPos)
        GLES20.glEnableVertexAttribArray(colorPosAttr)
        GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, 32)
        GLES20.glDisableVertexAttribArray(colorPosAttr)
    }

    private fun ensureDotMatrixBuffers(stepMeters: Float) {
        if (abs(cachedDotMatrixStepMeters - stepMeters) < 1e-4f &&
            dotMatrixLinesPos != null &&
            dotMatrixCrossPos != null
        ) {
            return
        }
        cachedDotMatrixStepMeters = stepMeters
        val halfCells = 6
        val extent = halfCells * stepMeters

        // Subtle lattice guide lines
        val lineCount = (halfCells * 2 + 1) * 2
        val lineVerts = FloatArray(lineCount * 2 * 3)
        var li = 0
        for (i in -halfCells..halfCells) {
            val coord = i * stepMeters
            // Line along Z
            lineVerts[li++] = coord; lineVerts[li++] = 0f; lineVerts[li++] = -extent
            lineVerts[li++] = coord; lineVerts[li++] = 0f; lineVerts[li++] = +extent
            // Line along X
            lineVerts[li++] = -extent; lineVerts[li++] = 0f; lineVerts[li++] = coord
            lineVerts[li++] = +extent; lineVerts[li++] = 0f; lineVerts[li++] = coord
        }
        dotMatrixLinesPos = createFloatBuffer(lineVerts)
        dotMatrixLineVertexCount = lineVerts.size / 3

        // Crisp Pulli dot (+) markers at every virtual dot-matrix intersection
        val markHalf = (stepMeters * 0.14f).coerceIn(0.008f, 0.022f)
        val dotCount = (halfCells * 2 + 1) * (halfCells * 2 + 1)
        val crossVerts = FloatArray(dotCount * 4 * 3)
        var ci = 0
        for (ix in -halfCells..halfCells) {
            val cx = ix * stepMeters
            for (iz in -halfCells..halfCells) {
                val cz = iz * stepMeters
                crossVerts[ci++] = cx - markHalf; crossVerts[ci++] = 0f; crossVerts[ci++] = cz
                crossVerts[ci++] = cx + markHalf; crossVerts[ci++] = 0f; crossVerts[ci++] = cz
                crossVerts[ci++] = cx; crossVerts[ci++] = 0f; crossVerts[ci++] = cz - markHalf
                crossVerts[ci++] = cx; crossVerts[ci++] = 0f; crossVerts[ci++] = cz + markHalf
            }
        }
        dotMatrixCrossPos = createFloatBuffer(crossVerts)
        dotMatrixCrossVertexCount = crossVerts.size / 3
    }

    private fun drawSnapDotMatrixGrid(
        anchoredPose: AnchoredInstancePose,
        selectedInstance: ArInstanceTransform?
    ) {
        val isWall = anchoredPose.planeType == Plane.Type.VERTICAL
        val dragSpanMeters = 1.35f
        val stepMeters = (currentSnapGridStepNorm * dragSpanMeters).coerceIn(0.05f, 0.24f)
        ensureDotMatrixBuffers(stepMeters)

        buildSurfaceAlignedMatrix(
            pose = anchoredPose.anchor.pose,
            isVerticalWall = isWall,
            initialYawDeg = anchoredPose.initialFloorYawDeg,
            outMatrix = groundMatrix
        )
        Matrix.translateM(groundMatrix, 0, 0f, SURFACE_NORMAL_OFFSET_METERS * 0.65f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, groundMatrix, 0)

        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(colorProgram)
        GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
        GLES20.glEnableVertexAttribArray(colorPosAttr)

        dotMatrixLinesPos?.let { buf ->
            buf.position(0)
            GLES20.glUniform4f(colorUniform, 0.06f, 0.73f, 0.51f, 0.20f)
            GLES20.glLineWidth(1.5f)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, buf)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, dotMatrixLineVertexCount)
        }

        dotMatrixCrossPos?.let { buf ->
            buf.position(0)
            GLES20.glUniform4f(colorUniform, 0.45f, 0.96f, 0.78f, 0.78f)
            GLES20.glLineWidth(3.0f)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, buf)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, dotMatrixCrossVertexCount)
        }

        // Highlight the snapped dot intersection directly under the selected AR instance
        if (selectedInstance != null) {
            val localX = selectedInstance.offsetX * dragSpanMeters
            val localZ = selectedInstance.offsetZ * dragSpanMeters
            Matrix.translateM(groundMatrix, 0, localX, 0.001f, localZ)
            Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, groundMatrix, 0)
            GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(colorUniform, 0.06f, 0.73f, 0.51f, 0.96f)
            GLES20.glLineWidth(4.5f)
            reticleRingPos.position(0)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, reticleRingPos)
            GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, 32)
        }

        GLES20.glDisableVertexAttribArray(colorPosAttr)
    }

    private fun drawAnchoredKolamQuad(
        anchoredPose: AnchoredInstancePose,
        textureId: Int,
        instance: ArInstanceTransform,
        drawGridFrame: Boolean,
        highlightSelected: Boolean
    ): RectF? {
        val isWall = anchoredPose.planeType == Plane.Type.VERTICAL

        // Draw subtle ground-plane reference ring & vertical elevation stalk when floor height is offset
        if (!isWall && abs(instance.floorHeightOffsetMeters) > 0.004f && (drawGridFrame || highlightSelected)) {
            buildSurfaceAlignedMatrix(
                pose = anchoredPose.anchor.pose,
                isVerticalWall = false,
                initialYawDeg = anchoredPose.initialFloorYawDeg,
                outMatrix = groundMatrix
            )
            val dragSpanMeters = 1.35f
            Matrix.translateM(
                groundMatrix,
                0,
                instance.offsetX * dragSpanMeters,
                SURFACE_NORMAL_OFFSET_METERS,
                instance.offsetZ * dragSpanMeters
            )
            Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, groundMatrix, 0)

            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUseProgram(colorProgram)
            GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(colorUniform, 0.96f, 0.62f, 0.04f, 0.80f) // Warm elevation guide
            GLES20.glLineWidth(3.0f)

            reticleRingPos.position(0)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, reticleRingPos)
            GLES20.glEnableVertexAttribArray(colorPosAttr)
            GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, 32)

            heightLinePos.clear()
            heightLinePos.put(0f).put(0f).put(0f)
            heightLinePos.put(0f).put(instance.floorHeightOffsetMeters).put(0f)
            heightLinePos.position(0)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, heightLinePos)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
            GLES20.glDisableVertexAttribArray(colorPosAttr)
        }

        // Build per-instance world transform with independent offsetX, offsetZ, floorHeightOffsetMeters, rotation, scale
        buildInstanceModelMatrix(anchoredPose, instance, isWall, modelMatrix)
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        val screenRect = computeProjectedQuadRect(mvpMatrix)

        // Draw corner alignment brackets when Surface Grid toggle is active or instance is selected
        if (drawGridFrame || highlightSelected) {
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glUseProgram(colorProgram)
            GLES20.glUniformMatrix4fv(colorMvpUniform, 1, false, mvpMatrix, 0)
            when {
                highlightSelected -> GLES20.glUniform4f(colorUniform, 0.06f, 0.73f, 0.51f, 0.94f)
                isWall -> GLES20.glUniform4f(colorUniform, 0.91f, 0.12f, 0.39f, 0.65f)
                else -> GLES20.glUniform4f(colorUniform, 0.22f, 0.74f, 0.97f, 0.65f)
            }
            GLES20.glLineWidth(if (highlightSelected) 5.0f else 3.5f)
            frameLinesPos.position(0)
            GLES20.glVertexAttribPointer(colorPosAttr, 3, GLES20.GL_FLOAT, false, 0, frameLinesPos)
            GLES20.glEnableVertexAttribArray(colorPosAttr)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 16)
            GLES20.glDisableVertexAttribArray(colorPosAttr)
        }

        // Draw textured Kolam quad using premultiplied alpha blending
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(quadProgram)
        GLES20.glUniformMatrix4fv(quadMvpUniform, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(quadOpacityUniform, instance.opacity.coerceIn(0.10f, 1.0f))
        GLES20.glUniform3f(
            quadLightColorUniform,
            smoothedLightRgb[0],
            smoothedLightRgb[1],
            smoothedLightRgb[2]
        )

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glUniform1i(quadTexUniform, 0)

        kolamQuadPos.position(0)
        kolamQuadUv.position(0)
        GLES20.glVertexAttribPointer(quadPosAttr, 3, GLES20.GL_FLOAT, false, 0, kolamQuadPos)
        GLES20.glVertexAttribPointer(quadUvAttr, 2, GLES20.GL_FLOAT, false, 0, kolamQuadUv)
        GLES20.glEnableVertexAttribArray(quadPosAttr)
        GLES20.glEnableVertexAttribArray(quadUvAttr)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(quadPosAttr)
        GLES20.glDisableVertexAttribArray(quadUvAttr)
        return screenRect
    }

    private fun computeProjectedQuadRect(mvp: FloatArray): RectF? {
        val clip = clipScratch
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var anyInFront = false
        for (c in quadCornerVectors) {
            Matrix.multiplyMV(clip, 0, mvp, 0, c, 0)
            val w = clip[3]
            if (w <= 0.01f) continue
            anyInFront = true
            val sx = ((clip[0] / w) * 0.5f + 0.5f) * viewportWidth
            val sy = (0.5f - (clip[1] / w) * 0.5f) * viewportHeight
            if (sx < minX) minX = sx
            if (sx > maxX) maxX = sx
            if (sy < minY) minY = sy
            if (sy > maxY) maxY = sy
        }
        if (!anyInFront) return null
        val pad = 16f
        return RectF(minX - pad, minY - pad, maxX + pad, maxY + pad)
    }

    private fun buildSurfaceAlignedMatrix(
        pose: Pose,
        isVerticalWall: Boolean,
        initialYawDeg: Float,
        outMatrix: FloatArray
    ) {
        if (!isVerticalWall) {
            pose.toMatrix(outMatrix, 0)
            if (initialYawDeg != 0f) {
                Matrix.rotateM(outMatrix, 0, initialYawDeg, 0f, 1f, 0f)
            }
            return
        }

        val normal = pose.yAxis
        val pos = pose.translation

        var rx = normal[2]
        var ry = 0f
        var rz = -normal[0]
        val rLen = sqrt(rx * rx + rz * rz)
        if (rLen < 1e-5f) {
            pose.toMatrix(outMatrix, 0)
            return
        }
        rx /= rLen
        rz /= rLen

        var dx = ry * normal[2] - rz * normal[1]
        var dy = rz * normal[0] - rx * normal[2]
        var dz = rx * normal[1] - ry * normal[0]
        val dLen = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        dx /= dLen
        dy /= dLen
        dz /= dLen

        outMatrix[0] = rx; outMatrix[4] = normal[0]; outMatrix[8] = dx; outMatrix[12] = pos[0]
        outMatrix[1] = ry; outMatrix[5] = normal[1]; outMatrix[9] = dy; outMatrix[13] = pos[1]
        outMatrix[2] = rz; outMatrix[6] = normal[2]; outMatrix[10] = dz; outMatrix[14] = pos[2]
        outMatrix[3] = 0f; outMatrix[7] = 0f; outMatrix[11] = 0f; outMatrix[15] = 1f
    }

    private fun uploadPendingInstanceTexturesIfNeeded() {
        synchronized(kolamBitmapLock) {
            if (!instanceTexturesDirty) return

            val staleIds = instanceTextureIds.keys.filter { it !in activeInstanceBitmaps.keys }
            if (staleIds.isNotEmpty()) {
                val toDelete = IntArray(staleIds.size) { idx ->
                    instanceTextureIds.remove(staleIds[idx]) ?: 0
                }
                GLES20.glDeleteTextures(toDelete.size, toDelete, 0)
            }

            for ((id, bmp) in activeInstanceBitmaps) {
                if (bmp.isRecycled) continue
                val texId = instanceTextureIds[id] ?: run {
                    val ids = IntArray(1)
                    GLES20.glGenTextures(1, ids, 0)
                    val created = ids[0]
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, created)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                    instanceTextureIds[id] = created
                    created
                }
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
                GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            }
            instanceTexturesDirty = false
        }
    }

    private fun emitScanStatusThrottled(
        surfaceType: DetectedSurfaceType,
        confidence: Float,
        label: String
    ) {
        val now = System.currentTimeMillis()
        if (now - lastStatusEmitMs < 280L) return
        lastStatusEmitMs = now
        val refScale = currentInstanceTransforms.firstOrNull()?.scale ?: 1.0f
        val result = ArSurfaceDetectionResult(
            surfaceType = surfaceType,
            confidence = confidence,
            bestXNorm = 0f,
            bestYNorm = 0f,
            suggestedTiltDeg = if (surfaceType == DetectedSurfaceType.WALL) 0f else 52f,
            suggestedScale = refScale,
            statusLabel = label
        )
        mainHandler.post { onSurfaceStatus(result) }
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
        private const val BASE_HALF_EXTENT_METERS = 0.30f // 0.60m x 0.60m base physical Kolam size
        private const val SURFACE_NORMAL_OFFSET_METERS = 0.0015f // 1.5mm anti-flicker offset along normal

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

        private const val COLOR_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec4 aPosition;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
            }
        """

        private const val COLOR_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """

        private const val QUAD_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
                vTexCoord = aTexCoord;
            }
        """

        private const val QUAD_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uOpacity;
            uniform vec3 uLightColor;
            varying vec2 vTexCoord;
            void main() {
                vec4 tex = texture2D(uTexture, vTexCoord);
                if (tex.a < 0.01) discard;
                gl_FragColor = vec4(tex.rgb * uLightColor, tex.a) * uOpacity;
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

        private fun buildCornerFrameVertices(half: Float): FloatArray {
            val c = half * 0.24f
            return floatArrayOf(
                -half, 0f, -half, -half + c, 0f, -half,
                -half, 0f, -half, -half, 0f, -half + c,
                +half, 0f, -half, +half - c, 0f, -half,
                +half, 0f, -half, +half, 0f, -half + c,
                -half, 0f, +half, -half + c, 0f, +half,
                -half, 0f, +half, -half, 0f, +half - c,
                +half, 0f, +half, +half - c, 0f, +half,
                +half, 0f, +half, +half, 0f, +half - c
            )
        }

        private fun buildCircleVertices(radius: Float, segments: Int): FloatArray {
            val verts = FloatArray(segments * 3)
            for (i in 0 until segments) {
                val angle = (2.0 * PI * i / segments)
                verts[i * 3] = (cos(angle) * radius).toFloat()
                verts[i * 3 + 1] = 0f
                verts[i * 3 + 2] = (sin(angle) * radius).toFloat()
            }
            return verts
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            return shader
        }

        private fun createProgram(vertexSource: String, fragmentSource: String): Int {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
            return GLES20.glCreateProgram().also { program ->
                GLES20.glAttachShader(program, vs)
                GLES20.glAttachShader(program, fs)
                GLES20.glLinkProgram(program)
                GLES20.glDeleteShader(vs)
                GLES20.glDeleteShader(fs)
            }
        }
    }
}
