package com.android.purebilibili.core.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val AppBottomBarHeight = 48.dp

/** 与固定栏使用同一高度；导航区只计一次。 */
fun appBottomBarContentPadding(navigationBarsBottom: Dp, reserveBottomBar: Boolean): Dp =
    navigationBarsBottom.coerceAtLeast(0.dp) + if (reserveBottomBar) AppBottomBarHeight else 0.dp
