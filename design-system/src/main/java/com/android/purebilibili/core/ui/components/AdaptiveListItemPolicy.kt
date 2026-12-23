package com.android.purebilibili.core.ui.components

import com.android.purebilibili.core.theme.AppUiStyle

enum class AppClickableItemRenderer {
    CUPERTINO,
    MD3_BASIC,
    MIUIX_ARROW,
    MIUIX_BASIC,
}

fun resolveAppClickableItemRenderer(
    uiStyle: AppUiStyle,
    onClick: (() -> Unit)?,
    showChevron: Boolean,
    centered: Boolean,
): AppClickableItemRenderer = when {
    centered -> AppClickableItemRenderer.CUPERTINO
    else -> AppClickableItemRenderer.MD3_BASIC
}
