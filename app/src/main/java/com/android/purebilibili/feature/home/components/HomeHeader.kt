package com.android.purebilibili.feature.home.components

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.purebilibili.R
import com.android.purebilibili.core.store.HomeTopRightAction
import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.AppTopChromePolicy
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.appActionClickable
import com.android.purebilibili.core.ui.resolveAppInboxIcon
import com.android.purebilibili.core.ui.resolveAppSearchIcon
import com.android.purebilibili.core.ui.resolveAppSettingsIcon
import com.android.purebilibili.core.util.rememberHapticFeedback
import com.android.purebilibili.feature.home.HomeHeaderControl
import com.android.purebilibili.feature.home.HomeHeaderReturn
import com.android.purebilibili.feature.home.UserState
import com.android.purebilibili.navigation3.BiliPaiNavKey
import com.android.purebilibili.navigation3.SystemWindowCardSource
import com.android.purebilibili.navigation3.anchorModifier
import com.android.purebilibili.navigation3.rememberSystemWindowControlSource
import kotlin.math.roundToInt

internal val HomeSearchRowHeight = 44.dp
internal val HomeCategoryRowHeight = 38.dp
private val Accent = Color(0xFFFB7299)

internal fun resolveHomeTopAvatarInnerSize(): Dp = 36.dp
internal fun resolveHomeTopSearchContainerShape(chromePolicy: AppTopChromePolicy): Shape = CircleShape
internal fun resolveHomeTopEdgeButtonShape(chromePolicy: AppTopChromePolicy): Shape = CircleShape
internal fun resolveHomeTopSearchRowHorizontalPadding(chromePolicy: AppTopChromePolicy): Dp = 12.dp

internal enum class HomeTopChromeRenderMode {
    PLAIN,
    BLUR,
    LIQUID_GLASS_HAZE,
    LIQUID_GLASS_BACKDROP
}

internal const val HOME_TOP_RIGHT_BADGE_DOT = -1

internal fun formatHomeTopRightUnreadBadge(
    action: HomeTopRightAction,
    unreadCount: Int
): String? {
    if (action != HomeTopRightAction.INBOX || unreadCount == 0) return null
    if (unreadCount == HOME_TOP_RIGHT_BADGE_DOT) return "•"
    return if (unreadCount > 99) "99+" else unreadCount.toString()
}

internal data class HomeTopRightUnreadBadgeLayout(
    val offsetX: Dp,
    val offsetY: Dp,
    val reservedEndWidth: Dp,
    val minWidth: Dp,
    val minHeight: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp
)

internal fun resolveHomeTopRightUnreadBadgeLayout(): HomeTopRightUnreadBadgeLayout {
    return HomeTopRightUnreadBadgeLayout(
        offsetX = AppSpacingTokens.None,
        offsetY = AppSpacingTokens.None,
        reservedEndWidth = AppSpacingTokens.Small + AppSpacingTokens.Micro / 2,
        minWidth = AppSpacingTokens.Large + AppSpacingTokens.Micro,
        minHeight = AppSpacingTokens.Large + AppSpacingTokens.Micro,
        horizontalPadding = AppSpacingTokens.ExtraSmall + AppSpacingTokens.Micro / 2,
        verticalPadding = AppSpacingTokens.Micro / 2
    )
}

@Composable
internal fun HomeHeader(
    statusBarHeight: Dp,
    headerOffsetProvider: () -> Float,
    user: UserState,
    avatarTarget: BiliPaiNavKey?,
    searchTarget: BiliPaiNavKey,
    onOpenDrawer: () -> Unit,
    onNavigate: (BiliPaiNavKey, HomeHeaderControl, () -> Boolean) -> Unit,
    headerReturn: HomeHeaderReturn?,
    headerActive: Boolean,
    topRightUnreadCount: Int,
    topRightAction: HomeTopRightAction,
    topCategories: List<String>,
    categoryIndex: Int,
    onCategorySelected: (Int) -> Unit,
    onCategoryReselected: () -> Unit,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val surface = if (dark) Color(0xFF171719) else Color.White
    val field = if (dark) Color(0xFF28282C) else Color(0xFFF1F2F3)
    val text = if (dark) Color(0xFFF1F1F1) else Color(0xFF61666D)
    val muted = if (dark) Color(0xFFACACB4) else Color(0xFF61666D)
    val divider = if (dark) Color(0xFF29292D) else Color(0xFFE3E5E7)
    val haptic = rememberHapticFeedback(com.android.purebilibili.core.ui.AppHapticScene.NAVIGATION)
    val topRightActionIcon = if (topRightAction == HomeTopRightAction.INBOX) resolveAppInboxIcon() else resolveAppSettingsIcon()
    val edgeButtonShape = CircleShape
    val topRightActionLabel = if (topRightAction == HomeTopRightAction.INBOX) {
        stringResource(R.string.home_top_action_inbox)
    } else {
        stringResource(R.string.bottom_nav_settings)
    }
    val topRightUnreadBadge = formatHomeTopRightUnreadBadge(
        action = topRightAction,
        unreadCount = topRightUnreadCount
    )
    val topRightActionContentDescription = when {
        topRightAction != HomeTopRightAction.INBOX || topRightUnreadCount == 0 -> topRightActionLabel
        topRightUnreadCount == HOME_TOP_RIGHT_BADGE_DOT ->
            stringResource(R.string.home_top_inbox_unread_dot, topRightActionLabel)
        topRightUnreadBadge != null ->
            stringResource(R.string.home_top_inbox_unread_count, topRightActionLabel, topRightUnreadBadge)
        else -> topRightActionLabel
    }
    val topRightUnreadBadgeLayout = resolveHomeTopRightUnreadBadgeLayout()
    val endTarget = if (topRightAction == HomeTopRightAction.INBOX) BiliPaiNavKey.Inbox else BiliPaiNavKey.Settings
    val avatarSource = rememberSystemWindowControlSource(avatarTarget)
    val searchSource = rememberSystemWindowControlSource(searchTarget)
    val endSource = rememberSystemWindowControlSource(endTarget)
    val headerMotionGroup = remember { Any() }
    val avatarAnchor = avatarSource.anchorModifier(edgeButtonShape, animateNeighbors = false, neighborActive = headerActive, returnHandledByOwner = true, motionGroup = headerMotionGroup)
    val searchAnchor = searchSource.anchorModifier(CircleShape, neighborActive = headerActive, returnHandledByOwner = true, motionGroup = headerMotionGroup)
    val topRightActionSourceModifier = endSource.anchorModifier(edgeButtonShape, animateNeighbors = false, neighborActive = headerActive, returnHandledByOwner = true, motionGroup = headerMotionGroup)
    fun navigate(target: BiliPaiNavKey, control: HomeHeaderControl, source: SystemWindowCardSource?) {
        onNavigate(target, control) { source?.record() == true }
    }
    val openAvatar = {
        performHomeTopBarTap(haptic = haptic, onClick = {
            if (avatarTarget == null) onOpenDrawer()
            else navigate(avatarTarget, HomeHeaderControl.AVATAR, avatarSource)
        })
    }
    val openSearch = {
        performHomeTopBarTap(haptic = haptic, onClick = {
            navigate(searchTarget, HomeHeaderControl.SEARCH, searchSource)
        })
    }
    val openTopRightAction = {
        performHomeTopBarTap(haptic = haptic, onClick = {
            navigate(endTarget, HomeHeaderControl.END_ACTION, endSource)
        })
    }
    val entryNavigationRunning =
        com.android.purebilibili.core.ui.LocalVideoDetailNavigationTransitionScope.current?.isRunning == true
    LaunchedEffect(headerReturn, entryNavigationRunning) {
        if (headerReturn != null && headerReturn.canLand(entryNavigationRunning)) {
            // 容器本身已完成单段连续落位，直接消费返回事件，不再在落位后追加二次按压回弹。
            headerReturn.consumeWhenLanded(navigationRunning = false)
        }
    }

    Column(Modifier.fillMaxWidth().background(surface).padding(top = statusBarHeight)) {
        // 只在测量阶段读取滚动偏移，搜索行收起时由自己的窗口裁剪，状态栏始终保持实色。
        Row(
            Modifier.fillMaxWidth().clipToBounds().layout { measurable, constraints ->
                val row = measurable.measure(constraints)
                val offset = headerOffsetProvider().roundToInt().coerceIn(-row.height, 0)
                layout(row.width, row.height + offset) {
                    if (row.height + offset > 0) row.placeRelative(0, offset)
                }
            }.height(HomeSearchRowHeight).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).appActionClickable(onClick = openAvatar), contentAlignment = Alignment.Center) {
                Box(Modifier.size(resolveHomeTopAvatarInnerSize()).then(avatarAnchor)) {
                    HomeTopAvatarContent(user, CircleShape, field)
                }
            }
            Box(
                Modifier.weight(1f).fillMaxHeight().padding(horizontal = 4.dp)
                    .appActionClickable(onClick = openSearch),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.fillMaxWidth().height(34.dp).then(searchAnchor)
                        .background(surface, CircleShape)
                        .border(1.dp, muted.copy(alpha = 0.65f), CircleShape).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppIcon(imageVector = resolveAppSearchIcon(), contentDescription = null, tint = muted, modifier = Modifier.size(19.dp))
                    Text(
                        if (searchTarget == BiliPaiNavKey.LiveSearch) "搜索直播" else "搜索视频、UP 主",
                        color = muted, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.size(44.dp).appActionClickable(onClick = openTopRightAction), contentAlignment = Alignment.Center) {
                AppIcon(
                    imageVector = topRightActionIcon, contentDescription = topRightActionContentDescription,
                    modifier = Modifier.size(23.dp).then(topRightActionSourceModifier), tint = text,
                )
                if (topRightUnreadBadge != null) {
                    HomeTopUnreadBadge(topRightUnreadBadge, topRightUnreadBadgeLayout, surface, Modifier.align(Alignment.TopEnd))
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(HomeCategoryRowHeight)) {
            val state = rememberLazyListState()
            val minWidth = 54.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val itemWidth = maxOf(minWidth, maxWidth / topCategories.size.coerceAtLeast(1))
            LaunchedEffect(categoryIndex, itemWidth, topCategories) {
                if (categoryIndex !in topCategories.indices) return@LaunchedEffect
                val layout = state.layoutInfo
                val tab = layout.visibleItemsInfo.firstOrNull { it.index == categoryIndex }
                if (tab == null || tab.offset < 0 || tab.offset + tab.size > layout.viewportEndOffset) {
                    state.scrollToItem(categoryIndex, -layout.viewportEndOffset / 3)
                }
            }
            LazyRow(Modifier.fillMaxSize(), state = state) {
                items(topCategories.size) { index ->
                    val active = categoryIndex == index
                    Box(
                        Modifier.width(itemWidth).fillMaxHeight().semantics { selected = active }
                            .appActionClickable(role = Role.Tab, onClick = {
                                if (active) onCategoryReselected() else onCategorySelected(index)
                            }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(topCategories[index], color = if (active) Accent else text, fontSize = 15.sp,
                            lineHeight = 20.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (active) Box(Modifier.align(Alignment.BottomCenter).width(22.dp).height(3.dp).background(Accent, CircleShape))
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(0.5.dp).background(divider))
        }
    }
}
