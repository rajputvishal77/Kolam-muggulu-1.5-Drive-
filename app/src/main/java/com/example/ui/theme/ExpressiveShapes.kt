package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon

/**
 * Orion Material 3 Expressive polygon badge using normalized MaterialShapes converted via .toShape().
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionPolygonBadge(
    icon: ImageVector,
    polygon: RoundedPolygon = MaterialShapes.Cookie6Sided,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = polygon.toShape(),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Squircle thumbnail container (size * 0.24f radius at rest) that morphs smoothly
 * via MaterialTheme.motionScheme.fastSpatialSpec() into a 50% circle with size * 0.2f inset when busy.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrionThumbnailContainer(
    size: Dp,
    isBusy: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val cornerRadius by animateDpAsState(
        targetValue = if (isBusy) size * 0.5f else size * 0.24f,
        animationSpec = spatialSpec,
        label = "thumbnail_corner_morph"
    )
    val contentInset by animateDpAsState(
        targetValue = if (isBusy) size * 0.2f else 0.dp,
        animationSpec = spatialSpec,
        label = "thumbnail_inset_morph"
    )
    val safeCorner = cornerRadius.coerceAtLeast(0.dp)
    val safeInset = contentInset.coerceAtLeast(0.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .padding(safeInset)
            .clip(RoundedCornerShape(safeCorner))
            .background(containerColor)
    ) {
        content()
    }
}

/**
 * Continuously gently rotating 96.dp MaterialShapes.Cookie9Sided MorphBlob empty state
 * driven by MaterialTheme.motionScheme.slowSpatialSpec().
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MorphBlobEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    polygon: RoundedPolygon = MaterialShapes.Cookie9Sided,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val smooth = LocalSmoothMotionEnabled.current
    val slowSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(smooth) {
        if (!smooth) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        var target = 40f
        while (true) {
            rotation.animateTo(targetValue = target, animationSpec = slowSpec)
            target += 40f
            if (target >= 3600f) {
                rotation.snapTo(rotation.value % 360f)
                target = rotation.value + 40f
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(80.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotation.value }
                    .clip(polygon.toShape())
                    .background(cs.primaryContainer)
            )
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = cs.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            action()
        }
    }
}

/**
 * Expressive polygon icon badge (defaults to 40.dp Cookie6Sided for section headers / 44.dp for sheet titles).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3IconBadge(
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    polygon: RoundedPolygon = MaterialShapes.Cookie6Sided,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    OrionPolygonBadge(
        icon = icon,
        polygon = polygon,
        containerColor = containerColor,
        contentColor = contentColor,
        size = size,
        iconSize = iconSize,
        contentDescription = contentDescription,
        modifier = modifier
    )
}

/**
 * Expressive section header with 40.dp MaterialShapes polygon badge and *Emphasized title.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3SectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    polygon: RoundedPolygon = MaterialShapes.Clover4Leaf,
    badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        OrionPolygonBadge(
            icon = icon,
            polygon = polygon,
            containerColor = badgeContainerColor,
            contentColor = badgeContentColor,
            size = 40.dp,
            iconSize = 20.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Expressive empty state card powered by rotating 96.dp Cookie9Sided MorphBlob.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    polygon: RoundedPolygon = MaterialShapes.Cookie9Sided,
    action: (@Composable () -> Unit)? = null
) {
    MorphBlobEmptyState(
        icon = icon,
        title = title,
        subtitle = subtitle,
        polygon = polygon,
        modifier = modifier,
        action = action
    )
}

/**
 * Expressive 20.dp rounded interactive section container card.
 */
@Composable
fun M3SectionCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/**
 * Segmented vertical list shape: 20.dp on outer corners (index == 0 || selected top, index == count - 1 || selected bottom)
 * and 4.dp on inner corners, paired with a 2.dp vertical gap.
 */
fun segmentedVerticalShape(
    index: Int,
    count: Int,
    selected: Boolean = false
): RoundedCornerShape {
    val isFirst = index == 0 || selected
    val isLast = index == count - 1 || selected
    val top = if (isFirst) 20.dp else 4.dp
    val bottom = if (isLast) 20.dp else 4.dp
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

/**
 * Segmented horizontal row shape: 20.dp on outer start/end corners (index == 0 || selected start,
 * index == count - 1 || selected end) and 4.dp on inner corners, paired with a 2.dp horizontal gap.
 */
fun segmentedHorizontalShape(
    index: Int,
    count: Int,
    selected: Boolean = false
): RoundedCornerShape {
    val isStart = index == 0 || selected
    val isEnd = index == count - 1 || selected
    val start = if (isStart) 20.dp else 4.dp
    val end = if (isEnd) 20.dp else 4.dp
    return RoundedCornerShape(
        topStart = start,
        bottomStart = start,
        topEnd = end,
        bottomEnd = end
    )
}

/**
 * Animated segmented horizontal shape using MaterialTheme.motionScheme.fastSpatialSpec() for smooth corner morphing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberAnimatedSegmentedHorizontalShape(
    index: Int,
    count: Int,
    selected: Boolean
): RoundedCornerShape {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val start by animateDpAsState(
        targetValue = if (index == 0 || selected) 20.dp else 4.dp,
        animationSpec = spec,
        label = "seg_h_start"
    )
    val end by animateDpAsState(
        targetValue = if (index == count - 1 || selected) 20.dp else 4.dp,
        animationSpec = spec,
        label = "seg_h_end"
    )
    val safeStart = start.coerceAtLeast(0.dp)
    val safeEnd = end.coerceAtLeast(0.dp)
    return RoundedCornerShape(
        topStart = safeStart,
        bottomStart = safeStart,
        topEnd = safeEnd,
        bottomEnd = safeEnd
    )
}

/**
 * Animated segmented vertical shape using MaterialTheme.motionScheme.fastSpatialSpec() for smooth corner morphing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberAnimatedSegmentedVerticalShape(
    index: Int,
    count: Int,
    selected: Boolean
): RoundedCornerShape {
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val top by animateDpAsState(
        targetValue = if (index == 0 || selected) 20.dp else 4.dp,
        animationSpec = spec,
        label = "seg_v_top"
    )
    val bottom by animateDpAsState(
        targetValue = if (index == count - 1 || selected) 20.dp else 4.dp,
        animationSpec = spec,
        label = "seg_v_bottom"
    )
    val safeTop = top.coerceAtLeast(0.dp)
    val safeBottom = bottom.coerceAtLeast(0.dp)
    return RoundedCornerShape(
        topStart = safeTop,
        topEnd = safeTop,
        bottomStart = safeBottom,
        bottomEnd = safeBottom
    )
}
