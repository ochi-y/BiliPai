package com.android.purebilibili.core.ui

import com.android.purebilibili.core.theme.AppUiStyle

enum class AdaptiveScaffoldRenderer {
    MATERIAL3_SCAFFOLD,
    MIUIX_SCAFFOLD_WITH_POPUP_HOST
}

fun resolveAdaptiveScaffoldRenderer(
    uiStyle: AppUiStyle
): AdaptiveScaffoldRenderer = AdaptiveScaffoldRenderer.MATERIAL3_SCAFFOLD
