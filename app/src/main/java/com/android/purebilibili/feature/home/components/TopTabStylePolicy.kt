package com.android.purebilibili.feature.home.components

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.AppTopChromePolicy
import com.android.purebilibili.core.ui.AppTopTabPresentation

internal const val CompactTopTabIndicatorHeightDp = 30f
internal const val CompactTopTabIndicatorCornerDp = 9f

data class TopTabVisualTuning(
    val nonFloatingIndicatorHeightDp: Float = CompactTopTabIndicatorHeightDp,
    val nonFloatingIndicatorCornerDp: Float = CompactTopTabIndicatorCornerDp,
    val nonFloatingIndicatorWidthRatio: Float = 0.72f,
    val nonFloatingIndicatorMinWidthDp: Float = 52f,
    val nonFloatingIndicatorHorizontalInsetDp: Float = 18f,
    val floatingIndicatorWidthMultiplier: Float = 1.18f,
    val floatingIndicatorMinWidthDp: Float = 88f,
    val floatingIndicatorMaxWidthDp: Float = 120f,
    val floatingIndicatorMaxWidthToItemRatio: Float = 1.18f,
    val floatingIndicatorHeightDp: Float = CompactTopTabIndicatorHeightDp,
    val tabTextSizeSp: Float = 15f,
    val tabTextLineHeightSp: Float = 20f,
    val tabContentMinHeightDp: Float = 30f,
    val tabIconWithTextSizeDp: Float = 18f,
    val tabIconOnlySizeDp: Float = 18f,
    val tabIconTextSpacingDp: Float = 6f
)

fun resolveTopTabVisualTuning(): TopTabVisualTuning = TopTabVisualTuning()
