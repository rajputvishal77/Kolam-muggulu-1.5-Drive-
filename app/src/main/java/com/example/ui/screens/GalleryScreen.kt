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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.components.KolamMiniPreviewCanvas
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3EmptyStateCard
import com.example.ui.theme.M3Motion
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.m3StaggeredEntrance
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GalleryScreen(
    viewModel: KolamViewModel,
    bottomNavInsetPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val designs by viewModel.filteredGalleryDesigns.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val importInput by viewModel.importDialogInput.collectAsStateWithLifecycle()

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDarkTheme = LocalIsDarkTheme.current
    var renameTarget by remember { mutableStateOf<KolamDesign?>(null) }

    val cardPreviewBg = if (isDarkTheme) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainerHighest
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
        Column(modifier = Modifier.fillMaxSize()) {
            // Search + Import Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = galleryState.searchQuery,
                    onValueChange = { viewModel.setGallerySearch(it) },
                    placeholder = { Text("Search Kolam or formula…", style = MaterialTheme.typography.bodySmall) },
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
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gallery_search_input")
                )

                FilledTonalButton(
                    onClick = { viewModel.openImportDialog("") },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier
                        .m3SpringPress()
                        .testTag("gallery_import_button")
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = "Import pattern",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Import", style = MaterialTheme.typography.labelLargeEmphasized)
                }

                val isCloudBusy = cloudSyncState.isSigningIn || cloudSyncState.isSyncing || cloudSyncState.isRestoring
                FilledTonalIconButton(
                    onClick = { viewModel.openCloudBackupSettings() },
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (cloudSyncState.isSignedIn) {
                            colorScheme.primaryContainer
                        } else {
                            colorScheme.secondaryContainer
                        },
                        contentColor = if (cloudSyncState.isSignedIn) {
                            colorScheme.onPrimaryContainer
                        } else {
                            colorScheme.onSecondaryContainer
                        }
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .m3SpringPress()
                        .testTag("gallery_cloud_sync_button")
                ) {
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

            // Expressive Segmented Filter Row + Selection Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                val filters = GalleryFilter.entries
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    filters.forEachIndexed { idx, filter ->
                        val isSelected = galleryState.filter == filter
                        val segShape = rememberAnimatedSegmentedHorizontalShape(
                            index = idx,
                            count = filters.size,
                            selected = isSelected
                        )
                        val segBg by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainer,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "gallery_filter_bg_$idx"
                        )
                        val segFg by animateColorAsState(
                            targetValue = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            animationSpec = motionScheme.fastEffectsSpec(),
                            label = "gallery_filter_fg_$idx"
                        )
                        Surface(
                            color = segBg,
                            contentColor = segFg,
                            shape = segShape,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .m3SpringPress()
                                .clip(segShape)
                                .clickable { viewModel.setGalleryFilter(filter) }
                                .testTag("gallery_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = if (isSelected) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                FilterChip(
                    selected = galleryState.selectionMode,
                    onClick = { viewModel.toggleGallerySelectionMode() },
                    label = {
                        Text(
                            text = if (galleryState.selectionMode) "${galleryState.selectedIds.size} Selected" else "Select",
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colorScheme.surfaceContainer,
                        selectedContainerColor = colorScheme.primaryContainer,
                        selectedLabelColor = colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("gallery_select_mode_toggle")
                )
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

            if (designs.isEmpty()) {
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
                        val previewHeight = if (idx % 3 == 0) 172.dp else 142.dp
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

        ExtendedFloatingActionButton(
            onClick = { viewModel.selectTab(AppDestination.DRAW) },
            icon = { Icon(Icons.Rounded.Draw, contentDescription = null) },
            text = { Text("Draw Kolam", style = MaterialTheme.typography.labelLargeEmphasized) },
            shape = RoundedCornerShape(20.dp),
            containerColor = colorScheme.primary,
            contentColor = colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = systemNavBottom + bottomNavInsetPadding.calculateBottomPadding() + 14.dp, end = 16.dp)
                .m3SpringPress()
                .testTag("gallery_draw_fab")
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
    val cardShape = RoundedCornerShape(20.dp)

    Card(
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainer),
        shape = cardShape,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.65f)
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
        Column {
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
                        .padding(10.dp)
                )

                if (selectionMode) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (selected) "Selected" else "Not selected",
                        tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(22.dp)
                    )
                } else {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (design.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (design.isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    color = colorScheme.surfaceContainerLowest.copy(alpha = 0.90f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = design.formula,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = design.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (design.hideAutoWeave && geom.markerStrokeMetrics.isNotEmpty()) {
                            buildString {
                                append("${geom.markerStrokeMetrics.size} Strokes")
                                if (design.dots.isNotEmpty()) append(" · ${design.dots.size} Pulli")
                            }
                        } else {
                            "${design.dots.size} Pulli · ${geom.loopCount} Loop${if (geom.loopCount == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More actions",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open in Learn", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, tint = colorScheme.primary) },
                            onClick = { menuExpanded = false; onOpenLearn() }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit in Draw", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colorScheme.onSurface) },
                            onClick = { menuExpanded = false; onEditDraw() }
                        )
                        if (showArAction) {
                            DropdownMenuItem(
                                text = { Text("Preview in AR", color = colorScheme.onSurface) },
                                leadingIcon = { Icon(Icons.Rounded.ViewInAr, null, tint = colorScheme.onSurface) },
                                onClick = { menuExpanded = false; onPreviewAr() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Save to Explore", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Explore, null, tint = colorScheme.primary) },
                            onClick = { menuExpanded = false; onSaveToExplore() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = colorScheme.onSurface) },
                            onClick = { menuExpanded = false; onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = colorScheme.onSurface) },
                            onClick = { menuExpanded = false; onRename() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate", color = colorScheme.onSurface) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = colorScheme.onSurface) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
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

