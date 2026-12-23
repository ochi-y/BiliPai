package com.android.purebilibili.core.ui.renderer.material3

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.AppChromeSizeTokens
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.AppSpacingTokens

@Composable
internal fun AppMaterial3ListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier,
    overlineContent: (@Composable () -> Unit)?,
    supportingContent: (@Composable () -> Unit)?,
    leadingContent: (@Composable () -> Unit)?,
    trailingContent: (@Composable () -> Unit)?,
) {
    val typography = MaterialTheme.typography
    val secondary = AppContentColors.secondaryText()
    // 只给文字列加上下边距，避免开关和图标的触控区域重复撑高整行。
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = AppChromeSizeTokens.MinimumTouchTarget)
            .padding(horizontal = AppSpacingTokens.PageHorizontal),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) Box(contentAlignment = Alignment.Center) { leadingContent() }
        Column(Modifier.weight(1f).padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (overlineContent != null) CompositionLocalProvider(LocalContentColor provides secondary) {
                ProvideTextStyle(typography.labelMedium, overlineContent)
            }
            CompositionLocalProvider(LocalContentColor provides AppContentColors.primaryText()) {
                ProvideTextStyle(typography.bodyLarge, headlineContent)
            }
            if (supportingContent != null) CompositionLocalProvider(LocalContentColor provides secondary) {
                ProvideTextStyle(typography.bodySmall, supportingContent)
            }
        }
        if (trailingContent != null) Box(contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides secondary) {
                ProvideTextStyle(typography.labelMedium, trailingContent)
            }
        }
    }
}
