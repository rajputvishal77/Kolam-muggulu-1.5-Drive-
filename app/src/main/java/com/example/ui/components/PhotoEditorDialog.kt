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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppSettings
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreUploadStore
import com.example.data.PhotoCropRect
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
import kotlin.math.abs
import kotlin.math.hypot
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

private enum class CropDragHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    TOP,
    BOTTOM,
    LEFT,
    RIGHT,
    MOVE
}

/**
 * Full-screen Material 3 Expressive Photo Editor for taken, imported, and AR-captured Kolam photos.
 *
 * Supports live non-destructive preview of:
 * - Brightness, Contrast, Saturation, Warmth, and Brand Watermark toggle
 * - Kolam-tuned color filter presets with live thumbnail strip
 * - 90° Rotation, Horizontal/Vertical Flip, and interactive freeform corner/edge drag cropping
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
    var watermarkOverridden by remember(defaultWatermark) { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(PhotoEditorTool.ADJUST) }
    var compareOriginal by remember { mutableStateOf(false) }
    var isProcessing by remember { mutableStateOf(false) }
    var saveMenuExpanded by remember { mutableStateOf(false) }

    // Draw tool state
    var selectedSwatchIdx by remember { mutableIntStateOf(0) }
    var selectedWidthFraction by remember { mutableFloatStateOf(0.012f) }
    val activeStrokePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    // Lightweight preview bitmap capped to 1440px for instant orientation updates
    val previewBaseBitmap: Bitmap? = remember(workingSourceBitmap) {
        val src = workingSourceBitmap?.takeIf { !it.isRecycled } ?: return@remember null
        val maxDim = maxOf(src.width, src.height).coerceAtLeast(1)
        if (maxDim <= 1440) {
            src
        } else {
            val scale = 1440f / maxDim
            val w = (src.width * scale).roundToInt().coerceAtLeast(1)
            val h = (src.height * scale).roundToInt().coerceAtLeast(1)
            runCatching { Bitmap.createScaledBitmap(src, w, h, true) }.getOrDefault(src)
        }
    }
    val originalPreviewImageBitmap: ImageBitmap? = remember(previewBaseBitmap) {
        previewBaseBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }
    val orientedPreviewImageBitmap: ImageBitmap? = remember(
        previewBaseBitmap,
        spec.rotationDegrees,
        spec.flipHorizontal,
        spec.flipVertical
    ) {
        val base = previewBaseBitmap?.takeIf { !it.isRecycled } ?: return@remember null
        runCatching {
            PhotoEditorEngine.createOrientedBitmap(
                source = base,
                rotationDegrees = spec.rotationDegrees,
                flipHorizontal = spec.flipHorizontal,
                flipVertical = spec.flipVertical
            ).asImageBitmap()
        }.getOrNull()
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

    val fullOrientedDimensions = remember(workingSourceBitmap, spec.rotationDegrees) {
        val src = workingSourceBitmap?.takeIf { !it.isRecycled }
        if (src == null) 1 to 1
        else PhotoEditorEngine.computeOrientedDimensions(src.width, src.height, spec.rotationDegrees)
    }
    val fullCropPixelRect = remember(fullOrientedDimensions, spec.cropRect) {
        PhotoEditorEngine.computeCropRect(
            orientedW = fullOrientedDimensions.first,
            orientedH = fullOrientedDimensions.second,
            cropRect = spec.cropRect
        )
    }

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
                                    val shouldStampOnShare = !spec.applyWatermark && !watermarkOverridden && settings.watermarkEnabled
                                    val ok = withContext(Dispatchers.IO) {
                                        PhotoShareHelper.shareBitmap(
                                            context = context,
                                            bitmap = rendered,
                                            title = title.ifBlank { "Kolam Photo" },
                                            applyWatermark = shouldStampOnShare,
                                            watermarkName = spec.watermarkText.ifBlank { settings.resolvedShareWatermark }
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
                                                val shouldStampOnShare = !spec.applyWatermark && !watermarkOverridden && settings.watermarkEnabled
                                                val ok = withContext(Dispatchers.IO) {
                                                    PhotoShareHelper.shareBitmap(
                                                        context = context,
                                                        bitmap = rendered,
                                                        title = title.ifBlank { "Kolam Photo" },
                                                        applyWatermark = shouldStampOnShare,
                                                        watermarkName = spec.watermarkText.ifBlank { settings.resolvedShareWatermark }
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
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    val originalBmp = originalPreviewImageBitmap
                    val orientedBmp = orientedPreviewImageBitmap
                    val activeBmp = if (compareOriginal) originalBmp else orientedBmp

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
                        activeBmp == null -> {
                            Text(
                                text = loadError ?: "Unable to preview this photo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.error
                            )
                        }
                        activeTool == PhotoEditorTool.CROP && !compareOriginal -> {
                            FreeformCropStage(
                                imageBitmap = activeBmp,
                                colorMatrixValues = combinedMatrixValues,
                                cropRect = spec.cropRect,
                                doodleStrokes = spec.doodleStrokes,
                                outputCropWidthPx = fullCropPixelRect.width,
                                outputCropHeightPx = fullCropPixelRect.height,
                                onCropRectChange = { updatedRect ->
                                    spec = spec.copy(cropRect = updatedRect)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("photo_editor_crop_stage")
                            )
                        }
                        else -> {
                            val previewCrop = if (compareOriginal) {
                                com.example.data.CropRectSpec(0, 0, activeBmp.width, activeBmp.height)
                            } else {
                                PhotoEditorEngine.computeCropRect(
                                    orientedW = activeBmp.width,
                                    orientedH = activeBmp.height,
                                    cropRect = spec.cropRect
                                )
                            }
                            val frameRatio = (previewCrop.width.toFloat() / previewCrop.height.toFloat())
                                .coerceIn(0.25f, 4.0f)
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

                            Surface(
                                color = scheme.scrim,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = scheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = frameModifier
                                    .clip(RoundedCornerShape(20.dp))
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
                                    // Pixel-exact cropped preview with live ColorMatrix adjustments
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val dstW = size.width.roundToInt().coerceAtLeast(1)
                                        val dstH = size.height.roundToInt().coerceAtLeast(1)
                                        drawImage(
                                            image = activeBmp,
                                            srcOffset = IntOffset(previewCrop.left, previewCrop.top),
                                            srcSize = IntSize(previewCrop.width, previewCrop.height),
                                            dstOffset = IntOffset.Zero,
                                            dstSize = IntSize(dstW, dstH),
                                            colorFilter = ColorFilter.colorMatrix(ColorMatrix(combinedMatrixValues))
                                        )

                                        if (!compareOriginal && (spec.doodleStrokes.isNotEmpty() || activeStrokePoints.isNotEmpty())) {
                                            spec.doodleStrokes.forEach { stroke ->
                                                drawEditorDoodleStroke(
                                                    points = stroke.points,
                                                    color = Color(stroke.colorArgb),
                                                    widthFrac = stroke.widthFraction,
                                                    rectLeft = 0f,
                                                    rectTop = 0f,
                                                    rectWidth = size.width,
                                                    rectHeight = size.height
                                                )
                                            }
                                            if (activeStrokePoints.isNotEmpty()) {
                                                drawEditorDoodleStroke(
                                                    points = activeStrokePoints,
                                                    color = EditorChalkSwatches[selectedSwatchIdx].second,
                                                    widthFrac = selectedWidthFraction,
                                                    rectLeft = 0f,
                                                    rectTop = 0f,
                                                    rectWidth = size.width,
                                                    rectHeight = size.height
                                                )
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
                                        onUpdate = { next ->
                                            if (next.applyWatermark != spec.applyWatermark) {
                                                watermarkOverridden = true
                                            }
                                            spec = next
                                        }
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
                                        croppedWidthPx = fullCropPixelRect.width,
                                        croppedHeightPx = fullCropPixelRect.height,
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
private fun FreeformCropStage(
    imageBitmap: ImageBitmap,
    colorMatrixValues: FloatArray,
    cropRect: PhotoCropRect,
    doodleStrokes: List<PhotoDoodleStroke>,
    outputCropWidthPx: Int,
    outputCropHeightPx: Int,
    onCropRectChange: (PhotoCropRect) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val handleMarginPx = with(density) { 20.dp.toPx() }
        val availW = (stageW - handleMarginPx * 2f).coerceAtLeast(1f)
        val availH = (stageH - handleMarginPx * 2f).coerceAtLeast(1f)

        val imgAspect = (imageBitmap.width.toFloat() / imageBitmap.height.toFloat()).coerceIn(0.1f, 10f)
        val availAspect = availW / availH
        val imgW: Float
        val imgH: Float
        if (imgAspect > availAspect) {
            imgW = availW
            imgH = (availW / imgAspect).coerceAtMost(availH)
        } else {
            imgH = availH
            imgW = (availH * imgAspect).coerceAtMost(availW)
        }
        val imgLeft = (stageW - imgW) * 0.5f
        val imgTop = (stageH - imgH) * 0.5f

        val latestCrop by rememberUpdatedState(cropRect)
        val latestOnChange by rememberUpdatedState(onCropRectChange)
        val latestImgLeft by rememberUpdatedState(imgLeft)
        val latestImgTop by rememberUpdatedState(imgTop)
        val latestImgW by rememberUpdatedState(imgW)
        val latestImgH by rememberUpdatedState(imgH)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var activeHandle: CropDragHandle? = null
                    val cornerRadiusPx = 34.dp.toPx()
                    val edgeRadiusPx = 30.dp.toPx()

                    detectDragGestures(
                        onDragStart = { start ->
                            val r = latestCrop
                            val cl = latestImgLeft + r.left * latestImgW
                            val ct = latestImgTop + r.top * latestImgH
                            val cr = latestImgLeft + r.right * latestImgW
                            val cb = latestImgTop + r.bottom * latestImgH

                            val corners = listOf(
                                CropDragHandle.TOP_LEFT to hypot(start.x - cl, start.y - ct),
                                CropDragHandle.TOP_RIGHT to hypot(start.x - cr, start.y - ct),
                                CropDragHandle.BOTTOM_LEFT to hypot(start.x - cl, start.y - cb),
                                CropDragHandle.BOTTOM_RIGHT to hypot(start.x - cr, start.y - cb)
                            )
                            val nearestCorner = corners.minByOrNull { it.second }
                            activeHandle = when {
                                nearestCorner != null && nearestCorner.second <= cornerRadiusPx -> {
                                    nearestCorner.first
                                }
                                else -> {
                                    val edgeCandidates = mutableListOf<Pair<CropDragHandle, Float>>()
                                    if (start.x in (cl - edgeRadiusPx)..(cr + edgeRadiusPx)) {
                                        val dTop = abs(start.y - ct)
                                        if (dTop <= edgeRadiusPx) edgeCandidates.add(CropDragHandle.TOP to dTop)
                                        val dBottom = abs(start.y - cb)
                                        if (dBottom <= edgeRadiusPx) edgeCandidates.add(CropDragHandle.BOTTOM to dBottom)
                                    }
                                    if (start.y in (ct - edgeRadiusPx)..(cb + edgeRadiusPx)) {
                                        val dLeft = abs(start.x - cl)
                                        if (dLeft <= edgeRadiusPx) edgeCandidates.add(CropDragHandle.LEFT to dLeft)
                                        val dRight = abs(start.x - cr)
                                        if (dRight <= edgeRadiusPx) edgeCandidates.add(CropDragHandle.RIGHT to dRight)
                                    }
                                    val nearestEdge = edgeCandidates.minByOrNull { it.second }
                                    when {
                                        nearestEdge != null -> nearestEdge.first
                                        start.x in cl..cr && start.y in ct..cb -> CropDragHandle.MOVE
                                        else -> null
                                    }
                                }
                            }
                            isDragging = activeHandle != null
                        },
                        onDrag = { change, dragAmount ->
                            val handle = activeHandle ?: return@detectDragGestures
                            change.consume()
                            val dx = dragAmount.x / latestImgW.coerceAtLeast(1f)
                            val dy = dragAmount.y / latestImgH.coerceAtLeast(1f)
                            val r = latestCrop
                            val minSize = PhotoCropRect.MIN_CROP_SIZE
                            val next = when (handle) {
                                CropDragHandle.TOP_LEFT -> r.copy(
                                    left = (r.left + dx).coerceIn(0f, r.right - minSize),
                                    top = (r.top + dy).coerceIn(0f, r.bottom - minSize)
                                )
                                CropDragHandle.TOP_RIGHT -> r.copy(
                                    right = (r.right + dx).coerceIn(r.left + minSize, 1f),
                                    top = (r.top + dy).coerceIn(0f, r.bottom - minSize)
                                )
                                CropDragHandle.BOTTOM_LEFT -> r.copy(
                                    left = (r.left + dx).coerceIn(0f, r.right - minSize),
                                    bottom = (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                                )
                                CropDragHandle.BOTTOM_RIGHT -> r.copy(
                                    right = (r.right + dx).coerceIn(r.left + minSize, 1f),
                                    bottom = (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                                )
                                CropDragHandle.TOP -> r.copy(
                                    top = (r.top + dy).coerceIn(0f, r.bottom - minSize)
                                )
                                CropDragHandle.BOTTOM -> r.copy(
                                    bottom = (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                                )
                                CropDragHandle.LEFT -> r.copy(
                                    left = (r.left + dx).coerceIn(0f, r.right - minSize)
                                )
                                CropDragHandle.RIGHT -> r.copy(
                                    right = (r.right + dx).coerceIn(r.left + minSize, 1f)
                                )
                                CropDragHandle.MOVE -> {
                                    val w = (r.right - r.left).coerceAtLeast(minSize)
                                    val h = (r.bottom - r.top).coerceAtLeast(minSize)
                                    val nl = (r.left + dx).coerceIn(0f, (1f - w).coerceAtLeast(0f))
                                    val nt = (r.top + dy).coerceIn(0f, (1f - h).coerceAtLeast(0f))
                                    PhotoCropRect(nl, nt, nl + w, nt + h)
                                }
                            }
                            latestOnChange(next.sanitized())
                        },
                        onDragEnd = {
                            activeHandle = null
                            isDragging = false
                        },
                        onDragCancel = {
                            activeHandle = null
                            isDragging = false
                        }
                    )
                }
        ) {
            // 1. Draw full oriented photo fitted inside stage margins
            drawImage(
                image = imageBitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(imageBitmap.width, imageBitmap.height),
                dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                dstSize = IntSize(imgW.roundToInt().coerceAtLeast(1), imgH.roundToInt().coerceAtLeast(1)),
                colorFilter = ColorFilter.colorMatrix(ColorMatrix(colorMatrixValues))
            )

            val cl = imgLeft + cropRect.left * imgW
            val ct = imgTop + cropRect.top * imgH
            val cr = imgLeft + cropRect.right * imgW
            val cb = imgTop + cropRect.bottom * imgH
            val cw = (cr - cl).coerceAtLeast(1f)
            val ch = (cb - ct).coerceAtLeast(1f)
            val imgRight = imgLeft + imgW
            val imgBottom = imgTop + imgH

            // 2. Keep any existing doodle strokes aligned inside the active crop region
            if (doodleStrokes.isNotEmpty()) {
                doodleStrokes.forEach { stroke ->
                    drawEditorDoodleStroke(
                        points = stroke.points,
                        color = Color(stroke.colorArgb),
                        widthFrac = stroke.widthFraction,
                        rectLeft = cl,
                        rectTop = ct,
                        rectWidth = cw,
                        rectHeight = ch
                    )
                }
            }

            // 3. Dimmed outer scrim covering cropped-out regions
            val scrimColor = Color.Black.copy(alpha = if (isDragging) 0.68f else 0.56f)
            if (ct > imgTop) {
                drawRect(scrimColor, Offset(imgLeft, imgTop), Size(imgW, ct - imgTop))
            }
            if (cb < imgBottom) {
                drawRect(scrimColor, Offset(imgLeft, cb), Size(imgW, imgBottom - cb))
            }
            if (cl > imgLeft) {
                drawRect(scrimColor, Offset(imgLeft, ct), Size(cl - imgLeft, ch))
            }
            if (cr < imgRight) {
                drawRect(scrimColor, Offset(cr, ct), Size(imgRight - cr, ch))
            }

            // 4. Rule-of-thirds grid lines inside the crop box
            val gridColor = Color.White.copy(alpha = if (isDragging) 0.62f else 0.30f)
            val gridStroke = 1.dp.toPx()
            for (i in 1..2) {
                val gx = cl + cw * (i / 3f)
                val gy = ct + ch * (i / 3f)
                drawLine(gridColor, Offset(gx, ct), Offset(gx, cb), gridStroke)
                drawLine(gridColor, Offset(cl, gy), Offset(cr, gy), gridStroke)
            }

            // 5. Crisp white crop frame border
            drawRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(cl, ct),
                size = Size(cw, ch),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 6. Bold white L-shaped corner handles + center edge bars (with subtle shadow for bright photos)
            val arm = min(22.dp.toPx(), min(cw, ch) * 0.32f)
            val hEdgeHalf = min(14.dp.toPx(), cw * 0.18f)
            val vEdgeHalf = min(14.dp.toPx(), ch * 0.18f)
            val midX = (cl + cr) * 0.5f
            val midY = (ct + cb) * 0.5f
            val handleStroke = 3.5.dp.toPx()
            val shadowStroke = 5.5.dp.toPx()

            fun drawHandleSegment(start: Offset, end: Offset) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.40f),
                    start = start,
                    end = end,
                    strokeWidth = shadowStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = start,
                    end = end,
                    strokeWidth = handleStroke,
                    cap = StrokeCap.Round
                )
            }

            // Top-left corner
            drawHandleSegment(Offset(cl, ct), Offset(cl + arm, ct))
            drawHandleSegment(Offset(cl, ct), Offset(cl, ct + arm))
            // Top-right corner
            drawHandleSegment(Offset(cr, ct), Offset(cr - arm, ct))
            drawHandleSegment(Offset(cr, ct), Offset(cr, ct + arm))
            // Bottom-left corner
            drawHandleSegment(Offset(cl, cb), Offset(cl + arm, cb))
            drawHandleSegment(Offset(cl, cb), Offset(cl, cb - arm))
            // Bottom-right corner
            drawHandleSegment(Offset(cr, cb), Offset(cr - arm, cb))
            drawHandleSegment(Offset(cr, cb), Offset(cr, cb - arm))

            // Top, bottom, left, right center edge handles
            if (hEdgeHalf >= 4.dp.toPx()) {
                drawHandleSegment(Offset(midX - hEdgeHalf, ct), Offset(midX + hEdgeHalf, ct))
                drawHandleSegment(Offset(midX - hEdgeHalf, cb), Offset(midX + hEdgeHalf, cb))
            }
            if (vEdgeHalf >= 4.dp.toPx()) {
                drawHandleSegment(Offset(cl, midY - vEdgeHalf), Offset(cl, midY + vEdgeHalf))
                drawHandleSegment(Offset(cr, midY - vEdgeHalf), Offset(cr, midY + vEdgeHalf))
            }
        }

        // Live floating dimension badge while dragging a crop handle
        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Surface(
                color = scheme.inverseSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "$outputCropWidthPx × $outputCropHeightPx px",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = scheme.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawEditorDoodleStroke(
    points: List<Pair<Float, Float>>,
    color: Color,
    widthFrac: Float,
    rectLeft: Float,
    rectTop: Float,
    rectWidth: Float,
    rectHeight: Float
) {
    if (points.isEmpty()) return
    val minSide = min(rectWidth, rectHeight).coerceAtLeast(1f)
    val strokePx = (widthFrac * minSide).coerceAtLeast(3f)
    if (points.size == 1) {
        val (nx, ny) = points.first()
        drawCircle(
            color = color,
            radius = strokePx / 2f,
            center = Offset(rectLeft + nx * rectWidth, rectTop + ny * rectHeight)
        )
    } else {
        val p = Path()
        p.moveTo(
            rectLeft + points.first().first * rectWidth,
            rectTop + points.first().second * rectHeight
        )
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            p.quadraticTo(
                rectLeft + prev.first * rectWidth,
                rectTop + prev.second * rectHeight,
                rectLeft + ((prev.first + curr.first) * 0.5f) * rectWidth,
                rectTop + ((prev.second + curr.second) * 0.5f) * rectHeight
            )
        }
        p.lineTo(
            rectLeft + points.last().first * rectWidth,
            rectTop + points.last().second * rectHeight
        )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhotoEditorCropPanel(
    spec: PhotoEditSpec,
    croppedWidthPx: Int,
    croppedHeightPx: Int,
    onUpdate: (PhotoEditSpec) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val hasCropOrTransform = !spec.cropRect.isFull ||
        spec.rotationDegrees != 0 ||
        spec.flipHorizontal ||
        spec.flipVertical
    val cropAreaPercent = (spec.cropRect.width * spec.cropRect.height * 100f)
        .roundToInt()
        .coerceIn(1, 100)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Freeform Crop status card
        Surface(
            color = scheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_editor_crop_status")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Crop,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (spec.cropRect.isFull) "Freeform Crop"
                        else "Cropped · $croppedWidthPx × $croppedHeightPx px",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Drag any corner or edge handle on the photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (spec.cropRect.isFull) scheme.surfaceContainerHighest else scheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (spec.cropRect.isFull) "Full" else "$cropAreaPercent%",
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = if (spec.cropRect.isFull) scheme.onSurfaceVariant else scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Transform & Reset buttons: Rotate L / Rotate R / Mirror H / Flip V / Reset Crop
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalIconButton(
                onClick = { onUpdate(spec.rotatedCounterClockwise90()) },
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
                onClick = { onUpdate(spec.rotatedClockwise90()) },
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
                onClick = { onUpdate(spec.flippedHorizontally()) },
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
                    contentDescription = "Mirror photo horizontally"
                )
            }

            FilledTonalIconButton(
                onClick = { onUpdate(spec.flippedVertically()) },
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
                            cropRect = PhotoCropRect.FULL
                        )
                    )
                },
                enabled = hasCropOrTransform,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("photo_editor_reset_crop")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reset Crop", style = MaterialTheme.typography.labelMedium)
            }
        }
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
