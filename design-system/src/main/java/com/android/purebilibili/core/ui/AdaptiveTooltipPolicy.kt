package com.android.purebilibili.core.ui

import com.android.purebilibili.core.theme.AppUiStyle

enum class AdaptiveTooltipRenderer {
    MIUIX_TOOLTIP_BOX,
    MATERIAL3_TOOLTIP_BOX,
    PASSTHROUGH
}

fun resolveAdaptiveTooltipRenderer(
    uiStyle: AppUiStyle
): AdaptiveTooltipRenderer = AdaptiveTooltipRenderer.MATERIAL3_TOOLTIP_BOX
