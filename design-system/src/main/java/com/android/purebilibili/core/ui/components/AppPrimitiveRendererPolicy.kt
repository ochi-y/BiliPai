package com.android.purebilibili.core.ui.components

import androidx.compose.ui.graphics.Color
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.ui.isMiuixNonGlassEnabled

internal enum class AppMiuixActionTone {
    PRIMARY,
    SECONDARY,
}

internal data class AppMiuixCompactChipMetrics(
    val minHeightDp: Int,
    val minWidthDp: Int,
    val cornerRadiusDp: Int,
    val horizontalPaddingDp: Int,
    val iconGapDp: Int,
)
