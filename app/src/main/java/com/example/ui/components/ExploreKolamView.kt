package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.export.KolamRendererBitmap
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AppSettings
import com.example.data.CameraCaptureHelper
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreBatchImportPreview
import com.example.data.ExploreImportPreview
import com.example.data.ExploreThumbnailCache
import com.example.data.ExploreUploadStore
import com.example.data.PhotoShareHelper
import com.example.engine.DotShape
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dViewMode
import com.example.engine.PresetKolamLibrary
import com.example.engine.Pure3dIsolationMode
import com.example.engine.Pure3dMeshData
import com.example.engine.Pure3dReconstructionResult
import com.example.engine.computeCenteredHeroFrameDp
import com.example.engine.computeKolamDotsAspectRatio
import com.example.engine.formatAspectRatioLabel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.KolamStudioTheme
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.M3EmptyStateCard
import com.example.ui.theme.M3IconBadge
import com.example.ui.theme.M3Motion
import com.example.ui.theme.m3SpringPress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun ExploreKolamSection(
    entries: List<ExploreKolamEntry>,
    isLoading: Boolean,
    isImporting: Boolean = false,
    settings: AppSettings,
    topPadding: PaddingValues,
    bottomPadding: PaddingValues,
    openUploadChooserNonce: Int = 0,
    onSelectEntry: (ExploreKolamEntry) -> Unit,
    onOpenInDraw: (ExploreKolamEntry, String?) -> Unit = { entry, _ -> onSelectEntry(entry) },
    onPlaceInAr: (ExploreKolamEntry, String?, Gadapa3dViewMode?, Gadapa3dGeometryType?, Float?) -> Unit = { entry, _, _, _, _ -> onSelectEntry(entry) },
    onImportFromUri: (uri: Uri, sourceType: ExploreUploadSource, title: String, category: ExploreCategory, skipAutoWatermark: Boolean, onFinished: (Boolean) -> Unit) -> Unit = { _, _, _, _, _, done -> done(false) },
    onImportBatchFromUris: (uris: List<Uri>, sourceType: ExploreUploadSource, albumPrefix: String, category: ExploreCategory, onFinished: (Boolean) -> Unit) -> Unit = { _, _, _, _, done -> done(false) },
    onSave3dArea: (title: String, viewMode: Gadapa3dViewMode, category: ExploreCategory, croppedBitmap: Bitmap, geometryType: Gadapa3dGeometryType, reliefDepth: Float, onFinished: (Boolean) -> Unit) -> Unit = { _, _, _, _, _, _, done -> done(false) },
    onSavePure3dModel: (
        title: String,
        category: ExploreCategory,
        isolatedBitmap: Bitmap,
        rawBitmap: Bitmap,
        meshData: Pure3dMeshData,
        isolationMode: Pure3dIsolationMode,
        depthScale: Float,
        onFinished: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, done -> done(false) },
    onUpdateExplorePhoto: (entry: ExploreKolamEntry, editedBitmap: Bitmap, onFinished: (ExploreKolamEntry?) -> Unit) -> Unit = { _, _, done -> done(null) },
    onDeleteUpload: (ExploreKolamEntry) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    var selectedCategory by remember { mutableStateOf(ExploreCategory.ALL) }
    var carouselFilter by remember { mutableStateOf(ExploreCarouselFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAllTraditional by remember { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var showPure3dSourceChooser by remember { mutableStateOf(false) }
    var showPure3dArScanner by remember { mutableStateOf(false) }
    var inspectingUri by remember { mutableStateOf(false) }
    var pendingImportPreview by remember { mutableStateOf<ExploreImportPreview?>(null) }
    var pendingBatchPreview by remember { mutableStateOf<ExploreBatchImportPreview?>(null) }
    var pendingPure3dPhotoSource by remember { mutableStateOf<Pair<Bitmap, String>?>(null) }
    var pendingPure3dSaveResult by remember { mutableStateOf<Triple<Pure3dReconstructionResult, Pure3dIsolationMode, String>?>(null) }
    var activeActionEntry by remember { mutableStateOf<ExploreKolamEntry?>(null) }
    var viewingPhotoEntry by remember { mutableStateOf<ExploreKolamEntry?>(null) }
    var viewingPure3dEntry by remember { mutableStateOf<ExploreKolamEntry?>(null) }
    var editingImportPreview by remember { mutableStateOf<ExploreImportPreview?>(null) }
    var editingExploreEntry by remember { mutableStateOf<ExploreKolamEntry?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPure3dCameraUri by remember { mutableStateOf<Uri?>(null) }

    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }

    val enable3dFeatures = settings.enable3dFeatures

    LaunchedEffect(enable3dFeatures) {
        if (!enable3dFeatures) {
            if (carouselFilter == ExploreCarouselFilter.SCAN_3D) {
                carouselFilter = ExploreCarouselFilter.ALL
            }
            showPure3dSourceChooser = false
            showPure3dArScanner = false
            pendingPure3dPhotoSource = null
            pendingPure3dSaveResult = null
            viewingPure3dEntry = null
        }
    }

    LaunchedEffect(openUploadChooserNonce) {
        if (openUploadChooserNonce > 0) {
            fabMenuExpanded = true
        }
    }

    fun handleEntryClick(entry: ExploreKolamEntry) {
        when {
            enable3dFeatures && entry.isPure3dModel -> viewingPure3dEntry = entry
            entry.localImagePath != null -> viewingPhotoEntry = entry
            else -> activeActionEntry = entry
        }
    }

    fun handlePickedUri(uri: Uri?, sourceType: ExploreUploadSource) {
        if (uri == null) return
        inspectingUri = true
        scope.launch {
            val preview = withContext(Dispatchers.IO) {
                ExploreUploadStore.inspectUri(context, uri, sourceType)
            }
            inspectingUri = false
            if (preview.errorMessage != null) {
                onShowMessage(preview.errorMessage)
            } else {
                pendingImportPreview = preview
            }
        }
    }

    fun handlePickedMultipleUris(uris: List<Uri>, sourceType: ExploreUploadSource) {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            handlePickedUri(uris.first(), sourceType)
            return
        }
        inspectingUri = true
        scope.launch {
            val batch = withContext(Dispatchers.IO) {
                ExploreUploadStore.inspectBatchUris(context, uris, sourceType)
            }
            inspectingUri = false
            pendingBatchPreview = batch
        }
    }

    // Direct device camera photo capture via FileProvider + ActivityResultContracts.TakePicture
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (saved && capturedUri != null) {
            handlePickedUri(capturedUri, ExploreUploadSource.CAMERA)
        }
    }

    fun startCameraCapture() {
        runCatching {
            val (uri, _) = CameraCaptureHelper.createCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            pendingCameraUri = null
            onShowMessage("Could not launch camera on this device")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCameraCapture()
        } else {
            onShowMessage("Camera permission is needed to take a photo")
        }
    }

    val launchCameraCapture: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Zero-permission Android Photo Picker supporting Google Photos albums & multi-select
    val googlePhotosAlbumLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        handlePickedMultipleUris(uris, ExploreUploadSource.GOOGLE_PHOTOS)
    }

    // Zero-permission SAF document picker for Phone Files (images, JSON, or custom Kolam files)
    val phoneFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        handlePickedUri(uri, ExploreUploadSource.PHONE_FILE)
    }

    val launchAlbumPicker: () -> Unit = {
        runCatching {
            googlePhotosAlbumLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            onShowMessage("Could not open Google Photos & Gallery on this device")
        }
    }

    val launchFilesPicker: () -> Unit = {
        runCatching {
            phoneFilesLauncher.launch(
                arrayOf("image/*", "application/json", "text/plain", "*/*")
            )
        }.onFailure {
            onShowMessage("Could not open Phone Files on this device")
        }
    }

    // Single-photo decoder for Pure 3D Scan (Photo -> Pure 3D Model)
    fun openSinglePhotoForPure3d(uri: Uri?) {
        if (uri == null) return
        inspectingUri = true
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                val bmp = Explore3dAreaStore.decodeOrientedBitmapFromUri(context, uri)
                val name = ExploreUploadStore.resolveDisplayName(context, uri)
                bmp?.let { it to name }
            }
            inspectingUri = false
            if (decoded == null) {
                onShowMessage("Could not open photo")
            } else {
                pendingPure3dPhotoSource = decoded
            }
        }
    }

    val pure3dSingleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            openSinglePhotoForPure3d(uri)
        }
    }

    // Single-photo Camera launcher for Pure 3D Scan
    val pure3dTakePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val capturedUri = pendingPure3dCameraUri
        pendingPure3dCameraUri = null
        if (saved && capturedUri != null) {
            openSinglePhotoForPure3d(capturedUri)
        }
    }

    fun startPure3dSingleCameraCapture() {
        runCatching {
            val (uri, _) = CameraCaptureHelper.createCaptureUri(context)
            pendingPure3dCameraUri = uri
            pure3dTakePictureLauncher.launch(uri)
        }.onFailure {
            pendingPure3dCameraUri = null
            onShowMessage("Could not launch camera on this device")
        }
    }

    val pure3dCameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startPure3dSingleCameraCapture()
        } else {
            onShowMessage("Camera permission is needed to capture a photo")
        }
    }

    val launchPure3dSingleCamera: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startPure3dSingleCameraCapture()
        } else {
            pure3dCameraPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Single-photo PickVisualMedia launcher for Pure 3D Scan
    val pure3dSinglePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        openSinglePhotoForPure3d(uri)
    }

    val launchPure3dSingleGallery: () -> Unit = {
        runCatching {
            pure3dSinglePhotoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            onShowMessage("Could not open Google Photos on this device")
        }
    }

    val uniqueEntries = remember(entries, enable3dFeatures) {
        entries
            .distinctBy { it.id }
            .filter { enable3dFeatures || !it.isPure3dModel }
    }
    val uploadedEntries = remember(uniqueEntries) {
        uniqueEntries.filter { it.isUserUploaded || it.is3dGadapaArea || it.isPure3dModel || it.localImagePath != null }
    }
    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase() }
    val matchesSearch: (ExploreKolamEntry) -> Boolean = remember(normalizedQuery) {
        { entry ->
            normalizedQuery.isEmpty() ||
                entry.title.lowercase().contains(normalizedQuery) ||
                entry.subtitle.lowercase().contains(normalizedQuery) ||
                entry.category.label.lowercase().contains(normalizedQuery) ||
                entry.complexityLabel.lowercase().contains(normalizedQuery) ||
                entry.design.formula.lowercase().contains(normalizedQuery)
        }
    }
    val carouselCounts = remember(uploadedEntries) {
        mapOf(
            ExploreCarouselFilter.ALL to uploadedEntries.size,
            ExploreCarouselFilter.CAMERA to uploadedEntries.count { it.sourceType == ExploreUploadSource.CAMERA },
            ExploreCarouselFilter.IMPORTED to uploadedEntries.count {
                it.sourceType == ExploreUploadSource.GOOGLE_PHOTOS ||
                    it.sourceType == ExploreUploadSource.PHOTO_ALBUM ||
                    it.sourceType == ExploreUploadSource.PHONE_FILE ||
                    it.sourceType == ExploreUploadSource.DRAW_STUDIO
            },
            ExploreCarouselFilter.SCAN_3D to uploadedEntries.count { it.isPure3dModel }
        )
    }
    val carouselEntries = remember(uploadedEntries, carouselFilter, normalizedQuery) {
        val base = when (carouselFilter) {
            ExploreCarouselFilter.ALL -> uploadedEntries
            ExploreCarouselFilter.CAMERA -> uploadedEntries.filter { it.sourceType == ExploreUploadSource.CAMERA }
            ExploreCarouselFilter.IMPORTED -> uploadedEntries.filter {
                it.sourceType == ExploreUploadSource.GOOGLE_PHOTOS ||
                    it.sourceType == ExploreUploadSource.PHOTO_ALBUM ||
                    it.sourceType == ExploreUploadSource.PHONE_FILE ||
                    it.sourceType == ExploreUploadSource.DRAW_STUDIO
            }
            ExploreCarouselFilter.SCAN_3D -> uploadedEntries.filter { it.isPure3dModel }
        }
        if (normalizedQuery.isEmpty()) base else base.filter(matchesSearch)
    }
    val gadapaHeroEntries = remember(uniqueEntries, normalizedQuery) {
        val base = uniqueEntries
            .filter { it.category == ExploreCategory.GADAPA && !it.is3dGadapaArea }
            .sortedWith(
                compareByDescending<ExploreKolamEntry> { it.localImagePath != null }
                    .thenByDescending { it.createdAtMs }
            )
        if (normalizedQuery.isEmpty()) base else base.filter(matchesSearch)
    }
    val initialAspectRatios = remember(uploadedEntries, gadapaHeroEntries) {
        buildMap {
            for (entry in uploadedEntries) {
                val cached = ExploreThumbnailCache.getCachedAspectRatio(entry.localImagePath)
                if (cached != null) put(entry.id, cached)
            }
            for (entry in gadapaHeroEntries) {
                if (entry.id !in this) {
                    val cached = ExploreThumbnailCache.getCachedAspectRatio(entry.localImagePath)
                    if (cached != null) put(entry.id, cached)
                }
            }
        }
    }
    val entryAspectRatios by produceState<Map<String, Float>>(
        initialValue = initialAspectRatios,
        key1 = uploadedEntries,
        key2 = gadapaHeroEntries
    ) {
        val candidates = (uploadedEntries + gadapaHeroEntries).distinctBy { it.id }
        if (candidates.all { it.id in value }) return@produceState
        value = withContext(Dispatchers.IO) {
            candidates.associate { entry ->
                val ratio = entry.localImagePath?.let { path ->
                    ExploreThumbnailCache.loadAspectRatio(path)
                } ?: computeKolamDotsAspectRatio(entry.design, defaultVerticalRatio = 0.75f)
                entry.id to ratio
            }
        }
    }
    val filtered = remember(uniqueEntries, selectedCategory) {
        when (selectedCategory) {
            ExploreCategory.ALL -> uniqueEntries
            ExploreCategory.IMPORTED -> uniqueEntries.filter {
                it.isUserUploaded || it.is3dGadapaArea || it.isPure3dModel || it.category == ExploreCategory.IMPORTED
            }
            else -> uniqueEntries.filter { it.category == selectedCategory }
        }
    }
    val gridLibraryEntries = remember(filtered, uniqueEntries, showAllTraditional, normalizedQuery) {
        val base = if (showAllTraditional) uniqueEntries else filtered
        if (normalizedQuery.isEmpty()) base else base.filter(matchesSearch)
    }

    val previewSurface = scheme.surfaceContainerLowest
    val paletteColors = settings.strokeColorsForSurface(previewSurface)
    val dotColor = settings.dotColorForSurface(previewSurface)
    val layoutDirection = LocalLayoutDirection.current
    val navBarInsets = WindowInsets.navigationBars.asPaddingValues()
    val systemNavBottom = navBarInsets.calculateBottomPadding()
    val systemNavStart = navBarInsets.calculateStartPadding(layoutDirection)
    val systemNavEnd = navBarInsets.calculateEndPadding(layoutDirection)

    if (isLoading && entries.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .background(scheme.surface)
                .padding(topPadding)
                .padding(bottomPadding)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularWavyProgressIndicator(color = scheme.primary)
                Text(
                    text = "Loading Kolam, Gadapa & Rangoli designs…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val gridCacheWindow = remember { LazyLayoutCacheWindow(ahead = 360.dp, behind = 240.dp) }
    val gridState = rememberLazyGridState(cacheWindow = gridCacheWindow)

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            state = gridState,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = 16.dp + systemNavStart,
                end = 16.dp + systemNavEnd,
                top = topPadding.calculateTopPadding() + 4.dp,
                bottom = systemNavBottom + bottomPadding.calculateBottomPadding() + 132.dp
            ),
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surface)
                .testTag("learn_explore_scroll")
        ) {
            // 0. Expressive Search Bar
            item(key = "explore_search_bar", span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = {
                        Text(
                            text = if (enable3dFeatures) {
                                "Search Kolam, Pulli formula, or 3D scans…"
                            } else {
                                "Search Kolam, Pulli formula, or photos…"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search Explore designs",
                            tint = scheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("explore_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedBorderColor = scheme.primary.copy(alpha = 0.7f),
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input")
                )
            }

            // 1. Phone Captures & Imports Carousel (M3E HorizontalMultiBrowseCarousel + M3 ChipSamples.kt Chips)
            item(key = "explore_m3e_phone_import_carousel", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.Collections,
                            polygon = MaterialShapes.Cookie6Sided,
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone & Imported Carousel",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface
                            )
                            Text(
                                text = if (uploadedEntries.isEmpty()) {
                                    if (enable3dFeatures) {
                                        "Scan a pure 3D model, take a photo, or import from Google Photos"
                                    } else {
                                        "Take a photo or import from Google Photos"
                                    }
                                } else {
                                    "${carouselEntries.size} of ${uploadedEntries.size} on phone · swipe to browse"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Material 3 FilterChip strip for Carousel items (All / Camera / Imported / optional 3D Scan)
                    if (uploadedEntries.isNotEmpty()) {
                        val visibleFilters = remember(enable3dFeatures) {
                            if (enable3dFeatures) {
                                ExploreCarouselFilter.entries
                            } else {
                                ExploreCarouselFilter.entries.filter { it != ExploreCarouselFilter.SCAN_3D }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("explore_carousel_filter_chips")
                        ) {
                            visibleFilters.forEach { filterOption ->
                                val selected = carouselFilter == filterOption
                                val filterCount = carouselCounts[filterOption] ?: 0
                                val labelText = if (filterCount > 0) {
                                    "${filterOption.label} ($filterCount)"
                                } else {
                                    filterOption.label
                                }
                                val filterIcon = when (filterOption) {
                                    ExploreCarouselFilter.ALL -> Icons.Rounded.Collections
                                    ExploreCarouselFilter.CAMERA -> Icons.Rounded.CameraAlt
                                    ExploreCarouselFilter.IMPORTED -> Icons.Rounded.PhotoLibrary
                                    ExploreCarouselFilter.SCAN_3D -> Icons.Rounded.ViewInAr
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { carouselFilter = filterOption },
                                    label = {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (selected) Icons.Filled.Done else filterIcon,
                                            contentDescription = if (selected) "Selected ${filterOption.label}" else filterOption.label,
                                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("explore_carousel_filter_${filterOption.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (carouselEntries.isEmpty()) {
                        Surface(
                            color = scheme.surfaceContainerLow,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("explore_carousel_empty_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                M3IconBadge(
                                    icon = Icons.Rounded.CameraAlt,
                                    polygon = MaterialShapes.Cookie9Sided,
                                    containerColor = scheme.secondaryContainer,
                                    contentColor = scheme.onSecondaryContainer,
                                    size = 44.dp,
                                    iconSize = 20.dp
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = when {
                                            uploadedEntries.isEmpty() -> "Your Carousel is ready"
                                            normalizedQuery.isNotEmpty() -> "No matches in Carousel"
                                            else -> "No ${carouselFilter.label} items yet"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = if (normalizedQuery.isNotEmpty()) {
                                            "Clear search or switch filters to see your saved items."
                                        } else {
                                            "Saved 3D models, phone camera captures, and imported photos appear here."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        val carouselContentKey = remember(carouselEntries) {
                            carouselEntries.joinToString("|") { it.id }
                        }
                        key(carouselContentKey) {
                            val carouselState = rememberCarouselState { carouselEntries.size }
                            HorizontalMultiBrowseCarousel(
                                state = carouselState,
                                preferredItemWidth = 286.dp,
                                itemSpacing = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(214.dp)
                                    .testTag("explore_m3e_carousel")
                            ) { idx ->
                                val item = carouselEntries[idx]
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(MaterialTheme.shapes.extraLarge)
                                ) {
                                    ExploreFeaturedHeroCard(
                                        entry = item,
                                        isDark = isDark,
                                        showDots = settings.showDots,
                                        dotShape = settings.dotShape,
                                        paletteColors = paletteColors,
                                        dotColor = dotColor,
                                        onClick = { handleEntryClick(item) },
                                        onQuickPractice = {
                                            when {
                                                item.isPure3dModel -> viewingPure3dEntry = item
                                                item.localImagePath != null -> viewingPhotoEntry = item
                                                else -> onSelectEntry(item)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1b. Gadapa Design — Vertical Centered Hero Carousel as per Aspect Ratio
            if (gadapaHeroEntries.isNotEmpty()) {
                item(key = "explore_gadapa_hero_section", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            M3IconBadge(
                                icon = Icons.Rounded.CropFree,
                                polygon = MaterialShapes.Cookie9Sided,
                                containerColor = scheme.tertiaryContainer,
                                contentColor = scheme.onTertiaryContainer,
                                size = 38.dp,
                                iconSize = 18.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Gadapa Design",
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = scheme.onSurface
                                )
                                Text(
                                    text = "${gadapaHeroEntries.size} threshold design${if (gadapaHeroEntries.size == 1) "" else "s"} · vertical centered hero by aspect ratio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        GadapaCenteredHeroCarousel(
                            entries = gadapaHeroEntries,
                            aspectRatios = entryAspectRatios,
                            isDark = isDark,
                            showDots = settings.showDots,
                            dotShape = settings.dotShape,
                            paletteColors = paletteColors,
                            dotColor = dotColor,
                            testTag = "explore_gadapa_hero_carousel",
                            onOpenEntry = { item -> handleEntryClick(item) }
                        )
                    }
                }
            }

            // 2. Category Filter Strip (Material 3 ChipSamples.kt FilterChip pattern)
            item(key = "explore_category_chips", span = { GridItemSpan(maxLineSpan) }) {
                val categories = ExploreCategory.entries
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(categories, key = { _, cat -> "cat_${cat.name}" }) { _, cat ->
                        val selected = selectedCategory == cat
                        val chipLabel = if (cat == ExploreCategory.IMPORTED && uploadedEntries.isNotEmpty()) {
                            "${cat.label} (${uploadedEntries.size})"
                        } else {
                            cat.label
                        }
                        val catIcon = when (cat) {
                            ExploreCategory.ALL -> Icons.Rounded.Collections
                            ExploreCategory.KOLAM -> Icons.Rounded.Spa
                            ExploreCategory.GADAPA -> Icons.Rounded.CropFree
                            ExploreCategory.RANGOLI -> Icons.Rounded.Palette
                            ExploreCategory.IMPORTED -> Icons.Rounded.PhotoLibrary
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (selected) Icons.Filled.Done else catIcon,
                                    contentDescription = if (selected) "Selected ${cat.label}" else cat.label,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("explore_cat_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // 5. Explore Gallery Grid Header
            item(key = "explore_grid_header", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        M3IconBadge(
                            icon = Icons.Rounded.Spa,
                            polygon = MaterialShapes.Flower,
                            containerColor = scheme.secondaryContainer,
                            contentColor = scheme.onSecondaryContainer,
                            size = 40.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        showAllTraditional -> "All My Photos"
                                        selectedCategory == ExploreCategory.ALL -> "My Explore Gallery"
                                        selectedCategory == ExploreCategory.IMPORTED -> "Your Scans & Imports"
                                        else -> "${selectedCategory.label} Collection"
                                    },
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = scheme.secondaryContainer,
                                    shape = CircleShape
                                ) {
                                    Text(
                                        text = "${gridLibraryEntries.size}",
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        color = scheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (normalizedQuery.isNotEmpty()) {
                                Text(
                                    text = "Matching \"${searchQuery.trim()}\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        color = if (showAllTraditional) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (showAllTraditional) scheme.onPrimaryContainer else scheme.onSurface,
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .clip(CircleShape)
                            .clickable { showAllTraditional = !showAllTraditional }
                            .testTag("explore_toggle_all_complex")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (showAllTraditional) "Carousel" else "Grid",
                                style = MaterialTheme.typography.labelMediumEmphasized
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = if (showAllTraditional) "Switch to Fading Carousel view" else "Switch to Grid view",
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = if (showAllTraditional) 90f else 0f }
                            )
                        }
                    }
                }
            }

            if (gridLibraryEntries.isEmpty()) {
                item(key = "explore_empty_state", span = { GridItemSpan(maxLineSpan) }) {
                    val hasActiveFilters = normalizedQuery.isNotEmpty() || selectedCategory != ExploreCategory.ALL
                    Surface(
                        color = scheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        M3EmptyStateCard(
                            icon = if (normalizedQuery.isNotEmpty()) Icons.Rounded.Search else Icons.Rounded.PhotoLibrary,
                            title = when {
                                normalizedQuery.isNotEmpty() -> "No photos matching \"${searchQuery.trim()}\""
                                selectedCategory != ExploreCategory.ALL -> "No ${selectedCategory.label} photos yet"
                                else -> "Your Explore gallery is empty"
                            },
                            subtitle = when {
                                normalizedQuery.isNotEmpty() -> "Try another name or reset your search filters."
                                else -> "Take a photo with your camera, pick from Google Photos, or import Phone Files using the buttons below or the + menu."
                            },
                            action = {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (hasActiveFilters) {
                                        FilledTonalButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedCategory = ExploreCategory.ALL
                                                showAllTraditional = false
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("explore_clear_filters_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Replay,
                                                contentDescription = "Reset filters",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reset Filters", style = MaterialTheme.typography.labelLargeEmphasized)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = launchCameraCapture,
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("explore_empty_take_photo_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CameraAlt,
                                                contentDescription = "Take Photo",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Take Photo", style = MaterialTheme.typography.labelLargeEmphasized)
                                        }
                                        FilledTonalButton(
                                            onClick = launchAlbumPicker,
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("explore_empty_import_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PhotoLibrary,
                                                contentDescription = "Import from Google Photos",
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Add Photos", style = MaterialTheme.typography.labelLargeEmphasized)
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            } else if (!showAllTraditional) {
                item(key = "explore_fading_gallery_carousel", span = { GridItemSpan(maxLineSpan) }) {
                    ExploreFadingGalleryCarousel(
                        entries = gridLibraryEntries,
                        isDark = isDark,
                        showDots = settings.showDots,
                        dotShape = settings.dotShape,
                        paletteColors = paletteColors,
                        dotColor = dotColor,
                        onOpenEntry = { entry -> handleEntryClick(entry) }
                    )
                }
            } else {
                items(
                    items = gridLibraryEntries,
                    key = { entry -> "grid_${entry.id}" }
                ) { entry ->
                    ExploreCompactGridCard(
                        entry = entry,
                        isDark = isDark,
                        showDots = settings.showDots,
                        dotShape = settings.dotShape,
                        paletteColors = paletteColors,
                        dotColor = dotColor,
                        onClick = { handleEntryClick(entry) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Dimmed backdrop scrim when the Material 3 Expressive Import FAB Menu is expanded
        AnimatedVisibility(
            visible = fabMenuExpanded,
            enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.scrim.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { fabMenuExpanded = false }
                    )
            )
        }

        // Material 3 Expressive Import FAB Menu (FloatingActionButtonMenu + ToggleFloatingActionButton)
        FloatingActionButtonMenu(
            expanded = fabMenuExpanded,
            button = {
                ToggleFloatingActionButton(
                    checked = fabMenuExpanded,
                    onCheckedChange = { fabMenuExpanded = it },
                    modifier = Modifier
                        .semantics { traversalIndex = -1f }
                        .testTag("explore_import_fab_toggle")
                ) {
                    Icon(
                        imageVector = if (fabMenuExpanded) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = if (fabMenuExpanded) "Close import menu" else "Open import menu"
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(bottom = bottomPadding.calculateBottomPadding() + 4.dp)
                .testTag("explore_import_fab_menu")
        ) {
            if (enable3dFeatures) {
                FloatingActionButtonMenuItem(
                    onClick = {
                        fabMenuExpanded = false
                        showPure3dSourceChooser = true
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = "Make 3D Scan"
                        )
                    },
                    text = {
                        Text(
                            text = "3D Scan",
                            style = MaterialTheme.typography.labelLargeEmphasized
                        )
                    },
                    modifier = Modifier.testTag("explore_fab_item_3d_scan")
                )
            }

            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    launchCameraCapture()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Take Photo"
                    )
                },
                text = {
                    Text(
                        text = "Take Photo",
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                modifier = Modifier.testTag("explore_fab_item_camera")
            )

            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    launchAlbumPicker()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Google Photos & Gallery"
                    )
                },
                text = {
                    Text(
                        text = "Google Photos",
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                modifier = Modifier.testTag("explore_fab_item_gallery")
            )

            FloatingActionButtonMenuItem(
                onClick = {
                    fabMenuExpanded = false
                    launchFilesPicker()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = "From Phone Files"
                    )
                },
                text = {
                    Text(
                        text = "Phone Files",
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                modifier = Modifier.testTag("explore_fab_item_files")
            )
        }

        if (inspectingUri) {
            Surface(
                color = scheme.surfaceContainerHigh,
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    CircularWavyProgressIndicator(
                        color = scheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Preparing preview…",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = scheme.onSurface
                    )
                }
            }
        }
    }

    if (showPure3dSourceChooser) {
        Pure3dSourceChooserSheet(
            onStartLiveArScan = { showPure3dArScanner = true },
            onCapturePhoto = {
                launchPure3dSingleCamera()
            },
            onPickFromGallery = {
                launchPure3dSingleGallery()
            },
            onPickFromFiles = {
                runCatching {
                    pure3dSingleFileLauncher.launch(arrayOf("image/*"))
                }.onFailure {
                    onShowMessage("Could not open Phone Files on this device")
                }
            },
            onDismiss = { showPure3dSourceChooser = false }
        )
    }

    if (showPure3dArScanner) {
        Pure3dArScannerDialog(
            onScanReconstructed = { result ->
                showPure3dArScanner = false
                pendingPure3dSaveResult = Triple(
                    result,
                    result.meshData.isolationModeDefault,
                    "Live 3D Scan"
                )
            },
            onFallbackToPhotoImport = {
                showPure3dArScanner = false
                launchPure3dSingleGallery()
            },
            onDismiss = { showPure3dArScanner = false }
        )
    }

    pendingPure3dPhotoSource?.let { (sourceBmp, suggestedTitle) ->
        if (pendingPure3dSaveResult == null) {
            Pure3dPhotoPrepareDialog(
                sourceBitmap = sourceBmp,
                suggestedTitle = suggestedTitle,
                onModelBuilt = { result, isoMode, title ->
                    pendingPure3dSaveResult = Triple(result, isoMode, title)
                },
                onDismiss = {
                    pendingPure3dPhotoSource = null
                }
            )
        }
    }

    pendingPure3dSaveResult?.let { (result, initialIsoMode, suggestedTitle) ->
        Pure3dModelPreviewAndSaveDialog(
            reconstruction = result,
            initialTitle = suggestedTitle,
            initialIsolationMode = initialIsoMode,
            isSaving = isImporting,
            onSaveToExplore = { finalTitle, category, isolationMode, depthScale ->
                onSavePure3dModel(
                    finalTitle,
                    category,
                    result.isolatedBitmap,
                    result.rawBitmap,
                    result.meshData,
                    isolationMode,
                    depthScale
                ) { success ->
                    if (success) {
                        pendingPure3dSaveResult = null
                        pendingPure3dPhotoSource = null
                    }
                }
            },
            onDismiss = {
                pendingPure3dSaveResult = null
                pendingPure3dPhotoSource = null
            }
        )
    }

    pendingImportPreview?.let { preview ->
        if (editingImportPreview == null) {
            val defaultCat = if (selectedCategory in ExploreCategory.uploadAssignable) {
                selectedCategory
            } else {
                ExploreCategory.IMPORTED
            }
            ExploreImportTaggingSheet(
                preview = preview,
                settings = settings,
                isImporting = isImporting,
                initialCategory = defaultCat,
                onEditPhoto = if (preview.isImage) {
                    { editingImportPreview = preview }
                } else {
                    null
                },
                onSharePhoto = if (preview.isImage) {
                    {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                PhotoShareHelper.sharePhotoUri(
                                    context = context,
                                    uri = preview.uri,
                                    title = preview.suggestedTitle,
                                    applyWatermark = !preview.skipAutoWatermark && settings.watermarkEnabled,
                                    watermarkName = settings.resolvedShareWatermark
                                )
                            }
                            if (!ok) {
                                onShowMessage("Could not share photo")
                            }
                        }
                    }
                } else {
                    null
                },
                onConfirmImport = { title, category ->
                    onImportFromUri(
                        preview.uri,
                        preview.sourceType,
                        title,
                        category,
                        preview.skipAutoWatermark
                    ) { success ->
                        if (success) {
                            pendingImportPreview = null
                        }
                    }
                },
                onDismiss = {
                    pendingImportPreview = null
                }
            )
        }
    }

    editingImportPreview?.let { preview ->
        PhotoEditorDialog(
            title = preview.suggestedTitle,
            settings = settings,
            sourceUri = preview.uri,
            defaultWatermark = preview.sourceType == ExploreUploadSource.CAMERA &&
                settings.watermarkEnabled &&
                !preview.skipAutoWatermark,
            primarySaveLabel = "Apply",
            onSaveEdited = { editedBitmap, watermarkApplied ->
                scope.launch {
                    val tempResult = withContext(Dispatchers.IO) {
                        PhotoShareHelper.writeBitmapToTempUri(
                            context = context,
                            bitmap = editedBitmap,
                            prefix = preview.suggestedTitle
                        )
                    }
                    tempResult.onSuccess { editedUri ->
                        val previewThumb = withContext(Dispatchers.Default) {
                            val maxSide = maxOf(editedBitmap.width, editedBitmap.height).coerceAtLeast(1)
                            val ratio = (640f / maxSide).coerceAtMost(1f)
                            val w = (editedBitmap.width * ratio).toInt().coerceAtLeast(1)
                            val h = (editedBitmap.height * ratio).toInt().coerceAtLeast(1)
                            Bitmap.createScaledBitmap(editedBitmap, w, h, true)
                        }
                        if (previewThumb !== editedBitmap) {
                            editedBitmap.recycle()
                        }
                        pendingImportPreview = preview.copy(
                            uri = editedUri,
                            previewBitmap = previewThumb,
                            fileSummary = "${preview.sourceType.label} · Edited Photo",
                            skipAutoWatermark = watermarkApplied
                        )
                        editingImportPreview = null
                        onShowMessage("Photo edits applied — ready to save or share")
                    }.onFailure { err ->
                        editedBitmap.recycle()
                        onShowMessage(err.message ?: "Could not apply photo edits")
                    }
                }
            },
            onShowMessage = onShowMessage,
            onDismiss = { editingImportPreview = null }
        )
    }

    pendingBatchPreview?.let { batch ->
        val defaultCat = if (selectedCategory in ExploreCategory.uploadAssignable) {
            selectedCategory
        } else {
            ExploreCategory.IMPORTED
        }
        ExploreBatchImportTaggingSheet(
            preview = batch,
            isImporting = isImporting,
            initialCategory = defaultCat,
            onConfirmImport = { albumPrefix, category ->
                onImportBatchFromUris(batch.uris, batch.sourceType, albumPrefix, category) { success ->
                    if (success) {
                        pendingBatchPreview = null
                    }
                }
            },
            onDismiss = {
                pendingBatchPreview = null
            }
        )
    }

    val navigableVisualEntries = remember(uniqueEntries) {
        uniqueEntries.filter { it.localImagePath != null }
    }

    fun openVisualEntry(target: ExploreKolamEntry) {
        viewingPure3dEntry = null
        viewingPhotoEntry = null
        when {
            enable3dFeatures && target.isPure3dModel -> viewingPure3dEntry = target
            target.localImagePath != null -> viewingPhotoEntry = target
        }
    }

    fun saveViewerBitmapToGallery(bitmap: Bitmap, title: String) {
        scope.launch {
            val savedUri = withContext(Dispatchers.IO) {
                val outBmp = if (settings.watermarkEnabled) {
                    KolamRendererBitmap.applyBrandWatermarkToBitmap(bitmap, settings.resolvedShareWatermark)
                } else {
                    bitmap
                }
                val uri = KolamRendererBitmap.saveBitmapToPhotos(context, outBmp, title)
                if (outBmp !== bitmap) outBmp.recycle()
                uri
            }
            onShowMessage(
                if (savedUri != null) "Saved \"$title\" to Pictures/Kolam Studio" else "Could not save photo"
            )
        }
    }

    // Unobstructed Pure 3D Model Viewer with slide-to-next navigation & AR/Trace/Save actions
    viewingPure3dEntry?.let { pureEntry ->
        val navList = remember(navigableVisualEntries, pureEntry) {
            if (navigableVisualEntries.any { it.id == pureEntry.id }) {
                navigableVisualEntries
            } else {
                listOf(pureEntry) + navigableVisualEntries
            }
        }
        Pure3dExploreModelViewerDialog(
            entry = pureEntry,
            navigableEntries = navList,
            onNavigateToEntry = { target -> openVisualEntry(target) },
            onPlaceInAr = { imgPath, depthScale ->
                onPlaceInAr(
                    pureEntry,
                    imgPath,
                    null,
                    Gadapa3dGeometryType.SCAN_3D,
                    depthScale.coerceIn(0f, 1f)
                )
            },
            onTraceInCanvas = { imgPath ->
                onOpenInDraw(pureEntry, imgPath)
            },
            onSavePhoto = { bmp, title -> saveViewerBitmapToGallery(bmp, title) },
            onDelete = if (pureEntry.isUserUploaded) ({ onDeleteUpload(pureEntry) }) else null,
            onDismiss = { viewingPure3dEntry = null }
        )
    }

    viewingPhotoEntry?.let { photoEntry ->
        val swipeablePhotos = remember(navigableVisualEntries, photoEntry) {
            if (navigableVisualEntries.any { it.id == photoEntry.id }) {
                navigableVisualEntries
            } else {
                listOf(photoEntry) + navigableVisualEntries
            }
        }
        ExplorePhotoViewerDialog(
            entries = swipeablePhotos,
            initialEntryId = photoEntry.id,
            enable3dFeatures = enable3dFeatures,
            onPlaceInAr = { chosen ->
                onPlaceInAr(
                    chosen,
                    chosen.localImagePath,
                    null,
                    null,
                    null
                )
            },
            onLoadPractice = { chosen -> onSelectEntry(chosen) },
            onOpenDraw = { chosen -> onOpenInDraw(chosen, chosen.localImagePath) },
            onEditPhoto = { chosen ->
                editingExploreEntry = chosen
            },
            onSharePhoto = { chosen ->
                val imgPath = chosen.localImagePath
                if (!imgPath.isNullOrBlank()) {
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            PhotoShareHelper.sharePhotoFile(
                                context = context,
                                filePath = imgPath,
                                title = chosen.title,
                                applyWatermark = settings.watermarkEnabled,
                                watermarkName = settings.resolvedShareWatermark
                            )
                        }
                        if (!ok) onShowMessage("Could not share photo")
                    }
                }
            },
            onSaveToGallery = { chosen ->
                val imgPath = chosen.localImagePath
                if (!imgPath.isNullOrBlank()) {
                    scope.launch {
                        val bmp = withContext(Dispatchers.IO) {
                            ExploreUploadStore.decodeSampledBitmapFromFile(imgPath, maxDimPx = 2048)
                        }
                        if (bmp != null) {
                            saveViewerBitmapToGallery(bmp, chosen.title)
                        } else {
                            onShowMessage("Could not save photo to gallery")
                        }
                    }
                }
            },
            onOpenPure3d = if (enable3dFeatures) ({ chosen -> viewingPure3dEntry = chosen }) else null,
            onMake3dScan = if (enable3dFeatures) {
                { chosen ->
                    val imgPath = chosen.localImagePath
                    if (!imgPath.isNullOrBlank()) {
                        scope.launch {
                            val bmp = withContext(Dispatchers.IO) {
                                ExploreUploadStore.decodeSampledBitmapFromFile(imgPath, maxDimPx = 1600)
                            }
                            if (bmp != null) {
                                pendingPure3dPhotoSource = bmp to chosen.title
                            } else {
                                onShowMessage("Could not open image for 3D Scan")
                            }
                        }
                    }
                }
            } else {
                null
            },
            onDeleteUpload = { chosen -> onDeleteUpload(chosen) },
            onDismiss = { viewingPhotoEntry = null }
        )
    }

    editingExploreEntry?.let { targetEntry ->
        val imgPath = targetEntry.localImagePath
        if (!imgPath.isNullOrBlank()) {
            PhotoEditorDialog(
                title = targetEntry.title,
                settings = settings,
                sourceFilePath = imgPath,
                defaultWatermark = false,
                primarySaveLabel = "Save",
                onSaveEdited = { editedBitmap, _ ->
                    onUpdateExplorePhoto(targetEntry, editedBitmap) { updated ->
                        editedBitmap.recycle()
                        editingExploreEntry = null
                        if (updated != null && viewingPhotoEntry?.id == targetEntry.id) {
                            viewingPhotoEntry = updated
                        }
                    }
                },
                onShowMessage = onShowMessage,
                onDismiss = { editingExploreEntry = null }
            )
        } else {
            editingExploreEntry = null
        }
    }

    activeActionEntry?.let { chosen ->
        ExploreEntryActionSheet(
            entry = chosen,
            settings = settings,
            onViewPhoto = if (chosen.localImagePath != null) ({ viewingPhotoEntry = chosen }) else null,
            onEditPhoto = if (chosen.localImagePath != null) ({ editingExploreEntry = chosen }) else null,
            onSharePhoto = if (chosen.localImagePath != null) {
                {
                    val imgPath = chosen.localImagePath
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            PhotoShareHelper.sharePhotoFile(
                                context = context,
                                filePath = imgPath,
                                title = chosen.title,
                                applyWatermark = settings.watermarkEnabled,
                                watermarkName = settings.resolvedShareWatermark
                            )
                        }
                        if (!ok) onShowMessage("Could not share photo")
                    }
                }
            } else {
                null
            },
            onLoadPractice = { onSelectEntry(chosen) },
            onOpenDraw = { onOpenInDraw(chosen, chosen.localImagePath) },
            onPlaceInAr = {
                onPlaceInAr(
                    chosen,
                    chosen.localImagePath,
                    null,
                    null,
                    null
                )
            },
            onDeleteUpload = if (chosen.isUserUploaded) ({ onDeleteUpload(chosen) }) else null,
            onDismiss = { activeActionEntry = null }
        )
    }
}

private enum class ExploreCarouselFilter(val label: String) {
    ALL("All"),
    CAMERA("Camera"),
    IMPORTED("Imported"),
    SCAN_3D("3D Scan")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GadapaCenteredHeroCarousel(
    entries: List<ExploreKolamEntry>,
    aspectRatios: Map<String, Float>,
    isDark: Boolean,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    testTag: String,
    onOpenEntry: (ExploreKolamEntry) -> Unit
) {
    if (entries.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val idsKey = remember(entries) { entries.joinToString("|") { it.id } }

    key(idsKey) {
        val carouselState = rememberCarouselState { entries.size }
        val focusedIndex = carouselState.currentItem.coerceIn(0, entries.lastIndex)
        val focusedEntry = entries[focusedIndex]
        val focusedAspect = aspectRatios[focusedEntry.id]
            ?: computeKolamDotsAspectRatio(focusedEntry.design, defaultVerticalRatio = 0.75f)

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val frameSpec = remember(maxWidth, focusedAspect) {
                    computeCenteredHeroFrameDp(
                        availableWidthDp = maxWidth.value,
                        rawAspectRatio = focusedAspect,
                        minHeightDp = 156f,
                        maxHeightDp = 388f
                    )
                }
                val animatedWidth by animateDpAsState(
                    targetValue = frameSpec.heroWidthDp.dp,
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    label = "gadapa_hero_width"
                )
                val animatedHeight by animateDpAsState(
                    targetValue = frameSpec.heroHeightDp.dp,
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    label = "gadapa_hero_height"
                )

                HorizontalCenteredHeroCarousel(
                    state = carouselState,
                    maxItemWidth = animatedWidth.coerceAtLeast(1.dp),
                    itemSpacing = 8.dp,
                    flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(state = carouselState),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(animatedHeight.coerceAtLeast(1.dp))
                        .testTag(testTag)
                ) { idx ->
                    val item = entries[idx]
                    val isFocused = idx == carouselState.currentItem
                    val cardShape = MaterialTheme.shapes.extraLarge
                    val cardBg = if (isDark) {
                        lerp(scheme.surfaceContainerHigh, item.cardAccentColor, 0.34f)
                    } else {
                        lerp(scheme.surfaceContainerLowest, item.cardAccentColor, 0.14f)
                    }
                    val cardBgEnd = if (isDark) {
                        lerp(scheme.surfaceContainer, item.cardAccentColor, 0.18f)
                    } else {
                        lerp(scheme.surfaceContainerLow, item.cardAccentColor, 0.22f)
                    }
                    val itemModifier = Modifier
                        .fillMaxSize()
                        .maskClip(cardShape)
                        .clickable {
                            if (isFocused) {
                                onOpenEntry(item)
                            } else {
                                scope.launch {
                                    carouselState.animateScrollToItem(idx)
                                }
                            }
                        }
                        .testTag("explore_gadapa_hero_item_${item.id}")

                    if (item.localImagePath != null) {
                        // Pure unobstructed Gadapa threshold photo (zero overlaid badges or buttons)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.background(scheme.surfaceContainerLowest)
                        ) {
                            ExploreDesignThumbnail(
                                design = item.design,
                                localImagePath = item.localImagePath,
                                title = item.title,
                                showDots = showDots,
                                dotShape = dotShape,
                                paletteColors = paletteColors,
                                dotColor = dotColor,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = itemModifier.background(Brush.verticalGradient(listOf(cardBg, cardBgEnd)))
                        ) {
                            ExploreDesignThumbnail(
                                design = item.design,
                                localImagePath = null,
                                title = item.title,
                                showDots = showDots,
                                dotShape = dotShape,
                                paletteColors = paletteColors,
                                dotColor = dotColor,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                            )
                        }
                    }
                }
            }

            // Focused Hero Metadata & Action Row cleanly below the image frame
            Surface(
                color = scheme.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_gadapa_hero_caption")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = focusedEntry.title,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val kindLabel = when {
                            focusedEntry.localImagePath != null -> "Gadapa Photo"
                            else -> focusedEntry.design.formula
                        }
                        Text(
                            text = "${formatAspectRatioLabel(focusedAspect)} · $kindLabel · ${focusedIndex + 1}/${entries.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { onOpenEntry(focusedEntry) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .testTag("explore_gadapa_hero_open_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Open ${focusedEntry.title}",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 Expressive Fading HorizontalMultiBrowseCarousel for "My Explore Gallery":
 * - Smoothly fades item captions, scrims, and peeking card emphasis using `carouselItemDrawInfo`
 *   as items expand to full browse width and collapse toward the side edges.
 * - Applies a soft horizontal edge fade so gallery cards glide gracefully into view.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExploreFadingGalleryCarousel(
    entries: List<ExploreKolamEntry>,
    isDark: Boolean,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    onOpenEntry: (ExploreKolamEntry) -> Unit
) {
    if (entries.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val idsKey = remember(entries) { entries.joinToString("|") { it.id } }

    key(idsKey) {
        val carouselState = rememberCarouselState { entries.size }
        val focusedIndex = carouselState.currentItem.coerceIn(0, entries.lastIndex)
        val focusedEntry = entries[focusedIndex]

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val edgeFadeModifier = if (entries.size > 1) {
                Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val fadeWidthPx = 22.dp.toPx().coerceAtMost(size.width * 0.14f)
                        if (fadeWidthPx > 0f && size.width > 1f) {
                            val startFrac = (fadeWidthPx / size.width).coerceIn(0.01f, 0.25f)
                            val endFrac = (1f - startFrac).coerceIn(0.75f, 0.99f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    startFrac to Color.Black,
                                    endFrac to Color.Black,
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
            } else {
                Modifier
            }

            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = 248.dp,
                itemSpacing = 10.dp,
                flingBehavior = CarouselDefaults.singleAdvanceFlingBehavior(state = carouselState),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .then(edgeFadeModifier)
                    .testTag("explore_fading_gallery_carousel")
            ) { idx ->
                val item = entries[idx]
                val cardShape = MaterialTheme.shapes.extraLarge
                val cardBg = if (isDark) {
                    lerp(scheme.surfaceContainerHigh, item.cardAccentColor, 0.30f)
                } else {
                    lerp(scheme.surfaceContainerLowest, item.cardAccentColor, 0.14f)
                }
                val cardBgEnd = if (isDark) {
                    lerp(scheme.surfaceContainer, item.cardAccentColor, 0.16f)
                } else {
                    lerp(scheme.surfaceContainerLow, item.cardAccentColor, 0.22f)
                }

                // Smooth fading curve driven by the item's live carousel draw size
                val drawInfo = carouselItemDrawInfo
                val sizeRange = (drawInfo.maxSize - drawInfo.minSize).coerceAtLeast(1f)
                val expandFraction = if (entries.size == 1) {
                    1f
                } else {
                    ((drawInfo.size - drawInfo.minSize) / sizeRange).coerceIn(0f, 1f)
                }
                val itemVisualAlpha = 0.62f + 0.38f * expandFraction
                val overlayAlpha = ((expandFraction - 0.42f) / 0.58f).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .maskClip(cardShape)
                        .graphicsLayer { alpha = itemVisualAlpha }
                        .background(
                            if (item.localImagePath != null) {
                                Brush.verticalGradient(listOf(scheme.surfaceContainerLowest, scheme.surfaceContainerLow))
                            } else {
                                Brush.verticalGradient(listOf(cardBg, cardBgEnd))
                            }
                        )
                        .clickable {
                            if (idx == carouselState.currentItem || expandFraction >= 0.75f) {
                                onOpenEntry(item)
                            } else {
                                scope.launch { carouselState.animateScrollToItem(idx) }
                            }
                        }
                        .testTag("explore_fading_item_${item.id}")
                ) {
                    ExploreDesignThumbnail(
                        design = item.design,
                        localImagePath = item.localImagePath,
                        title = item.title,
                        showDots = showDots,
                        dotShape = dotShape,
                        paletteColors = paletteColors,
                        dotColor = dotColor,
                        contentScale = ContentScale.Crop,
                        modifier = if (item.localImagePath != null) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .padding(18.dp)
                        }
                    )

                    // Fading bottom gradient scrim + title/category label revealed as card expands
                    if (overlayAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .graphicsLayer { alpha = overlayAlpha }
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.category.label} · ${if (item.localImagePath != null) "Photo" else item.design.formula}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.84f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Focused item caption & Open button cleanly underneath
            Surface(
                color = scheme.surfaceContainerLow,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_fading_gallery_caption")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = focusedEntry.title,
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${focusedEntry.category.label} · ${focusedIndex + 1} / ${entries.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { onOpenEntry(focusedEntry) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .m3SpringPress()
                            .testTag("explore_fading_gallery_open_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Open ${focusedEntry.title}",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExploreFeaturedHeroCard(
    entry: ExploreKolamEntry,
    isDark: Boolean,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    onClick: () -> Unit,
    onQuickPractice: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val cardBg = if (isDark) {
        lerp(scheme.surfaceContainerHigh, entry.cardAccentColor, 0.35f)
    } else {
        lerp(scheme.surfaceContainerLowest, entry.cardAccentColor, 0.16f)
    }
    val cardBgEnd = if (isDark) {
        lerp(scheme.surfaceContainer, entry.cardAccentColor, 0.20f)
    } else {
        lerp(scheme.surfaceContainerLow, entry.cardAccentColor, 0.24f)
    }
    val cardShape = MaterialTheme.shapes.large
    val sourceBadgeLabel = when {
        entry.isPure3dModel -> "3D Model"
        entry.sourceType == ExploreUploadSource.DRAW_STUDIO -> "Draw"
        entry.sourceType == ExploreUploadSource.CAMERA -> "Camera"
        entry.sourceType == ExploreUploadSource.GOOGLE_PHOTOS || entry.sourceType == ExploreUploadSource.PHOTO_ALBUM -> "Gallery"
        entry.sourceType == ExploreUploadSource.PHONE_FILE -> "File"
        else -> entry.complexityLabel
    }
    val sourceBadgeIcon = when {
        entry.isPure3dModel -> Icons.Rounded.ViewInAr
        entry.sourceType == ExploreUploadSource.DRAW_STUDIO -> Icons.Rounded.Edit
        entry.sourceType == ExploreUploadSource.CAMERA -> Icons.Rounded.CameraAlt
        entry.sourceType == ExploreUploadSource.PHONE_FILE -> Icons.Rounded.UploadFile
        else -> Icons.Rounded.PhotoLibrary
    }

    Surface(
        color = if (entry.localImagePath != null) scheme.surfaceContainerLowest else cardBg,
        shape = cardShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.localImagePath != null) {
                scheme.outlineVariant.copy(alpha = 0.5f)
            } else {
                entry.cardAccentColor.copy(alpha = if (isDark) 0.45f else 0.30f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(214.dp)
            .m3SpringPress(0.97f)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("explore_hero_${entry.id}")
    ) {
        if (entry.localImagePath != null) {
            // Show only the pure, full, unobstructed image with zero badges, labels, or buttons over it
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.surfaceContainerLowest)
            ) {
                ExploreDesignThumbnail(
                    design = entry.design,
                    localImagePath = entry.localImagePath,
                    title = entry.title,
                    showDots = showDots,
                    dotShape = dotShape,
                    paletteColors = paletteColors,
                    dotColor = dotColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(cardBg, cardBgEnd)))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            M3IconBadge(
                                icon = sourceBadgeIcon,
                                containerColor = entry.cardAccentColor,
                                contentColor = Color.White,
                                size = 32.dp,
                                iconSize = 16.dp
                            )
                            Surface(
                                color = scheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.72f else 0.88f),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Text(
                                    text = sourceBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = scheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.category.label} · ${entry.design.formula} (${entry.design.dots.size} Pulli)",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = scheme.primary,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable(onClick = onQuickPractice)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Open ${entry.title}",
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Open",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = scheme.onPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = scheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.size(126.dp)
                    ) {
                        ExploreDesignThumbnail(
                            design = entry.design,
                            localImagePath = entry.localImagePath,
                            title = entry.title,
                            showDots = showDots,
                            dotShape = dotShape,
                            paletteColors = paletteColors,
                            dotColor = dotColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreCompactTile(
    entry: ExploreKolamEntry,
    isDark: Boolean,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val tileBg = if (isDark) {
        lerp(scheme.surfaceContainerHigh, entry.cardAccentColor, 0.28f)
    } else {
        lerp(scheme.surfaceContainerLowest, entry.cardAccentColor, 0.14f)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .width(88.dp)
            .m3SpringPress(0.96f)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("explore_tile_${entry.id}")
    ) {
        Surface(
            color = tileBg,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(88.dp)
        ) {
            ExploreDesignThumbnail(
                design = entry.design,
                localImagePath = entry.localImagePath,
                title = entry.title,
                showDots = showDots,
                dotShape = dotShape,
                paletteColors = paletteColors,
                dotColor = dotColor
            )
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.category.label,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 10.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExploreCompactGridCard(
    entry: ExploreKolamEntry,
    isDark: Boolean,
    showDots: Boolean,
    dotShape: DotShape,
    paletteColors: List<Color>,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val hasPhoto = entry.localImagePath != null
    val previewBg = if (hasPhoto) {
        scheme.surfaceContainerLowest
    } else if (isDark) {
        lerp(scheme.surfaceContainerHigh, entry.cardAccentColor, 0.24f)
    } else {
        lerp(scheme.surfaceContainerLowest, entry.cardAccentColor, 0.14f)
    }
    val stageGlowBrush = if (!hasPhoto) {
        Brush.radialGradient(
            colors = listOf(
                entry.cardAccentColor.copy(alpha = if (isDark) 0.26f else 0.14f),
                previewBg
            )
        )
    } else {
        null
    }
    val typeBadgeLabel = when {
        entry.isPure3dModel -> "3D Model"
        entry.sourceType == ExploreUploadSource.DRAW_STUDIO -> "${entry.design.dots.size} Pulli"
        hasPhoto -> when (entry.sourceType) {
            ExploreUploadSource.CAMERA -> "Camera"
            ExploreUploadSource.GOOGLE_PHOTOS, ExploreUploadSource.PHOTO_ALBUM -> "Gallery"
            ExploreUploadSource.PHONE_FILE -> "File"
            else -> "Photo"
        }
        else -> "${entry.design.dots.size} Pulli"
    }
    val cardShape = MaterialTheme.shapes.large
    Surface(
        color = scheme.surfaceContainer,
        shape = cardShape,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .m3SpringPress(0.96f)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("explore_grid_${entry.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            // Pure unobstructed thumbnail area (zero overlaid badges or marks over user photos/scans)
            Surface(
                color = previewBg,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Box(
                    modifier = if (stageGlowBrush != null) {
                        Modifier
                            .fillMaxSize()
                            .background(stageGlowBrush)
                    } else {
                        Modifier.fillMaxSize()
                    }
                ) {
                    ExploreDesignThumbnail(
                        design = entry.design,
                        localImagePath = entry.localImagePath,
                        title = entry.title,
                        showDots = showDots,
                        dotShape = dotShape,
                        paletteColors = paletteColors,
                        dotColor = dotColor
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = if (entry.isPure3dModel) {
                            scheme.primaryContainer
                        } else {
                            scheme.surfaceContainerHigh
                        },
                        shape = CircleShape
                    ) {
                        Text(
                            text = typeBadgeLabel,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = if (entry.isPure3dModel) {
                                scheme.onPrimaryContainer
                            } else {
                                scheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = entry.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun samplePreviewEntries(): List<ExploreKolamEntry> {
    val base = PresetKolamLibrary.createFastInitialDesign()
    return listOf(
        ExploreKolamEntry(
            id = "preview_upload_1",
            title = "Courtyard Festival Photo",
            subtitle = "Google Photos · Rangoli Photo",
            category = ExploreCategory.RANGOLI,
            complexityLabel = "Photo",
            cardAccentColor = Color(0xFF4C4ECD),
            isFeatured = false,
            isNewAndComplex = false,
            design = base,
            isUserUploaded = true,
            sourceType = ExploreUploadSource.GOOGLE_PHOTOS
        ),
        ExploreKolamEntry(
            id = "preview_curated_1",
            title = "Subha Gadapa Border",
            subtitle = "11-9-11 · Auspicious Threshold Band",
            category = ExploreCategory.GADAPA,
            complexityLabel = "Traditional",
            cardAccentColor = Color(0xFF8C5319),
            isFeatured = true,
            isNewAndComplex = true,
            design = base
        ),
        ExploreKolamEntry(
            id = "preview_curated_2",
            title = "Margazhi Mandalam",
            subtitle = "9-7-5-7-9 · Royal 1-Stroke Sikku",
            category = ExploreCategory.KOLAM,
            complexityLabel = "Master",
            cardAccentColor = Color(0xFF2E5E2A),
            isFeatured = true,
            isNewAndComplex = true,
            design = base
        )
    )
}

@Preview(name = "Explore Section - Dark", showBackground = true, heightDp = 820)
@Composable
private fun ExploreKolamSectionDarkPreview() {
    KolamStudioTheme(themeMode = AppThemeMode.DARK) {
        ExploreKolamSection(
            entries = samplePreviewEntries(),
            isLoading = false,
            settings = AppSettings(),
            topPadding = PaddingValues(top = 12.dp),
            bottomPadding = PaddingValues(bottom = 16.dp),
            onSelectEntry = {}
        )
    }
}

@Preview(name = "Explore Section - Light", showBackground = true, heightDp = 820)
@Composable
private fun ExploreKolamSectionLightPreview() {
    KolamStudioTheme(themeMode = AppThemeMode.LIGHT) {
        ExploreKolamSection(
            entries = samplePreviewEntries(),
            isLoading = false,
            settings = AppSettings(),
            topPadding = PaddingValues(top = 12.dp),
            bottomPadding = PaddingValues(bottom = 16.dp),
            onSelectEntry = {}
        )
    }
}
