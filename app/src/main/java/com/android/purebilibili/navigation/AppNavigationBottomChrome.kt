package com.android.purebilibili.navigation

import android.content.Context
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.android.purebilibili.core.store.AccountSessionSnapshot
import com.android.purebilibili.core.store.AccountSessionStore
import com.android.purebilibili.core.ui.transition.resolveVideoCardTransitionChromeReveal
import com.android.purebilibili.core.ui.transition.videoCardTransitionChromeReveal
import com.android.purebilibili.feature.dynamic.DynamicScrollRequest
import com.android.purebilibili.feature.home.HomeScrollRequest
import com.android.purebilibili.feature.home.HomeViewModel
import com.android.purebilibili.feature.home.components.BottomNavItem
import com.android.purebilibili.feature.home.components.CompactBottomBar
import com.android.purebilibili.feature.profile.AccountSwitchDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.android.purebilibili.R
import com.android.purebilibili.core.ui.AppStatusPillBus

/**
 * 拆出侧栏账号切换弹层与底部导航/独立听视频横条宿主，降低 AppNavigation 巨型 Composable 的 DEX 指令规模。
 */
@Composable
internal fun AppNavigationSidebarAccountSwitchDialogHost(
    context: Context,
    coroutineScope: CoroutineScope,
    snapshot: AccountSessionSnapshot?,
    homeViewModel: HomeViewModel,
    onDismiss: () -> Unit,
    onAddAccount: () -> Unit,
    onSidebarSessionUpdated: () -> Unit,
    onAccountActivated: () -> Unit,
) {
    val activeAccountMid = snapshot?.activeAccountMid
    AccountSwitchDialog(
        accounts = snapshot?.accounts.orEmpty(),
        activeAccountMid = activeAccountMid,
        playbackAccountMid = snapshot?.playbackAccountMid,
        purposeAccountMids = snapshot?.purposeAccountMids,
        onSetPurpose = { purpose, mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val updated = AccountSessionStore.setPurposeAccountMid(context, purpose, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (updated) {
                        onAccountActivated()
                        com.android.purebilibili.data.repository.VideoRepository.clearVideoDetailCaches()
                        homeViewModel.refresh()
                        AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_acc_purpose_ok))
                    } else {
                        AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_acc_unavail))
                    }
                }
            }
        },
        onDismiss = onDismiss,
        onAddAccount = onAddAccount,
        onSwitch = { mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val switched = AccountSessionStore.activateAccount(context, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (!switched) {
                        AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_switch_err))
                        return@withContext
                    }
                    onAccountActivated()
                    homeViewModel.refresh()
                    onDismiss()
                    AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_switched_ok))
                }
            }
        },
        onSetPlayback = { mid ->
            coroutineScope.launch(Dispatchers.IO) {
                val updated = AccountSessionStore.setPlaybackAccountMid(context, mid)
                withContext(Dispatchers.Main.immediate) {
                    if (updated) {
                        onSidebarSessionUpdated()
                    } else {
                        AppStatusPillBus.showOrToast(
                            context,
                            context.getString(R.string.w15_nav_play_acc_unavail)
                        )
                    }
                }
            }
        },
        onRemove = { mid ->
            if (mid == activeAccountMid) {
                AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_switch_before_del))
            } else {
                coroutineScope.launch(Dispatchers.IO) {
                    val removed = AccountSessionStore.removeAccount(context, mid)
                    withContext(Dispatchers.Main.immediate) {
                        if (removed) {
                            onSidebarSessionUpdated()
                        } else {
                            AppStatusPillBus.showOrToast(context, context.getString(R.string.w15_nav_remove_acc_err))
                        }
                    }
                }
            }
        },
    )
}

@Composable
internal fun AppNavigationBottomBarDock(
    bottomBarAlignment: Modifier,
    companionFeedWidth: Dp?,
    companionSessionVisible: Boolean,
    companionContentWidth: Dp,
    companionPaneState: CompanionPaneState,
    driveBottomBarByProgress: Boolean,
    depthProgressProvider: () -> Float,
    currentBottomNavItem: BottomNavItem,
    onNavItemClick: (BottomNavItem) -> Unit,
    homeScrollChannel: Channel<HomeScrollRequest>,
    dynamicScrollChannel: Channel<DynamicScrollRequest>,
    visibleBottomBarItems: List<BottomNavItem>,
    dynamicUnreadDisplay: State<Int>,
) {
    val bottomBarModifier = Modifier
        .then(bottomBarAlignment)
        .zIndex(1f)
        .then(
            if (companionFeedWidth != null && companionSessionVisible) {
                // 双栏共用同一内容宽度；玻璃与原生底栏都留在列表面板内。
                Modifier.layout { measurable, constraints ->
                    val feedWidth = (companionContentWidth.roundToPx() *
                        companionPaneState.measuredFeedFraction(companionContentWidth.value))
                        .toInt().coerceAtMost(constraints.maxWidth)
                    val placeable = measurable.measure(
                        constraints.copy(minWidth = feedWidth, maxWidth = feedWidth),
                    )
                    layout(constraints.maxWidth, placeable.height) {
                        if (companionPaneState.mode != CompanionPaneMode.Video) {
                            placeable.placeRelative(
                                (constraints.maxWidth - companionContentWidth.roundToPx()).coerceAtLeast(0),
                                0,
                            )
                        }
                    }
                }
            } else {
                Modifier
            },
        )
        .then(
            if (driveBottomBarByProgress) {
                Modifier.videoCardTransitionChromeReveal(
                    revealProvider = {
                        resolveVideoCardTransitionChromeReveal(depthProgressProvider())
                    },
                    slideDown = true,
                )
            } else {
                Modifier
            },
        )

    CompactBottomBar(
        modifier = bottomBarModifier,
        currentItem = currentBottomNavItem,
        visibleItems = visibleBottomBarItems,
        dynamicUnreadCount = dynamicUnreadDisplay.value,
        interactive = !driveBottomBarByProgress,
        onItemClick = onNavItemClick,
        onHomeDoubleTap = {
            homeScrollChannel.trySend(HomeScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
        },
        onDynamicDoubleTap = {
            dynamicScrollChannel.trySend(DynamicScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
        },
    )
}
