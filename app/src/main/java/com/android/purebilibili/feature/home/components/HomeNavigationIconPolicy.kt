package com.android.purebilibili.feature.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.android.purebilibili.R
import com.android.purebilibili.core.ui.LocalAppPhosphorDrawableResolver

private enum class HomeNavigationIconRole {
    HOME,
    DYNAMIC,
    STORY,
    HISTORY,
    PROFILE,
    FAVORITE,
    FAVORITE_SUBSCRIBED,
    LIVE,
    WATCH_LATER,
    SETTINGS,
    PLUGINS,
    FOLLOW,
    POPULAR,
    ANIME,
    GAME,
    PARTITION,
    KNOWLEDGE,
    TECH,
    SUBSCRIPTIONS,
}

internal enum class HomeNavigationIconSource {
    MIUIX,
}

private fun resolveHomeNavigationIconRole(tabId: String): HomeNavigationIconRole = when (tabId.trim().uppercase()) {
    "HOME", "RECOMMEND" -> HomeNavigationIconRole.HOME
    "DYNAMIC" -> HomeNavigationIconRole.DYNAMIC
    "STORY" -> HomeNavigationIconRole.STORY
    "HISTORY" -> HomeNavigationIconRole.HISTORY
    "PROFILE" -> HomeNavigationIconRole.PROFILE
    "FAVORITE" -> HomeNavigationIconRole.FAVORITE
    "FAVORITE_SUBSCRIBED" -> HomeNavigationIconRole.FAVORITE_SUBSCRIBED
    "LIVE" -> HomeNavigationIconRole.LIVE
    "WATCHLATER", "WATCH_LATER" -> HomeNavigationIconRole.WATCH_LATER
    "SETTINGS" -> HomeNavigationIconRole.SETTINGS
    "PLUGINS" -> HomeNavigationIconRole.PLUGINS
    "FOLLOW" -> HomeNavigationIconRole.FOLLOW
    "POPULAR" -> HomeNavigationIconRole.POPULAR
    "ANIME" -> HomeNavigationIconRole.ANIME
    "GAME" -> HomeNavigationIconRole.GAME
    "PARTITION" -> HomeNavigationIconRole.PARTITION
    "KNOWLEDGE" -> HomeNavigationIconRole.KNOWLEDGE
    "TECH" -> HomeNavigationIconRole.TECH
    "SUBSCRIPTIONS" -> HomeNavigationIconRole.SUBSCRIPTIONS
    else -> HomeNavigationIconRole.HOME
}

/**
 * 首页底栏、侧栏和顶部分区的唯一图标入口。
 */
@Composable
internal fun resolveMiuixPreferredHomeNavigationIcon(
    tabId: String,
    selected: Boolean = false,
): ImageVector {
    val role = resolveHomeNavigationIconRole(tabId)
    return ImageVector.vectorResource(resolvePhosphorHomeNavigationResource(role, selected))
}

internal fun resolvePhosphorBottomNavigationResource(
    item: BottomNavItem,
    selected: Boolean,
): Int = resolvePhosphorHomeNavigationResource(
    role = when (item) {
        BottomNavItem.HOME -> HomeNavigationIconRole.HOME
        BottomNavItem.DYNAMIC -> HomeNavigationIconRole.DYNAMIC
        BottomNavItem.STORY -> HomeNavigationIconRole.STORY
        BottomNavItem.HISTORY -> HomeNavigationIconRole.HISTORY
        BottomNavItem.PROFILE -> HomeNavigationIconRole.PROFILE
        BottomNavItem.FAVORITE -> HomeNavigationIconRole.FAVORITE
        BottomNavItem.FAVORITE_SUBSCRIBED -> HomeNavigationIconRole.FAVORITE_SUBSCRIBED
        BottomNavItem.SUBSCRIPTIONS -> HomeNavigationIconRole.SUBSCRIPTIONS
        BottomNavItem.LIVE -> HomeNavigationIconRole.LIVE
        BottomNavItem.WATCHLATER -> HomeNavigationIconRole.WATCH_LATER
        BottomNavItem.SETTINGS -> HomeNavigationIconRole.SETTINGS
        BottomNavItem.PLUGINS -> HomeNavigationIconRole.PLUGINS
    },
    selected = selected,
)

private fun resolvePhosphorHomeNavigationResource(
    role: HomeNavigationIconRole,
    selected: Boolean,
): Int = when (role) {
    HomeNavigationIconRole.HOME -> if (selected) R.drawable.ph_house_fill_24 else R.drawable.ph_house_24
    HomeNavigationIconRole.DYNAMIC -> if (selected) R.drawable.ph_chat_circle_fill_24 else R.drawable.ph_chat_circle_24
    HomeNavigationIconRole.STORY, HomeNavigationIconRole.ANIME ->
        if (selected) R.drawable.ph_play_circle_fill_24 else R.drawable.ph_play_circle_24
    HomeNavigationIconRole.HISTORY ->
        if (selected) R.drawable.ph_clock_counter_clockwise_fill_24 else R.drawable.ph_clock_counter_clockwise_24
    HomeNavigationIconRole.PROFILE ->
        if (selected) R.drawable.ph_user_circle_fill_24 else R.drawable.ph_user_circle_24
    HomeNavigationIconRole.FAVORITE -> if (selected) R.drawable.ph_star_fill_24 else R.drawable.ph_star_24
    HomeNavigationIconRole.FAVORITE_SUBSCRIBED ->
        if (selected) R.drawable.ph_bookmarks_fill_24 else R.drawable.ph_bookmarks_24
    HomeNavigationIconRole.LIVE -> if (selected) R.drawable.ph_broadcast_fill_24 else R.drawable.ph_broadcast_24
    HomeNavigationIconRole.WATCH_LATER -> if (selected) R.drawable.ph_clock_fill_24 else R.drawable.ph_clock_24
    HomeNavigationIconRole.SETTINGS -> if (selected) R.drawable.ph_gear_fill_24 else R.drawable.ph_gear_24
    HomeNavigationIconRole.PLUGINS ->
        if (selected) R.drawable.ph_puzzle_piece_fill_24 else R.drawable.ph_puzzle_piece_24
    HomeNavigationIconRole.FOLLOW -> if (selected) R.drawable.ph_user_fill_24 else R.drawable.ph_user_24
    HomeNavigationIconRole.POPULAR -> if (selected) R.drawable.ph_fire_fill_24 else R.drawable.ph_fire_24
    HomeNavigationIconRole.GAME ->
        if (selected) R.drawable.ph_game_controller_fill_24 else R.drawable.ph_game_controller_24
    HomeNavigationIconRole.PARTITION -> if (selected) R.drawable.ph_grid_four_fill_24 else R.drawable.ph_grid_four_24
    HomeNavigationIconRole.KNOWLEDGE -> if (selected) R.drawable.ph_book_open_fill_24 else R.drawable.ph_book_open_24
    HomeNavigationIconRole.TECH -> if (selected) R.drawable.ph_cpu_fill_24 else R.drawable.ph_cpu_24
    HomeNavigationIconRole.SUBSCRIPTIONS -> if (selected) R.drawable.ph_rss_bold_24 else R.drawable.ph_rss_24
}

/**
 * 底栏与侧栏的选中态和未选中态共用字形，由颜色、胶囊和标签字重表达选中状态。
 * 顶部分区仍沿用 [resolveMiuixPreferredHomeNavigationIcon] 的共享映射。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
internal fun resolveMiuixBottomNavigationIcon(
    item: BottomNavItem,
    selected: Boolean,
): ImageVector {
    return ImageVector.vectorResource(resolvePhosphorBottomNavigationResource(item, selected))
}
