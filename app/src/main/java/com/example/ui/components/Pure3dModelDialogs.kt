package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ExploreUploadStore
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshCodec
import com.example.engine.Pure3dMeshData
import com.example.engine.Pure3dMeshEngine
import com.example.engine.Pure3dMeshTopology
import com.example.engine.Pure3dReconstructionResult
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.segmentedVerticalShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private const val PURE_3D_DEFAULT_YAW = -18f
private const val PURE_3D_DEFAULT_PITCH = 10f

private fun wrapPure3dYaw(angle: Float): Float {
    var wrapped = angle % 360f
    if (wrapped > 180f) wrapped -= 360f
    if (wrapped < -180f) wrapped += 360f
    return wrapped
}

/**
 * M3 Expressive chooser sheet for creating a pure 3D scan model (zero slab) from live ARCore
 * scanning or a photo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Pure3dSourceChooserSheet(
    onStartLiveArScan: () -> Unit,
    onCapturePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    onPickFromFiles: () -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("pure_3d_source_chooser_sheet")
        ) {
            Text(
                text = "Create Pure 3D Scan",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Text(
                text = "Scan live with ARCore depth or convert any photo into a floating, slab-free 3D model saved in Explore.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))

            val items = listOf(
                Triple(
                    "Live 3D Camera Scan",
                    "Sweep around your object using ARCore depth & 3D point cloud",
                    Icons.Rounded.ViewInAr
                ) to onStartLiveArScan,
                Triple(
                    "From Camera Photo",
                    "Snap a clean photo and isolate the 3D subject",
                    Icons.Rounded.CameraAlt
                ) to onCapturePhoto,
                Triple(
                    "From Photos & Gallery",
                    "Pick an existing photo and remove background into 3D",
                    Icons.Rounded.PhotoLibrary
                ) to onPickFromGallery,
                Triple(
                    "From Phone Files",
                    "Select an image file from device storage",
                    Icons.Rounded.UploadFile
                ) to onPickFromFiles
            )

            items.forEachIndexed { idx, (meta, action) ->
                val (title, subtitle, icon) = meta
                Surface(
                    color = if (idx == 0) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    shape = segmentedVerticalShape(idx, items.size),
                    border = BorderStroke(
                        1.dp,
                        if (idx == 0) scheme.primary.copy(alpha = 0.45f) else scheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .m3SpringPress()
                        .clip(segmentedVerticalShape(idx, items.size))
                        .clickable {
                            onDismiss()
                            action()
                        }
                        .testTag("pure_3d_source_opt_$idx")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    color = if (idx == 0) scheme.primary else scheme.secondaryContainer,
                                    shape = MaterialShapes.Cookie6Sided.toShape()
                                )
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = if (idx == 0) scheme.onPrimary else scheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (idx == 0) scheme.onPrimaryContainer else scheme.onSurface
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (idx == 0) scheme.onPrimaryContainer.copy(alpha = 0.85f) else scheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (idx == 0) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Photo-to-3D preparation screen: shows the full uncropped EXIF-oriented image with live
 * automatic background removal preview (`Floating Object` vs `Clean Surface`) and tap-to-center
 * subject focus before building the OpenGL 3D triangle mesh.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Pure3dPhotoPrepareDialog(
    sourceBitmap: Bitmap,
    suggestedTitle: String,
    onModelBuilt: (Pure3dReconstructionResult, Pure3dIsolationMode, String) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var isolationMode by remember { mutableStateOf(Pure3dIsolationMode.FLOATING_OBJECT) }
    var focusNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var reconstruction by remember(sourceBitmap) { mutableStateOf<Pure3dReconstructionResult?>(null) }
    var isBuilding by remember { mutableStateOf(true) }

    LaunchedEffect(sourceBitmap, focusNorm) {
        isBuilding = true
        val built = withContext(Dispatchers.Default) {
            Pure3dMeshEngine.reconstructFromBitmap(
                sourceBitmap = sourceBitmap,
                focusX = focusNorm.x,
                focusY = focusNorm.y,
                isolationMode = isolationMode
            )
        }
        reconstruction = built
        isBuilding = false
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Scaffold(
            containerColor = scheme.surfaceContainerLowest,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = {
                        Text(
                            text = "Isolate 3D Subject",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    subtitle = {
                        Text(
                            text = "Tap object center if needed · Zero slab or walls",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        FilledTonalIconButton(
                            onClick = onDismiss,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pure_3d_prepare_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.surfaceContainerLow,
                        titleContentColor = scheme.onSurface
                    )
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerLowest)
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
                    val activePreviewBmp = when {
                        reconstruction != null && isolationMode == Pure3dIsolationMode.FLOATING_OBJECT ->
                            reconstruction!!.isolatedBitmap
                        reconstruction != null ->
                            reconstruction!!.rawBitmap
                        else -> sourceBitmap
                    }
                    val imgBitmap = remember(activePreviewBmp) {
                        if (!activePreviewBmp.isRecycled) activePreviewBmp.asImageBitmap() else null
                    }

                    // Subtle studio dot backdrop behind transparent background cutout
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 22.dp.toPx()
                        var y = step * 0.5f
                        while (y < size.height) {
                            var x = step * 0.5f
                            while (x < size.width) {
                                drawCircle(
                                    color = scheme.outlineVariant.copy(alpha = 0.22f),
                                    radius = 1.4.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }

                    if (imgBitmap != null) {
                        Image(
                            bitmap = imgBitmap,
                            contentDescription = "Subject isolation preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * focusNorm.x
                        val cy = size.height * focusNorm.y
                        drawCircle(
                            color = scheme.primary.copy(alpha = 0.85f),
                            radius = 18.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    if (isBuilding) {
                        Surface(
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                CircularWavyProgressIndicator(
                                    color = scheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Isolating 3D foreground…",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Pure3dIsolationToggleRow(
                            isolationMode = isolationMode,
                            onSelectMode = { isolationMode = it }
                        )

                        FilledTonalButton(
                            onClick = {
                                val ready = reconstruction
                                if (ready != null && !isBuilding) {
                                    onModelBuilt(ready, isolationMode, suggestedTitle)
                                }
                            },
                            enabled = reconstruction != null && !isBuilding,
                            shapes = ButtonDefaults.shapes(),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .m3SpringPress()
                                .testTag("pure_3d_build_from_photo_btn")
                        ) {
                            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Build Pure 3D Model",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed OpenGL ES 2.0 Preview & Save screen for a newly reconstructed Pure 3D Model.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Pure3dModelPreviewAndSaveDialog(
    reconstruction: Pure3dReconstructionResult,
    initialTitle: String,
    initialIsolationMode: Pure3dIsolationMode = Pure3dIsolationMode.FLOATING_OBJECT,
    isSaving: Boolean,
    onSaveToExplore: (
        title: String,
        category: ExploreCategory,
        isolationMode: Pure3dIsolationMode,
        depthScale: Float
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    var titleText by remember(initialTitle) {
        mutableStateOf(initialTitle.ifBlank { "Pure 3D Scan" }.take(44))
    }
    var selectedCategory by remember { mutableStateOf(ExploreCategory.IMPORTED) }
    var isolationMode by remember(initialIsolationMode) { mutableStateOf(initialIsolationMode) }
    var depthScale by remember(reconstruction.meshData.depthScaleDefault) {
        mutableFloatStateOf(reconstruction.meshData.depthScaleDefault)
    }

    val yawAnim = remember { Animatable(PURE_3D_DEFAULT_YAW) }
    val pitchAnim = remember { Animatable(PURE_3D_DEFAULT_PITCH) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    fun reset3dAngle() {
        zoom = 1f
        panOffset = Offset.Zero
        scope.launch {
            launch { yawAnim.animateTo(PURE_3D_DEFAULT_YAW, animationSpec = motionScheme.defaultSpatialSpec()) }
            launch { pitchAnim.animateTo(PURE_3D_DEFAULT_PITCH, animationSpec = motionScheme.defaultSpatialSpec()) }
        }
    }

    BackHandler(enabled = !isSaving, onBack = onDismiss)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isSaving,
            dismissOnClickOutside = false
        )
    ) {
        Scaffold(
            containerColor = scheme.surfaceContainerLowest,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text("Pure 3D Model", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    subtitle = {
                        Text(
                            text = when {
                                reconstruction.meshData.topology == Pure3dMeshTopology.OBJECT_360 ->
                                    "${reconstruction.capturedPointCount} angles fused into 360° 3D · Drag to spin"
                                reconstruction.usedHardwareDepth ->
                                    "ARCore 3D Depth · Drag 360° to inspect"
                                else ->
                                    "3D Surface Model · Drag 360° to inspect"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        FilledTonalIconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pure_3d_save_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        FilledTonalIconButton(
                            onClick = { reset3dAngle() },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pure_3d_save_reset_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset 3D angle")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.surfaceContainerLow,
                        titleContentColor = scheme.onSurface
                    )
                )
            }
        ) { innerPadding ->
            val activeTexture = if (isolationMode == Pure3dIsolationMode.FLOATING_OBJECT) {
                reconstruction.isolatedBitmap
            } else {
                reconstruction.rawBitmap
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

                val viewportContent: @Composable (Modifier) -> Unit = { vpMod ->
                    Pure3dModelGlViewport(
                        meshData = reconstruction.meshData,
                        textureBitmap = activeTexture,
                        isolationMode = isolationMode,
                        depthScale = depthScale,
                        yawDeg = yawAnim.value,
                        pitchDeg = pitchAnim.value,
                        zoom = zoom,
                        panOffset = panOffset,
                        onOrbitTilt = { dx, dy ->
                            scope.launch {
                                yawAnim.snapTo(wrapPure3dYaw(yawAnim.value + dx * 0.45f))
                                pitchAnim.snapTo((pitchAnim.value + dy * 0.36f).coerceIn(-82f, 82f))
                            }
                        },
                        onTransform = { zDelta, pDelta ->
                            zoom = (zoom * zDelta).coerceIn(0.6f, 4.2f)
                            panOffset = if (zoom <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    (panOffset.x + pDelta.x).coerceIn(-360f, 360f),
                                    (panOffset.y + pDelta.y).coerceIn(-360f, 360f)
                                )
                            }
                        },
                        onDoubleTapReset = { reset3dAngle() },
                        backgroundColor = scheme.surfaceContainerLowest,
                        modifier = vpMod
                    )
                }

                val saveFormPanel: @Composable (Modifier) -> Unit = { panelMod ->
                    Surface(
                        color = scheme.surfaceContainerLow,
                        shape = if (isLandscape) {
                            RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                        } else {
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        },
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                        tonalElevation = 4.dp,
                        modifier = panelMod
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            val is360Object = reconstruction.meshData.topology == Pure3dMeshTopology.OBJECT_360
                            Pure3dIsolationToggleRow(
                                isolationMode = isolationMode,
                                onSelectMode = { isolationMode = it },
                                is360Object = is360Object
                            )

                            Pure3dDepthSliderRow(
                                depthScale = depthScale,
                                onDepthChange = { depthScale = it },
                                is360Object = is360Object
                            )

                            OutlinedTextField(
                                value = titleText,
                                onValueChange = { titleText = it.take(44) },
                                label = { Text("Model Name") },
                                placeholder = { Text("My 3D Scan") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pure_3d_model_name_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                ExploreCategory.uploadAssignable.forEach { cat ->
                                    val selected = selectedCategory == cat
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat.label, style = MaterialTheme.typography.labelLarge) },
                                        leadingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Done,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                                )
                                            }
                                        } else null,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    if (!isSaving) {
                                        onSaveToExplore(titleText, selectedCategory, isolationMode, depthScale)
                                    }
                                },
                                enabled = !isSaving,
                                shapes = ButtonDefaults.shapes(),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .m3SpringPress()
                                    .testTag("pure_3d_save_explore_btn")
                            ) {
                                if (isSaving) {
                                    CircularWavyProgressIndicator(
                                        color = scheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text("Saving 3D Model…", style = MaterialTheme.typography.labelLargeEmphasized)
                                } else {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Save 3D Model to Explore", style = MaterialTheme.typography.labelLargeEmphasized)
                                }
                            }
                        }
                    }
                }

                val containerMaxHeight = this@BoxWithConstraints.maxHeight
                if (isLandscape) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        viewportContent(Modifier.weight(1.25f).fillMaxHeight())
                        saveFormPanel(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        viewportContent(Modifier.weight(1f).fillMaxWidth())
                        saveFormPanel(Modifier.fillMaxWidth().heightIn(max = containerMaxHeight * 0.48f))
                    }
                }
            }
        }
    }
}

/**
 * Unobstructed Interactive Pure 3D Model Viewer opened when tapping any saved Pure 3D Model in Explore.
 *
 * Features:
 * - Dedicated unobstructed 3D viewport (zero UI covering the preview in portrait or landscape)
 * - Swipeable slide-to-next/previous navigation bar across all Explore photos & 3D models
 * - Collapsible Tune drawer (collapsed by default) for Isolation Mode & 3D Depth
 * - Practical actions: Place in AR, Trace in Draw, Save Photo, and Delete
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Pure3dExploreModelViewerDialog(
    entry: ExploreKolamEntry,
    navigableEntries: List<ExploreKolamEntry> = listOf(entry),
    onNavigateToEntry: (ExploreKolamEntry) -> Unit = {},
    onPlaceInAr: ((imagePath: String, depthScale: Float) -> Unit)? = null,
    onTraceInCanvas: ((imagePath: String) -> Unit)? = null,
    onSavePhoto: ((Bitmap, String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()

    val currentIndex = remember(navigableEntries, entry.id) {
        navigableEntries.indexOfFirst { it.id == entry.id }
    }
    val hasPrev = currentIndex > 0
    val hasNext = currentIndex >= 0 && currentIndex < navigableEntries.lastIndex

    var isolationMode by remember(entry.id) {
        mutableStateOf(Pure3dIsolationMode.fromStorageKey(entry.pure3dIsolationMode))
    }
    var depthScale by remember(entry.id) {
        mutableFloatStateOf(entry.area3dReliefDepth.coerceIn(0.1f, 1.5f))
    }
    var showTuneControls by remember { mutableStateOf(false) }

    val loadedAssets by produceState<Triple<Pure3dMeshData?, Bitmap?, Bitmap?>?>(
        initialValue = null,
        key1 = entry.id
    ) {
        value = withContext(Dispatchers.IO) {
            val mesh = entry.pure3dMeshPath?.takeIf { it.isNotBlank() }?.let { path ->
                Pure3dMeshCodec.readFromFile(File(path))
            }
            val isoBmp = entry.localImagePath?.takeIf { it.isNotBlank() }?.let { path ->
                ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = 1280)
            }
            val rawBmp = entry.pure3dRawImagePath?.takeIf { it.isNotBlank() }?.let { path ->
                ExploreUploadStore.decodeSampledBitmapFromFile(path, maxDimPx = 1280)
            }
            Triple(mesh, isoBmp, rawBmp)
        }
    }

    val yawAnim = remember { Animatable(PURE_3D_DEFAULT_YAW) }
    val pitchAnim = remember { Animatable(PURE_3D_DEFAULT_PITCH) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(entry.id) {
        zoom = 1f
        panOffset = Offset.Zero
        yawAnim.snapTo(PURE_3D_DEFAULT_YAW)
        pitchAnim.snapTo(PURE_3D_DEFAULT_PITCH)
    }

    fun resetView() {
        zoom = 1f
        panOffset = Offset.Zero
        scope.launch {
            launch { yawAnim.animateTo(PURE_3D_DEFAULT_YAW, animationSpec = motionScheme.defaultSpatialSpec()) }
            launch { pitchAnim.animateTo(PURE_3D_DEFAULT_PITCH, animationSpec = motionScheme.defaultSpatialSpec()) }
        }
    }

    val activeImagePath = if (isolationMode == Pure3dIsolationMode.FLOATING_OBJECT) {
        entry.localImagePath ?: entry.pure3dRawImagePath.orEmpty()
    } else {
        entry.pure3dRawImagePath ?: entry.localImagePath.orEmpty()
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Scaffold(
            containerColor = scheme.surfaceContainerLowest,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = {
                        Text(
                            text = entry.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    subtitle = {
                        val posText = if (navigableEntries.size > 1 && currentIndex >= 0) {
                            "${currentIndex + 1} / ${navigableEntries.size} · "
                        } else ""
                        Text(
                            text = "${posText}Pure 3D Model · Drag 360°",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        FilledTonalIconButton(
                            onClick = onDismiss,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(48.dp)
                                .testTag("pure_3d_viewer_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        FilledTonalIconButton(
                            onClick = { resetView() },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pure_3d_viewer_reset_btn")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset 3D angle")
                        }
                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            FilledTonalIconButton(
                                onClick = { menuExpanded = true },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("pure_3d_viewer_menu_btn")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                            }
                            val assets = loadedAssets
                            val saveCandidateBmp = if (isolationMode == Pure3dIsolationMode.FLOATING_OBJECT) {
                                assets?.second ?: assets?.third
                            } else {
                                assets?.third ?: assets?.second
                            }
                            val hasActionGroup = onPlaceInAr != null || onTraceInCanvas != null || (onSavePhoto != null && saveCandidateBmp != null)
                            val groupCount = (if (hasActionGroup) 1 else 0) + (if (onDelete != null) 1 else 0)
                            if (groupCount > 0) {
                                DropdownMenuPopup(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    var gIdx = 0
                                    if (hasActionGroup) {
                                        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = gIdx++, count = groupCount)) {
                                            if (onPlaceInAr != null && activeImagePath.isNotBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("Place in AR") },
                                                    leadingIcon = { Icon(Icons.Rounded.ViewInAr, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onDismiss()
                                                        onPlaceInAr(activeImagePath, depthScale)
                                                    },
                                                    modifier = Modifier.testTag("pure_3d_menu_ar_btn")
                                                )
                                            }
                                            if (onTraceInCanvas != null && activeImagePath.isNotBlank()) {
                                                DropdownMenuItem(
                                                    text = { Text("Trace in Draw") },
                                                    leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onDismiss()
                                                        onTraceInCanvas(activeImagePath)
                                                    },
                                                    modifier = Modifier.testTag("pure_3d_menu_trace_btn")
                                                )
                                            }
                                            if (onSavePhoto != null && saveCandidateBmp != null && !saveCandidateBmp.isRecycled) {
                                                DropdownMenuItem(
                                                    text = { Text("Save Photo to Gallery") },
                                                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onSavePhoto(saveCandidateBmp, entry.title)
                                                    },
                                                    modifier = Modifier.testTag("pure_3d_menu_save_photo_btn")
                                                )
                                            }
                                        }
                                    }
                                    if (onDelete != null) {
                                        if (hasActionGroup) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                                        DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = gIdx, count = groupCount)) {
                                            DropdownMenuItem(
                                                text = { Text("Delete 3D Model", color = scheme.error) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = scheme.error
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDelete()
                                                    onDismiss()
                                                },
                                                modifier = Modifier.testTag("pure_3d_viewer_delete_btn")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = scheme.surfaceContainerLow,
                        titleContentColor = scheme.onSurface
                    )
                )
            }
        ) { innerPadding ->
            val assets = loadedAssets
            val mesh = assets?.first
            val isoBmp = assets?.second
            val rawBmp = assets?.third ?: isoBmp
            val activeTexture = if (isolationMode == Pure3dIsolationMode.FLOATING_OBJECT) {
                isoBmp ?: rawBmp
            } else {
                rawBmp ?: isoBmp
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp

                val viewportStage: @Composable (Modifier) -> Unit = { stageMod ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = stageMod.background(scheme.surfaceContainerLowest)
                    ) {
                        if (assets == null || mesh == null || activeTexture == null) {
                            CircularWavyProgressIndicator(color = scheme.primary)
                        } else {
                            Pure3dModelGlViewport(
                                meshData = mesh,
                                textureBitmap = activeTexture,
                                isolationMode = isolationMode,
                                depthScale = depthScale,
                                yawDeg = yawAnim.value,
                                pitchDeg = pitchAnim.value,
                                zoom = zoom,
                                panOffset = panOffset,
                                onOrbitTilt = { dx, dy ->
                                    scope.launch {
                                        yawAnim.snapTo(wrapPure3dYaw(yawAnim.value + dx * 0.45f))
                                        pitchAnim.snapTo((pitchAnim.value + dy * 0.36f).coerceIn(-82f, 82f))
                                    }
                                },
                                onTransform = { zDelta, pDelta ->
                                    zoom = (zoom * zDelta).coerceIn(0.6f, 4.2f)
                                    panOffset = if (zoom <= 1.02f) {
                                        Offset.Zero
                                    } else {
                                        Offset(
                                            (panOffset.x + pDelta.x).coerceIn(-360f, 360f),
                                            (panOffset.y + pDelta.y).coerceIn(-360f, 360f)
                                        )
                                    }
                                },
                                onDoubleTapReset = { resetView() },
                                backgroundColor = scheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                val controlsPanel: @Composable (Modifier) -> Unit = { panelMod ->
                    Surface(
                        color = scheme.surfaceContainerLow,
                        shape = if (isLandscape) {
                            RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                        } else {
                            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                        },
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                        tonalElevation = 3.dp,
                        modifier = panelMod
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            // Collapsible 3D tuning drawer (collapsed by default so 3D preview stays maximally open)
                            AnimatedVisibility(
                                visible = showTuneControls || isLandscape,
                                enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                exit = shrinkVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                    fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val is360Object = mesh?.topology == Pure3dMeshTopology.OBJECT_360
                                    Pure3dIsolationToggleRow(
                                        isolationMode = isolationMode,
                                        onSelectMode = { isolationMode = it },
                                        is360Object = is360Object
                                    )
                                    Pure3dDepthSliderRow(
                                        depthScale = depthScale,
                                        onDepthChange = { depthScale = it },
                                        is360Object = is360Object
                                    )
                                }
                            }

                            // Slide-to-Next / Previous Bar (supports both horizontal swipe and prev/next buttons)
                            if (navigableEntries.size > 1 && currentIndex >= 0) {
                                var dragAccum by remember(entry.id) { mutableFloatStateOf(0f) }
                                Surface(
                                    color = scheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pointerInput(entry.id, navigableEntries) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { dragAccum = 0f },
                                                onDragEnd = {
                                                    if (dragAccum <= -72f && hasNext) {
                                                        onNavigateToEntry(navigableEntries[currentIndex + 1])
                                                    } else if (dragAccum >= 72f && hasPrev) {
                                                        onNavigateToEntry(navigableEntries[currentIndex - 1])
                                                    }
                                                    dragAccum = 0f
                                                },
                                                onDragCancel = { dragAccum = 0f },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    dragAccum += dragAmount
                                                }
                                            )
                                        }
                                        .testTag("pure_3d_slide_nav_bar")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = { if (hasPrev) onNavigateToEntry(navigableEntries[currentIndex - 1]) },
                                            enabled = hasPrev,
                                            shapes = IconButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pure_3d_prev_entry_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                contentDescription = "Previous item"
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${currentIndex + 1} / ${navigableEntries.size}",
                                                style = MaterialTheme.typography.labelLargeEmphasized,
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "Slide here for next",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalIconButton(
                                            onClick = { if (hasNext) onNavigateToEntry(navigableEntries[currentIndex + 1]) },
                                            enabled = hasNext,
                                            shapes = IconButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pure_3d_next_entry_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = "Next item"
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Action Row: Tune | Trace | Place in AR
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (!isLandscape) {
                                    ToggleButton(
                                        checked = showTuneControls,
                                        onCheckedChange = { showTuneControls = it },
                                        shapes = ToggleButtonDefaults.shapesFor(44.dp),
                                        colors = ToggleButtonDefaults.toggleButtonColors(
                                            containerColor = scheme.surfaceContainerHigh,
                                            contentColor = scheme.onSurfaceVariant,
                                            checkedContainerColor = scheme.secondaryContainer,
                                            checkedContentColor = scheme.onSecondaryContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pure_3d_tune_toggle_btn")
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = "Tune 3D", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Tune", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                                    }
                                }

                                if (onTraceInCanvas != null && activeImagePath.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onTraceInCanvas(activeImagePath)
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .m3SpringPress()
                                            .testTag("pure_3d_viewer_trace_btn")
                                    ) {
                                        Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Trace", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                                    }
                                }

                                if (onPlaceInAr != null && activeImagePath.isNotBlank()) {
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onPlaceInAr(activeImagePath, depthScale)
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = scheme.primary,
                                            contentColor = scheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1.1f)
                                            .heightIn(min = 48.dp)
                                            .m3SpringPress()
                                            .testTag("pure_3d_viewer_place_ar_btn")
                                    ) {
                                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Place in AR", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        viewportStage(Modifier.weight(1.35f).fillMaxHeight())
                        controlsPanel(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        viewportStage(Modifier.weight(1f).fillMaxWidth())
                        controlsPanel(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Pure3dIsolationToggleRow(
    isolationMode: Pure3dIsolationMode,
    onSelectMode: (Pure3dIsolationMode) -> Unit,
    is360Object: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pure_3d_isolation_toggle_row")
    ) {
        val isFloating = isolationMode == Pure3dIsolationMode.FLOATING_OBJECT
        ToggleButton(
            checked = isFloating,
            onCheckedChange = { onSelectMode(Pure3dIsolationMode.FLOATING_OBJECT) },
            shapes = ToggleButtonDefaults.shapesFor(44.dp),
            colors = ToggleButtonDefaults.toggleButtonColors(
                containerColor = scheme.surfaceContainer,
                contentColor = scheme.onSurfaceVariant,
                checkedContainerColor = scheme.primaryContainer,
                checkedContentColor = scheme.onPrimaryContainer
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("pure_3d_mode_floating")
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (is360Object) "360° Sculpted" else Pure3dIsolationMode.FLOATING_OBJECT.label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        ToggleButton(
            checked = !isFloating,
            onCheckedChange = { onSelectMode(Pure3dIsolationMode.CLEAN_SURFACE) },
            shapes = ToggleButtonDefaults.shapesFor(44.dp),
            colors = ToggleButtonDefaults.toggleButtonColors(
                containerColor = scheme.surfaceContainer,
                contentColor = scheme.onSurfaceVariant,
                checkedContainerColor = scheme.secondaryContainer,
                checkedContentColor = scheme.onSecondaryContainer
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("pure_3d_mode_surface")
        ) {
            Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (is360Object) "360° Smooth" else Pure3dIsolationMode.CLEAN_SURFACE.label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Pure3dDepthSliderRow(
    depthScale: Float,
    onDepthChange: (Float) -> Unit,
    is360Object: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (is360Object) "3D Volume" else "3D Depth",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "%d%%", (depthScale * 100f).roundToInt()),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.primary
            )
        }
        Slider(
            value = depthScale.coerceIn(0.1f, 1.5f),
            onValueChange = onDepthChange,
            valueRange = 0.1f..1.5f,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pure_3d_depth_slider")
        )
    }
}
