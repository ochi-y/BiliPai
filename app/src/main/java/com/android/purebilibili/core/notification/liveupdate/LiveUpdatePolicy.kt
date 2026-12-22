package com.android.purebilibili.core.notification.liveupdate

import android.os.Build
import com.android.purebilibili.R
import com.android.purebilibili.core.util.localizedString

internal data class LiveUpdateDownloadState(
    val title: String,
    val progressPercent: Int,
    val remainingCount: Int = 0,
    val paused: Boolean = false,
)

internal data class LiveUpdateLiveReserveState(
    val title: String,
    val startAtMillis: Long,
    val timeoutMs: Long,
)

internal fun formatLiveUpdateDownloadShortText(
    progressPercent: Int,
    paused: Boolean,
    pausedLabel: String = localizedString(R.string.sm_dl_paused, "已暂停"),
): String {
    if (paused) return pausedLabel.take(7)
    val clamped = progressPercent.coerceIn(0, 100)
    return if (clamped <= 0) localizedString(R.string.w17_preparing, "准备中") else "$clamped%"
}

internal fun formatLiveUpdateDownloadContentText(
    progressPercent: Int,
    remainingCount: Int,
    paused: Boolean,
): String {
    val clamped = progressPercent.coerceIn(0, 100)
    val base = if (paused) localizedString(R.string.w17_lu_paused_pct_fmt, "已暂停 · $clamped%", clamped) else localizedString(R.string.w17_lu_dl_pct_fmt, "下载中 $clamped%", clamped)
    return if (remainingCount > 1) localizedString(R.string.w17_lu_queue_rem_fmt, "$base · 队列剩余 $remainingCount 项", base, remainingCount) else base
}

internal fun resolveLiveUpdateShouldPromote(
    sdkInt: Int = Build.VERSION.SDK_INT,
    canPostPromoted: Boolean,
): Boolean = sdkInt >= Build.VERSION_CODES.BAKLAVA && canPostPromoted

internal fun resolveLiveUpdateLiveReserveTimeoutMs(
    startAtMillis: Long,
    nowMillis: Long,
): Long? = (startAtMillis - nowMillis).takeIf { it > 0L }
