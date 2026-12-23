package com.android.purebilibili.feature.video.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import com.android.purebilibili.core.store.player.PlayerBottomControlPlacement
import com.android.purebilibili.core.store.player.PlayerMenuConfiguration
import com.android.purebilibili.core.store.player.PlayerMenuStore

internal const val PLAYER_MENU_EDITOR_TITLE = "自定义菜单"

internal interface PlayerMenuEntry {
    val id: String
    val title: String
}

internal data class PlayerBottomControlOption(val title: String, val showInMenuByDefault: Boolean)

internal fun <Entry : PlayerMenuEntry> PlayerMenuConfiguration.orderedEntries(
    defaultEntries: List<Entry>,
): List<Entry> {
    val byId = defaultEntries.associateBy { it.id }
    return (order.mapNotNull(byId::get) + defaultEntries).distinct()
}

internal fun <Entry : PlayerMenuEntry> PlayerMenuConfiguration.visibleEntries(
    defaultEntries: List<Entry>,
    available: Set<Entry>,
    overflowEntries: Set<Entry> = emptySet(),
): List<Entry> = orderedEntries(defaultEntries).filter { entry ->
    entry in available && (entry in overflowEntries || when (bottomControlPlacements[entry.id]) {
        PlayerBottomControlPlacement.BOTTOM_BAR -> false
        PlayerBottomControlPlacement.MORE_MENU -> true
        null -> entry.id !in hidden
    })
}

@Composable
internal fun rememberPlayerMenuConfiguration(store: PlayerMenuStore): PlayerMenuConfiguration? =
    remember(store) { PlayerMenuConfiguration(hidden = store.defaultHidden) }
