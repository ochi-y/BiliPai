package com.android.purebilibili.feature.settings

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class SettingsVisualSpec(
    val screenHorizontalPadding: Dp = 12.dp,
    val sectionTopSpacing: Dp = 14.dp,
    val sectionBottomSpacing: Dp = 6.dp,
    val groupCornerRadius: Dp = 8.dp,
    val categoryIconBubbleSize: Dp = 32.dp,
    val categoryIconSize: Dp = 18.dp,
    val categoryRowVerticalPadding: Dp = 8.dp,
)

internal fun resolveSettingsVisualSpec(): SettingsVisualSpec = SettingsVisualSpec()

internal enum class SettingsPageScrollHost {
    LazyColumn,
    External,
}
