package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ArPhotoStore
import com.example.data.Explore3dAreaStore
import com.example.data.ExploreThumbnailCache
import com.example.data.ExploreUploadStore
import com.example.data.ExtractedKolamStore
import com.example.data.HomeStartTab
import com.example.data.KolamJsonCodec
import com.example.data.KolamRepository
import com.example.data.SettingsPreferences
import com.example.data.cloud.CloudSyncUiState
import com.example.engine.BoxPlayEngine
import com.example.engine.BoxPreset
import com.example.engine.DotCoord
import com.example.engine.DotPreset
import com.example.engine.DotShape
import com.example.ui.components.ArSurfaceDetectionResult
import com.example.ui.components.DetectedSurfaceType
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.NewPaletteStrokeHexes
import com.example.ui.theme.findKolamPlatter
import com.example.engine.ArDotMatrixSnapper
import com.example.engine.DrawAxisMode
import com.example.engine.DrawCanvasTool
import com.example.engine.ExploreCategory
import com.example.engine.ExploreKolamCatalog
import com.example.engine.ExploreKolamEntry
import com.example.engine.ExploreUploadSource
import com.example.engine.ExtractKolamSessionState
import com.example.engine.ExtractedGridInfo
import com.example.engine.ExtractedKolamCategory
import com.example.engine.ExtractionRunState
import com.example.engine.FloorAlignmentMode
import com.example.engine.FloorScaleUnit
import com.example.engine.FreehandMarkerStroke
import com.example.engine.Gadapa3dGeometryType
import com.example.engine.Gadapa3dViewMode
import com.example.engine.GateCoord
import com.example.engine.GridFamily
import com.example.engine.GridPoint
import com.example.engine.KolamColorMode
import com.example.engine.KolamDesign
import com.example.engine.KolamGeometry
import com.example.engine.KolamLineExtractor
import com.example.engine.KolamLineVectorizer
import com.example.engine.KolamPhotoAiAnalyzer
import com.example.engine.LoopHandleKey
import com.example.engine.MarkerBrushStyle
import com.example.engine.MarkerTipPreset
import com.example.engine.PrastaramEngine
import com.example.engine.PresetKolamLibrary
import com.example.engine.SavedExtractedKolam
import com.example.engine.SplatterColorSource
import com.example.engine.SplatterStyleConfig
import com.example.engine.StepDivisionMode
import com.example.engine.SymmetryClass
import com.example.engine.TraceGuideSegment
import com.example.engine.TraceMasteryTier
import com.example.engine.TracePracticeEngine
import com.example.ui.util.KolamHaptics
import com.example.ui.util.appCheckStatusDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import kotlin.math.roundToInt

enum class AppDestination(val route: String, val label: String) {
    LEARN("learn", "Learn"),
    DRAW("draw", "Draw"),
    GALLERY("gallery", "Gallery"),
    AR("ar", "AR")
}

enum class GalleryFilter(val label: String) {
    SAVED("Saved"),
    EXTRACTED("Extracted"),
    FAVORITES("Favorites"),
    ALL("All")
}

enum class DotEditTool(val label: String) {
    TOGGLE("Toggle"),
    ADD("Add"),
    REMOVE("Remove")
}

enum class GateToggleFeedback {
    NONE,
    CONNECTED,
    DISCONNECTED,
    SIKKU_COMPLETED
}

enum class SplatterBurstType(val lifetimeMs: Long) {
    GATE_OPEN(660L),
    GATE_CLOSE(660L),
    DOT_EDIT(620L),
    TRAIL(360L),
    SIKKU_CELEBRATION(920L)
}

data class SplatterParticle(
    val id: Long,
    val worldX: Float,
    val worldY: Float,
    val colorHex: String,
    val createdAtMs: Long,
    val burstType: SplatterBurstType = SplatterBurstType.GATE_OPEN,
    val lifetimeMs: Long = burstType.lifetimeMs
)

data class GeneratedSikkuHistoryItem(
    val id: Long,
    val loops: Int,
    val symmetry: SymmetryClass,
    val formula: String,
    val family: GridFamily,
    val squareRows: Int,
    val squareCols: Int,
    val diamondPeak: Int,
    val rowSequenceText: String,
    val dots: List<DotCoord>,
    val openGates: Map<GateCoord, Boolean>,
    val createdAt: Long = System.currentTimeMillis()
) {
    val label: String get() = "$loops-stroke Sikku"
}

enum class LearnDotCountMode(val label: String, val shortLabel: String) {
    OFF("Count Dots", "Dots"),
    ROWS("Rows", "Rows"),
    COLUMNS("Cols", "Cols"),
    BOTH("Rows & Cols", "R+C")
}

data class LearnPlaybackState(
    val isPlaying: Boolean = false,
    val progress: Float = 1f, // 0f..1f
    val speed: Float = 1f,
    val isLooping: Boolean = true,
    val isHoldingFullPreview: Boolean = false,
    val resumeAfterFullPreview: Boolean = false,
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val boxCenterX: Float = 0f,
    val boxCenterY: Float = 0f,
    val boxHalfSizeGrid: Float = 1.7f,
    val boxPreset: BoxPreset = BoxPreset.FREE,
    val boxLocked: Boolean = false,
    val hideUi: Boolean = false,
    val ghostGuideEnabled: Boolean = true,
    val highlightActiveStep: Boolean = true,
    val dotCountMode: LearnDotCountMode = LearnDotCountMode.OFF,
    val highlightedDotAxisIsRow: Boolean = true,
    val highlightedDotLineKey: Int? = null
)

data class TracePracticeUiState(
    val enabled: Boolean = false,
    val segments: List<TraceGuideSegment> = emptyList(),
    val currentSegmentIndex: Int = 0,
    val userTrail: List<GridPoint> = emptyList(),
    val liveCoverage: Float = 0f,
    val liveAccuracyPercent: Int = 100,
    val isCurrentlyOnPath: Boolean = true,
    val completedScores: List<Int> = emptyList(),
    val isCompleted: Boolean = false,
    val overallScorePercent: Int = 0,
    val masteryTier: TraceMasteryTier = TraceMasteryTier.GREAT,
    val hintPulseToken: Int = 0
)

data class DrawUiState(
    val mirrorEnabled: Boolean = true,
    val axisMode: DrawAxisMode = DrawAxisMode.BOTH,
    val gridVisible: Boolean = true,
    val toolbarExpanded: Boolean = true,
    val onCanvasEditMode: Boolean = false,
    val tipEditMode: Boolean = true,
    val panMode: Boolean = false,
    val activeTool: DrawCanvasTool = DrawCanvasTool.WEAVE,
    val markerColorHex: String = "#FDE047",
    val markerWidthDp: Float = MarkerTipPreset.CHALK.widthDp,
    val markerPreset: MarkerTipPreset = MarkerTipPreset.CHALK,
    val markerBrushStyle: MarkerBrushStyle = MarkerBrushStyle.CHALK,
    val markerOpacity: Float = 0.96f,
    val markerStabilizerEnabled: Boolean = true,
    val markerEraserActive: Boolean = false,
    val smartLoopCloseEnabled: Boolean = true,
    val markerMirrorEnabled: Boolean = false,
    val markerDotClearanceEnabled: Boolean = true,
    val focusMode: Boolean = false,
    val dotEditTool: DotEditTool = DotEditTool.ADD,
    val dotEditSymmetry: Int = 4, // 1, 4, 8
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val particles: List<SplatterParticle> = emptyList(),
    val traceReferenceImagePath: String? = null,
    val traceReferenceOpacity: Float = 0.30f
)

const val AR_PRIMARY_INSTANCE_ID = "ar_instance_primary"

data class ArDesignInstance(
    val id: String,
    val design: KolamDesign,
    val isFloor3d: Boolean = true,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 0.88f,
    val floorTiltDeg: Float = 52f,
    val perspectiveYawDeg: Float = 0f,
    val perspectiveDepth: Float = 0.62f,
    val offsetX: Float = 0f,
    val offsetZ: Float = 0.04f,
    val floorHeightOffsetMeters: Float = 0f,
    val overlayImagePath: String? = null,
    val is3dSlabMode: Boolean = false,
    val geometryType3d: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
    val reliefDepth3d: Float = 0.75f,
    val rawOffsetX: Float = offsetX,
    val rawOffsetZ: Float = offsetZ,
    val rawRotationDeg: Float = rotationDeg
)

data class ArUiState(
    val instances: List<ArDesignInstance> = emptyList(),
    val selectedInstanceId: String? = AR_PRIMARY_INSTANCE_ID,
    val selectedInstanceIds: Set<String> = setOfNotNull(selectedInstanceId),
    val multiSelectMode: Boolean = false,
    val customPhotoUri: Uri? = null,
    val useCourtyardFallback: Boolean = false,
    val hideUi: Boolean = false,
    val autoDetectEnabled: Boolean = true,
    val surfaceLocked: Boolean = false,
    val snapToGridEnabled: Boolean = false,
    val detectedSurfaceType: DetectedSurfaceType = DetectedSurfaceType.SCANNING,
    val detectedConfidence: Float = 0f,
    val detectedStatusLabel: String = "Scanning floor or wall…",
    val targetSpotXNorm: Float = 0f,
    val targetSpotYNorm: Float = 0.04f,
    val arResetNonce: Int = 0
) {
    val effectiveSelectedIds: Set<String>
        get() {
            val activeIds = instances.mapTo(HashSet()) { it.id }
            val valid = selectedInstanceIds.filterTo(LinkedHashSet()) { it in activeIds }
            if (valid.isNotEmpty()) return valid
            val fallback = selectedInstanceId?.takeIf { it in activeIds }
            return if (fallback != null) setOf(fallback) else emptySet()
        }

    val selectedInstance: ArDesignInstance?
        get() = selectedInstanceId?.let { id -> instances.firstOrNull { it.id == id } }
            ?: effectiveSelectedIds.lastOrNull()?.let { id -> instances.firstOrNull { it.id == id } }

    val selectedInstances: List<ArDesignInstance>
        get() {
            val ids = effectiveSelectedIds
            return instances.filter { it.id in ids }
        }

    val selectedCount: Int
        get() = effectiveSelectedIds.size

    fun isInstanceSelected(id: String): Boolean = id in effectiveSelectedIds
}

data class GalleryUiState(
    val filter: GalleryFilter = GalleryFilter.ALL,
    val searchQuery: String = "",
    val selectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet()
)

class KolamViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KolamRepository(application)
    private val initialStartupSettings = SettingsPreferences.readStartupSnapshot(application)

    private val _currentTab = MutableStateFlow(AppDestination.LEARN)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _homeExploreSelected = MutableStateFlow(
        initialStartupSettings.homeStartTab == HomeStartTab.EXPLORE
    )
    val homeExploreSelected: StateFlow<Boolean> = _homeExploreSelected.asStateFlow()

    private val _openedPracticeFromExplore = MutableStateFlow(false)
    val openedPracticeFromExplore: StateFlow<Boolean> = _openedPracticeFromExplore.asStateFlow()

    @Volatile
    private var userChangedHomeSubTab = false

    private val initialDesign = PresetKolamLibrary.createFastInitialDesign()
    private val _activeDesign = MutableStateFlow(initialDesign)
    val activeDesign: StateFlow<KolamDesign> = _activeDesign.asStateFlow()

    // Lightweight placeholder so cold start never runs heavy Prastaram geometry math on the Main Thread;
    // init immediately computes full geometry for the restored design on a background dispatcher.
    private val _geometry = MutableStateFlow(
        KolamGeometry(
            loops = emptyList(),
            gateSites = emptyList(),
            totalLength = 0f,
            totalArea = 0f,
            loopCount = 0,
            pingalaIndex = BigInteger.ZERO,
            totalCombinations = BigInteger.ONE,
            symmetrySupport = emptyList(),
            minX = 0f,
            maxX = 2f,
            minY = 0f,
            maxY = 2f
        )
    )
    val geometry: StateFlow<KolamGeometry> = _geometry.asStateFlow()

    val savedDesigns: StateFlow<List<KolamDesign>> = repository.allDesigns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dotPresets: StateFlow<List<DotPreset>> = repository.allDotPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialStartupSettings)

    private val _learnState = MutableStateFlow(LearnPlaybackState())
    val learnState: StateFlow<LearnPlaybackState> = _learnState.asStateFlow()

    private val _tracePracticeState = MutableStateFlow(TracePracticeUiState())
    val tracePracticeState: StateFlow<TracePracticeUiState> = _tracePracticeState.asStateFlow()

    private val _drawState = MutableStateFlow(DrawUiState())
    val drawState: StateFlow<DrawUiState> = _drawState.asStateFlow()

    private val _sikkuHistory = MutableStateFlow<List<GeneratedSikkuHistoryItem>>(emptyList())
    val sikkuHistory: StateFlow<List<GeneratedSikkuHistoryItem>> = _sikkuHistory.asStateFlow()
    private var sikkuHistoryCounter = 0L

    private val _arState = MutableStateFlow(
        ArUiState(
            instances = listOf(
                ArDesignInstance(
                    id = AR_PRIMARY_INSTANCE_ID,
                    design = initialDesign
                )
            ),
            selectedInstanceId = AR_PRIMARY_INSTANCE_ID
        )
    )
    val arState: StateFlow<ArUiState> = _arState.asStateFlow()

    private val _galleryState = MutableStateFlow(GalleryUiState())
    val galleryState: StateFlow<GalleryUiState> = _galleryState.asStateFlow()

    val filteredGalleryDesigns: StateFlow<List<KolamDesign>> = combine(
        savedDesigns,
        _galleryState
    ) { list, state ->
        list.filter { d ->
            val matchesFilter = when (state.filter) {
                GalleryFilter.SAVED -> !d.isPreloaded
                GalleryFilter.EXTRACTED -> false
                GalleryFilter.ALL -> true
                GalleryFilter.FAVORITES -> d.isFavorite
            }
            val matchesQuery = state.searchQuery.isBlank() ||
                d.name.contains(state.searchQuery, ignoreCase = true) ||
                d.formula.contains(state.searchQuery, ignoreCase = true) ||
                d.description.contains(state.searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Modal sheet / dialog states
    private val _showDotsSheet = MutableStateFlow(false)
    val showDotsSheet: StateFlow<Boolean> = _showDotsSheet.asStateFlow()

    private val _showSettingsSheet = MutableStateFlow(false)
    val showSettingsSheet: StateFlow<Boolean> = _showSettingsSheet.asStateFlow()

    private val _settingsStartOnArCamera = MutableStateFlow(false)
    val settingsStartOnArCamera: StateFlow<Boolean> = _settingsStartOnArCamera.asStateFlow()

    private val _settingsStartOnCloudBackup = MutableStateFlow(false)
    val settingsStartOnCloudBackup: StateFlow<Boolean> = _settingsStartOnCloudBackup.asStateFlow()

    private val _showShareSheet = MutableStateFlow(false)
    val showShareSheet: StateFlow<Boolean> = _showShareSheet.asStateFlow()

    private val _showPdfSheet = MutableStateFlow(false)
    val showPdfSheet: StateFlow<Boolean> = _showPdfSheet.asStateFlow()

    private val _showVideoSheet = MutableStateFlow(false)
    val showVideoSheet: StateFlow<Boolean> = _showVideoSheet.asStateFlow()

    private val _showPaletteSheet = MutableStateFlow(false)
    val showPaletteSheet: StateFlow<Boolean> = _showPaletteSheet.asStateFlow()

    private val _showSplatterSheet = MutableStateFlow(false)
    val showSplatterSheet: StateFlow<Boolean> = _showSplatterSheet.asStateFlow()

    private val _showLookAndFeelSheet = MutableStateFlow(false)
    val showLookAndFeelSheet: StateFlow<Boolean> = _showLookAndFeelSheet.asStateFlow()

    private var exploreInitialized = false
    private val _uploadedExploreEntries = MutableStateFlow<List<ExploreKolamEntry>>(emptyList())
    val uploadedExploreEntries: StateFlow<List<ExploreKolamEntry>> = _uploadedExploreEntries.asStateFlow()

    private val _exploreEntries = MutableStateFlow<List<ExploreKolamEntry>>(emptyList())
    val exploreEntries: StateFlow<List<ExploreKolamEntry>> = _exploreEntries.asStateFlow()

    private val _exploreLoading = MutableStateFlow(false)
    val exploreLoading: StateFlow<Boolean> = _exploreLoading.asStateFlow()

    private val _exploreImporting = MutableStateFlow(false)
    val exploreImporting: StateFlow<Boolean> = _exploreImporting.asStateFlow()

    private val _importDialogInput = MutableStateFlow<String?>(null)
    val importDialogInput: StateFlow<String?> = _importDialogInput.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _extractedKolams = MutableStateFlow<List<SavedExtractedKolam>>(emptyList())
    val extractedKolams: StateFlow<List<SavedExtractedKolam>> = _extractedKolams.asStateFlow()

    val filteredExtractedKolams: StateFlow<List<SavedExtractedKolam>> = combine(
        _extractedKolams,
        _galleryState
    ) { list, state ->
        val q = state.searchQuery.trim()
        if (q.isEmpty()) list
        else list.filter { item ->
            item.designName.contains(q, ignoreCase = true) ||
                item.category.label.contains(q, ignoreCase = true) ||
                item.symmetry.contains(q, ignoreCase = true) ||
                item.estimatedGrid.badgeLabel.contains(q, ignoreCase = true) ||
                item.tags.any { it.contains(q, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _extractSession = MutableStateFlow(ExtractKolamSessionState())
    val extractSession: StateFlow<ExtractKolamSessionState> = _extractSession.asStateFlow()

    private val _undoDeleteExtractedEvents = MutableSharedFlow<SavedExtractedKolam>(extraBufferCapacity = 4)
    val undoDeleteExtractedEvents = _undoDeleteExtractedEvents.asSharedFlow()

    private val photoAiAnalyzer by lazy { KolamPhotoAiAnalyzer() }
    private var extractRecomputeJob: Job? = null
    private var extractAiJob: Job? = null
    private var extractRedrawJob: Job? = null
    private val pendingExtractedDeletes = mutableMapOf<String, Job>()

    private val cloudSync = CloudSyncCoordinator(
        appContext = application.applicationContext,
        localRepository = repository,
        scope = viewModelScope,
        onEmitMessage = { msg -> emitMessage(msg) },
        onExploreDataRestored = { refreshExploreUploadsFromDisk() },
        onExtractedDesignsRestored = { refreshExtractedKolamsFromDisk() }
    )
    val cloudSyncState: StateFlow<CloudSyncUiState> = cloudSync.uiState

    private var saved3dAreasObserverStarted = false

    val saved3dAreas: StateFlow<List<ExploreKolamEntry>> = repository.allSaved3dAreas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun loadExploreCatalogIfNeeded() {
        if (!saved3dAreasObserverStarted) {
            saved3dAreasObserverStarted = true
            viewModelScope.launch {
                repository.allSaved3dAreas.collect { roomAreas ->
                    if (exploreInitialized) {
                        val non3dUploads = _uploadedExploreEntries.value.filterNot {
                            it.is3dGadapaArea || it.isPure3dModel
                        }
                        val mergedUploads = (roomAreas + non3dUploads)
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAtMs }
                        _uploadedExploreEntries.value = mergedUploads
                        _exploreEntries.value = mergedUploads
                    }
                }
            }
        }
        if (exploreInitialized || _exploreLoading.value) return
        _exploreLoading.value = true
        viewModelScope.launch {
            val uploads = withContext(Dispatchers.IO) {
                val fileUploads = ExploreUploadStore.loadUploads(getApplication())
                val area3dEntries = repository.getSaved3dAreasOnce()
                (area3dEntries + fileUploads)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
            }
            exploreInitialized = true
            _uploadedExploreEntries.value = uploads
            _exploreEntries.value = uploads
            _exploreLoading.value = false
            val imagePaths = uploads.mapNotNull { it.localImagePath }
            if (imagePaths.isNotEmpty()) {
                viewModelScope.launch(Dispatchers.IO) {
                    ExploreThumbnailCache.prewarmThumbnails(imagePaths, maxDimPx = 720, limit = 6)
                }
            }
        }
    }

    fun refreshExploreUploadsFromDisk() {
        viewModelScope.launch {
            val uploads = withContext(Dispatchers.IO) {
                val fileUploads = ExploreUploadStore.loadUploads(getApplication())
                val area3dEntries = repository.getSaved3dAreasOnce()
                (area3dEntries + fileUploads)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAtMs }
            }
            exploreInitialized = true
            _uploadedExploreEntries.value = uploads
            _exploreEntries.value = uploads
        }
    }

    fun selectExploreKolam(entry: ExploreKolamEntry) {
        openExploreInPractice(entry)
    }

    fun openExploreInPractice(entry: ExploreKolamEntry) {
        hapticClick()
        userChangedHomeSubTab = true
        _homeExploreSelected.value = false
        _openedPracticeFromExplore.value = true
        _learnState.update { it.copy(hideUi = false) }
        viewModelScope.launch(Dispatchers.Default) {
            val geom = PrastaramEngine.analyzeGeometry(entry.design)
            withContext(Dispatchers.Main) {
                applyActiveDesignResettingStage(entry.design, precomputedGeometry = geom)
                _currentTab.value = AppDestination.LEARN
                emitMessage("Loaded \"${entry.title}\" for Practice")
            }
        }
    }

    fun openExploreInDraw(
        entry: ExploreKolamEntry,
        traceFramePath: String? = entry.localImagePath
    ) {
        hapticClick()
        viewModelScope.launch(Dispatchers.Default) {
            val geom = PrastaramEngine.analyzeGeometry(entry.design)
            val resolvedTracePath = if (
                entry.sourceType == ExploreUploadSource.DRAW_STUDIO &&
                traceFramePath == entry.localImagePath
            ) {
                null
            } else {
                traceFramePath ?: entry.localImagePath
            }
            withContext(Dispatchers.Main) {
                applyActiveDesignResettingStage(entry.design, precomputedGeometry = geom)
                _drawState.update {
                    it.copy(
                        traceReferenceImagePath = resolvedTracePath
                    )
                }
                _currentTab.value = AppDestination.DRAW
                val msg = if (entry.is3dGadapaArea) {
                    "Tracing \"${entry.title}\" in Draw Canvas"
                } else {
                    "Opened \"${entry.title}\" in Draw"
                }
                emitMessage(msg)
            }
        }
    }

    fun setTraceReferenceOpacity(opacity: Float) {
        _drawState.update { it.copy(traceReferenceOpacity = opacity.coerceIn(0.08f, 0.75f)) }
    }

    fun clearTraceReference() {
        hapticTick()
        _drawState.update { it.copy(traceReferenceImagePath = null) }
    }

    fun placeExploreInAr(
        entry: ExploreKolamEntry,
        framePathOverride: String? = null,
        viewModeOverride: Gadapa3dViewMode? = null,
        geometryTypeOverride: Gadapa3dGeometryType? = null,
        reliefDepthOverride: Float? = null
    ) {
        if (!settings.value.enable3dFeatures) {
            emitMessage("Enable 3D & AR features in Settings first")
            return
        }
        val imagePath = when {
            framePathOverride != null -> framePathOverride
            entry.sourceType == ExploreUploadSource.DRAW_STUDIO -> null
            else -> entry.localImagePath
        }
        val resolvedMode = viewModeOverride ?: entry.area3dViewMode
        val use3dSlab = resolvedMode == Gadapa3dViewMode.SLAB_3D
        val resolvedGeometry = geometryTypeOverride ?: entry.area3dGeometryType
        val resolvedRelief = (reliefDepthOverride ?: entry.area3dReliefDepth).coerceIn(0f, 1f)
        addArDesignInstance(
            design = entry.design,
            overlayImagePath = imagePath,
            is3dSlabMode = use3dSlab,
            geometryType3d = resolvedGeometry,
            reliefDepth3d = resolvedRelief
        )
        _currentTab.value = AppDestination.AR
        emitMessage(
            if (use3dSlab) {
                "Placed 3D ${resolvedGeometry.label} \"${entry.title}\" in AR"
            } else {
                "Placed \"${entry.title}\" in AR"
            }
        )
    }

    fun saveExplore3dArea(
        title: String,
        viewMode: Gadapa3dViewMode,
        category: ExploreCategory,
        croppedBitmap: Bitmap,
        geometryType: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
        reliefDepth: Float = 0.75f,
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (_exploreImporting.value) return
        _exploreImporting.value = true
        viewModelScope.launch {
            val currentSettings = settings.value
            val result = withContext(Dispatchers.IO) {
                Explore3dAreaStore.saveCroppedAreaWithEntity(
                    context = getApplication(),
                    title = title,
                    viewMode = viewMode,
                    category = category,
                    croppedBitmap = croppedBitmap,
                    geometryType = geometryType,
                    reliefDepth = reliefDepth,
                    applyWatermark = currentSettings.watermarkEnabled,
                    watermarkName = currentSettings.resolvedShareWatermark
                ).map { (entity, entry) ->
                    repository.save3dAreaEntity(entity)
                    entry
                }
            }
            _exploreImporting.value = false
            result.onSuccess { added ->
                hapticDoubleClick()
                val nextUploads = listOf(added) + _uploadedExploreEntries.value.filterNot { it.id == added.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Saved \"${added.title}\" (3D ${geometryType.label}) to Explore")
                onFinished(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to save 3D Gadapa design")
                onFinished(false)
            }
        }
    }

    fun saveExplorePure3dModel(
        title: String,
        category: ExploreCategory,
        isolatedBitmap: Bitmap,
        rawBitmap: Bitmap,
        meshData: com.example.engine.Pure3dMeshData,
        isolationMode: com.example.engine.Pure3dIsolationMode,
        depthScale: Float,
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (_exploreImporting.value) return
        _exploreImporting.value = true
        viewModelScope.launch {
            val currentSettings = settings.value
            val result = withContext(Dispatchers.IO) {
                Explore3dAreaStore.savePure3dModelWithEntity(
                    context = getApplication(),
                    title = title,
                    category = category,
                    isolatedBitmap = isolatedBitmap,
                    rawBitmap = rawBitmap,
                    meshData = meshData,
                    isolationMode = isolationMode,
                    depthScale = depthScale,
                    applyWatermark = currentSettings.watermarkEnabled,
                    watermarkName = currentSettings.resolvedShareWatermark
                ).map { (entity, entry) ->
                    repository.save3dAreaEntity(entity)
                    entry
                }
            }
            _exploreImporting.value = false
            result.onSuccess { added ->
                hapticDoubleClick()
                val nextUploads = (listOf(added) + _uploadedExploreEntries.value.filterNot { it.id == added.id })
                    .distinctBy { it.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Saved 3D model \"${added.title}\" to Explore")
                onFinished(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to save 3D model")
                onFinished(false)
            }
        }
    }

    fun importExploreDesign(
        uri: Uri,
        sourceType: ExploreUploadSource,
        title: String,
        category: ExploreCategory,
        skipAutoWatermark: Boolean = false,
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (_exploreImporting.value) return
        _exploreImporting.value = true
        viewModelScope.launch {
            val currentSettings = settings.value
            val shouldWatermark = !skipAutoWatermark &&
                sourceType == ExploreUploadSource.CAMERA &&
                currentSettings.watermarkEnabled
            val result = withContext(Dispatchers.IO) {
                ExploreUploadStore.importFromUri(
                    context = getApplication(),
                    uri = uri,
                    sourceType = sourceType,
                    title = title,
                    category = category,
                    applyWatermark = shouldWatermark,
                    watermarkName = currentSettings.resolvedShareWatermark
                )
            }
            _exploreImporting.value = false
            result.onSuccess { added ->
                hapticDoubleClick()
                val nextUploads = listOf(added) + _uploadedExploreEntries.value.filterNot { it.id == added.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Added \"${added.title}\" to ${added.category.label}")
                onFinished(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to import design")
                onFinished(false)
            }
        }
    }

    fun importExploreBatch(
        uris: List<Uri>,
        sourceType: ExploreUploadSource,
        albumTitlePrefix: String,
        category: ExploreCategory,
        onFinished: (Boolean) -> Unit = {}
    ) {
        if (_exploreImporting.value || uris.isEmpty()) return
        _exploreImporting.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExploreUploadStore.importBatchFromUris(
                    context = getApplication(),
                    uris = uris,
                    sourceType = sourceType,
                    albumTitlePrefix = albumTitlePrefix,
                    category = category
                )
            }
            _exploreImporting.value = false
            result.onSuccess { addedList ->
                hapticDoubleClick()
                val addedIds = addedList.mapTo(HashSet()) { it.id }
                val nextUploads = addedList + _uploadedExploreEntries.value.filterNot { it.id in addedIds }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                val countLabel = if (addedList.size == 1) "1 photo" else "${addedList.size} photos"
                emitMessage("Added $countLabel from ${sourceType.label} to ${category.label}")
                onFinished(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to import album photos")
                onFinished(false)
            }
        }
    }

    fun deleteExploreUpload(entry: ExploreKolamEntry) {
        if (!entry.isUserUploaded) return
        hapticHeavy()
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) {
                if (entry.is3dGadapaArea || entry.isPure3dModel) {
                    repository.deleteSaved3dArea(entry.id)
                    Explore3dAreaStore.deleteArea(getApplication(), entry.id)
                    true
                } else {
                    ExploreUploadStore.deleteUpload(getApplication(), entry.id)
                }
            }
            if (removed) {
                val nextUploads = _uploadedExploreEntries.value.filterNot { it.id == entry.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Deleted \"${entry.title}\"")
            } else {
                emitMessage("Could not delete \"${entry.title}\"")
            }
        }
    }

    fun updateExplorePhotoBitmap(
        entry: ExploreKolamEntry,
        editedBitmap: Bitmap,
        onFinished: (ExploreKolamEntry?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                if (entry.isUserUploaded && !entry.is3dGadapaArea && !entry.isPure3dModel) {
                    ExploreUploadStore.replaceUploadBitmap(
                        context = getApplication(),
                        entryId = entry.id,
                        editedBitmap = editedBitmap
                    )
                } else {
                    ExploreUploadStore.saveEditedBitmapAsNewUpload(
                        context = getApplication(),
                        editedBitmap = editedBitmap,
                        title = "${entry.title} (Edited)",
                        category = entry.category,
                        sourceType = entry.sourceType
                    )
                }
            }
            result.onSuccess { updated ->
                hapticDoubleClick()
                val replaced = _uploadedExploreEntries.value.any { it.id == updated.id }
                val nextUploads = if (replaced) {
                    _uploadedExploreEntries.value.map { if (it.id == updated.id) updated else it }
                } else {
                    listOf(updated) + _uploadedExploreEntries.value
                }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage(
                    if (replaced) "Updated \"${updated.title}\""
                    else "Saved edited copy \"${updated.title}\""
                )
                onFinished(updated)
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not save edited photo")
                onFinished(null)
            }
        }
    }

    fun saveEditedPhotoToExplore(
        editedBitmap: Bitmap,
        title: String,
        category: ExploreCategory = ExploreCategory.IMPORTED,
        sourceType: ExploreUploadSource = ExploreUploadSource.CAMERA,
        onFinished: (ExploreKolamEntry?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExploreUploadStore.saveEditedBitmapAsNewUpload(
                    context = getApplication(),
                    editedBitmap = editedBitmap,
                    title = title,
                    category = category,
                    sourceType = sourceType
                )
            }
            result.onSuccess { added ->
                hapticDoubleClick()
                val nextUploads = listOf(added) + _uploadedExploreEntries.value.filterNot { it.id == added.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Saved \"${added.title}\" to Explore")
                onFinished(added)
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not save photo to Explore")
                onFinished(null)
            }
        }
    }

    private val undoStack = ArrayDeque<KolamDesign>()
    private val redoStack = ArrayDeque<KolamDesign>()
    private var playbackJob: Job? = null
    private var drawZoomAnimJob: Job? = null
    private var learnZoomAnimJob: Job? = null
    private var particleCleanupJob: Job? = null
    private var drawZoomTarget: Float = 1f
    private var learnZoomTarget: Float = 1f
    private var lastTrailParticleMs: Long = 0L
    private var particleCounter = 0L
    @Volatile
    private var initialDbRestored = false

    private fun createBlankWorkspaceDesign(): KolamDesign {
        val dots = PrastaramEngine.generateSquareDots(5, 5)
        return KolamDesign(
            id = 0L,
            name = "Blank 5×5 Pulli",
            description = "Fresh Pulli lattice",
            family = GridFamily.SQUARE,
            formula = "5×5",
            squareRows = 5,
            squareCols = 5,
            dots = dots,
            openGates = emptyMap(),
            isPreloaded = false
        )
    }

    fun hapticTick() {
        KolamHaptics.tick(getApplication(), settings.value.hapticFeedbackEnabled)
    }

    fun hapticClick() {
        KolamHaptics.click(getApplication(), settings.value.hapticFeedbackEnabled)
    }

    fun hapticHeavy() {
        KolamHaptics.heavy(getApplication(), settings.value.hapticFeedbackEnabled)
    }

    fun hapticDoubleClick() {
        KolamHaptics.doubleClick(getApplication(), settings.value.hapticFeedbackEnabled)
    }

    private fun applyActiveDesignResettingStage(
        design: KolamDesign,
        precomputedGeometry: KolamGeometry? = null
    ) {
        undoStack.clear()
        redoStack.clear()
        playbackJob?.cancel()
        playbackJob = null
        learnZoomAnimJob?.cancel()
        drawZoomAnimJob?.cancel()
        learnZoomTarget = 1f
        drawZoomTarget = 1f
        val newGeom = precomputedGeometry ?: PrastaramEngine.analyzeGeometry(design)
        _activeDesign.value = design
        _geometry.value = newGeom
        val centerX = (newGeom.minX + newGeom.maxX) * 0.5f
        val centerY = (newGeom.minY + newGeom.maxY) * 0.5f
        _drawState.update { it.copy(canUndo = false, canRedo = false, zoom = 1f, panX = 0f, panY = 0f) }
        _learnState.update {
            it.copy(
                isPlaying = false,
                progress = 1f,
                isHoldingFullPreview = false,
                resumeAfterFullPreview = false,
                zoom = 1f,
                panX = 0f,
                panY = 0f,
                boxCenterX = centerX,
                boxCenterY = centerY,
                highlightedDotLineKey = null
            )
        }
    }

    init {
        if (initialStartupSettings.homeStartTab == HomeStartTab.EXPLORE) {
            loadExploreCatalogIfNeeded()
        }
        refreshExtractedKolamsFromDisk()
        viewModelScope.launch(Dispatchers.IO) {
            val persistedSettings = repository.settings.first()
            SettingsPreferences.writeStartupSnapshot(getApplication(), persistedSettings)
            withContext(Dispatchers.Main) {
                if (!userChangedHomeSubTab) {
                    val startExplore = persistedSettings.homeStartTab == HomeStartTab.EXPLORE
                    if (_homeExploreSelected.value != startExplore) {
                        _homeExploreSelected.value = startExplore
                    }
                    if (startExplore) {
                        loadExploreCatalogIfNeeded()
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
            val remaining = repository.getAllDesignsOnce()
            val lastActiveId = repository.getLastActiveDesignId()
            val restored = when {
                lastActiveId > 0L -> remaining.firstOrNull { it.id == lastActiveId }
                    ?: remaining.firstOrNull()
                    ?: createBlankWorkspaceDesign()
                remaining.isNotEmpty() -> remaining.first()
                else -> createBlankWorkspaceDesign()
            }
            if (restored.id != lastActiveId) {
                repository.setLastActiveDesignId(restored.id)
            }
            val restoredGeometry = PrastaramEngine.analyzeGeometry(design = restored)
            withContext(Dispatchers.Main) {
                applyActiveDesignResettingStage(restored, precomputedGeometry = restoredGeometry)
                initialDbRestored = true
            }
            repository.ensureDotPresetsSeededIfEmpty()
        }
        // Keep activeDesign favorite flag synced and clear activeDesign if deleted from Room
        viewModelScope.launch {
            savedDesigns.collect { list ->
                if (!initialDbRestored) return@collect
                val cur = _activeDesign.value
                if (cur.id != 0L) {
                    val match = list.firstOrNull { it.id == cur.id }
                    if (match != null) {
                        if (match.isFavorite != cur.isFavorite) {
                            _activeDesign.update { it.copy(isFavorite = match.isFavorite) }
                        }
                    } else {
                        // Active design was removed from Saved/Gallery — immediately replace it
                        val replacement = list.firstOrNull() ?: createBlankWorkspaceDesign()
                        applyActiveDesignResettingStage(replacement)
                        viewModelScope.launch(Dispatchers.IO) {
                            repository.setLastActiveDesignId(replacement.id)
                        }
                    }
                }
            }
        }
        // Mirror persisted AR Snap-to-Grid preference into live AR UI state
        viewModelScope.launch {
            settings.collect { appSettings ->
                val persistedSnap = appSettings.arSnapToGrid
                if (_arState.value.snapToGridEnabled != persistedSnap) {
                    val step = ArDotMatrixSnapper.gridStepNorm(appSettings.dotSpacingPx)
                    _arState.update { cur ->
                        if (persistedSnap) {
                            cur.copy(
                                snapToGridEnabled = true,
                                instances = cur.instances.map { inst -> snapInstanceToMatrix(inst, step) }
                            )
                        } else {
                            cur.copy(
                                snapToGridEnabled = false,
                                instances = cur.instances.map { inst ->
                                    inst.copy(
                                        rawOffsetX = inst.offsetX,
                                        rawOffsetZ = inst.offsetZ,
                                        rawRotationDeg = inst.rotationDeg
                                    )
                                }
                            )
                        }
                    }
                }
                val persistedAutoTrack = appSettings.arAutoTrackSurface
                if (_arState.value.autoDetectEnabled != persistedAutoTrack) {
                    _arState.update { cur ->
                        cur.copy(
                            autoDetectEnabled = persistedAutoTrack,
                            detectedStatusLabel = if (persistedAutoTrack) {
                                "Auto tracking · Drag anytime to move"
                            } else {
                                "Manual placement · Drag to move"
                            }
                        )
                    }
                }
            }
        }
        // Keep the primary AR instance's design synced when the active canvas design changes,
        // without altering any placed instance positions, rotations, scales, or heights.
        viewModelScope.launch {
            _activeDesign.collect { active ->
                _arState.update { cur ->
                    if (cur.instances.isEmpty()) {
                        cur.copy(
                            instances = listOf(
                                ArDesignInstance(
                                    id = AR_PRIMARY_INSTANCE_ID,
                                    design = active
                                )
                            ),
                            selectedInstanceId = AR_PRIMARY_INSTANCE_ID
                        )
                    } else if (cur.instances.any { it.id == AR_PRIMARY_INSTANCE_ID }) {
                        cur.copy(
                            instances = cur.instances.map { inst ->
                                if (inst.id == AR_PRIMARY_INSTANCE_ID) inst.copy(design = active) else inst
                            }
                        )
                    } else {
                        cur
                    }
                }
            }
        }
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun setHomeExploreSelected(explore: Boolean) {
        userChangedHomeSubTab = true
        if (_homeExploreSelected.value != explore) {
            hapticTick()
        }
        _homeExploreSelected.value = explore
        if (explore) {
            _openedPracticeFromExplore.value = false
            if (_learnState.value.hideUi) {
                _learnState.update { it.copy(hideUi = false) }
            }
            loadExploreCatalogIfNeeded()
        }
    }

    fun playActiveDesignInLearn() {
        userChangedHomeSubTab = true
        _homeExploreSelected.value = false
        _openedPracticeFromExplore.value = false
        _learnState.update { it.copy(hideUi = false) }
        _currentTab.value = AppDestination.LEARN
        startPlayback()
    }

    fun selectTab(dest: AppDestination) {
        if (dest == AppDestination.AR && !settings.value.enable3dFeatures) {
            emitMessage("3D & AR features are turned off in Settings")
            return
        }
        if (dest == AppDestination.LEARN && _currentTab.value == AppDestination.LEARN) {
            if (_learnState.value.hideUi) {
                setLearnHideUi(false)
                return
            }
            val s = settings.value
            if (s.homeQuickToggleEnabled) {
                if (!_homeExploreSelected.value && (_openedPracticeFromExplore.value || s.homeStartTab == HomeStartTab.EXPLORE)) {
                    setHomeExploreSelected(true)
                    return
                } else if (_homeExploreSelected.value && s.homeStartTab == HomeStartTab.LEARN) {
                    setHomeExploreSelected(false)
                    return
                }
            }
            return
        }
        if (_currentTab.value != dest) {
            hapticTick()
        }
        _currentTab.value = dest
        if (dest != AppDestination.LEARN) {
            pausePlayback()
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hapticFeedbackEnabled = enabled) }
        }
        if (enabled) {
            KolamHaptics.click(getApplication(), enabled = true)
        }
    }

    fun setTransparentThemeEnabled(enabled: Boolean) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(transparentThemeEnabled = enabled) }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        setThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun toggleDarkMode() {
        val cur = settings.value.themeMode
        setThemeMode(if (cur == AppThemeMode.LIGHT) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun setThemeMode(mode: AppThemeMode) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    themeMode = mode,
                    isDarkMode = mode.isDarkFamily
                )
            }
        }
    }

    fun cycleThemeMode() {
        val modes = AppThemeMode.entries
        val cur = settings.value.themeMode
        val next = modes[(modes.indexOf(cur) + 1) % modes.size]
        setThemeMode(next)
        emitMessage("Theme: ${next.label}")
    }

    fun setThemePalette(palette: AppThemePalette) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    themePalette = palette,
                    activeCustomThemeId = null,
                    materialYouEnabled = false
                )
            }
        }
        emitMessage("Theme Platter: ${palette.label}")
    }

    fun setMaterialYouEnabled(enabled: Boolean) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    materialYouEnabled = enabled,
                    activeCustomThemeId = if (enabled) null else it.activeCustomThemeId
                )
            }
        }
    }

    fun selectCustomTheme(themeId: String) {
        val target = settings.value.customThemes.firstOrNull { it.id == themeId } ?: return
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    activeCustomThemeId = target.id,
                    materialYouEnabled = false
                )
            }
        }
        emitMessage("Custom Theme: ${target.cleanName}")
    }

    fun saveCustomTheme(
        theme: com.example.ui.theme.CustomUiTheme,
        applyImmediately: Boolean = true
    ) {
        val sanitized = theme.copy(
            name = theme.cleanName,
            primaryHex = com.example.ui.theme.CustomUiTheme.normalizeHex(theme.primaryHex, "#4C4ECD"),
            secondaryHex = com.example.ui.theme.CustomUiTheme.normalizeHex(theme.secondaryHex, "#7478F8"),
            tertiaryHex = com.example.ui.theme.CustomUiTheme.normalizeHex(theme.tertiaryHex, "#00897B"),
            surfaceTintStrength = theme.surfaceTintStrength.coerceIn(0f, 0.22f)
        )
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { current ->
                val existingIdx = current.customThemes.indexOfFirst { it.id == sanitized.id }
                val updatedList = if (existingIdx >= 0) {
                    current.customThemes.toMutableList().apply { set(existingIdx, sanitized) }
                } else {
                    (listOf(sanitized) + current.customThemes).take(com.example.ui.theme.CustomUiTheme.MAX_SAVED_THEMES)
                }
                current.copy(
                    customThemes = updatedList,
                    activeCustomThemeId = if (applyImmediately) sanitized.id else current.activeCustomThemeId,
                    materialYouEnabled = if (applyImmediately) false else current.materialYouEnabled
                )
            }
        }
        emitMessage("Saved theme: ${sanitized.cleanName}")
    }

    fun deleteCustomTheme(themeId: String) {
        val target = settings.value.customThemes.firstOrNull { it.id == themeId } ?: return
        hapticTick()
        viewModelScope.launch {
            repository.updateSettings { current ->
                val remaining = current.customThemes.filterNot { it.id == themeId }
                val nextActiveId = if (current.activeCustomThemeId == themeId) null else current.activeCustomThemeId
                current.copy(
                    customThemes = remaining,
                    activeCustomThemeId = nextActiveId
                )
            }
        }
        emitMessage("Deleted theme: ${target.cleanName}")
    }

    fun setSmoothMotionEnabled(enabled: Boolean) {
        hapticTick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(smoothMotionEnabled = enabled) }
        }
    }

    fun setCompactModeEnabled(enabled: Boolean) {
        hapticTick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(compactModeEnabled = enabled) }
        }
    }

    fun setHomeQuickToggleEnabled(enabled: Boolean) {
        hapticTick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(homeQuickToggleEnabled = enabled) }
        }
        if (!enabled) {
            userChangedHomeSubTab = true
            val startExplore = settings.value.homeStartTab == HomeStartTab.EXPLORE
            _homeExploreSelected.value = startExplore
            _openedPracticeFromExplore.value = false
            if (startExplore) loadExploreCatalogIfNeeded()
        }
    }

    fun setHomeStartTab(tab: HomeStartTab) {
        hapticClick()
        userChangedHomeSubTab = true
        val startExplore = tab == HomeStartTab.EXPLORE
        _homeExploreSelected.value = startExplore
        _openedPracticeFromExplore.value = false
        if (startExplore) loadExploreCatalogIfNeeded()
        viewModelScope.launch {
            repository.updateSettings { it.copy(homeStartTab = tab) }
        }
        emitMessage("Home starts on ${tab.label}")
    }

    fun setEnable3dFeatures(enabled: Boolean) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(enable3dFeatures = enabled) }
        }
        if (!enabled) {
            _settingsStartOnArCamera.value = false
            if (_currentTab.value == AppDestination.AR) {
                _currentTab.value = AppDestination.LEARN
            }
        }
        emitMessage(if (enabled) "3D & AR features turned on" else "3D & AR features turned off")
    }

    fun setWatermarkEnabled(enabled: Boolean) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(watermarkEnabled = enabled) }
        }
        emitMessage(if (enabled) "Watermark turned on" else "Watermark turned off")
    }

    private var watermarkSaveJob: Job? = null

    fun setShareWatermarkName(name: String) {
        val sanitized = name
            .replace('\n', ' ')
            .take(com.example.data.AppSettings.MAX_WATERMARK_LENGTH)
        watermarkSaveJob?.cancel()
        watermarkSaveJob = viewModelScope.launch {
            delay(320L)
            repository.updateSettings { it.copy(shareWatermarkName = sanitized) }
        }
    }

    fun resetShareWatermarkName() {
        hapticClick()
        watermarkSaveJob?.cancel()
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(shareWatermarkName = com.example.data.AppSettings.DEFAULT_SHARE_WATERMARK)
            }
        }
        emitMessage("Share watermark reset to ${com.example.data.AppSettings.DEFAULT_SHARE_WATERMARK}")
    }

    fun resetSettingsToDefaults() {
        hapticDoubleClick()
        watermarkSaveJob?.cancel()
        viewModelScope.launch {
            repository.updateSettings { com.example.data.AppSettings() }
            _drawState.update { it.copy(mirrorEnabled = true) }
            emitMessage("Preferences restored to defaults")
        }
    }

    fun setShowDotsSheet(show: Boolean) { _showDotsSheet.value = show }
    fun setShowSettingsSheet(show: Boolean) {
        if (!show) {
            _settingsStartOnArCamera.value = false
            _settingsStartOnCloudBackup.value = false
        }
        _showSettingsSheet.value = show
    }

    fun openArCameraSettings() {
        hapticTick()
        _settingsStartOnCloudBackup.value = false
        _settingsStartOnArCamera.value = settings.value.enable3dFeatures
        _showSettingsSheet.value = true
    }

    fun openCloudBackupSettings() {
        hapticTick()
        _settingsStartOnArCamera.value = false
        _settingsStartOnCloudBackup.value = true
        _showSettingsSheet.value = true
    }

    // --- Cloud Backup & Cross-Device Sync Actions ---

    fun attemptSilentCloudSignIn(activity: Activity) {
        cloudSync.attemptSilentAutoSignIn(activity)
    }

    fun signInWithGoogleForCloudSync(activity: Activity) {
        hapticClick()
        cloudSync.signInWithGoogle(activity)
    }

    fun createLinkedDriveBackupFile(uri: Uri) {
        hapticClick()
        cloudSync.onCreateLinkedDriveBackupFile(uri)
    }

    fun openExistingLinkedDriveBackupFile(uri: Uri) {
        hapticClick()
        cloudSync.onOpenExistingLinkedDriveBackupFile(uri)
    }

    fun consumePendingDriveConsent() {
        cloudSync.consumePendingConsentIntentSender()
    }

    fun handleGoogleDriveConsentResult(activity: Activity?, resultCode: Int, data: Intent?) {
        cloudSync.handleDriveConsentResult(activity, resultCode, data)
    }

    fun signOutFromCloudSync() {
        hapticClick()
        cloudSync.signOut()
    }

    fun setCloudAutoSyncEnabled(enabled: Boolean) {
        hapticTick()
        cloudSync.setAutoSyncEnabled(enabled)
    }

    fun backupAllToCloud() {
        hapticClick()
        cloudSync.backupNow()
    }

    fun restoreAndMergeFromCloud() {
        hapticClick()
        cloudSync.restoreAndMergeFromCloud(includeSettings = true, preferCloudOnConflict = true)
    }

    fun restoreSettingsOnlyFromCloud() {
        hapticClick()
        cloudSync.restoreSettingsOnlyFromCloud()
    }

    fun clearCloudSyncError() {
        cloudSync.clearError()
    }

    override fun onCleared() {
        cloudSync.dispose()
        super.onCleared()
    }

    fun setShowShareSheet(show: Boolean) { _showShareSheet.value = show }
    fun setShowPdfSheet(show: Boolean) { _showPdfSheet.value = show }
    fun setShowVideoSheet(show: Boolean) { _showVideoSheet.value = show }
    fun setShowPaletteSheet(show: Boolean) { _showPaletteSheet.value = show }
    fun setShowSplatterSheet(show: Boolean) { _showSplatterSheet.value = show }
    fun setShowLookAndFeelSheet(show: Boolean) { _showLookAndFeelSheet.value = show }

    // --- Interactive Guided Trace Practice ---

    fun setTracePracticeEnabled(enabled: Boolean) {
        if (enabled) {
            _learnState.update { it.copy(isPlaying = false) }
            val segments = TracePracticeEngine.buildSegments(_geometry.value)
            if (segments.isEmpty()) {
                emitMessage("Add a Kolam pattern first to start Trace Practice")
                return
            }
            _tracePracticeState.value = TracePracticeUiState(
                enabled = true,
                segments = segments,
                currentSegmentIndex = 0,
                userTrail = emptyList(),
                liveCoverage = 0f,
                liveAccuracyPercent = 100,
                isCurrentlyOnPath = true,
                completedScores = emptyList(),
                isCompleted = false,
                overallScorePercent = 0,
                masteryTier = TraceMasteryTier.GREAT,
                hintPulseToken = 1
            )
            hapticClick()
        } else {
            _tracePracticeState.update { it.copy(enabled = false, userTrail = emptyList()) }
        }
    }

    fun restartTracePractice() {
        setTracePracticeEnabled(true)
    }

    fun appendTracePracticePoint(worldX: Float, worldY: Float) {
        val state = _tracePracticeState.value
        if (!state.enabled || state.isCompleted) return
        val segment = state.segments.getOrNull(state.currentSegmentIndex) ?: return

        val last = state.userTrail.lastOrNull()
        if (last != null && kotlin.math.hypot(worldX - last.x, worldY - last.y) < 0.045f) return

        val nextTrail = if (state.userTrail.size >= 420) {
            state.userTrail.drop(1) + GridPoint(worldX, worldY)
        } else {
            state.userTrail + GridPoint(worldX, worldY)
        }

        val eval = TracePracticeEngine.evaluateUserTrace(segment, nextTrail)
        if (eval.isSegmentCompleted) {
            completeCurrentTraceSegment(eval.accuracyPercent)
        } else {
            _tracePracticeState.update {
                it.copy(
                    userTrail = nextTrail,
                    liveCoverage = eval.coverageFraction,
                    liveAccuracyPercent = eval.accuracyPercent,
                    isCurrentlyOnPath = eval.isOnPath
                )
            }
        }
    }

    fun finishTracePracticeStroke() {
        val state = _tracePracticeState.value
        if (!state.enabled || state.isCompleted) return
        val segment = state.segments.getOrNull(state.currentSegmentIndex) ?: return
        if (state.userTrail.size < 4) {
            _tracePracticeState.update {
                it.copy(userTrail = emptyList(), liveCoverage = 0f, isCurrentlyOnPath = true)
            }
            return
        }
        val eval = TracePracticeEngine.evaluateUserTrace(segment, state.userTrail)
        if (eval.isSegmentCompleted || eval.coverageFraction >= 0.72f) {
            completeCurrentTraceSegment(eval.accuracyPercent)
        }
    }

    fun resetCurrentTraceStep() {
        val state = _tracePracticeState.value
        if (!state.enabled) return
        hapticClick()
        _tracePracticeState.update {
            it.copy(
                userTrail = emptyList(),
                liveCoverage = 0f,
                liveAccuracyPercent = 100,
                isCurrentlyOnPath = true
            )
        }
    }

    fun skipCurrentTraceStep() {
        val state = _tracePracticeState.value
        if (!state.enabled || state.isCompleted) return
        val scoreForSkip = if (state.userTrail.size >= 4) state.liveAccuracyPercent else 75
        completeCurrentTraceSegment(scoreForSkip)
    }

    fun triggerTraceHintPulse() {
        _tracePracticeState.update { it.copy(hintPulseToken = it.hintPulseToken + 1) }
        hapticClick()
    }

    private fun completeCurrentTraceSegment(segmentAccuracy: Int) {
        val state = _tracePracticeState.value
        val updatedScores = state.completedScores + segmentAccuracy.coerceIn(20, 100)
        val nextIndex = state.currentSegmentIndex + 1
        val finishedAll = nextIndex >= state.segments.size
        val avg = if (updatedScores.isNotEmpty()) {
            updatedScores.average().roundToInt().coerceIn(0, 100)
        } else {
            100
        }
        val tier = TracePracticeEngine.masteryTierFor(avg)
        if (finishedAll) {
            KolamHaptics.sikkuComplete(null, getApplication(), settings.value.hapticFeedbackEnabled)
            emitMessage("Trace Complete · $avg% (${tier.label})")
        } else {
            KolamHaptics.dotConnect(null, getApplication(), settings.value.hapticFeedbackEnabled)
        }
        _tracePracticeState.update {
            it.copy(
                currentSegmentIndex = if (finishedAll) state.segments.size else nextIndex,
                userTrail = emptyList(),
                liveCoverage = if (finishedAll) 1f else 0f,
                liveAccuracyPercent = avg,
                isCurrentlyOnPath = true,
                completedScores = updatedScores,
                isCompleted = finishedAll,
                overallScorePercent = avg,
                masteryTier = tier
            )
        }
    }
    fun openImportDialog(initialText: String = "") { _importDialogInput.value = initialText }
    fun closeImportDialog() { _importDialogInput.value = null }

    fun handleIncomingDeepLink(rawUri: String) {
        val parsed = KolamJsonCodec.parseImportPayload(rawUri)
        if (parsed != null) {
            _importDialogInput.value = rawUri
        }
    }

    // --- Active Design & Undo/Redo ---

    private fun pushHistory(previous: KolamDesign) {
        if (undoStack.size >= 50) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
        _drawState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    private fun commitDesign(
        newDesign: KolamDesign,
        recordUndo: Boolean = true,
        precomputedGeometry: KolamGeometry? = null
    ) {
        if (recordUndo) {
            pushHistory(_activeDesign.value)
        }
        _activeDesign.value = newDesign
        _geometry.value = precomputedGeometry ?: PrastaramEngine.analyzeGeometry(newDesign)
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        hapticClick()
        redoStack.addLast(_activeDesign.value)
        _activeDesign.value = prev
        _geometry.value = PrastaramEngine.analyzeGeometry(prev)
        _drawState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        hapticClick()
        undoStack.addLast(_activeDesign.value)
        _activeDesign.value = next
        _geometry.value = PrastaramEngine.analyzeGeometry(next)
        _drawState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    fun loadDesignIntoStudio(design: KolamDesign, targetTab: AppDestination) {
        hapticClick()
        val resolvedTab = if (targetTab == AppDestination.AR && !settings.value.enable3dFeatures) {
            AppDestination.LEARN
        } else {
            targetTab
        }
        if (resolvedTab == AppDestination.LEARN) {
            userChangedHomeSubTab = true
            _homeExploreSelected.value = false
            _openedPracticeFromExplore.value = false
        }
        applyActiveDesignResettingStage(design)
        _currentTab.value = resolvedTab
        if (design.id > 0L) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.setLastActiveDesignId(design.id)
            }
        }
    }

    // --- Interactive Gate Weaving & Dot Editing ---

    fun toggleGateAt(
        gateCoord: GateCoord,
        forceState: Boolean? = null,
        spawnParticles: Boolean = true
    ): Boolean = interactGateOnCanvas(
        gateCoord = gateCoord,
        forceState = forceState,
        spawnParticles = spawnParticles,
        triggerViewModelHaptic = true
    ) != GateToggleFeedback.NONE

    fun interactGateOnCanvas(
        gateCoord: GateCoord,
        forceState: Boolean? = null,
        spawnParticles: Boolean = true,
        triggerViewModelHaptic: Boolean = false
    ): GateToggleFeedback {
        val geom = _geometry.value
        val siteByCoord = geom.gateSites.associateBy { it.coord }
        val validDiagSet = if (geom.diagCrossCenters.isEmpty()) {
            emptySet()
        } else {
            buildSet(geom.diagCrossCenters.size * 2) {
                for (c in geom.diagCrossCenters) {
                    add(GateCoord.diagBackslash(c.x2, c.y2))
                    add(GateCoord.diagSlash(c.x2, c.y2))
                }
            }
        }
        val validSet = if (gateCoord.isDiagonalCross) validDiagSet else siteByCoord.keys
        if (gateCoord !in validSet) {
            return GateToggleFeedback.NONE
        }

        val draw = _drawState.value
        val rawTargets = if (draw.mirrorEnabled) {
            PrastaramEngine.getSymmetricPartnerCoords(gateCoord, validSet, draw.axisMode)
        } else {
            listOf(gateCoord)
        }

        val currentGates = _activeDesign.value.openGates
        val currentOpen = PrastaramEngine.isGateOpen(gateCoord, currentGates)
        val targetState = forceState ?: !currentOpen

        // When opening staggered gates under symmetry, drop any symmetric partner that conflicts
        // with an earlier target (prioritizing the exact gate the user touched).
        val targets = if (targetState) {
            val accepted = ArrayList<GateCoord>(rawTargets.size)
            val blocked = HashSet<GateCoord>()
            for (t in rawTargets) {
                if (t in blocked) continue
                accepted.add(t)
                val site = siteByCoord[t]
                if (site != null && site.isStaggered) {
                    blocked.addAll(PrastaramEngine.conflictingStaggeredGates(site, geom.gateSites))
                }
            }
            accepted
        } else {
            rawTargets
        }

        // Avoid redundant undo steps during drag
        if (targets.all { PrastaramEngine.isGateOpen(it, currentGates) == targetState }) {
            return GateToggleFeedback.NONE
        }

        val updated = currentGates.toMutableMap()
        for (t in targets) {
            if (targetState) {
                val site = siteByCoord[t]
                if (site != null && site.isStaggered) {
                    for (conflict in PrastaramEngine.conflictingStaggeredGates(site, geom.gateSites)) {
                        updated[conflict] = false
                    }
                }
            }
            updated[t] = targetState
        }

        val prevLoopCount = geom.loopCount
        commitDesign(_activeDesign.value.copy(openGates = updated), recordUndo = true)
        val newLoopCount = _geometry.value.loopCount
        val s = settings.value
        val achievedSingleStroke = newLoopCount == 1 && prevLoopCount > 1 && _activeDesign.value.dots.size >= 4
        val outcome = when {
            achievedSingleStroke -> GateToggleFeedback.SIKKU_COMPLETED
            targetState -> GateToggleFeedback.CONNECTED
            else -> GateToggleFeedback.DISCONNECTED
        }
        if (triggerViewModelHaptic) {
            when (outcome) {
                GateToggleFeedback.SIKKU_COMPLETED -> KolamHaptics.sikkuComplete(null, getApplication(), s.hapticFeedbackEnabled)
                GateToggleFeedback.CONNECTED -> KolamHaptics.dotConnect(null, getApplication(), s.hapticFeedbackEnabled)
                GateToggleFeedback.DISCONNECTED -> KolamHaptics.dotDisconnect(null, getApplication(), s.hapticFeedbackEnabled)
                GateToggleFeedback.NONE -> Unit
            }
        }
        if (spawnParticles && s.inkSplatterEffects) {
            val burst = when (outcome) {
                GateToggleFeedback.SIKKU_COMPLETED -> SplatterBurstType.SIKKU_CELEBRATION
                GateToggleFeedback.CONNECTED -> SplatterBurstType.GATE_OPEN
                GateToggleFeedback.DISCONNECTED -> SplatterBurstType.GATE_CLOSE
                GateToggleFeedback.NONE -> SplatterBurstType.GATE_OPEN
            }
            addParticles(targets.map { it.worldX to it.worldY }, burst)
        }
        return outcome
    }

    /**
     * Cycles a 2×2-cell "Red Dot" diagonal cross gate through:
     * `OFF -> \ (TL↔BR) -> / (TR↔BL) -> ✕ (Both) -> OFF`, respecting Mirror symmetry.
     */
    fun cycleDiagCrossAt(centerCoord: DotCoord): GateToggleFeedback {
        val geom = _geometry.value
        if (centerCoord !in geom.diagCrossCenters) return GateToggleFeedback.NONE

        val bs = GateCoord.diagBackslash(centerCoord.x2, centerCoord.y2)
        val sl = GateCoord.diagSlash(centerCoord.x2, centerCoord.y2)
        val currentGates = _activeDesign.value.openGates
        val bsOpen = PrastaramEngine.isGateOpen(bs, currentGates)
        val slOpen = PrastaramEngine.isGateOpen(sl, currentGates)

        val validDiagSet = buildSet(geom.diagCrossCenters.size * 2) {
            for (c in geom.diagCrossCenters) {
                add(GateCoord.diagBackslash(c.x2, c.y2))
                add(GateCoord.diagSlash(c.x2, c.y2))
            }
        }
        val draw = _drawState.value
        val bsTargets = if (draw.mirrorEnabled) {
            PrastaramEngine.getSymmetricPartnerCoords(bs, validDiagSet, draw.axisMode)
        } else {
            listOf(bs)
        }
        val slTargets = if (draw.mirrorEnabled) {
            PrastaramEngine.getSymmetricPartnerCoords(sl, validDiagSet, draw.axisMode)
        } else {
            listOf(sl)
        }
        val overlapping = bsTargets.any { it in slTargets }

        val updated = currentGates.toMutableMap()
        val anyTurnedOn: Boolean
        val affectedCenters = HashSet<Pair<Float, Float>>()

        if (overlapping) {
            val nextOpen = !(bsOpen && slOpen)
            anyTurnedOn = nextOpen
            for (g in (bsTargets + slTargets).distinct()) {
                updated[g] = nextOpen
                affectedCenters.add(g.worldX to g.worldY)
            }
        } else {
            val (nextBs, nextSl) = when {
                !bsOpen && !slOpen -> true to false
                bsOpen && !slOpen -> false to true
                !bsOpen && slOpen -> true to true
                else -> false to false
            }
            anyTurnedOn = nextBs || nextSl
            for (g in bsTargets) {
                updated[g] = nextBs
                affectedCenters.add(g.worldX to g.worldY)
            }
            for (g in slTargets) {
                updated[g] = nextSl
                affectedCenters.add(g.worldX to g.worldY)
            }
        }

        val prevLoopCount = geom.loopCount
        commitDesign(_activeDesign.value.copy(openGates = updated), recordUndo = true)
        val newLoopCount = _geometry.value.loopCount
        val s = settings.value
        val achievedSingleStroke = newLoopCount == 1 && prevLoopCount > 1 && _activeDesign.value.dots.size >= 4
        val outcome = when {
            achievedSingleStroke -> GateToggleFeedback.SIKKU_COMPLETED
            anyTurnedOn -> GateToggleFeedback.CONNECTED
            else -> GateToggleFeedback.DISCONNECTED
        }
        when (outcome) {
            GateToggleFeedback.SIKKU_COMPLETED -> KolamHaptics.sikkuComplete(null, getApplication(), s.hapticFeedbackEnabled)
            GateToggleFeedback.CONNECTED -> KolamHaptics.dotConnect(null, getApplication(), s.hapticFeedbackEnabled)
            GateToggleFeedback.DISCONNECTED -> KolamHaptics.dotDisconnect(null, getApplication(), s.hapticFeedbackEnabled)
            GateToggleFeedback.NONE -> Unit
        }
        if (s.inkSplatterEffects) {
            val burst = when (outcome) {
                GateToggleFeedback.SIKKU_COMPLETED -> SplatterBurstType.SIKKU_CELEBRATION
                GateToggleFeedback.CONNECTED -> SplatterBurstType.GATE_OPEN
                GateToggleFeedback.DISCONNECTED -> SplatterBurstType.GATE_CLOSE
                GateToggleFeedback.NONE -> SplatterBurstType.GATE_OPEN
            }
            addParticles(affectedCenters.toList(), burst)
        }
        return outcome
    }

    fun spawnChalkTrail(worldX: Float, worldY: Float) {
        val s = settings.value
        if (!s.inkSplatterEffects || !s.splatterConfig.trailEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastTrailParticleMs < 36L) return
        lastTrailParticleMs = now
        addParticles(listOf(worldX to worldY), SplatterBurstType.TRAIL)
    }

    private fun resolveSplatterColorHex(indexOffset: Int, burstType: SplatterBurstType): String {
        val cfg = settings.value.splatterConfig
        val idx = indexOffset and 0x7FFFFFFF
        return when (cfg.colorSource) {
            SplatterColorSource.RICE_WHITE -> "#F8FAFC"
            SplatterColorSource.ROSE_ACCENT -> "#E91E63"
            SplatterColorSource.GOLD_KUMKUM -> if (idx % 2 == 0) "#FACC15" else "#EF4444"
            SplatterColorSource.HOLI_RAINBOW -> listOf("#EC4899", "#F59E0B", "#10B981", "#38BDF8", "#A855F7")[idx % 5]
            SplatterColorSource.PEACOCK_TEAL -> listOf("#14B8A6", "#06B6D4", "#34D399", "#3B82F6")[idx % 4]
            SplatterColorSource.DIYA_EMBER -> listOf("#FDE047", "#FB923C", "#F97316", "#FEF3C7")[idx % 4]
            SplatterColorSource.MATCH_BRUSH -> {
                val design = _activeDesign.value
                val activeHexes = NewPaletteStrokeHexes
                if (burstType == SplatterBurstType.GATE_CLOSE && design.colorMode == KolamColorMode.FESTIVAL) {
                    activeHexes.getOrElse(1) { "#0D9488" }
                } else if (design.colorMode == KolamColorMode.FESTIVAL && activeHexes.isNotEmpty()) {
                    activeHexes[idx % activeHexes.size]
                } else {
                    design.brushColorHex
                }
            }
        }
    }

    private fun addParticles(
        coords: List<Pair<Float, Float>>,
        burstType: SplatterBurstType = SplatterBurstType.GATE_OPEN
    ) {
        if (coords.isEmpty()) return
        val now = System.currentTimeMillis()
        val cfg = settings.value.splatterConfig
        val effectiveLife = when (burstType) {
            SplatterBurstType.TRAIL -> (cfg.durationMs * 0.65f).toLong().coerceIn(140L, 420L)
            SplatterBurstType.SIKKU_CELEBRATION -> (cfg.durationMs * 1.25f).toLong().coerceIn(260L, 860L)
            else -> cfg.durationMs
        }
        val added = coords.take(8).map { (wx, wy) ->
            val id = ++particleCounter
            val colorHex = resolveSplatterColorHex(id.toInt(), burstType)
            SplatterParticle(
                id = id,
                worldX = wx,
                worldY = wy,
                colorHex = colorHex,
                createdAtMs = now,
                burstType = burstType,
                lifetimeMs = effectiveLife
            )
        }
        _drawState.update { state ->
            val alive = state.particles.filter { now - it.createdAtMs < it.lifetimeMs }
            val merged = (alive + added).takeLast(36)
            state.copy(particles = merged)
        }
        scheduleParticleCleanup()
    }

    private fun scheduleParticleCleanup() {
        if (particleCleanupJob?.isActive == true) return
        particleCleanupJob = viewModelScope.launch {
            while (true) {
                delay(120L)
                val now = System.currentTimeMillis()
                var anyLeft = false
                _drawState.update { state ->
                    val remaining = state.particles.filter { now - it.createdAtMs < it.lifetimeMs }
                    anyLeft = remaining.isNotEmpty()
                    if (remaining.size == state.particles.size) state else state.copy(particles = remaining)
                }
                if (!anyLeft) break
            }
        }
    }

    fun toggleDotAt(dot: DotCoord) {
        val symCount = _drawState.value.dotEditSymmetry
        val tool = _drawState.value.dotEditTool
        val partners = PrastaramEngine.getSymmetricDotPartners(dot, symCount)
        val currentSet = _activeDesign.value.dots.toMutableSet()
        val shouldRemove = when (tool) {
            DotEditTool.TOGGLE -> dot in currentSet
            DotEditTool.ADD -> false
            DotEditTool.REMOVE -> true
        }
        var changed = false
        for (p in partners) {
            if (shouldRemove) {
                if (currentSet.remove(p)) changed = true
            } else {
                if (currentSet.add(p)) changed = true
            }
        }
        if (!changed) return
        val sorted = currentSet.sortedWith(compareBy({ it.y2 }, { it.x2 }))
        val cur = _activeDesign.value
        val reprojectedMarkers = PrastaramEngine.reprojectMarkerStrokesAroundDots(
            strokes = cur.resolvedMarkerStrokes,
            dots = sorted,
            loopRadius = cur.loopRadius
        )
        val reprojectedHandles = cur.vertexOffsets.mapNotNull { (key, relOff) ->
            val owner = DotCoord(key.dotX2, key.dotY2)
            if (owner !in currentSet) {
                null
            } else {
                val safePt = PrastaramEngine.enforceHandleClearance(
                    target = GridPoint(owner.worldX + relOff.x, owner.worldY + relOff.y),
                    owningDot = owner,
                    dots = sorted,
                    loopRadius = cur.loopRadius
                )
                key to GridPoint(safePt.x - owner.worldX, safePt.y - owner.worldY)
            }
        }.toMap()
        // Non-destructive: keep existing openGates entries intact while clearing lines off placed dots
        commitDesign(
            cur.copy(
                family = GridFamily.CUSTOM,
                formula = "${sorted.size} dots",
                dots = sorted,
                vertexOffsets = reprojectedHandles,
                freehandStrokes = emptyList(),
                markerStrokes = reprojectedMarkers
            ),
            recordUndo = true
        )
        hapticTick()
        val s = settings.value
        if (s.inkSplatterEffects) {
            addParticles(partners.map { it.worldX to it.worldY }, SplatterBurstType.DOT_EDIT)
        }
    }

    fun applyInteractiveDotGrid(
        dots: List<DotCoord>,
        rows: Int,
        cols: Int,
        formula: String,
        family: GridFamily
    ) {
        commitGridUpdate(
            family = family,
            formula = formula.ifBlank { "${dots.size} dots" },
            dots = dots,
            squareRows = rows.coerceIn(2, 25),
            squareCols = cols.coerceIn(2, 25)
        )
    }

    fun expandRingNonDestructive() {
        hapticClick()
        val cur = _activeDesign.value
        val prevSet = cur.dots.toHashSet()
        val expanded = PrastaramEngine.expandRingDots(cur.dots)
        val expandedSet = expanded.toHashSet()
        val reprojectedMarkers = PrastaramEngine.reprojectMarkerStrokesAroundDots(
            strokes = cur.resolvedMarkerStrokes,
            dots = expanded,
            loopRadius = cur.loopRadius
        )
        val reprojectedHandles = cur.vertexOffsets.mapNotNull { (key, relOff) ->
            val owner = DotCoord(key.dotX2, key.dotY2)
            if (owner !in expandedSet) {
                null
            } else {
                val safePt = PrastaramEngine.enforceHandleClearance(
                    target = GridPoint(owner.worldX + relOff.x, owner.worldY + relOff.y),
                    owningDot = owner,
                    dots = expanded,
                    loopRadius = cur.loopRadius
                )
                key to GridPoint(safePt.x - owner.worldX, safePt.y - owner.worldY)
            }
        }.toMap()
        commitDesign(
            cur.copy(
                family = GridFamily.CUSTOM,
                formula = "${expanded.size} dots",
                dots = expanded,
                vertexOffsets = reprojectedHandles,
                freehandStrokes = emptyList(),
                markerStrokes = reprojectedMarkers
            ),
            recordUndo = true
        )
        val s = settings.value
        if (s.inkSplatterEffects) {
            val newlyAdded = expanded.filter { it !in prevSet }.take(8).map { it.worldX to it.worldY }
            if (newlyAdded.isNotEmpty()) addParticles(newlyAdded, SplatterBurstType.DOT_EDIT)
        }
        emitMessage("Expanded lattice to ${expanded.size} Pulli dots")
    }

    fun applyAllOpenPureWeave() {
        hapticClick()
        val sites = _geometry.value.gateSites
        val allOpen = sites.associate { it.coord to it.coord.defaultOpen }
        commitDesign(_activeDesign.value.copy(openGates = allOpen), recordUndo = true)
        val s = settings.value
        if (s.inkSplatterEffects) {
            val g = _geometry.value
            addParticles(listOf((g.minX + g.maxX) * 0.5f to (g.minY + g.maxY) * 0.5f), SplatterBurstType.GATE_OPEN)
        }
    }

    private fun recordGeneratedSikku(
        design: KolamDesign,
        loops: Int,
        symmetry: SymmetryClass
    ) {
        if (loops <= 0 || design.dots.isEmpty() || design.openGates.isEmpty()) return
        val existing = _sikkuHistory.value
        val duplicateIndex = existing.indexOfFirst {
            it.dots == design.dots && it.openGates == design.openGates
        }
        val nextList = if (duplicateIndex >= 0) {
            val matched = existing[duplicateIndex].copy(
                loops = loops,
                symmetry = symmetry,
                createdAt = System.currentTimeMillis()
            )
            buildList(existing.size) {
                add(matched)
                existing.forEachIndexed { idx, item ->
                    if (idx != duplicateIndex) add(item)
                }
            }
        } else {
            val item = GeneratedSikkuHistoryItem(
                id = ++sikkuHistoryCounter,
                loops = loops,
                symmetry = symmetry,
                formula = design.formula,
                family = design.family,
                squareRows = design.squareRows,
                squareCols = design.squareCols,
                diamondPeak = design.diamondPeak,
                rowSequenceText = design.rowSequenceText,
                dots = design.dots,
                openGates = design.openGates
            )
            (listOf(item) + existing).take(24)
        }
        _sikkuHistory.value = nextList
    }

    fun restoreGeneratedSikku(item: GeneratedSikkuHistoryItem) {
        val cur = _activeDesign.value
        val dotsChanged = cur.dots != item.dots
        val updated = cur.copy(
            family = item.family,
            formula = item.formula,
            squareRows = item.squareRows,
            squareCols = item.squareCols,
            diamondPeak = item.diamondPeak,
            rowSequenceText = item.rowSequenceText,
            dots = item.dots,
            openGates = item.openGates,
            vertexOffsets = if (dotsChanged) emptyMap() else cur.vertexOffsets,
            freehandStrokes = if (dotsChanged) emptyList() else cur.freehandStrokes
        )
        commitDesign(updated, recordUndo = true)
        hapticClick()
        emitMessage("Restored ${item.loops}-stroke Sikku (${item.symmetry.label})")
    }

    fun clearSikkuHistory() {
        if (_sikkuHistory.value.isEmpty()) return
        _sikkuHistory.value = emptyList()
        hapticTick()
        emitMessage("Cleared generated Sikku history")
    }

    fun applySingleStrokeSikku(symmetry: SymmetryClass = SymmetryClass.D4) {
        applyStrokeSikku(targetStrokes = 1, symmetry = symmetry)
    }

    fun applyStrokeSikku(
        targetStrokes: Int,
        symmetry: SymmetryClass = SymmetryClass.D4
    ) {
        val target = targetStrokes.coerceIn(1, 12)
        val cur = _activeDesign.value
        val prevLoops = _geometry.value.loopCount
        if (_sikkuHistory.value.isEmpty() && cur.openGates.isNotEmpty() && prevLoops >= 1) {
            recordGeneratedSikku(cur, prevLoops, symmetry)
        }
        viewModelScope.launch {
            val gates = withContext(Dispatchers.Default) {
                if (target == 1) {
                    PrastaramEngine.findSingleStrokeSikku(cur.dots, symmetry, System.nanoTime())
                } else {
                    PrastaramEngine.searchConstrained(cur.dots, target, symmetry, System.nanoTime())
                }
            }
            val updated = cur.copy(openGates = gates)
            commitDesign(updated, recordUndo = true)
            hapticDoubleClick()
            val loops = _geometry.value.loopCount
            val s = settings.value
            if (s.inkSplatterEffects) {
                val g = _geometry.value
                addParticles(
                    listOf((g.minX + g.maxX) * 0.5f to (g.minY + g.maxY) * 0.5f),
                    if (loops == target) SplatterBurstType.SIKKU_CELEBRATION else SplatterBurstType.GATE_OPEN
                )
            }
            recordGeneratedSikku(updated, loops, symmetry)
            emitMessage("Generated $loops-stroke Sikku (${symmetry.label})")
        }
    }

    fun applyRandomGates(symmetry: SymmetryClass = SymmetryClass.D4) {
        hapticClick()
        val cur = _activeDesign.value
        val prevLoops = _geometry.value.loopCount
        if (_sikkuHistory.value.isEmpty() && cur.openGates.isNotEmpty() && prevLoops >= 1) {
            recordGeneratedSikku(cur, prevLoops, symmetry)
        }
        val gates = PrastaramEngine.generateRandomPattern(cur.dots, symmetry, System.nanoTime())
        val updated = cur.copy(openGates = gates)
        commitDesign(updated, recordUndo = true)
        val loops = _geometry.value.loopCount
        recordGeneratedSikku(updated, loops, symmetry)
        val s = settings.value
        if (s.inkSplatterEffects) {
            val g = _geometry.value
            val sample = g.gateSites.take(6).map { it.coord.worldX to it.coord.worldY }
            addParticles(sample, SplatterBurstType.GATE_OPEN)
        }
    }

    fun applyConstrainedSearch(targetStrokes: Int, symmetry: SymmetryClass) {
        val cur = _activeDesign.value
        val prevLoops = _geometry.value.loopCount
        if (_sikkuHistory.value.isEmpty() && cur.openGates.isNotEmpty() && prevLoops >= 1) {
            recordGeneratedSikku(cur, prevLoops, symmetry)
        }
        viewModelScope.launch {
            val gates = withContext(Dispatchers.Default) {
                PrastaramEngine.searchConstrained(cur.dots, targetStrokes, symmetry, System.nanoTime())
            }
            val updated = cur.copy(openGates = gates)
            commitDesign(updated, recordUndo = true)
            val found = _geometry.value.loopCount
            recordGeneratedSikku(updated, found, symmetry)
            emitMessage("Matched $found loop${if (found == 1) "" else "s"} (${symmetry.label})")
        }
    }

    fun applyPingalaIndex(index: BigInteger) {
        val sites = _geometry.value.gateSites
        val gates = PrastaramEngine.decodePingalaIndex(sites, index)
        commitDesign(_activeDesign.value.copy(openGates = gates), recordUndo = true)
    }

    fun applySquareGrid(rows: Int, cols: Int) {
        val newDots = PrastaramEngine.generateSquareDots(rows, cols)
        commitGridUpdate(
            family = GridFamily.SQUARE,
            formula = "${rows}×${cols}",
            dots = newDots,
            squareRows = rows,
            squareCols = cols
        )
    }

    fun applyDiamondGrid(peak: Int) {
        val p = if (peak % 2 == 0) peak + 1 else peak
        val newDots = PrastaramEngine.generateDiamondDots(p)
        commitGridUpdate(
            family = GridFamily.DIAMOND,
            formula = "1-$p-1",
            dots = newDots,
            diamondPeak = p
        )
    }

    fun applyRowSequenceGrid(formulaText: String) {
        val rows = PrastaramEngine.parseRowFormula(formulaText)
        val cleanFormula = rows.joinToString("-")
        val newDots = PrastaramEngine.dotsFromRows(rows)
        commitGridUpdate(
            family = GridFamily.ROW_SEQUENCE,
            formula = cleanFormula,
            dots = newDots,
            rowSequenceText = cleanFormula
        )
    }

    fun applyCustomSeed(seed: String) {
        val newDots = PrastaramEngine.customSeedDots(seed)
        commitGridUpdate(
            family = GridFamily.CUSTOM,
            formula = if (newDots.isEmpty()) "Blank" else "$seed (${newDots.size})",
            dots = newDots
        )
    }

    fun saveCurrentDotsAsPreset(name: String) {
        val design = _activeDesign.value
        if (design.dots.isEmpty()) {
            emitMessage("Add at least one Pulli dot before saving")
            return
        }
        val cleanName = name.trim().ifBlank { "${design.formula} Pulli" }
        hapticDoubleClick()
        viewModelScope.launch(Dispatchers.IO) {
            val preset = DotPreset(
                id = 0L,
                name = cleanName,
                family = design.family,
                formula = design.formula.ifBlank { "${design.dots.size} dots" },
                dots = design.dots,
                createdAt = System.currentTimeMillis()
            )
            repository.saveDotPreset(preset)
            cloudSync.onLocalBackupDataChanged()
            emitMessage("Saved dot grid \"$cleanName\"")
        }
    }

    fun applyDotPreset(preset: DotPreset) {
        if (preset.dots.isEmpty()) return
        hapticClick()
        commitGridUpdate(
            family = preset.family,
            formula = preset.formula.ifBlank { "${preset.dots.size} dots" },
            dots = preset.dots
        )
        emitMessage("Applied \"${preset.name}\" (${preset.dots.size} dots)")
    }

    fun deleteDotPreset(preset: DotPreset) {
        if (preset.id == 0L) return
        hapticHeavy()
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDotPreset(preset.id)
            cloudSync.onLocalBackupDataChanged()
            emitMessage("Deleted saved dot grid \"${preset.name}\"")
        }
    }

    private fun commitGridUpdate(
        family: GridFamily,
        formula: String,
        dots: List<DotCoord>,
        squareRows: Int = _activeDesign.value.squareRows,
        squareCols: Int = _activeDesign.value.squareCols,
        diamondPeak: Int = _activeDesign.value.diamondPeak,
        rowSequenceText: String = _activeDesign.value.rowSequenceText
    ) {
        // Non-destructively retain existing gate coordinates & green-dot handles that remain valid
        val cur = _activeDesign.value
        val dotSet = dots.toHashSet()
        val newSites = PrastaramEngine.findGateSites(dots).map { it.coord }.toHashSet()
        for (c in PrastaramEngine.findDiagCrossCenters(dots)) {
            newSites.add(GateCoord.diagBackslash(c.x2, c.y2))
            newSites.add(GateCoord.diagSlash(c.x2, c.y2))
        }
        val preserved = cur.openGates.filterKeys { it in newSites }
        val preservedHandles = cur.vertexOffsets.mapNotNull { (k, relOff) ->
            val owner = DotCoord(k.dotX2, k.dotY2)
            if (owner !in dotSet) {
                null
            } else {
                val safePt = PrastaramEngine.enforceHandleClearance(
                    target = GridPoint(owner.worldX + relOff.x, owner.worldY + relOff.y),
                    owningDot = owner,
                    dots = dots,
                    loopRadius = cur.loopRadius
                )
                k to GridPoint(safePt.x - owner.worldX, safePt.y - owner.worldY)
            }
        }.toMap()
        val reprojectedMarkers = PrastaramEngine.reprojectMarkerStrokesAroundDots(
            strokes = cur.resolvedMarkerStrokes,
            dots = dots,
            loopRadius = cur.loopRadius
        )
        commitDesign(
            cur.copy(
                family = family,
                formula = formula,
                squareRows = squareRows,
                squareCols = squareCols,
                diamondPeak = diamondPeak,
                rowSequenceText = rowSequenceText,
                dots = dots,
                openGates = preserved,
                vertexOffsets = preservedHandles,
                freehandStrokes = emptyList(),
                markerStrokes = reprojectedMarkers
            ),
            recordUndo = true
        )
    }

    // --- Style & Transform Actions ---

    fun setCurvature(curvature: Float) {
        val c = curvature.coerceIn(0f, 1f)
        _activeDesign.update { it.copy(curvature = c) }
        _geometry.value = PrastaramEngine.analyzeGeometry(_activeDesign.value)
    }

    fun setLoopRadius(loopRadius: Float) {
        val r = loopRadius.coerceIn(0.22f, 0.52f)
        _activeDesign.update { it.copy(loopRadius = r) }
        _geometry.value = PrastaramEngine.analyzeGeometry(_activeDesign.value)
    }

    fun setStrokeWidth(width: Float) {
        val cleanW = width.coerceIn(2f, 8f)
        _activeDesign.update { it.copy(strokeWidth = cleanW) }
    }

    fun setColorMode(mode: KolamColorMode) {
        _activeDesign.update { it.copy(colorMode = mode) }
    }

    fun setBrushColor(hex: String) {
        hapticTick()
        _activeDesign.update { it.copy(brushColorHex = hex, colorMode = KolamColorMode.SINGLE_BRUSH) }
    }

    fun setChalkGlowEnabled(enabled: Boolean) {
        hapticTick()
        _activeDesign.update { it.copy(chalkGlow = enabled) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(chalkGlow = enabled) }
        }
    }

    fun toggleChalkGlow() {
        val next = !(settings.value.chalkGlow && _activeDesign.value.chalkGlow)
        setChalkGlowEnabled(next)
    }

    fun rotateDesignBy(deltaDeg: Float) {
        hapticClick()
        _activeDesign.update {
            val next = ((it.rotationDegrees + deltaDeg) % 360f + 360f) % 360f
            it.copy(rotationDegrees = next)
        }
    }

    fun setDesignRotation(deg: Float) {
        _activeDesign.update { it.copy(rotationDegrees = deg.coerceIn(0f, 360f)) }
    }

    fun clearDesignToWeave() {
        hapticHeavy()
        val sites = _geometry.value.gateSites
        val allOpen = sites.associate { it.coord to true }
        commitDesign(
            _activeDesign.value.copy(
                openGates = allOpen,
                vertexOffsets = emptyMap(),
                freehandStrokes = emptyList(),
                markerStrokes = emptyList(),
                hideAutoWeave = false
            ),
            recordUndo = true
        )
        emitMessage("Reset weave, marker strokes & tip handles")
    }

    fun saveActiveDesign(name: String, saveAsNew: Boolean) {
        val cur = _activeDesign.value
        val cleanName = name.trim().ifBlank { cur.name }
        hapticDoubleClick()
        viewModelScope.launch(Dispatchers.IO) {
            val toSave = if (saveAsNew) {
                cur.copy(id = 0L, name = cleanName, isPreloaded = false)
            } else {
                cur.copy(name = cleanName, isPreloaded = false)
            }
            val newId = repository.saveDesign(toSave)
            repository.setLastActiveDesignId(newId)
            val savedEntity = repository.getDesignById(newId)
            _activeDesign.update { savedEntity ?: toSave.copy(id = newId) }
            cloudSync.onLocalDesignUpserted(newId)
            emitMessage("Saved \"$cleanName\"")
        }
    }

    fun saveActiveDesignToExplore(
        name: String,
        category: ExploreCategory = ExploreCategory.KOLAM,
        onFinished: (Boolean) -> Unit = {}
    ) {
        saveDesignToExplore(
            design = _activeDesign.value,
            title = name,
            category = category,
            onFinished = onFinished
        )
    }

    fun saveDesignToExplore(
        design: KolamDesign,
        title: String = design.name,
        category: ExploreCategory = ExploreCategory.KOLAM,
        onFinished: (Boolean) -> Unit = {}
    ) {
        val cleanTitle = title.trim().ifBlank { design.name }.ifBlank { "My Kolam" }
        hapticDoubleClick()
        viewModelScope.launch {
            val currentSettings = settings.value
            val result = withContext(Dispatchers.IO) {
                ExploreUploadStore.saveKolamDesignToExplore(
                    context = getApplication(),
                    design = design,
                    title = cleanTitle,
                    category = category,
                    settings = currentSettings
                )
            }
            result.onSuccess { added ->
                val nextUploads = listOf(added) + _uploadedExploreEntries.value.filterNot { it.id == added.id }
                _uploadedExploreEntries.value = nextUploads
                _exploreEntries.value = nextUploads
                cloudSync.onLocalBackupDataChanged()
                emitMessage("Saved \"${added.title}\" to Explore (${added.category.label})")
                onFinished(true)
            }.onFailure { err ->
                emitMessage(err.message ?: "Failed to save design to Explore")
                onFinished(false)
            }
        }
    }

    fun toggleActiveFavorite() {
        hapticClick()
        val cur = _activeDesign.value
        val nextFav = !cur.isFavorite
        _activeDesign.update { it.copy(isFavorite = nextFav) }
        if (cur.id != 0L) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.setFavorite(cur.id, nextFav)
                cloudSync.onLocalDesignUpserted(cur.id)
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                val id = repository.saveDesign(cur.copy(isFavorite = nextFav, isPreloaded = false))
                repository.setLastActiveDesignId(id)
                val savedEntity = repository.getDesignById(id)
                _activeDesign.update { savedEntity ?: it.copy(id = id) }
                cloudSync.onLocalDesignUpserted(id)
            }
        }
    }

    // --- Draw Toolbar & Canvas Controls ---

    fun toggleMirrorEnabled() { hapticTick(); _drawState.update { it.copy(mirrorEnabled = !it.mirrorEnabled) } }
    fun cycleAxisMode() {
        hapticTick()
        val modes = DrawAxisMode.entries
        _drawState.update {
            val next = modes[(modes.indexOf(it.axisMode) + 1) % modes.size]
            it.copy(axisMode = next)
        }
    }
    fun setAxisMode(mode: DrawAxisMode) { hapticTick(); _drawState.update { it.copy(axisMode = mode) } }
    fun toggleGridVisible() { hapticTick(); _drawState.update { it.copy(gridVisible = !it.gridVisible) } }
    fun toggleToolbarExpanded() { hapticTick(); _drawState.update { it.copy(toolbarExpanded = !it.toolbarExpanded) } }
    fun setOnCanvasEditMode(enabled: Boolean) {
        hapticClick()
        _drawState.update {
            it.copy(
                onCanvasEditMode = enabled,
                panMode = if (enabled) false else it.panMode,
                activeTool = if (enabled) DrawCanvasTool.WEAVE else it.activeTool
            )
        }
    }
    fun toggleTipEditMode() {
        hapticTick()
        _drawState.update {
            val nextTip = !it.tipEditMode
            it.copy(
                tipEditMode = nextTip,
                panMode = if (nextTip) false else it.panMode,
                activeTool = if (nextTip && it.activeTool == DrawCanvasTool.PAN) DrawCanvasTool.WEAVE else it.activeTool
            )
        }
    }
    fun setTipEditMode(enabled: Boolean) { hapticTick(); _drawState.update { it.copy(tipEditMode = enabled) } }
    fun setDrawTool(tool: DrawCanvasTool) {
        hapticTick()
        _drawState.update {
            it.copy(
                activeTool = tool,
                panMode = (tool == DrawCanvasTool.PAN),
                onCanvasEditMode = if (tool == DrawCanvasTool.WEAVE) it.onCanvasEditMode else false,
                markerEraserActive = if (tool == DrawCanvasTool.MARKER) it.markerEraserActive else false,
                toolbarExpanded = if (tool == DrawCanvasTool.MARKER) false else it.toolbarExpanded
            )
        }
    }
    fun togglePanMode() {
        hapticTick()
        _drawState.update {
            val nextPan = !it.panMode
            it.copy(
                panMode = nextPan,
                activeTool = if (nextPan) DrawCanvasTool.PAN else DrawCanvasTool.WEAVE,
                markerEraserActive = false
            )
        }
    }

    fun onCanvasDrawGestureStart() {
        if (_drawState.value.toolbarExpanded) {
            _drawState.update { it.copy(toolbarExpanded = false) }
        }
    }

    fun toggleFocusMode() {
        hapticClick()
        _drawState.update { it.copy(focusMode = !it.focusMode) }
    }

    fun setFocusMode(enabled: Boolean) {
        if (_drawState.value.focusMode == enabled) return
        hapticClick()
        _drawState.update { it.copy(focusMode = enabled) }
    }

    // --- Freehand Marker Pen ---

    fun setMarkerColorHex(hex: String) {
        hapticTick()
        _drawState.update { it.copy(markerColorHex = hex, markerEraserActive = false) }
    }

    fun setMarkerWidthDp(widthDp: Float) {
        val clamped = widthDp.coerceIn(4f, 22f)
        _drawState.update {
            it.copy(
                markerWidthDp = clamped
            )
        }
    }

    fun selectMarkerPreset(preset: MarkerTipPreset) {
        hapticTick()
        _drawState.update {
            it.copy(
                markerPreset = preset,
                markerWidthDp = preset.widthDp,
                markerBrushStyle = preset.brushStyle,
                markerOpacity = preset.defaultOpacity,
                markerEraserActive = false
            )
        }
    }

    fun setMarkerBrushStyle(style: MarkerBrushStyle) {
        hapticTick()
        val matchingPreset = MarkerTipPreset.entries.firstOrNull { it.brushStyle == style }
        _drawState.update {
            it.copy(
                markerBrushStyle = style,
                markerPreset = matchingPreset ?: it.markerPreset,
                markerOpacity = if (style == MarkerBrushStyle.HIGHLIGHTER) 0.56f else if (it.markerBrushStyle == MarkerBrushStyle.HIGHLIGHTER) 0.98f else it.markerOpacity,
                markerEraserActive = false
            )
        }
    }

    fun setMarkerOpacity(opacity: Float) {
        _drawState.update { it.copy(markerOpacity = opacity.coerceIn(0.25f, 1f)) }
    }

    fun toggleMarkerStabilizer() {
        hapticTick()
        val next = !_drawState.value.markerStabilizerEnabled
        _drawState.update { it.copy(markerStabilizerEnabled = next) }
        emitMessage(if (next) "1€ Ink Stabilizer On" else "Raw Touch Input")
    }

    fun setMarkerEraserActive(active: Boolean) {
        hapticTick()
        _drawState.update { it.copy(markerEraserActive = active) }
    }

    fun toggleMarkerEraser() {
        val next = !_drawState.value.markerEraserActive
        setMarkerEraserActive(next)
    }

    fun toggleSmartLoopClose() {
        hapticTick()
        val next = !_drawState.value.smartLoopCloseEnabled
        _drawState.update { it.copy(smartLoopCloseEnabled = next) }
        emitMessage(if (next) "Auto-Close Loops On" else "Open Freehand Lines")
    }

    fun toggleMarkerMirrorEnabled() {
        hapticTick()
        val next = !_drawState.value.markerMirrorEnabled
        val nextAxis = if (next && _drawState.value.axisMode == DrawAxisMode.NIL) {
            DrawAxisMode.BOTH
        } else {
            _drawState.value.axisMode
        }
        _drawState.update { it.copy(markerMirrorEnabled = next, axisMode = nextAxis) }
        emitMessage(if (next) "Marker Mirror On (${nextAxis.label})" else "Marker Mirror Off")
    }

    fun toggleMarkerDotClearanceEnabled() {
        hapticTick()
        val next = !_drawState.value.markerDotClearanceEnabled
        _drawState.update { it.copy(markerDotClearanceEnabled = next) }
        emitMessage(if (next) "Weave Around Dots On" else "Free Draw Over Dots")
    }

    fun commitFreehandMarkerStroke(rawWorldPoints: List<GridPoint>, isClosed: Boolean = false) {
        if (rawWorldPoints.size < 2) return
        val closeLoop = isClosed && rawWorldPoints.size >= 4
        val cur = _activeDesign.value
        val ds = _drawState.value
        val baseSafePoints = PrastaramEngine.refineMarkerStrokePoints(
            rawPoints = rawWorldPoints,
            dots = cur.dots,
            loopRadius = cur.loopRadius,
            strokeWidthDp = ds.markerWidthDp,
            isClosed = closeLoop,
            dotClearanceEnabled = ds.markerDotClearanceEnabled,
            smoothingPasses = 2
        )
        val branches = if (ds.markerMirrorEnabled && ds.axisMode != DrawAxisMode.NIL) {
            PrastaramEngine.expandSymmetricMarkerStrokes(baseSafePoints, ds.axisMode)
        } else {
            listOf(baseSafePoints)
        }
        val candidates = branches.mapNotNull { branchPts ->
            val safeBranch = if (ds.markerDotClearanceEnabled && cur.dots.isNotEmpty() && branchPts !== baseSafePoints) {
                PrastaramEngine.enforceMarkerDotClearance(
                    points = branchPts,
                    dots = cur.dots,
                    clearanceRadius = PrastaramEngine.computeMarkerDotClearanceRadius(cur.loopRadius, ds.markerWidthDp),
                    isClosed = closeLoop && branchPts.size >= 3
                )
            } else {
                branchPts
            }
            val candidate = FreehandMarkerStroke(
                points = safeBranch,
                colorHex = ds.markerColorHex,
                widthDp = ds.markerWidthDp,
                isClosed = closeLoop,
                brushStyle = ds.markerBrushStyle,
                opacity = ds.markerOpacity
            )
            val sampled = PrastaramEngine.sampleOpenMarkerStroke(candidate, dots = cur.dots, loopRadius = cur.loopRadius)
            if (sampled.arcLength >= 0.08f) candidate else null
        }
        if (candidates.isEmpty()) return
        if (closeLoop) hapticClick() else hapticTick()
        val existing = cur.resolvedMarkerStrokes
        commitDesign(
            cur.copy(
                freehandStrokes = emptyList(),
                markerStrokes = existing + candidates
            ),
            recordUndo = true
        )
    }

    fun eraseMarkerStrokeAt(
        worldX: Float,
        worldY: Float,
        scalePx: Float,
        densityPx: Float,
        recordUndo: Boolean = true
    ): Boolean {
        val cur = _activeDesign.value
        val existing = cur.resolvedMarkerStrokes
        if (existing.isEmpty()) return false
        val hitIdx = PrastaramEngine.findNearestMarkerStrokeIndex(
            worldX = worldX,
            worldY = worldY,
            strokes = existing,
            scalePx = scalePx,
            densityPx = densityPx
        ) ?: return false
        hapticTick()
        val updated = existing.toMutableList().apply { removeAt(hitIdx) }
        commitDesign(
            cur.copy(
                freehandStrokes = emptyList(),
                markerStrokes = updated
            ),
            recordUndo = recordUndo
        )
        return true
    }

    fun undoLastMarkerStroke() {
        val existing = _activeDesign.value.resolvedMarkerStrokes
        if (existing.isEmpty()) return
        hapticTick()
        commitDesign(
            _activeDesign.value.copy(
                freehandStrokes = emptyList(),
                markerStrokes = existing.dropLast(1)
            ),
            recordUndo = true
        )
    }

    fun clearMarkerStrokes() {
        val cur = _activeDesign.value
        if (cur.resolvedMarkerStrokes.isEmpty() && !cur.hideAutoWeave) return
        hapticHeavy()
        commitDesign(
            cur.copy(
                freehandStrokes = emptyList(),
                markerStrokes = emptyList(),
                hideAutoWeave = false
            ),
            recordUndo = true
        )
        emitMessage("Cleared marker strokes")
    }

    fun toggleHideAutoWeave() {
        val cur = _activeDesign.value
        val nextHide = !cur.hideAutoWeave
        hapticClick()
        commitDesign(
            cur.copy(hideAutoWeave = nextHide),
            recordUndo = true
        )
        emitMessage(if (nextHide) "Dots Only · Auto-weave hidden" else "Auto-weave visible")
    }

    // --- Interactive Green-Dot Loop Handle Dragging (Yellow No-Touch Clearance Enforced) ---

    private var handleDragUndoCaptured = false

    fun beginVertexHandleDrag() {
        if (!handleDragUndoCaptured) {
            pushHistory(_activeDesign.value)
            handleDragUndoCaptured = true
            hapticTick()
        }
    }

    fun moveVertexHandle(key: LoopHandleKey, worldX: Float, worldY: Float) {
        val design = _activeDesign.value
        val geom = _geometry.value
        val owningDot = DotCoord(key.dotX2, key.dotY2)
        val safeTarget = PrastaramEngine.enforceHandleClearance(
            target = GridPoint(worldX, worldY),
            owningDot = owningDot,
            dots = design.dots,
            loopRadius = design.loopRadius
        )
        val relOffset = GridPoint(
            x = safeTarget.x - owningDot.worldX,
            y = safeTarget.y - owningDot.worldY
        )

        val validKeys = geom.loopHandles.mapTo(HashSet(geom.loopHandles.size)) { it.key }
        val draw = _drawState.value
        val partners = if (draw.mirrorEnabled) {
            PrastaramEngine.getSymmetricHandlePartners(key, relOffset, validKeys, draw.axisMode)
        } else {
            listOf(key to relOffset)
        }

        val updatedOffsets = LinkedHashMap(design.vertexOffsets)
        for ((pKey, pOff) in partners) {
            val pDot = DotCoord(pKey.dotX2, pKey.dotY2)
            val pSafe = PrastaramEngine.enforceHandleClearance(
                target = GridPoint(pDot.worldX + pOff.x, pDot.worldY + pOff.y),
                owningDot = pDot,
                dots = design.dots,
                loopRadius = design.loopRadius
            )
            updatedOffsets[pKey] = GridPoint(pSafe.x - pDot.worldX, pSafe.y - pDot.worldY)
        }

        val updatedDesign = design.copy(vertexOffsets = updatedOffsets)
        _activeDesign.value = updatedDesign
        _geometry.value = PrastaramEngine.analyzeGeometry(updatedDesign)
    }

    fun endVertexHandleDrag() {
        handleDragUndoCaptured = false
        hapticTick()
    }

    fun resetVertexHandle(key: LoopHandleKey) {
        val design = _activeDesign.value
        if (design.vertexOffsets.isEmpty()) return
        val geom = _geometry.value
        val validKeys = geom.loopHandles.mapTo(HashSet(geom.loopHandles.size)) { it.key }
        val draw = _drawState.value
        val keysToRemove = if (draw.mirrorEnabled) {
            PrastaramEngine.getSymmetricHandlePartners(key, GridPoint(0f, 0f), validKeys, draw.axisMode)
                .map { it.first }
        } else {
            listOf(key)
        }
        val updated = LinkedHashMap(design.vertexOffsets)
        var removedAny = false
        for (k in keysToRemove) {
            if (updated.remove(k) != null) removedAny = true
        }
        if (removedAny) {
            hapticClick()
            commitDesign(design.copy(vertexOffsets = updated), recordUndo = true)
            emitMessage("Reset green dot tip")
        }
    }

    fun resetAllVertexHandles() {
        val design = _activeDesign.value
        if (design.vertexOffsets.isEmpty()) return
        hapticClick()
        commitDesign(design.copy(vertexOffsets = emptyMap()), recordUndo = true)
        emitMessage("Reset all green dot tips")
    }
    fun setDotEditTool(tool: DotEditTool) { hapticTick(); _drawState.update { it.copy(dotEditTool = tool) } }
    fun toggleDotEditAddRemove() {
        hapticTick()
        _drawState.update {
            val next = if (it.dotEditTool == DotEditTool.REMOVE) DotEditTool.ADD else DotEditTool.REMOVE
            it.copy(dotEditTool = next)
        }
    }
    fun setLearnHideUi(hide: Boolean) {
        hapticTick()
        _learnState.update { it.copy(hideUi = hide) }
    }
    fun toggleLearnHideUi() {
        hapticClick()
        _learnState.update { it.copy(hideUi = !it.hideUi) }
    }
    fun cycleDotEditSymmetry() {
        _drawState.update {
            val next = when (it.dotEditSymmetry) {
                1 -> 4
                4 -> 8
                else -> 1
            }
            it.copy(dotEditSymmetry = next)
        }
    }

    fun adjustDrawZoom(factor: Float, reset: Boolean = false) {
        hapticTick()
        val current = _drawState.value
        val baseTarget = if (drawZoomAnimJob?.isActive == true) drawZoomTarget else current.zoom
        val targetZoom = if (reset) 1f else (baseTarget * factor).coerceIn(0.35f, 5.0f)
        val startZoom = current.zoom
        val startPanX = current.panX
        val startPanY = current.panY
        val targetPanX = if (reset) 0f else startPanX * (targetZoom / startZoom.coerceAtLeast(0.01f))
        val targetPanY = if (reset) 0f else startPanY * (targetZoom / startZoom.coerceAtLeast(0.01f))
        drawZoomTarget = targetZoom

        drawZoomAnimJob?.cancel()
        drawZoomAnimJob = viewModelScope.launch {
            val durationMs = 175L
            val startMs = System.nanoTime()
            while (true) {
                val elapsedMs = (System.nanoTime() - startMs) / 1_000_000L
                val rawT = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
                _drawState.update {
                    it.copy(
                        zoom = startZoom + (targetZoom - startZoom) * eased,
                        panX = startPanX + (targetPanX - startPanX) * eased,
                        panY = startPanY + (targetPanY - startPanY) * eased
                    )
                }
                if (rawT >= 1f) break
                delay(16L)
            }
        }
    }

    fun updateDrawTransform(
        zoomDelta: Float,
        panDx: Float,
        panDy: Float,
        focalOffsetX: Float = 0f,
        focalOffsetY: Float = 0f,
        maxPanX: Float = 2200f,
        maxPanY: Float = 2200f
    ) {
        drawZoomAnimJob?.cancel()
        val safeZoomDelta = if (zoomDelta.isFinite() && zoomDelta > 0f) zoomDelta else 1f
        val safeDx = if (panDx.isFinite()) panDx else 0f
        val safeDy = if (panDy.isFinite()) panDy else 0f
        _drawState.update { cur ->
            val newZoom = (cur.zoom * safeZoomDelta).coerceIn(0.35f, 5.0f)
            val actualFactor = newZoom / cur.zoom.coerceAtLeast(0.01f)
            val boundX = (maxPanX * newZoom.coerceAtLeast(1f)).coerceAtLeast(420f)
            val boundY = (maxPanY * newZoom.coerceAtLeast(1f)).coerceAtLeast(420f)
            val newPanX = (cur.panX + (focalOffsetX - cur.panX) * (1f - actualFactor) + safeDx)
                .coerceIn(-boundX, boundX)
            val newPanY = (cur.panY + (focalOffsetY - cur.panY) * (1f - actualFactor) + safeDy)
                .coerceIn(-boundY, boundY)
            drawZoomTarget = newZoom
            cur.copy(
                zoom = newZoom,
                panX = newPanX,
                panY = newPanY
            )
        }
    }

    // --- Learn Playback Engine (Arc-Length Velocity) ---

    fun totalStepParts(): Int {
        val s = settings.value
        val loops = (_geometry.value.loopCount + _geometry.value.markerStrokeMetrics.size).coerceAtLeast(1)
        return when (s.stepDivisionMode) {
            StepDivisionMode.DIVIDE_EACH_STROKE -> loops * s.stepDivideEachCount.coerceAtLeast(1)
            StepDivisionMode.DIVIDE_FULL_DESIGN -> s.stepDivideFullCount.coerceAtLeast(1)
        }
    }

    fun currentStepPartIndex(): Int {
        val total = totalStepParts()
        val p = _learnState.value.progress
        return (p * total).toInt().coerceIn(0, total)
    }

    fun togglePlayPause() {
        hapticClick()
        if (_learnState.value.isPlaying) {
            pausePlayback()
        } else {
            startPlayback()
        }
    }

    fun startPlayback() {
        if (_learnState.value.isHoldingFullPreview) return
        playbackJob?.cancel()
        val currentProgress = _learnState.value.progress
        if (currentProgress >= 0.999f) {
            _learnState.update { it.copy(progress = 0f) }
        }
        _learnState.update { it.copy(isPlaying = true, resumeAfterFullPreview = false) }
        playbackJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            var lastPart = currentStepPartIndex()

            while (_learnState.value.isPlaying) {
                delay(16L) // ~60fps tick
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastTimeNs = nowNs

                val ls = _learnState.value
                // Safety guard: never advance playback while holding to preview the full design
                if (ls.isHoldingFullPreview) {
                    _learnState.update { it.copy(isPlaying = false) }
                    break
                }

                val sNow = settings.value
                val effectiveLen = if (sNow.boxPlayEnabled) {
                    val boxPlan = BoxPlayEngine.buildBoxPlayPlan(
                        geometry = _geometry.value,
                        boxCenterX = ls.boxCenterX,
                        boxCenterY = ls.boxCenterY,
                        boxHalfSizeGrid = ls.boxHalfSizeGrid,
                        rotationDegrees = _activeDesign.value.rotationDegrees
                    )
                    boxPlan.totalLength.coerceAtLeast(1.8f)
                } else {
                    _geometry.value.combinedDrawLength.coerceAtLeast(1f)
                }
                val baseDurationSec = if (sNow.boxPlayEnabled) {
                    (effectiveLen / 5.4f).coerceIn(0.65f, 24f)
                } else {
                    (effectiveLen / 7.2f).coerceIn(0.45f, 60f)
                }
                val speed = ls.speed
                val deltaProgress = (dt * speed) / baseDurationSec

                val oldP = _learnState.value.progress
                val newP = (oldP + deltaProgress).coerceAtMost(1f)
                val totalParts = totalStepParts()
                val newPart = (newP * totalParts).toInt().coerceIn(0, totalParts)

                if (settings.value.autoStopAtPart && newPart > lastPart && newPart < totalParts) {
                    val boundaryProgress = newPart.toFloat() / totalParts.toFloat()
                    _learnState.update { it.copy(progress = boundaryProgress, isPlaying = false) }
                    break
                }
                lastPart = newPart

                if (newP >= 1f) {
                    if (_learnState.value.isLooping) {
                        _learnState.update { it.copy(progress = 0f) }
                        lastPart = 0
                    } else {
                        _learnState.update { it.copy(progress = 1f, isPlaying = false) }
                        break
                    }
                } else {
                    _learnState.update { it.copy(progress = newP) }
                }
            }
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        _learnState.update { it.copy(isPlaying = false, resumeAfterFullPreview = false) }
    }

    fun scrubToProgress(progress: Float) {
        pausePlayback()
        _learnState.update { it.copy(progress = progress.coerceIn(0f, 1f)) }
    }

    fun stepForward() {
        hapticTick()
        pausePlayback()
        val total = totalStepParts().coerceAtLeast(1)
        val cur = currentStepPartIndex()
        val next = (cur + 1).coerceAtMost(total)
        _learnState.update { it.copy(progress = next.toFloat() / total.toFloat()) }
    }

    fun stepBackward() {
        hapticTick()
        pausePlayback()
        val total = totalStepParts().coerceAtLeast(1)
        val cur = currentStepPartIndex()
        val prev = (cur - 1).coerceAtLeast(0)
        _learnState.update { it.copy(progress = prev.toFloat() / total.toFloat()) }
    }

    fun resetProgressToZero() {
        hapticClick()
        pausePlayback()
        _learnState.update { it.copy(progress = 0f) }
    }

    fun toggleGhostGuide() {
        hapticTick()
        _learnState.update { it.copy(ghostGuideEnabled = !it.ghostGuideEnabled) }
    }

    fun toggleHighlightActiveStep() {
        hapticTick()
        _learnState.update { it.copy(highlightActiveStep = !it.highlightActiveStep) }
    }

    /**
     * Smoothly replays ONLY the active step segment from its starting boundary to its ending boundary,
     * pausing cleanly at the end of the step so learners can repeat tricky curves effortlessly.
     */
    fun replayCurrentStep() {
        if (_learnState.value.isHoldingFullPreview) return
        hapticClick()
        playbackJob?.cancel()
        val total = totalStepParts().coerceAtLeast(1)
        val curProgress = _learnState.value.progress
        val targetStep = when {
            curProgress <= 0.001f -> 1
            else -> kotlin.math.ceil((curProgress * total).toDouble()).toInt().coerceIn(1, total)
        }
        val startProgress = ((targetStep - 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val endProgress = (targetStep.toFloat() / total.toFloat()).coerceIn(startProgress + 0.01f, 1f)

        _learnState.update { it.copy(progress = startProgress, isPlaying = true, resumeAfterFullPreview = false) }
        playbackJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            val span = (endProgress - startProgress).coerceAtLeast(0.01f)
            while (_learnState.value.isPlaying) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastTimeNs = nowNs

                val ls = _learnState.value
                if (ls.isHoldingFullPreview) {
                    _learnState.update { it.copy(isPlaying = false) }
                    break
                }
                val stepDurationSec = (1.15f / ls.speed.coerceAtLeast(0.4f)).coerceIn(0.45f, 3.2f)
                val nextP = (ls.progress + (dt / stepDurationSec) * span).coerceAtMost(endProgress)
                if (nextP >= endProgress - 0.0005f) {
                    _learnState.update { it.copy(progress = endProgress, isPlaying = false) }
                    break
                } else {
                    _learnState.update { it.copy(progress = nextP) }
                }
            }
        }
    }

    fun cycleLearnSpeed() {
        hapticTick()
        _learnState.update {
            val next = when {
                it.speed < 0.75f -> 1f
                it.speed < 1.5f -> 2f
                else -> 0.5f
            }
            it.copy(speed = next)
        }
    }

    fun toggleLearnLoop() {
        hapticTick()
        _learnState.update { it.copy(isLooping = !it.isLooping) }
    }

    fun setHoldingFullPreview(holding: Boolean) {
        if (holding) {
            if (!settings.value.tapHoldFullPreview) return
            val cur = _learnState.value
            if (cur.isHoldingFullPreview) return
            hapticHeavy()
            val wasPlaying = cur.isPlaying
            // Immediately cancel the playback coroutine and pause animation state while held
            playbackJob?.cancel()
            playbackJob = null
            _learnState.update {
                it.copy(
                    isPlaying = false,
                    isHoldingFullPreview = true,
                    resumeAfterFullPreview = wasPlaying
                )
            }
        } else {
            val cur = _learnState.value
            if (!cur.isHoldingFullPreview && !cur.resumeAfterFullPreview) return
            val shouldResume = cur.resumeAfterFullPreview
            _learnState.update {
                it.copy(
                    isHoldingFullPreview = false,
                    resumeAfterFullPreview = false
                )
            }
            if (shouldResume && _learnState.value.progress < 0.999f) {
                startPlayback()
            }
        }
    }

    fun adjustLearnZoom(factor: Float, reset: Boolean = false) {
        hapticTick()
        val current = _learnState.value
        val baseTarget = if (learnZoomAnimJob?.isActive == true) learnZoomTarget else current.zoom
        val targetZoom = if (reset) 1f else (baseTarget * factor).coerceIn(0.35f, 5.0f)
        val startZoom = current.zoom
        val startPanX = current.panX
        val startPanY = current.panY
        val targetPanX = if (reset) 0f else startPanX * (targetZoom / startZoom.coerceAtLeast(0.01f))
        val targetPanY = if (reset) 0f else startPanY * (targetZoom / startZoom.coerceAtLeast(0.01f))
        learnZoomTarget = targetZoom

        learnZoomAnimJob?.cancel()
        learnZoomAnimJob = viewModelScope.launch {
            val durationMs = 175L
            val startMs = System.nanoTime()
            while (true) {
                val elapsedMs = (System.nanoTime() - startMs) / 1_000_000L
                val rawT = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
                _learnState.update {
                    it.copy(
                        zoom = startZoom + (targetZoom - startZoom) * eased,
                        panX = startPanX + (targetPanX - startPanX) * eased,
                        panY = startPanY + (targetPanY - startPanY) * eased
                    )
                }
                if (rawT >= 1f) break
                delay(16L)
            }
        }
    }

    fun updateLearnTransform(
        zoomDelta: Float,
        panDx: Float,
        panDy: Float,
        focalOffsetX: Float = 0f,
        focalOffsetY: Float = 0f,
        maxPanX: Float = 2200f,
        maxPanY: Float = 2200f
    ) {
        learnZoomAnimJob?.cancel()
        val safeZoomDelta = if (zoomDelta.isFinite() && zoomDelta > 0f) zoomDelta else 1f
        val safeDx = if (panDx.isFinite()) panDx else 0f
        val safeDy = if (panDy.isFinite()) panDy else 0f
        _learnState.update { cur ->
            val newZoom = (cur.zoom * safeZoomDelta).coerceIn(0.35f, 5.0f)
            val actualFactor = newZoom / cur.zoom.coerceAtLeast(0.01f)
            val boundX = (maxPanX * newZoom.coerceAtLeast(1f)).coerceAtLeast(420f)
            val boundY = (maxPanY * newZoom.coerceAtLeast(1f)).coerceAtLeast(420f)
            val newPanX = (cur.panX + (focalOffsetX - cur.panX) * (1f - actualFactor) + safeDx)
                .coerceIn(-boundX, boundX)
            val newPanY = (cur.panY + (focalOffsetY - cur.panY) * (1f - actualFactor) + safeDy)
                .coerceIn(-boundY, boundY)
            learnZoomTarget = newZoom
            cur.copy(
                zoom = newZoom,
                panX = newPanX,
                panY = newPanY
            )
        }
    }

    fun setBoxPlayEnabled(enabled: Boolean) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { it.copy(boxPlayEnabled = enabled) }
        }
        if (enabled) {
            centerBoxOnDesign()
            if (_learnState.value.progress >= 0.99f) {
                _learnState.update { it.copy(progress = 0f) }
            }
            startPlayback()
        } else {
            pausePlayback()
        }
    }

    fun toggleBoxPlayQuick() {
        setBoxPlayEnabled(!settings.value.boxPlayEnabled)
    }

    fun cycleLearnDotCountMode() {
        hapticTick()
        _learnState.update { cur ->
            val next = when (cur.dotCountMode) {
                LearnDotCountMode.OFF -> LearnDotCountMode.ROWS
                LearnDotCountMode.ROWS -> LearnDotCountMode.COLUMNS
                LearnDotCountMode.COLUMNS -> LearnDotCountMode.BOTH
                LearnDotCountMode.BOTH -> LearnDotCountMode.OFF
            }
            val keepHighlight = when (next) {
                LearnDotCountMode.OFF -> null
                LearnDotCountMode.ROWS -> if (cur.highlightedDotAxisIsRow) cur.highlightedDotLineKey else null
                LearnDotCountMode.COLUMNS -> if (!cur.highlightedDotAxisIsRow) cur.highlightedDotLineKey else null
                LearnDotCountMode.BOTH -> cur.highlightedDotLineKey
            }
            cur.copy(
                dotCountMode = next,
                highlightedDotLineKey = keepHighlight
            )
        }
    }

    fun setLearnDotCountMode(mode: LearnDotCountMode) {
        hapticTick()
        _learnState.update { cur ->
            val keepHighlight = when (mode) {
                LearnDotCountMode.OFF -> null
                LearnDotCountMode.ROWS -> if (cur.highlightedDotAxisIsRow) cur.highlightedDotLineKey else null
                LearnDotCountMode.COLUMNS -> if (!cur.highlightedDotAxisIsRow) cur.highlightedDotLineKey else null
                LearnDotCountMode.BOTH -> cur.highlightedDotLineKey
            }
            cur.copy(
                dotCountMode = mode,
                highlightedDotLineKey = keepHighlight
            )
        }
    }

    fun toggleHighlightedDotLine(isRow: Boolean, lineKey: Int) {
        hapticTick()
        _learnState.update { cur ->
            val isSame = cur.highlightedDotAxisIsRow == isRow && cur.highlightedDotLineKey == lineKey
            cur.copy(
                highlightedDotAxisIsRow = isRow,
                highlightedDotLineKey = if (isSame) null else lineKey
            )
        }
    }

    fun centerBoxOnDesign() {
        hapticTick()
        val g = _geometry.value
        val cx = (g.minX + g.maxX) * 0.5f
        val cy = (g.minY + g.maxY) * 0.5f
        val span = maxOf(g.maxX - g.minX, g.maxY - g.minY).coerceAtLeast(2f)
        _learnState.update { cur ->
            val sensibleHalf = if (cur.boxPreset == BoxPreset.FREE) {
                cur.boxHalfSizeGrid.coerceIn(0.9f, (span * 0.42f).coerceAtLeast(1.35f))
            } else {
                cur.boxHalfSizeGrid
            }
            cur.copy(boxCenterX = cx, boxCenterY = cy, boxHalfSizeGrid = sensibleHalf)
        }
    }

    fun setBoxPreset(preset: BoxPreset) {
        hapticTick()
        _learnState.update {
            val half = (preset.gridExtent ?: (it.boxHalfSizeGrid * 2f)) / 2f
            it.copy(boxPreset = preset, boxHalfSizeGrid = half.coerceIn(0.8f, 10f))
        }
        if (settings.value.boxPlayEnabled && _learnState.value.progress >= 0.99f) {
            _learnState.update { it.copy(progress = 0f) }
            startPlayback()
        }
    }

    fun toggleBoxLocked() { hapticClick(); _learnState.update { it.copy(boxLocked = !it.boxLocked) } }

    fun replayBoxPlay() {
        hapticClick()
        _learnState.update { it.copy(progress = 0f, isPlaying = false, resumeAfterFullPreview = false) }
        startPlayback()
    }

    fun moveBoxBy(dxGrid: Float, dyGrid: Float) {
        if (_learnState.value.boxLocked) return
        val g = _geometry.value
        val minBoundX = (g.minX - 2f).coerceAtMost(-12f)
        val maxBoundX = (g.maxX + 2f).coerceAtLeast(12f)
        val minBoundY = (g.minY - 2f).coerceAtMost(-12f)
        val maxBoundY = (g.maxY + 2f).coerceAtLeast(12f)
        _learnState.update {
            it.copy(
                boxCenterX = (it.boxCenterX + dxGrid).coerceIn(minBoundX, maxBoundX),
                boxCenterY = (it.boxCenterY + dyGrid).coerceIn(minBoundY, maxBoundY)
            )
        }
    }

    fun resizeBoxBy(deltaHalfGrid: Float) {
        if (_learnState.value.boxLocked) return
        _learnState.update {
            it.copy(
                boxPreset = BoxPreset.FREE,
                boxHalfSizeGrid = (it.boxHalfSizeGrid + deltaHalfGrid).coerceIn(0.75f, 12f)
            )
        }
    }

    // --- New Palette & Opposite to Theme Palette Actions ---

    fun setDrawingPaletteMode(mode: DrawingPaletteMode) {
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(drawingPaletteMode = mode)
            }
        }
        if (mode == DrawingPaletteMode.STUDIO_PLATTER) {
            _activeDesign.update { it.copy(colorMode = KolamColorMode.FESTIVAL) }
        }
        emitMessage("Palette: ${mode.label}")
    }

    fun selectKolamPlatter(platterId: String) {
        val platter = findKolamPlatter(platterId)
        hapticClick()
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(
                    drawingPaletteMode = DrawingPaletteMode.STUDIO_PLATTER,
                    activeKolamPaletteId = platter.id,
                    dotColorHex = if (current.syncPaletteDotColor) platter.dotHex else current.dotColorHex
                )
            }
        }
        _activeDesign.update { cur ->
            cur.copy(
                colorMode = KolamColorMode.FESTIVAL,
                brushColorHex = platter.strokeHexes.first()
            )
        }
        emitMessage("Platter: ${platter.name}")
    }

    fun selectNewPaletteSwatch(hex: String) {
        hapticTick()
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(drawingPaletteMode = DrawingPaletteMode.NEW_PALETTE)
            }
        }
        _activeDesign.update { cur ->
            cur.copy(
                brushColorHex = hex,
                colorMode = KolamColorMode.SINGLE_BRUSH
            )
        }
    }

    fun setSyncPaletteDotColor(sync: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(syncPaletteDotColor = sync)
            }
        }
    }

    // --- Gallery Actions ---

    fun setGalleryFilter(filter: GalleryFilter) { _galleryState.update { it.copy(filter = filter) } }
    fun setGallerySearch(q: String) { _galleryState.update { it.copy(searchQuery = q) } }

    fun toggleGallerySelectionMode(initialId: Long? = null) {
        _galleryState.update { state ->
            if (state.selectionMode) {
                state.copy(selectionMode = false, selectedIds = emptySet())
            } else {
                state.copy(
                    selectionMode = true,
                    selectedIds = if (initialId != null) setOf(initialId) else emptySet()
                )
            }
        }
    }

    fun toggleGalleryItemSelected(id: Long) {
        _galleryState.update { state ->
            val next = if (id in state.selectedIds) state.selectedIds - id else state.selectedIds + id
            state.copy(selectedIds = next)
        }
    }

    fun selectAllGallery() {
        val visibleIds = filteredGalleryDesigns.value.map { it.id }.toSet()
        _galleryState.update { it.copy(selectionMode = true, selectedIds = visibleIds) }
    }

    fun clearGallerySelection() {
        _galleryState.update { it.copy(selectedIds = emptySet(), selectionMode = false) }
    }

    fun bulkDuplicateSelected() {
        val ids = _galleryState.value.selectedIds
        val targets = savedDesigns.value.filter { it.id in ids }
        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { target ->
                val duplicatedId = repository.duplicateDesign(target)
                cloudSync.onLocalDesignUpserted(duplicatedId)
            }
            clearGallerySelection()
            emitMessage("Duplicated ${targets.size} design${if (targets.size == 1) "" else "s"}")
        }
    }

    fun bulkDeleteSelected() {
        val ids = _galleryState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        val deletedSet = ids.toSet()
        val deletedItems = savedDesigns.value.filter { it.id in deletedSet }
        hapticHeavy()
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDesigns(ids)
            cloudSync.onLocalDesignsDeleted(deletedItems.map { it.cloudSyncId })
            val cur = _activeDesign.value
            val activeWasDeleted = cur.id in deletedSet ||
                (cur.id == 0L && deletedItems.any { it.name == cur.name && it.formula == cur.formula })
            if (activeWasDeleted) {
                val remaining = repository.getAllDesignsOnce().filterNot { it.id in deletedSet }
                val replacement = remaining.firstOrNull() ?: createBlankWorkspaceDesign()
                repository.setLastActiveDesignId(replacement.id)
                withContext(Dispatchers.Main) {
                    applyActiveDesignResettingStage(replacement)
                }
            }
            clearGallerySelection()
            emitMessage("Deleted ${ids.size} design${if (ids.size == 1) "" else "s"}")
        }
    }

    fun toggleDesignFavorite(design: KolamDesign) {
        hapticTick()
        viewModelScope.launch(Dispatchers.IO) {
            repository.setFavorite(design.id, !design.isFavorite)
            cloudSync.onLocalDesignUpserted(design.id)
        }
    }

    fun renameDesign(id: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        hapticClick()
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameDesign(id, clean)
            cloudSync.onLocalDesignUpserted(id)
            if (_activeDesign.value.id == id) {
                _activeDesign.update { it.copy(name = clean) }
            }
            emitMessage("Renamed to \"$clean\"")
        }
    }

    fun duplicateDesign(design: KolamDesign) {
        hapticClick()
        viewModelScope.launch(Dispatchers.IO) {
            val newId = repository.duplicateDesign(design)
            cloudSync.onLocalDesignUpserted(newId)
            emitMessage("Duplicated \"${design.name}\"")
        }
    }

    fun deleteDesign(design: KolamDesign) {
        hapticHeavy()
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDesign(design.id)
            cloudSync.onLocalDesignsDeleted(listOf(design.cloudSyncId))
            val cur = _activeDesign.value
            val activeWasDeleted = cur.id == design.id ||
                (cur.id == 0L && cur.name == design.name && cur.formula == design.formula)
            if (activeWasDeleted) {
                val remaining = repository.getAllDesignsOnce().filterNot { it.id == design.id }
                val replacement = remaining.firstOrNull() ?: createBlankWorkspaceDesign()
                repository.setLastActiveDesignId(replacement.id)
                withContext(Dispatchers.Main) {
                    applyActiveDesignResettingStage(replacement)
                }
            }
            emitMessage("Deleted \"${design.name}\"")
        }
    }

    fun saveImportedPattern(design: KolamDesign) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedId = repository.saveDesign(design.copy(id = 0L, isPreloaded = false))
            repository.setLastActiveDesignId(savedId)
            cloudSync.onLocalDesignUpserted(savedId)
            val persisted = repository.getDesignById(savedId) ?: design.copy(id = savedId, isPreloaded = false)
            withContext(Dispatchers.Main) {
                loadDesignIntoStudio(persisted, AppDestination.LEARN)
                closeImportDialog()
                emitMessage("Imported \"${design.name}\"")
            }
        }
    }

    // --- AR Controls, Multi-Design Scene & Automatic Surface Detection ---

    private fun currentArGridStepNorm(): Float =
        ArDotMatrixSnapper.gridStepNorm(settings.value.dotSpacingPx)

    private fun snapInstanceToMatrix(inst: ArDesignInstance, stepNorm: Float): ArDesignInstance {
        val (snappedX, snappedZ) = ArDotMatrixSnapper.snapOffset(inst.offsetX, inst.offsetZ, stepNorm)
        val snappedRot = ArDotMatrixSnapper.snapRotationDeg(inst.rotationDeg)
        return inst.copy(
            offsetX = snappedX,
            offsetZ = snappedZ,
            rotationDeg = snappedRot,
            rawOffsetX = snappedX,
            rawOffsetZ = snappedZ,
            rawRotationDeg = snappedRot
        )
    }

    private fun updateSelectedArInstance(
        state: ArUiState,
        transform: (ArDesignInstance) -> ArDesignInstance
    ): ArUiState {
        val selectedIds = state.effectiveSelectedIds
        if (selectedIds.isEmpty()) {
            return state.copy(selectedInstanceId = null, selectedInstanceIds = emptySet())
        }
        return state.copy(
            instances = state.instances.map { inst ->
                if (inst.id in selectedIds) transform(inst) else inst
            }
        )
    }

    fun setArSnapToGrid(enabled: Boolean) {
        hapticClick()
        val step = currentArGridStepNorm()
        _arState.update { cur ->
            val selectedIds = cur.effectiveSelectedIds
            if (enabled) {
                val alignedInstances = if (selectedIds.isNotEmpty()) {
                    cur.instances.map { inst ->
                        if (inst.id in selectedIds) snapInstanceToMatrix(inst, step) else inst
                    }
                } else {
                    cur.instances.map { inst -> snapInstanceToMatrix(inst, step) }
                }
                val selAfter = cur.selectedInstanceId?.let { id -> alignedInstances.firstOrNull { it.id == id } }
                val coordLabel = when {
                    selectedIds.size > 1 -> " · ${selectedIds.size} aligned"
                    selAfter != null -> {
                        val (col, row) = ArDotMatrixSnapper.gridCoordinates(selAfter.offsetX, selAfter.offsetZ, step)
                        " · Dot ($col, $row)"
                    }
                    else -> ""
                }
                cur.copy(
                    snapToGridEnabled = true,
                    instances = alignedInstances,
                    detectedStatusLabel = "Snap to Grid ON$coordLabel"
                )
            } else {
                cur.copy(
                    snapToGridEnabled = false,
                    instances = cur.instances.map { inst ->
                        inst.copy(
                            rawOffsetX = inst.offsetX,
                            rawOffsetZ = inst.offsetZ,
                            rawRotationDeg = inst.rotationDeg
                        )
                    },
                    detectedStatusLabel = "Snap to Grid OFF · Free positioning"
                )
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettings { it.copy(arSnapToGrid = enabled) }
        }
    }

    fun toggleArSnapToGrid() {
        setArSnapToGrid(!_arState.value.snapToGridEnabled)
    }

    fun setArSlabDepthMode(is3dSlab: Boolean) {
        hapticTick()
        _arState.update { cur ->
            val targetIds = cur.effectiveSelectedIds
            if (targetIds.isEmpty()) return@update cur
            cur.copy(
                instances = cur.instances.map { inst ->
                    if (inst.id in targetIds) inst.copy(is3dSlabMode = is3dSlab) else inst
                },
                detectedStatusLabel = if (is3dSlab) {
                    "3D Extruded Mesh active"
                } else {
                    "Flat Surface mode active"
                }
            )
        }
    }

    fun setAr3dGeometryType(geometryType: Gadapa3dGeometryType) {
        hapticTick()
        _arState.update { cur ->
            val targetIds = cur.effectiveSelectedIds
            if (targetIds.isEmpty()) return@update cur
            cur.copy(
                instances = cur.instances.map { inst ->
                    if (inst.id in targetIds) {
                        inst.copy(is3dSlabMode = true, geometryType3d = geometryType)
                    } else inst
                },
                detectedStatusLabel = "3D ${geometryType.label} active"
            )
        }
    }

    fun setAr3dReliefDepth(reliefDepth: Float) {
        val clamped = reliefDepth.coerceIn(0f, 1f)
        _arState.update { cur ->
            val targetIds = cur.effectiveSelectedIds
            if (targetIds.isEmpty()) return@update cur
            cur.copy(
                instances = cur.instances.map { inst ->
                    if (inst.id in targetIds) inst.copy(reliefDepth3d = clamped) else inst
                }
            )
        }
    }

    fun addArDesignInstance(
        design: KolamDesign,
        overlayImagePath: String? = null,
        is3dSlabMode: Boolean = false,
        geometryType3d: Gadapa3dGeometryType = Gadapa3dGeometryType.THRESHOLD_SLAB,
        reliefDepth3d: Float = 0.75f
    ) {
        hapticDoubleClick()
        val step = currentArGridStepNorm()
        _arState.update { cur ->
            val ref = cur.selectedInstance ?: cur.instances.firstOrNull()
            val idx = cur.instances.size
            val (placedX, placedZ) = if (cur.snapToGridEnabled) {
                ArDotMatrixSnapper.adjacentGridOffset(
                    refX = ref?.offsetX ?: 0f,
                    refZ = ref?.offsetZ ?: 0f,
                    instanceIndex = idx,
                    stepNorm = step,
                    limit = 0.44f
                )
            } else {
                val colOffset = when (idx % 3) {
                    1 -> 0.22f
                    2 -> -0.22f
                    else -> 0f
                }
                val rowOffset = when ((idx / 3) % 2) {
                    0 -> -0.14f
                    else -> 0.16f
                }
                val rawX = ((ref?.offsetX ?: 0f) + colOffset).coerceIn(-0.42f, 0.42f)
                val rawZ = ((ref?.offsetZ ?: 0.04f) + rowOffset).coerceIn(-0.42f, 0.42f)
                rawX to rawZ
            }
            val newInstance = ArDesignInstance(
                id = "ar_inst_${System.nanoTime()}",
                design = design,
                isFloor3d = ref?.isFloor3d ?: true,
                scale = if (is3dSlabMode) {
                    1.08f
                } else {
                    ((ref?.scale ?: 1.0f) * 0.85f).coerceIn(0.35f, 1.5f)
                },
                rotationDeg = 0f,
                opacity = if (is3dSlabMode) 0.96f else (ref?.opacity ?: 0.88f),
                floorTiltDeg = if (is3dSlabMode) 32f else (ref?.floorTiltDeg ?: 52f),
                perspectiveYawDeg = if (is3dSlabMode) -24f else (ref?.perspectiveYawDeg ?: 0f),
                perspectiveDepth = ref?.perspectiveDepth ?: 0.62f,
                offsetX = placedX,
                offsetZ = placedZ,
                floorHeightOffsetMeters = ref?.floorHeightOffsetMeters ?: 0f,
                overlayImagePath = overlayImagePath,
                is3dSlabMode = is3dSlabMode,
                geometryType3d = geometryType3d,
                reliefDepth3d = reliefDepth3d.coerceIn(0f, 1f),
                rawOffsetX = placedX,
                rawOffsetZ = placedZ,
                rawRotationDeg = 0f
            )
            val snapSuffix = if (cur.snapToGridEnabled) {
                val (col, row) = ArDotMatrixSnapper.gridCoordinates(placedX, placedZ, step)
                " · Snapped ($col, $row)"
            } else {
                " · Drag to move"
            }
            cur.copy(
                instances = cur.instances + newInstance,
                selectedInstanceId = newInstance.id,
                selectedInstanceIds = setOf(newInstance.id),
                multiSelectMode = false,
                autoDetectEnabled = false,
                surfaceLocked = false,
                detectedStatusLabel = "Placed \"${design.name}\"$snapSuffix"
            )
        }
    }

    fun addArPhotoFromUri(uri: Uri, sourceLabel: String) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                ArPhotoStore.copyImageToArPhotos(getApplication(), uri)
            }
            copied.onSuccess { photo ->
                cloudSync.onLocalBackupDataChanged()
                val baseDesign = _activeDesign.value.copy(
                    id = 0L,
                    name = photo.displayName,
                    description = "$sourceLabel · AR Photo"
                )
                addArDesignInstance(
                    design = baseDesign,
                    overlayImagePath = photo.filePath
                )
                val msg = if (_arState.value.snapToGridEnabled) {
                    "Placed \"${photo.displayName}\" aligned to dot grid"
                } else {
                    "Placed \"${photo.displayName}\" in AR"
                }
                emitMessage(msg)
            }.onFailure { err ->
                emitMessage(err.message ?: "Could not import AR photo")
            }
        }
    }

    fun duplicateSelectedArInstance() {
        hapticDoubleClick()
        val step = currentArGridStepNorm()
        _arState.update { cur ->
            val sources = cur.selectedInstances.ifEmpty { listOfNotNull(cur.instances.firstOrNull()) }
            if (sources.isEmpty()) return@update cur

            val newInstances = mutableListOf<ArDesignInstance>()
            var runningCount = cur.instances.size
            for (src in sources) {
                val (dupX, dupZ) = if (cur.snapToGridEnabled) {
                    ArDotMatrixSnapper.adjacentGridOffset(
                        refX = src.offsetX,
                        refZ = src.offsetZ,
                        instanceIndex = runningCount,
                        stepNorm = step,
                        limit = 0.44f
                    )
                } else {
                    (src.offsetX + 0.18f).coerceIn(-0.44f, 0.44f) to
                        (src.offsetZ - 0.10f).coerceIn(-0.44f, 0.44f)
                }
                val dupRot = if (cur.snapToGridEnabled) {
                    ArDotMatrixSnapper.snapRotationDeg(src.rotationDeg)
                } else {
                    src.rotationDeg
                }
                newInstances.add(
                    src.copy(
                        id = "ar_inst_${System.nanoTime()}_$runningCount",
                        offsetX = dupX,
                        offsetZ = dupZ,
                        rotationDeg = dupRot,
                        rawOffsetX = dupX,
                        rawOffsetZ = dupZ,
                        rawRotationDeg = dupRot
                    )
                )
                runningCount++
            }

            val newIds = newInstances.mapTo(LinkedHashSet()) { it.id }
            val leadNew = newInstances.last()
            val status = if (newInstances.size > 1) {
                "Duplicated ${newInstances.size} designs · Drag to move together"
            } else {
                val snapSuffix = if (cur.snapToGridEnabled) {
                    val (col, row) = ArDotMatrixSnapper.gridCoordinates(leadNew.offsetX, leadNew.offsetZ, step)
                    " · Snapped ($col, $row)"
                } else {
                    " · Drag to move"
                }
                "Duplicated \"${leadNew.design.name}\"$snapSuffix"
            }
            cur.copy(
                instances = cur.instances + newInstances,
                selectedInstanceId = leadNew.id,
                selectedInstanceIds = newIds,
                multiSelectMode = newIds.size > 1,
                autoDetectEnabled = false,
                surfaceLocked = false,
                detectedStatusLabel = status
            )
        }
    }

    fun toggleArMultiSelectMode() {
        hapticClick()
        _arState.update { cur ->
            val nextMode = !cur.multiSelectMode
            if (nextMode) {
                val initialIds = cur.effectiveSelectedIds
                cur.copy(
                    multiSelectMode = true,
                    selectedInstanceIds = initialIds,
                    selectedInstanceId = cur.selectedInstanceId ?: initialIds.lastOrNull(),
                    detectedStatusLabel = if (initialIds.size > 1) {
                        "${initialIds.size} designs selected · Drag or adjust together"
                    } else {
                        "Multi-Select ON · Tap 2+ designs to edit together"
                    }
                )
            } else {
                val leadId = cur.selectedInstanceId ?: cur.effectiveSelectedIds.lastOrNull()
                val singleSet = setOfNotNull(leadId)
                cur.copy(
                    multiSelectMode = false,
                    selectedInstanceId = leadId,
                    selectedInstanceIds = singleSet,
                    detectedStatusLabel = if (leadId != null) {
                        val name = cur.instances.firstOrNull { it.id == leadId }?.design?.name ?: "Design"
                        "Selected \"$name\" · Drag to position"
                    } else {
                        "No design selected · Tap any design to edit"
                    }
                )
            }
        }
    }

    fun toggleArInstanceSelection(instanceId: String) {
        hapticTick()
        _arState.update { cur ->
            if (cur.instances.none { it.id == instanceId }) return@update cur
            val nextSet = LinkedHashSet(cur.effectiveSelectedIds)
            if (instanceId in nextSet) {
                nextSet.remove(instanceId)
            } else {
                nextSet.add(instanceId)
            }
            val nextLead = if (instanceId in nextSet) instanceId else nextSet.lastOrNull()
            val status = when (nextSet.size) {
                0 -> "No design selected · Tap any design to edit"
                1 -> {
                    val labelName = cur.instances.firstOrNull { it.id == nextLead }?.design?.name ?: "Design"
                    if (cur.snapToGridEnabled) {
                        "Selected \"$labelName\" · Grid Snap active"
                    } else {
                        "Selected \"$labelName\" · Drag to position"
                    }
                }
                else -> "${nextSet.size} designs selected · Drag or adjust together"
            }
            cur.copy(
                selectedInstanceId = nextLead,
                selectedInstanceIds = nextSet,
                multiSelectMode = if (nextSet.size > 1) true else cur.multiSelectMode,
                detectedStatusLabel = status
            )
        }
    }

    fun selectAllArInstances() {
        hapticClick()
        _arState.update { cur ->
            if (cur.instances.isEmpty()) return@update cur
            val allIds = cur.instances.mapTo(LinkedHashSet()) { it.id }
            val lead = cur.selectedInstanceId?.takeIf { it in allIds } ?: cur.instances.last().id
            cur.copy(
                selectedInstanceId = lead,
                selectedInstanceIds = allIds,
                multiSelectMode = allIds.size > 1,
                detectedStatusLabel = if (allIds.size > 1) {
                    "All ${allIds.size} designs selected · Drag or adjust together"
                } else {
                    "Selected \"${cur.instances.first().design.name}\""
                }
            )
        }
    }

    fun selectArInstance(instanceId: String?) {
        if (instanceId != null && _arState.value.multiSelectMode) {
            toggleArInstanceSelection(instanceId)
            return
        }
        hapticTick()
        _arState.update { cur ->
            val validId = instanceId?.takeIf { id -> cur.instances.any { it.id == id } }
            val nextSet = setOfNotNull(validId)
            cur.copy(
                selectedInstanceId = validId,
                selectedInstanceIds = nextSet,
                multiSelectMode = if (validId == null) false else cur.multiSelectMode,
                detectedStatusLabel = if (validId == null) {
                    "No design selected · Tap any design to edit"
                } else {
                    val labelName = cur.instances.firstOrNull { it.id == validId }?.design?.name ?: "Design"
                    if (cur.snapToGridEnabled) {
                        "Selected \"$labelName\" · Grid Snap active"
                    } else {
                        "Selected \"$labelName\" · Drag to position"
                    }
                }
            )
        }
    }

    fun removeArInstance(instanceId: String) {
        hapticClick()
        _arState.update { cur ->
            if (cur.instances.size <= 1) return@update cur
            val next = cur.instances.filterNot { it.id == instanceId }
            val nextIds = LinkedHashSet(cur.effectiveSelectedIds).apply { remove(instanceId) }
            if (nextIds.isEmpty()) {
                next.lastOrNull()?.id?.let { nextIds.add(it) }
            }
            val nextSel = if (cur.selectedInstanceId == instanceId) {
                nextIds.lastOrNull()
            } else {
                cur.selectedInstanceId
            }
            cur.copy(
                instances = next,
                selectedInstanceId = nextSel,
                selectedInstanceIds = nextIds,
                multiSelectMode = cur.multiSelectMode && next.size > 1,
                detectedStatusLabel = "${next.size} design${if (next.size == 1) "" else "s"} in scene"
            )
        }
    }

    fun setArFloorMode(floor3d: Boolean) {
        hapticClick()
        _arState.update { cur ->
            if (cur.effectiveSelectedIds.isEmpty()) return@update cur
            val nextBase = cur.copy(
                autoDetectEnabled = false,
                surfaceLocked = false,
                detectedSurfaceType = if (floor3d) DetectedSurfaceType.FLOOR else DetectedSurfaceType.WALL,
                detectedStatusLabel = if (floor3d) "Floor 3D · Drag to move" else "Wall / Door · Drag to move"
            )
            updateSelectedArInstance(nextBase) { inst ->
                inst.copy(
                    isFloor3d = floor3d,
                    floorTiltDeg = if (floor3d) 52f else 0f,
                    perspectiveYawDeg = 0f
                )
            }
        }
    }

    fun setArScale(scale: Float) {
        val clamped = scale.coerceIn(0.25f, 2.0f)
        _arState.update { cur ->
            val selectedIds = cur.effectiveSelectedIds
            if (selectedIds.size > 1) {
                val prevLead = cur.selectedInstance?.scale?.coerceAtLeast(0.05f) ?: 1f
                val ratio = clamped / prevLead
                updateSelectedArInstance(cur) { inst ->
                    val nextScale = if (inst.id == cur.selectedInstance?.id) clamped else (inst.scale * ratio).coerceIn(0.25f, 2.0f)
                    inst.copy(scale = nextScale)
                }
            } else {
                updateSelectedArInstance(cur) { it.copy(scale = clamped) }
            }
        }
    }

    fun setArRotation(deg: Float) {
        val normalized = ((deg % 360f) + 360f) % 360f
        var snappedTick = false
        _arState.update { cur ->
            val targetDeg = if (cur.snapToGridEnabled) {
                ArDotMatrixSnapper.snapRotationDeg(normalized)
            } else {
                normalized
            }
            val prevRot = cur.selectedInstance?.rotationDeg
            if (cur.snapToGridEnabled && prevRot != null && kotlin.math.abs(targetDeg - prevRot) >= 1f) {
                snappedTick = true
            }
            val selectedIds = cur.effectiveSelectedIds
            if (selectedIds.size > 1 && prevRot != null) {
                val delta = targetDeg - prevRot
                updateSelectedArInstance(cur) { inst ->
                    if (inst.id == cur.selectedInstance?.id) {
                        inst.copy(rotationDeg = targetDeg, rawRotationDeg = normalized)
                    } else {
                        val nextRaw = ((inst.rawRotationDeg + delta) % 360f + 360f) % 360f
                        val nextRot = if (cur.snapToGridEnabled) ArDotMatrixSnapper.snapRotationDeg(nextRaw) else nextRaw
                        inst.copy(rotationDeg = nextRot, rawRotationDeg = nextRaw)
                    }
                }
            } else {
                updateSelectedArInstance(cur) {
                    it.copy(rotationDeg = targetDeg, rawRotationDeg = normalized)
                }
            }
        }
        if (snappedTick) hapticTick()
    }

    fun setArOpacity(op: Float) {
        val clamped = op.coerceIn(0.30f, 1.0f)
        _arState.update { cur ->
            updateSelectedArInstance(cur) { it.copy(opacity = clamped) }
        }
    }

    fun setArTilt(tilt: Float) {
        val clamped = tilt.coerceIn(-75f, 75f)
        _arState.update { cur ->
            val base = if (cur.effectiveSelectedIds.isNotEmpty()) cur.copy(autoDetectEnabled = false) else cur
            updateSelectedArInstance(base) { it.copy(floorTiltDeg = clamped) }
        }
    }

    fun setArPerspectiveYaw(yawDeg: Float) {
        val clamped = yawDeg.coerceIn(-65f, 65f)
        _arState.update { cur ->
            val base = if (cur.effectiveSelectedIds.isNotEmpty()) cur.copy(autoDetectEnabled = false) else cur
            updateSelectedArInstance(base) { it.copy(perspectiveYawDeg = clamped) }
        }
    }

    fun setArPerspectiveDepth(depth: Float) {
        val clamped = depth.coerceIn(0f, 1f)
        _arState.update { cur ->
            updateSelectedArInstance(cur) { it.copy(perspectiveDepth = clamped) }
        }
    }

    fun setArFloorHeightOffset(meters: Float) {
        val clamped = meters.coerceIn(-0.50f, 0.50f)
        _arState.update { cur ->
            val selectedIds = cur.effectiveSelectedIds
            val prevLead = cur.selectedInstance?.floorHeightOffsetMeters
            if (selectedIds.size > 1 && prevLead != null) {
                val delta = clamped - prevLead
                updateSelectedArInstance(cur) { inst ->
                    val nextH = if (inst.id == cur.selectedInstance?.id) clamped else (inst.floorHeightOffsetMeters + delta).coerceIn(-0.50f, 0.50f)
                    inst.copy(floorHeightOffsetMeters = nextH)
                }
            } else {
                updateSelectedArInstance(cur) { inst ->
                    inst.copy(floorHeightOffsetMeters = clamped)
                }
            }
        }
    }

    fun nudgeArFloorHeightOffset(deltaMeters: Float) {
        hapticTick()
        _arState.update { cur ->
            updateSelectedArInstance(cur) { inst ->
                val snappedCm = ((inst.floorHeightOffsetMeters + deltaMeters) * 100f).roundToInt()
                inst.copy(floorHeightOffsetMeters = (snappedCm / 100f).coerceIn(-0.50f, 0.50f))
            }
        }
    }

    fun resetArFloorHeightOffset() {
        hapticClick()
        _arState.update { cur ->
            updateSelectedArInstance(cur) { inst ->
                inst.copy(floorHeightOffsetMeters = 0f)
            }
        }
    }



    fun applyArTransformDelta(
        dxNorm: Float,
        dyNorm: Float,
        zoomFactor: Float,
        rotateDeltaDeg: Float
    ) {
        val step = currentArGridStepNorm()
        var crossedGridDetent = false
        _arState.update { cur ->
            val selectedIds = cur.effectiveSelectedIds
            if (selectedIds.isEmpty()) return@update cur
            val hasPan = !cur.surfaceLocked && (dxNorm != 0f || dyNorm != 0f)
            val hasZoom = zoomFactor != 1f
            val hasRotate = rotateDeltaDeg != 0f
            if (!hasPan && !hasZoom && !hasRotate) return@update cur

            val snapOn = cur.snapToGridEnabled
            var statusOverride: String? = null

            val updatedState = updateSelectedArInstance(cur) { inst ->
                val nextRawX = if (hasPan) (inst.rawOffsetX + dxNorm).coerceIn(-0.55f, 0.55f) else inst.rawOffsetX
                val nextRawZ = if (hasPan) (inst.rawOffsetZ + dyNorm).coerceIn(-0.55f, 0.55f) else inst.rawOffsetZ
                val nextRawRot = if (hasRotate) ((inst.rawRotationDeg + rotateDeltaDeg) % 360f + 360f) % 360f else inst.rawRotationDeg

                val (finalX, finalZ) = if (hasPan && snapOn) {
                    ArDotMatrixSnapper.snapOffset(nextRawX, nextRawZ, step)
                } else if (hasPan) {
                    nextRawX to nextRawZ
                } else {
                    inst.offsetX to inst.offsetZ
                }

                val finalRot = if (hasRotate && snapOn) {
                    ArDotMatrixSnapper.snapRotationDeg(nextRawRot)
                } else if (hasRotate) {
                    nextRawRot
                } else {
                    inst.rotationDeg
                }

                if (snapOn) {
                    val posChanged = kotlin.math.abs(finalX - inst.offsetX) > 1e-4f ||
                        kotlin.math.abs(finalZ - inst.offsetZ) > 1e-4f
                    val rotChanged = kotlin.math.abs(finalRot - inst.rotationDeg) >= 1f
                    if (posChanged || rotChanged) {
                        crossedGridDetent = true
                    }
                    if (hasPan && inst.id == cur.selectedInstance?.id) {
                        val (col, row) = ArDotMatrixSnapper.gridCoordinates(finalX, finalZ, step)
                        statusOverride = if (selectedIds.size > 1) {
                            "Snapped ${selectedIds.size} designs · Lead ($col, $row)"
                        } else {
                            "Snapped to Dot ($col, $row)"
                        }
                    }
                }

                inst.copy(
                    offsetX = finalX,
                    offsetZ = finalZ,
                    rawOffsetX = nextRawX,
                    rawOffsetZ = nextRawZ,
                    scale = if (hasZoom) (inst.scale * zoomFactor).coerceIn(0.25f, 2.0f) else inst.scale,
                    rotationDeg = finalRot,
                    rawRotationDeg = nextRawRot
                )
            }

            if (hasPan) {
                updatedState.copy(
                    autoDetectEnabled = false,
                    detectedStatusLabel = statusOverride ?: when {
                        selectedIds.size > 1 -> "Moving ${selectedIds.size} designs together"
                        cur.instances.size <= 1 -> "Unlocked · Drag to position"
                        else -> "Moving design · ${cur.instances.size} in scene"
                    }
                )
            } else {
                updatedState
            }
        }
        if (crossedGridDetent) {
            hapticTick()
        }
    }

    fun updateArOffset(dxNorm: Float, dyNorm: Float) {
        applyArTransformDelta(dxNorm = dxNorm, dyNorm = dyNorm, zoomFactor = 1f, rotateDeltaDeg = 0f)
    }

    fun setArAutoDetect(enabled: Boolean) {
        hapticTick()
        _arState.update {
            it.copy(
                autoDetectEnabled = enabled,
                surfaceLocked = false,
                detectedStatusLabel = if (enabled) "Auto tracking · Drag anytime to move" else "Manual placement · Drag to move"
            )
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(arAutoTrackSurface = enabled) }
        }
    }

    fun toggleArSurfaceLock() {
        hapticClick()
        _arState.update { cur ->
            val nextLocked = !cur.surfaceLocked
            cur.copy(
                surfaceLocked = nextLocked,
                detectedStatusLabel = if (nextLocked) {
                    "Locked on ${cur.detectedSurfaceType.label}"
                } else {
                    "Unlocked · Drag to move design"
                }
            )
        }
    }

    fun onArSurfaceDetected(result: ArSurfaceDetectionResult) {
        val step = currentArGridStepNorm()
        _arState.update { cur ->
            val updatedMeta = cur.copy(
                detectedSurfaceType = result.surfaceType,
                detectedConfidence = result.confidence,
                detectedStatusLabel = if (cur.surfaceLocked) "Locked · ${result.surfaceType.label}" else result.statusLabel,
                targetSpotXNorm = result.bestXNorm,
                targetSpotYNorm = result.bestYNorm
            )
            // Only auto-align when a single design is active, unlocked, and selected
            if (!cur.autoDetectEnabled || cur.surfaceLocked || cur.instances.size != 1 || cur.selectedInstanceId == null) {
                updatedMeta
            } else {
                val inst = cur.instances.first()
                val isFloor = result.surfaceType == DetectedSurfaceType.FLOOR
                val smoothAlpha = 0.28f
                val smoothX = (inst.rawOffsetX + (result.bestXNorm - inst.rawOffsetX) * smoothAlpha).coerceIn(-0.35f, 0.35f)
                val smoothZ = (inst.rawOffsetZ + (result.bestYNorm - inst.rawOffsetZ) * smoothAlpha).coerceIn(-0.35f, 0.35f)
                val (finalX, finalZ) = if (cur.snapToGridEnabled) {
                    ArDotMatrixSnapper.snapOffset(smoothX, smoothZ, step, limit = 0.35f)
                } else {
                    smoothX to smoothZ
                }
                val targetTilt = if (isFloor) result.suggestedTiltDeg else 0f
                val nextTilt = inst.floorTiltDeg + (targetTilt - inst.floorTiltDeg) * 0.25f
                val nextYaw = inst.perspectiveYawDeg * 0.85f
                updatedMeta.copy(
                    instances = listOf(
                        inst.copy(
                            isFloor3d = isFloor,
                            offsetX = finalX,
                            offsetZ = finalZ,
                            rawOffsetX = smoothX,
                            rawOffsetZ = smoothZ,
                            floorTiltDeg = nextTilt.coerceIn(-75f, 75f),
                            perspectiveYawDeg = if (kotlin.math.abs(nextYaw) < 0.5f) 0f else nextYaw
                        )
                    )
                )
            }
        }
    }

    fun onArAnchorPlaced(instanceId: String?, isFloor: Boolean, statusLabel: String) {
        hapticHeavy()
        _arState.update { cur ->
            val targetId = instanceId ?: cur.selectedInstanceId ?: cur.instances.firstOrNull()?.id
            val baseMeta = cur.copy(
                detectedSurfaceType = if (isFloor) DetectedSurfaceType.FLOOR else DetectedSurfaceType.WALL,
                detectedConfidence = 1.0f,
                detectedStatusLabel = if (cur.snapToGridEnabled) {
                    "$statusLabel · Grid Snap (0, 0)"
                } else {
                    "$statusLabel · Drag to adjust"
                }
            )
            if (targetId == null) {
                baseMeta
            } else {
                baseMeta.copy(
                    instances = baseMeta.instances.map { inst ->
                        if (inst.id == targetId) {
                            val snappedRot = if (cur.snapToGridEnabled) {
                                ArDotMatrixSnapper.snapRotationDeg(inst.rotationDeg)
                            } else {
                                inst.rotationDeg
                            }
                            inst.copy(
                                isFloor3d = isFloor,
                                offsetX = 0f,
                                offsetZ = 0f,
                                rawOffsetX = 0f,
                                rawOffsetZ = 0f,
                                rotationDeg = snappedRot,
                                rawRotationDeg = snappedRot
                            )
                        } else {
                            inst
                        }
                    }
                )
            }
        }
    }

    fun resetArView() {
        hapticClick()
        val active = _activeDesign.value
        _arState.update {
            val defaultZ = if (it.snapToGridEnabled) 0f else 0.04f
            it.copy(
                instances = listOf(
                    ArDesignInstance(
                        id = AR_PRIMARY_INSTANCE_ID,
                        design = active,
                        isFloor3d = true,
                        scale = 1.0f,
                        rotationDeg = 0f,
                        opacity = 0.88f,
                        floorTiltDeg = 52f,
                        perspectiveYawDeg = 0f,
                        perspectiveDepth = 0.62f,
                        offsetX = 0f,
                        offsetZ = defaultZ,
                        floorHeightOffsetMeters = 0f,
                        rawOffsetX = 0f,
                        rawOffsetZ = defaultZ,
                        rawRotationDeg = 0f
                    )
                ),
                selectedInstanceId = AR_PRIMARY_INSTANCE_ID,
                selectedInstanceIds = setOf(AR_PRIMARY_INSTANCE_ID),
                multiSelectMode = false,
                autoDetectEnabled = true,
                surfaceLocked = false,
                detectedStatusLabel = if (it.snapToGridEnabled) {
                    "Snap to Grid ON · Scanning surface…"
                } else {
                    "Scanning floor or wall…"
                },
                arResetNonce = it.arResetNonce + 1
            )
        }
    }
    fun setArPhotoUri(uri: Uri?) {
        _arState.update {
            it.copy(
                customPhotoUri = uri,
                useCourtyardFallback = uri == null && it.useCourtyardFallback,
                surfaceLocked = false
            )
        }
    }
    fun setArCourtyardFallback(useFallback: Boolean) {
        _arState.update {
            it.copy(
                useCourtyardFallback = useFallback,
                customPhotoUri = if (useFallback) null else it.customPhotoUri,
                surfaceLocked = false
            )
        }
    }
    fun toggleArHideUi() { _arState.update { it.copy(hideUi = !it.hideUi) } }

    // --- Settings & Custom Splatter Updates ---

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            var nextSnapshot: AppSettings? = null
            repository.updateSettings { current ->
                val updated = transform(current)
                nextSnapshot = updated
                updated
            }
            val updated = nextSnapshot ?: return@launch
            if (!updated.inkSplatterEffects) {
                _drawState.update { it.copy(particles = emptyList()) }
            }
            if (!updated.tapHoldFullPreview && _learnState.value.isHoldingFullPreview) {
                setHoldingFullPreview(false)
            }
        }
    }

    fun updateSplatterConfig(transform: (SplatterStyleConfig) -> SplatterStyleConfig) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val next = transform(current.splatterConfig)
                current.copy(
                    splatterShape = next.shape,
                    splatterColorSource = next.colorSource,
                    splatterCount = next.dropletCount.coerceIn(3, 18),
                    splatterSpreadDp = next.spreadDp.coerceIn(8f, 40f),
                    splatterSizeDp = next.sizeDp.coerceIn(0.8f, 4.0f),
                    splatterDurationMs = next.durationMs.coerceIn(180L, 760L),
                    splatterGravity = next.gravity,
                    splatterShowRing = next.showRing,
                    splatterTrailEnabled = next.trailEnabled
                )
            }
        }
    }

    fun setInkSplatterEnabled(enabled: Boolean) {
        if (!enabled) {
            _drawState.update { it.copy(particles = emptyList()) }
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(inkSplatterEffects = enabled) }
        }
    }

    fun toggleGatesVisibility() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(showGates = !it.showGates) }
        }
    }

    fun toggleSymmetryGuides() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(symmetryGuides = !it.symmetryGuides) }
        }
    }

    fun toggleInkSplatter() {
        setInkSplatterEnabled(!settings.value.inkSplatterEffects)
    }

    fun toggleTouchMagnifier() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(touchMagnifierLoupe = !it.touchMagnifierLoupe) }
        }
    }

    fun setDotShape(shape: DotShape) {
        viewModelScope.launch { repository.updateSettings { it.copy(dotShape = shape) } }
    }

    fun setFloorScaleUnit(unit: FloorScaleUnit) {
        viewModelScope.launch { repository.updateSettings { it.copy(floorScaleUnit = unit) } }
    }

    fun setFloorAlignmentMode(mode: FloorAlignmentMode) {
        viewModelScope.launch { repository.updateSettings { it.copy(floorAlignmentMode = mode) } }
    }

    // --- Extract Kolam from Photo (Firebase AI Logic + Drive Backup Integrated) ---

    fun refreshExtractedKolamsFromDisk() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                ExtractedKolamStore.loadAll(getApplication())
            }
            _extractedKolams.value = loaded
        }
    }

    fun openExtractKolamSheet() {
        hapticClick()
        _extractSession.update { it.copy(isSheetOpen = true) }
    }

    fun closeExtractKolamSheet() {
        extractAiJob?.cancel()
        extractRedrawJob?.cancel()
        extractRecomputeJob?.cancel()
        _extractSession.value = ExtractKolamSessionState(isSheetOpen = false)
    }

    fun setExtractPhotoUri(uri: Uri) {
        extractAiJob?.cancel()
        extractRedrawJob?.cancel()
        extractRecomputeJob?.cancel()
        _extractSession.update {
            it.copy(
                isSheetOpen = true,
                sourceUriString = uri.toString(),
                originalBitmap = null,
                extractedBitmap = null,
                runState = ExtractionRunState.Idle,
                isAiRedrawing = false,
                aiRedrawError = null,
                designName = "",
                tags = emptyList(),
                estimatedGrid = ExtractedGridInfo(),
                symmetry = "freehand",
                colorPalette = listOf("#F8FAFC"),
                extractionNotes = ""
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val bmp = KolamLineExtractor.decodeOrientedBitmap(
                    context = getApplication(),
                    uri = uri,
                    maxDimPx = KolamLineExtractor.MAX_PREVIEW_DIM
                ) ?: return@withContext null
                val autoInvert = KolamLineExtractor.shouldInvertForChalk(bmp)
                val initialOverlay = KolamLineExtractor.extractLinePattern(
                    source = bmp,
                    threshold = 0.52f,
                    contrast = 1.35f,
                    invert = autoInvert,
                    highContrastWhiteChalk = true,
                    maxOutputDim = KolamLineExtractor.MAX_SAVED_OVERLAY_DIM
                )
                Triple(bmp, autoInvert, initialOverlay)
            }
            if (result == null) {
                _extractSession.update {
                    it.copy(runState = ExtractionRunState.Error("Could not read that photo. Please try a JPG, PNG, or WebP image."))
                }
                return@launch
            }
            val (bmp, autoInvert, initialOverlay) = result
            _extractSession.update { cur ->
                if (cur.sourceUriString != uri.toString()) cur
                else cur.copy(
                    originalBitmap = bmp,
                    extractedBitmap = initialOverlay,
                    invertForLightLines = autoInvert,
                    threshold = 0.52f,
                    contrast = 1.35f,
                    highContrastWhiteChalk = true,
                    runState = ExtractionRunState.Idle
                )
            }
        }
    }

    fun runGeminiKolamExtraction() {
        val snapshot = _extractSession.value
        val orig = snapshot.originalBitmap ?: run {
            emitMessage("Please choose or capture a Kolam photo first")
            return
        }
        extractAiJob?.cancel()
        extractAiJob = viewModelScope.launch {
            _extractSession.update {
                it.copy(
                    runState = ExtractionRunState.Extracting("Analyzing Kolam geometry with Gemini…"),
                    aiRedrawError = null
                )
            }
            try {
                val metadata = withContext(Dispatchers.IO) {
                    photoAiAnalyzer.analyzePhoto(orig)
                }
                val recomputedOverlay = withContext(Dispatchers.Default) {
                    val cur = _extractSession.value
                    KolamLineExtractor.extractLinePattern(
                        source = orig,
                        threshold = cur.threshold,
                        contrast = cur.contrast,
                        invert = cur.invertForLightLines,
                        highContrastWhiteChalk = cur.highContrastWhiteChalk,
                        maxOutputDim = KolamLineExtractor.MAX_SAVED_OVERLAY_DIM
                    )
                }
                _extractSession.update { cur ->
                    cur.copy(
                        extractedBitmap = cur.extractedBitmap ?: recomputedOverlay,
                        runState = ExtractionRunState.Ready,
                        designName = metadata.designName,
                        category = metadata.category,
                        tags = metadata.tags,
                        estimatedGrid = metadata.estimatedGrid,
                        symmetry = metadata.symmetry,
                        colorPalette = metadata.colorPalette,
                        extractionNotes = metadata.extractionNotes
                    )
                }
                hapticDoubleClick()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("KolamViewModel", "Gemini Kolam extraction failed", e)
                val baseMessage = e.message?.takeIf { it.isNotBlank() }
                    ?: "Gemini could not analyze this photo. Please check your connection and retry."
                val friendly = if (baseMessage.contains("app check", ignoreCase = true) && !appCheckStatusDetail.isNullOrBlank()) {
                    "$baseMessage\n$appCheckStatusDetail"
                } else {
                    baseMessage
                }
                _extractSession.update {
                    it.copy(runState = ExtractionRunState.Error(friendly))
                }
            }
        }
    }

    fun runAiCleanRedraw() {
        val orig = _extractSession.value.originalBitmap ?: return
        extractRedrawJob?.cancel()
        extractRedrawJob = viewModelScope.launch {
            _extractSession.update { it.copy(isAiRedrawing = true, aiRedrawError = null) }
            try {
                val cleaned = withContext(Dispatchers.IO) {
                    photoAiAnalyzer.redrawCleanPattern(orig)
                }
                _extractSession.update {
                    it.copy(
                        extractedBitmap = cleaned,
                        isAiRedrawing = false,
                        highContrastWhiteChalk = true
                    )
                }
                hapticDoubleClick()
                emitMessage("AI recreated clean chalk lines")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("KolamViewModel", "AI clean redraw failed", e)
                val baseMsg = e.message?.takeIf { it.isNotBlank() }
                    ?: "AI clean redraw is currently unavailable. You can adjust Threshold and Contrast below."
                val msg = if (baseMsg.contains("app check", ignoreCase = true) && !appCheckStatusDetail.isNullOrBlank()) {
                    "$baseMsg\n$appCheckStatusDetail"
                } else {
                    baseMsg
                }
                _extractSession.update {
                    it.copy(isAiRedrawing = false, aiRedrawError = msg)
                }
            }
        }
    }

    fun updateExtractThreshold(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        _extractSession.update { it.copy(threshold = clamped, aiRedrawError = null) }
        scheduleRecomputeExtractedPreview()
    }

    fun updateExtractContrast(value: Float) {
        val clamped = value.coerceIn(0.5f, 2.5f)
        _extractSession.update { it.copy(contrast = clamped, aiRedrawError = null) }
        scheduleRecomputeExtractedPreview()
    }

    fun toggleExtractInvert() {
        _extractSession.update { it.copy(invertForLightLines = !it.invertForLightLines) }
        scheduleRecomputeExtractedPreview()
    }

    fun toggleExtractHighContrastChalk() {
        _extractSession.update { it.copy(highContrastWhiteChalk = !it.highContrastWhiteChalk) }
        scheduleRecomputeExtractedPreview()
    }

    fun toggleExtractPreviewBg() {
        _extractSession.update { it.copy(useDarkPreviewBg = !it.useDarkPreviewBg) }
    }

    private fun scheduleRecomputeExtractedPreview() {
        extractRecomputeJob?.cancel()
        extractRecomputeJob = viewModelScope.launch {
            delay(55L)
            val snap = _extractSession.value
            val orig = snap.originalBitmap ?: return@launch
            val updated = withContext(Dispatchers.Default) {
                KolamLineExtractor.extractLinePattern(
                    source = orig,
                    threshold = snap.threshold,
                    contrast = snap.contrast,
                    invert = snap.invertForLightLines,
                    highContrastWhiteChalk = snap.highContrastWhiteChalk,
                    maxOutputDim = KolamLineExtractor.MAX_SAVED_OVERLAY_DIM
                )
            }
            _extractSession.update { cur ->
                if (cur.originalBitmap === orig) cur.copy(extractedBitmap = updated) else cur
            }
        }
    }

    fun updateExtractName(name: String) {
        _extractSession.update { it.copy(designName = name.take(48)) }
    }

    fun updateExtractCategory(category: ExtractedKolamCategory) {
        _extractSession.update { it.copy(category = category) }
    }

    fun addExtractTag(rawTag: String) {
        val cleaned = rawTag.trim().lowercase().removePrefix("#").take(24)
        if (cleaned.isEmpty()) return
        _extractSession.update { cur ->
            if (cleaned in cur.tags || cur.tags.size >= 8) cur
            else cur.copy(tags = cur.tags + cleaned)
        }
    }

    fun removeExtractTag(tag: String) {
        _extractSession.update { cur -> cur.copy(tags = cur.tags.filterNot { it == tag }) }
    }

    fun saveExtractedKolam() {
        val snap = _extractSession.value
        val orig = snap.originalBitmap
        val pattern = snap.extractedBitmap
        if (orig == null || pattern == null || snap.isSaving) {
            emitMessage("Extract a Kolam pattern before saving")
            return
        }
        _extractSession.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExtractedKolamStore.saveNew(
                    context = getApplication(),
                    designName = snap.designName.ifBlank { "Extracted Kolam" },
                    category = snap.category,
                    tags = snap.tags,
                    estimatedGrid = snap.estimatedGrid,
                    symmetry = snap.symmetry,
                    colorPalette = snap.colorPalette,
                    extractionNotes = snap.extractionNotes,
                    originalPhoto = orig,
                    extractedPattern = pattern,
                    invertedPattern = snap.invertForLightLines,
                    thresholdLevel = snap.threshold,
                    contrastLevel = snap.contrast
                )
            }
            result.onSuccess { saved ->
                hapticDoubleClick()
                _extractedKolams.update { cur -> listOf(saved) + cur.filterNot { it.id == saved.id } }
                cloudSync.onLocalBackupDataChanged()
                closeExtractKolamSheet()
                _galleryState.update { it.copy(filter = GalleryFilter.EXTRACTED, searchQuery = "") }
                selectTab(AppDestination.GALLERY)
                emitMessage("Saved \"${saved.designName}\" (included in Drive backup)")
            }.onFailure { err ->
                _extractSession.update { it.copy(isSaving = false) }
                emitMessage(err.message ?: "Could not save extracted Kolam")
            }
        }
    }

    fun traceExtractedKolamOnGrid(item: SavedExtractedKolam) {
        editExtractedKolamInDraw(item)
    }

    /**
     * Converts an extracted Kolam overlay into ordered vector strokes aligned to the detected
     * dot grid so it animates smoothly in Learn (Step-by-Step).
     */
    fun openExtractedKolamInStepByStep(item: SavedExtractedKolam) {
        hapticDoubleClick()
        viewModelScope.launch {
            val baseDesign = item.toTraceableDesign()
            val vectorizedStrokes = withContext(Dispatchers.Default) {
                KolamLineVectorizer.vectorizeFromPath(
                    extractedPatternPath = item.extractedPatternPath,
                    targetDots = baseDesign.dots,
                    primaryColorHex = baseDesign.brushColorHex,
                    preferBorderOrder = item.category == ExtractedKolamCategory.BORDER
                )
            }
            val playableDesign = baseDesign.copy(
                markerStrokes = vectorizedStrokes,
                hideAutoWeave = true
            )
            applyActiveDesignResettingStage(playableDesign)
            _drawState.update {
                it.copy(
                    traceReferenceImagePath = item.extractedPatternPath,
                    traceReferenceOpacity = 0.24f
                )
            }
            _homeExploreSelected.value = false
            selectTab(AppDestination.LEARN)
            if (vectorizedStrokes.isNotEmpty()) {
                _learnState.update { it.copy(progress = 0f, isPlaying = false) }
                emitMessage("Loaded \"${item.designName}\" (${vectorizedStrokes.size} steps) — tap Play")
            } else {
                emitMessage("Could not trace strokes from this image. Try adjusting Threshold & saving again.")
            }
        }
    }

    /**
     * Converts an extracted Kolam overlay into editable vector strokes and loads it into
     * Draw Studio with a subtle reference overlay underneath so users can edit, recolor,
     * erase, add dots/loops, and save a new Kolam Design.
     */
    fun editExtractedKolamInDraw(item: SavedExtractedKolam) {
        hapticDoubleClick()
        viewModelScope.launch {
            val baseDesign = item.toTraceableDesign()
            val vectorizedStrokes = withContext(Dispatchers.Default) {
                KolamLineVectorizer.vectorizeFromPath(
                    extractedPatternPath = item.extractedPatternPath,
                    targetDots = baseDesign.dots,
                    primaryColorHex = baseDesign.brushColorHex,
                    preferBorderOrder = item.category == ExtractedKolamCategory.BORDER
                )
            }
            val editableDesign = baseDesign.copy(
                markerStrokes = vectorizedStrokes,
                hideAutoWeave = true
            )
            applyActiveDesignResettingStage(editableDesign)
            _drawState.update {
                it.copy(
                    traceReferenceImagePath = item.extractedPatternPath,
                    traceReferenceOpacity = 0.26f,
                    activeTool = if (vectorizedStrokes.isNotEmpty()) DrawCanvasTool.MARKER else it.activeTool
                )
            }
            selectTab(AppDestination.DRAW)
            emitMessage(
                if (vectorizedStrokes.isNotEmpty()) {
                    "Editing \"${item.designName}\" (${vectorizedStrokes.size} vector strokes) — tap Save to keep"
                } else {
                    "Tracing \"${item.designName}\" on ${item.estimatedGrid.badgeLabel}"
                }
            )
        }
    }

    fun projectExtractedKolamInAr(item: SavedExtractedKolam) {
        if (!settings.value.enable3dFeatures) {
            emitMessage("Enable 3D & AR features in Settings first")
            return
        }
        hapticDoubleClick()
        addArDesignInstance(
            design = item.toTraceableDesign(),
            overlayImagePath = item.extractedPatternPath
        )
        selectTab(AppDestination.AR)
        emitMessage("Projecting \"${item.designName}\" in AR")
    }

    fun deleteExtractedKolam(item: SavedExtractedKolam) {
        hapticClick()
        pendingExtractedDeletes.remove(item.id)?.cancel()
        _extractedKolams.update { cur -> cur.filterNot { it.id == item.id } }
        viewModelScope.launch(Dispatchers.IO) {
            ExtractedKolamStore.deleteById(getApplication(), item.id, deleteFilesImmediately = false)
            cloudSync.onLocalBackupDataChanged()
        }
        _undoDeleteExtractedEvents.tryEmit(item)
        pendingExtractedDeletes[item.id] = viewModelScope.launch {
            delay(5500L)
            withContext(Dispatchers.IO) {
                ExtractedKolamStore.deleteFilesQuietly(item)
            }
            pendingExtractedDeletes.remove(item.id)
        }
    }

    fun undoDeleteExtractedKolam(item: SavedExtractedKolam) {
        pendingExtractedDeletes.remove(item.id)?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            ExtractedKolamStore.restoreDeleted(getApplication(), item)
            val reloaded = ExtractedKolamStore.loadAll(getApplication())
            _extractedKolams.value = reloaded
            cloudSync.onLocalBackupDataChanged()
        }
        emitMessage("Restored \"${item.designName}\"")
    }
}
