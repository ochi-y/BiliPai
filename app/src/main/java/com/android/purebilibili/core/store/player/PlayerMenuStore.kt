package com.android.purebilibili.core.store.player

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.android.purebilibili.core.store.settingsDataStore
import kotlinx.coroutines.flow.map

internal data class PlayerMenuConfiguration(
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val topShortcutId: String? = null,
    val bottomControlPlacements: Map<String, PlayerBottomControlPlacement> = emptyMap(),
)

internal enum class PlayerBottomControlPlacement(val storageValue: String) {
    BOTTOM_BAR("bottom"),
    MORE_MENU("more"),
}

/**
 * 竖屏「更多」菜单默认隐藏的高频播放操作。仅在没有已保存偏好时生效；
 * 一旦用户保存过配置（哪怕是空集合），就完全以偏好为准，用户可随时重新开启。
 */
internal val DEFAULT_PORTRAIT_HIDDEN_MENU_IDS: Set<String> = setOf(
    "danmaku_toggle",
    "send_danmaku",
    "dislike",
    "coin",
    "like",
    "favorite",
    "previous_episode",
    "next_episode",
)

internal enum class PlayerMenuStore(
    prefix: String,
    val defaultHidden: Set<String> = emptySet(),
) {
    FULLSCREEN("fullscreen_more_menu"),
    PORTRAIT("portrait_more_menu", DEFAULT_PORTRAIT_HIDDEN_MENU_IDS),
    LISTEN_VIDEO("listen_video_more_menu");

    fun configuration(context: Context) = kotlinx.coroutines.flow.flowOf(PlayerMenuConfiguration(hidden = defaultHidden))
    internal fun readConfiguration(preferences: Preferences) = PlayerMenuConfiguration(hidden = defaultHidden)
}
