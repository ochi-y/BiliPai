package com.android.purebilibili.core.ui

import com.android.purebilibili.core.theme.AppUiStyle

enum class AdaptiveSideNavigationRailRenderer {
    MATERIAL3,
    MIUIX
}

fun resolveAdaptiveSideNavigationRailRenderer(
    uiStyle: AppUiStyle,
): AdaptiveSideNavigationRailRenderer = AdaptiveSideNavigationRailRenderer.MATERIAL3
