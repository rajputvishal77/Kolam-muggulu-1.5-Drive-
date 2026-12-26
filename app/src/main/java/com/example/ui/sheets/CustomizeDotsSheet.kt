package com.example.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import com.example.engine.DotCoord
import com.example.engine.DotShape
import com.example.engine.GridFamily
import com.example.engine.SymmetryClass
import com.example.ui.AppDestination
import com.example.ui.DotEditTool
import com.example.ui.KolamViewModel
import com.example.ui.components.InteractiveDotGridDesigner
import com.example.ui.components.rememberDotGridCanvasState
import com.example.ui.theme.DrawingPaletteMode
import com.example.ui.theme.M3Motion
import com.example.ui.theme.MorphBlobEmptyState
import com.example.ui.theme.NewDrawingSwatches
import com.example.ui.theme.OrionPolygonBadge
import com.example.ui.theme.OrionThumbnailContainer
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.m3SpringBounds
import com.example.ui.theme.m3SpringPress
import com.example.ui.theme.rememberAnimatedSegmentedHorizontalShape
import com.example.ui.theme.segmentedVerticalShape
import java.math.BigInteger
import kotlin.math.max
import kotlin.math.roundToInt

private enum class PulliSheetTab(val label: String, val icon: ImageVector) {
    GRID("Grid", Icons.Rounded.Grid4x4),
    SAVED("Saved Dots", Icons.Rounded.Bookmarks),
    STYLE("Dot Style", Icons.Rounded.Tune)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomizeDotsSheet(
    viewModel: KolamViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val design by viewModel.activeDesign.collectAsStateWithLifecycle()
    val geometry by viewModel.geometry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedDotPresets by viewModel.dotPresets.collectAsStateWithLifecycle()
    val scheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    var activeTab by remember { mutableStateOf(PulliSheetTab.GRID) }
    var selectedFamily by remember(design.family) { mutableStateOf(design.family) }
    var squareLockEqual by remember { mutableStateOf(design.squareRows == design.squareCols) }
    var rowFormulaInput by remember(design.rowSequenceText) { mutableStateOf(design.rowSequenceText) }
    var pingalaInput by remember(geometry.pingalaIndex) { mutableStateOf(geometry.pingalaIndex.toString()) }
    var searchSymmetry by remember { mutableStateOf(SymmetryClass.D4) }
    var searchTargetLoops by remember { mutableIntStateOf(1) }
    var solverExpanded by remember { mutableStateOf(false) }
    var savedDotNameInput by remember(design.formula) { mutableStateOf("") }

    val dotGridState = rememberDotGridCanvasState(
        initialRows = design.squareRows,
        initialCols = design.squareCols,
        initialDots = design.dots
    )
    LaunchedEffect(design.dots, design.squareRows, design.squareCols) {
        dotGridState.syncFromDesign(design.dots, design.squareRows, design.squareCols)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 640.dp,
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface,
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
                    icon = Icons.Rounded.Grain,
                    polygon = MaterialShapes.Cookie6Sided,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pulli Dots",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${design.dots.size} Dots · ${geometry.loopCount} Loop${if (geometry.loopCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = RobotoMonoFontFamily,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = scheme.secondaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        text = design.formula,
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        fontFamily = RobotoMonoFontFamily,
                        color = scheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Expressive segmented horizontal tab switcher (20.dp outer / 4.dp inner / 2.dp gap)
            val tabs = PulliSheetTab.entries
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = activeTab == tab
                    val segShape = rememberAnimatedSegmentedHorizontalShape(idx, tabs.size, selected)
                    Surface(
                        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        shape = segShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .m3SpringPress()
                            .clip(segShape)
                            .clickable { activeTab = tab }
                            .testTag("pulli_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tab.label,
                                style = if (selected) {
                                    MaterialTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { M3Motion.expressiveScreenTransform(motionScheme) },
                label = "pulli_sheet_tab_content"
            ) { tab ->
                when (tab) {
                    PulliSheetTab.GRID -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Interactive State-Managed Pulli Dot Grid Canvas
                            InteractiveDotGridDesigner(
                                state = dotGridState,
                                hapticsEnabled = settings.hapticFeedbackEnabled,
                                onGridChanged = { dots, rows, cols, formula, family ->
                                    viewModel.applyInteractiveDotGrid(
                                        dots = dots,
                                        rows = rows,
                                        cols = cols,
                                        formula = formula,
                                        family = family
                                    )
                                }
                            )

                            Card(
                                colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .m3SpringBounds()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    val families = GridFamily.entries
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        families.forEachIndexed { idx, family ->
                                            val selected = selectedFamily == family
                                            val segShape = rememberAnimatedSegmentedHorizontalShape(idx, families.size, selected)
                                            Surface(
                                                color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                                                contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                                shape = segShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .m3SpringPress()
                                                    .clip(segShape)
                                                    .clickable { selectedFamily = family }
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                                    Text(
                                                        text = family.label,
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

                                    when (selectedFamily) {
                                        GridFamily.SQUARE -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Grid ${design.squareRows} × ${design.squareCols}",
                                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                                    color = scheme.onSurface
                                                )
                                                SheetChip(
                                                    label = if (squareLockEqual) "m = n" else "m × n",
                                                    active = squareLockEqual,
                                                    icon = if (squareLockEqual) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                    onClick = { squareLockEqual = !squareLockEqual }
                                                )
                                            }
                                            CompactSliderRow(
                                                label = "Rows",
                                                valueText = "${design.squareRows}",
                                                value = design.squareRows.toFloat(),
                                                range = 2f..25f
                                            ) { v ->
                                                val r = v.roundToInt().coerceIn(2, 25)
                                                val c = if (squareLockEqual) r else design.squareCols
                                                viewModel.applySquareGrid(r, c)
                                            }
                                            if (!squareLockEqual) {
                                                CompactSliderRow(
                                                    label = "Cols",
                                                    valueText = "${design.squareCols}",
                                                    value = design.squareCols.toFloat(),
                                                    range = 2f..25f
                                                ) { v ->
                                                    val c = v.roundToInt().coerceIn(2, 25)
                                                    viewModel.applySquareGrid(design.squareRows, c)
                                                }
                                            }
                                        }

                                        GridFamily.DIAMOND -> {
                                            val peak = design.diamondPeak.coerceIn(3, 19)
                                            Text(
                                                text = "Diamond 1-$peak-1",
                                                style = MaterialTheme.typography.titleSmallEmphasized,
                                                color = scheme.onSurface
                                            )
                                            CompactSliderRow(
                                                label = "Peak",
                                                valueText = "$peak",
                                                value = peak.toFloat(),
                                                range = 3f..19f
                                            ) { v ->
                                                val raw = v.roundToInt().coerceIn(3, 19)
                                                val oddPeak = if (raw % 2 == 0) (raw + 1).coerceAtMost(19) else raw
                                                viewModel.applyDiamondGrid(oddPeak)
                                            }
                                        }

                                        GridFamily.ROW_SEQUENCE -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = rowFormulaInput,
                                                    onValueChange = { rowFormulaInput = it },
                                                    label = { Text("Formula (e.g. 1-3-5-3-1)") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    onClick = { viewModel.applyRowSequenceGrid(rowFormulaInput) },
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier
                                                        .height(52.dp)
                                                        .m3SpringPress()
                                                ) {
                                                    Text("Set", style = MaterialTheme.typography.labelLargeEmphasized)
                                                }
                                            }
                                        }

                                        GridFamily.CUSTOM -> {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedButton(
                                                    onClick = { viewModel.applyCustomSeed("Blank") },
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .m3SpringPress()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteSweep,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Clear")
                                                }
                                                Button(
                                                    onClick = {
                                                        viewModel.setDotEditTool(DotEditTool.TOGGLE)
                                                        viewModel.setOnCanvasEditMode(true)
                                                        viewModel.selectTab(AppDestination.DRAW)
                                                        onDismiss()
                                                    },
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .m3SpringPress()
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.TouchApp,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "Place Dots on Canvas",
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

                            // Quick Weave Actions
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                (1..4).forEach { strokeTarget ->
                                    SheetChip(
                                        label = "$strokeTarget-Stroke",
                                        active = geometry.loopCount == strokeTarget && design.dots.size >= 4,
                                        onClick = { viewModel.applyStrokeSikku(strokeTarget, searchSymmetry) }
                                    )
                                }
                                SheetChip(
                                    label = "#1 Open",
                                    active = false,
                                    onClick = { viewModel.applyAllOpenPureWeave() }
                                )
                                SheetChip(
                                    label = "Random",
                                    active = false,
                                    onClick = { viewModel.applyRandomGates(searchSymmetry) }
                                )
                            }

                            // Previous Generated Sikku History (1-stroke, 2-stroke, 3-stroke, 4-stroke+)
                            val sikkuHistory by viewModel.sikkuHistory.collectAsStateWithLifecycle()
                            AnimatedVisibility(
                                visible = sikkuHistory.isNotEmpty(),
                                enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                                exit = M3Motion.panelExit(motionScheme, Alignment.Top)
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("customize_sikku_history_card")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                                                    imageVector = Icons.Rounded.History,
                                                    contentDescription = null,
                                                    tint = scheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Previous Generated Sikku (${sikkuHistory.size})",
                                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                                    color = scheme.onSurface
                                                )
                                            }
                                            TextButton(
                                                onClick = { viewModel.clearSikkuHistory() },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                modifier = Modifier.testTag("customize_sikku_history_clear")
                                            ) {
                                                Text("Clear", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                        ) {
                                            sikkuHistory.forEach { item ->
                                                val isCurrent = design.dots == item.dots && design.openGates == item.openGates
                                                val label = if (item.formula == design.formula) {
                                                    "${item.loops}-stroke Sikku (${item.symmetry.label})"
                                                } else {
                                                    "${item.loops}-stroke Sikku · ${item.formula}"
                                                }
                                                SheetChip(
                                                    label = label,
                                                    active = isCurrent,
                                                    onClick = { viewModel.restoreGeneratedSikku(item) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Collapsible Pattern Solver
                            Card(
                                colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .m3SpringBounds()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { solverExpanded = !solverExpanded }
                                    ) {
                                        Column {
                                            Text(
                                                text = "Pattern Solver & Index",
                                                style = MaterialTheme.typography.titleSmallEmphasized,
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "2^${geometry.gateSites.size} weaves · ${if (geometry.symmetrySupport.isEmpty()) "Asymmetric" else geometry.symmetrySupport.joinToString(" · ") { it.label }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = if (solverExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = "Toggle Pattern Solver",
                                            tint = scheme.onSurfaceVariant
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = solverExpanded,
                                        enter = M3Motion.panelEnter(motionScheme, Alignment.Top),
                                        exit = M3Motion.panelExit(motionScheme, Alignment.Top)
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(top = 10.dp)
                                        ) {
                                            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.5f))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.horizontalScroll(rememberScrollState())
                                            ) {
                                                listOf(1, 2, 3, 4, 5, 6).forEach { count ->
                                                    SheetChip(
                                                        label = "$count Loop${if (count == 1) "" else "s"}",
                                                        active = searchTargetLoops == count,
                                                        onClick = { searchTargetLoops = count }
                                                    )
                                                }
                                                SymmetryClass.entries.forEach { sym ->
                                                    SheetChip(
                                                        label = sym.label,
                                                        active = searchSymmetry == sym,
                                                        onClick = { searchSymmetry = sym }
                                                    )
                                                }
                                                Button(
                                                    onClick = { viewModel.applyConstrainedSearch(searchTargetLoops, searchSymmetry) },
                                                    shapes = ButtonDefaults.shapes(),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .height(36.dp)
                                                        .m3SpringPress()
                                                ) {
                                                    Text("Solve", style = MaterialTheme.typography.labelMediumEmphasized)
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = pingalaInput,
                                                    onValueChange = { pingalaInput = it.filter { ch -> ch.isDigit() } },
                                                    label = { Text("Pattern Index #") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(
                                                    onClick = {
                                                        val bi = pingalaInput.toBigIntegerOrNull() ?: BigInteger.ONE
                                                        viewModel.applyPingalaIndex(bi)
                                                    },
                                                    shapes = ButtonDefaults.shapes(),
                                                    modifier = Modifier
                                                        .height(52.dp)
                                                        .m3SpringPress()
                                                ) {
                                                    Text("Apply", style = MaterialTheme.typography.labelLargeEmphasized)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PulliSheetTab.SAVED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Save current Pulli dot grid card
                            Card(
                                colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    Text(
                                        text = "Save Current Pulli Grid",
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = "Active: ${design.formula} · ${design.dots.size} Pulli dots",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = savedDotNameInput,
                                        onValueChange = { savedDotNameInput = it },
                                        label = { Text("Name (e.g. Temple 7-5-3-5-7)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("saved_dot_name_input")
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.saveCurrentDotsAsPreset(savedDotNameInput)
                                            savedDotNameInput = ""
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .m3SpringPress()
                                            .testTag("save_current_dots_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Save Current Dot Grid",
                                            style = MaterialTheme.typography.labelLargeEmphasized
                                        )
                                    }
                                }
                            }

                            if (savedDotPresets.isEmpty()) {
                                MorphBlobEmptyState(
                                    icon = Icons.Rounded.Bookmarks,
                                    title = "No Saved Dot Grids",
                                    subtitle = "Save any Pulli lattice above to reuse it across Kolam designs.",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = "Saved Dot Grids (${savedDotPresets.size})",
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    savedDotPresets.forEachIndexed { idx, preset ->
                                        val isCurrent = preset.dots.size == design.dots.size &&
                                            preset.formula.equals(design.formula, ignoreCase = true)
                                        val itemShape = segmentedVerticalShape(idx, savedDotPresets.size, isCurrent)
                                        Surface(
                                            color = if (isCurrent) scheme.secondaryContainer else scheme.surfaceContainer,
                                            shape = itemShape,
                                            border = if (isCurrent) BorderStroke(1.5.dp, scheme.primary) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(itemShape)
                                                .clickable { viewModel.applyDotPreset(preset) }
                                                .testTag("saved_dot_item_${preset.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                OrionThumbnailContainer(
                                                    size = 48.dp,
                                                    containerColor = scheme.surfaceContainerHigh
                                                ) {
                                                    MiniDotLatticePreview(
                                                        dots = preset.dots,
                                                        dotColor = scheme.primary,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(6.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = preset.name,
                                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                                        color = if (isCurrent) scheme.onSecondaryContainer else scheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${preset.formula} · ${preset.dots.size} dots",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = RobotoMonoFontFamily,
                                                        color = if (isCurrent) {
                                                            scheme.onSecondaryContainer.copy(alpha = 0.85f)
                                                        } else {
                                                            scheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = { viewModel.applyDotPreset(preset) },
                                                    shapes = ButtonDefaults.shapes(),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .height(38.dp)
                                                        .m3SpringPress()
                                                        .testTag("saved_dot_apply_${preset.id}")
                                                ) {
                                                    Text(
                                                        text = "Use",
                                                        style = MaterialTheme.typography.labelMediumEmphasized
                                                    )
                                                }
                                                FilledTonalIconButton(
                                                    onClick = { viewModel.deleteDotPreset(preset) },
                                                    shapes = IconButtonDefaults.shapes(),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = scheme.errorContainer.copy(alpha = 0.65f),
                                                        contentColor = scheme.onErrorContainer
                                                    ),
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .m3SpringPress()
                                                        .testTag("saved_dot_delete_${preset.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete ${preset.name}",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PulliSheetTab.STYLE -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = "Show Pulli Dots",
                                            style = MaterialTheme.typography.titleSmallEmphasized,
                                            color = scheme.onSurface
                                        )
                                        Text(
                                            text = "Display anchor dots on canvas & previews",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = settings.showDots,
                                        onCheckedChange = { v -> viewModel.updateSettings { it.copy(showDots = v) } }
                                    )
                                }

                                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.45f))

                                CompactSliderRow(
                                    label = "Loop R",
                                    valueText = "${String.format("%.2f", design.loopRadius)}u",
                                    value = design.loopRadius,
                                    range = 0.22f..0.52f
                                ) { v ->
                                    viewModel.setLoopRadius(v)
                                }
                                CompactSliderRow("Spacing", "${settings.dotSpacingPx.roundToInt()}px", settings.dotSpacingPx, 24f..72f) { v ->
                                    viewModel.updateSettings { it.copy(dotSpacingPx = v) }
                                }
                                CompactSliderRow("Dot Size", "${"%.1f".format(settings.dotSizePx)}px", settings.dotSizePx, 1.5f..6f) { v ->
                                    viewModel.updateSettings { it.copy(dotSizePx = v) }
                                }
                                CompactSliderRow("Grid Alpha", "${(settings.gridOpacity * 100).roundToInt()}%", settings.gridOpacity, 0f..1f) { v ->
                                    viewModel.updateSettings { it.copy(gridOpacity = v) }
                                }

                                val dotShapes = DotShape.entries
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    dotShapes.forEachIndexed { idx, shape ->
                                        val selected = settings.dotShape == shape
                                        val segShape = rememberAnimatedSegmentedHorizontalShape(idx, dotShapes.size, selected)
                                        Surface(
                                            color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh,
                                            contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                            shape = segShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .m3SpringPress()
                                                .clip(segShape)
                                                .clickable { viewModel.setDotShape(shape) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = shape.label,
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

                                if (settings.drawingPaletteMode == DrawingPaletteMode.OPPOSITE_TO_THEME) {
                                    Text(
                                        text = "Dot color automatically adapts to Opposite to Theme contrast.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        Text(
                                            text = "Color",
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            color = scheme.onSurfaceVariant
                                        )
                                        NewDrawingSwatches.forEach { swatch ->
                                            val selected = settings.dotColorHex.equals(swatch.hex, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .m3SpringPress()
                                                    .clip(CircleShape)
                                                    .background(swatch.color)
                                                    .border(
                                                        width = if (selected) 2.5.dp else 1.dp,
                                                        color = if (selected) scheme.primary else scheme.outlineVariant,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { viewModel.updateSettings { it.copy(dotColorHex = swatch.hex) } }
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
    }
}

@Composable
private fun MiniDotLatticePreview(
    dots: List<DotCoord>,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (dots.isEmpty()) return@Canvas
        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (d in dots) {
            if (d.worldX < minX) minX = d.worldX
            if (d.worldX > maxX) maxX = d.worldX
            if (d.worldY < minY) minY = d.worldY
            if (d.worldY > maxY) maxY = d.worldY
        }
        val span = max(maxX - minX, maxY - minY).coerceAtLeast(1f)
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val scale = minOf(size.width, size.height) * 0.82f / span
        val radius = (minOf(size.width, size.height) / (max(dots.size.toFloat(), 9f).coerceAtMost(25f) * 0.85f))
            .coerceIn(1.6.dp.toPx(), 3.2.dp.toPx())
        for (d in dots) {
            val px = size.width * 0.5f + (d.worldX - cx) * scale
            val py = size.height * 0.5f + (d.worldY - cy) * scale
            drawCircle(color = dotColor, radius = radius, center = Offset(px, py))
        }
    }
}

@Composable
private fun SheetChip(
    label: String,
    active: Boolean,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        leadingIcon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = scheme.primaryContainer,
            selectedLabelColor = scheme.onPrimaryContainer,
            selectedLeadingIconColor = scheme.onPrimaryContainer
        ),
        modifier = Modifier.m3SpringPress()
    )
}

@Composable
private fun CompactSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .weight(1f)
                .height(30.dp)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = RobotoMonoFontFamily,
            color = scheme.onSurface,
            modifier = Modifier.width(46.dp)
        )
    }
}
