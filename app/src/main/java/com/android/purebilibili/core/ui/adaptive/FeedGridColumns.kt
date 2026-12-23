package com.android.purebilibili.core.ui.adaptive

internal fun resolveFeedColumnsForWidth(
    requestedColumns: Int,
    availableWidthDp: Float,
    minCardWidthDp: Int = 180,
): Int = requestedColumns.coerceIn(
    1,
    (availableWidthDp / minCardWidthDp.coerceAtLeast(1)).toInt().coerceAtLeast(1),
)
