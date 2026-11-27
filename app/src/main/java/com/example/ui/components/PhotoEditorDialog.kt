package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppSettings
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreUploadStore
import com.example.data.PhotoCropAspect
import com.example.data.PhotoDoodleStroke
import com.example.data.PhotoEditSpec
import com.example.data.PhotoEditorEngine
import com.example.data.PhotoFilterPreset
import com.example.data.PhotoShareHelper
import com.example.export.KolamRendererBitmap
import com.example.ui.theme.m3SpringPress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PhotoEditorTool(val label: String) {
    ADJUST("Adjust"),
    FILTERS("Filters"),
    CROP("Crop"),
    DRAW("Draw")
}

private val EditorChalkSwatches = listOf(
    "Chalk White" to Color(0xFFFDFBF7),
    "Turmeric Gold" to Color(0xFFF6C244),
    "Kumkum Red" to Color(0xFFE03E36),
    "Lotus Pink" to Color(0xFFF06292),
    "Peacock Teal" to Color(0xFF26A69A),
    "Charcoal Ink" to Color(0xFF1F1D1B)
)

/**
 * Full-screen Material 3 Expressive Photo Editor for taken, imported, and AR-captured Kolam photos.
 *
 * Supports live non-destructive preview of:
 * - Brightness, Contrast, Saturation, Warmth, and Brand Watermark toggle
 * - Kolam-tuned color filter presets with live thumbnail strip
 * - 90° Rotation, Horizontal/Vertical Flip, Aspect-Ratio Cropping, and Pinch/Drag Zoom & Pan
 * - Freehand Chalk/Rangoli annotation strokes with Undo & Clear
 * - Instant Sharing of the edited photo and SplitButton Save options
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhotoEditorDialog(
    title: String,
    settings: AppSettings,
    sourceBitmap: Bitmap? = null,
    sourceFilePath: String? = null,
    sourceUri: Uri? = null,
    defaultWatermark: Boolean = false,
    primarySaveLabel: String = "Save",
    onSaveEdited: (editedBitmap: Bitmap, appliedWatermark: Boolean) -> Unit,
    onSaveToGallery: ((editedBitmap: Bitmap) -> Unit)? = null,
    onSaveToExplore: ((editedBitmap: Bitmap) -> Unit)? = null,
    onShowMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    var workingSourceBitmap by remember(sourceBitmap, sourceFilePath, sourceUri) {
        mutableStateOf<Bitmap?>(sourceBitmap?.takeIf { !it.isRecycled })
    }
    var isLoadingSource by remember(sourceBitmap, sourceFilePath, sourceUri) {
        mutableStateOf(sourceBitmap == null || sourceBitmap.isRecycled)
    }
    var loadError by remember(sourceBitmap, sourceFilePath, sourceUri) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(sourceBitmap, sourceFilePath, sourceUri) {
        if (sourceBitmap != null && !sourceBitmap.isRecycled) {
            workingSourceBitmap = sourceBitmap
            isLoadingSource = false
            loadError = null
            return@LaunchedEffect
        }
        isLoadingSource = true
        loadError = null
        val decoded = withContext(Dispatchers.IO) {
            when {
                !sourceFilePath.isNullOrBlank() ->
                    ExploreUploadStore.decodeSampledBitmapFromFile(sourceFilePath, maxDimPx = 2048)
                sourceUri != null ->
                    Explore3dAreaStore.decodeOrientedBitmapFromUri(context, sourceUri)
                else -> null
            }
        }
        workingSourceBitmap = decoded
        isLoadingSource = false
        if (decoded == null) {
            loadError = "Could not load photo for editing"
        }
    }

    var spec by remember(defaultWatermark, settings.resolvedShareWatermark) {
        mutableStateOf(
            PhotoEditSpec(
                applyWatermark = defaultWatermark,
                watermarkText = settings.resolvedShareWatermark
            )
        )
    }
    var activeTool by remember { mutableStateOf(PhotoEditorTool.ADJUST) }
    var compareOriginal by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var saveMenuExpanded by remember { mutableStateOf(false) }

    // Draw tool state
    var selectedSwatchIdx by remember { mutableIntStateOf(0) }
    var selectedWidthFraction by remember { mutableFloatStateOf(0.012f) }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    val previewImageBitmap: ImageBitmap? = remember(workingSourceBitmap) {
        workingSourceBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }
    val filterThumbBitmap: ImageBitmap? = remember(workingSourceBitmap) {
        val src = workingSourceBitmap?.takeIf { !it.isRecycled } ?: return@remember null
        val maxDim = maxOf(src.width, src.height).coerceAtLeast(1)
        val scale = (140f / maxDim).coerceAtMost(1f)
        val w = (src.width * scale).roundToInt().coerceAtLeast(1)
        val h = (src.height * scale).roundToInt().coerceAtLeast(1)
        runCatching { Bitmap.createScaledBitmap(src, w, h, true).asImageBitmap() }.getOrNull()
    }

    val combinedMatrixValues = remember(spec, compareOriginal) {
        if (compareOriginal) PhotoEditorEngine.identityMatrix()
        else PhotoEditorEngine.buildCombinedColorMatrixValues(spec)
    }

    val animatedRotation by animateFloatAsState(
        targetValue = if (compareOriginal) 0f else spec.rotationDegrees.toFloat(),
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photo_editor_rotation"
    )
    val animatedFlipX by animateFloatAsState(
        targetValue = if (!compareOriginal && spec.flipHorizontal) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photo_editor_flip_x"
    )
    val animatedFlipY by animateFloatAsState(
        targetValue = if (!compareOriginal && spec.flipVertical) -1f else 1f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "photo_editor_flip_y"
    )
    val menuChevronRotation by animateFloatAsState(
        targetValue = if (saveMenuExpanded) 180f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "photo_editor_save_chevron"
    )

    fun renderAndRun(action: suspend (Bitmap) -> Unit) {
        val src = workingSourceBitmap?.takeIf { !it.isRecycled } ?: return
        if (isProcessing) return
        isProcessing = true
        scope.launch {
            val rendered = withContext(Dispatchers.Default) {
                runCatching {
                    PhotoEditorEngine.renderEditedBitmap(src, spec, maxOutputDim = 2048)
                }.getOrNull()
            }
            if (rendered == null) {
                isProcessing = false
                onShowMessage("Could not render edited photo")
                return@launch
            }
            try {
                action(rendered)
            } finally {
                isProcessing = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = !isProcessing, onBack = onDismiss)

        Surface(
            color = scheme.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxSize()
                .testTag("photo_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. Expressive Top Action Bar
                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { if (!isProcessing) onDismiss() },
                            enabled = !isProcessing,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_editor_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close photo editor",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Edit Photo",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (compareOriginal) "Viewing Original"
                                else title.ifBlank { "Kolam Photo" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (compareOriginal) scheme.primary else scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val hasEdits = spec.isModified(defaultWatermark = defaultWatermark)

                        FilledTonalIconButton(
                            onClick = { compareOriginal = !compareOriginal },
                            enabled = hasEdits && !isProcessing,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (compareOriginal) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                contentColor = if (compareOriginal) scheme.onPrimaryContainer else scheme.onSurface
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_editor_compare_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = "Compare original photo",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (hasEdits) {
                            FilledTonalIconButton(
                                onClick = {
                                    compareOriginal = false
                                    spec = PhotoEditSpec(
                                        applyWatermark = defaultWatermark,
                                        watermarkText = settings.resolvedShareWatermark
                                    )
                                },
                                enabled = !isProcessing,
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.surfaceContainerHigh,
                                    contentColor = scheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("photo_editor_reset_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset all photo edits",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Instant Share Edited Photo button
                        FilledTonalIconButton(
                            onClick = {
                                renderAndRun { rendered ->
                                    val ok = withContext(Dispatchers.IO) {
                                        PhotoShareHelper.shareBitmap(
                                            context = context,
                                            bitmap = rendered,
                                            title = title.ifBlank { "Kolam Photo" },
                                            applyWatermark = false,
                                            watermarkName = settings.resolvedShareWatermark
                                        )
                                    }
                                    rendered.recycle()
                                    if (!ok) {
                                        onShowMessage("Could not share edited photo")
                                    }
                                }
                            },
                            enabled = workingSourceBitmap != null && !isProcessing,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.secondaryContainer,
                                contentColor = scheme.onSecondaryContainer
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("photo_editor_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share edited photo",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // M3 Expressive SplitButtonLayout for Save + Export Menu
                        Box {
                            val splitColors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary
                            )
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.LeadingButton(
                                        onClick = {
                                            renderAndRun { rendered ->
                                                onSaveEdited(rendered, spec.applyWatermark)
                                            }
                                        },
                                        enabled = workingSourceBitmap != null && !isProcessing,
                                        colors = splitColors,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_editor_save_btn")
                                    ) {
                                        if (isProcessing) {
                                            CircularWavyProgressIndicator(
                                                color = scheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Save edited photo",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = primarySaveLabel,
                                                style = MaterialTheme.typography.labelLargeEmphasized,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TrailingButton(
                                        checked = saveMenuExpanded,
                                        onCheckedChange = { if (!isProcessing) saveMenuExpanded = it },
                                        enabled = workingSourceBitmap != null && !isProcessing,
                                        colors = splitColors,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("photo_editor_save_menu_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "More save and share options",
                                            modifier = Modifier
                                                .size(SplitButtonDefaults.TrailingIconSize)
                                                .graphicsLayer { rotationZ = menuChevronRotation }
                                        )
                                    }
                                }
                            )

                            DropdownMenuPopup(
                                expanded = saveMenuExpanded,
                                onDismissRequest = { saveMenuExpanded = false }
                            ) {
                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = 0, count = 1)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Share Edited Photo") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            saveMenuExpanded = false
                                            renderAndRun { rendered ->
                                                val ok = withContext(Dispatchers.IO) {
                                                    PhotoShareHelper.shareBitmap(
                                                        context = context,
                                                        bitmap = rendered,
                                                        title = title.ifBlank { "Kolam Photo" },
                                                        applyWatermark = false,
                                                        watermarkName = settings.resolvedShareWatermark
                                                    )
                                                }
                                                rendered.recycle()
                                                if (!ok) onShowMessage("Could not share edited photo")
                                            }
                                        },
                                        modifier = Modifier.testTag("photo_editor_menu_share")
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Save to Device Photos") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            saveMenuExpanded = false
                                            renderAndRun { rendered ->
                                                if (onSaveToGallery != null) {
                                                    onSaveToGallery(rendered)
                                                } else {
                                                    val uri = withContext(Dispatchers.IO) {
                                                        KolamRendererBitmap.saveBitmapToPhotos(
                                                            context,
                                                            rendered,
                                                            title.ifBlank { "Kolam_Photo" }
                                                        )
                                                    }
                                                    rendered.recycle()
                                                    onShowMessage(
                                                        if (uri != null) "Saved edited photo to Pictures/Kolam Studio"
                                                        else "Could not save photo to gallery"
                                                    )
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("photo_editor_menu_gallery")
                                    )

                                    if (onSaveToExplore != null) {
                                        DropdownMenuItem(
                                            text = { Text("Save Copy to Explore") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoLibrary,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                saveMenuExpanded = false
                                                renderAndRun { rendered ->
                                                    onSaveToExplore(rendered)
                                                }
                                            },
                                            modifier = Modifier.testTag("photo_editor_menu_explore")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Interactive Live Photo Preview Stage
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    val bmp = previewImageBitmap
                    when {
                        isLoadingSource -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LoadingIndicator(modifier = Modifier.size(44.dp))
                                Text(
                                    text = "Opening photo studio…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        bmp == null -> {
                            Text(
                                text = loadError ?: "Unable to preview this photo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.error
                            )
                        }
                        else -> {
                            val (orientedW, orientedH) = PhotoEditorEngine.computeOrientedDimensions(
                                srcW = bmp.width,
                                srcH = bmp.height,
                                rotationDegrees = if (compareOriginal) 0 else spec.rotationDegrees
                            )
                            val orientedRatio = (orientedW.toFloat() / orientedH.toFloat()).coerceIn(0.35f, 3.0f)
                            val frameRatio = if (compareOriginal) {
                                orientedRatio
                            } else {
                                (spec.cropAspect.ratio ?: orientedRatio).coerceIn(0.35f, 3.0f)
                            }

                            val containerRatio = (maxWidth.value / maxHeight.value.coerceAtLeast(1f))
                            val frameModifier = if (frameRatio > containerRatio) {
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(frameRatio)
                            } else {
                                Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(frameRatio)
                            }

                            val activeZoom = if (compareOriginal) 1f else spec.cropZoom
                            val activePanX = if (compareOriginal) 0f else spec.cropPanX
                            val activePanY = if (compareOriginal) 0f else spec.cropPanY

                            Surface(
                                color = scheme.scrim,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    width = if (activeTool == PhotoEditorTool.CROP) 2.dp else 1.dp,
                                    color = if (activeTool == PhotoEditorTool.CROP) scheme.primary
                                    else scheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = frameModifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .pointerInput(activeTool, compareOriginal) {
                                        if (activeTool != PhotoEditorTool.DRAW && !compareOriginal) {
                                            detectTransformGestures { _, pan, zoom, _ ->
                                                val nextZoom = (spec.cropZoom * zoom).coerceIn(1f, 3f)
                                                val wPx = size.width.toFloat().coerceAtLeast(1f)
                                                val hPx = size.height.toFloat().coerceAtLeast(1f)
                                                val nextPanX = (spec.cropPanX + (pan.x / wPx) * 2f).coerceIn(-1f, 1f)
                                                val nextPanY = (spec.cropPanY + (pan.y / hPx) * 2f).coerceIn(-1f, 1f)
                                                spec = spec.copy(
                                                    cropZoom = nextZoom,
                                                    cropPanX = if (nextZoom <= 1.02f && spec.cropAspect == PhotoCropAspect.ORIGINAL) 0f else nextPanX,
                                                    cropPanY = if (nextZoom <= 1.02f && spec.cropAspect == PhotoCropAspect.ORIGINAL) 0f else nextPanY
                                                )
                                            }
                                        }
                                    }
                                    .pointerInput(activeTool, selectedSwatchIdx, selectedWidthFraction, compareOriginal) {
                                        if (activeTool == PhotoEditorTool.DRAW && !compareOriginal) {
                                            detectDragGestures(
                                                onDragStart = { startOffset ->
                                                    activeStrokePoints.clear()
                                                    val nx = (startOffset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (startOffset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    activeStrokePoints.add(nx to ny)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val ny = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    activeStrokePoints.add(nx to ny)
                                                },
                                                onDragEnd = {
                                                    if (activeStrokePoints.isNotEmpty()) {
                                                        val colorArgb = EditorChalkSwatches[selectedSwatchIdx].second.toArgb()
                                                        val finished = PhotoDoodleStroke(
                                                            points = activeStrokePoints.toList(),
                                                            colorArgb = colorArgb,
                                                            widthFraction = selectedWidthFraction
                                                        )
                                                        spec = spec.copy(doodleStrokes = spec.doodleStrokes + finished)
                                                        activeStrokePoints.clear()
                                                    }
                                                },
                                                onDragCancel = {
                                                    activeStrokePoints.clear()
                                                }
                                            )
                                        }
                                    }
                                    .testTag("photo_editor_preview_stage")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    // Match aspect ratio swap during 90°/270° preview rotation
                                    val isQuarterTurn = !compareOriginal && (spec.rotationDegrees == 90 || spec.rotationDegrees == 270)
                                    val quarterTurnFitScale = if (isQuarterTurn) {
                                        val srcAspect = (bmp.width.toFloat() / bmp.height.toFloat()).coerceAtLeast(0.25f)
                                        maxOf(srcAspect, 1f / srcAspect)
                                    } else {
                                        1f
                                    }

                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Editable photo preview",
                                        contentScale = ContentScale.Crop,
                                        colorFilter = ColorFilter.colorMatrix(ColorMatrix(combinedMatrixValues)),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val totalScale = activeZoom * quarterTurnFitScale
                                                scaleX = totalScale * animatedFlipX
                                                scaleY = totalScale * animatedFlipY
                                                rotationZ = animatedRotation
                                                val maxShiftX = size.width * ((activeZoom - 1f).coerceAtLeast(0f) * 0.5f)
                                                val maxShiftY = size.height * ((activeZoom - 1f).coerceAtLeast(0f) * 0.5f)
                                                translationX = activePanX * maxShiftX
                                                translationY = activePanY * maxShiftY
                                            }
                                    )

                                    // Live Doodle / Chalk Annotation Overlay
                                    if (!compareOriginal && (spec.doodleStrokes.isNotEmpty() || activeStrokePoints.isNotEmpty())) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val minSide = min(size.width, size.height).coerceAtLeast(1f)
                                            fun drawDoodle(points: List<Pair<Float, Float>>, color: Color, widthFrac: Float) {
                                                if (points.isEmpty()) return
                                                val strokePx = (widthFrac * minSide).coerceAtLeast(3f)
                                                if (points.size == 1) {
                                                    val (nx, ny) = points.first()
                                                    drawCircle(
                                                        color = color,
                                                        radius = strokePx / 2f,
                                                        center = Offset(nx * size.width, ny * size.height)
                                                    )
                                                } else {
                                                    val p = Path()
                                                    p.moveTo(points.first().first * size.width, points.first().second * size.height)
                                                    for (i in 1 until points.size) {
                                                        val prev = points[i - 1]
                                                        val curr = points[i]
                                                        p.quadraticTo(
                                                            prev.first * size.width,
                                                            prev.second * size.height,
                                                            ((prev.first + curr.first) * 0.5f) * size.width,
                                                            ((prev.second + curr.second) * 0.5f) * size.height
                                                        )
                                                    }
                                                    p.lineTo(points.last().first * size.width, points.last().second * size.height)
                                                    drawPath(
                                                        path = p,
                                                        color = color,
                                                        style = Stroke(
                                                            width = strokePx,
                                                            cap = StrokeCap.Round,
                                                            join = StrokeJoin.Round
                                                        )
                                                    )
                                                }
                                            }

                                            spec.doodleStrokes.forEach { stroke ->
                                                drawDoodle(stroke.points, Color(stroke.colorArgb), stroke.widthFraction)
                                            }
                                            if (activeStrokePoints.isNotEmpty()) {
                                                drawDoodle(
                                                    activeStrokePoints,
                                                    EditorChalkSwatches[selectedSwatchIdx].second,
                                                    selectedWidthFraction
                                                )
                                            }
                                        }
                                    }

                                    // Rule-of-thirds crop guide overlay when in Crop tool
                                    if (activeTool == PhotoEditorTool.CROP && !compareOriginal) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val guideColor = Color.White.copy(alpha = 0.55f)
                                            val stroke = 1.dp.toPx()
                                            for (i in 1..2) {
                                                val x = size.width * (i / 3f)
                                                val y = size.height * (i / 3f)
                                                drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), stroke)
                                                drawLine(guideColor, Offset(0f, y), Offset(size.width, y), stroke)
                                            }
                                        }
                                    }

                                    // Live Watermark Badge Preview
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = !compareOriginal && spec.applyWatermark,
                                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                    ) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.52f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(
                                                text = PhotoShareHelper.resolveWatermarkLabel(spec.watermarkText),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Expressive Bottom Control Panel
                Surface(
                    color = scheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Tool content pane
                        AnimatedContent(
                            targetState = activeTool,
                            transitionSpec = {
                                fadeIn(animationSpec = motionScheme.fastEffectsSpec()) togetherWith
                                    fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                            },
                            label = "photo_editor_tool_content"
                        ) { tool ->
                            when (tool) {
                                PhotoEditorTool.ADJUST -> {
                                    PhotoEditorAdjustPanel(
                                        spec = spec,
                                        watermarkLabel = PhotoShareHelper.resolveWatermarkLabel(spec.watermarkText),
                                        onUpdate = { spec = it }
                                    )
                                }
                                PhotoEditorTool.FILTERS -> {
                                    PhotoEditorFiltersPanel(
                                        thumbnail = filterThumbBitmap,
                                        selectedPreset = spec.filterPreset,
                                        onSelectPreset = { preset ->
                                            spec = spec.copy(filterPreset = preset)
                                        }
                                    )
                                }
                                PhotoEditorTool.CROP -> {
                                    PhotoEditorCropPanel(
                                        spec = spec,
                                        onUpdate = { spec = it }
                                    )
                                }
                                PhotoEditorTool.DRAW -> {
                                    PhotoEditorDrawPanel(
                                        selectedSwatchIdx = selectedSwatchIdx,
                                        selectedWidthFraction = selectedWidthFraction,
                                        strokeCount = spec.doodleStrokes.size,
                                        onSelectSwatch = { selectedSwatchIdx = it },
                                        onSelectWidth = { selectedWidthFraction = it },
                                        onUndo = {
                                            if (spec.doodleStrokes.isNotEmpty()) {
                                                spec = spec.copy(doodleStrokes = spec.doodleStrokes.dropLast(1))
                                            }
                                        },
                                        onClear = {
                                            spec = spec.copy(doodleStrokes = emptyList())
                                        }
                                    )
                                }
                            }
                        }

                        // Connected Expressive ButtonGroup Mode Switcher
                        val tools = PhotoEditorTool.entries
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(
                                androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photo_editor_mode_group")
                        ) {
                            tools.forEachIndexed { idx, tool ->
                                val selected = activeTool == tool
                                val shapes = when (idx) {
                                    0 -> androidx.compose.material3.ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    tools.lastIndex -> androidx.compose.material3.ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> androidx.compose.material3.ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                val icon = when (tool) {
                                    PhotoEditorTool.ADJUST -> Icons.Rounded.Tune
                                    PhotoEditorTool.FILTERS -> Icons.Rounded.AutoFixHigh
                                    PhotoEditorTool.CROP -> Icons.Rounded.Crop
                                    PhotoEditorTool.DRAW -> Icons.Rounded.Brush
                                }
                                ToggleButton(
                                    checked = selected,
                                    onCheckedChange = {
                                        compareOriginal = false
                                        activeTool = tool
                                    },
                                    shapes = shapes,
                                    colors = ToggleButtonDefaults.toggleButtonColors(
                                        containerColor = scheme.surfaceContainerHigh,
                                        contentColor = scheme.onSurfaceVariant,
                                        checkedContainerColor = scheme.primaryContainer,
                                        checkedContentColor = scheme.onPrimaryContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("photo_editor_tab_${tool.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tool.label,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tool.label,
                                        style = if (selected) MaterialTheme.typography.labelMediumEmphasized
                                        else MaterialTheme.typography.labelMedium,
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

@Composable
private fun PhotoEditorAdjustPanel(
    spec: PhotoEditSpec,
    watermarkLabel: String,
    onUpdate: (PhotoEditSpec) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 210.dp)
            .verticalScroll(rememberScrollState())
    ) {
        EditorSliderRow(
            label = "Brightness",
            value = spec.brightness,
            valueRange = -0.4f..0.4f,
            displayText = "${(spec.brightness * 100f).roundToInt()}",
            onValueChange = { onUpdate(spec.copy(brightness = it)) },
            onReset = { onUpdate(spec.copy(brightness = 0f)) },
            testTag = "photo_editor_slider_brightness"
        )
        EditorSliderRow(
            label = "Contrast",
            value = spec.contrast,
            valueRange = 0.6f..1.6f,
            displayText = "${((spec.contrast - 1f) * 100f).roundToInt()}",
            onValueChange = { onUpdate(spec.copy(contrast = it)) },
            onReset = { onUpdate(spec.copy(contrast = 1f)) },
            testTag = "photo_editor_slider_contrast"
        )
        EditorSliderRow(
            label = "Saturation",
            value = spec.saturation,
            valueRange = 0f..1.8f,
            displayText = "${((spec.saturation - 1f) * 100f).roundToInt()}",
            onValueChange = { onUpdate(spec.copy(saturation = it)) },
            onReset = { onUpdate(spec.copy(saturation = 1f)) },
            testTag = "photo_editor_slider_saturation"
        )
        EditorSliderRow(
            label = "Warmth",
            value = spec.warmth,
            valueRange = -0.35f..0.35f,
            displayText = "${(spec.warmth * 100f).roundToInt()}",
            onValueChange = { onUpdate(spec.copy(warmth = it)) },
            onReset = { onUpdate(spec.copy(warmth = 0f)) },
            testTag = "photo_editor_slider_warmth"
        )

        Surface(
            color = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Watermark Badge",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                    Text(
                        text = watermarkLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = spec.applyWatermark,
                    onCheckedChange = { onUpdate(spec.copy(applyWatermark = it)) },
                    modifier = Modifier.testTag("photo_editor_watermark_switch")
                )
            }
        }
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    displayText: String,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurface,
            modifier = Modifier
                .width(74.dp)
                .clickable(onClick = onReset)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag)
        )
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhotoEditorFiltersPanel(
    thumbnail: ImageBitmap?,
    selectedPreset: PhotoFilterPreset,
    onSelectPreset: (PhotoFilterPreset) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_editor_filters_row")
    ) {
        items(PhotoFilterPreset.entries, key = { it.name }) { preset ->
            val selected = preset == selectedPreset
            val matrix = remember(preset) { ColorMatrix(PhotoEditorEngine.presetMatrixValues(preset)) }
            Surface(
                color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .width(86.dp)
                    .m3SpringPress()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectPreset(preset) }
                    .testTag("photo_editor_filter_${preset.name.lowercase()}")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surfaceContainerLowest)
                    ) {
                        if (thumbnail != null) {
                            Image(
                                bitmap = thumbnail,
                                contentDescription = "${preset.label} filter preview",
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(matrix),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Text(
                        text = preset.label,
                        style = if (selected) MaterialTheme.typography.labelSmallEmphasized
                        else MaterialTheme.typography.labelSmall,
                        color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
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
private fun PhotoEditorCropPanel(
    spec: PhotoEditSpec,
    onUpdate: (PhotoEditSpec) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Transform buttons: Rotate L / Rotate R / Flip H / Flip V / Reset Crop
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalIconButton(
                onClick = {
                    onUpdate(
                        spec.copy(
                            rotationDegrees = PhotoEditorEngine.normalizeRotation(spec.rotationDegrees - 90)
                        )
                    )
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_rotate_left")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                    contentDescription = "Rotate photo left 90 degrees"
                )
            }

            FilledTonalIconButton(
                onClick = {
                    onUpdate(
                        spec.copy(
                            rotationDegrees = PhotoEditorEngine.normalizeRotation(spec.rotationDegrees + 90)
                        )
                    )
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_rotate_right")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = "Rotate photo right 90 degrees"
                )
            }

            FilledTonalIconButton(
                onClick = { onUpdate(spec.copy(flipHorizontal = !spec.flipHorizontal)) },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (spec.flipHorizontal) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    contentColor = if (spec.flipHorizontal) scheme.onPrimaryContainer else scheme.onSurface
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_flip_h")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = "Flip photo horizontally"
                )
            }

            FilledTonalIconButton(
                onClick = { onUpdate(spec.copy(flipVertical = !spec.flipVertical)) },
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = if (spec.flipVertical) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    contentColor = if (spec.flipVertical) scheme.onPrimaryContainer else scheme.onSurface
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_flip_v")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flip,
                    contentDescription = "Flip photo vertically",
                    modifier = Modifier.graphicsLayer { rotationZ = 90f }
                )
            }

            Spacer(Modifier.weight(1f))

            FilledTonalButton(
                onClick = {
                    onUpdate(
                        spec.copy(
                            rotationDegrees = 0,
                            flipHorizontal = false,
                            flipVertical = false,
                            cropAspect = PhotoCropAspect.ORIGINAL,
                            cropZoom = 1f,
                            cropPanX = 0f,
                            cropPanY = 0f
                        )
                    )
                },
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("photo_editor_reset_crop")
            ) {
                Text("Reset Crop", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Aspect Ratio Connected ButtonGroup
        val aspects = PhotoCropAspect.entries
        Row(
            horizontalArrangement = Arrangement.spacedBy(
                androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            aspects.forEachIndexed { idx, aspect ->
                val selected = spec.cropAspect == aspect
                val shapes = when (idx) {
                    0 -> androidx.compose.material3.ButtonGroupDefaults.connectedLeadingButtonShapes()
                    aspects.lastIndex -> androidx.compose.material3.ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> androidx.compose.material3.ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                ToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        onUpdate(spec.copy(cropAspect = aspect, cropPanX = 0f, cropPanY = 0f))
                    },
                    shapes = shapes,
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                        checkedContainerColor = scheme.secondaryContainer,
                        checkedContentColor = scheme.onSecondaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("photo_editor_aspect_${aspect.name.lowercase()}")
                ) {
                    Text(
                        text = aspect.label,
                        style = if (selected) MaterialTheme.typography.labelSmallEmphasized
                        else MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Zoom slider (also supports direct pinch & drag on the photo)
        EditorSliderRow(
            label = "Zoom",
            value = spec.cropZoom,
            valueRange = 1f..3f,
            displayText = String.format("%.1fx", spec.cropZoom),
            onValueChange = { next ->
                onUpdate(
                    spec.copy(
                        cropZoom = next,
                        cropPanX = if (next <= 1.02f && spec.cropAspect == PhotoCropAspect.ORIGINAL) 0f else spec.cropPanX,
                        cropPanY = if (next <= 1.02f && spec.cropAspect == PhotoCropAspect.ORIGINAL) 0f else spec.cropPanY
                    )
                )
            },
            onReset = { onUpdate(spec.copy(cropZoom = 1f, cropPanX = 0f, cropPanY = 0f)) },
            testTag = "photo_editor_slider_zoom"
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhotoEditorDrawPanel(
    selectedSwatchIdx: Int,
    selectedWidthFraction: Float,
    strokeCount: Int,
    onSelectSwatch: (Int) -> Unit,
    onSelectWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            EditorChalkSwatches.forEachIndexed { idx, (label, swatchColor) ->
                val selected = idx == selectedSwatchIdx
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectSwatch(idx) }
                        .testTag("photo_editor_swatch_$idx")
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 34.dp else 28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 3.dp else 1.5.dp,
                                color = if (selected) scheme.primary else scheme.outlineVariant,
                                shape = CircleShape
                            )
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "$label selected",
                                tint = if (idx == 0 || idx == 1) Color.Black else Color.White,
                                modifier = Modifier
                                    .size(16.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val widths = listOf("Fine" to 0.007f, "Medium" to 0.013f, "Bold" to 0.024f)
            Row(
                horizontalArrangement = Arrangement.spacedBy(
                    androidx.compose.material3.ButtonGroupDefaults.ConnectedSpaceBetween
                ),
                modifier = Modifier.weight(1f)
            ) {
                widths.forEachIndexed { idx, (label, frac) ->
                    val selected = kotlin.math.abs(selectedWidthFraction - frac) < 0.002f
                    val shapes = when (idx) {
                        0 -> androidx.compose.material3.ButtonGroupDefaults.connectedLeadingButtonShapes()
                        widths.lastIndex -> androidx.compose.material3.ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> androidx.compose.material3.ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { onSelectWidth(frac) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.toggleButtonColors(
                            containerColor = scheme.surfaceContainerHigh,
                            contentColor = scheme.onSurfaceVariant,
                            checkedContainerColor = scheme.secondaryContainer,
                            checkedContentColor = scheme.onSecondaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_editor_brush_${label.lowercase()}")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }

            FilledTonalIconButton(
                onClick = onUndo,
                enabled = strokeCount > 0,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_draw_undo")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo last drawing stroke"
                )
            }

            FilledTonalIconButton(
                onClick = onClear,
                enabled = strokeCount > 0,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.errorContainer,
                    contentColor = scheme.onErrorContainer
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("photo_editor_draw_clear")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear all drawing strokes"
                )
            }
        }
    }
}
