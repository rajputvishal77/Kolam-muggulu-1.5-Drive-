package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppSettings
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.PrastaramEngine
import com.example.export.KolamVideoExporter
import com.example.export.VideoAspectRatio
import com.example.export.VideoExportConfig
import com.example.export.VideoExportResult
import com.example.export.VideoStagePreset
import com.example.ui.KolamViewModel
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VideoExportSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val geometry by viewModel.geometry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var config by remember {
        mutableStateOf(
            VideoExportConfig(
                aspectRatio = VideoAspectRatio.REELS_9_16,
                durationSeconds = 10,
                stagePreset = VideoStagePreset.TERRACOTTA_COURTYARD,
                includeDots = true,
                includeWatermark = settings.watermarkEnabled,
                showDrawingSpark = true
            )
        )
    }

    var isEncoding by remember { mutableStateOf(false) }
    var encodeProgress by remember { mutableFloatStateOf(0f) }
    var encodeLabel by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastExportResult by remember { mutableStateOf<VideoExportResult?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
        }
    }

    fun startExport(saveToGallery: Boolean, shareImmediately: Boolean) {
        if (isEncoding) return
        errorMessage = null
        lastExportResult = null
        isEncoding = true
        encodeProgress = 0.02f
        encodeLabel = "Preparing video encoder…"

        activeJob = scope.launch {
            try {
                val res = KolamVideoExporter.renderAnimatedVideo(
                    context = context,
                    design = design,
                    settings = settings,
                    config = config,
                    saveToGallery = saveToGallery,
                    onProgress = { pct, label ->
                        encodeProgress = pct
                        encodeLabel = label
                    }
                )
                lastExportResult = res
                if (shareImmediately) {
                    KolamVideoExporter.shareVideoUri(
                        context = context,
                        uri = res.shareUri,
                        design = design,
                        watermarkName = settings.resolvedShareWatermark
                    )
                    viewModel.emitMessage("Video ready to share (${res.durationSeconds}s MP4)")
                } else if (res.savedGalleryUri != null) {
                    viewModel.emitMessage("Saved ${res.durationSeconds}s MP4 video to Movies/Kolam Studio")
                } else {
                    viewModel.emitMessage("Video rendered — tap Share Video to send it")
                }
            } catch (_: CancellationException) {
                viewModel.emitMessage("Video export cancelled")
            } catch (e: Throwable) {
                errorMessage = "Could not encode MP4 video on this device (${e.message ?: "encoder unavailable"})."
            } finally {
                isEncoding = false
                activeJob = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            activeJob?.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = colorScheme.surfaceContainerLow,
        contentColor = colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .testTag("video_export_sheet")
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.MovieCreation,
                    polygon = MaterialShapes.Cookie9Sided,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    size = 46.dp,
                    iconSize = 23.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reels & Status Video Studio",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Offline H.264 MP4 animation · WhatsApp Status & Reels",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Looping Mini Stage Preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                LiveVideoStagePreviewCard(
                    design = design,
                    geometry = geometry,
                    settings = settings,
                    config = config,
                    modifier = Modifier
                        .fillMaxWidth(if (config.aspectRatio == VideoAspectRatio.REELS_9_16) 0.56f else 0.72f)
                        .testTag("video_live_preview_card")
                )
            }

            // Aspect Ratio Picker (M3E Segmented Horizontal Shapes)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Format",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = colorScheme.onSurfaceVariant
                )
                val aspects = VideoAspectRatio.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    aspects.forEachIndexed { idx, ratio ->
                        val selected = config.aspectRatio == ratio
                        val shape = rememberAnimatedSegmentedHorizontalShape(idx, aspects.size, selected)
                        Surface(
                            color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            shape = shape,
                            border = if (selected) BorderStroke(1.5.dp, colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .m3SpringPress()
                                .clip(shape)
                                .clickable(enabled = !isEncoding) {
                                    config = config.copy(aspectRatio = ratio)
                                }
                                .testTag("video_aspect_${ratio.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (ratio == VideoAspectRatio.REELS_9_16) {
                                        Icons.Rounded.CropPortrait
                                    } else {
                                        Icons.Rounded.CropSquare
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = ratio.label,
                                        style = MaterialTheme.typography.labelMediumEmphasized,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = ratio.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Stage Backdrop Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Stage Backdrop",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = colorScheme.onSurfaceVariant
                )
                val presets = VideoStagePreset.entries
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEachIndexed { idx, preset ->
                        val selected = config.stagePreset == preset
                        val shape = rememberAnimatedSegmentedHorizontalShape(idx, presets.size, selected)
                        Surface(
                            color = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            shape = shape,
                            border = if (selected) BorderStroke(1.5.dp, colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .m3SpringPress()
                                .clip(shape)
                                .clickable(enabled = !isEncoding) {
                                    config = config.copy(stagePreset = preset)
                                }
                                .testTag("video_stage_${preset.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    parseHexColor(preset.centerHex),
                                                    parseHexColor(preset.edgeHex)
                                                )
                                            )
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    style = if (selected) {
                                        MaterialTheme.typography.labelSmallEmphasized
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Duration Picker (6s / 10s / 15s)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Duration",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = colorScheme.onSurfaceVariant
                )
                val durations = listOf(6, 10, 15)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    durations.forEachIndexed { idx, sec ->
                        val selected = config.durationSeconds == sec
                        val shape = rememberAnimatedSegmentedHorizontalShape(idx, durations.size, selected)
                        Surface(
                            color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            shape = shape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .m3SpringPress()
                                .clip(shape)
                                .clickable(enabled = !isEncoding) {
                                    config = config.copy(durationSeconds = sec)
                                }
                                .testTag("video_duration_${sec}s")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${sec}s",
                                    style = if (selected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Toggles (Dots, Spark, Watermark — zero dividers)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VideoOptionToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Glowing Chalk Tip",
                    subtitle = "Sparkling chalk lead traces the active stroke",
                    checked = config.showDrawingSpark,
                    enabled = !isEncoding,
                    shape = segmentedVerticalShape(0, 3),
                    onCheckedChange = { config = config.copy(showDrawingSpark = it) },
                    testTag = "video_toggle_spark"
                )
                VideoOptionToggleRow(
                    icon = Icons.Rounded.Videocam,
                    title = "Show Pulli Dot Grid",
                    subtitle = "Fade in Pulli dots before weaving starts",
                    checked = config.includeDots,
                    enabled = !isEncoding,
                    shape = segmentedVerticalShape(1, 3),
                    onCheckedChange = { config = config.copy(includeDots = it) },
                    testTag = "video_toggle_dots"
                )
                VideoOptionToggleRow(
                    icon = Icons.Rounded.Badge,
                    title = "Brand Watermark",
                    subtitle = if (settings.watermarkEnabled) {
                        settings.resolvedShareWatermark
                    } else {
                        "Enable watermark in Settings to show"
                    },
                    checked = config.includeWatermark && settings.watermarkEnabled,
                    enabled = !isEncoding && settings.watermarkEnabled,
                    shape = segmentedVerticalShape(2, 3),
                    onCheckedChange = { config = config.copy(includeWatermark = it) },
                    testTag = "video_toggle_watermark"
                )
            }

            // Encoding Progress Card
            AnimatedVisibility(visible = isEncoding) {
                Surface(
                    color = colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_encoding_progress_card")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LoadingIndicator(modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = encodeLabel.ifBlank { "Rendering animation…" },
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "${config.aspectRatio.widthPx}×${config.aspectRatio.heightPx} · 30 fps MP4",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { activeJob?.cancel() },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("video_cancel_encode_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel export", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Cancel")
                            }
                        }
                        LinearWavyProgressIndicator(
                            progress = { encodeProgress.coerceIn(0f, 1f) },
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceContainerHighest,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Error banner
            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                Surface(
                    color = colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Completion confirmation pill
            AnimatedVisibility(visible = !isEncoding && lastExportResult != null) {
                val res = lastExportResult
                if (res != null) {
                    Surface(
                        color = colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_export_success_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (res.savedGalleryUri != null) {
                                    "Saved ${res.durationSeconds}s video to Movies/Kolam Studio"
                                } else {
                                    "Rendered ${res.durationSeconds}s MP4 (${res.widthPx}×${res.heightPx})"
                                },
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    KolamVideoExporter.shareVideoUri(
                                        context = context,
                                        uri = res.shareUri,
                                        design = design,
                                        watermarkName = settings.resolvedShareWatermark
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Share")
                            }
                        }
                    }
                }
            }

            // Primary Export Action Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { startExport(saveToGallery = true, shareImmediately = true) },
                    enabled = !isEncoding,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .m3SpringPress()
                        .testTag("video_share_reels_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Reels", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                }

                FilledTonalButton(
                    onClick = { startExport(saveToGallery = true, shareImmediately = false) },
                    enabled = !isEncoding,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .m3SpringPress()
                        .testTag("video_save_gallery_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Video", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VideoOptionToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = shape,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LiveVideoStagePreviewCard(
    design: KolamDesign,
    geometry: KolamGeometry,
    settings: AppSettings,
    config: VideoExportConfig,
    modifier: Modifier = Modifier
) {
    var previewProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(config.durationSeconds, design.id) {
        val cycleMs = (config.durationSeconds.coerceIn(5, 15) * 450L).coerceIn(2800L, 5600L)
        val start = System.currentTimeMillis()
        while (true) {
            withFrameMillis {
                val elapsed = (System.currentTimeMillis() - start) % cycleMs
                val raw = elapsed.toFloat() / cycleMs.toFloat()
                previewProgress = (raw / 0.80f).coerceIn(0f, 1f)
            }
        }
    }

    val preset = config.stagePreset
    val centerColor = remember(preset) { parseHexColor(preset.centerHex) }
    val edgeColor = remember(preset) { parseHexColor(preset.edgeHex) }
    val accentColor = remember(preset) { parseHexColor(preset.accentHex) }
    val titleColor = remember(preset) { parseHexColor(preset.titleHex) }
    val paletteColors = remember(settings, centerColor) { settings.strokeColorsForSurface(centerColor) }
    val dotColor = remember(settings, centerColor) { settings.dotColorForSurface(centerColor) }
    val singleBrushColor = remember(settings, centerColor, design.brushColorHex) {
        settings.brushColorForSurface(centerColor, design.brushColorHex)
    }

    val ratio = if (config.aspectRatio == VideoAspectRatio.REELS_9_16) 9f / 16f else 1f
    Surface(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .aspectRatio(ratio)
            .heightIn(max = 260.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(listOf(centerColor, edgeColor)))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val padTop = size.height * 0.14f
                val padBottom = size.height * 0.15f
                val availW = size.width * 0.88f
                val availH = (size.height - padTop - padBottom).coerceAtLeast(32f)
                val spanX = (geometry.maxX - geometry.minX).coerceAtLeast(1.5f)
                val spanY = (geometry.maxY - geometry.minY).coerceAtLeast(1.5f)
                val scale = min(availW / (spanX * 1.12f), availH / (spanY * 1.12f))
                val gCx = (geometry.minX + geometry.maxX) * 0.5f
                val gCy = (geometry.minY + geometry.maxY) * 0.5f
                val cx = size.width * 0.5f
                val cy = padTop + availH * 0.5f
                val rad = design.rotationDegrees * PI.toFloat() / 180f
                val cosR = cos(rad)
                val sinR = sin(rad)
                fun toPx(gx: Float, gy: Float): Offset {
                    val rx = (gx - gCx) * cosR - (gy - gCy) * sinR
                    val ry = (gx - gCx) * sinR + (gy - gCy) * cosR
                    return Offset(cx + rx * scale, cy + ry * scale)
                }

                if (config.includeDots) {
                    val dotR = (scale * 0.068f).coerceIn(1.8f, 5.5f)
                    for (d in design.dots) {
                        drawCircle(color = dotColor, radius = dotR, center = toPx(d.worldX, d.worldY))
                    }
                }

                val totalLen = geometry.combinedDrawLength.coerceAtLeast(0.001f)
                val targetLen = previewProgress * totalLen
                var consumed = 0f
                var tipOffset: Offset? = null
                val strokeW = (design.strokeWidth * (scale / 58f)).coerceIn(1.8f, 6.5f)

                for (loop in geometry.loops) {
                    val len = loop.arcLength.coerceAtLeast(0.001f)
                    val frac = when {
                        targetLen <= consumed -> 0f
                        targetLen >= consumed + len -> 1f
                        else -> ((targetLen - consumed) / len).coerceIn(0f, 1f)
                    }
                    consumed += len
                    if (frac <= 0.001f) continue
                    val col = if (design.colorMode == KolamColorMode.FESTIVAL) {
                        paletteColors[loop.colorIndex % paletteColors.size]
                    } else {
                        singleBrushColor
                    }
                    val shiftedVerts = loop.vertices.map {
                        com.example.engine.GridPoint(it.x - gCx, it.y - gCy)
                    }
                    val path = if (frac >= 0.999f) {
                        PrastaramEngine.buildSmoothLoopComposePath(
                            vertices = shiftedVerts,
                            curvature = design.curvature,
                            scalePx = scale,
                            centerX = cx,
                            centerY = cy,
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
                            scalePx = scale,
                            centerX = cx,
                            centerY = cy,
                            rotationDeg = design.rotationDegrees
                        )
                    }
                    drawPath(
                        path = path,
                        color = col,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    if (frac < 1f && tipOffset == null && loop.sampledPoints.isNotEmpty()) {
                        val idx = ((loop.sampledPoints.size - 1) * frac).toInt().coerceIn(0, loop.sampledPoints.lastIndex)
                        val pt = loop.sampledPoints[idx]
                        tipOffset = toPx(pt.x, pt.y)
                    }
                }

                for (marker in geometry.markerStrokeMetrics) {
                    val len = marker.arcLength.coerceAtLeast(0.001f)
                    val frac = when {
                        targetLen <= consumed -> 0f
                        targetLen >= consumed + len -> 1f
                        else -> ((targetLen - consumed) / len).coerceIn(0f, 1f)
                    }
                    consumed += len
                    if (frac <= 0.001f) continue
                    val path = PrastaramEngine.buildOpenMarkerComposePath(
                        sampled = marker,
                        fraction = frac,
                        gridCenterX = gCx,
                        gridCenterY = gCy,
                        scalePx = scale,
                        centerX = cx,
                        centerY = cy,
                        rotationDeg = design.rotationDegrees
                    )
                    drawPath(
                        path = path,
                        color = parseHexColor(marker.colorHex),
                        style = Stroke(width = (strokeW * 1.15f).coerceIn(2f, 8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (config.showDrawingSpark && tipOffset != null) {
                    drawCircle(color = accentColor.copy(alpha = 0.45f), radius = 11f, center = tipOffset)
                    drawCircle(color = Color.White, radius = 3.8f, center = tipOffset)
                }
            }

            // Preview title & watermark pills
            Text(
                text = design.name,
                style = MaterialTheme.typography.labelSmallEmphasized,
                color = titleColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 12.dp, end = 12.dp)
            )
            if (config.includeWatermark && settings.watermarkEnabled) {
                Surface(
                    color = Color.Black.copy(alpha = 0.42f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = settings.resolvedShareWatermark,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
