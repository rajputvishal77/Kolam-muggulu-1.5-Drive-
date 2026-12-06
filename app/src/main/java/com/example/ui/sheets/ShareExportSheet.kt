package com.example.ui.sheets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KolamJsonCodec
import com.example.export.KolamPdfExporter
import com.example.export.KolamRendererBitmap
import com.example.export.KolamSvgExporter
import com.example.export.PdfExportMode
import com.example.export.SvgBackgroundStyle
import com.example.ui.KolamViewModel
import com.example.ui.components.KolamMiniPreviewCanvas
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShareExportSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var includeDots by remember { mutableStateOf(true) }
    var svgStyle by remember { mutableStateOf(SvgBackgroundStyle.TRANSPARENT) }
    var busy by remember { mutableStateOf(false) }
    val compactLink = remember(design) { KolamJsonCodec.toDeepLink(design) }

    val saveSvgAsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/svg+xml")
    ) { targetUri ->
        if (targetUri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val ok = try {
                withContext(Dispatchers.IO) {
                    val svg = KolamSvgExporter.generateSvg(
                        design = design,
                        settings = settings,
                        includeDots = includeDots,
                        backgroundStyle = svgStyle
                    )
                    KolamSvgExporter.writeSvgToDocumentUri(context, targetUri, svg)
                }
            } catch (_: Throwable) {
                false
            } finally {
                busy = false
            }
            viewModel.emitMessage(
                if (ok) "Saved scalable SVG file" else "Could not save SVG file"
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.Share,
                    polygon = MaterialShapes.Cookie6Sided,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share & Export",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Reels MP4 video, Vector SVG, PNG & link",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            // Flagship Animated Reels & WhatsApp Status MP4 Video Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.tertiaryContainer.copy(alpha = 0.52f)),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.2.dp, colorScheme.tertiary.copy(alpha = 0.36f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .m3SpringPress(0.985f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(enabled = !busy) {
                        onDismiss()
                        viewModel.setShowVideoSheet(true)
                    }
                    .testTag("share_open_video_studio_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.MovieCreation,
                        polygon = MaterialShapes.Cookie9Sided,
                        containerColor = colorScheme.tertiary,
                        contentColor = colorScheme.onTertiary,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Animated Video (Reels / Status)",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = colorScheme.onSurface
                        )
                        Text(
                            text = "Export 9:16 or 1:1 stroke-by-stroke MP4 for WhatsApp & Instagram",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = colorScheme.tertiary,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = colorScheme.onTertiary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Pattern Preview Header + Dots Switch (morphs thumbnail squircle -> circle during export)
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    OrionThumbnailContainer(
                        size = 56.dp,
                        isBusy = busy,
                        containerColor = colorScheme.surfaceContainerHigh
                    ) {
                        KolamMiniPreviewCanvas(
                            design = design,
                            showDots = includeDots,
                            dotShape = settings.dotShape,
                            paletteColors = settings.strokeColorsForSurface(colorScheme.surfaceContainerHigh),
                            dotColor = settings.dotColorForSurface(colorScheme.surfaceContainerHigh),
                            overrideBrushColor = settings.brushColorForSurface(
                                colorScheme.surfaceContainerHigh,
                                design.brushColorHex
                            ),
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = design.name,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${design.formula} · ${design.dots.size} Pulli · SVG & PNG",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Dots",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = includeDots,
                            onCheckedChange = { includeDots = it }
                        )
                    }
                }
            }

            // Active Share Watermark indicator with quick Settings shortcut
            Surface(
                color = colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .m3SpringPress(0.98f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        onDismiss()
                        viewModel.setShowSettingsSheet(true)
                    }
                    .testTag("share_change_watermark_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = "Active share watermark",
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (settings.watermarkEnabled) {
                            "Watermark: ${settings.resolvedShareWatermark}"
                        } else {
                            "Watermark: Off"
                        },
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = colorScheme.secondaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Compact Share Link Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.primaryContainer.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Compact Pattern Link",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${compactLink.length} chars",
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = compactLink,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Kolam Link", compactLink))
                                viewModel.emitMessage("Copied compact link (${compactLink.length} chars)")
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .m3SpringPress()
                                .testTag("share_copy_compact_link")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                KolamRendererBitmap.shareTextPayload(
                                    context,
                                    "${design.name} · ${settings.resolvedShareWatermark}",
                                    "${design.name} (${design.formula})\n$compactLink"
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .m3SpringPress()
                                .testTag("share_send_compact_link")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share link", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            // Scalable Vector Graphic (SVG) Export Card
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.secondaryContainer.copy(alpha = 0.42f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_svg_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Scalable Vector (SVG)",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = colorScheme.primary.copy(alpha = 0.14f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "Vector Quality",
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    val svgStyles = SvgBackgroundStyle.entries
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        svgStyles.forEachIndexed { idx, style ->
                            val selected = svgStyle == style
                            val segShape = rememberAnimatedSegmentedHorizontalShape(idx, svgStyles.size, selected)
                            Surface(
                                color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                                contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                shape = segShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .m3SpringPress()
                                    .clip(segShape)
                                    .clickable { svgStyle = style }
                                    .testTag("svg_style_${style.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = style.label,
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val saved = try {
                                        withContext(Dispatchers.IO) {
                                            val svg = KolamSvgExporter.generateSvg(
                                                design = design,
                                                settings = settings,
                                                includeDots = includeDots,
                                                backgroundStyle = svgStyle
                                            )
                                            KolamSvgExporter.saveSvgToDownloads(context, svg, design.name)
                                        }
                                    } catch (_: Throwable) {
                                        null
                                    } finally {
                                        busy = false
                                    }
                                    viewModel.emitMessage(
                                        if (saved != null) "Saved SVG to Downloads/Kolam Studio" else "Could not save SVG"
                                    )
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .m3SpringPress()
                                .testTag("export_save_svg_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save SVG", maxLines = 1)
                        }

                        FilledTonalButton(
                            enabled = !busy,
                            onClick = {
                                saveSvgAsLauncher.launch(KolamSvgExporter.buildSuggestedFileName(design.name))
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .m3SpringPress()
                                .testTag("export_save_as_svg_button")
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save As", maxLines = 1)
                        }

                        OutlinedButton(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                scope.launch {
                                    val uri = try {
                                        withContext(Dispatchers.IO) {
                                            val svg = KolamSvgExporter.generateSvg(
                                                design = design,
                                                settings = settings,
                                                includeDots = includeDots,
                                                backgroundStyle = svgStyle
                                            )
                                            KolamSvgExporter.writeSvgToCacheUri(
                                                context = context,
                                                svgContent = svg,
                                                fileName = KolamSvgExporter.buildSuggestedFileName(design.name)
                                            )
                                        }
                                    } catch (_: Throwable) {
                                        null
                                    } finally {
                                        busy = false
                                    }
                                    if (uri != null) {
                                        KolamSvgExporter.shareSvg(context, uri, design.name, settings.resolvedShareWatermark)
                                    } else {
                                        viewModel.emitMessage("Could not share SVG")
                                    }
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .m3SpringPress()
                                .testTag("export_share_svg_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share", maxLines = 1)
                        }
                    }
                }
            }

            if (busy) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    LinearWavyProgressIndicator(
                        color = colorScheme.primary,
                        trackColor = colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Rendering high-resolution Kolam…",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = colorScheme.primary
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                val uri = try {
                                    withContext(Dispatchers.IO) {
                                        val bmp = KolamRendererBitmap.renderBrandedPng(design, settings, 1600, includeDots)
                                        try {
                                            KolamRendererBitmap.writeBitmapToCacheUri(
                                                context,
                                                bmp,
                                                "kolam_${System.currentTimeMillis()}.png"
                                            )
                                        } finally {
                                            bmp.recycle()
                                        }
                                    }
                                } catch (_: Throwable) {
                                    null
                                } finally {
                                    busy = false
                                }
                                if (uri != null) {
                                    KolamRendererBitmap.sharePngUri(context, uri, design, settings.resolvedShareWatermark)
                                } else {
                                    viewModel.emitMessage("Could not render PNG to share")
                                }
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .m3SpringPress()
                            .testTag("share_png_sheet_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PNG", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                val saved = try {
                                    withContext(Dispatchers.IO) {
                                        val bmp = KolamRendererBitmap.renderBrandedPng(design, settings, 1600, includeDots)
                                        try {
                                            KolamRendererBitmap.saveBitmapToPhotos(context, bmp, design.name)
                                        } finally {
                                            bmp.recycle()
                                        }
                                    }
                                } catch (_: Throwable) {
                                    null
                                } finally {
                                    busy = false
                                }
                                viewModel.emitMessage(if (saved != null) "Saved 1600×1600 PNG to Photos" else "Save failed")
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .m3SpringPress()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Photos", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                val copied = try {
                                    val clipUri = withContext(Dispatchers.IO) {
                                        val bmp = KolamRendererBitmap.renderBrandedPng(design, settings, 1600, includeDots)
                                        try {
                                            KolamRendererBitmap.prepareClipboardImageUri(context, bmp, design.name)
                                        } finally {
                                            bmp.recycle()
                                        }
                                    }
                                    clipUri != null && KolamRendererBitmap.setClipboardImageUri(
                                        context,
                                        clipUri,
                                        design.name
                                    )
                                } catch (_: Throwable) {
                                    false
                                } finally {
                                    busy = false
                                }
                                viewModel.emitMessage(
                                    if (copied) "Copied PNG image to clipboard" else "Could not copy image"
                                )
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .m3SpringPress()
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Copy Img", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            val json = KolamJsonCodec.toShareJson(design)
                            KolamRendererBitmap.shareTextPayload(context, "${design.name} (JSON)", json)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .m3SpringPress()
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("JSON", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = {
                            onDismiss()
                            viewModel.setShowPdfSheet(true)
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .m3SpringPress()
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("PDF", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PdfExportSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorScheme = MaterialTheme.colorScheme

    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val savedDesigns by viewModel.savedDesigns.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var mode by remember { mutableStateOf(PdfExportMode.SINGLE_SHEET) }
    var totalSteps by remember { mutableIntStateOf(8) }
    var stepsPerPage by remember { mutableIntStateOf(4) }
    var includeDots by remember { mutableStateOf(true) }
    var selectedBookletIds by remember(design.id) {
        mutableStateOf(if (design.id != 0L) setOf(design.id) else emptySet())
    }
    var busy by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.PictureAsPdf,
                    polygon = MaterialShapes.Cookie6Sided,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Printable A4 PDF Export (300 DPI)",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Crisp black ink on white A4 paper ready for home printers or practice sheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            val pdfModes = PdfExportMode.entries
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                pdfModes.forEachIndexed { idx, m ->
                    val selected = mode == m
                    val itemShape = segmentedVerticalShape(idx, pdfModes.size, selected)
                    Surface(
                        color = if (selected) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                        shape = itemShape,
                        border = if (selected) BorderStroke(1.5.dp, colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(itemShape)
                            .clickable { mode = m }
                            .testTag("pdf_mode_${m.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.titleSmallEmphasized,
                                color = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurface
                            )
                            Text(
                                text = m.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) colorScheme.onSecondaryContainer.copy(alpha = 0.85f) else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (mode == PdfExportMode.STEP_BY_STEP || mode == PdfExportMode.COMBINED_GUIDE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Steps: $totalSteps",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(78.dp)
                    )
                    Slider(
                        value = totalSteps.toFloat(),
                        onValueChange = { totalSteps = it.roundToInt().coerceIn(2, 36) },
                        valueRange = 2f..36f,
                        colors = SliderDefaults.colors(
                            thumbColor = colorScheme.primary,
                            activeTrackColor = colorScheme.primary,
                            inactiveTrackColor = colorScheme.surfaceContainerHighest
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Grid per A4 page:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    val pageOptions = listOf(4, 6)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        pageOptions.forEachIndexed { idx, count ->
                            val selected = stepsPerPage == count
                            val segShape = rememberAnimatedSegmentedHorizontalShape(idx, pageOptions.size, selected)
                            Surface(
                                color = if (selected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                                contentColor = if (selected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                shape = segShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .m3SpringPress()
                                    .clip(segShape)
                                    .clickable { stepsPerPage = count }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$count / page",
                                        style = if (selected) {
                                            MaterialTheme.typography.labelMediumEmphasized
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (mode == PdfExportMode.CUSTOM_BOOKLET) {
                Text(
                    text = "Select Designs for Booklet (${selectedBookletIds.size})",
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    savedDesigns.forEachIndexed { idx, item ->
                        val checked = item.id in selectedBookletIds
                        val itemShape = segmentedVerticalShape(idx, savedDesigns.size, checked)
                        Surface(
                            color = if (checked) colorScheme.secondaryContainer.copy(alpha = 0.78f) else colorScheme.surfaceContainer,
                            shape = itemShape,
                            border = if (checked) BorderStroke(1.5.dp, colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(itemShape)
                                .clickable {
                                    selectedBookletIds = if (checked) selectedBookletIds - item.id else selectedBookletIds + item.id
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = null,
                                    tint = if (checked) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${item.name} (${item.formula})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Include Pulli Dots on Paper",
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = colorScheme.onSurface
                    )
                    Switch(
                        checked = includeDots,
                        onCheckedChange = { includeDots = it }
                    )
                }
            }

            if (busy) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    CircularWavyProgressIndicator(color = colorScheme.primary)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            busy = true
                            scope.launch {
                                val bookletList = savedDesigns.filter { it.id in selectedBookletIds }
                                val uri = try {
                                    withContext(Dispatchers.IO) {
                                        KolamPdfExporter.generatePdfToCacheUri(
                                            context = context,
                                            activeDesign = design,
                                            selectedBookletDesigns = bookletList,
                                            mode = mode,
                                            totalSteps = totalSteps,
                                            stepsPerPage = stepsPerPage,
                                            includeDots = includeDots,
                                            dotShape = settings.dotShape,
                                            watermarkName = settings.resolvedShareWatermark,
                                            watermarkEnabled = settings.watermarkEnabled
                                        )
                                    }
                                } catch (_: Throwable) {
                                    null
                                } finally {
                                    busy = false
                                }
                                if (uri != null) {
                                    KolamPdfExporter.sharePdf(context, uri, design.name, settings.resolvedShareWatermark)
                                } else {
                                    viewModel.emitMessage("Could not generate PDF to share")
                                }
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .m3SpringPress()
                            .testTag("pdf_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share A4 PDF", style = MaterialTheme.typography.labelLargeEmphasized)
                    }

                    FilledTonalButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                val bookletList = savedDesigns.filter { it.id in selectedBookletIds }
                                val savedUri = try {
                                    withContext(Dispatchers.IO) {
                                        val cacheUri = KolamPdfExporter.generatePdfToCacheUri(
                                            context = context,
                                            activeDesign = design,
                                            selectedBookletDesigns = bookletList,
                                            mode = mode,
                                            totalSteps = totalSteps,
                                            stepsPerPage = stepsPerPage,
                                            includeDots = includeDots,
                                            dotShape = settings.dotShape,
                                            watermarkName = settings.resolvedShareWatermark,
                                            watermarkEnabled = settings.watermarkEnabled
                                        )
                                        KolamPdfExporter.savePdfToDownloads(context, cacheUri, design.name)
                                    }
                                } catch (_: Throwable) {
                                    null
                                } finally {
                                    busy = false
                                }
                                viewModel.emitMessage(
                                    if (savedUri != null) "Saved A4 PDF to Downloads/Kolam Studio" else "Could not save PDF"
                                )
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .m3SpringPress()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .m3SpringPress()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            onDismiss()
                            viewModel.setShowShareSheet(true)
                        }
                        .testTag("pdf_sheet_open_svg_export")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Need infinite-scale vector art?",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Export as SVG (.svg) for prints, Cricut & design apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "SVG →",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
