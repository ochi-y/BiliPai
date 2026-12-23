package com.android.purebilibili.feature.video.usecase

import com.android.purebilibili.R
import com.android.purebilibili.core.network.NetworkModule
import com.android.purebilibili.data.model.response.PlayUrlData
import com.android.purebilibili.data.model.response.PlayerInfoData
import com.android.purebilibili.data.model.response.ViewInfo
import com.android.purebilibili.data.repository.VideoRepository.InitialPlayback
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

enum class PlaybackDataLoadStage {
    // 当前分 P 的播放数据已选定，不含观看进度等待；不是原始 HTTP 响应时刻。
    PLAY_URL_READY,
    HISTORY_REQUEST_STARTED,
    // 读取结束包含返回未知进度的失败结果，不等同于成功获得进度。
    HISTORY_REQUEST_FINISHED,
}

internal data class ConfirmedPlaybackData(
    val info: ViewInfo,
    val playData: PlayUrlData,
    val history: PlayerInfoData?,
    val selection: PlaybackSelectionResult,
    val qualitySupplement: Deferred<PlayUrlData?>?,
)

internal class NoPlayableStreamException : Exception(
    NetworkModule.appContext?.getString(R.string.w10b_play_url_empty) ?: "播放地址为空",
)

/** 仅已有该分 P 的本地进度或指定起点时，允许在预缓冲期间限时补查远端进度。 */
private const val HISTORY_OVERLAP_MS = 200L
internal suspend fun loadConfirmedPlaybackData(
    info: ViewInfo,
    loadPlayData: suspend () -> InitialPlayback?,
    loadHistory: suspend (ViewInfo) -> PlayerInfoData?,
    selectPlayback: suspend (PlayUrlData) -> PlaybackSelectionResult?,
    onStage: (PlaybackDataLoadStage) -> Unit = {},
    onPlaybackSelectionReady: suspend (Long, PlaybackSelectionResult, Long?, Long) -> Unit = { _, _, _, _ -> },
    hasLocalResumeFallback: (Long) -> Boolean = { false },
): Result<ConfirmedPlaybackData> = coroutineScope {
    val historyDeferred = async {
        onStage(PlaybackDataLoadStage.HISTORY_REQUEST_STARTED)
        loadHistory(info).also {
            onStage(PlaybackDataLoadStage.HISTORY_REQUEST_FINISHED)
        }
    }
    val initial = loadPlayData()
    if (initial == null) {
        historyDeferred.cancel()
        Result.failure(Exception(NetworkModule.appContext?.getString(R.string.w10b_play_url_unavailable) ?: "无法获取播放地址"))
    } else {
        onStage(PlaybackDataLoadStage.PLAY_URL_READY)
        // 同一分 P 只选一次轨道。预缓冲可以立刻使用，正式播放仍等待观看历史账号的进度。
        val selection = selectPlayback(initial.data)
        if (selection == null) {
            historyDeferred.cancel()
            Result.failure(NoPlayableStreamException())
        } else {
            // 已命中预取时直接从续播点准备解码，避免先加载片头再 seek。
            val readyHistory = if (historyDeferred.isCompleted) historyDeferred.await() else null
            onPlaybackSelectionReady(
                info.cid, selection, readyHistory?.resumePositionMs(info.cid),
                resolveVideoLoadDurationMs(initial.data.timelength, info),
            )
            val history = if (historyDeferred.isCompleted || !hasLocalResumeFallback(info.cid)) {
                historyDeferred.await()
            } else {
                try {
                    withTimeoutOrNull(HISTORY_OVERLAP_MS) { historyDeferred.await() }
                } finally {
                    historyDeferred.cancel()
                }
            }
            Result.success(ConfirmedPlaybackData(info, initial.data, history, selection, initial.supplement))
        }
    }
}
