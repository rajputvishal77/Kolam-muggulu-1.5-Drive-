package com.example.ui.sheets

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CameraCaptureHelper
import com.example.engine.ExtractKolamSessionState
import com.example.engine.ExtractedKolamCategory
import com.example.engine.ExtractionRunState
import com.example.ui.KolamViewModel
import com.example.ui.theme.M3Motion
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.m3SpringPress

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun ExtractKolamSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val session by viewModel.extractSession.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var tagInput by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setExtractPhotoUri(uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.setExtractPhotoUri(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { CameraCaptureHelper.createCaptureUri(context) }
                .onSuccess { (uri, _) ->
                    pendingCameraUri = uri
                    takePictureLauncher.launch(uri)
                }
                .onFailure {
                    viewModel.emitMessage("Could not open camera")
                }
        } else {
            viewModel.emitMessage("Camera permission is needed to snap a Kolam photo")
        }
    }

    val launchCamera: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching { CameraCaptureHelper.createCaptureUri(context) }
                .onSuccess { (uri, _) ->
                    pendingCameraUri = uri
                    takePictureLauncher.launch(uri)
                }
                .onFailure {
                    viewModel.emitMessage("Could not open camera")
                }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = cs.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                // Expressive Header Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    OrionPolygonBadge(
                        icon = Icons.Rounded.DocumentScanner,
                        polygon = MaterialShapes.Cookie6Sided,
                        containerColor = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer,
                        size = 44.dp,
                        iconSize = 22.dp,
                        contentDescription = null
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Extract Kolam from Photo",
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Isolate chalk lines & detect dot grid with Gemini",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.testTag("extract_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close extractor",
                            tint = cs.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.65f))

                // Scrollable Workspace
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    // Photo Source Picker Row (Zero-permission Photo Picker + Camera)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .m3SpringPress()
                                .testTag("extract_upload_photo_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Upload Photo", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = launchCamera,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .m3SpringPress()
                                .testTag("extract_take_photo_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Take Photo", maxLines = 1)
                        }
                    }

                    if (session.originalBitmap == null) {
                        EmptyPhotoPromptCard(
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakePhoto = launchCamera
                        )
                    } else {
                        // Side-by-Side Preview: Original Photo vs. Extracted Design
                        SideBySidePreviewSection(session = session)

                        // Primary Extract Design Action Button (or Wavy Loader)
                        val isExtracting = session.runState is ExtractionRunState.Extracting
                        if (isExtracting) {
                            val stage = (session.runState as ExtractionRunState.Extracting).stageLabel
                            Surface(
                                color = cs.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    CircularWavyProgressIndicator(
                                        color = cs.primary,
                                        trackColor = cs.primary.copy(alpha = 0.2f),
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stage,
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            color = cs.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Detecting category, dot grid, symmetry & colors",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = { viewModel.runGeminiKolamExtraction() },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .m3SpringPress()
                                        .testTag("extract_design_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (session.runState is ExtractionRunState.Ready) "Re-Analyze with AI" else "Extract Design",
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.runAiCleanRedraw() },
                                    enabled = !session.isAiRedrawing,
                                    shapes = ButtonDefaults.shapes(),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 50.dp)
                                        .m3SpringPress()
                                        .testTag("extract_ai_redraw_button")
                                ) {
                                    if (session.isAiRedrawing) {
                                        LoadingIndicator(modifier = Modifier.size(20.dp))
                                    } else {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Redraw", maxLines = 1)
                                }
                            }
                        }

                        // Real Error Banner (Zero Mocking)
                        val errorMessage = (session.runState as? ExtractionRunState.Error)?.message
                            ?: session.aiRedrawError
                        AnimatedVisibility(
                            visible = !errorMessage.isNullOrBlank(),
                            enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                            exit = M3Motion.panelExit(motionScheme, Alignment.Top)
                        ) {
                            Surface(
                                color = cs.errorContainer,
                                contentColor = cs.onErrorContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(20.dp)
                                    )
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Connected Toggle Button Group & Line Isolation Sliders
                        LineCleanupControlsCard(
                            session = session,
                            onThresholdChange = viewModel::updateExtractThreshold,
                            onContrastChange = viewModel::updateExtractContrast,
                            onToggleInvert = viewModel::toggleExtractInvert,
                            onToggleWhiteChalk = viewModel::toggleExtractHighContrastChalk,
                            onTogglePreviewBg = viewModel::toggleExtractPreviewBg
                        )

                        // Gemini Insights Card (Detected Grid, Symmetry, Color Palette, Notes)
                        if (session.runState is ExtractionRunState.Ready || session.extractionNotes.isNotBlank()) {
                            GeminiInsightsCard(session = session)
                        }

                        // Editable Metadata: Name, Category, Tags
                        MetadataEditorCard(
                            session = session,
                            tagInput = tagInput,
                            onTagInputChange = { tagInput = it },
                            onNameChange = viewModel::updateExtractName,
                            onCategoryChange = viewModel::updateExtractCategory,
                            onAddTag = { raw ->
                                viewModel.addExtractTag(raw)
                                tagInput = ""
                            },
                            onRemoveTag = viewModel::removeExtractTag
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                }

                // Bottom Action Bar: Retry + Save Design
                if (session.originalBitmap != null) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.65f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cs.surfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.runGeminiKolamExtraction() },
                            enabled = session.runState !is ExtractionRunState.Extracting && !session.isSaving,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .m3SpringPress()
                                .testTag("extract_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry", maxLines = 1)
                        }
                        Button(
                            onClick = { viewModel.saveExtractedKolam() },
                            enabled = session.extractedBitmap != null && !session.isSaving,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .m3SpringPress()
                                .testTag("extract_save_button")
                        ) {
                            if (session.isSaving) {
                                LoadingIndicator(modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("Save Design", style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 1)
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
private fun EmptyPhotoPromptCard(
    onPickPhoto: () -> Unit,
    onTakePhoto: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            OrionPolygonBadge(
                icon = Icons.Rounded.DocumentScanner,
                polygon = MaterialShapes.Cookie9Sided,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
                size = 76.dp,
                iconSize = 36.dp,
                contentDescription = null
            )
            Text(
                text = "Turn any Kolam photo into a traceable pattern",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = cs.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Works with chalk on floors, paper sketches, rangoli photos, or temple mandalas. Supports JPG, PNG, and WebP. Saved designs sync automatically with your existing Google Drive backup.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPickPhoto,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Choose Photo")
                }
                OutlinedButton(
                    onClick = onTakePhoto,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SideBySidePreviewSection(
    session: ExtractKolamSessionState
) {
    val cs = MaterialTheme.colorScheme
    val orig = session.originalBitmap
    val extracted = session.extractedBitmap
    val extractedBg = if (session.useDarkPreviewBg) Color(0xFF0E131B) else Color(0xFFF6F2EB)

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // Original Photo Tile
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "Original Photo",
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = cs.onSurfaceVariant
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cs.surfaceContainerHighest)
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                if (orig != null) {
                    Image(
                        bitmap = orig.asImageBitmap(),
                        contentDescription = "Original Kolam photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Extracted High-Contrast Transparent Line Preview Tile
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Extracted Pattern",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = cs.primary
                )
                Text(
                    text = if (session.highContrastWhiteChalk) "AR Chalk" else "Pigment",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(extractedBg)
                    .border(1.5.dp, cs.primary.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            ) {
                if (extracted != null) {
                    Image(
                        bitmap = extracted.asImageBitmap(),
                        contentDescription = "Extracted high-contrast Kolam line pattern",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                } else {
                    LoadingIndicator(modifier = Modifier.size(36.dp))
                }

                if (session.isAiRedrawing) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularWavyProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Redrawing…",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LineCleanupControlsCard(
    session: ExtractKolamSessionState,
    onThresholdChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onToggleInvert: () -> Unit,
    onToggleWhiteChalk: () -> Unit,
    onTogglePreviewBg: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Contrast, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Line Cleanup & AR Contrast",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = cs.onSurface
                )
            }

            // Connected Toggle Button Group
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth()
            ) {
                ToggleButton(
                    checked = session.invertForLightLines,
                    onCheckedChange = { onToggleInvert() },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        checkedContainerColor = cs.secondaryContainer,
                        checkedContentColor = cs.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { role = Role.Checkbox }
                        .testTag("extract_toggle_invert")
                ) {
                    Icon(Icons.Rounded.InvertColors, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Invert", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ToggleButton(
                    checked = session.highContrastWhiteChalk,
                    onCheckedChange = { onToggleWhiteChalk() },
                    shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        checkedContainerColor = cs.secondaryContainer,
                        checkedContentColor = cs.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { role = Role.Checkbox }
                        .testTag("extract_toggle_chalk")
                ) {
                    Text(if (session.highContrastWhiteChalk) "White AR" else "Color", maxLines = 1)
                }
                ToggleButton(
                    checked = session.useDarkPreviewBg,
                    onCheckedChange = { onTogglePreviewBg() },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        checkedContainerColor = cs.secondaryContainer,
                        checkedContentColor = cs.onSecondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .semantics { role = Role.Checkbox }
                        .testTag("extract_toggle_preview_bg")
                ) {
                    Icon(
                        if (session.useDarkPreviewBg) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (session.useDarkPreviewBg) "Dark" else "Light", maxLines = 1)
                }
            }

            // Threshold Slider
            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Threshold", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(
                        "${(session.threshold * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = RobotoMonoFontFamily,
                        color = cs.primary
                    )
                }
                Slider(
                    value = session.threshold,
                    onValueChange = onThresholdChange,
                    valueRange = 0.05f..0.95f,
                    modifier = Modifier.testTag("extract_threshold_slider")
                )
            }

            // Contrast Slider
            Column {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Edge Contrast", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(
                        "${"%.1f".format(session.contrast)}×",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = RobotoMonoFontFamily,
                        color = cs.primary
                    )
                }
                Slider(
                    value = session.contrast,
                    onValueChange = onContrastChange,
                    valueRange = 0.6f..2.4f,
                    modifier = Modifier.testTag("extract_contrast_slider")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun GeminiInsightsCard(
    session: ExtractKolamSessionState
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.secondaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "AI Pattern Analysis",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = cs.onSurface
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.GridOn, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                        Text(
                            text = session.estimatedGrid.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = RobotoMonoFontFamily,
                            color = cs.onSurface
                        )
                    }
                }
                Surface(
                    color = cs.surfaceContainerHigh,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Symmetry: ${session.symmetry.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (session.colorPalette.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    session.colorPalette.forEach { hex ->
                        val swatchColor = remember(hex) {
                            runCatching { Color(hex.toColorInt()) }.getOrDefault(Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, cs.outlineVariant, CircleShape)
                        )
                    }
                    Text(
                        text = session.colorPalette.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = RobotoMonoFontFamily,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (session.extractionNotes.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.TipsAndUpdates,
                        contentDescription = null,
                        tint = cs.tertiary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = session.extractionNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MetadataEditorCard(
    session: ExtractKolamSessionState,
    tagInput: String,
    onTagInputChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onCategoryChange: (ExtractedKolamCategory) -> Unit,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        color = cs.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = "Details & Tags",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = cs.onSurface
            )

            OutlinedTextField(
                value = session.designName,
                onValueChange = onNameChange,
                label = { Text("Design Name") },
                placeholder = { Text("e.g., Lotus Sikku Kolam") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceContainerLowest,
                    unfocusedContainerColor = cs.surfaceContainerLowest
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extract_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    ExtractedKolamCategory.entries.forEach { cat ->
                        val selected = session.category == cat
                        FilterChip(
                            selected = selected,
                            onClick = { onCategoryChange(cat) },
                            label = { Text(cat.label, maxLines = 1) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.secondaryContainer,
                                selectedLabelColor = cs.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("extract_category_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tags",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
                if (session.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        session.tags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = { onRemoveTag(tag) },
                                label = { Text("#$tag", maxLines = 1) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove tag $tag",
                                        modifier = Modifier.size(InputChipDefaults.IconSize)
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = onTagInputChange,
                        placeholder = { Text("Add keyword (e.g., pongal)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onAddTag(tagInput) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cs.surfaceContainerLowest,
                            unfocusedContainerColor = cs.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("extract_tag_input")
                    )
                    IconButton(
                        onClick = { onAddTag(tagInput) },
                        enabled = tagInput.isNotBlank() && session.tags.size < 8,
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("extract_add_tag_button")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Add tag",
                            tint = if (tagInput.isNotBlank()) cs.onSecondaryContainer else cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
