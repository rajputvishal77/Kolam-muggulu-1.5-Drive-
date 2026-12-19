package com.example.ui.screens

import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.KolamJsonCodec
import com.example.engine.KolamDesign
import com.example.engine.PrastaramEngine
import com.example.ui.AppDestination
import com.example.ui.GalleryFilter
import com.example.ui.KolamViewModel
import com.example.ui.components.ExpressiveActionMenuItem
import com.example.ui.components.ExpressiveMenuGroupHeader
import com.example.ui.components.ExtractedKolamCard
import com.example.ui.components.KolamMiniPreviewCanvas
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3EmptyStateCard
import com.example.ui.theme.M3Motion
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.m3StaggeredEntrance

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GalleryScreen(
    viewModel: KolamViewModel,
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val designs by viewModel.filteredGalleryDesigns.collectAsStateWithLifecycle()
    val extractedDesigns by viewModel.filteredExtractedKolams.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val importInput by viewModel.importDialogInput.collectAsStateWithLifecycle()

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDarkTheme = LocalIsDarkTheme.current
    var renameTarget by remember { mutableStateOf<KolamDesign?>(null) }

    val cardPreviewBg = if (isDarkTheme) colorScheme.surfaceDim else colorScheme.surfaceContainerHighest
    val activeStrokePalette = settings.strokeColorsForSurface(cardPreviewBg)
    val activeDotColor = settings.dotColorForSurface(cardPreviewBg)
    val systemNavBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BackHandler(enabled = galleryState.selectionMode) {
        viewModel.clearGallerySelection()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Stitch Pill Search + Circular Import & Cloud Sync Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
            ) {
                OutlinedTextField(
                    value = galleryState.searchQuery,
                    onValueChange = { viewModel.setGallerySearch(it) },
                    placeholder = { Text("Search Kolam, Pulli formula…", style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (galleryState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.setGallerySearch("") },
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = colorScheme.surfaceContainerLow,
                        focusedBorderColor = colorScheme.primary.copy(alpha = 0.65f),
                        unfocusedBorderColor = colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gallery_search_input")
                )

                Surface(
                    onClick = { viewModel.openExtractKolamSheet() },
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .size(48.dp)
                        .m3SpringPress()
                        .testTag("gallery_extract_photo_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.DocumentScanner,
                            contentDescription = "Extract Kolam from photo",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = { viewModel.openImportDialog("") },
                    color = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .size(48.dp)
                        .m3SpringPress()
                        .testTag("gallery_import_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Import pattern",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                val isCloudBusy = cloudSyncState.isSigningIn || cloudSyncState.isSyncing || cloudSyncState.isRestoring
                Surface(
                    onClick = { viewModel.openCloudBackupSettings() },
                    color = if (cloudSyncState.isSignedIn) colorScheme.tertiaryContainer else colorScheme.secondaryContainer,
                    contentColor = if (cloudSyncState.isSignedIn) colorScheme.onTertiaryContainer else colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (cloudSyncState.isSignedIn) colorScheme.tertiary.copy(alpha = 0.45f) else colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .m3SpringPress()
                        .testTag("gallery_cloud_sync_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCloudBusy) {
                            LoadingIndicator(modifier = Modifier.size(22.dp))
                        } else {
                            Icon(
                                imageVector = if (cloudSyncState.isSignedIn) {
                                    Icons.Rounded.CloudDone
                                } else {
                                    Icons.Rounded.CloudUpload
                                },
                                contentDescription = if (cloudSyncState.isSignedIn) {
                                    "Google Drive backup connected"
                                } else {
                                    "Open Google Drive backup"
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Stitch Horizontal Pill Filter Chips + Selection Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                GalleryFilter.entries.forEachIndexed { idx, filter ->
                    val isSelected = galleryState.filter == filter
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "gallery_filter_bg_$idx"
                    )
                    val pillFg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                        animationSpec = motionScheme.fastEffectsSpec(),
                        label = "gallery_filter_fg_$idx"
                    )
                    Surface(
                        color = pillBg,
                        contentColor = pillFg,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) colorScheme.primary.copy(alpha = 0.40f) else colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .m3SpringPress()
                            .clip(CircleShape)
                            .clickable { viewModel.setGalleryFilter(filter) }
                            .testTag("gallery_filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (galleryState.filter != GalleryFilter.EXTRACTED) {
                    FilterChip(
                        selected = galleryState.selectionMode,
                        onClick = { viewModel.toggleGallerySelectionMode() },
                        shape = CircleShape,
                        label = {
                            Text(
                                text = if (galleryState.selectionMode) "${galleryState.selectedIds.size} Selected" else "Select",
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = colorScheme.surfaceContainer,
                            selectedContainerColor = colorScheme.secondaryContainer,
                            selectedLabelColor = colorScheme.onSecondaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = galleryState.selectionMode,
                            borderColor = colorScheme.outlineVariant,
                            selectedBorderColor = colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.testTag("gallery_select_mode_toggle")
                    )
                }
            }

            // Bulk Selection Action Bar
            AnimatedVisibility(
                visible = galleryState.selectionMode,
                enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                exit = M3Motion.panelExit(motionScheme, Alignment.Top)
            ) {
                Surface(
                    color = colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        TextButton(onClick = { viewModel.selectAllGallery() }) {
                            Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Select All", maxLines = 1)
                        }
                        TextButton(onClick = { viewModel.clearGallerySelection() }) {
                            Text("Clear", color = colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        TextButton(
                            enabled = galleryState.selectedIds.isNotEmpty(),
                            onClick = { viewModel.bulkDuplicateSelected() }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Duplicate", maxLines = 1)
                        }
                        TextButton(
                            enabled = galleryState.selectedIds.isNotEmpty(),
                            onClick = { viewModel.bulkDeleteSelected() }
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = colorScheme.error, maxLines = 1)
                        }
                    }
                }
            }

            if (galleryState.filter == GalleryFilter.EXTRACTED) {
                if (extractedDesigns.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            M3EmptyStateCard(
                                icon = Icons.Rounded.DocumentScanner,
                                title = "No extracted Kolams yet",
                                subtitle = "Snap or upload any Kolam photo to isolate its chalk lines, detect dot grids, and trace or project in AR."
                            )
                            Button(
                                onClick = { viewModel.openExtractKolamSheet() },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("gallery_empty_extract_button")
                            ) {
                                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Extract from Photo")
                            }
                        }
                    }
                } else {
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(164.dp),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 8.dp,
                            bottom = systemNavBottom + bottomNavInsetPadding.calculateBottomPadding() + 84.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("gallery_extracted_grid")
                    ) {
                        itemsIndexed(extractedDesigns, key = { _, item -> item.id }) { idx, item ->
                            val previewHeight = if (idx % 3 == 1) 172.dp else 148.dp
                            ExtractedKolamCard(
                                item = item,
                                previewHeight = previewHeight,
                                showArAction = settings.enable3dFeatures,
                                onStepByStep = { viewModel.openExtractedKolamInStepByStep(item) },
                                onEditDesign = { viewModel.editExtractedKolamInDraw(item) },
                                onProjectInAr = { viewModel.projectExtractedKolamInAr(item) },
                                onDelete = { viewModel.deleteExtractedKolam(item) },
                                modifier = Modifier.m3StaggeredEntrance(idx)
                            )
                        }
                    }
                }
            } else if (designs.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    M3EmptyStateCard(
                        icon = Icons.Rounded.Draw,
                        title = "No matching Kolam designs",
                        subtitle = "Save a creation from Draw or import a shared Kolam link."
                    )
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(164.dp),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 8.dp,
                        bottom = systemNavBottom + bottomNavInsetPadding.calculateBottomPadding() + 84.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("gallery_staggered_grid")
                ) {
                    itemsIndexed(designs, key = { _, item -> item.id }) { idx, item ->
                        val isSelected = item.id in galleryState.selectedIds
                        val previewHeight = if (idx % 3 == 1) 186.dp else 148.dp
                        GalleryKolamCard(
                            design = item,
                            previewHeight = previewHeight,
                            previewBg = cardPreviewBg,
                            selectionMode = galleryState.selectionMode,
                            selected = isSelected,
                            showDots = settings.showDots,
                            dotShape = settings.dotShape,
                            paletteColors = activeStrokePalette,
                            dotColor = activeDotColor,
                            overrideBrushColor = settings.brushColorForSurface(cardPreviewBg, item.brushColorHex),
                            onCardClick = {
                                if (galleryState.selectionMode) {
                                    viewModel.toggleGalleryItemSelected(item.id)
                                } else {
                                    viewModel.loadDesignIntoStudio(item, AppDestination.LEARN)
                                }
                            },
                            onCardLongClick = {
                                if (!galleryState.selectionMode) {
                                    viewModel.toggleGallerySelectionMode(item.id)
                                }
                            },
                            onOpenLearn = { viewModel.loadDesignIntoStudio(item, AppDestination.LEARN) },
                            onEditDraw = { viewModel.loadDesignIntoStudio(item, AppDestination.DRAW) },
                            showArAction = settings.enable3dFeatures,
                            onPreviewAr = { viewModel.loadDesignIntoStudio(item, AppDestination.AR) },
                            onRename = { renameTarget = item },
                            onDuplicate = { viewModel.duplicateDesign(item) },
                            onSaveToExplore = { viewModel.saveDesignToExplore(item) },
                            onShare = {
                                viewModel.loadDesignIntoStudio(item, AppDestination.GALLERY)
                                viewModel.setShowShareSheet(true)
                            },
                            onDelete = { viewModel.deleteDesign(item) },
                            onToggleFavorite = { viewModel.toggleDesignFavorite(item) },
                            modifier = Modifier.m3StaggeredEntrance(idx)
                        )
                    }
                }
            }
        }

        val onExtractedTab = galleryState.filter == GalleryFilter.EXTRACTED
        ExtendedFloatingActionButton(
            onClick = {
                if (onExtractedTab) viewModel.openExtractKolamSheet()
                else viewModel.selectTab(AppDestination.DRAW)
            },
            icon = {
                Icon(
                    if (onExtractedTab) Icons.Rounded.DocumentScanner else Icons.Rounded.Draw,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    if (onExtractedTab) "Extract Photo" else "Draw Kolam",
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = systemNavBottom + bottomNavInsetPadding.calculateBottomPadding() + 14.dp, end = 16.dp)
                .m3SpringPress()
                .testTag(if (onExtractedTab) "gallery_extract_fab" else "gallery_draw_fab")
        )
    }

    renameTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = colorScheme.surfaceContainerHigh,
            title = { Text("Rename Design", color = colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameDesign(target.id, text)
                        renameTarget = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    importInput?.let { currentInput ->
        ImportPatternDialog(
            initialPayload = currentInput,
            paletteColors = activeStrokePalette,
            dotColor = activeDotColor,
            onDismiss = { viewModel.closeImportDialog() },
            onSaveImported = { parsed -> viewModel.saveImportedPattern(parsed) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GalleryKolamCard(
    design: KolamDesign,
    previewHeight: Dp,
    previewBg: Color,
    selectionMode: Boolean,
    selected: Boolean,
    showDots: Boolean,
    dotShape: com.example.engine.DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    overrideBrushColor: Color,
    onCardClick: () -> Unit,
    onCardLongClick: () -> Unit,
    onOpenLearn: () -> Unit,
    onEditDraw: () -> Unit,
    showArAction: Boolean = true,
    onPreviewAr: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onSaveToExplore: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }
    val geom = rememberCachedGalleryGeometry(design)
    val cardShape = RoundedCornerShape(24.dp)

    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow),
        shape = cardShape,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.85f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .m3SpringPress()
            .clip(cardShape)
            .combinedClickable(
                onClick = onCardClick,
                onLongClick = onCardLongClick
            )
            .testTag("gallery_card_${design.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .background(previewBg)
            ) {
                KolamMiniPreviewCanvas(
                    design = design,
                    showDots = showDots,
                    dotShape = dotShape,
                    paletteColors = paletteColors,
                    dotColor = dotColor,
                    overrideBrushColor = overrideBrushColor,
                    precomputedGeometry = geom,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                )

                if (selectionMode) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (selected) "Selected" else "Not selected",
                        tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(22.dp)
                    )
                } else {
                    Surface(
                        onClick = onToggleFavorite,
                        color = colorScheme.surfaceContainer.copy(alpha = 0.90f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.70f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (design.isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = design.name,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More actions",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenuPopup(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            // Group 0: Studio Modes
                            val studioCount = if (showArAction) 3 else 2
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 0, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Open In")
                                ExpressiveActionMenuItem(
                                    title = "Open in Learn",
                                    index = 0,
                                    count = studioCount,
                                    leadingIcon = Icons.Rounded.PlayArrow,
                                    onClick = { menuExpanded = false; onOpenLearn() }
                                )
                                ExpressiveActionMenuItem(
                                    title = "Edit in Draw",
                                    index = 1,
                                    count = studioCount,
                                    leadingIcon = Icons.Rounded.Edit,
                                    onClick = { menuExpanded = false; onEditDraw() }
                                )
                                if (showArAction) {
                                    ExpressiveActionMenuItem(
                                        title = "Preview in AR",
                                        index = 2,
                                        count = studioCount,
                                        leadingIcon = Icons.Rounded.ViewInAr,
                                        onClick = { menuExpanded = false; onPreviewAr() }
                                    )
                                }
                            }

                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                            // Group 1: Share & Organize
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 1, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveMenuGroupHeader("Organize")
                                ExpressiveActionMenuItem(
                                    title = "Save to Explore",
                                    index = 0,
                                    count = 4,
                                    leadingIcon = Icons.Rounded.Explore,
                                    onClick = { menuExpanded = false; onSaveToExplore() }
                                )
                                ExpressiveActionMenuItem(
                                    title = "Share",
                                    index = 1,
                                    count = 4,
                                    leadingIcon = Icons.Rounded.Share,
                                    onClick = { menuExpanded = false; onShare() }
                                )
                                ExpressiveActionMenuItem(
                                    title = "Rename",
                                    index = 2,
                                    count = 4,
                                    leadingIcon = Icons.Rounded.Edit,
                                    onClick = { menuExpanded = false; onRename() }
                                )
                                ExpressiveActionMenuItem(
                                    title = "Duplicate",
                                    index = 3,
                                    count = 4,
                                    leadingIcon = Icons.Rounded.ContentCopy,
                                    onClick = { menuExpanded = false; onDuplicate() }
                                )
                            }

                            Spacer(Modifier.height(MenuDefaults.GroupSpacing))

                            // Group 2: Destructive
                            DropdownMenuGroup(
                                shapes = MenuDefaults.groupShape(index = 2, count = 3),
                                containerColor = MenuDefaults.groupStandardContainerColor
                            ) {
                                ExpressiveActionMenuItem(
                                    title = "Delete",
                                    index = 0,
                                    count = 1,
                                    leadingIcon = Icons.Rounded.Delete,
                                    isDestructive = true,
                                    onClick = { menuExpanded = false; onDelete() }
                                )
                            }
                        }
                    }
                }

                // Stitch Emerald Monospace Pulli Badge
                val badgeText = if (design.hideAutoWeave && geom.markerStrokeMetrics.isNotEmpty()) {
                    buildString {
                        append("${geom.markerStrokeMetrics.size} Strokes")
                        if (design.dots.isNotEmpty()) append(" · ${design.dots.size} Pulli")
                    }
                } else {
                    "${design.dots.size} Pulli · ${design.formula}"
                }
                Surface(
                    color = colorScheme.tertiaryContainer,
                    contentColor = colorScheme.onTertiaryContainer,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        fontFamily = RobotoMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ImportPatternDialog(
    initialPayload: String,
    paletteColors: List<Color>,
    dotColor: Color,
    onDismiss: () -> Unit,
    onSaveImported: (KolamDesign) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var rawText by remember(initialPayload) { mutableStateOf(initialPayload) }
    val parsedDesign = remember(rawText) { KolamJsonCodec.parseImportPayload(rawText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                "Import Kolam Pattern",
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Paste kolamstudio:// link, #kolam=…, or JSON") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_pattern_input")
                )

                if (parsedDesign != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            OrionThumbnailContainer(
                                size = 72.dp,
                                containerColor = colorScheme.surfaceContainerLowest
                            ) {
                                KolamMiniPreviewCanvas(
                                    design = parsedDesign,
                                    paletteColors = paletteColors,
                                    dotColor = dotColor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(parsedDesign.name, style = MaterialTheme.typography.titleSmallEmphasized, color = colorScheme.onSurface)
                                Text(
                                    "${parsedDesign.formula} · ${parsedDesign.dots.size} Pulli",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (rawText.isNotBlank()) {
                    Text(
                        text = "Invalid pattern payload. Paste valid Kolam JSON or deep link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsedDesign != null,
                shapes = ButtonDefaults.shapes(),
                onClick = { parsedDesign?.let(onSaveImported) }
            ) {
                Text("Save & Open")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes()
            ) {
                Text("Cancel")
            }
        }
    )
}

private val galleryGeometryCache = LruCache<String, com.example.engine.KolamGeometry>(96)

@Composable
private fun rememberCachedGalleryGeometry(design: KolamDesign): com.example.engine.KolamGeometry {
    val cacheKey = remember(
        design.id,
        design.updatedAt,
        design.dots.size,
        design.openGates,
        design.curvature,
        design.loopRadius,
        design.vertexOffsets,
        design.markerStrokes.size,
        design.hideAutoWeave
    ) {
        buildString(64) {
            append(design.id).append('|')
            append(design.updatedAt).append('|')
            append(design.dots.size).append('|')
            append(design.openGates.hashCode()).append('|')
            append(design.curvature).append('|')
            append(design.loopRadius).append('|')
            append(design.vertexOffsets.hashCode()).append('|')
            append(design.markerStrokes.size).append('|')
            append(design.hideAutoWeave)
        }
    }
    return remember(cacheKey) {
        galleryGeometryCache.get(cacheKey) ?: PrastaramEngine.analyzeGeometry(design).also {
            galleryGeometryCache.put(cacheKey, it)
        }
    }
}

