package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.engine.BoxPlayEngine
import com.example.engine.DotCoord
import com.example.engine.DotShape
import com.example.engine.DrawAxisMode
import com.example.engine.DrawCanvasTool
import com.example.engine.FloorAlignmentMode
import com.example.engine.GateCoord
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.LoopHandleInfo
import com.example.engine.LoopHandleKey
import com.example.engine.MarkerBrushStyle
import com.example.engine.PerfectFreehandEngine
import com.example.engine.PrastaramEngine
import com.example.engine.SampledMarkerStroke
import com.example.engine.SplatterColorSource
import com.example.engine.SplatterShape
import com.example.engine.SplatterStyleConfig
import com.example.export.KolamPdfExporter
import com.example.ui.DotEditTool
import com.example.ui.GateToggleFeedback
import com.example.ui.LearnDotCountMode
import com.example.ui.SplatterBurstType
import com.example.ui.SplatterParticle
import com.example.ui.TracePracticeUiState
import com.example.ui.util.KolamHaptics
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import com.example.ui.screens.computeFloorScaleMetrics
import com.example.ui.screens.formatFloorMeasure
import com.example.ui.theme.EmeraldAligned
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NewPaletteStrokeColors
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.StatusCaution
import com.example.ui.theme.StatusSafe
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class PointerTelemetry(
    val isActive: Boolean = false,
    val isWeaving: Boolean = false,
    val screenOffset: Offset = Offset.Zero,
    val worldX: Float = 0f,
    val worldY: Float = 0f,
    val alignedAxisLabel: String? = null,
    val hoveredGate: GateCoord? = null,
    val hoveredDiagCenter: DotCoord? = null,
    val activeHandleKey: LoopHandleKey? = null,
    val activeHandleDot: DotCoord? = null
)

private data class WeaveTrailPoint(
    val worldX: Float,
    val worldY: Float,
    val createdAtMs: Long
)

data class DotLineCountInfo(
    val index: Int,
    val lineKey: Int,
    val dots: List<DotCoord>,
    val worldPos: Float,
    val minOtherWorld: Float,
    val maxOtherWorld: Float
)

fun computeRowDotCounts(dots: List<DotCoord>): List<DotLineCountInfo> {
    if (dots.isEmpty()) return emptyList()
    return dots
        .groupBy { it.y2 }
        .entries
        .sortedBy { it.key }
        .mapIndexed { idx, (y2, rowDots) ->
            val sorted = rowDots.sortedBy { it.x2 }
            DotLineCountInfo(
                index = idx + 1,
                lineKey = y2,
                dots = sorted,
                worldPos = y2 / 2f,
                minOtherWorld = sorted.first().worldX,
                maxOtherWorld = sorted.last().worldX
            )
        }
}

fun computeColumnDotCounts(dots: List<DotCoord>): List<DotLineCountInfo> {
    if (dots.isEmpty()) return emptyList()
    return dots
        .groupBy { it.x2 }
        .entries
        .sortedBy { it.key }
        .mapIndexed { idx, (x2, colDots) ->
            val sorted = colDots.sortedBy { it.y2 }
            DotLineCountInfo(
                index = idx + 1,
                lineKey = x2,
                dots = sorted,
                worldPos = x2 / 2f,
                minOtherWorld = sorted.first().worldY,
                maxOtherWorld = sorted.last().worldY
            )
        }
}

@Composable
fun KolamStageCanvas(
    design: KolamDesign,
    geometry: KolamGeometry,
    settings: AppSettings,
    zoom: Float,
    panX: Float,
    panY: Float,
    isLearnMode: Boolean,
    playbackProgress: Float = 1f,
    boxPlayEnabled: Boolean = false,
    boxCenterX: Float = 0f,
    boxCenterY: Float = 0f,
    boxHalfSizeGrid: Float = 1.7f,
    boxOutsideOpacity: Float = 0.22f,
    boxLocked: Boolean = false,
    onMoveBox: ((Float, Float) -> Unit)? = null,
    onResizeBox: ((Float) -> Unit)? = null,
    onLongPressPreview: ((Boolean) -> Unit)? = null,
    showGridLines: Boolean = true,
    showSymmetryGuides: Boolean = false,
    axisMode: DrawAxisMode = DrawAxisMode.BOTH,
    mirrorEnabled: Boolean = true,
    onCanvasEditMode: Boolean = false,
    tipEditMode: Boolean = true,
    panMode: Boolean = false,
    activeTool: DrawCanvasTool = if (panMode) DrawCanvasTool.PAN else DrawCanvasTool.WEAVE,
    activeMarkerColorHex: String = "#FDE047",
    activeMarkerWidthDp: Float = 12f,
    activeMarkerBrushStyle: MarkerBrushStyle = MarkerBrushStyle.CHALK,
    activeMarkerOpacity: Float = 1f,
    markerStabilizerEnabled: Boolean = true,
    markerEraserActive: Boolean = false,
    smartLoopCloseEnabled: Boolean = true,
    markerMirrorEnabled: Boolean = false,
    markerDotClearanceEnabled: Boolean = true,
    ghostGuideEnabled: Boolean = true,
    highlightActiveStep: Boolean = true,
    totalStepParts: Int = 1,
    onCommitMarkerStroke: ((List<GridPoint>, Boolean) -> Unit)? = null,
    onEraseMarkerStrokeAt: ((Float, Float, Float, Float, Boolean) -> Boolean)? = null,
    onDrawGestureStart: (() -> Unit)? = null,
    dotEditTool: DotEditTool = DotEditTool.TOGGLE,
    dotEditSymmetry: Int = 4,
    particles: List<SplatterParticle> = emptyList(),
    onTransformGesture: (
        zoomDelta: Float,
        panDx: Float,
        panDy: Float,
        focalOffsetX: Float,
        focalOffsetY: Float,
        maxPanX: Float,
        maxPanY: Float
    ) -> Unit,
    onDoubleTapResetZoom: (() -> Unit)? = null,
    onStageTap: (() -> Unit)? = null,
    onGateInteract: ((GateCoord, Boolean?) -> GateToggleFeedback)? = null,
    onDiagCrossTap: ((DotCoord) -> Unit)? = null,
    onChalkTrail: ((Float, Float) -> Unit)? = null,
    onDotTap: ((DotCoord) -> Unit)? = null,
    onBeginHandleDrag: (() -> Unit)? = null,
    onMoveHandle: ((LoopHandleKey, Float, Float) -> Unit)? = null,
    onEndHandleDrag: (() -> Unit)? = null,
    onResetHandle: ((LoopHandleKey) -> Unit)? = null,
    onPointerAlignmentChange: ((String?) -> Unit)? = null,
    traceReferenceImage: ImageBitmap? = null,
    traceReferenceOpacity: Float = 0.30f,
    tracePracticeState: TracePracticeUiState? = null,
    onTracePoint: ((Float, Float) -> Unit)? = null,
    onTraceStrokeEnd: (() -> Unit)? = null,
    dotCountMode: LearnDotCountMode = LearnDotCountMode.OFF,
    highlightedDotAxisIsRow: Boolean = true,
    highlightedDotLineKey: Int? = null,
    topSafePadding: androidx.compose.ui.unit.Dp = 0.dp,
    bottomSafePadding: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isDarkTheme = LocalIsDarkTheme.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceContainerLow = MaterialTheme.colorScheme.surfaceContainerLow
    val accentPrimary = MaterialTheme.colorScheme.primary
    val accentTertiary = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error
    val loupeSurfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val loupeBadgeBg = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    val loupeBadgeText = MaterialTheme.colorScheme.onSurface
    var pointerState by remember { mutableStateOf(PointerTelemetry()) }
    val weaveTrail = remember { mutableStateListOf<WeaveTrailPoint>() }
    val liveMarkerPoints = remember { mutableStateListOf<GridPoint>() }
    var liveMarkerSnapClosed by remember { mutableStateOf(false) }
    var animClockMs by remember { mutableLongStateOf(0L) }
    val cachedRowCounts = remember(design.dots) { computeRowDotCounts(design.dots) }
    val cachedColCounts = remember(design.dots) { computeColumnDotCounts(design.dots) }
    val badgeTextPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        }
    }

    LaunchedEffect(activeTool, markerEraserActive, isLearnMode, onCanvasEditMode) {
        if (isLearnMode || onCanvasEditMode || activeTool != DrawCanvasTool.MARKER || markerEraserActive) {
            liveMarkerPoints.clear()
            liveMarkerSnapClosed = false
        }
    }

    val isTraceBeaconActive = isLearnMode &&
        tracePracticeState?.enabled == true &&
        !tracePracticeState.isCompleted
    val hasActiveFx = (settings.inkSplatterEffects && particles.isNotEmpty()) ||
        weaveTrail.isNotEmpty() ||
        isTraceBeaconActive

    LaunchedEffect(settings.inkSplatterEffects, settings.splatterTrailEnabled) {
        if (!settings.inkSplatterEffects || !settings.splatterTrailEnabled) {
            weaveTrail.clear()
        }
    }

    LaunchedEffect(hasActiveFx) {
        if (!hasActiveFx) return@LaunchedEffect
        while (true) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                animClockMs = now
                if (weaveTrail.isNotEmpty()) {
                    weaveTrail.removeAll { now - it.createdAtMs > 260L }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val showDotRulerRows = isLearnMode && design.dots.isNotEmpty() &&
            (dotCountMode == LearnDotCountMode.ROWS || dotCountMode == LearnDotCountMode.BOTH)
        val showDotRulerCols = isLearnMode && design.dots.isNotEmpty() &&
            (dotCountMode == LearnDotCountMode.COLUMNS || dotCountMode == LearnDotCountMode.BOTH)
        val rulerExtraLeft = if (showDotRulerRows) 0.55f else 0f
        val rulerExtraTop = if (showDotRulerCols) 0.55f else 0f
        val fitMinX = geometry.minX - rulerExtraLeft
        val fitMaxX = geometry.maxX
        val fitMinY = geometry.minY - rulerExtraTop
        val fitMaxY = geometry.maxY

        val rawGridCenterX = (fitMinX + fitMaxX) * 0.5f
        val rawGridCenterY = (fitMinY + fitMaxY) * 0.5f
        val rawSpanX = (fitMaxX - fitMinX).coerceAtLeast(1.8f)
        val rawSpanY = (fitMaxY - fitMinY).coerceAtLeast(1.8f)
        val radFit = design.rotationDegrees * PI.toFloat() / 180f
        val absCos = abs(cos(radFit))
        val absSin = abs(sin(radFit))
        val rotSpanX = (rawSpanX * absCos + rawSpanY * absSin).coerceAtLeast(1.8f)
        val rotSpanY = (rawSpanX * absSin + rawSpanY * absCos).coerceAtLeast(1.8f)

        val topSafePx = with(density) { topSafePadding.toPx() }
        val bottomSafePx = with(density) { bottomSafePadding.toPx() }
        val rawAvailHeightPx = heightPx - topSafePx - bottomSafePx
        val minAvailHeightPx = with(density) { 72.dp.toPx() }
        val availHeightPx = rawAvailHeightPx.coerceAtLeast(minAvailHeightPx)
        val safeCenterY = if (rawAvailHeightPx >= 48f) {
            topSafePx + rawAvailHeightPx * 0.5f
        } else {
            ((topSafePx + (heightPx - bottomSafePx)) * 0.5f).coerceIn(heightPx * 0.22f, heightPx * 0.78f)
        }

        val fitFillX = if (isLearnMode) 0.88f else 0.86f
        val fitFillY = if (isLearnMode) 0.88f else 0.86f
        val rawBaseFitScale = min(widthPx * fitFillX / rotSpanX, availHeightPx * fitFillY / rotSpanY)

        // Freeze camera center & scale while dragging a green dot so the canvas never jumps under the user's finger
        var frozenHandleViewport by remember { mutableStateOf<Triple<Float, Float, Float>?>(null) }
        val activeFrozen = if (pointerState.activeHandleKey != null) {
            frozenHandleViewport ?: Triple(rawGridCenterX, rawGridCenterY, rawBaseFitScale).also {
                frozenHandleViewport = it
            }
        } else {
            if (frozenHandleViewport != null) frozenHandleViewport = null
            null
        }
        val gridCenterX = activeFrozen?.first ?: rawGridCenterX
        val gridCenterY = activeFrozen?.second ?: rawGridCenterY
        val baseFitScale = activeFrozen?.third ?: rawBaseFitScale

        val spacingFactor = if (isLearnMode) 1f else (settings.dotSpacingPx / 48f).coerceIn(0.65f, 1.45f)
        val effectiveScale = (baseFitScale * spacingFactor).coerceAtLeast(16f) * zoom

        val stageCenterX = widthPx * 0.5f + panX
        val stageCenterY = safeCenterY + panY

        // Keep latest reactive state accessible inside a non-restarting pointerInput block
        val latestDensity by rememberUpdatedState(density)
        val latestDesign by rememberUpdatedState(design)
        val latestGeometry by rememberUpdatedState(geometry)
        val latestSettings by rememberUpdatedState(settings)
        val latestEffectiveScale by rememberUpdatedState(effectiveScale)
        val latestStageCenterX by rememberUpdatedState(stageCenterX)
        val latestStageCenterY by rememberUpdatedState(stageCenterY)
        val latestGridCenterX by rememberUpdatedState(gridCenterX)
        val latestGridCenterY by rememberUpdatedState(gridCenterY)
        val latestWidthPx by rememberUpdatedState(widthPx)
        val latestHeightPx by rememberUpdatedState(heightPx)
        val latestSafeCenterY by rememberUpdatedState(safeCenterY)
        val latestTracePracticeState by rememberUpdatedState(tracePracticeState)
        val latestOnTracePoint by rememberUpdatedState(onTracePoint)
        val latestOnTraceStrokeEnd by rememberUpdatedState(onTraceStrokeEnd)
        val latestBoxPlayEnabled by rememberUpdatedState(boxPlayEnabled)
        val latestBoxLocked by rememberUpdatedState(boxLocked)
        val latestBoxCenterX by rememberUpdatedState(boxCenterX)
        val latestBoxCenterY by rememberUpdatedState(boxCenterY)
        val latestBoxHalfSize by rememberUpdatedState(boxHalfSizeGrid)
        val latestOnCanvasEdit by rememberUpdatedState(onCanvasEditMode)
        val latestTipEditMode by rememberUpdatedState(tipEditMode)
        val latestPanMode by rememberUpdatedState(panMode)
        val latestActiveTool by rememberUpdatedState(activeTool)
        val latestActiveMarkerWidthDp by rememberUpdatedState(activeMarkerWidthDp)
        val latestMarkerStabilizerEnabled by rememberUpdatedState(markerStabilizerEnabled)
        val latestMarkerEraserActive by rememberUpdatedState(markerEraserActive)
        val latestSmartLoopCloseEnabled by rememberUpdatedState(smartLoopCloseEnabled)
        val latestMarkerDotClearanceEnabled by rememberUpdatedState(markerDotClearanceEnabled)
        val latestOnCommitMarkerStroke by rememberUpdatedState(onCommitMarkerStroke)
        val latestOnEraseMarkerStrokeAt by rememberUpdatedState(onEraseMarkerStrokeAt)
        val latestOnDrawGestureStart by rememberUpdatedState(onDrawGestureStart)
        val latestDotEditTool by rememberUpdatedState(dotEditTool)
        val latestOnTransform by rememberUpdatedState(onTransformGesture)
        val latestOnDoubleTapReset by rememberUpdatedState(onDoubleTapResetZoom)
        val latestOnStageTap by rememberUpdatedState(onStageTap)
        val latestOnGateInteract by rememberUpdatedState(onGateInteract)
        val latestOnDiagCrossTap by rememberUpdatedState(onDiagCrossTap)
        val latestOnChalkTrail by rememberUpdatedState(onChalkTrail)
        val latestOnDotTap by rememberUpdatedState(onDotTap)
        val latestOnBeginHandleDrag by rememberUpdatedState(onBeginHandleDrag)
        val latestOnMoveHandle by rememberUpdatedState(onMoveHandle)
        val latestOnEndHandleDrag by rememberUpdatedState(onEndHandleDrag)
        val latestOnResetHandle by rememberUpdatedState(onResetHandle)
        val latestOnMoveBox by rememberUpdatedState(onMoveBox)
        val latestOnResizeBox by rememberUpdatedState(onResizeBox)
        val latestOnLongPressPreview by rememberUpdatedState(onLongPressPreview)
        val latestOnPointerAlign by rememberUpdatedState(onPointerAlignmentChange)

        fun screenToWorldLive(sx: Float, sy: Float): Pair<Float, Float> {
            val scale = latestEffectiveScale.coerceAtLeast(1f)
            val dx = (sx - latestStageCenterX) / scale
            val dy = (sy - latestStageCenterY) / scale
            val rad = -latestDesign.rotationDegrees * PI.toFloat() / 180f
            val cosR = cos(rad)
            val sinR = sin(rad)
            val wx = dx * cosR - dy * sinR + latestGridCenterX
            val wy = dx * sinR + dy * cosR + latestGridCenterY
            return wx to wy
        }

        fun worldToScreenLive(wx: Float, wy: Float): Offset {
            val rad = latestDesign.rotationDegrees * PI.toFloat() / 180f
            val cosR = cos(rad)
            val sinR = sin(rad)
            val rx = (wx - latestGridCenterX) * cosR - (wy - latestGridCenterY) * sinR
            val ry = (wx - latestGridCenterX) * sinR + (wy - latestGridCenterY) * cosR
            return Offset(
                latestStageCenterX + rx * latestEffectiveScale,
                latestStageCenterY + ry * latestEffectiveScale
            )
        }

        val cachedBoxPlayPlan = remember(
            geometry,
            boxCenterX,
            boxCenterY,
            boxHalfSizeGrid,
            design.rotationDegrees,
            isLearnMode,
            boxPlayEnabled
        ) {
            if (isLearnMode && boxPlayEnabled) {
                BoxPlayEngine.buildBoxPlayPlan(
                    geometry = geometry,
                    boxCenterX = boxCenterX,
                    boxCenterY = boxCenterY,
                    boxHalfSizeGrid = boxHalfSizeGrid,
                    rotationDegrees = design.rotationDegrees
                )
            } else {
                null
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLearnMode) {
                    var lastBackgroundTapTimeMs = 0L
                    var lastBackgroundTapPos = Offset.Zero
                    var lastHandleTapTimeMs = 0L
                    var lastHandleTapKey: LoopHandleKey? = null
                    val touchSlopPx = 7.dp.toPx()
                    val holdTouchSlopPx = 14.dp.toPx()
                    val doubleTapDistPx = 42.dp.toPx()
                    val handleHitPx = 25.dp.toPx()

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val (downWx, downWy) = screenToWorldLive(downPos.x, downPos.y)
                        val maxPanX = max(latestWidthPx * 0.72f, 420f)
                        val maxPanY = max(latestHeightPx * 0.72f, 420f)

                        if (isLearnMode) {
                            val isTracingActive = latestTracePracticeState?.enabled == true &&
                                !latestTracePracticeState!!.isCompleted &&
                                latestOnTracePoint != null
                            val boxCenterScreen = worldToScreenLive(latestBoxCenterX, latestBoxCenterY)
                            val boxHalfPx = latestBoxHalfSize * latestEffectiveScale
                            val cornerTouchRadius = 38.dp.toPx()
                            val cornerPoints = listOf(
                                Offset(boxCenterScreen.x - boxHalfPx, boxCenterScreen.y - boxHalfPx),
                                Offset(boxCenterScreen.x + boxHalfPx, boxCenterScreen.y - boxHalfPx),
                                Offset(boxCenterScreen.x - boxHalfPx, boxCenterScreen.y + boxHalfPx),
                                Offset(boxCenterScreen.x + boxHalfPx, boxCenterScreen.y + boxHalfPx)
                            )
                            val touchingResize = !isTracingActive && latestBoxPlayEnabled && !latestBoxLocked &&
                                cornerPoints.any { corner ->
                                    hypot(downPos.x - corner.x, downPos.y - corner.y) < cornerTouchRadius
                                }
                            val touchingBoxMove = !isTracingActive && latestBoxPlayEnabled && !latestBoxLocked && !touchingResize &&
                                downPos.x in (boxCenterScreen.x - boxHalfPx)..(boxCenterScreen.x + boxHalfPx) &&
                                downPos.y in (boxCenterScreen.y - boxHalfPx)..(boxCenterScreen.y + boxHalfPx)

                            var isMultiTouch = false
                            var moved = false
                            var holdTriggered = false
                            var traceStrokeActive = false
                            val downTime = System.currentTimeMillis()
                            val holdThresholdMs = 180L

                            if (isTracingActive) {
                                traceStrokeActive = true
                                latestOnTracePoint?.invoke(downWx, downWy)
                            }

                            try {
                                while (true) {
                                    val canTriggerHold = !isTracingActive && !moved && !holdTriggered && !isMultiTouch &&
                                        !touchingResize && !touchingBoxMove && latestSettings.tapHoldFullPreview
                                    val event = if (canTriggerHold) {
                                        val remaining = (holdThresholdMs - (System.currentTimeMillis() - downTime)).coerceAtLeast(1L)
                                        val timedEvent = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                        if (timedEvent == null) {
                                            holdTriggered = true
                                            latestOnLongPressPreview?.invoke(true)
                                            continue
                                        }
                                        timedEvent
                                    } else {
                                        awaitPointerEvent()
                                    }
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) {
                                        if (traceStrokeActive) {
                                            traceStrokeActive = false
                                            if (!isMultiTouch) {
                                                latestOnTraceStrokeEnd?.invoke()
                                            }
                                        } else if (holdTriggered) {
                                            holdTriggered = false
                                            latestOnLongPressPreview?.invoke(false)
                                        } else if (!isTracingActive && !isMultiTouch && !moved && !touchingResize && !touchingBoxMove) {
                                            val now = System.currentTimeMillis()
                                            if (now - lastBackgroundTapTimeMs < 280L &&
                                                hypot(downPos.x - lastBackgroundTapPos.x, downPos.y - lastBackgroundTapPos.y) < doubleTapDistPx
                                            ) {
                                                // Revert the first tap's toggle so double-tap cleanly resets zoom without changing playback state
                                                latestOnStageTap?.invoke()
                                                latestOnDoubleTapReset?.invoke()
                                                lastBackgroundTapTimeMs = 0L
                                            } else {
                                                latestOnStageTap?.invoke()
                                                lastBackgroundTapTimeMs = now
                                                lastBackgroundTapPos = downPos
                                            }
                                        }
                                        break
                                    }

                                    if (pressed.size >= 2) {
                                        isMultiTouch = true
                                        traceStrokeActive = false
                                        if (holdTriggered) {
                                            holdTriggered = false
                                            latestOnLongPressPreview?.invoke(false)
                                        }
                                        val zoomDelta = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = true)
                                        val focalX = if (centroid != Offset.Unspecified) centroid.x - latestWidthPx * 0.5f else 0f
                                        val focalY = if (centroid != Offset.Unspecified) centroid.y - latestSafeCenterY else 0f
                                        latestOnTransform(zoomDelta, pan.x, pan.y, focalX, focalY, maxPanX, maxPanY)
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (!isMultiTouch) {
                                        val c = pressed.first()
                                        if (traceStrokeActive) {
                                            val (twx, twy) = screenToWorldLive(c.position.x, c.position.y)
                                            latestOnTracePoint?.invoke(twx, twy)
                                            c.consume()
                                            continue
                                        }
                                        val dragDelta = c.position - c.previousPosition
                                        val effectiveSlop = if (latestSettings.tapHoldFullPreview && !touchingResize && !touchingBoxMove) {
                                            holdTouchSlopPx
                                        } else {
                                            touchSlopPx
                                        }
                                        if (hypot(c.position.x - downPos.x, c.position.y - downPos.y) > effectiveSlop) {
                                            moved = true
                                        }
                                        if (touchingResize) {
                                            val curCenter = worldToScreenLive(latestBoxCenterX, latestBoxCenterY)
                                            val prevDist = max(
                                                abs(c.previousPosition.x - curCenter.x),
                                                abs(c.previousPosition.y - curCenter.y)
                                            )
                                            val curDist = max(
                                                abs(c.position.x - curCenter.x),
                                                abs(c.position.y - curCenter.y)
                                            )
                                            val deltaGrid = (curDist - prevDist) / latestEffectiveScale.coerceAtLeast(1f)
                                            latestOnResizeBox?.invoke(deltaGrid)
                                            c.consume()
                                        } else if (touchingBoxMove) {
                                            val invScale = 1f / latestEffectiveScale.coerceAtLeast(1f)
                                            val radNeg = -latestDesign.rotationDegrees * PI.toFloat() / 180f
                                            val cosN = cos(radNeg)
                                            val sinN = sin(radNeg)
                                            val dxGrid = (dragDelta.x * cosN - dragDelta.y * sinN) * invScale
                                            val dyGrid = (dragDelta.x * sinN + dragDelta.y * cosN) * invScale
                                            latestOnMoveBox?.invoke(dxGrid, dyGrid)
                                            c.consume()
                                        } else {
                                            if (!moved && !holdTriggered &&
                                                System.currentTimeMillis() - downTime >= holdThresholdMs &&
                                                latestSettings.tapHoldFullPreview
                                            ) {
                                                holdTriggered = true
                                                latestOnLongPressPreview?.invoke(true)
                                            }
                                            if (moved && !holdTriggered) {
                                                latestOnTransform(1f, dragDelta.x, dragDelta.y, 0f, 0f, maxPanX, maxPanY)
                                                c.consume()
                                            }
                                        }
                                    }
                                }
                            } finally {
                                if (holdTriggered) {
                                    latestOnLongPressPreview?.invoke(false)
                                }
                            }
                        } else {
                            // DRAW MODE: Smooth multi-touch pinch/pan + freehand marker pen + green-dot loop handle dragging + weave + 1-finger pan
                            var isMultiTouch = false
                            val isDotEditActive = latestOnCanvasEdit
                            val isMarkerPenMode = latestActiveTool == DrawCanvasTool.MARKER &&
                                !latestMarkerEraserActive &&
                                !isDotEditActive &&
                                latestOnCommitMarkerStroke != null
                            val isMarkerEraserMode = latestActiveTool == DrawCanvasTool.MARKER &&
                                latestMarkerEraserActive &&
                                !isDotEditActive &&
                                latestOnEraseMarkerStrokeAt != null
                            val isAnyMarkerMode = isMarkerPenMode || isMarkerEraserMode
                            var isSingleFingerPan = !isAnyMarkerMode && (latestPanMode || latestActiveTool == DrawCanvasTool.PAN)
                            var isWeaveDragActive = false
                            var dragTargetGateState: Boolean? = null
                            var staggeredDragTargetState: Boolean? = null
                            var diagDragTargetState: Boolean? = null
                            var lastTouchedGate: GateCoord? = null
                            var lastAnchorDot: DotCoord? = null
                            var hasDraggedSignificantly = false
                            var prevScreenPos = downPos
                            var prevMarkerSampleScreenPos = downPos
                            val markerSampleSpacingPx = with(latestDensity) { 2.8.dp.toPx() }
                            var liveMarkerLength = 0f
                            var eraseGestureUndoRecorded = false
                            var drawAutoCollapsedThisGesture = false

                            val hitHandle: LoopHandleInfo? = if (
                                !isAnyMarkerMode &&
                                !isDotEditActive &&
                                !isSingleFingerPan &&
                                !latestDesign.hideAutoWeave &&
                                latestTipEditMode &&
                                latestOnMoveHandle != null
                            ) {
                                val maxHandleGridDist = max(0.32f, handleHitPx / latestEffectiveScale.coerceAtLeast(16f))
                                findNearestLoopHandle(downWx, downWy, latestGeometry.loopHandles, maxHandleGridDist)
                            } else {
                                null
                            }
                            var isHandleDragStarted = false

                            val initialDiagCenter = if (
                                !isAnyMarkerMode &&
                                hitHandle == null &&
                                !isDotEditActive &&
                                !isSingleFingerPan &&
                                !latestDesign.hideAutoWeave &&
                                latestSettings.showGates
                            ) {
                                findNearestDiagCenter(downWx, downWy, latestGeometry.diagCrossCenters, maxDistGrid = 0.29f)
                            } else {
                                null
                            }

                            val initialGate = if (
                                initialDiagCenter == null &&
                                !isAnyMarkerMode &&
                                hitHandle == null &&
                                !isDotEditActive &&
                                !isSingleFingerPan &&
                                !latestDesign.hideAutoWeave
                            ) {
                                findNearestGate(downWx, downWy, latestGeometry.gateSites, maxDistGrid = 0.48f)
                            } else {
                                null
                            }
                            if (!isAnyMarkerMode && hitHandle == null && !isDotEditActive && !isSingleFingerPan) {
                                lastAnchorDot = findNearestDot(downWx, downWy, latestDesign.dots, maxDistGrid = 0.44f)
                            }

                            // Determine if user started outside the Kolam bounds (in open margin) -> allow natural 1-finger pan!
                            val geom = latestGeometry
                            val outsideLatticeMargin = !isAnyMarkerMode && hitHandle == null && !isDotEditActive && initialDiagCenter == null && initialGate == null && lastAnchorDot == null && (
                                downWx < geom.minX - 0.65f ||
                                    downWx > geom.maxX + 0.65f ||
                                    downWy < geom.minY - 0.65f ||
                                    downWy > geom.maxY + 0.65f
                                )
                            if (outsideLatticeMargin) {
                                isSingleFingerPan = true
                            }

                            val markerStabilizer = PerfectFreehandEngine.OneEuroStabilizer()
                            if (isMarkerPenMode) {
                                liveMarkerPoints.clear()
                                markerStabilizer.reset()
                                markerStabilizer.filter(downPos.x, downPos.y, System.currentTimeMillis())
                                val startPt = GridPoint(downWx, downWy)
                                if (latestMarkerDotClearanceEnabled && latestDesign.dots.isNotEmpty()) {
                                    val liveClearanceR = PrastaramEngine.computeMarkerDotClearanceRadius(
                                        loopRadius = latestDesign.loopRadius,
                                        strokeWidthDp = latestActiveMarkerWidthDp
                                    )
                                    val safeStart = PrastaramEngine.enforceMarkerDotClearance(
                                        points = listOf(startPt),
                                        dots = latestDesign.dots,
                                        clearanceRadius = liveClearanceR,
                                        isClosed = false
                                    )
                                    liveMarkerPoints.addAll(safeStart)
                                } else {
                                    liveMarkerPoints.add(startPt)
                                }
                                liveMarkerSnapClosed = false
                                latestOnDrawGestureStart?.invoke()
                                drawAutoCollapsedThisGesture = true
                            } else if (isMarkerEraserMode) {
                                latestOnDrawGestureStart?.invoke()
                                drawAutoCollapsedThisGesture = true
                                val erasedDown = latestOnEraseMarkerStrokeAt?.invoke(
                                    downWx,
                                    downWy,
                                    latestEffectiveScale,
                                    latestDensity.density,
                                    true
                                ) == true
                                if (erasedDown) {
                                    eraseGestureUndoRecorded = true
                                }
                            }

                            fun updatePointerOverlay(
                                pos: Offset,
                                wx: Float,
                                wy: Float,
                                weaving: Boolean,
                                activeHandle: LoopHandleInfo? = null
                            ) {
                                val axis = if (latestSettings.symmetryGuides) {
                                    detectAxisAlignment(wx - latestGridCenterX, wy - latestGridCenterY)
                                } else {
                                    null
                                }
                                val nearDiag = if (!isAnyMarkerMode && !isDotEditActive && activeHandle == null && latestSettings.showGates) {
                                    findNearestDiagCenter(wx, wy, latestGeometry.diagCrossCenters, maxDistGrid = 0.29f)
                                } else {
                                    null
                                }
                                val nearGate = if (nearDiag == null && !isAnyMarkerMode && !isDotEditActive && activeHandle == null) {
                                    findNearestGate(wx, wy, latestGeometry.gateSites, maxDistGrid = 0.44f)
                                } else {
                                    null
                                }
                                pointerState = PointerTelemetry(
                                    isActive = true,
                                    isWeaving = weaving,
                                    screenOffset = pos,
                                    worldX = wx,
                                    worldY = wy,
                                    alignedAxisLabel = axis,
                                    hoveredGate = nearGate,
                                    hoveredDiagCenter = nearDiag,
                                    activeHandleKey = activeHandle?.key,
                                    activeHandleDot = activeHandle?.dot
                                )
                                latestOnPointerAlign?.invoke(axis)
                            }

                            fun interactGateIfNeeded(gate: GateCoord) {
                                if (gate == lastTouchedGate) return
                                val targetState = when {
                                    gate.isDiagonalCross -> {
                                        if (diagDragTargetState == null) {
                                            diagDragTargetState = !PrastaramEngine.isGateOpen(gate, latestDesign.openGates)
                                        }
                                        diagDragTargetState
                                    }
                                    gate.isStaggered -> {
                                        if (staggeredDragTargetState == null) {
                                            staggeredDragTargetState = !PrastaramEngine.isGateOpen(gate, latestDesign.openGates)
                                        }
                                        staggeredDragTargetState
                                    }
                                    else -> {
                                        if (dragTargetGateState == null) {
                                            dragTargetGateState = !PrastaramEngine.isGateOpen(gate, latestDesign.openGates)
                                        }
                                        dragTargetGateState
                                    }
                                }
                                lastTouchedGate = gate
                                val feedback = latestOnGateInteract?.invoke(gate, targetState)
                                    ?: GateToggleFeedback.NONE
                                val hapticsOn = latestSettings.hapticFeedbackEnabled
                                when (feedback) {
                                    GateToggleFeedback.CONNECTED -> {
                                        KolamHaptics.dotConnect(view, context, hapticsOn)
                                    }
                                    GateToggleFeedback.DISCONNECTED -> {
                                        KolamHaptics.dotDisconnect(view, context, hapticsOn)
                                    }
                                    GateToggleFeedback.SIKKU_COMPLETED -> {
                                        KolamHaptics.sikkuComplete(view, context, hapticsOn)
                                    }
                                    GateToggleFeedback.NONE -> Unit
                                }
                            }

                            if (!isSingleFingerPan) {
                                updatePointerOverlay(downPos, downWx, downWy, weaving = isMarkerPenMode, activeHandle = hitHandle)
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }

                                    if (pressed.isEmpty()) {
                                        // Finger lifted cleanly
                                        if (isMarkerPenMode) {
                                            if (!isMultiTouch && liveMarkerPoints.size >= 2) {
                                                latestOnCommitMarkerStroke?.invoke(
                                                    liveMarkerPoints.toList(),
                                                    liveMarkerSnapClosed
                                                )
                                            }
                                            liveMarkerPoints.clear()
                                            liveMarkerSnapClosed = false
                                        } else if (isMarkerEraserMode) {
                                            // Eraser commits per hit stroke
                                        } else if (isHandleDragStarted) {
                                            latestOnEndHandleDrag?.invoke()
                                        } else if (!isMultiTouch && !hasDraggedSignificantly) {
                                            if (hitHandle != null) {
                                                // Double-tap a pulled green dot to reset it smoothly
                                                val now = System.currentTimeMillis()
                                                if (lastHandleTapKey == hitHandle.key && now - lastHandleTapTimeMs < 340L) {
                                                    latestOnResetHandle?.invoke(hitHandle.key)
                                                    lastHandleTapKey = null
                                                    lastHandleTapTimeMs = 0L
                                                } else {
                                                    lastHandleTapKey = hitHandle.key
                                                    lastHandleTapTimeMs = now
                                                }
                                            } else if (isDotEditActive) {
                                                val rx2 = (downWx * 2f).roundToInt().let { v ->
                                                    val refParity = latestDesign.dots.firstOrNull()?.let { abs(it.x2) % 2 } ?: 0
                                                    if (abs(v) % 2 != refParity) {
                                                        if (downWx * 2f >= v) v + 1 else v - 1
                                                    } else v
                                                }
                                                val ry2 = (downWy * 2f).roundToInt().let { v ->
                                                    val refParity = latestDesign.dots.firstOrNull()?.let { abs(it.y2) % 2 } ?: 0
                                                    if (abs(v) % 2 != refParity) {
                                                        if (downWy * 2f >= v) v + 1 else v - 1
                                                    } else v
                                                }
                                                latestOnDotTap?.invoke(DotCoord(rx2, ry2))
                                            } else if (!latestPanMode && initialDiagCenter != null) {
                                                latestOnDiagCrossTap?.invoke(initialDiagCenter)
                                            } else if (!latestPanMode && initialGate != null) {
                                                interactGateIfNeeded(initialGate)
                                            } else {
                                                // Double-tap on empty background smoothly resets zoom & pan to 100%
                                                val now = System.currentTimeMillis()
                                                if (now - lastBackgroundTapTimeMs < 300L &&
                                                    hypot(downPos.x - lastBackgroundTapPos.x, downPos.y - lastBackgroundTapPos.y) < doubleTapDistPx
                                                ) {
                                                    latestOnDoubleTapReset?.invoke()
                                                    lastBackgroundTapTimeMs = 0L
                                                } else {
                                                    lastBackgroundTapTimeMs = now
                                                    lastBackgroundTapPos = downPos
                                                }
                                            }
                                        }
                                        pointerState = PointerTelemetry()
                                        latestOnPointerAlign?.invoke(null)
                                        break
                                    }

                                    if (pressed.size >= 2) {
                                        // Smooth centroid-anchored pinch-to-zoom & two-finger pan
                                        if (!isMultiTouch) {
                                            if (isMarkerPenMode) {
                                                liveMarkerPoints.clear()
                                                liveMarkerSnapClosed = false
                                            }
                                            if (isHandleDragStarted) {
                                                latestOnEndHandleDrag?.invoke()
                                                isHandleDragStarted = false
                                            }
                                            isMultiTouch = true
                                            pointerState = PointerTelemetry()
                                            latestOnPointerAlign?.invoke(null)
                                        }
                                        val zoomDelta = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = true)
                                        val focalX = if (centroid != Offset.Unspecified) centroid.x - latestWidthPx * 0.5f else 0f
                                        val focalY = if (centroid != Offset.Unspecified) centroid.y - latestSafeCenterY else 0f
                                        latestOnTransform(zoomDelta, pan.x, pan.y, focalX, focalY, maxPanX, maxPanY)
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (!isMultiTouch) {
                                        val c = pressed.first()
                                        val pos = c.position
                                        val deltaFromDown = hypot(pos.x - downPos.x, pos.y - downPos.y)
                                        val effectiveHandleSlop = if (hitHandle != null) touchSlopPx * 0.45f else touchSlopPx
                                        if (deltaFromDown > effectiveHandleSlop) {
                                            hasDraggedSignificantly = true
                                        }

                                        if (isMarkerPenMode) {
                                            val filteredPos = if (latestMarkerStabilizerEnabled) {
                                                markerStabilizer.filter(pos.x, pos.y, System.currentTimeMillis())
                                            } else {
                                                pos
                                            }
                                            val (wx, wy) = screenToWorldLive(filteredPos.x, filteredPos.y)
                                            val stepDist = hypot(filteredPos.x - prevMarkerSampleScreenPos.x, filteredPos.y - prevMarkerSampleScreenPos.y)
                                            val liveClearanceR = PrastaramEngine.computeMarkerDotClearanceRadius(
                                                loopRadius = latestDesign.loopRadius,
                                                strokeWidthDp = latestActiveMarkerWidthDp
                                            )
                                            if (stepDist >= markerSampleSpacingPx) {
                                                val prevPt = liveMarkerPoints.lastOrNull()
                                                val nextRaw = GridPoint(wx, wy)
                                                if (latestMarkerDotClearanceEnabled && latestDesign.dots.isNotEmpty()) {
                                                    if (prevPt != null) {
                                                        val safeSeg = PrastaramEngine.enforceMarkerDotClearance(
                                                            points = listOf(prevPt, nextRaw),
                                                            dots = latestDesign.dots,
                                                            clearanceRadius = liveClearanceR,
                                                            isClosed = false
                                                        )
                                                        for (pt in safeSeg.drop(1)) {
                                                            val last = liveMarkerPoints.lastOrNull()
                                                            if (last != null) {
                                                                liveMarkerLength += hypot(pt.x - last.x, pt.y - last.y)
                                                            }
                                                            liveMarkerPoints.add(pt)
                                                        }
                                                    } else {
                                                        val safeSingle = PrastaramEngine.enforceMarkerDotClearance(
                                                            points = listOf(nextRaw),
                                                            dots = latestDesign.dots,
                                                            clearanceRadius = liveClearanceR,
                                                            isClosed = false
                                                        )
                                                        liveMarkerPoints.addAll(safeSingle)
                                                    }
                                                } else {
                                                    if (prevPt != null) {
                                                        liveMarkerLength += hypot(nextRaw.x - prevPt.x, nextRaw.y - prevPt.y)
                                                    }
                                                    liveMarkerPoints.add(nextRaw)
                                                }
                                                prevMarkerSampleScreenPos = filteredPos
                                            }
                                            val snapRadiusGrid = max(
                                                0.36f,
                                                with(latestDensity) { 22.dp.toPx() } / latestEffectiveScale.coerceAtLeast(16f)
                                            )
                                            val originPt = liveMarkerPoints.firstOrNull()
                                            liveMarkerSnapClosed = latestSmartLoopCloseEnabled &&
                                                originPt != null &&
                                                liveMarkerPoints.size >= 4 &&
                                                liveMarkerLength >= 0.85f &&
                                                hypot(wx - originPt.x, wy - originPt.y) <= snapRadiusGrid
                                            updatePointerOverlay(pos = pos, wx = wx, wy = wy, weaving = true)
                                        } else if (isMarkerEraserMode) {
                                            val (wx, wy) = screenToWorldLive(pos.x, pos.y)
                                            val erased = latestOnEraseMarkerStrokeAt?.invoke(
                                                wx,
                                                wy,
                                                latestEffectiveScale,
                                                latestDensity.density,
                                                !eraseGestureUndoRecorded
                                            ) == true
                                            if (erased) {
                                                eraseGestureUndoRecorded = true
                                            }
                                            updatePointerOverlay(pos = pos, wx = wx, wy = wy, weaving = false)
                                        } else if (hitHandle != null) {
                                            val (wx, wy) = screenToWorldLive(pos.x, pos.y)
                                            if (hasDraggedSignificantly) {
                                                if (!isHandleDragStarted) {
                                                    isHandleDragStarted = true
                                                    if (!drawAutoCollapsedThisGesture) {
                                                        latestOnDrawGestureStart?.invoke()
                                                        drawAutoCollapsedThisGesture = true
                                                    }
                                                    latestOnBeginHandleDrag?.invoke()
                                                }
                                                latestOnMoveHandle?.invoke(hitHandle.key, wx, wy)
                                            }
                                            updatePointerOverlay(
                                                pos = pos,
                                                wx = wx,
                                                wy = wy,
                                                weaving = isHandleDragStarted,
                                                activeHandle = hitHandle
                                            )
                                        } else if (isSingleFingerPan || (isDotEditActive && hasDraggedSignificantly)) {
                                            if (hasDraggedSignificantly) {
                                                val panDelta = pos - prevScreenPos
                                                latestOnTransform(1f, panDelta.x, panDelta.y, 0f, 0f, maxPanX, maxPanY)
                                                pointerState = PointerTelemetry()
                                                latestOnPointerAlign?.invoke(null)
                                            }
                                        } else {
                                            val (wx, wy) = screenToWorldLive(pos.x, pos.y)
                                            if (hasDraggedSignificantly && !isWeaveDragActive) {
                                                isWeaveDragActive = true
                                                if (!drawAutoCollapsedThisGesture) {
                                                    latestOnDrawGestureStart?.invoke()
                                                    drawAutoCollapsedThisGesture = true
                                                }
                                                // Commit the starting gate first if finger began on one
                                                if (initialGate != null) {
                                                    interactGateIfNeeded(initialGate)
                                                }
                                            }
                                            updatePointerOverlay(pos, wx, wy, weaving = isWeaveDragActive)

                                            if (isWeaveDragActive) {
                                                // Record luminous chalk ribbon point & sprinkle subtle chalk trail only when Splatter & Trail are enabled
                                                if (latestSettings.inkSplatterEffects && latestSettings.splatterConfig.trailEnabled) {
                                                    val now = System.currentTimeMillis()
                                                    weaveTrail.add(WeaveTrailPoint(wx, wy, now))
                                                    if (weaveTrail.size > 28) weaveTrail.removeAt(0)
                                                    latestOnChalkTrail?.invoke(wx, wy)
                                                }

                                                // Interpolate along segment so fast swipes never skip gates or adjacent dot bridges
                                                val segDist = hypot(pos.x - prevScreenPos.x, pos.y - prevScreenPos.y)
                                                val steps = (segDist / 12f).roundToInt().coerceIn(1, 16)
                                                val sites = latestGeometry.gateSites
                                                val dots = latestDesign.dots
                                                for (s in 1..steps) {
                                                    val t = s.toFloat() / steps.toFloat()
                                                    val sx = prevScreenPos.x + (pos.x - prevScreenPos.x) * t
                                                    val sy = prevScreenPos.y + (pos.y - prevScreenPos.y) * t
                                                    val (swx, swy) = screenToWorldLive(sx, sy)
                                                    val nearGate = findNearestGate(swx, swy, sites, maxDistGrid = 0.39f)
                                                    if (nearGate != null) {
                                                        interactGateIfNeeded(nearGate)
                                                    }
                                                    val nearDot = findNearestDot(swx, swy, dots, maxDistGrid = 0.40f)
                                                    if (nearDot != null && nearDot != lastAnchorDot) {
                                                        val prevDot = lastAnchorDot
                                                        if (prevDot != null) {
                                                            val dx2 = abs(prevDot.x2 - nearDot.x2)
                                                            val dy2 = abs(prevDot.y2 - nearDot.y2)
                                                            when {
                                                                dx2 + dy2 == 2 -> {
                                                                    val bridgeGate = GateCoord(
                                                                        x2 = (prevDot.x2 + nearDot.x2) / 2,
                                                                        y2 = (prevDot.y2 + nearDot.y2) / 2
                                                                    )
                                                                    interactGateIfNeeded(bridgeGate)
                                                                }
                                                                (dx2 == 1 && dy2 == 2) || (dx2 == 2 && dy2 == 1) -> {
                                                                    val bridgeGate = GateCoord.staggered(
                                                                        x4 = prevDot.x2 + nearDot.x2,
                                                                        y4 = prevDot.y2 + nearDot.y2
                                                                    )
                                                                    interactGateIfNeeded(bridgeGate)
                                                                }
                                                                dx2 == 2 && dy2 == 2 -> {
                                                                    val cx2 = (prevDot.x2 + nearDot.x2) / 2
                                                                    val cy2 = (prevDot.y2 + nearDot.y2) / 2
                                                                    val sameSign = (nearDot.x2 - prevDot.x2) * (nearDot.y2 - prevDot.y2) > 0
                                                                    val diagGate = if (sameSign) {
                                                                        GateCoord.diagBackslash(cx2, cy2)
                                                                    } else {
                                                                        GateCoord.diagSlash(cx2, cy2)
                                                                    }
                                                                    interactGateIfNeeded(diagGate)
                                                                }
                                                            }
                                                        }
                                                        lastAnchorDot = nearDot
                                                    }
                                                }
                                            }
                                        }
                                        prevScreenPos = pos
                                        c.consume()
                                    }
                                }
                            } finally {
                                liveMarkerPoints.clear()
                                liveMarkerSnapClosed = false
                                if (isHandleDragStarted) {
                                    latestOnEndHandleDrag?.invoke()
                                }
                                pointerState = PointerTelemetry()
                                latestOnPointerAlign?.invoke(null)
                            }
                        }
                    }
                }
        ) {
            // Read animClockMs inside DrawScope so 60fps Choreographer ticks redraw cleanly
            val renderNowMs = if (animClockMs > 0L) animClockMs else System.currentTimeMillis()

            drawKolamStageContent(
                design = design,
                geometry = geometry,
                settings = settings,
                effectiveScale = effectiveScale,
                stageCenterX = stageCenterX,
                stageCenterY = stageCenterY,
                gridCenterX = gridCenterX,
                gridCenterY = gridCenterY,
                isLearnMode = isLearnMode,
                playbackProgress = playbackProgress,
                boxPlayEnabled = boxPlayEnabled,
                cachedBoxPlayPlan = cachedBoxPlayPlan,
                boxCenterX = boxCenterX,
                boxCenterY = boxCenterY,
                boxHalfSizeGrid = boxHalfSizeGrid,
                boxOutsideOpacity = boxOutsideOpacity,
                boxLocked = boxLocked,
                showGridLines = showGridLines,
                showSymmetryGuides = showSymmetryGuides,
                axisMode = axisMode,
                mirrorEnabled = mirrorEnabled,
                onCanvasEditMode = onCanvasEditMode,
                tipEditMode = tipEditMode && !panMode && activeTool == DrawCanvasTool.WEAVE && !design.hideAutoWeave,
                dotEditSymmetry = dotEditSymmetry,
                pointerState = pointerState,
                weaveTrail = weaveTrail,
                particles = particles,
                nowMs = renderNowMs,
                isLoupe = false,
                isDarkTheme = isDarkTheme,
                stageSurfaceColor = surfaceColor,
                stageContainerLowColor = surfaceContainerLow,
                accentPrimary = accentPrimary,
                accentTertiary = accentTertiary,
                errorColor = errorColor,
                surfaceContainerBg = loupeSurfaceColor,
                traceReferenceImage = traceReferenceImage,
                traceReferenceOpacity = traceReferenceOpacity,
                activeTool = activeTool,
                liveMarkerPoints = liveMarkerPoints,
                liveMarkerColorHex = activeMarkerColorHex,
                liveMarkerWidthDp = activeMarkerWidthDp,
                liveMarkerBrushStyle = activeMarkerBrushStyle,
                liveMarkerOpacity = activeMarkerOpacity,
                liveMarkerSnapClosed = liveMarkerSnapClosed,
                markerEraserActive = markerEraserActive,
                markerMirrorEnabled = markerMirrorEnabled,
                markerDotClearanceEnabled = markerDotClearanceEnabled,
                ghostGuideEnabled = ghostGuideEnabled,
                highlightActiveStep = highlightActiveStep,
                totalStepParts = totalStepParts,
                tracePracticeState = tracePracticeState,
                dotCountMode = dotCountMode,
                highlightedDotAxisIsRow = highlightedDotAxisIsRow,
                highlightedDotLineKey = highlightedDotLineKey,
                cachedRowCounts = cachedRowCounts,
                cachedColCounts = cachedColCounts,
                badgeTextPaint = badgeTextPaint
            )
        }

        // Floating 1.85× Touch Magnifier Loupe in Draw Mode
        if (!isLearnMode && settings.touchMagnifierLoupe && pointerState.isActive && !panMode && activeTool != DrawCanvasTool.PAN) {
            val loupeSizeDp = 122.dp
            val loupePx = with(density) { loupeSizeDp.toPx() }
            val fingerOffsetY = with(density) { 104.dp.toPx() }
            val lx = (pointerState.screenOffset.x - loupePx / 2f)
                .coerceIn(12f, (widthPx - loupePx - 12f).coerceAtLeast(12f))
            val ly = (pointerState.screenOffset.y - loupePx - fingerOffsetY * 0.55f)
                .let { preferred ->
                    if (preferred < 12f) {
                        (pointerState.screenOffset.y + 52f).coerceAtMost(heightPx - loupePx - 12f)
                    } else {
                        preferred
                    }
                }

            val hoveredGateState = pointerState.hoveredGate?.let { g ->
                PrastaramEngine.isGateOpen(g, design.openGates)
            }
            val borderCol = when {
                activeTool == DrawCanvasTool.MARKER && markerEraserActive -> errorColor
                liveMarkerSnapClosed -> EmeraldAligned
                pointerState.activeHandleKey != null -> StatusSafe
                settings.symmetryGuides && pointerState.alignedAxisLabel != null -> EmeraldAligned
                hoveredGateState == false -> accentPrimary
                hoveredGateState == true -> Color(0xFF0284C7)
                else -> accentPrimary
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                    .size(loupeSizeDp)
                    .shadow(14.dp, CircleShape, ambientColor = Color.Black, spotColor = borderCol)
                    .clip(CircleShape)
                    .background(loupeSurfaceColor)
                    .border(width = 2.2.dp, color = borderCol, shape = CircleShape)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val renderNowMs = if (animClockMs > 0L) animClockMs else System.currentTimeMillis()
                    val mag = 1.85f
                    val zoomedScale = effectiveScale * mag
                    val rad = design.rotationDegrees * PI.toFloat() / 180f
                    val cosR = cos(rad)
                    val sinR = sin(rad)
                    val rx = (pointerState.worldX - gridCenterX) * cosR - (pointerState.worldY - gridCenterY) * sinR
                    val ry = (pointerState.worldX - gridCenterX) * sinR + (pointerState.worldY - gridCenterY) * cosR
                    val loupeCenterX = size.width / 2f - rx * zoomedScale
                    val loupeCenterY = size.height / 2f - ry * zoomedScale

                    drawKolamStageContent(
                        design = design,
                        geometry = geometry,
                        settings = settings,
                        effectiveScale = zoomedScale,
                        stageCenterX = loupeCenterX,
                        stageCenterY = loupeCenterY,
                        gridCenterX = gridCenterX,
                        gridCenterY = gridCenterY,
                        isLearnMode = false,
                        playbackProgress = 1f,
                        boxPlayEnabled = false,
                        cachedBoxPlayPlan = null,
                        boxCenterX = 0f,
                        boxCenterY = 0f,
                        boxHalfSizeGrid = 1.7f,
                        boxOutsideOpacity = 0f,
                        boxLocked = true,
                        showGridLines = showGridLines,
                        showSymmetryGuides = showSymmetryGuides,
                        axisMode = axisMode,
                        mirrorEnabled = mirrorEnabled,
                        onCanvasEditMode = onCanvasEditMode,
                        tipEditMode = tipEditMode && !panMode && activeTool == DrawCanvasTool.WEAVE && !design.hideAutoWeave,
                        dotEditSymmetry = dotEditSymmetry,
                        pointerState = pointerState,
                        weaveTrail = weaveTrail,
                        particles = particles,
                        nowMs = renderNowMs,
                        isLoupe = true,
                        isDarkTheme = isDarkTheme,
                        stageSurfaceColor = surfaceColor,
                        stageContainerLowColor = surfaceContainerLow,
                        accentPrimary = accentPrimary,
                        accentTertiary = accentTertiary,
                        errorColor = errorColor,
                        activeTool = activeTool,
                        liveMarkerPoints = liveMarkerPoints,
                        liveMarkerColorHex = activeMarkerColorHex,
                        liveMarkerWidthDp = activeMarkerWidthDp,
                        liveMarkerBrushStyle = activeMarkerBrushStyle,
                        liveMarkerOpacity = activeMarkerOpacity,
                        liveMarkerSnapClosed = liveMarkerSnapClosed,
                        markerEraserActive = markerEraserActive,
                        markerMirrorEnabled = markerMirrorEnabled,
                        markerDotClearanceEnabled = markerDotClearanceEnabled
                    )

                    // Loupe precision crosshair + inner focus ring
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val crossColor = borderCol.copy(alpha = 0.88f)
                    drawCircle(
                        color = crossColor.copy(alpha = 0.30f),
                        radius = 12f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2f)
                    )
                    drawLine(crossColor, Offset(cx - 18f, cy), Offset(cx - 6f, cy), strokeWidth = 1.8f, cap = StrokeCap.Round)
                    drawLine(crossColor, Offset(cx + 6f, cy), Offset(cx + 18f, cy), strokeWidth = 1.8f, cap = StrokeCap.Round)
                    drawLine(crossColor, Offset(cx, cy - 18f), Offset(cx, cy - 6f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                    drawLine(crossColor, Offset(cx, cy + 6f), Offset(cx, cy + 18f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                }

                val badgeLabel = when {
                    activeTool == DrawCanvasTool.MARKER && markerEraserActive -> "Erase · 1.85×"
                    liveMarkerSnapClosed -> "Close Loop · 1.85×"
                    pointerState.activeHandleKey != null -> "Tip · 1.85×"
                    hoveredGateState == true -> "Open · 1.85×"
                    hoveredGateState == false -> "Wall · 1.85×"
                    else -> "1.85×"
                }
                Text(
                    text = badgeLabel,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = loupeBadgeText,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .background(loupeBadgeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawKolamStageContent(
    design: KolamDesign,
    geometry: KolamGeometry,
    settings: AppSettings,
    effectiveScale: Float,
    stageCenterX: Float,
    stageCenterY: Float,
    gridCenterX: Float,
    gridCenterY: Float,
    isLearnMode: Boolean,
    playbackProgress: Float,
    boxPlayEnabled: Boolean,
    cachedBoxPlayPlan: com.example.engine.BoxPlayPlan?,
    boxCenterX: Float,
    boxCenterY: Float,
    boxHalfSizeGrid: Float,
    boxOutsideOpacity: Float,
    boxLocked: Boolean,
    showGridLines: Boolean,
    showSymmetryGuides: Boolean,
    axisMode: DrawAxisMode,
    mirrorEnabled: Boolean,
    onCanvasEditMode: Boolean,
    tipEditMode: Boolean = false,
    dotEditSymmetry: Int,
    pointerState: PointerTelemetry,
    weaveTrail: List<WeaveTrailPoint>,
    particles: List<SplatterParticle>,
    nowMs: Long,
    isLoupe: Boolean,
    isDarkTheme: Boolean = true,
    stageSurfaceColor: Color = if (isDarkTheme) Color(0xFF121318) else Color(0xFFFAF8FF),
    stageContainerLowColor: Color = if (isDarkTheme) Color(0xFF1A1B21) else Color(0xFFF4F2FA),
    accentPrimary: Color = RoseAccent,
    accentTertiary: Color = StatusSafe,
    errorColor: Color = Color(0xFFBA1A1A),
    surfaceContainerBg: Color = Color(0xFF1E1F25),
    traceReferenceImage: ImageBitmap? = null,
    traceReferenceOpacity: Float = 0.30f,
    activeTool: DrawCanvasTool = DrawCanvasTool.WEAVE,
    liveMarkerPoints: List<GridPoint> = emptyList(),
    liveMarkerColorHex: String = "#FDE047",
    liveMarkerWidthDp: Float = 12f,
    liveMarkerBrushStyle: MarkerBrushStyle = MarkerBrushStyle.CHALK,
    liveMarkerOpacity: Float = 1f,
    liveMarkerSnapClosed: Boolean = false,
    markerEraserActive: Boolean = false,
    markerMirrorEnabled: Boolean = false,
    markerDotClearanceEnabled: Boolean = true,
    ghostGuideEnabled: Boolean = true,
    highlightActiveStep: Boolean = true,
    totalStepParts: Int = 1,
    tracePracticeState: TracePracticeUiState? = null,
    dotCountMode: LearnDotCountMode = LearnDotCountMode.OFF,
    highlightedDotAxisIsRow: Boolean = true,
    highlightedDotLineKey: Int? = null,
    cachedRowCounts: List<DotLineCountInfo> = emptyList(),
    cachedColCounts: List<DotLineCountInfo> = emptyList(),
    badgeTextPaint: android.graphics.Paint? = null
) {
    val rad = design.rotationDegrees * PI.toFloat() / 180f
    val cosR = cos(rad)
    val sinR = sin(rad)

    // 0. Full-bleed Material 3 Light / Dark stage backdrop
    if (!isLoupe) {
        val spotlightRadius = max(size.width, size.height) * 0.78f
        val bgColors = listOf(
            stageContainerLowColor,
            stageSurfaceColor,
            stageSurfaceColor
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = bgColors,
                center = Offset(stageCenterX, stageCenterY),
                radius = spotlightRadius.coerceAtLeast(180f)
            )
        )
        if (traceReferenceImage != null && traceReferenceOpacity > 0.01f) {
            val gridSpanUnits = max(
                (geometry.maxX - geometry.minX).coerceAtLeast(3.5f),
                (geometry.maxY - geometry.minY).coerceAtLeast(3.5f)
            ) + 1.4f
            val targetMaxPx = (gridSpanUnits * effectiveScale).coerceAtLeast(180f)
            val imgAspect = traceReferenceImage.width.toFloat() / traceReferenceImage.height.coerceAtLeast(1).toFloat()
            val dstW = if (imgAspect >= 1f) targetMaxPx else targetMaxPx * imgAspect
            val dstH = if (imgAspect >= 1f) targetMaxPx / imgAspect else targetMaxPx
            drawImage(
                image = traceReferenceImage,
                dstOffset = IntOffset(
                    x = (stageCenterX - dstW * 0.5f).roundToInt(),
                    y = (stageCenterY - dstH * 0.5f).roundToInt()
                ),
                dstSize = IntSize(
                    width = dstW.roundToInt().coerceAtLeast(1),
                    height = dstH.roundToInt().coerceAtLeast(1)
                ),
                alpha = traceReferenceOpacity.coerceIn(0.05f, 0.85f)
            )
        }
        if (showGridLines && settings.gridOpacity > 0.02f) {
            // Full-screen architectural studio blueprint grid (respects showGridLines & gridOpacity)
            val opacityFactor = (settings.gridOpacity / 0.35f).coerceIn(0.30f, 1.55f)
            val gridCellPx = 32.dp.toPx()
            val minorGridColor = if (!isDarkTheme) {
                Color(0xFF473F62).copy(alpha = (0.048f * opacityFactor).coerceAtMost(0.14f))
            } else {
                Color.White.copy(alpha = (0.036f * opacityFactor).coerceAtMost(0.11f))
            }
            val majorGridColor = if (!isDarkTheme) {
                accentPrimary.copy(alpha = (0.12f * opacityFactor).coerceAtMost(0.24f))
            } else {
                accentPrimary.copy(alpha = (0.10f * opacityFactor).coerceAtMost(0.21f))
            }
            val crossTickColor = if (!isDarkTheme) {
                accentPrimary.copy(alpha = (0.24f * opacityFactor).coerceAtMost(0.42f))
            } else {
                accentPrimary.copy(alpha = (0.20f * opacityFactor).coerceAtMost(0.36f))
            }
            val offsetX = ((stageCenterX % gridCellPx) + gridCellPx) % gridCellPx
            val offsetY = ((stageCenterY % gridCellPx) + gridCellPx) % gridCellPx
            val majorXs = ArrayList<Float>(12)
            val majorYs = ArrayList<Float>(20)
            var colIdx = 0
            var gxLine = offsetX - gridCellPx
            while (gxLine <= size.width + gridCellPx) {
                val isMajor = colIdx % 4 == 0
                if (isMajor) majorXs.add(gxLine)
                drawLine(
                    color = if (isMajor) majorGridColor else minorGridColor,
                    start = Offset(gxLine, 0f),
                    end = Offset(gxLine, size.height),
                    strokeWidth = if (isMajor) 1.05f else 0.7f
                )
                gxLine += gridCellPx
                colIdx++
            }
            var rowIdx = 0
            var gyLine = offsetY - gridCellPx
            while (gyLine <= size.height + gridCellPx) {
                val isMajor = rowIdx % 4 == 0
                if (isMajor) majorYs.add(gyLine)
                drawLine(
                    color = if (isMajor) majorGridColor else minorGridColor,
                    start = Offset(0f, gyLine),
                    end = Offset(size.width, gyLine),
                    strokeWidth = if (isMajor) 1.05f else 0.7f
                )
                gyLine += gridCellPx
                rowIdx++
            }
            val tickHalf = 3.2.dp.toPx()
            for (mx in majorXs) {
                for (my in majorYs) {
                    drawLine(crossTickColor, Offset(mx - tickHalf, my), Offset(mx + tickHalf, my), strokeWidth = 1.25f, cap = StrokeCap.Round)
                    drawLine(crossTickColor, Offset(mx, my - tickHalf), Offset(mx, my + tickHalf), strokeWidth = 1.25f, cap = StrokeCap.Round)
                }
            }
        }
    } else if (!isDarkTheme) {
        drawRect(color = Color(0xFFECE8F5))
    }

    fun toScreen(gx: Float, gy: Float): Offset {
        val dx = gx - gridCenterX
        val dy = gy - gridCenterY
        val rx = dx * cosR - dy * sinR
        val ry = dx * sinR + dy * cosR
        return Offset(stageCenterX + rx * effectiveScale, stageCenterY + ry * effectiveScale)
    }

    // 1. Crisp Pulli Lattice Grid Lines
    if (showGridLines && geometry.gateSites.isNotEmpty() && settings.gridOpacity > 0.01f) {
        val latticeAlpha = (settings.gridOpacity * if (isDarkTheme) 0.46f else 0.52f).coerceIn(0.06f, 0.68f)
        val gridLineColor = if (isDarkTheme) {
            accentPrimary.copy(alpha = latticeAlpha * 0.48f)
        } else {
            Color(0xFF47353E).copy(alpha = latticeAlpha * 0.78f)
        }
        val gridCoreColor = if (isDarkTheme) {
            Color.White.copy(alpha = latticeAlpha * 0.56f)
        } else {
            accentPrimary.copy(alpha = latticeAlpha * 0.44f)
        }
        val latticeDash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f)
        for (site in geometry.gateSites) {
            // Keep staggered Pulli canvases clean: only draw diagonal lattice guides for open staggered bridges
            if (site.isStaggered && !PrastaramEngine.isGateOpen(site.coord, design.openGates)) continue
            val a = toScreen(site.dotA.worldX, site.dotA.worldY)
            val b = toScreen(site.dotB.worldX, site.dotB.worldY)
            drawLine(gridLineColor, a, b, strokeWidth = 1.65f, cap = StrokeCap.Round)
            drawLine(gridCoreColor, a, b, strokeWidth = 0.95f, cap = StrokeCap.Round, pathEffect = latticeDash)
        }
    }

    // 3. Dynamic Symmetry Guides (0° / 45° / 90° + Center Ring)
    if (!isLearnMode && showSymmetryGuides && settings.symmetryGuides) {
        val isAligned = pointerState.alignedAxisLabel != null
        val neutralGuideBase = if (isDarkTheme) Color.White else Color(0xFF4A3741)
        val axisColor = if (isAligned) EmeraldAligned.copy(alpha = 0.85f) else neutralGuideBase.copy(alpha = if (isDarkTheme) 0.14f else 0.22f)
        val diagColor = if (isAligned && (pointerState.alignedAxisLabel == "45°" || pointerState.alignedAxisLabel == "135°")) {
            EmeraldAligned.copy(alpha = 0.85f)
        } else {
            neutralGuideBase.copy(alpha = if (isDarkTheme) 0.09f else 0.15f)
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        val extent = max(size.width, size.height) * 0.72f

        if (axisMode == DrawAxisMode.VERT || axisMode == DrawAxisMode.BOTH || axisMode == DrawAxisMode.EIGHT_X || axisMode == DrawAxisMode.NIL) {
            val top = toScreen(gridCenterX, gridCenterY - extent / effectiveScale)
            val bot = toScreen(gridCenterX, gridCenterY + extent / effectiveScale)
            drawLine(axisColor, top, bot, strokeWidth = if (isAligned) 2.4f else 1.2f, pathEffect = dash)
        }
        if (axisMode == DrawAxisMode.HORI || axisMode == DrawAxisMode.BOTH || axisMode == DrawAxisMode.EIGHT_X || axisMode == DrawAxisMode.NIL) {
            val l = toScreen(gridCenterX - extent / effectiveScale, gridCenterY)
            val r = toScreen(gridCenterX + extent / effectiveScale, gridCenterY)
            drawLine(axisColor, l, r, strokeWidth = if (isAligned) 2.4f else 1.2f, pathEffect = dash)
        }
        if (axisMode == DrawAxisMode.EIGHT_X || isAligned) {
            val d1a = toScreen(gridCenterX - extent / effectiveScale, gridCenterY - extent / effectiveScale)
            val d1b = toScreen(gridCenterX + extent / effectiveScale, gridCenterY + extent / effectiveScale)
            val d2a = toScreen(gridCenterX - extent / effectiveScale, gridCenterY + extent / effectiveScale)
            val d2b = toScreen(gridCenterX + extent / effectiveScale, gridCenterY - extent / effectiveScale)
            drawLine(diagColor, d1a, d1b, strokeWidth = 1.4f, pathEffect = dash)
            drawLine(diagColor, d2a, d2b, strokeWidth = 1.4f, pathEffect = dash)
        }

        // Center ring
        val ringColor = if (pointerState.alignedAxisLabel == "Center") EmeraldAligned.copy(alpha = 0.85f) else neutralGuideBase.copy(alpha = if (isDarkTheme) 0.12f else 0.18f)
        drawCircle(
            color = ringColor,
            radius = effectiveScale * 0.55f,
            center = Offset(stageCenterX, stageCenterY),
            style = Stroke(width = if (pointerState.alignedAxisLabel == "Center") 2.5f else 1.2f)
        )
    }

    // 4. Pulli Dots (honors New Palette & Opposite to Theme contrast automatically)
    val refScalePx = 48f * density
    val scaleNorm = (effectiveScale / refScalePx).coerceIn(0.55f, 1.55f)
    if (settings.showDots) {
        val rawDotColor = settings.dotColorForSurface(stageSurfaceColor)
        val adaptedDotBase = if (!isDarkTheme && rawDotColor.luminance() > 0.62f) {
            Color(0xFF475569)
        } else {
            rawDotColor
        }
        val dotColor = adaptedDotBase.copy(alpha = settings.gridOpacity.coerceIn(if (isDarkTheme) 0.40f else 0.65f, 1f))
        val dotHaloColor = if (isDarkTheme) {
            Color.Black.copy(alpha = 0.28f)
        } else {
            Color.White.copy(alpha = 0.52f)
        }
        val dotRadius = (settings.dotSizePx * density * 0.56f * scaleNorm).coerceIn(2.0f * density, 7.0f * density)
        for (dot in design.dots) {
            val pt = toScreen(dot.worldX, dot.worldY)
            if (dotHaloColor != Color.Transparent) {
                drawCircle(
                    color = dotHaloColor,
                    radius = dotRadius * 1.42f,
                    center = pt
                )
            }
            when (settings.dotShape) {
                DotShape.CIRCLE -> drawCircle(dotColor, radius = dotRadius, center = pt)
                DotShape.RING -> drawCircle(dotColor, radius = dotRadius * 1.15f, center = pt, style = Stroke(width = max(1.6f, dotRadius * 0.45f)))
                DotShape.DIAMOND -> {
                    val r = dotRadius * 1.3f
                    val p = Path().apply {
                        moveTo(pt.x, pt.y - r)
                        lineTo(pt.x + r, pt.y)
                        lineTo(pt.x, pt.y + r)
                        lineTo(pt.x - r, pt.y)
                        close()
                    }
                    drawPath(p, dotColor)
                }
                DotShape.CROSS -> {
                    val r = dotRadius * 1.25f
                    val sw = max(1.6f, dotRadius * 0.45f)
                    drawLine(dotColor, Offset(pt.x - r, pt.y), Offset(pt.x + r, pt.y), strokeWidth = sw)
                    drawLine(dotColor, Offset(pt.x, pt.y - r), Offset(pt.x, pt.y + r), strokeWidth = sw)
                }
            }
        }
    }

    // 4b. Yellow No-Touch Clearance Ring around Pulli Dots (active in Draw Tip-Edit mode when Weave tool active)
    if (!isLearnMode && tipEditMode && !onCanvasEditMode && activeTool == DrawCanvasTool.WEAVE && !design.hideAutoWeave && design.dots.isNotEmpty()) {
        val clearancePx = PrastaramEngine.computeDotClearanceRadius(design.loopRadius) * effectiveScale
        val yellowRingColor = if (isDarkTheme) Color(0xFFFACC15) else Color(0xFFEAB308)
        val isDraggingHandle = pointerState.activeHandleKey != null
        val activeDot = pointerState.activeHandleDot
        for (dot in design.dots) {
            val pt = toScreen(dot.worldX, dot.worldY)
            val isNearDragged = isDraggingHandle && (
                dot == activeDot ||
                    hypot(dot.worldX - pointerState.worldX, dot.worldY - pointerState.worldY) < 1.35f
                )
            if (isNearDragged) {
                drawCircle(
                    color = yellowRingColor.copy(alpha = if (isDarkTheme) 0.14f else 0.18f),
                    radius = clearancePx,
                    center = pt
                )
                drawCircle(
                    color = yellowRingColor.copy(alpha = 0.92f),
                    radius = clearancePx,
                    center = pt,
                    style = Stroke(width = 2.1.dp.toPx())
                )
            } else {
                drawCircle(
                    color = yellowRingColor.copy(alpha = if (isDarkTheme) 0.28f else 0.40f),
                    radius = clearancePx,
                    center = pt,
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }
        }
    }

    // 5. Diamond Gate Nodes (strictly respects settings.showGates and hides during Marker/Dots-Only)
    if (!isLearnMode && settings.showGates && activeTool == DrawCanvasTool.WEAVE && !design.hideAutoWeave && geometry.gateSites.isNotEmpty()) {
        val hoveredPartners = if (pointerState.hoveredGate != null) {
            val validSet = geometry.gateSites.map { it.coord }.toHashSet()
            if (mirrorEnabled) {
                PrastaramEngine.getSymmetricPartnerCoords(pointerState.hoveredGate, validSet, axisMode).toSet()
            } else {
                setOf(pointerState.hoveredGate)
            }
        } else {
            emptySet()
        }

        val gateHalf = (effectiveScale * 0.145f).coerceIn(5.5.dp.toPx(), 13.dp.toPx())
        for (site in geometry.gateSites) {
            val isHighlighted = site.coord in hoveredPartners
            val isOpen = PrastaramEngine.isGateOpen(site.coord, design.openGates)
            // Only reveal closed staggered diagonal bridge nodes near an active finger touch or hover
            if (site.isStaggered && !isOpen && !isHighlighted) {
                val nearPointer = pointerState.isActive &&
                    hypot(site.coord.worldX - pointerState.worldX, site.coord.worldY - pointerState.worldY) < 1.35f
                if (!nearPointer) continue
            }

            val pt = toScreen(site.coord.worldX, site.coord.worldY)

            val diamond = Path().apply {
                moveTo(pt.x, pt.y - gateHalf)
                lineTo(pt.x + gateHalf, pt.y)
                lineTo(pt.x, pt.y + gateHalf)
                lineTo(pt.x - gateHalf, pt.y)
                close()
            }

            if (isHighlighted) {
                drawCircle(
                    color = EmeraldAligned.copy(alpha = 0.22f),
                    radius = gateHalf * 1.65f,
                    center = pt
                )
                drawPath(diamond, EmeraldAligned.copy(alpha = 0.38f))
                drawPath(diamond, EmeraldAligned, style = Stroke(width = 2.6f))
            } else if (isOpen) {
                val openFill = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFF47353E).copy(alpha = 0.08f)
                val openStroke = if (isDarkTheme) Color.White.copy(alpha = 0.28f) else Color(0xFF47353E).copy(alpha = 0.34f)
                val openCross = if (isDarkTheme) Color.White.copy(alpha = 0.20f) else Color(0xFF47353E).copy(alpha = 0.24f)
                drawPath(diamond, openFill)
                drawPath(diamond, openStroke, style = Stroke(width = 1.3f))
                // Subtle diagonal weave cross indicator inside open gate
                val cHalf = gateHalf * 0.34f
                drawLine(openCross, Offset(pt.x - cHalf, pt.y - cHalf), Offset(pt.x + cHalf, pt.y + cHalf), strokeWidth = 1.1f)
                drawLine(openCross, Offset(pt.x + cHalf, pt.y - cHalf), Offset(pt.x - cHalf, pt.y + cHalf), strokeWidth = 1.1f)
            } else if (site.isStaggered) {
                // Staggered / Idai Pulli diagonal bridge gate (closed by default): subtle sleek node to avoid clutter
                val stagFill = if (isDarkTheme) accentTertiary.copy(alpha = 0.10f) else accentTertiary.copy(alpha = 0.12f)
                val stagStroke = if (isDarkTheme) accentTertiary.copy(alpha = 0.42f) else accentTertiary.copy(alpha = 0.52f)
                drawPath(diamond, stagFill)
                drawPath(diamond, stagStroke, style = Stroke(width = 1.25f))
                drawCircle(color = stagStroke, radius = gateHalf * 0.22f, center = pt)
            } else {
                drawPath(diamond, accentPrimary.copy(alpha = 0.26f))
                drawPath(diamond, accentPrimary.copy(alpha = 0.88f), style = Stroke(width = 1.9f))
                val wallHalf = gateHalf * 1.2f
                val angle = if (site.isHorizontalNeighbors) 90f else 0f
                rotate(degrees = angle + design.rotationDegrees, pivot = pt) {
                    drawLine(
                        color = accentPrimary.copy(alpha = 0.32f),
                        start = Offset(pt.x - wallHalf, pt.y),
                        end = Offset(pt.x + wallHalf, pt.y),
                        strokeWidth = 6.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentPrimary,
                        start = Offset(pt.x - wallHalf, pt.y),
                        end = Offset(pt.x + wallHalf, pt.y),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 5b. Red Dot Diagonal Cross Gates (in center of every 2×2 Pulli square: OFF / \ / / / ✕)
        if (geometry.diagCrossCenters.isNotEmpty()) {
            val diagRed = Color(0xFFEF4444)
            val redRadius = (effectiveScale * 0.115f).coerceIn(5.0.dp.toPx(), 10.5.dp.toPx())
            val hoveredDiagPartners = if (pointerState.hoveredDiagCenter != null) {
                val c = pointerState.hoveredDiagCenter
                val validDiagSet = geometry.diagCrossCenters.flatMap {
                    listOf(GateCoord.diagBackslash(it.x2, it.y2), GateCoord.diagSlash(it.x2, it.y2))
                }.toHashSet()
                val raw = if (mirrorEnabled) {
                    PrastaramEngine.getSymmetricPartnerCoords(
                        GateCoord.diagBackslash(c.x2, c.y2), validDiagSet, axisMode
                    ) + PrastaramEngine.getSymmetricPartnerCoords(
                        GateCoord.diagSlash(c.x2, c.y2), validDiagSet, axisMode
                    )
                } else {
                    listOf(GateCoord.diagBackslash(c.x2, c.y2))
                }
                raw.map { DotCoord(it.rawX2, it.rawY2) }.toSet()
            } else {
                emptySet()
            }

            for (center in geometry.diagCrossCenters) {
                val bsOpen = PrastaramEngine.isGateOpen(GateCoord.diagBackslash(center.x2, center.y2), design.openGates)
                val slOpen = PrastaramEngine.isGateOpen(GateCoord.diagSlash(center.x2, center.y2), design.openGates)
                val isAnyOpen = bsOpen || slOpen
                val isHighlighted = center in hoveredDiagPartners
                val pt = toScreen(center.worldX, center.worldY)
                val glyphHalf = redRadius * 0.56f

                when {
                    isHighlighted -> {
                        drawCircle(
                            color = EmeraldAligned.copy(alpha = 0.24f),
                            radius = redRadius * 1.8f,
                            center = pt
                        )
                        drawCircle(color = diagRed, radius = redRadius * 1.05f, center = pt)
                        drawCircle(
                            color = EmeraldAligned,
                            radius = redRadius * 1.15f,
                            center = pt,
                            style = Stroke(width = 2.4f)
                        )
                    }
                    isAnyOpen -> {
                        if (bsOpen && slOpen) {
                            drawCircle(
                                color = diagRed.copy(alpha = 0.24f),
                                radius = redRadius * 1.65f,
                                center = pt
                            )
                        }
                        drawCircle(color = diagRed, radius = redRadius, center = pt)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = redRadius,
                            center = pt,
                            style = Stroke(width = 1.6f)
                        )
                    }
                    else -> {
                        drawCircle(
                            color = diagRed.copy(alpha = if (isDarkTheme) 0.22f else 0.16f),
                            radius = redRadius * 0.86f,
                            center = pt
                        )
                        drawCircle(
                            color = diagRed.copy(alpha = if (isDarkTheme) 0.72f else 0.65f),
                            radius = redRadius * 0.86f,
                            center = pt,
                            style = Stroke(width = 1.5f)
                        )
                    }
                }

                rotate(degrees = design.rotationDegrees, pivot = pt) {
                    if (isAnyOpen) {
                        if (bsOpen) {
                            drawLine(
                                color = Color.White,
                                start = Offset(pt.x - glyphHalf, pt.y - glyphHalf),
                                end = Offset(pt.x + glyphHalf, pt.y + glyphHalf),
                                strokeWidth = 2.3f,
                                cap = StrokeCap.Round
                            )
                        }
                        if (slOpen) {
                            drawLine(
                                color = Color.White,
                                start = Offset(pt.x + glyphHalf, pt.y - glyphHalf),
                                end = Offset(pt.x - glyphHalf, pt.y + glyphHalf),
                                strokeWidth = 2.3f,
                                cap = StrokeCap.Round
                            )
                        }
                    } else {
                        val hintHalf = redRadius * 0.34f
                        val hintColor = diagRed.copy(alpha = if (isDarkTheme) 0.78f else 0.68f)
                        drawLine(
                            color = hintColor,
                            start = Offset(pt.x - hintHalf, pt.y - hintHalf),
                            end = Offset(pt.x + hintHalf, pt.y + hintHalf),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = hintColor,
                            start = Offset(pt.x + hintHalf, pt.y - hintHalf),
                            end = Offset(pt.x - hintHalf, pt.y + hintHalf),
                            strokeWidth = 1.3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }

    // 6. Smooth Quadratic Bezier Kolam Loops (New Palette or Opposite to Theme + Box Play + Chalk Tip)
    val activePaletteColors = settings.strokeColorsForSurface(stageSurfaceColor)
    val resolvedSingleBrushColor = settings.brushColorForSurface(stageSurfaceColor, design.brushColorHex)
    val strokePx = (design.strokeWidth * density * 0.64f * scaleNorm).coerceIn(1.8f * density, 9.0f * density)
    val useGlow = design.chalkGlow && settings.chalkGlow

    fun loopColorForIndex(colorIndex: Int): Color {
        return if (design.colorMode == KolamColorMode.FESTIVAL) {
            activePaletteColors[colorIndex % activePaletteColors.size]
        } else {
            resolvedSingleBrushColor
        }
    }

    fun DrawScope.renderLoopPairs(
        pairs: List<Pair<com.example.engine.KolamLoop, Float>>,
        alphaScale: Float
    ) {
        for ((loop, frac) in pairs) {
            if (frac <= 0.001f) continue
            val baseColor = loopColorForIndex(loop.colorIndex)
            val shiftedVerts = loop.vertices.map {
                GridPoint(it.x - gridCenterX, it.y - gridCenterY)
            }
            val path = if (frac >= 0.999f) {
                PrastaramEngine.buildSmoothLoopComposePath(
                    vertices = shiftedVerts,
                    curvature = design.curvature,
                    scalePx = effectiveScale,
                    centerX = stageCenterX,
                    centerY = stageCenterY,
                    rotationDeg = design.rotationDegrees,
                    vertexCurvatures = loop.vertexCurvatures
                )
            } else {
                val shiftedLoop = PrastaramEngine.buildLoopMetrics(
                    vertices = shiftedVerts,
                    curvature = design.curvature,
                    colorIndex = loop.colorIndex,
                    vertexCurvatures = loop.vertexCurvatures
                )
                PrastaramEngine.buildPartialLoopComposePath(
                    loop = shiftedLoop,
                    fraction = frac,
                    scalePx = effectiveScale,
                    centerX = stageCenterX,
                    centerY = stageCenterY,
                    rotationDeg = design.rotationDegrees
                )
            }

            if (!isDarkTheme) {
                val lum = baseColor.luminance()
                val outlineAlpha = (if (lum > 0.62f) 0.68f else 0.30f) * alphaScale
                drawPath(
                    path = path,
                    color = Color(0xFF2A1D24).copy(alpha = outlineAlpha),
                    style = Stroke(
                        width = strokePx + (if (lum > 0.62f) 2.8.dp.toPx() else 1.8.dp.toPx()),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else if (useGlow && alphaScale > 0.35f) {
                drawPath(
                    path = path,
                    color = baseColor.copy(alpha = 0.16f * alphaScale),
                    style = Stroke(width = strokePx * 3.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = baseColor.copy(alpha = 0.28f * alphaScale),
                    style = Stroke(width = strokePx * 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawPath(
                path = path,
                color = baseColor.copy(alpha = alphaScale),
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    fun DrawScope.drawStyledFreehandRibbon(
        screenPoints: List<Offset>,
        color: Color,
        widthPx: Float,
        style: MarkerBrushStyle,
        opacity: Float,
        isClosed: Boolean,
        seedHash: Int
    ) {
        if (screenPoints.size < 2 || opacity <= 0.01f) return
        val options = PerfectFreehandEngine.optionsForStyle(
            style = style,
            widthPx = widthPx,
            isClosed = isClosed
        )
        val ribbonPath = PerfectFreehandEngine.buildRibbonPath(screenPoints, options)
        if (ribbonPath != null) {
            if (!isDarkTheme && color.luminance() > 0.90f) {
                drawPath(
                    path = ribbonPath,
                    color = Color(0xFF64748B).copy(alpha = 0.34f * opacity),
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )
            }
            when (style) {
                MarkerBrushStyle.HIGHLIGHTER -> {
                    // Translucent luminous ribbon with soft outer aura
                    drawPath(
                        path = ribbonPath,
                        color = color.copy(alpha = (0.20f * opacity).coerceIn(0f, 1f)),
                        style = Stroke(width = widthPx * 0.48f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = ribbonPath,
                        color = color.copy(alpha = opacity.coerceIn(0.15f, 0.78f))
                    )
                }
                MarkerBrushStyle.CHALK -> {
                    // Soft organic rice-chalk core + subtle inner highlight + micro-grains
                    drawPath(
                        path = ribbonPath,
                        color = color.copy(alpha = (0.90f * opacity).coerceIn(0f, 1f))
                    )
                    val grains = PerfectFreehandEngine.buildChalkGrains(
                        screenPoints = screenPoints,
                        widthPx = widthPx,
                        seedHash = seedHash
                    )
                    for (g in grains) {
                        drawCircle(
                            color = color.copy(alpha = (g.alpha * opacity).coerceIn(0f, 1f)),
                            radius = g.radiusPx,
                            center = Offset(g.x, g.y)
                        )
                    }
                }
                MarkerBrushStyle.CALLIGRAPHY -> {
                    // Crisp broad-edge chisel ink with high-contrast thin/thick turns
                    drawPath(
                        path = ribbonPath,
                        color = color.copy(alpha = opacity.coerceIn(0f, 1f))
                    )
                }
                MarkerBrushStyle.INK -> {
                    // Variable-width velocity-tapered ink with soft optional chalk glow
                    if (useGlow && opacity > 0.35f) {
                        drawPath(
                            path = ribbonPath,
                            color = color.copy(alpha = 0.14f * opacity),
                            style = Stroke(width = widthPx * 0.75f, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(
                        path = ribbonPath,
                        color = color.copy(alpha = opacity.coerceIn(0f, 1f))
                    )
                }
            }
        } else {
            val fallbackPath = Path().apply {
                moveTo(screenPoints[0].x, screenPoints[0].y)
                for (i in 1 until screenPoints.size) {
                    lineTo(screenPoints[i].x, screenPoints[i].y)
                }
            }
            drawPath(
                path = fallbackPath,
                color = color.copy(alpha = opacity.coerceIn(0f, 1f)),
                style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    fun DrawScope.renderMarkerPairs(
        pairs: List<Pair<SampledMarkerStroke, Float>>,
        alphaScale: Float
    ) {
        for ((idx, pair) in pairs.withIndex()) {
            val (marker, frac) = pair
            if (frac <= 0.001f || marker.sampledPoints.size < 2) continue
            val pts = marker.sampledPoints
            val targetLen = marker.arcLength * frac.coerceIn(0f, 1f)
            val screenPts = ArrayList<Offset>(pts.size)
            screenPts.add(toScreen(pts[0].x, pts[0].y))
            for (i in 1 until pts.size) {
                val segEnd = marker.cumulativeLengths.getOrElse(i) { marker.arcLength }
                val segStart = marker.cumulativeLengths.getOrElse(i - 1) { 0f }
                if (segEnd <= targetLen || frac >= 0.999f) {
                    screenPts.add(toScreen(pts[i].x, pts[i].y))
                } else {
                    val segLen = (segEnd - segStart).coerceAtLeast(1e-4f)
                    val localT = ((targetLen - segStart) / segLen).coerceIn(0f, 1f)
                    val ix = pts[i - 1].x + (pts[i].x - pts[i - 1].x) * localT
                    val iy = pts[i - 1].y + (pts[i].y - pts[i - 1].y) * localT
                    screenPts.add(toScreen(ix, iy))
                    break
                }
            }
            val markerColor = parseHexColor(marker.colorHex)
            val markerWidthPx = (marker.widthDp * density * scaleNorm).coerceIn(3f * density, 28f * density)
            drawStyledFreehandRibbon(
                screenPoints = screenPts,
                color = markerColor,
                widthPx = markerWidthPx,
                style = marker.brushStyle,
                opacity = (marker.opacity * alphaScale).coerceIn(0f, 1f),
                isClosed = marker.isClosed && frac >= 0.995f,
                seedHash = marker.colorHex.hashCode() xor (idx * 7919) xor pts.size
            )
        }
    }

    fun DrawScope.drawLiveChalkTip(worldTip: GridPoint?) {
        if (worldTip == null) return
        val tipScreen = toScreen(worldTip.x, worldTip.y)
        drawCircle(
            color = accentPrimary.copy(alpha = 0.34f),
            radius = strokePx * 2.4f,
            center = tipScreen
        )
        drawCircle(
            color = accentPrimary,
            radius = strokePx * 1.25f,
            center = tipScreen
        )
        drawCircle(
            color = Color.White,
            radius = strokePx * 0.65f,
            center = tipScreen
        )
    }

    if (isLearnMode && tracePracticeState?.enabled == true) {
        val segments = tracePracticeState.segments
        val activeIdx = tracePracticeState.currentSegmentIndex
        val loopCount = geometry.loops.size

        // 1. Render completed and upcoming Kolam loops
        val completedLoops = mutableListOf<Pair<com.example.engine.KolamLoop, Float>>()
        val upcomingLoops = mutableListOf<Pair<com.example.engine.KolamLoop, Float>>()
        geometry.loops.forEachIndexed { idx, loop ->
            when {
                tracePracticeState.isCompleted || idx < activeIdx -> completedLoops.add(loop to 1f)
                idx > activeIdx -> upcomingLoops.add(loop to 1f)
            }
        }
        renderLoopPairs(pairs = upcomingLoops, alphaScale = 0.16f)
        renderLoopPairs(pairs = completedLoops, alphaScale = 1f)

        // 2. Render completed and upcoming marker strokes
        val completedMarkers = mutableListOf<Pair<SampledMarkerStroke, Float>>()
        val upcomingMarkers = mutableListOf<Pair<SampledMarkerStroke, Float>>()
        geometry.markerStrokeMetrics.forEachIndexed { mIdx, marker ->
            val segIdx = loopCount + mIdx
            when {
                tracePracticeState.isCompleted || segIdx < activeIdx -> completedMarkers.add(marker to 1f)
                segIdx > activeIdx -> upcomingMarkers.add(marker to 1f)
            }
        }
        renderMarkerPairs(pairs = upcomingMarkers, alphaScale = 0.16f)
        renderMarkerPairs(pairs = completedMarkers, alphaScale = 1f)

        // 3. Render active segment luminous dashed ghost guide + pulsing start beacon
        if (!tracePracticeState.isCompleted) {
            val activeSeg = segments.getOrNull(activeIdx)
            if (activeSeg != null && activeSeg.waypoints.size >= 2) {
                val guideColor = activeSeg.markerColorHex?.let { parseHexColor(it) }
                    ?: loopColorForIndex(activeSeg.colorIndex)
                val guidePath = Path().apply {
                    val first = toScreen(activeSeg.waypoints[0].x, activeSeg.waypoints[0].y)
                    moveTo(first.x, first.y)
                    for (i in 1 until activeSeg.waypoints.size) {
                        val p = toScreen(activeSeg.waypoints[i].x, activeSeg.waypoints[i].y)
                        lineTo(p.x, p.y)
                    }
                    if (activeSeg.isClosedLoop) close()
                }
                val dashPhase = -((nowMs % 1400L).toFloat() / 1400f) * 20.dp.toPx()
                val dashEffect = PathEffect.dashPathEffect(
                    floatArrayOf(11.dp.toPx(), 9.dp.toPx()),
                    dashPhase
                )
                drawPath(
                    path = guidePath,
                    color = guideColor.copy(alpha = 0.20f),
                    style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = guidePath,
                    color = guideColor.copy(alpha = 0.82f),
                    style = Stroke(
                        width = strokePx * 0.92f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = dashEffect
                    )
                )

                // Pulsing start-point beacon + subtle direction pip
                val startPt = toScreen(activeSeg.waypoints[0].x, activeSeg.waypoints[0].y)
                val pulseWave = (sin(nowMs.toDouble() / 220.0).toFloat() * 0.5f + 0.5f)
                val hintBoost = if (tracePracticeState.hintPulseToken > 0) 1.18f else 1f
                val outerR = (10.dp.toPx() + pulseWave * 9.dp.toPx()) * hintBoost
                drawCircle(
                    color = accentPrimary.copy(alpha = 0.24f * (1f - pulseWave * 0.55f)),
                    radius = outerR,
                    center = startPt
                )
                drawCircle(
                    color = accentPrimary,
                    radius = 5.5.dp.toPx(),
                    center = startPt
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.6.dp.toPx(),
                    center = startPt
                )
                val nextIdx = min(2, activeSeg.waypoints.lastIndex)
                val nextPt = toScreen(activeSeg.waypoints[nextIdx].x, activeSeg.waypoints[nextIdx].y)
                drawCircle(
                    color = guideColor.copy(alpha = 0.85f),
                    radius = 3.2.dp.toPx(),
                    center = nextPt
                )
            }

            // 4. Render live user chalk trail ribbon
            val trail = tracePracticeState.userTrail
            if (trail.size >= 2) {
                val trailPath = Path().apply {
                    val p0 = toScreen(trail[0].x, trail[0].y)
                    moveTo(p0.x, p0.y)
                    for (i in 1 until trail.size - 1) {
                        val curr = trail[i]
                        val next = trail[i + 1]
                        val cPt = toScreen(curr.x, curr.y)
                        val mPt = toScreen((curr.x + next.x) * 0.5f, (curr.y + next.y) * 0.5f)
                        quadraticTo(cPt.x, cPt.y, mPt.x, mPt.y)
                    }
                    val last = toScreen(trail.last().x, trail.last().y)
                    lineTo(last.x, last.y)
                }
                val trailColor = if (tracePracticeState.isCurrentlyOnPath) {
                    EmeraldAligned
                } else {
                    StatusCaution
                }
                drawPath(
                    path = trailPath,
                    color = trailColor.copy(alpha = 0.24f),
                    style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = trailPath,
                    color = trailColor,
                    style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val tipScreen = toScreen(trail.last().x, trail.last().y)
                drawCircle(color = trailColor.copy(alpha = 0.34f), radius = strokePx * 2.1f, center = tipScreen)
                drawCircle(color = Color.White, radius = strokePx * 0.7f, center = tipScreen)
            }
        }
    } else if (isLearnMode && boxPlayEnabled) {
        val boxCenterScreen = toScreen(boxCenterX, boxCenterY)
        val boxHalfPx = boxHalfSizeGrid * effectiveScale
        val left = boxCenterScreen.x - boxHalfPx
        val top = boxCenterScreen.y - boxHalfPx
        val right = boxCenterScreen.x + boxHalfPx
        val bottom = boxCenterScreen.y + boxHalfPx
        val boxW = (right - left).coerceAtLeast(1f)
        val boxH = (bottom - top).coerceAtLeast(1f)

        // Subtle dimmed full-design ghost reference controlled by the Outside slider (zero tint fill inside box)
        if (boxOutsideOpacity > 0.01f) {
            val ghostAlpha = boxOutsideOpacity.coerceIn(0f, 0.5f)
            renderLoopPairs(
                pairs = geometry.loops.map { it to 1f },
                alphaScale = ghostAlpha
            )
            renderMarkerPairs(
                pairs = geometry.markerStrokeMetrics.map { it to 1f },
                alphaScale = ghostAlpha
            )
        }

        // True Box Play: animate ONLY strokes clipped inside the crystal-clear focus square
        val boxPlan = cachedBoxPlayPlan ?: BoxPlayEngine.buildBoxPlayPlan(
            geometry = geometry,
            boxCenterX = boxCenterX,
            boxCenterY = boxCenterY,
            boxHalfSizeGrid = boxHalfSizeGrid,
            rotationDegrees = design.rotationDegrees
        )

        clipRect(left = left, top = top, right = right, bottom = bottom) {
            if (boxPlan.totalLength > 0.001f && playbackProgress > 0.001f) {
                var remainingLen = boxPlan.totalLength * playbackProgress.coerceIn(0f, 1f)
                for (run in boxPlan.runs) {
                    if (remainingLen <= 0.0005f) break
                    val baseColor = run.overrideColorHex?.let { parseHexColor(it) } ?: loopColorForIndex(run.colorIndex)
                    val runStrokePx = run.overrideWidthDp?.let {
                        (it * density * scaleNorm).coerceIn(3f * density, 28f * density)
                    } ?: strokePx
                    val path = Path()
                    val firstPt = toScreen(run.points.first().x, run.points.first().y)
                    path.moveTo(firstPt.x, firstPt.y)

                    if (remainingLen >= run.arcLength) {
                        for (i in 1 until run.points.size) {
                            val pt = toScreen(run.points[i].x, run.points[i].y)
                            path.lineTo(pt.x, pt.y)
                        }
                        remainingLen -= run.arcLength
                    } else {
                        for (i in 1 until run.points.size) {
                            val segEnd = run.cumulativeLengths[i]
                            if (remainingLen >= segEnd) {
                                val pt = toScreen(run.points[i].x, run.points[i].y)
                                path.lineTo(pt.x, pt.y)
                            } else {
                                val segStart = run.cumulativeLengths[i - 1]
                                val segLen = (segEnd - segStart).coerceAtLeast(1e-5f)
                                val t = ((remainingLen - segStart) / segLen).coerceIn(0f, 1f)
                                val a = run.points[i - 1]
                                val b = run.points[i]
                                val interp = toScreen(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                                path.lineTo(interp.x, interp.y)
                                break
                            }
                        }
                        remainingLen = 0f
                    }

                    if (run.overrideColorHex == null && !isDarkTheme) {
                        val lum = baseColor.luminance()
                        val outlineAlpha = if (lum > 0.62f) 0.68f else 0.30f
                        drawPath(
                            path = path,
                            color = Color(0xFF2A1D24).copy(alpha = outlineAlpha),
                            style = Stroke(
                                width = runStrokePx + (if (lum > 0.62f) 2.8.dp.toPx() else 1.8.dp.toPx()),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    } else if (run.overrideColorHex == null && useGlow) {
                        drawPath(
                            path = path,
                            color = baseColor.copy(alpha = 0.18f),
                            style = Stroke(width = runStrokePx * 3.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = path,
                            color = baseColor.copy(alpha = 0.30f),
                            style = Stroke(width = runStrokePx * 1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(
                        path = path,
                        color = baseColor,
                        style = Stroke(width = runStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (playbackProgress in 0.004f..0.996f) {
                    drawLiveChalkTip(BoxPlayEngine.computeLeadingTip(boxPlan, playbackProgress))
                }
            }
        }

        // Clean, minimal theme-matched studio viewfinder frame (zero interior fill, no inverted colors)
        val cornerRadPx = 10.dp.toPx().coerceAtMost(min(boxW, boxH) * 0.16f)
        val cornerRadius = CornerRadius(cornerRadPx, cornerRadPx)
        val dashEffect = if (boxLocked) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null

        // Subtle theme-tinted hairline perimeter
        drawRoundRect(
            color = accentPrimary.copy(alpha = if (boxLocked) 0.42f else 0.52f),
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            cornerRadius = cornerRadius,
            style = Stroke(width = 1.25.dp.toPx(), join = StrokeJoin.Round, pathEffect = dashEffect)
        )

        // Crisp minimal L-bracket viewfinder corners in theme primary color
        val bracketLen = (min(boxW, boxH) * 0.13f).coerceIn(12.dp.toPx(), 24.dp.toPx())
        val bracketStroke = 2.6.dp.toPx()
        val bracketColor = accentPrimary.copy(alpha = if (boxLocked) 0.78f else 0.96f)

        // Top-left bracket
        drawLine(bracketColor, Offset(left, top + cornerRadPx * 0.35f), Offset(left, top + bracketLen), bracketStroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + cornerRadPx * 0.35f, top), Offset(left + bracketLen, top), bracketStroke, StrokeCap.Round)
        // Top-right bracket
        drawLine(bracketColor, Offset(right, top + cornerRadPx * 0.35f), Offset(right, top + bracketLen), bracketStroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right - cornerRadPx * 0.35f, top), Offset(right - bracketLen, top), bracketStroke, StrokeCap.Round)
        // Bottom-left bracket
        drawLine(bracketColor, Offset(left, bottom - cornerRadPx * 0.35f), Offset(left, bottom - bracketLen), bracketStroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(left + cornerRadPx * 0.35f, bottom), Offset(left + bracketLen, bottom), bracketStroke, StrokeCap.Round)
        // Bottom-right bracket
        drawLine(bracketColor, Offset(right, bottom - cornerRadPx * 0.35f), Offset(right, bottom - bracketLen), bracketStroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right - cornerRadPx * 0.35f, bottom), Offset(right - bracketLen, bottom), bracketStroke, StrokeCap.Round)

        // Single refined bottom-right resize knob when unlocked
        if (!boxLocked) {
            val knobCenter = Offset(right, bottom)
            drawCircle(color = accentPrimary.copy(alpha = 0.20f), radius = 10.5.dp.toPx(), center = knobCenter)
            drawCircle(color = surfaceContainerBg, radius = 6.2.dp.toPx(), center = knobCenter)
            drawCircle(
                color = accentPrimary,
                radius = 5.4.dp.toPx(),
                center = knobCenter,
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(color = accentPrimary, radius = 2.2.dp.toPx(), center = knobCenter)
        }
    } else {
        // 5b. Learn Mode Ghost Blueprint of upcoming strokes so learners anticipate the next curve
        if (isLearnMode && ghostGuideEnabled && playbackProgress < 0.996f) {
            renderLoopPairs(pairs = geometry.loops.map { it to 1f }, alphaScale = if (isDarkTheme) 0.14f else 0.16f)
            renderMarkerPairs(pairs = geometry.markerStrokeMetrics.map { it to 1f }, alphaScale = if (isDarkTheme) 0.16f else 0.18f)
        }

        val loopsToRender = if (isLearnMode) {
            KolamPdfExporter.computeLoopsAtProgress(geometry, playbackProgress)
        } else {
            geometry.loops.map { it to 1f }
        }

        // Adaptive high-contrast spotlight: guarantees clear contrast even on pure-white, dark, or warm Kolam designs
        val safeTotalSteps = totalStepParts.coerceAtLeast(1)
        val showActiveSegmentSpotlight = isLearnMode &&
            highlightActiveStep &&
            safeTotalSteps > 1 &&
            playbackProgress in 0.004f..0.996f

        fun spotlightPaletteFor(baseColor: Color): Pair<Color, Color> {
            val lum = baseColor.luminance()
            val isNeutralLightOrWhite = lum > 0.72f && abs(baseColor.red - baseColor.blue) < 0.18f
            val isWarmHue = baseColor.red > baseColor.blue + 0.22f
            return when {
                // Pure white / bright rice-chalk design -> vivid golden-amber spotlight on dark, bold saffron-coral on light
                isNeutralLightOrWhite -> if (isDarkTheme) {
                    Color(0xFFFF9F1C) to Color(0xFFFFD166)
                } else {
                    Color(0xFFEA580C) to Color(0xFFF97316)
                }
                // Warm amber/gold/red design -> electric cyan/turquoise spotlight so it never blends with warm strokes
                isWarmHue -> if (isDarkTheme) {
                    Color(0xFF06B6D4) to Color(0xFF67E8F9)
                } else {
                    Color(0xFF0284C7) to Color(0xFF0EA5E9)
                }
                // Cool blue/teal/purple/dark design -> luminous warm amber-gold spotlight
                else -> if (isDarkTheme) {
                    Color(0xFFFF9F1C) to Color(0xFFFFD166)
                } else {
                    Color(0xFFD97706) to Color(0xFFF59E0B)
                }
            }
        }

        val markersToRender = if (isLearnMode) {
            KolamPdfExporter.computeMarkerStrokesAtProgress(geometry, playbackProgress)
        } else {
            geometry.markerStrokeMetrics.map { it to 1f }
        }

        if (showActiveSegmentSpotlight) {
            val activeStepNumber = kotlin.math.ceil((playbackProgress * safeTotalSteps).toDouble()).toInt().coerceIn(1, safeTotalSteps)
            val prevBoundary = ((activeStepNumber - 1).toFloat() / safeTotalSteps.toFloat()).coerceIn(0f, 1f)

            // Dim previously completed steps cleanly so the active step unmistakably stands out
            renderLoopPairs(pairs = loopsToRender, alphaScale = if (isDarkTheme) 0.36f else 0.40f)
            renderMarkerPairs(pairs = markersToRender, alphaScale = if (isDarkTheme) 0.36f else 0.40f)

            val prevLoops = KolamPdfExporter.computeLoopsAtProgress(geometry, prevBoundary)
            val prevFracByLoop = prevLoops.associate { it.first to it.second }
            for ((loop, endFrac) in loopsToRender) {
                val startFrac = (prevFracByLoop[loop] ?: 0f).coerceIn(0f, endFrac)
                if (endFrac - startFrac <= 0.002f) continue
                val pts = loop.sampledPoints
                if (pts.size < 2) continue
                val startLen = loop.arcLength * startFrac
                val endLen = loop.arcLength * endFrac
                val activePath = Path()
                var started = false
                var stepStartScreen: Offset? = null
                for (i in 1 until pts.size) {
                    val s0 = loop.cumulativeLengths.getOrElse(i - 1) { 0f }
                    val s1 = loop.cumulativeLengths.getOrElse(i) { loop.arcLength }
                    if (s1 < startLen) continue
                    if (s0 > endLen) break
                    val segLen = (s1 - s0).coerceAtLeast(1e-4f)
                    val t0 = ((startLen - s0) / segLen).coerceIn(0f, 1f)
                    val t1 = ((endLen - s0) / segLen).coerceIn(0f, 1f)
                    val p0 = toScreen(
                        pts[i - 1].x + (pts[i].x - pts[i - 1].x) * t0,
                        pts[i - 1].y + (pts[i].y - pts[i - 1].y) * t0
                    )
                    val p1 = toScreen(
                        pts[i - 1].x + (pts[i].x - pts[i - 1].x) * t1,
                        pts[i - 1].y + (pts[i].y - pts[i - 1].y) * t1
                    )
                    if (!started) {
                        activePath.moveTo(p0.x, p0.y)
                        stepStartScreen = p0
                        started = true
                    }
                    activePath.lineTo(p1.x, p1.y)
                }
                if (started) {
                    val baseColor = loopColorForIndex(loop.colorIndex)
                    val (haloColor, coreColor) = spotlightPaletteFor(baseColor)
                    // 1. Vivid contrast outer glow
                    drawPath(
                        path = activePath,
                        color = haloColor.copy(alpha = if (isDarkTheme) 0.40f else 0.28f),
                        style = Stroke(width = strokePx * 2.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // 2. Crisp high-contrast spotlight ribbon
                    drawPath(
                        path = activePath,
                        color = coreColor,
                        style = Stroke(width = strokePx * 1.30f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // 3. Subtle inner sheen for clarity on dark surfaces
                    if (isDarkTheme) {
                        drawPath(
                            path = activePath,
                            color = Color.White.copy(alpha = 0.42f),
                            style = Stroke(width = strokePx * 0.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    // Start-of-step anchor ring so the learner immediately sees where this step begins
                    stepStartScreen?.let { startPt ->
                        drawCircle(
                            color = haloColor.copy(alpha = 0.35f),
                            radius = strokePx * 1.8f,
                            center = startPt
                        )
                        drawCircle(
                            color = coreColor,
                            radius = strokePx * 0.85f,
                            center = startPt
                        )
                    }
                }
            }

            // Also spotlight active step segment on freehand marker strokes
            val prevMarkers = KolamPdfExporter.computeMarkerStrokesAtProgress(geometry, prevBoundary)
            val prevFracByMarker = prevMarkers.associate { it.first to it.second }
            for ((marker, endFrac) in markersToRender) {
                val startFrac = (prevFracByMarker[marker] ?: 0f).coerceIn(0f, endFrac)
                if (endFrac - startFrac <= 0.002f) continue
                val pts = marker.sampledPoints
                if (pts.size < 2) continue
                val startLen = marker.arcLength * startFrac
                val endLen = marker.arcLength * endFrac
                val activeMarkerPath = Path()
                var started = false
                for (i in 1 until pts.size) {
                    val s0 = marker.cumulativeLengths.getOrElse(i - 1) { 0f }
                    val s1 = marker.cumulativeLengths.getOrElse(i) { marker.arcLength }
                    if (s1 < startLen) continue
                    if (s0 > endLen) break
                    val segLen = (s1 - s0).coerceAtLeast(1e-4f)
                    val t0 = ((startLen - s0) / segLen).coerceIn(0f, 1f)
                    val t1 = ((endLen - s0) / segLen).coerceIn(0f, 1f)
                    val p0 = toScreen(
                        pts[i - 1].x + (pts[i].x - pts[i - 1].x) * t0,
                        pts[i - 1].y + (pts[i].y - pts[i - 1].y) * t0
                    )
                    val p1 = toScreen(
                        pts[i - 1].x + (pts[i].x - pts[i - 1].x) * t1,
                        pts[i - 1].y + (pts[i].y - pts[i - 1].y) * t1
                    )
                    if (!started) {
                        activeMarkerPath.moveTo(p0.x, p0.y)
                        started = true
                    }
                    activeMarkerPath.lineTo(p1.x, p1.y)
                }
                if (started) {
                    val mColor = parseHexColor(marker.colorHex)
                    val (haloColor, coreColor) = spotlightPaletteFor(mColor)
                    val mWidth = (marker.widthDp * density * scaleNorm).coerceIn(3f * density, 26f * density)
                    drawPath(
                        path = activeMarkerPath,
                        color = haloColor.copy(alpha = 0.34f),
                        style = Stroke(width = mWidth * 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = activeMarkerPath,
                        color = coreColor.copy(alpha = 0.94f),
                        style = Stroke(width = mWidth * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        } else {
            renderLoopPairs(pairs = loopsToRender, alphaScale = 1f)
            renderMarkerPairs(pairs = markersToRender, alphaScale = 1f)
        }

        if (isLearnMode && playbackProgress in 0.004f..0.996f) {
            drawLiveChalkTip(BoxPlayEngine.computeGlobalLeadingTip(geometry, playbackProgress))
        }
    }

    // 6a. Live In-Progress Freehand Marker Pen Stroke (PerfectFreehandEngine Variable-Width Ribbon + Mirror Symmetry)
    if (!isLearnMode && liveMarkerPoints.size >= 2) {
        val isClosedLive = liveMarkerSnapClosed && liveMarkerPoints.size >= 4
        val smoothedLive = PrastaramEngine.refineMarkerStrokePoints(
            rawPoints = liveMarkerPoints,
            dots = design.dots,
            loopRadius = design.loopRadius,
            strokeWidthDp = liveMarkerWidthDp,
            isClosed = isClosedLive,
            dotClearanceEnabled = markerDotClearanceEnabled,
            smoothingPasses = 1
        )
        if (smoothedLive.size >= 2) {
            val liveBranches = if (markerMirrorEnabled && axisMode != DrawAxisMode.NIL) {
                PrastaramEngine.expandSymmetricMarkerStrokes(smoothedLive, axisMode)
            } else {
                listOf(smoothedLive)
            }
            val liveColor = parseHexColor(liveMarkerColorHex)
            val liveWidthPx = (liveMarkerWidthDp * density * scaleNorm).coerceIn(3f * density, 28f * density)

            liveBranches.forEachIndexed { branchIdx, branchPoints ->
                if (branchPoints.size < 2) return@forEachIndexed
                val branchScreenPts = ArrayList<Offset>(branchPoints.size + 1)
                for (bp in branchPoints) {
                    branchScreenPts.add(toScreen(bp.x, bp.y))
                }
                if (isClosedLive && branchScreenPts.size >= 3) {
                    branchScreenPts.add(branchScreenPts.first())
                }
                val branchAlpha = (if (branchIdx == 0) 1f else 0.78f) * liveMarkerOpacity
                drawStyledFreehandRibbon(
                    screenPoints = branchScreenPts,
                    color = liveColor,
                    widthPx = liveWidthPx,
                    style = liveMarkerBrushStyle,
                    opacity = branchAlpha,
                    isClosed = isClosedLive,
                    seedHash = liveMarkerColorHex.hashCode() xor (branchIdx * 313)
                )
            }

            // Origin loop-closure cue ring
            if (liveMarkerPoints.size >= 4) {
                val originScreen = toScreen(liveMarkerPoints[0].x, liveMarkerPoints[0].y)
                if (liveMarkerSnapClosed) {
                    drawCircle(
                        color = EmeraldAligned.copy(alpha = 0.25f),
                        radius = liveWidthPx * 0.95f + 8.dp.toPx(),
                        center = originScreen
                    )
                    drawCircle(
                        color = EmeraldAligned,
                        radius = liveWidthPx * 0.65f + 4.dp.toPx(),
                        center = originScreen,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                } else {
                    drawCircle(
                        color = liveColor.copy(alpha = 0.55f),
                        radius = 4.5.dp.toPx(),
                        center = originScreen,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
            }
        }
    } else if (!isLearnMode && activeTool == DrawCanvasTool.MARKER && markerEraserActive && pointerState.isActive && !isLoupe) {
        val eraserScreen = toScreen(pointerState.worldX, pointerState.worldY)
        val reticleRadius = 15.dp.toPx()
        drawCircle(
            color = errorColor.copy(alpha = 0.16f),
            radius = reticleRadius,
            center = eraserScreen
        )
        drawCircle(
            color = errorColor.copy(alpha = 0.85f),
            radius = reticleRadius,
            center = eraserScreen,
            style = Stroke(width = 2.dp.toPx())
        )
    }

    // 6b. Interactive Green Control Dots on Loop Tips (Touch & drag so Kolam line follows)
    if (!isLearnMode && tipEditMode && !onCanvasEditMode && activeTool == DrawCanvasTool.WEAVE && !design.hideAutoWeave && geometry.loopHandles.isNotEmpty()) {
        val activeKey = pointerState.activeHandleKey
        val activePartners: Set<LoopHandleKey> = if (activeKey != null) {
            if (mirrorEnabled) {
                val validKeys = geometry.loopHandles.mapTo(HashSet(geometry.loopHandles.size)) { it.key }
                PrastaramEngine.getSymmetricHandlePartners(
                    key = activeKey,
                    offsetFromDot = com.example.engine.GridPoint(0f, 0f),
                    validKeys = validKeys,
                    axisMode = axisMode
                ).mapTo(HashSet()) { it.first }
            } else {
                setOf(activeKey)
            }
        } else {
            emptySet()
        }

        val greenFill = Color(0xFF22C55E)
        val greenPulled = StatusSafe
        val rimColor = if (isDarkTheme) Color(0xFF0A0A0E) else Color.White
        val tetherDash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)

        for (handle in geometry.loopHandles) {
            val pt = toScreen(handle.currentPoint.x, handle.currentPoint.y)
            val isActive = handle.key in activePartners
            val basePt = toScreen(handle.basePoint.x, handle.basePoint.y)

            if (isActive) {
                drawLine(
                    color = greenFill.copy(alpha = 0.55f),
                    start = basePt,
                    end = pt,
                    strokeWidth = 1.3.dp.toPx(),
                    pathEffect = tetherDash
                )
                drawCircle(
                    color = greenFill.copy(alpha = 0.24f),
                    radius = 14.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = rimColor,
                    radius = 8.4.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = greenFill,
                    radius = 6.8.dp.toPx(),
                    center = pt
                )
            } else if (handle.isPulled) {
                drawCircle(
                    color = greenPulled.copy(alpha = 0.22f),
                    radius = 9.0.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = rimColor,
                    radius = 6.2.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = greenPulled,
                    radius = 4.9.dp.toPx(),
                    center = pt
                )
            } else {
                val restRadius = (effectiveScale * 0.088f).coerceIn(3.6.dp.toPx(), 5.2.dp.toPx())
                drawCircle(
                    color = rimColor.copy(alpha = 0.90f),
                    radius = restRadius + 1.3.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = greenFill.copy(alpha = 0.94f),
                    radius = restRadius,
                    center = pt
                )
            }
        }
    }

    // 7. Live Weave Finger Ribbon Trail (Draw Mode — only when Splatter Effects & Glide Trail are ON)
    if (!isLearnMode && settings.inkSplatterEffects && settings.splatterConfig.trailEnabled && weaveTrail.size >= 2) {
        val trailBaseColor = if (design.colorMode == KolamColorMode.FESTIVAL) accentPrimary else resolvedSingleBrushColor
        for (i in 1 until weaveTrail.size) {
            val prev = weaveTrail[i - 1]
            val cur = weaveTrail[i]
            val age = ((nowMs - cur.createdAtMs).coerceAtLeast(0L) / 260f).coerceIn(0f, 1f)
            if (age >= 1f) continue
            val tFrac = i.toFloat() / weaveTrail.size.toFloat()
            val alpha = (1f - age) * tFrac * 0.45f
            val p1 = toScreen(prev.worldX, prev.worldY)
            val p2 = toScreen(cur.worldX, cur.worldY)
            drawLine(
                color = trailBaseColor.copy(alpha = alpha),
                start = p1,
                end = p2,
                strokeWidth = (3.5.dp.toPx() * tFrac).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }
    }

    // 8. Configurable Rice-Flour Chalk Splatter Engine (strictly gated by settings.inkSplatterEffects)
    if (!isLearnMode && settings.inkSplatterEffects && particles.isNotEmpty()) {
        val splatterConfig = settings.splatterConfig
        val zoomBoost = (effectiveScale / 48f).coerceIn(0.75f, 1.38f)
        for (p in particles) {
            val lifeMs = p.lifetimeMs.coerceAtLeast(160L).toFloat()
            val rawAge = ((nowMs - p.createdAtMs).coerceAtLeast(0L) / lifeMs).coerceIn(0f, 1f)
            if (rawAge >= 1f) continue

            val center = toScreen(p.worldX, p.worldY)
            val baseColor = parseHexColor(p.colorHex)
            drawConfiguredSplatterBurst(
                center = center,
                rawAge = rawAge,
                seedId = p.id,
                baseColor = baseColor,
                config = splatterConfig,
                isTrail = p.burstType == SplatterBurstType.TRAIL,
                isCelebration = p.burstType == SplatterBurstType.SIKKU_CELEBRATION,
                zoomBoost = zoomBoost
            )
        }
    }

    // 9. Learn Dot Counter Overlay (Row & Column dot count badges + spotlighted 1..N dot numbering)
    if (isLearnMode && !isLoupe && dotCountMode != LearnDotCountMode.OFF && design.dots.isNotEmpty() && badgeTextPaint != null) {
        val showRows = dotCountMode == LearnDotCountMode.ROWS || dotCountMode == LearnDotCountMode.BOTH
        val showCols = dotCountMode == LearnDotCountMode.COLUMNS || dotCountMode == LearnDotCountMode.BOTH
        val rowAccent = accentPrimary
        val colAccent = if (isDarkTheme) EmeraldAligned else Color(0xFF047857)
        val pillBgNormal = if (isDarkTheme) Color(0xEE181A22) else Color(0xF5FFFFFF)
        val pillTextOnFilled = Color.White

        // 9a. Spotlight band & 1..N numbered dots when user selects a specific row or column
        if (highlightedDotLineKey != null) {
            val spotlightLine = if (highlightedDotAxisIsRow) {
                cachedRowCounts.firstOrNull { it.lineKey == highlightedDotLineKey }
            } else {
                cachedColCounts.firstOrNull { it.lineKey == highlightedDotLineKey }
            }
            if (spotlightLine != null && spotlightLine.dots.isNotEmpty()) {
                val spotColor = if (highlightedDotAxisIsRow) rowAccent else colAccent
                val firstPt = toScreen(spotlightLine.dots.first().worldX, spotlightLine.dots.first().worldY)
                val lastPt = toScreen(spotlightLine.dots.last().worldX, spotlightLine.dots.last().worldY)
                val bandWidth = (effectiveScale * 0.42f).coerceIn(14.dp.toPx(), 32.dp.toPx())
                if (spotlightLine.dots.size >= 2) {
                    drawLine(
                        color = spotColor.copy(alpha = if (isDarkTheme) 0.22f else 0.16f),
                        start = firstPt,
                        end = lastPt,
                        strokeWidth = bandWidth,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = spotColor.copy(alpha = 0.72f),
                        start = firstPt,
                        end = lastPt,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                    )
                }

                val safeFontBoost = fontScale.coerceIn(0.85f, 1.3f)
                val numRadius = (effectiveScale * 0.22f * safeFontBoost.coerceAtMost(1.15f)).coerceIn(8.5.dp.toPx(), 15.dp.toPx())
                val minNumTextPx = min(8.5.sp.toPx(), numRadius * 1.25f)
                val maxNumTextPx = max(minNumTextPx, min(13.sp.toPx(), numRadius * 1.35f))
                badgeTextPaint.textSize = (numRadius * 1.15f).coerceIn(minNumTextPx, maxNumTextPx)
                badgeTextPaint.color = pillTextOnFilled.toArgb()
                val textOffsetY = -(badgeTextPaint.descent() + badgeTextPaint.ascent()) * 0.5f

                spotlightLine.dots.forEachIndexed { idx, dot ->
                    val pt = toScreen(dot.worldX, dot.worldY)
                    drawCircle(
                        color = spotColor.copy(alpha = 0.26f),
                        radius = numRadius * 1.45f,
                        center = pt
                    )
                    drawCircle(
                        color = spotColor,
                        radius = numRadius,
                        center = pt
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = numRadius,
                        center = pt,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        "${idx + 1}",
                        pt.x,
                        pt.y + textOffsetY,
                        badgeTextPaint
                    )
                }
            }
        }

        // Helper to draw a crisp compact count pill with optional leader line
        val pillFontBoost = fontScale.coerceIn(0.85f, 1.25f)
        val pillH = (effectiveScale * 0.44f * pillFontBoost).coerceIn(14.dp.toPx(), 26.dp.toPx())
        val minBadgeFontPx = min(8.5.sp.toPx(), pillH * 0.68f)
        val maxBadgeFontPx = max(minBadgeFontPx, min(13.sp.toPx(), pillH * 0.74f))
        val fontSizePx = (pillH * 0.58f).coerceIn(minBadgeFontPx, maxBadgeFontPx)
        badgeTextPaint.textSize = fontSizePx
        val pillTextOffsetY = -(badgeTextPaint.descent() + badgeTextPaint.ascent()) * 0.5f

        fun drawCountBadge(
            center: Offset,
            anchorEdge: Offset,
            countText: String,
            accent: Color,
            isSpotlighted: Boolean
        ) {
            drawLine(
                color = accent.copy(alpha = if (isSpotlighted) 0.75f else 0.32f),
                start = center,
                end = anchorEdge,
                strokeWidth = if (isSpotlighted) 1.8.dp.toPx() else 1.1.dp.toPx(),
                cap = StrokeCap.Round
            )
            val textW = badgeTextPaint.measureText(countText)
            val pillW = max(pillH, textW + pillH * 0.65f)
            val corner = pillH * 0.5f
            val topLeft = Offset(center.x - pillW * 0.5f, center.y - pillH * 0.5f)
            val rectSize = Size(pillW, pillH)

            drawRoundRect(
                color = if (isSpotlighted) accent else pillBgNormal,
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = CornerRadius(corner, corner)
            )
            drawRoundRect(
                color = if (isSpotlighted) Color.White.copy(alpha = 0.9f) else accent.copy(alpha = 0.78f),
                topLeft = topLeft,
                size = rectSize,
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = if (isSpotlighted) 1.6.dp.toPx() else 1.15.dp.toPx())
            )
            badgeTextPaint.color = if (isSpotlighted) pillTextOnFilled.toArgb() else accent.toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                countText,
                center.x,
                center.y + pillTextOffsetY,
                badgeTextPaint
            )
        }

        // 9b. Row count badges on the left edge of every row
        if (showRows) {
            for (row in cachedRowCounts) {
                val isSpot = highlightedDotAxisIsRow && highlightedDotLineKey == row.lineKey
                val badgePos = toScreen(row.minOtherWorld - 0.80f, row.worldPos)
                val edgePos = toScreen(row.minOtherWorld - 0.28f, row.worldPos)
                drawCountBadge(
                    center = badgePos,
                    anchorEdge = edgePos,
                    countText = "${row.dots.size}",
                    accent = rowAccent,
                    isSpotlighted = isSpot
                )
            }
        }

        // 9c. Column count badges along the top edge of every column (with smart stagger anti-overlap)
        if (showCols) {
            var staggerToggle = false
            var prevCol: DotLineCountInfo? = null
            for (col in cachedColCounts) {
                val isCloseStaggeredNeighbor = prevCol != null &&
                    abs(col.lineKey - prevCol.lineKey) == 1 &&
                    abs(col.minOtherWorld - prevCol.minOtherWorld) < 0.55f
                if (isCloseStaggeredNeighbor) {
                    staggerToggle = !staggerToggle
                } else {
                    staggerToggle = false
                }
                val topOffset = if (staggerToggle) 1.24f else 0.80f
                val isSpot = !highlightedDotAxisIsRow && highlightedDotLineKey == col.lineKey
                val badgePos = toScreen(col.worldPos, col.minOtherWorld - topOffset)
                val edgePos = toScreen(col.worldPos, col.minOtherWorld - 0.28f)
                drawCountBadge(
                    center = badgePos,
                    anchorEdge = edgePos,
                    countText = "${col.dots.size}",
                    accent = colAccent,
                    isSpotlighted = isSpot
                )
                prevCol = col
            }
        }
    }
}

internal fun DrawScope.drawConfiguredSplatterBurst(
    center: Offset,
    rawAge: Float,
    seedId: Long,
    baseColor: Color,
    config: SplatterStyleConfig,
    isTrail: Boolean,
    isCelebration: Boolean,
    zoomBoost: Float = 1f
) {
    val dpPx = density
    val eased = 1f - (1f - rawAge) * (1f - rawAge) * (1f - rawAge)
    val fade = (1f - rawAge * rawAge).coerceIn(0f, 1f)
    if (fade <= 0.01f) return

    val goldKumkumPalette = listOf(Color(0xFFF59E0B), RoseAccent, Color(0xFFFFF7ED), Color(0xFFEF4444))
    val holiRainbowPalette = listOf(
        Color(0xFFEC4899),
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFF38BDF8),
        Color(0xFFA855F7)
    )
    val peacockTealPalette = listOf(
        Color(0xFF14B8A6),
        Color(0xFF22D3EE),
        Color(0xFF34D399),
        Color(0xFF60A5FA),
        Color(0xFFA7F3D0)
    )
    val diyaEmberPalette = listOf(
        Color(0xFFFDE047),
        Color(0xFFFB923C),
        Color(0xFFF97316),
        Color(0xFFFEF3C7),
        Color(0xFFEF4444)
    )

    fun resolveColor(index: Int): Color = when {
        isCelebration -> listOf(Color(0xFFF59E0B), RoseAccent, EmeraldAligned, Color(0xFFF8FAFC))[index % 4]
        config.colorSource == SplatterColorSource.RICE_WHITE -> if (index % 3 == 0) Color(0xFFFFFFFF) else Color(0xFFE2E8F0)
        config.colorSource == SplatterColorSource.ROSE_ACCENT -> if (index % 3 == 0) Color(0xFFFDA4AF) else RoseAccent
        config.colorSource == SplatterColorSource.GOLD_KUMKUM -> goldKumkumPalette[index % goldKumkumPalette.size]
        config.colorSource == SplatterColorSource.HOLI_RAINBOW -> holiRainbowPalette[index % holiRainbowPalette.size]
        config.colorSource == SplatterColorSource.PEACOCK_TEAL -> peacockTealPalette[index % peacockTealPalette.size]
        config.colorSource == SplatterColorSource.DIYA_EMBER -> diyaEmberPalette[index % diyaEmberPalette.size]
        else -> if (index % 4 == 0) Color.White else baseColor
    }

    if (isTrail) {
        val trailCount = (config.dropletCount / 3).coerceIn(2, 5)
        val trailSpread = (config.spreadDp * 0.45f).coerceIn(5f, 16f)
        for (k in 0 until trailCount) {
            val h = ((seedId * 31L + k * 97L) and 0x7FFFFFFFL).toInt()
            val angleDeg = (h % 360).toFloat()
            val angle = angleDeg * PI.toFloat() / 180f
            val dist = (2f + (h % trailSpread.toInt().coerceAtLeast(3))) * dpPx * eased
            val gx = center.x + cos(angle) * dist
            val gy = center.y + sin(angle) * dist + rawAge * rawAge * (3.5f * config.gravity.factor * dpPx)
            val r = (config.sizeDp * 0.78f * dpPx * (1f - rawAge * 0.62f)).coerceAtLeast(0.85f)
            val col = resolveColor(k).copy(alpha = fade * 0.72f)
            drawSplatterParticle(
                shape = config.shape,
                px = gx,
                py = gy,
                r = r,
                angleDeg = angleDeg + rawAge * 40f,
                angleRad = angle,
                k = k,
                color = col,
                fade = fade * 0.85f
            )
        }
        return
    }

    // Optional subtle ripple ring (with dual delicate echo for celebration)
    if (config.showRing || isCelebration) {
        val ringMax = if (isCelebration) (config.spreadDp * 1.8f).coerceAtLeast(34f) else config.spreadDp * 1.25f
        val ringRadius = (4f + eased * ringMax) * dpPx * zoomBoost
        val ringColor = if (isCelebration) Color(0xFFF59E0B) else resolveColor(0)
        drawCircle(
            color = ringColor.copy(alpha = fade * (if (isCelebration) 0.44f else 0.34f)),
            radius = ringRadius,
            center = center,
            style = Stroke(width = (1.6f * (1f - rawAge * 0.6f) * dpPx).coerceAtLeast(0.9f))
        )
        if (isCelebration) {
            drawCircle(
                color = RoseAccent.copy(alpha = fade * 0.28f),
                radius = ringRadius * 0.68f,
                center = center,
                style = Stroke(width = (1.1f * (1f - rawAge * 0.5f) * dpPx).coerceAtLeast(0.7f))
            )
        }
    }

    // Subtle soft flash core at impact moment
    if (rawAge < 0.38f) {
        val flashAlpha = (1f - rawAge / 0.38f) * 0.24f
        drawCircle(
            color = resolveColor(0).copy(alpha = flashAlpha),
            radius = (config.sizeDp * 2.2f * dpPx * (0.6f + rawAge * 1.5f)).coerceAtLeast(2f),
            center = center
        )
    }

    val count = if (isCelebration) (config.dropletCount + 6).coerceIn(10, 20) else config.dropletCount.coerceIn(3, 18)
    val maxSpread = if (isCelebration) (config.spreadDp * 1.45f).coerceAtLeast(24f) else config.spreadDp.coerceIn(8f, 40f)
    val gravityShift = rawAge * rawAge * (8.5f * config.gravity.factor * dpPx)

    for (k in 0 until count) {
        val h = ((seedId * 43L + k * 89L) and 0x7FFFFFFFL).toInt()
        val angleDeg = k * (360f / count) + ((h % 27) - 13f)
        val angleRad = angleDeg * PI.toFloat() / 180f
        val reachFrac = 0.42f + ((h % 58) / 100f)
        val dist = (2.5f * dpPx) + (maxSpread * reachFrac * dpPx * zoomBoost * eased)
        val px = center.x + cos(angleRad) * dist
        val py = center.y + sin(angleRad) * dist + gravityShift

        val sizeJitter = 0.68f + ((h % 5) * 0.14f)
        val r = (config.sizeDp * sizeJitter * dpPx * (1f - rawAge * 0.58f)).coerceAtLeast(0.85f)
        val col = resolveColor(k).copy(alpha = fade * 0.90f)
        val spinOffset = if (k % 2 == 0) rawAge * 68f else -rawAge * 54f

        drawSplatterParticle(
            shape = config.shape,
            px = px,
            py = py,
            r = r,
            angleDeg = angleDeg + spinOffset,
            angleRad = angleRad,
            k = k,
            color = col,
            fade = fade
        )
    }
}

internal fun DrawScope.drawSplatterParticle(
    shape: SplatterShape,
    px: Float,
    py: Float,
    r: Float,
    angleDeg: Float,
    angleRad: Float,
    k: Int,
    color: Color,
    fade: Float
) {
    when (shape) {
        SplatterShape.DOTS -> {
            drawCircle(color = color.copy(alpha = fade * 0.22f), radius = r * 1.7f, center = Offset(px, py))
            drawCircle(color = color, radius = r, center = Offset(px, py))
        }

        SplatterShape.GRAINS -> {
            if (k % 3 == 0) {
                val grainLen = r * 2.1f
                val dx = cos(angleRad) * grainLen
                val dy = sin(angleRad) * grainLen
                drawLine(
                    color = color,
                    start = Offset(px - dx * 0.5f, py - dy * 0.5f),
                    end = Offset(px + dx * 0.5f, py + dy * 0.5f),
                    strokeWidth = (r * 0.85f).coerceAtLeast(0.9f),
                    cap = StrokeCap.Round
                )
            } else {
                drawCircle(color = color, radius = r * 0.88f, center = Offset(px, py))
            }
        }

        SplatterShape.DIAMONDS -> {
            val dr = r * 1.48f
            val diamond = Path().apply {
                moveTo(px, py - dr)
                lineTo(px + dr * 0.78f, py)
                lineTo(px, py + dr)
                lineTo(px - dr * 0.78f, py)
                close()
            }
            rotate(degrees = angleDeg + 45f, pivot = Offset(px, py)) {
                drawPath(diamond, color = color)
            }
        }

        SplatterShape.STARS -> {
            val arm = r * 1.78f
            val sw = (r * 0.65f).coerceAtLeast(1.0f)
            rotate(degrees = angleDeg, pivot = Offset(px, py)) {
                drawLine(color, Offset(px - arm, py), Offset(px + arm, py), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(color, Offset(px, py - arm), Offset(px, py + arm), strokeWidth = sw, cap = StrokeCap.Round)
            }
            drawCircle(color = Color.White.copy(alpha = fade * 0.85f), radius = r * 0.45f, center = Offset(px, py))
        }

        SplatterShape.RINGS -> {
            drawCircle(
                color = color,
                radius = r * 1.42f,
                center = Offset(px, py),
                style = Stroke(width = (r * 0.55f).coerceAtLeast(0.9f))
            )
        }

        SplatterShape.PETALS -> {
            // Tapered lotus petal with soft outer glow
            val len = r * 2.15f
            val wid = r * 1.05f
            val petal = Path().apply {
                moveTo(px, py - len)
                quadraticTo(px + wid, py - len * 0.15f, px, py + len * 0.75f)
                quadraticTo(px - wid, py - len * 0.15f, px, py - len)
                close()
            }
            rotate(degrees = angleDeg + 90f, pivot = Offset(px, py)) {
                drawPath(petal, color = color.copy(alpha = fade * 0.25f), style = Stroke(width = (r * 0.6f).coerceAtLeast(0.8f)))
                drawPath(petal, color = color)
            }
        }

        SplatterShape.SPARKLES -> {
            // Classic 4-point concave Kolam sparkle star
            val outer = r * 2.05f
            val inner = r * 0.46f
            val sparkle = Path().apply {
                moveTo(px, py - outer)
                quadraticTo(px + inner * 0.4f, py - inner * 0.4f, px + outer, py)
                quadraticTo(px + inner * 0.4f, py + inner * 0.4f, px, py + outer)
                quadraticTo(px - inner * 0.4f, py + inner * 0.4f, px - outer, py)
                quadraticTo(px - inner * 0.4f, py - inner * 0.4f, px, py - outer)
                close()
            }
            rotate(degrees = angleDeg * 0.6f, pivot = Offset(px, py)) {
                drawPath(sparkle, color = color)
            }
            drawCircle(color = Color.White.copy(alpha = fade * 0.9f), radius = r * 0.36f, center = Offset(px, py))
        }

        SplatterShape.CONFETTI -> {
            // Tumbling gold-leaf / festive foil flakes
            val w = r * 1.95f
            val h = r * 0.92f
            val flake = Path().apply {
                moveTo(px - w * 0.5f, py - h * 0.5f)
                lineTo(px + w * 0.5f, py - h * 0.35f)
                lineTo(px + w * 0.42f, py + h * 0.5f)
                lineTo(px - w * 0.42f, py + h * 0.35f)
                close()
            }
            rotate(degrees = angleDeg * 1.4f, pivot = Offset(px, py)) {
                drawPath(flake, color = color)
                drawLine(
                    color = Color.White.copy(alpha = fade * 0.48f),
                    start = Offset(px - w * 0.3f, py - h * 0.15f),
                    end = Offset(px + w * 0.25f, py - h * 0.15f),
                    strokeWidth = (r * 0.28f).coerceAtLeast(0.6f),
                    cap = StrokeCap.Round
                )
            }
        }

        SplatterShape.SWIRLS -> {
            // Delicate Sikku-inspired curved crescent arc
            val arcR = r * 1.65f
            val sw = (r * 0.62f).coerceAtLeast(1.0f)
            val arcPath = Path().apply {
                moveTo(px - arcR, py + arcR * 0.2f)
                cubicTo(
                    px - arcR * 0.5f, py - arcR * 1.15f,
                    px + arcR * 0.6f, py - arcR * 1.0f,
                    px + arcR, py + arcR * 0.35f
                )
            }
            rotate(degrees = angleDeg, pivot = Offset(px, py)) {
                drawPath(
                    path = arcPath,
                    color = color,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
                drawCircle(color = Color.White.copy(alpha = fade * 0.72f), radius = r * 0.32f, center = Offset(px + arcR, py + arcR * 0.35f))
            }
        }

        SplatterShape.HEARTS -> {
            val s = r * 1.38f
            val heart = Path().apply {
                moveTo(px, py + s * 0.95f)
                cubicTo(px - s * 1.45f, py + s * 0.1f, px - s * 1.1f, py - s * 1.15f, px, py - s * 0.3f)
                cubicTo(px + s * 1.1f, py - s * 1.15f, px + s * 1.45f, py + s * 0.1f, px, py + s * 0.95f)
                close()
            }
            rotate(degrees = (angleDeg % 60f) - 30f, pivot = Offset(px, py)) {
                drawPath(heart, color = color)
            }
        }
    }
}

@Composable
fun KolamMiniPreviewCanvas(
    design: KolamDesign,
    showDots: Boolean = true,
    dotShape: DotShape = DotShape.CIRCLE,
    paletteColors: List<Color> = NewPaletteStrokeColors,
    dotColor: Color = Color(0xFF94A3B8),
    overrideBrushColor: Color? = null,
    precomputedGeometry: KolamGeometry? = null,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val geometry = precomputedGeometry ?: remember(
        design.dots,
        design.openGates,
        design.curvature,
        design.loopRadius,
        design.vertexOffsets,
        design.markerStrokes,
        design.freehandStrokes,
        design.hideAutoWeave
    ) {
        PrastaramEngine.analyzeGeometry(design)
    }

    Canvas(modifier = modifier) {
        val gridCenterX = (geometry.minX + geometry.maxX) * 0.5f
        val gridCenterY = (geometry.minY + geometry.maxY) * 0.5f
        val spanX = (geometry.maxX - geometry.minX).coerceAtLeast(1.8f)
        val spanY = (geometry.maxY - geometry.minY).coerceAtLeast(1.8f)
        val scalePx = min(size.width * 0.80f / spanX, size.height * 0.80f / spanY)
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        val rad = design.rotationDegrees * PI.toFloat() / 180f
        val cosR = cos(rad)
        val sinR = sin(rad)

        if (showDots) {
            val r = (scalePx * 0.065f).coerceIn(1.5f, 4.5f)
            val resolvedDot = if (!isDarkTheme && dotColor.luminance() > 0.62f) Color(0xFF475569) else dotColor
            val dotCol = resolvedDot.copy(alpha = if (isDarkTheme) 0.72f else 0.78f)
            for (d in design.dots) {
                val dx = d.worldX - gridCenterX
                val dy = d.worldY - gridCenterY
                val px = cx + (dx * cosR - dy * sinR) * scalePx
                val py = cy + (dx * sinR + dy * cosR) * scalePx
                when (dotShape) {
                    DotShape.CIRCLE -> drawCircle(dotCol, r, Offset(px, py))
                    DotShape.RING -> drawCircle(dotCol, r, Offset(px, py), style = Stroke(1.3f))
                    DotShape.DIAMOND -> drawCircle(dotCol, r, Offset(px, py))
                    DotShape.CROSS -> {
                        drawLine(dotCol, Offset(px - r, py), Offset(px + r, py), 1.3f)
                        drawLine(dotCol, Offset(px, py - r), Offset(px, py + r), 1.3f)
                    }
                }
            }
        }

        val activeColors = paletteColors.ifEmpty { NewPaletteStrokeColors }
        val strokePx = (scalePx * 0.075f).coerceIn(1.8f, 4.5f)
        for (loop in geometry.loops) {
            val col = if (design.colorMode == KolamColorMode.FESTIVAL) {
                activeColors[loop.colorIndex % activeColors.size]
            } else {
                overrideBrushColor ?: parseHexColor(design.brushColorHex)
            }
            val shiftedVerts = loop.vertices.map {
                GridPoint(it.x - gridCenterX, it.y - gridCenterY)
            }
            val path = PrastaramEngine.buildSmoothLoopComposePath(
                vertices = shiftedVerts,
                curvature = design.curvature,
                scalePx = scalePx,
                centerX = cx,
                centerY = cy,
                rotationDeg = design.rotationDegrees,
                vertexCurvatures = loop.vertexCurvatures
            )
            if (!isDarkTheme) {
                val lum = col.luminance()
                drawPath(
                    path = path,
                    color = Color(0xFF2A1D24).copy(alpha = if (lum > 0.62f) 0.66f else 0.28f),
                    style = Stroke(width = strokePx + (if (lum > 0.62f) 2.2f else 1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            drawPath(
                path = path,
                color = col,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val scaleNormMini = (scalePx / 48f).coerceIn(0.32f, 1.25f)
        for (marker in geometry.markerStrokeMetrics) {
            if (marker.sampledPoints.size < 2) continue
            val mPath = PrastaramEngine.buildOpenMarkerComposePath(
                sampled = marker,
                fraction = 1f,
                gridCenterX = gridCenterX,
                gridCenterY = gridCenterY,
                scalePx = scalePx,
                centerX = cx,
                centerY = cy,
                rotationDeg = design.rotationDegrees
            )
            val markerColor = parseHexColor(marker.colorHex)
            val markerW = (marker.widthDp * density * scaleNormMini * 0.45f).coerceIn(2.0f, 8.5f)
            drawPath(
                path = mPath,
                color = markerColor,
                style = Stroke(width = markerW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun findNearestGate(
    wx: Float,
    wy: Float,
    sites: List<com.example.engine.GateSite>,
    maxDistGrid: Float
): GateCoord? {
    var bestOrtho: GateCoord? = null
    var bestOrthoDist = maxDistGrid
    var bestStaggered: GateCoord? = null
    var bestStaggeredDist = minOf(maxDistGrid, 0.34f)
    for (s in sites) {
        val d = hypot(wx - s.coord.worldX, wy - s.coord.worldY)
        if (s.isStaggered) {
            if (d < bestStaggeredDist) {
                bestStaggeredDist = d
                bestStaggered = s.coord
            }
        } else {
            if (d < bestOrthoDist) {
                bestOrthoDist = d
                bestOrtho = s.coord
            }
        }
    }
    return when {
        bestOrtho == null -> bestStaggered
        bestStaggered != null && bestStaggeredDist < 0.24f && bestStaggeredDist < bestOrthoDist -> bestStaggered
        else -> bestOrtho
    }
}

private fun findNearestDiagCenter(
    wx: Float,
    wy: Float,
    centers: List<DotCoord>,
    maxDistGrid: Float
): DotCoord? {
    var best: DotCoord? = null
    var bestDist = maxDistGrid
    for (c in centers) {
        val d = hypot(wx - c.worldX, wy - c.worldY)
        if (d < bestDist) {
            bestDist = d
            best = c
        }
    }
    return best
}

private fun findNearestLoopHandle(
    wx: Float,
    wy: Float,
    handles: List<LoopHandleInfo>,
    maxDistGrid: Float
): LoopHandleInfo? {
    var best: LoopHandleInfo? = null
    var bestDist = maxDistGrid
    for (h in handles) {
        val d = hypot(wx - h.currentPoint.x, wy - h.currentPoint.y)
        if (d < bestDist) {
            bestDist = d
            best = h
        }
    }
    return best
}

private fun findNearestDot(
    wx: Float,
    wy: Float,
    dots: List<DotCoord>,
    maxDistGrid: Float
): DotCoord? {
    var best: DotCoord? = null
    var bestDist = maxDistGrid
    for (dot in dots) {
        val d = hypot(wx - dot.worldX, wy - dot.worldY)
        if (d < bestDist) {
            bestDist = d
            best = dot
        }
    }
    return best
}

private fun detectAxisAlignment(dx: Float, dy: Float): String? {
    val dist = hypot(dx, dy)
    if (dist < 0.25f) return "Center"
    val threshold = 0.16f
    return when {
        abs(dy) < threshold -> "0°"
        abs(dx) < threshold -> "90°"
        abs(dx - dy) < threshold -> "45°"
        abs(dx + dy) < threshold -> "135°"
        else -> null
    }
}
