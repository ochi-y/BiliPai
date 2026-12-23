package com.android.purebilibili.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.drop

@Composable
fun AppNavigationBar(
    modifier: Modifier = Modifier,
    containerColor: Color = NavigationBarDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    tonalElevation: Dp = NavigationBarDefaults.Elevation,
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
    content: @Composable RowScope.() -> Unit,
) = NavigationBar(
    modifier = modifier.focusGroup(),
    containerColor = containerColor,
    contentColor = contentColor,
    tonalElevation = tonalElevation,
    windowInsets = windowInsets,
    content = content,
)

@Composable
fun RowScope.AppNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: (@Composable (() -> Unit))? = null,
    alwaysShowLabel: Boolean = true,
    colors: NavigationBarItemColors = NavigationBarItemDefaults.colors(),
    interactionSource: MutableInteractionSource? = null,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        modifier = modifier.appDesktopInteractionVisuals(resolvedInteractionSource, enabled),
        enabled = enabled,
        label = label,
        alwaysShowLabel = alwaysShowLabel,
        colors = colors,
        interactionSource = resolvedInteractionSource,
    )
}

enum class AppPlatformNavigationBarDisplayMode {
    ICON_AND_TEXT,
    ICON_ONLY,
    ICON_WITH_SELECTED_LABEL,
}


@Composable
fun AppPlatformNavigationBar(
    modifier: Modifier = Modifier,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    showDivider: Boolean = true,
    defaultWindowInsetsPadding: Boolean = true,
    mode: AppPlatformNavigationBarDisplayMode = AppPlatformNavigationBarDisplayMode.ICON_AND_TEXT,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.NavigationBar(modifier = modifier, containerColor = color, content = content)

@Composable
fun RowScope.AppPlatformNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: (@Composable () -> Unit)? = null,
) = AppNavigationBarItem(
    selected, onClick, icon = {
        androidx.compose.material3.BadgedBox(badge = { badge?.invoke() }) {
            androidx.compose.material3.Icon(icon, label)
        }
    }, modifier = modifier, enabled = enabled, label = { androidx.compose.material3.Text(label) }
)

@Composable
fun AppPlatformNavigationBadge(
    modifier: Modifier = Modifier,
    containerColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.error,
    contentColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.onError,
    content: @Composable (RowScope.() -> Unit)? = null,
) = androidx.compose.material3.Badge(
    modifier = modifier,
    containerColor = containerColor,
    contentColor = contentColor,
    content = content,
)

@Composable
fun AppPlatformNavigationRail(
    expanded: Boolean,
    initiallyExpanded: Boolean = expanded,
    onExpandedChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    showDivider: Boolean = true,
    minWidth: Dp = 80.dp,
    expandedWidth: Dp = 160.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.material3.NavigationRail(modifier = modifier, containerColor = color, content = content)
}

@Composable
fun ColumnScope.AppPlatformNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) = androidx.compose.material3.NavigationRailItem(
    selected, onClick, icon = { androidx.compose.material3.Icon(icon, label) },
    label = { androidx.compose.material3.Text(label) }, modifier = modifier, enabled = enabled,
)
