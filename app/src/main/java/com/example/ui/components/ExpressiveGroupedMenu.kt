package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow

/**
 * Authentic Material 3 Expressive Grouped Menu building blocks modeled directly on
 * `GroupedMenuSample` from `androidx.compose.material3.samples.MenuSamples`:
 * - Group header labels (`MenuDefaults.Label`) inside each [androidx.compose.material3.DropdownMenuGroup]
 * - Segmented shape-morphing checkable items (`DropdownMenuItem(checked, onCheckedChange, shapes, supportingText)`)
 *   with native M3E tinted pill selection and two-line supporting text
 * - Segmented action items (`DropdownMenuItem(onClick, shape, supportingText)`) with native M3E corners
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMenuGroupHeader(
    title: String
) {
    MenuDefaults.Label {
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCheckableMenuItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leadingIcon: ImageVector? = null,
    checkedLeadingIcon: ImageVector? = leadingIcon,
    trailingIcon: ImageVector? = null,
    checkedTrailingIcon: ImageVector? = trailingIcon,
    titleFontFamily: FontFamily? = null,
    enabled: Boolean = true
) {
    val activeTrailing = if (checked) checkedTrailingIcon else trailingIcon
    DropdownMenuItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        text = {
            Text(
                text = title,
                fontFamily = titleFontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingText = supportingText?.let { sub ->
            {
                Text(
                    text = sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        shapes = MenuDefaults.itemShape(index = index, count = count),
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(MenuDefaults.LeadingIconSize)
                )
            }
        },
        checkedLeadingIcon = checkedLeadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(MenuDefaults.LeadingIconSize)
                )
            }
        },
        trailingIcon = activeTrailing?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(MenuDefaults.TrailingIconSize)
                )
            }
        },
        enabled = enabled,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveActionMenuItem(
    title: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    extraLine: String? = null,
    extraLineColor: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    isDestructive: Boolean = false,
    enabled: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    val contentTint = when {
        !enabled -> colorScheme.onSurface.copy(alpha = 0.38f)
        isDestructive -> colorScheme.error
        else -> colorScheme.onSurface
    }
    DropdownMenuItem(
        onClick = onClick,
        text = {
            Text(
                text = title,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingText = if (supportingText != null || extraLine != null) {
            {
                Column {
                    if (supportingText != null) {
                        Text(
                            text = supportingText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (extraLine != null) {
                        Text(
                            text = extraLine,
                            color = if (enabled) extraLineColor else colorScheme.onSurface.copy(alpha = 0.38f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else null,
        shape = MenuDefaults.itemShape(index = index, count = count).shape,
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isDestructive && enabled) colorScheme.error else if (!enabled) colorScheme.onSurface.copy(alpha = 0.38f) else colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(MenuDefaults.LeadingIconSize)
                )
            }
        },
        trailingIcon = trailingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(MenuDefaults.TrailingIconSize)
                )
            }
        },
        enabled = enabled,
        modifier = modifier
    )
}
