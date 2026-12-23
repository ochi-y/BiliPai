package com.android.purebilibili.feature.plugin



import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.android.purebilibili.core.contracts.RecommendationStrategy
import kotlinx.serialization.Serializable

private const val TAG = "TodayWatchPlugin"

@Serializable
enum class TodayWatchPluginMode {
    RELAX,
    LEARN
}

@Serializable
enum class TodayWatchCandidatePoolMode {
    LOCAL,
    EXPANDED
}

@Serializable
data class TodayWatchPluginConfig(
    val currentMode: TodayWatchPluginMode = TodayWatchPluginMode.RELAX,
    val recommendationStrategy: RecommendationStrategy = RecommendationStrategy.BALANCED,
    val candidatePoolMode: TodayWatchCandidatePoolMode = TodayWatchCandidatePoolMode.LOCAL,
    val upRankLimit: Int = 5,
    val queueBuildLimit: Int = 20,
    val queuePreviewLimit: Int = 6,
    val historySampleLimit: Int = 80,
    val linkEyeCareSignal: Boolean = true,
    val showUpRank: Boolean = true,
    val showReasonHint: Boolean = true,
    val enableWaterfallAnimation: Boolean = true,
    val waterfallExponent: Float = 1.38f,
    val collapsed: Boolean = false,
    val refreshTriggerToken: Long = 0L
)
