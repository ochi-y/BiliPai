package com.android.purebilibili.feature.video.ui.overlay

import androidx.compose.ui.graphics.Color
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.core.store.player.PlayerSettingsStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PlaybackDebugInfo(
    val resolution: String = "",
    val videoBitrate: String = "",
    val audioBitrate: String = "",
    val videoCodec: String = "",
    val audioCodec: String = "",
    val frameRate: String = "",
    val videoDecoder: String = "",
    val videoDecoderType: String = "",
    val videoDecoderPreference: String = "",
    val videoDecoderFallbackReason: String = "",
    val videoDecoderDropWarning: String = "",
    val audioDecoder: String = "",
    val playbackState: String = "",
    val playWhenReady: String = "",
    val isPlaying: String = "",
    val firstFrame: String = "",
    val droppedFrames: String = "",
    val bandwidthEstimate: String = "",
    val playerViewport: String = "",
    val cdnHost: String = "",
    val cdnIndex: String = "",
    val networkType: String = "",
    val forwardBuffer: String = "",
    val lastLoadError: String = "",
    val lastVideoEvent: String = "",
    val lastAudioEvent: String = ""
)

data class DebugStatRow(
    val label: String,
    val value: String
)

internal fun isSoftwareVideoDecoderType(videoDecoderType: String): Boolean {
    val trimmed = videoDecoderType.trim()
    return trimmed == "软件解码" || trimmed == "軟體解碼" || trimmed.equals("Software", ignoreCase = true)
}

internal enum class CenterLoadingReason {
    QUALITY_SWITCH,
    SEEK_BUFFERING
}

internal data class CenterLoadingUiState(
    val reason: CenterLoadingReason,
    val primaryText: String,
    val secondaryText: String? = null
)

internal data class CenterLoadingVisualState(
    val indicatorColor: Color,
    val primaryTextColor: Color,
    val secondaryTextColor: Color
)

data class ProgressBarMarkerUiState(
    val segmentId: String,
    val category: String,
    val startFraction: Float,
    val endFraction: Float,
    val color: Color
)

internal fun resolveCenterLoadingUiState(
    isBuffering: Boolean,
    isQualitySwitching: Boolean,
    isSeekTransitionPending: Boolean,
    playWhenReady: Boolean,
    isPlaying: Boolean,
    bandwidthEstimate: String,
    playbackState: Int = androidx.media3.common.Player.STATE_READY,
    context: android.content.Context? = null,
): CenterLoadingUiState? {
    if (playbackState == androidx.media3.common.Player.STATE_ENDED) return null
    val bandwidthLabel = bandwidthEstimate.trim().ifBlank { null }
    return when {
        isBuffering && isQualitySwitching -> {
            val switching = context?.getString(com.android.purebilibili.R.string.w9v_loading_switching_quality) ?: "正在切换清晰度..."
            CenterLoadingUiState(
                reason = CenterLoadingReason.QUALITY_SWITCH,
                primaryText = bandwidthLabel ?: switching,
                secondaryText = bandwidthLabel?.let { switching }
            )
        }
        isSeekTransitionPending && playWhenReady && !isPlaying -> {
            CenterLoadingUiState(
                reason = CenterLoadingReason.SEEK_BUFFERING,
                primaryText = if (isBuffering) {
                    bandwidthLabel ?: (context?.getString(com.android.purebilibili.R.string.w9v_loading_buffering) ?: "正在缓冲...")
                } else {
                    context?.getString(com.android.purebilibili.R.string.w9v_loading_resuming) ?: "正在恢复播放..."
                },
                secondaryText = if (isBuffering) {
                    context?.getString(com.android.purebilibili.R.string.w9v_loading_seeking) ?: "正在定位新进度..."
                } else {
                    context?.getString(com.android.purebilibili.R.string.w9v_loading_catching_up) ?: "正在等待视频重新跟上进度..."
                }
            )
        }
        else -> null
    }
}

internal fun resolveCenterLoadingVisualState(
    themePrimary: Color
): CenterLoadingVisualState {
    return CenterLoadingVisualState(
        indicatorColor = themePrimary,
        primaryTextColor = themePrimary,
        secondaryTextColor = Color.White.copy(alpha = 0.76f)
    )
}

internal sealed interface CenterBufferingSlotState {
    data object Rebuffering : CenterBufferingSlotState
    data class DetailedLoading(
        val primaryText: String,
        val secondaryText: String? = null,
    ) : CenterBufferingSlotState
}

/**
 * 统一解析播放器中央的单一缓冲指示器槽位：
 * - 首帧前（`!hasRenderedFirstFrame`）或外层起播 Loading 活跃（`startupLoadingActive`）时返回 `null`，
 *   避免与 [VideoPlayerSection] 的起播加载指示器重叠；
 * - 居中播放按钮可见（`showCenterPlaybackControl`）时返回 `null`，由按钮自身展示加载态；
 * - 其余状态按 `centerLoadingUiState > isQualitySwitching > showRebufferingIndicator` 互斥收敛为单一视图。
 */
internal fun resolveCenterBufferingSlotState(
    loadingIndicatorsActive: Boolean,
    showCenterPlaybackControl: Boolean,
    startupLoadingActive: Boolean,
    hasRenderedFirstFrame: Boolean,
    showRebufferingIndicator: Boolean,
    centerLoadingUiState: CenterLoadingUiState?,
    isQualitySwitching: Boolean,
    context: android.content.Context? = null,
): CenterBufferingSlotState? {
    if (!loadingIndicatorsActive || showCenterPlaybackControl || startupLoadingActive || !hasRenderedFirstFrame) {
        return null
    }
    return when {
        centerLoadingUiState != null -> CenterBufferingSlotState.DetailedLoading(
            primaryText = centerLoadingUiState.primaryText,
            secondaryText = centerLoadingUiState.secondaryText,
        )
        isQualitySwitching -> CenterBufferingSlotState.DetailedLoading(
            primaryText = context?.getString(com.android.purebilibili.R.string.w9v_loading_switching_quality) ?: "正在切换清晰度...",
        )
        showRebufferingIndicator -> CenterBufferingSlotState.Rebuffering
        else -> null
    }
}
