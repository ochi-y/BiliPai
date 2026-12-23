package com.android.purebilibili.feature.plugin

import com.android.purebilibili.core.contracts.Plugin
import com.android.purebilibili.core.contracts.RecommendationStrategy
import kotlinx.coroutines.flow.StateFlow

/** Host-only settings controls, available even when recommendation execution is disabled. */
interface TodayWatchControls : Plugin {
    val configState: StateFlow<TodayWatchPluginConfig>
    fun setCurrentMode(mode: TodayWatchPluginMode)
    fun setCollapsed(collapsed: Boolean)
    fun setRecommendationStrategy(strategy: RecommendationStrategy) {}
}
