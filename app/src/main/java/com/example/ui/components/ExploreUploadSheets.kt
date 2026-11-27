package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppSettings
import com.example.data.ExploreBatchImportPreview
import com.example.data.ExploreImportPreview
import com.example.data.ExploreThumbnailCache
import com.example.data.ExploreUploadStore
import com.example.engine.DotShape
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.KolamDesign
import com.example.engine.PresetKolamLibrary
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.KolamStudioTheme
import com.example.ui.theme.M3IconBadge
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Displays either a decoded local photo thumbnail (for user-uploaded images copied into
 * `filesDir/explore_uploads/`) or the live [KolamMiniPreviewCanvas] for vector/JSON designs.
 */
@Composable
fun ExploreDesignThumbnail(
    design: KolamDesign,
    localImagePath: String?,
    title: String,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    modifier: Modifier = Modifier,
    overrideBrushColor: Color? = null,
    contentScale: ContentScale = ContentScale.Fit
) {
    val cachedBitmap = remember(localImagePath) {
        ExploreThumbnailCache.getCachedBitmap(localImagePath, maxDimPx = 720)
    }
    val decodedImage by produceState<ImageBitmap?>(
        initialValue = cachedBitmap,
        key1 = localImagePath
    ) {
        if (localImagePath == null) {
            value = null
            return@produceState
        }
        val fromCache = ExploreThumbnailCache.getCachedBitmap(localImagePath, maxDimPx = 720)
        if (fromCache != null) {
            value = fromCache
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            ExploreThumbnailCache.loadBitmap(localImagePath, maxDimPx = 720)
        }
    }

    val bmp = decodedImage
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = title,
            contentScale = contentScale,
            modifier = modifier.fillMaxSize()
        )
    } else if (!localImagePath.isNullOrBlank()) {
        // Subtle placeholder while local photo decodes on first load (avoids synthetic vector flash).
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    } else {
        KolamMiniPreviewCanvas(
            design = design,
            showDots = showDots,
            dotShape = dotShape,
            paletteColors = paletteColors,
            overrideBrushColor = overrideBrushColor,
            dotColor = dotColor,
            modifier = modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExploreUploadSourceChooserSheet(
    onTakePhoto: () -> Unit,
    onPickFromAlbum: () -> Unit,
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
                    icon = Icons.Rounded.AddPhotoAlternate,
                    polygon = MaterialShapes.Cookie6Sided,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import to Explore",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Capture with Camera, pick from Google Photos, or import from Phone Files",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // 1. Direct Camera Capture (TakePicture + FileProvider)
                val cameraShape = segmentedVerticalShape(index = 0, count = 3)
                Surface(
                    color = scheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = cameraShape,
                    border = BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .m3SpringPress(0.97f)
                        .clip(cameraShape)
                        .clickable {
                            onDismiss()
                            onTakePhoto()
                        }
                        .testTag("explore_chooser_camera_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.CameraAlt,
                            containerColor = scheme.secondary,
                            contentColor = scheme.onSecondary,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Take Photo (Camera)",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Capture a Kolam, Gadapa, or Rangoli directly with your camera",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Google Photos & Gallery (Zero-permission Android Photo Picker)
                val albumShape = segmentedVerticalShape(index = 1, count = 3)
                Surface(
                    color = scheme.primaryContainer.copy(alpha = 0.45f),
                    shape = albumShape,
                    border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .m3SpringPress(0.97f)
                        .clip(albumShape)
                        .clickable {
                            onDismiss()
                            onPickFromAlbum()
                        }
                        .testTag("explore_chooser_album_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.Collections,
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Photos & Gallery",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Select 1 or multiple photos from Google Photos or device albums",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. Phone Files (SAF OpenDocument)
                val filesShape = segmentedVerticalShape(index = 2, count = 3)
                Surface(
                    color = scheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = filesShape,
                    border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp)
                        .m3SpringPress(0.97f)
                        .clip(filesShape)
                        .clickable {
                            onDismiss()
                            onPickFromFiles()
                        }
                        .testTag("explore_chooser_files_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.FolderOpen,
                            containerColor = scheme.tertiary,
                            contentColor = scheme.onTertiary,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "From Phone Files",
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Browse images, .json, or Kolam pattern files",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreImportTaggingSheet(
    preview: ExploreImportPreview,
    settings: AppSettings,
    isImporting: Boolean,
    initialCategory: ExploreCategory = ExploreCategory.IMPORTED,
    onEditPhoto: (() -> Unit)? = null,
    onSharePhoto: (() -> Unit)? = null,
    onConfirmImport: (title: String, category: ExploreCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isImporting) onDismiss() },
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        ExploreImportTaggingContent(
            suggestedTitle = preview.suggestedTitle,
            fileSummary = preview.fileSummary,
            sourceType = preview.sourceType,
            previewBitmap = preview.previewBitmap,
            parsedDesign = preview.parsedDesign,
            settings = settings,
            isImporting = isImporting,
            initialCategory = initialCategory,
            onEditPhoto = onEditPhoto,
            onSharePhoto = onSharePhoto,
            onConfirmImport = onConfirmImport,
            onDismiss = onDismiss
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExploreImportTaggingContent(
    suggestedTitle: String,
    fileSummary: String,
    sourceType: ExploreUploadSource,
    previewBitmap: Bitmap?,
    parsedDesign: KolamDesign?,
    settings: AppSettings,
    isImporting: Boolean,
    initialCategory: ExploreCategory = ExploreCategory.IMPORTED,
    onEditPhoto: (() -> Unit)? = null,
    onSharePhoto: (() -> Unit)? = null,
    onConfirmImport: (title: String, category: ExploreCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    var titleText by remember(suggestedTitle) { mutableStateOf(suggestedTitle) }
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory in ExploreCategory.uploadAssignable) initialCategory
            else ExploreCategory.IMPORTED
        )
    }

    val previewSurface = scheme.surfaceContainerLowest
    val paletteColors = settings.strokeColorsForSurface(previewSurface)
    val dotColor = settings.dotColorForSurface(previewSurface)

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                icon = when {
                    sourceType == ExploreUploadSource.CAMERA -> Icons.Rounded.CameraAlt
                    sourceType.isPhotoSource -> Icons.Rounded.PhotoLibrary
                    else -> Icons.Rounded.UploadFile
                },
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                size = 44.dp,
                iconSize = 22.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Save to Explore",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface
                )
                Text(
                    text = fileSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            color = scheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Surface(
                    color = previewSurface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        val safePreview = previewBitmap?.let { bmp ->
                            remember(bmp) { if (!bmp.isRecycled) bmp.asImageBitmap() else null }
                        }
                        when {
                            safePreview != null -> {
                                Image(
                                    bitmap = safePreview,
                                    contentDescription = "Selected design preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            parsedDesign != null -> {
                                KolamMiniPreviewCanvas(
                                    design = parsedDesign,
                                    showDots = settings.showDots,
                                    dotShape = settings.dotShape,
                                    paletteColors = paletteColors,
                                    dotColor = dotColor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = "Selected file",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = scheme.secondaryContainer,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text(
                            text = sourceType.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Copied securely to private app storage for offline access in Explore, Practice, Draw, and AR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }

        if (onEditPhoto != null || onSharePhoto != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onEditPhoto != null) {
                    FilledTonalButton(
                        onClick = onEditPhoto,
                        enabled = !isImporting,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .m3SpringPress(enabled = !isImporting)
                            .testTag("explore_import_edit_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit taken photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
                if (onSharePhoto != null) {
                    FilledTonalButton(
                        onClick = onSharePhoto,
                        enabled = !isImporting,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .m3SpringPress(enabled = !isImporting)
                            .testTag("explore_import_share_photo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share taken photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Share Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        }

        OutlinedTextField(
            value = titleText,
            onValueChange = { titleText = it.take(44) },
            label = { Text("Title (optional)") },
            placeholder = { Text(suggestedTitle) },
            singleLine = true,
            enabled = !isImporting,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surfaceContainerLowest,
                unfocusedContainerColor = scheme.surfaceContainerLowest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_import_title_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Assign Category",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = scheme.onSurface
            )
            val assignable = ExploreCategory.uploadAssignable
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                assignable.forEachIndexed { idx, cat ->
                    val isSelected = selectedCategory == cat
                    val segShape = rememberAnimatedSegmentedHorizontalShape(idx, assignable.size, isSelected)
                    val segBg by animateColorAsState(
                        targetValue = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "import_cat_bg_$idx"
                    )
                    val segFg by animateColorAsState(
                        targetValue = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "import_cat_fg_$idx"
                    )
                    Surface(
                        color = segBg,
                        contentColor = segFg,
                        shape = segShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .m3SpringPress(enabled = !isImporting)
                            .clip(segShape)
                            .clickable(enabled = !isImporting) { selectedCategory = cat }
                            .testTag("explore_import_cat_${cat.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isImporting,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .height(56.dp)
                    .testTag("explore_import_cancel_btn")
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = { onConfirmImport(titleText, selectedCategory) },
                enabled = !isImporting,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .m3SpringPress(enabled = !isImporting)
                    .testTag("explore_import_confirm_btn")
            ) {
                if (isImporting) {
                    CircularWavyProgressIndicator(
                        color = scheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Importing…", style = MaterialTheme.typography.labelLargeEmphasized)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Add to Explore",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Add to ${selectedCategory.label}",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExploreBatchImportTaggingSheet(
    preview: ExploreBatchImportPreview,
    isImporting: Boolean,
    initialCategory: ExploreCategory = ExploreCategory.IMPORTED,
    onConfirmImport: (albumPrefix: String, category: ExploreCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var albumPrefix by remember(preview) { mutableStateOf(preview.suggestedAlbumName) }
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            if (initialCategory in ExploreCategory.uploadAssignable) initialCategory
            else ExploreCategory.IMPORTED
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isImporting) onDismiss() },
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = scheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    icon = Icons.Rounded.Collections,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import ${preview.totalCount} Photos",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${preview.sourceType.label} · Saved offline for viewing & AR",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (preview.previewThumbnails.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(preview.previewThumbnails, key = { idx, _ -> "thumb_$idx" }) { idx, bmp ->
                        val safeThumb = remember(bmp) { if (!bmp.isRecycled) bmp.asImageBitmap() else null }
                        Surface(
                            color = scheme.surfaceContainerLowest,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.size(76.dp)
                        ) {
                            if (safeThumb != null) {
                                Image(
                                    bitmap = safeThumb,
                                    contentDescription = "Album photo preview ${idx + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (preview.totalCount > preview.previewThumbnails.size) {
                        item(key = "thumb_more") {
                            Surface(
                                color = scheme.secondaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+${preview.totalCount - preview.previewThumbnails.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = albumPrefix,
                onValueChange = { albumPrefix = it.take(32) },
                label = { Text("Album Label (optional)") },
                placeholder = { Text("Leave blank to keep photo names") },
                singleLine = true,
                enabled = !isImporting,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerLowest,
                    unfocusedContainerColor = scheme.surfaceContainerLowest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_batch_album_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Assign Category",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = scheme.onSurface
                )
                val assignable = ExploreCategory.uploadAssignable
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    assignable.forEachIndexed { idx, cat ->
                        val isSelected = selectedCategory == cat
                        val segShape = rememberAnimatedSegmentedHorizontalShape(idx, assignable.size, isSelected)
                        val segBg by animateColorAsState(
                            targetValue = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "batch_cat_bg_$idx"
                        )
                        val segFg by animateColorAsState(
                            targetValue = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "batch_cat_fg_$idx"
                        )
                        Surface(
                            color = segBg,
                            contentColor = segFg,
                            shape = segShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .m3SpringPress(enabled = !isImporting)
                                .clip(segShape)
                                .clickable(enabled = !isImporting) { selectedCategory = cat }
                                .testTag("explore_batch_cat_${cat.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = cat.label,
                                    style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isImporting,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("explore_batch_cancel_btn")
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = { onConfirmImport(albumPrefix, selectedCategory) },
                    enabled = !isImporting,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .m3SpringPress(enabled = !isImporting)
                        .testTag("explore_batch_confirm_btn")
                ) {
                    if (isImporting) {
                        CircularWavyProgressIndicator(
                            color = scheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Importing…", style = MaterialTheme.typography.labelLargeEmphasized)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Import selected album photos",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Import ${preview.totalCount} Photos",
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

/**
 * Full-screen swipeable Material 3 Expressive photo viewer for Explore.
 *
 * Supports smooth horizontal swiping between photos via [HorizontalPager], pinch-to-zoom &
 * double-tap zoom (without blocking horizontal swipes at 1x zoom), tap-to-toggle chrome, and an
 * expressive M3E grouped overflow menu ([DropdownMenuPopup] + [DropdownMenuGroup] from
 * Material 3 MenuSamples) that cleanly hides AR, Draw, Practice, 3D Slab View, and Delete actions
 * so nothing obscures the photo.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExplorePhotoViewerDialog(
    entries: List<ExploreKolamEntry>,
    initialEntryId: String,
    enable3dFeatures: Boolean = true,
    onPlaceInAr: (ExploreKolamEntry) -> Unit,
    onLoadPractice: (ExploreKolamEntry) -> Unit,
    onOpenDraw: (ExploreKolamEntry) -> Unit,
    onEditPhoto: ((ExploreKolamEntry) -> Unit)? = null,
    onSharePhoto: ((ExploreKolamEntry) -> Unit)? = null,
    onSaveToGallery: ((ExploreKolamEntry) -> Unit)? = null,
    onOpenPure3d: ((ExploreKolamEntry) -> Unit)? = null,
    onMake3dScan: ((ExploreKolamEntry) -> Unit)? = null,
    onDeleteUpload: ((ExploreKolamEntry) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (entries.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val initialIndex = remember(entries, initialEntryId) {
        entries.indexOfFirst { it.id == initialEntryId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { entries.size }
    )

    // Default chrome hidden so the full image renders cleanly without overlays ("its way")
    var showChrome by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var activeScale by remember { mutableFloatStateOf(1f) }
    var activeOffset by remember { mutableStateOf(Offset.Zero) }

    val safePage = pagerState.currentPage.coerceIn(0, entries.lastIndex)
    val currentEntry = entries[safePage]

    // Reset zoom/pan cleanly whenever the user slides to a different photo
    LaunchedEffect(safePage) {
        activeScale = 1f
        activeOffset = Offset.Zero
        menuExpanded = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.scrim.copy(alpha = 0.98f))
                .testTag("explore_photo_viewer_dialog")
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeScale <= 1.04f,
                key = { idx -> entries.getOrNull(idx)?.id ?: idx },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("explore_photo_viewer_pager")
            ) { page ->
                val pageEntry = entries[page]
                val isCurrentPage = page == safePage
                val pageScale = if (isCurrentPage) activeScale else 1f
                val pageOffset = if (isCurrentPage) activeOffset else Offset.Zero

                ExploreSwipeablePhotoPage(
                    entry = pageEntry,
                    scale = pageScale,
                    offset = pageOffset,
                    onUpdateTransform = { newScale, newOffset ->
                        if (isCurrentPage) {
                            activeScale = newScale
                            activeOffset = newOffset
                        }
                    },
                    onSingleTap = { showChrome = !showChrome }
                )
            }

            // Minimal floating top bar with M3E grouped overflow menu hiding AR / Draw / Practice / Delete
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Surface(
                    color = scheme.surfaceContainerLow.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = onDismiss,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("explore_photo_viewer_close")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close photo viewer",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = currentEntry.title,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    if (entries.size > 1) {
                                        append("${safePage + 1} / ${entries.size} · ")
                                    }
                                    append(currentEntry.category.label)
                                    append(" · ")
                                    append(currentEntry.sourceType.label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (activeScale > 1.05f) {
                            FilledTonalIconButton(
                                onClick = {
                                    activeScale = 1f
                                    activeOffset = Offset.Zero
                                },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.secondaryContainer,
                                    contentColor = scheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("explore_photo_viewer_reset_zoom")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "Reset photo zoom",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (currentEntry.localImagePath != null && onEditPhoto != null) {
                            FilledTonalIconButton(
                                onClick = { onEditPhoto(currentEntry) },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.primaryContainer,
                                    contentColor = scheme.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("explore_photo_viewer_edit")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Edit photo",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (currentEntry.localImagePath != null && onSharePhoto != null) {
                            FilledTonalIconButton(
                                onClick = { onSharePhoto(currentEntry) },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.secondaryContainer,
                                    contentColor = scheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("explore_photo_viewer_share")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share photo",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Material 3 Expressive Grouped Menu (MenuSamples.kt pattern)
                        Box {
                            FilledTonalIconButton(
                                onClick = { menuExpanded = true },
                                shapes = IconButtonDefaults.shapes(),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = scheme.surfaceContainerHigh,
                                    contentColor = scheme.onSurface
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("explore_photo_viewer_more_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Photo actions menu",
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            val hasPhotoActions = currentEntry.localImagePath != null &&
                                (onEditPhoto != null || onSharePhoto != null || onSaveToGallery != null)
                            val hasDelete = currentEntry.isUserUploaded && onDeleteUpload != null
                            val groupCount = (if (hasPhotoActions) 1 else 0) + 1 + (if (hasDelete) 1 else 0)
                            val studioGroupIndex = if (hasPhotoActions) 1 else 0
                            val deleteGroupIndex = studioGroupIndex + 1

                            DropdownMenuPopup(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                if (hasPhotoActions) {
                                    DropdownMenuGroup(
                                        shapes = MenuDefaults.groupShape(index = 0, count = groupCount)
                                    ) {
                                        if (onEditPhoto != null) {
                                            DropdownMenuItem(
                                                text = { Text("Edit Photo") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Tune,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onEditPhoto(currentEntry)
                                                },
                                                modifier = Modifier.testTag("explore_photo_viewer_menu_edit")
                                            )
                                        }
                                        if (onSharePhoto != null) {
                                            DropdownMenuItem(
                                                text = { Text("Share Photo") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Share,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSharePhoto(currentEntry)
                                                },
                                                modifier = Modifier.testTag("explore_photo_viewer_menu_share")
                                            )
                                        }
                                        if (onSaveToGallery != null) {
                                            DropdownMenuItem(
                                                text = { Text("Save to Device Photos") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Download,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSaveToGallery(currentEntry)
                                                },
                                                modifier = Modifier.testTag("explore_photo_viewer_menu_gallery")
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                                }

                                DropdownMenuGroup(
                                    shapes = MenuDefaults.groupShape(index = studioGroupIndex, count = groupCount)
                                ) {
                                    if (enable3dFeatures) {
                                        DropdownMenuItem(
                                            text = { Text("Place in AR") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.ViewInAr,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onDismiss()
                                                onPlaceInAr(currentEntry)
                                            },
                                            modifier = Modifier.testTag("explore_photo_viewer_ar")
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = { Text("Trace in Draw") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Brush,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDismiss()
                                            onOpenDraw(currentEntry)
                                        },
                                        modifier = Modifier.testTag("explore_photo_viewer_draw")
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Open in Practice") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDismiss()
                                            onLoadPractice(currentEntry)
                                        },
                                        modifier = Modifier.testTag("explore_photo_viewer_practice")
                                    )

                                    if (enable3dFeatures && onMake3dScan != null && currentEntry.localImagePath != null) {
                                        DropdownMenuItem(
                                            text = { Text("Make 3D Scan") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.ViewInAr,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onDismiss()
                                                onMake3dScan(currentEntry)
                                            },
                                            modifier = Modifier.testTag("explore_photo_viewer_make_3d_scan")
                                        )
                                    }

                                    if (enable3dFeatures && currentEntry.isPure3dModel && onOpenPure3d != null) {
                                        DropdownMenuItem(
                                            text = { Text("Inspect Pure 3D Model") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.ViewInAr,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onDismiss()
                                                onOpenPure3d(currentEntry)
                                            },
                                            modifier = Modifier.testTag("explore_photo_viewer_open_pure_3d")
                                        )
                                    }
                                }

                                if (hasDelete) {
                                    Spacer(Modifier.height(MenuDefaults.GroupSpacing))
                                    DropdownMenuGroup(
                                        shapes = MenuDefaults.groupShape(index = deleteGroupIndex, count = groupCount)
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Delete Photo",
                                                    color = scheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = scheme.error
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                val deletingLast = entries.size <= 1
                                                onDeleteUpload?.invoke(currentEntry)
                                                if (deletingLast) {
                                                    onDismiss()
                                                }
                                            },
                                            modifier = Modifier.testTag("explore_photo_viewer_delete")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Minimal subtle page dot indicator when multiple photos are available (no action clutter)
            if (entries.size > 1) {
                AnimatedVisibility(
                    visible = showChrome,
                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    Surface(
                        color = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.35f))
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            val maxDots = 9
                            val startIdx = if (entries.size <= maxDots) {
                                0
                            } else {
                                (safePage - maxDots / 2).coerceIn(0, entries.size - maxDots)
                            }
                            val endIdx = (startIdx + maxDots).coerceAtMost(entries.size)
                            for (i in startIdx until endIdx) {
                                val selected = i == safePage
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        )
                                )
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
private fun ExploreSwipeablePhotoPage(
    entry: ExploreKolamEntry,
    scale: Float,
    offset: Offset,
    onUpdateTransform: (Float, Offset) -> Unit,
    onSingleTap: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val latestScale by rememberUpdatedState(scale)
    val latestOffset by rememberUpdatedState(offset)
    val latestOnUpdate by rememberUpdatedState(onUpdateTransform)
    val latestOnSingleTap by rememberUpdatedState(onSingleTap)

    val previewBitmap = remember(entry.localImagePath) {
        ExploreThumbnailCache.getCachedBitmap(entry.localImagePath, maxDimPx = 2048)
            ?: ExploreThumbnailCache.getCachedBitmap(entry.localImagePath, maxDimPx = 720)
    }
    val highResBitmap by produceState<ImageBitmap?>(
        initialValue = previewBitmap,
        key1 = entry.localImagePath
    ) {
        val path = entry.localImagePath ?: run {
            value = null
            return@produceState
        }
        val existingHigh = ExploreThumbnailCache.getCachedBitmap(path, maxDimPx = 2048)
        if (existingHigh != null) {
            value = existingHigh
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) {
            ExploreThumbnailCache.loadBitmap(path, maxDimPx = 2048)
        }
        if (decoded != null) {
            value = decoded
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(entry.id) {
                detectTapGestures(
                    onTap = { latestOnSingleTap() },
                    onDoubleTap = {
                        if (latestScale > 1.25f) {
                            latestOnUpdate(1f, Offset.Zero)
                        } else {
                            latestOnUpdate(2.5f, Offset.Zero)
                        }
                    }
                )
            }
            .pointerInput(entry.id) {
                // Multi-touch pinch + zoomed pan that leaves 1-finger horizontal swipes unconsumed at 1x zoom
                // so HorizontalPager slides smoothly to the next/previous photo.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val isPinching = pressedCount >= 2 && kotlin.math.abs(zoomChange - 1f) > 0.002f
                        val isZoomedPan = latestScale > 1.04f && (panChange != Offset.Zero)

                        if (isPinching || isZoomedPan) {
                            val nextScale = (latestScale * zoomChange).coerceIn(1f, 5f)
                            val nextOffset = if (nextScale > 1.04f) {
                                val maxOffset = 900f * (nextScale - 1f)
                                Offset(
                                    x = (latestOffset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                    y = (latestOffset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                )
                            } else {
                                Offset.Zero
                            }
                            latestOnUpdate(nextScale, nextOffset)
                            event.changes.forEach { change ->
                                if (change.pressed) change.consume()
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    ) {
        val bmp = highResBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = entry.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        } else {
            CircularWavyProgressIndicator(color = scheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreEntryActionSheet(
    entry: ExploreKolamEntry,
    settings: AppSettings,
    onViewPhoto: (() -> Unit)? = null,
    onEditPhoto: (() -> Unit)? = null,
    onSharePhoto: (() -> Unit)? = null,
    onLoadPractice: () -> Unit,
    onOpenDraw: () -> Unit,
    onPlaceInAr: () -> Unit,
    onDeleteUpload: (() -> Unit)?,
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
        ExploreEntryActionContent(
            entry = entry,
            settings = settings,
            onViewPhoto = onViewPhoto?.let { viewFn ->
                {
                    onDismiss()
                    viewFn()
                }
            },
            onEditPhoto = onEditPhoto?.let { editFn ->
                {
                    onDismiss()
                    editFn()
                }
            },
            onSharePhoto = onSharePhoto?.let { shareFn ->
                {
                    onDismiss()
                    shareFn()
                }
            },
            onLoadPractice = {
                onDismiss()
                onLoadPractice()
            },
            onOpenDraw = {
                onDismiss()
                onOpenDraw()
            },
            onPlaceInAr = {
                onDismiss()
                onPlaceInAr()
            },
            onDeleteUpload = onDeleteUpload?.let { deleteFn ->
                {
                    onDismiss()
                    deleteFn()
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExploreEntryActionContent(
    entry: ExploreKolamEntry,
    settings: AppSettings,
    onViewPhoto: (() -> Unit)? = null,
    onEditPhoto: (() -> Unit)? = null,
    onSharePhoto: (() -> Unit)? = null,
    onLoadPractice: () -> Unit,
    onOpenDraw: () -> Unit,
    onPlaceInAr: () -> Unit,
    onDeleteUpload: (() -> Unit)?
) {
    val scheme = MaterialTheme.colorScheme
    val previewSurface = scheme.surfaceContainerLowest
    val paletteColors = settings.strokeColorsForSurface(previewSurface)
    val dotColor = settings.dotColorForSurface(previewSurface)

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OrionThumbnailContainer(
                size = 96.dp,
                containerColor = previewSurface
            ) {
                ExploreDesignThumbnail(
                    design = entry.design,
                    localImagePath = entry.localImagePath,
                    title = entry.title,
                    showDots = settings.showDots,
                    dotShape = settings.dotShape,
                    paletteColors = paletteColors,
                    dotColor = dotColor
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = scheme.primaryContainer,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text(
                            text = entry.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (entry.isUserUploaded) {
                        Surface(
                            color = scheme.tertiaryContainer,
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                text = entry.sourceType.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (entry.localImagePath != null && onViewPhoto != null) {
            Button(
                onClick = onViewPhoto,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .m3SpringPress()
                    .testTag("explore_action_view_photo")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = "View full photo",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("View Photo", style = MaterialTheme.typography.titleSmallEmphasized)
            }
        } else {
            Button(
                onClick = onLoadPractice,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .m3SpringPress()
                    .testTag("explore_action_practice")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Load and practice design",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Load & Practice", style = MaterialTheme.typography.titleSmallEmphasized)
            }
        }

        if (entry.localImagePath != null && (onEditPhoto != null || onSharePhoto != null)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onEditPhoto != null) {
                    FilledTonalButton(
                        onClick = onEditPhoto,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .m3SpringPress()
                            .testTag("explore_action_edit_photo")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
                if (onSharePhoto != null) {
                    FilledTonalButton(
                        onClick = onSharePhoto,
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .m3SpringPress()
                            .testTag("explore_action_share_photo")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Share Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilledTonalButton(
                onClick = onOpenDraw,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = scheme.secondaryContainer,
                    contentColor = scheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .m3SpringPress()
                    .testTag("explore_action_draw")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Brush,
                    contentDescription = "Open in Draw studio",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Draw", style = MaterialTheme.typography.labelLargeEmphasized)
            }

            if (settings.enable3dFeatures) {
                FilledTonalButton(
                    onClick = onPlaceInAr,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.tertiaryContainer,
                        contentColor = scheme.onTertiaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .m3SpringPress()
                        .testTag("explore_action_ar")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "Place design in AR",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Place in AR", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }

        if (entry.isUserUploaded && onDeleteUpload != null) {
            FilledTonalButton(
                onClick = onDeleteUpload,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = scheme.errorContainer,
                    contentColor = scheme.onErrorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .m3SpringPress()
                    .testTag("explore_action_delete")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete uploaded design",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Delete Upload", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@Preview(name = "Explore Import Sheet - Dark", showBackground = true)
@Composable
private fun ExploreImportTaggingPreview() {
    KolamStudioTheme(themeMode = AppThemeMode.DARK) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ExploreImportTaggingContent(
                suggestedTitle = "Pongal Courtyard Rangoli",
                fileSummary = "Camera Photo · Image",
                sourceType = ExploreUploadSource.CAMERA,
                previewBitmap = null,
                parsedDesign = PresetKolamLibrary.createFastInitialDesign(),
                settings = AppSettings(),
                isImporting = false,
                initialCategory = ExploreCategory.RANGOLI,
                onConfirmImport = { _, _ -> },
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "Explore Entry Action Sheet - Light", showBackground = true)
@Composable
private fun ExploreEntryActionPreview() {
    KolamStudioTheme(themeMode = AppThemeMode.LIGHT) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ExploreEntryActionContent(
                entry = ExploreKolamEntry(
                    id = "preview_upload",
                    title = "Festival Gadapa Photo",
                    subtitle = "Google Photos · Gadapa Photo",
                    category = ExploreCategory.GADAPA,
                    complexityLabel = "Photo",
                    cardAccentColor = Color(0xFF7D2E46),
                    isFeatured = false,
                    isNewAndComplex = false,
                    design = PresetKolamLibrary.createFastInitialDesign(),
                    isUserUploaded = true,
                    sourceType = ExploreUploadSource.GOOGLE_PHOTOS
                ),
                settings = AppSettings(),
                onLoadPractice = {},
                onOpenDraw = {},
                onPlaceInAr = {},
                onDeleteUpload = {}
            )
        }
    }
}
