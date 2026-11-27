package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DotCoord
import com.example.engine.GridFamily
import com.example.engine.PrastaramEngine
import com.example.ui.DotEditTool
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.util.KolamHaptics
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class DotGridLatticeMode(val label: String) {
    STRAIGHT("Straight"),
    STAGGERED("Staggered")
}

@Immutable
data class DotGridSnapshot(
    val rows: Int,
    val cols: Int,
    val latticeMode: DotGridLatticeMode,
    val activeDots: Set<DotCoord>
)

/**
 * Hoisted, state-managed controller for the Interactive Kolam Dot Grid Canvas.
 * Supports toggling, adding, and removing Pulli dots, resizing rows/columns,
 * straight vs. staggered lattice generation, 1x/4x/8x symmetry mirroring, and undo/redo.
 */
@Stable
class DotGridCanvasState(
    initialRows: Int,
    initialCols: Int,
    initialDots: Collection<DotCoord>,
    initialLatticeMode: DotGridLatticeMode = DotGridLatticeMode.STRAIGHT,
    initialSymmetry: Int = 4,
    initialTool: DotEditTool = DotEditTool.ADD
) {
    var rows by mutableIntStateOf(initialRows.coerceIn(MIN_DIM, MAX_DIM))
        private set
    var cols by mutableIntStateOf(initialCols.coerceIn(MIN_DIM, MAX_DIM))
        private set
    var lockSquare by mutableStateOf(initialRows == initialCols)
    var latticeMode by mutableStateOf(initialLatticeMode)
        private set
    var tool by mutableStateOf(initialTool)
    var symmetry by mutableIntStateOf(initialSymmetry.coerceIn(1, 8))
    var activeDots by mutableStateOf(initialDots.toSet())
        private set
    var hoveredCoord by mutableStateOf<DotCoord?>(null)
        internal set

    private val undoStack = mutableStateListOf<DotGridSnapshot>()
    private val redoStack = mutableStateListOf<DotGridSnapshot>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val dotCount: Int get() = activeDots.size

    /**
     * All tappable candidate lattice coordinates for the current [rows] x [cols] dimensions.
     */
    val latticeCandidates: List<DotCoord>
        get() = generateLatticeCandidates(rows, cols, latticeMode)

    val sortedActiveDots: List<DotCoord>
        get() = activeDots.sortedWith(compareBy({ it.y2 }, { it.x2 }))

    val boundingDimensionsLabel: String
        get() {
            if (activeDots.isEmpty()) return "0 × 0"
            val minX = activeDots.minOf { it.x2 }
            val maxX = activeDots.maxOf { it.x2 }
            val minY = activeDots.minOf { it.y2 }
            val maxY = activeDots.maxOf { it.y2 }
            val spanCols = ((maxX - minX) / 2) + 1
            val spanRows = ((maxY - minY) / 2) + 1
            return "$spanCols × $spanRows"
        }

    val derivedFormula: String
        get() {
            if (activeDots.isEmpty()) return "Blank"
            val candidateSet = latticeCandidates.toSet()
            if (latticeMode == DotGridLatticeMode.STRAIGHT && activeDots == candidateSet) {
                return "${rows}×${cols}"
            }
            val rowCounts = activeDots.groupBy { it.y2 }
                .toSortedMap()
                .values
                .map { it.size }
            if (rowCounts.size in 2..9) {
                return rowCounts.joinToString("-")
            }
            return "${activeDots.size} Pulli"
        }

    val inferredFamily: GridFamily
        get() {
            val candidateSet = latticeCandidates.toSet()
            return if (latticeMode == DotGridLatticeMode.STRAIGHT && activeDots == candidateSet && activeDots.isNotEmpty()) {
                GridFamily.SQUARE
            } else {
                GridFamily.CUSTOM
            }
        }

    private fun pushUndoSnapshot() {
        undoStack.add(DotGridSnapshot(rows, cols, latticeMode, activeDots))
        if (undoStack.size > MAX_HISTORY) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
    }

    /**
     * Applies a single or drag-locked edit at [coord], returning the updated dot set and whether
     * the operation turned dots ON (true) or OFF (false), or null if no change occurred.
     */
    fun applyAt(
        coord: DotCoord,
        dragLockedTargetAdd: Boolean? = null,
        recordHistory: Boolean = true
    ): Pair<Boolean, List<DotCoord>>? {
        val candidateSet = latticeCandidates.toSet()
        val partners = computeSymmetricPartners(coord, symmetry, candidateSet)
        if (partners.isEmpty()) return null

        val shouldAdd = when (tool) {
            DotEditTool.ADD -> true
            DotEditTool.REMOVE -> false
            DotEditTool.TOGGLE -> dragLockedTargetAdd ?: (coord !in activeDots)
        }

        val updated = activeDots.toMutableSet()
        var changed = false
        for (p in partners) {
            if (shouldAdd) {
                if (updated.add(p)) changed = true
            } else {
                if (updated.remove(p)) changed = true
            }
        }
        if (!changed) return null

        if (recordHistory) {
            pushUndoSnapshot()
        }
        activeDots = updated
        return shouldAdd to sortedActiveDots
    }

    fun beginDragTransaction() {
        pushUndoSnapshot()
    }

    fun resizeGrid(newRows: Int, newCols: Int, populateAddedRing: Boolean = false) {
        val r = newRows.coerceIn(MIN_DIM, MAX_DIM)
        val c = newCols.coerceIn(MIN_DIM, MAX_DIM)
        if (r == rows && c == cols) return
        pushUndoSnapshot()
        val oldCandidates = latticeCandidates.toSet()
        val wasFull = activeDots.isNotEmpty() && activeDots == oldCandidates
        rows = r
        cols = c
        val newCandidates = generateLatticeCandidates(r, c, latticeMode).toSet()
        activeDots = when {
            wasFull -> newCandidates
            populateAddedRing -> (activeDots.intersect(newCandidates)) + (newCandidates - oldCandidates)
            else -> activeDots.intersect(newCandidates)
        }
    }

    fun selectLatticeMode(mode: DotGridLatticeMode) {
        if (mode == latticeMode) return
        pushUndoSnapshot()
        latticeMode = mode
        val newCandidates = generateLatticeCandidates(rows, cols, mode).toSet()
        activeDots = if (mode == DotGridLatticeMode.STAGGERED) {
            // Keep diamond/staggered silhouette
            newCandidates
        } else {
            val kept = activeDots.intersect(newCandidates)
            if (kept.isEmpty()) newCandidates else kept
        }
    }

    fun fillAll() {
        val all = latticeCandidates.toSet()
        if (activeDots == all) return
        pushUndoSnapshot()
        activeDots = all
    }

    fun fillDiamond() {
        val peak = min(rows, cols).let { if (it % 2 == 0) max(3, it - 1) else it }
        val diamond = PrastaramEngine.generateDiamondDots(peak).toSet()
        val candidates = latticeCandidates.toSet()
        val fitted = diamond.intersect(candidates).ifEmpty {
            // Build centered Manhattan diamond inside current candidate grid
            val halfW = (cols - 1).toFloat()
            val halfH = (rows - 1).toFloat()
            candidates.filter { d ->
                val nx = if (halfW > 0f) abs(d.x2) / halfW else 0f
                val ny = if (halfH > 0f) abs(d.y2) / halfH else 0f
                nx + ny <= 1.05f
            }.toSet()
        }
        if (fitted == activeDots) return
        pushUndoSnapshot()
        activeDots = fitted
    }

    fun invertDots() {
        val all = latticeCandidates.toSet()
        val inverted = all - activeDots
        pushUndoSnapshot()
        activeDots = inverted
    }

    fun clearAll() {
        if (activeDots.isEmpty()) return
        pushUndoSnapshot()
        activeDots = emptySet()
    }

    fun expandOneRing() {
        val nextR = (rows + 2).coerceAtMost(MAX_DIM)
        val nextC = (cols + 2).coerceAtMost(MAX_DIM)
        resizeGrid(nextR, nextC, populateAddedRing = true)
    }

    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        redoStack.add(DotGridSnapshot(rows, cols, latticeMode, activeDots))
        val prev = undoStack.removeAt(undoStack.lastIndex)
        rows = prev.rows
        cols = prev.cols
        latticeMode = prev.latticeMode
        activeDots = prev.activeDots
        return true
    }

    fun redo(): Boolean {
        if (redoStack.isEmpty()) return false
        undoStack.add(DotGridSnapshot(rows, cols, latticeMode, activeDots))
        val next = redoStack.removeAt(redoStack.lastIndex)
        rows = next.rows
        cols = next.cols
        latticeMode = next.latticeMode
        activeDots = next.activeDots
        return true
    }

    fun syncFromDesign(dots: Collection<DotCoord>, suggestedRows: Int, suggestedCols: Int) {
        val incoming = dots.toSet()
        if (incoming == activeDots) return
        val maxAbsX2 = incoming.maxOfOrNull { abs(it.x2) } ?: 0
        val maxAbsY2 = incoming.maxOfOrNull { abs(it.y2) } ?: 0
        val neededCols = max(suggestedCols, maxAbsX2 + 1).coerceIn(MIN_DIM, MAX_DIM)
        val neededRows = max(suggestedRows, maxAbsY2 + 1).coerceIn(MIN_DIM, MAX_DIM)
        rows = neededRows
        cols = neededCols
        // Detect whether incoming dots include staggered half-steps (mixed x2 parity)
        val parities = incoming.map { abs(it.x2) % 2 }.toSet()
        latticeMode = if (parities.size > 1) DotGridLatticeMode.STAGGERED else DotGridLatticeMode.STRAIGHT
        activeDots = incoming
    }

    companion object {
        const val MIN_DIM = 2
        const val MAX_DIM = 15
        private const val MAX_HISTORY = 32

        fun generateLatticeCandidates(
            rows: Int,
            cols: Int,
            mode: DotGridLatticeMode
        ): List<DotCoord> {
            val r = rows.coerceIn(MIN_DIM, MAX_DIM)
            val c = cols.coerceIn(MIN_DIM, MAX_DIM)
            return when (mode) {
                DotGridLatticeMode.STRAIGHT -> PrastaramEngine.generateSquareDots(r, c)
                DotGridLatticeMode.STAGGERED -> {
                    val out = ArrayList<DotCoord>(r * c)
                    val offsetY2 = r - 1
                    for (row in 0 until r) {
                        val y2 = row * 2 - offsetY2
                        val rowCols = if (row % 2 == 1 && c > 2) c - 1 else c
                        val offsetX2 = rowCols - 1
                        for (col in 0 until rowCols) {
                            val x2 = col * 2 - offsetX2
                            out.add(DotCoord(x2, y2))
                        }
                    }
                    out
                }
            }
        }

        fun computeSymmetricPartners(
            dot: DotCoord,
            symmetry: Int,
            allowedCandidates: Set<DotCoord>
        ): List<DotCoord> {
            val raw = PrastaramEngine.getSymmetricDotPartners(dot, symmetry)
            return raw.filter { it in allowedCandidates }.ifEmpty { listOf(dot).filter { it in allowedCandidates } }
        }
    }
}

@Composable
fun rememberDotGridCanvasState(
    initialRows: Int,
    initialCols: Int,
    initialDots: Collection<DotCoord>,
    initialSymmetry: Int = 4
): DotGridCanvasState {
    return remember {
        val maxAbsX2 = initialDots.maxOfOrNull { abs(it.x2) } ?: 0
        val maxAbsY2 = initialDots.maxOfOrNull { abs(it.y2) } ?: 0
        val startRows = max(initialRows, maxAbsY2 + 1).coerceIn(DotGridCanvasState.MIN_DIM, DotGridCanvasState.MAX_DIM)
        val startCols = max(initialCols, maxAbsX2 + 1).coerceIn(DotGridCanvasState.MIN_DIM, DotGridCanvasState.MAX_DIM)
        val parities = initialDots.map { abs(it.x2) % 2 }.toSet()
        val mode = if (parities.size > 1) DotGridLatticeMode.STAGGERED else DotGridLatticeMode.STRAIGHT
        DotGridCanvasState(
            initialRows = startRows,
            initialCols = startCols,
            initialDots = initialDots,
            initialLatticeMode = mode,
            initialSymmetry = initialSymmetry
        )
    }
}

/**
 * Full Material 3 Expressive state-managed interactive Kolam dot-grid designer canvas.
 * Allows users to tap or drag to toggle, add, or remove dots and define Kolam grid dimensions.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InteractiveDotGridDesigner(
    state: DotGridCanvasState,
    hapticsEnabled: Boolean,
    onGridChanged: (dots: List<DotCoord>, rows: Int, cols: Int, formula: String, family: GridFamily) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    fun notifyGridUpdated() {
        onGridChanged(
            state.sortedActiveDots,
            state.rows,
            state.cols,
            state.derivedFormula,
            state.inferredFamily
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_dot_grid_designer")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 1. Header Metrics + Undo/Redo Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OrionPolygonBadge(
                    icon = Icons.Rounded.Grid4x4,
                    polygon = MaterialShapes.Clover4Leaf,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Interactive Pulli Canvas",
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${state.dotCount} dots · Active ${state.boundingDimensionsLabel} · Grid ${state.rows}×${state.cols}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = RobotoMonoFontFamily,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dot_grid_dimensions_readout")
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        if (state.undo()) {
                            KolamHaptics.tick(context, hapticsEnabled)
                            notifyGridUpdated()
                        }
                    },
                    enabled = state.canUndo,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier
                        .size(40.dp)
                        .m3SpringPress(enabled = state.canUndo)
                        .testTag("dot_grid_undo")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo dot grid edit",
                        modifier = Modifier.size(18.dp)
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        if (state.redo()) {
                            KolamHaptics.tick(context, hapticsEnabled)
                            notifyGridUpdated()
                        }
                    },
                    enabled = state.canRedo,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier
                        .size(40.dp)
                        .m3SpringPress(enabled = state.canRedo)
                        .testTag("dot_grid_redo")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo dot grid edit",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. Dimension Controls (Rows, Cols, Square Lock, Lattice Type)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DimensionStepperPill(
                    label = if (state.lockSquare) "Size" else "Rows",
                    value = state.rows,
                    minVal = DotGridCanvasState.MIN_DIM,
                    maxVal = DotGridCanvasState.MAX_DIM,
                    testTagPrefix = "dot_grid_rows",
                    onDecrement = {
                        val next = (state.rows - 1).coerceAtLeast(DotGridCanvasState.MIN_DIM)
                        val nextC = if (state.lockSquare) next else state.cols
                        state.resizeGrid(next, nextC)
                        KolamHaptics.tick(context, hapticsEnabled)
                        notifyGridUpdated()
                    },
                    onIncrement = {
                        val next = (state.rows + 1).coerceAtMost(DotGridCanvasState.MAX_DIM)
                        val nextC = if (state.lockSquare) next else state.cols
                        state.resizeGrid(next, nextC)
                        KolamHaptics.tick(context, hapticsEnabled)
                        notifyGridUpdated()
                    },
                    modifier = Modifier.weight(1f)
                )

                FilledTonalIconToggleButton(
                    checked = state.lockSquare,
                    onCheckedChange = { locked ->
                        state.lockSquare = locked
                        if (locked && state.rows != state.cols) {
                            state.resizeGrid(state.rows, state.rows)
                            notifyGridUpdated()
                        }
                        KolamHaptics.tick(context, hapticsEnabled)
                    },
                    shapes = IconButtonDefaults.toggleableShapes(),
                    modifier = Modifier
                        .size(44.dp)
                        .m3SpringPress()
                        .testTag("dot_grid_lock_square")
                ) {
                    Icon(
                        imageVector = if (state.lockSquare) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (state.lockSquare) "Unlock square ratio" else "Lock square ratio",
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!state.lockSquare) {
                    DimensionStepperPill(
                        label = "Cols",
                        value = state.cols,
                        minVal = DotGridCanvasState.MIN_DIM,
                        maxVal = DotGridCanvasState.MAX_DIM,
                        testTagPrefix = "dot_grid_cols",
                        onDecrement = {
                            val next = (state.cols - 1).coerceAtLeast(DotGridCanvasState.MIN_DIM)
                            state.resizeGrid(state.rows, next)
                            KolamHaptics.tick(context, hapticsEnabled)
                            notifyGridUpdated()
                        },
                        onIncrement = {
                            val next = (state.cols + 1).coerceAtMost(DotGridCanvasState.MAX_DIM)
                            state.resizeGrid(state.rows, next)
                            KolamHaptics.tick(context, hapticsEnabled)
                            notifyGridUpdated()
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // Lattice type switcher fills the right half cleanly when square-locked
                    val modes = DotGridLatticeMode.entries
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        modes.forEachIndexed { idx, mode ->
                            val selected = state.latticeMode == mode
                            val segShape = rememberAnimatedSegmentedHorizontalShape(idx, modes.size, selected)
                            Surface(
                                color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                                contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                shape = segShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .m3SpringPress()
                                    .clip(segShape)
                                    .clickable {
                                        state.selectLatticeMode(mode)
                                        KolamHaptics.tick(context, hapticsEnabled)
                                        notifyGridUpdated()
                                    }
                                    .testTag("dot_grid_lattice_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = mode.label,
                                        style = if (selected) {
                                            MaterialTheme.typography.labelSmallEmphasized
                                        } else {
                                            MaterialTheme.typography.labelSmall
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Tool Selector (Toggle / Add / Remove) + Symmetry (1× / 4× / 8×)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val isRemoveMode = state.tool == DotEditTool.REMOVE
                ToggleButton(
                    checked = isRemoveMode,
                    onCheckedChange = { removeChecked ->
                        state.tool = if (removeChecked) DotEditTool.REMOVE else DotEditTool.ADD
                        KolamHaptics.tick(context, hapticsEnabled)
                    },
                    shapes = ToggleButtonDefaults.shapesFor(40.dp),
                    colors = ToggleButtonDefaults.toggleButtonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        checkedContainerColor = scheme.errorContainer,
                        checkedContentColor = scheme.onErrorContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(40.dp)
                        .m3SpringPress()
                        .testTag("dot_grid_tool_add_remove")
                ) {
                    Icon(
                        imageVector = if (isRemoveMode) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.AddCircleOutline,
                        contentDescription = if (isRemoveMode) "Remove dots mode" else "Add dots mode",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRemoveMode) "Remove Dots" else "Add Dots",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch Add or Remove",
                        modifier = Modifier.size(15.dp)
                    )
                }

                val symOptions = listOf(1, 4, 8)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    symOptions.forEachIndexed { idx, sym ->
                        val selected = state.symmetry == sym
                        val segShape = rememberAnimatedSegmentedHorizontalShape(idx, symOptions.size, selected)
                        Surface(
                            color = if (selected) scheme.tertiaryContainer else scheme.surfaceContainerHigh,
                            contentColor = if (selected) scheme.onTertiaryContainer else scheme.onSurfaceVariant,
                            shape = segShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .m3SpringPress()
                                .clip(segShape)
                                .clickable {
                                    state.symmetry = sym
                                    KolamHaptics.tick(context, hapticsEnabled)
                                }
                                .testTag("dot_grid_sym_${sym}x")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${sym}×",
                                    style = if (selected) {
                                        MaterialTheme.typography.labelSmallEmphasized
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    fontFamily = RobotoMonoFontFamily,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // 4. Interactive Tap & Drag-to-Paint Pulli Canvas Surface
            InteractivePulliLatticeStage(
                state = state,
                hapticsEnabled = hapticsEnabled,
                onDotsCommitted = { notifyGridUpdated() },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
            )

            // 5. Quick Sculpting Actions Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                QuickGridActionButton(
                    icon = Icons.Rounded.SelectAll,
                    label = "Fill",
                    testTag = "dot_grid_fill",
                    onClick = {
                        state.fillAll()
                        KolamHaptics.click(context, hapticsEnabled)
                        notifyGridUpdated()
                    }
                )
                QuickGridActionButton(
                    icon = Icons.Rounded.Diamond,
                    label = "Diamond",
                    testTag = "dot_grid_diamond",
                    onClick = {
                        state.fillDiamond()
                        KolamHaptics.click(context, hapticsEnabled)
                        notifyGridUpdated()
                    }
                )
                QuickGridActionButton(
                    icon = Icons.Rounded.FlipCameraAndroid,
                    label = "Invert",
                    testTag = "dot_grid_invert",
                    onClick = {
                        state.invertDots()
                        KolamHaptics.click(context, hapticsEnabled)
                        notifyGridUpdated()
                    }
                )
                QuickGridActionButton(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "+Ring",
                    testTag = "dot_grid_expand_ring",
                    onClick = {
                        state.expandOneRing()
                        KolamHaptics.click(context, hapticsEnabled)
                        notifyGridUpdated()
                    }
                )
                QuickGridActionButton(
                    icon = Icons.Rounded.DeleteSweep,
                    label = "Clear",
                    testTag = "dot_grid_clear",
                    onClick = {
                        state.clearAll()
                        KolamHaptics.click(context, hapticsEnabled)
                        notifyGridUpdated()
                    }
                )
            }
        }
    }
}

@Composable
private fun InteractivePulliLatticeStage(
    state: DotGridCanvasState,
    hapticsEnabled: Boolean,
    onDotsCommitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current

    val latestState by rememberUpdatedState(state)
    val latestOnCommitted by rememberUpdatedState(onDotsCommitted)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)

    val candidates = state.latticeCandidates
    val activeDots = state.activeDots
    val hovered = state.hoveredCoord
    val symmetry = state.symmetry

    Surface(
        color = scheme.surfaceContainerLowest,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .testTag("interactive_dot_grid_canvas")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val st = latestState
                            val cands = st.latticeCandidates
                            if (cands.isEmpty()) return@awaitEachGesture

                            val minX2 = cands.minOf { it.x2 }.toFloat()
                            val maxX2 = cands.maxOf { it.x2 }.toFloat()
                            val minY2 = cands.minOf { it.y2 }.toFloat()
                            val maxY2 = cands.maxOf { it.y2 }.toFloat()
                            val spanX = (maxX2 - minX2).coerceAtLeast(2f)
                            val spanY = (maxY2 - minY2).coerceAtLeast(2f)
                            val pad = min(size.width, size.height) * 0.11f
                            val availW = (size.width - pad * 2f).coerceAtLeast(1f)
                            val availH = (size.height - pad * 2f).coerceAtLeast(1f)
                            val unitScale = min(availW / spanX, availH / spanY)
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            val midX2 = (minX2 + maxX2) * 0.5f
                            val midY2 = (minY2 + maxY2) * 0.5f
                            val hitRadius = (unitScale * 0.96f).coerceIn(18f, 64f)

                            fun findNearest(pos: Offset): DotCoord? {
                                var best: DotCoord? = null
                                var bestDist = hitRadius
                                for (dot in cands) {
                                    val sx = cx + (dot.x2 - midX2) * unitScale
                                    val sy = cy + (dot.y2 - midY2) * unitScale
                                    val d = hypot(pos.x - sx, pos.y - sy)
                                    if (d < bestDist) {
                                        bestDist = d
                                        best = dot
                                    }
                                }
                                return best
                            }

                            var dragLockedAdd: Boolean? = null
                            var transactionStarted = false
                            val visitedInGesture = HashSet<DotCoord>()

                            fun handleHit(hit: DotCoord?) {
                                st.hoveredCoord = hit
                                if (hit == null || hit in visitedInGesture) return
                                visitedInGesture.add(hit)
                                if (dragLockedAdd == null) {
                                    dragLockedAdd = when (st.tool) {
                                        DotEditTool.ADD -> true
                                        DotEditTool.REMOVE -> false
                                        DotEditTool.TOGGLE -> hit !in st.activeDots
                                    }
                                }
                                if (!transactionStarted) {
                                    st.beginDragTransaction()
                                    transactionStarted = true
                                }
                                val res = st.applyAt(
                                    coord = hit,
                                    dragLockedTargetAdd = dragLockedAdd,
                                    recordHistory = false
                                )
                                if (res != null) {
                                    KolamHaptics.tick(context, latestHaptics)
                                    latestOnCommitted()
                                }
                            }

                            handleHit(findNearest(down.position))
                            down.consume()

                            while (true) {
                                val event = awaitPointerEvent()
                                val activeChange = event.changes.firstOrNull { it.pressed }
                                if (activeChange == null) {
                                    st.hoveredCoord = null
                                    break
                                }
                                if (activeChange.positionChanged()) {
                                    handleHit(findNearest(activeChange.position))
                                    activeChange.consume()
                                }
                            }
                        }
                    }
            ) {
                if (candidates.isEmpty()) return@Canvas

                val minX2 = candidates.minOf { it.x2 }.toFloat()
                val maxX2 = candidates.maxOf { it.x2 }.toFloat()
                val minY2 = candidates.minOf { it.y2 }.toFloat()
                val maxY2 = candidates.maxOf { it.y2 }.toFloat()
                val spanX = (maxX2 - minX2).coerceAtLeast(2f)
                val spanY = (maxY2 - minY2).coerceAtLeast(2f)
                val pad = min(size.width, size.height) * 0.11f
                val availW = (size.width - pad * 2f).coerceAtLeast(1f)
                val availH = (size.height - pad * 2f).coerceAtLeast(1f)
                val unitScale = min(availW / spanX, availH / spanY)
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val midX2 = (minX2 + maxX2) * 0.5f
                val midY2 = (minY2 + maxY2) * 0.5f

                fun toScreen(dot: DotCoord): Offset = Offset(
                    x = cx + (dot.x2 - midX2) * unitScale,
                    y = cy + (dot.y2 - midY2) * unitScale
                )

                val gridW = spanX * unitScale
                val gridH = spanY * unitScale
                val left = cx - gridW * 0.5f
                val right = cx + gridW * 0.5f
                val top = cy - gridH * 0.5f
                val bottom = cy + gridH * 0.5f

                // Subtle lattice row/column guide lines
                val guideColor = scheme.outlineVariant.copy(alpha = 0.28f)
                val distinctYs = candidates.map { it.y2 }.distinct().sorted()
                val distinctXs = candidates.map { it.x2 }.distinct().sorted()
                for (y2 in distinctYs) {
                    val sy = cy + (y2 - midY2) * unitScale
                    drawLine(guideColor, Offset(left, sy), Offset(right, sy), strokeWidth = 1.dp.toPx())
                }
                if (state.latticeMode == DotGridLatticeMode.STRAIGHT) {
                    for (x2 in distinctXs) {
                        val sx = cx + (x2 - midX2) * unitScale
                        drawLine(guideColor, Offset(sx, top), Offset(sx, bottom), strokeWidth = 1.dp.toPx())
                    }
                }

                // Symmetry axes overlay for 4x and 8x mirror modes
                if (symmetry >= 4) {
                    val axisColor = scheme.tertiary.copy(alpha = 0.42f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    drawLine(
                        color = axisColor,
                        start = Offset(cx, top - pad * 0.35f),
                        end = Offset(cx, bottom + pad * 0.35f),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dash
                    )
                    drawLine(
                        color = axisColor,
                        start = Offset(left - pad * 0.35f, cy),
                        end = Offset(right + pad * 0.35f, cy),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = dash
                    )
                    if (symmetry >= 8) {
                        val diagSpan = min(gridW, gridH) * 0.52f
                        drawLine(
                            color = axisColor.copy(alpha = 0.34f),
                            start = Offset(cx - diagSpan, cy - diagSpan),
                            end = Offset(cx + diagSpan, cy + diagSpan),
                            strokeWidth = 1.1.dp.toPx(),
                            pathEffect = dash
                        )
                        drawLine(
                            color = axisColor.copy(alpha = 0.34f),
                            start = Offset(cx - diagSpan, cy + diagSpan),
                            end = Offset(cx + diagSpan, cy - diagSpan),
                            strokeWidth = 1.1.dp.toPx(),
                            pathEffect = dash
                        )
                    }
                }

                // Active bounding box highlight showing effective Kolam footprint
                if (activeDots.size >= 2) {
                    val aMinX = activeDots.minOf { it.x2 }
                    val aMaxX = activeDots.maxOf { it.x2 }
                    val aMinY = activeDots.minOf { it.y2 }
                    val aMaxY = activeDots.maxOf { it.y2 }
                    val boxPad = (unitScale * 0.55f).coerceIn(6f, 22f)
                    val bx1 = cx + (aMinX - midX2) * unitScale - boxPad
                    val bx2 = cx + (aMaxX - midX2) * unitScale + boxPad
                    val by1 = cy + (aMinY - midY2) * unitScale - boxPad
                    val by2 = cy + (aMaxY - midY2) * unitScale + boxPad
                    drawRoundRect(
                        color = scheme.primary.copy(alpha = 0.08f),
                        topLeft = Offset(bx1, by1),
                        size = androidx.compose.ui.geometry.Size(bx2 - bx1, by2 - by1),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
                    )
                    drawRoundRect(
                        color = scheme.primary.copy(alpha = 0.32f),
                        topLeft = Offset(bx1, by1),
                        size = androidx.compose.ui.geometry.Size(bx2 - bx1, by2 - by1),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }

                // Hovered dot + symmetric partner preview rings
                val previewPartners = hovered?.let {
                    DotGridCanvasState.computeSymmetricPartners(it, symmetry, candidates.toSet())
                }.orEmpty().toSet()

                val baseDotRadius = (unitScale * 0.44f).coerceIn(4.5f, 13.5f)
                val emptyDotRadius = (baseDotRadius * 0.68f).coerceAtLeast(3.5f)

                for (dot in candidates) {
                    val center = toScreen(dot)
                    val isActive = dot in activeDots
                    val isHoveredPartner = dot in previewPartners

                    if (isHoveredPartner) {
                        drawCircle(
                            color = scheme.tertiary.copy(alpha = 0.24f),
                            radius = baseDotRadius * 1.7f,
                            center = center
                        )
                        drawCircle(
                            color = scheme.tertiary,
                            radius = baseDotRadius * 1.35f,
                            center = center,
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    if (isActive) {
                        // Outer soft halo
                        drawCircle(
                            color = scheme.primary.copy(alpha = 0.20f),
                            radius = baseDotRadius * 1.45f,
                            center = center
                        )
                        // Crisp filled Pulli dot
                        drawCircle(
                            color = scheme.primary,
                            radius = baseDotRadius,
                            center = center
                        )
                        // Center specular highlight
                        drawCircle(
                            color = scheme.onPrimary.copy(alpha = 0.55f),
                            radius = baseDotRadius * 0.30f,
                            center = center - Offset(baseDotRadius * 0.22f, baseDotRadius * 0.22f)
                        )
                    } else {
                        // Subtle tappable empty intersection ring
                        drawCircle(
                            color = scheme.surfaceContainerHigh,
                            radius = emptyDotRadius,
                            center = center
                        )
                        drawCircle(
                            color = scheme.outlineVariant.copy(alpha = 0.85f),
                            radius = emptyDotRadius,
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }

            // Corner hint chip
            Surface(
                color = scheme.surfaceContainerHigh.copy(alpha = 0.90f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = if (state.tool == DotEditTool.REMOVE) {
                        "Tap or drag to remove Pulli dots"
                    } else {
                        "Tap or drag to add Pulli dots"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DimensionStepperPill(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    testTagPrefix: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = value > minVal,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHighest,
                    contentColor = scheme.onSurface
                ),
                modifier = Modifier
                    .size(36.dp)
                    .m3SpringPress(enabled = value > minVal)
                    .testTag("${testTagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label",
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    fontFamily = RobotoMonoFontFamily,
                    color = scheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }

            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = value < maxVal,
                shapes = IconButtonDefaults.shapes(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHighest,
                    contentColor = scheme.onSurface
                ),
                modifier = Modifier
                    .size(36.dp)
                    .m3SpringPress(enabled = value < maxVal)
                    .testTag("${testTagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $label",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickGridActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier
            .height(38.dp)
            .m3SpringPress()
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            maxLines = 1
        )
    }
}
