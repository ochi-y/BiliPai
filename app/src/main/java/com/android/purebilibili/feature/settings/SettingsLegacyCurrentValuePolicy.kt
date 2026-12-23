package com.android.purebilibili.feature.settings

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.android.purebilibili.core.util.localizedString
import com.android.purebilibili.R

/**
 * 历史搜索目录只有分类入口，没有具体 PlaybackSettingItem。
 * 这里给能从现有 SettingsUiState 推导出的分类补充当前状态，无法安全推导的条目继续留空。
 */
internal fun legacySettingsCurrentValue(
    settingId: String,
    state: SettingsUiState,
): String = when (settingId) {
    "legacy.001", "legacy.038" -> listOf(
        "Material 3",
        state.themeMode.label,
    ).joinToString(" · ")
    "legacy.002", "legacy.046" -> state.homeFeedCardWidthPreset.label
    "legacy.003", "legacy.015" -> listOfNotNull(
        if (state.isBottomBarFloating) "悬浮底栏" else "贴底底栏",
        when (state.bottomBarLabelMode) {
            0 -> "图标与文字"
            1 -> "仅图标"
            2 -> "仅文字"
            else -> null
        },
    ).joinToString(" · ")
    "legacy.004", "legacy.014", "legacy.047" ->
        if (state.hwDecode) localizedString(R.string.w16a_hw_priority, "硬件优先")
        else localizedString(R.string.w16a_sw_priority, "软件优先")
    "legacy.009", "legacy.023" -> state.cacheSize
    "legacy.039" -> if (state.androidNativeLiquidGlassEnabled) "开启" else "关闭"
    "legacy.043" -> state.appFontSizePreset.label
    "legacy.050" -> "${state.gestureSensitivity}"
    "legacy.056" -> if (state.bottomBarSearchEnabled) "开启" else "关闭"
    "legacy.057" -> when (state.bottomBarLabelMode) {
        0 -> "图标与文字"
        1 -> "仅图标"
        2 -> "仅文字"
        else -> ""
    }
    "legacy.060" -> if (state.tabletUseSidebar) "侧边导航栏" else "底部导航栏"
    else -> ""
}


// These category results summarize a specific preference. Use the same owner as its control.
internal fun legacySettingsValueFlow(context: Context, id: String): Flow<String>? {
    val source = when (id) {
        "legacy.049" -> "playback.background_playback_enabled"
        "legacy.053" -> "playback.auto_highest_quality_enabled"
        else -> return null
    }
    val item = settingsItemById(source) ?: return null
    return item.observeValue?.invoke(context)?.map { "${item.title} · $it" }
}
