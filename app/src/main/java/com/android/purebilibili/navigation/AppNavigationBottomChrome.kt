package com.android.purebilibili.navigation

import android.content.Context
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.store.AccountSessionSnapshot
import com.android.purebilibili.core.store.AccountSessionStore
import com.android.purebilibili.core.store.HomeSettings
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.store.navigation.PhoneDockPlacement
import com.android.purebilibili.core.ui.LocalComponentMotionEnabled
import com.android.purebilibili.core.ui.LocalSystemReduceMotion
import com.android.purebilibili.core.ui.LocalVisualWorkAllowed
import com.android.purebilibili.core.ui.adaptive.MotionTier
import com.android.purebilibili.core.ui.blur.FloatingChromeBackdropDemand
import com.android.purebilibili.core.ui.motion.AppMotionTokens
import com.android.purebilibili.core.ui.transition.resolveVideoCardTransitionChromeReveal
import com.android.purebilibili.core.ui.transition.videoCardTransitionChromeReveal
import com.android.purebilibili.feature.dynamic.DynamicScrollRequest
import com.android.purebilibili.feature.home.HomeScrollRequest
import com.android.purebilibili.feature.home.HomeViewModel
import com.android.purebilibili.core.ui.foldable.foldableHingeDockParallax
import com.android.purebilibili.feature.home.components.BottomBarMatchedDockEdge
import com.android.purebilibili.feature.home.components.BottomBarMatchedDockVisibility
import com.android.purebilibili.feature.home.components.BottomBarUiSkinDecoration
import com.android.purebilibili.feature.home.components.BottomNavItem
import com.android.purebilibili.feature.home.components.FrostedBottomBar
import com.android.purebilibili.feature.home.components.LinkedDockPhase
import com.android.purebilibili.feature.home.components.LiquidGlassRenderConfig
import com.android.purebilibili.feature.home.components.LocalSideDockSearchAnchor
import com.android.purebilibili.feature.home.components.VerticalPhoneDockCompactSize
import com.android.purebilibili.feature.home.components.VerticalPhoneDockEdgePadding
import com.android.purebilibili.feature.home.components.verticalPhoneDockProtectedEdges
import com.android.purebilibili.feature.profile.AccountSwitchDialog
import com.android.purebilibili.navigation3.BiliPaiNavKey
import com.android.purebilibili.navigation3.legacyRouteToBiliPaiNavKey
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.Backdrop
import com.android.purebilibili.R
import androidx.compose.ui.res.stringResource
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
    context: Context,
    coroutineScope: CoroutineScope,
    bottomBarAlignment: Modifier,
    companionFeedWidth: Dp?,
    companionSessionVisible: Boolean,
    companionContentWidth: Dp,
    companionPaneState: CompanionPaneState,
    driveBottomBarByProgress: Boolean,
    depthProgressProvider: () -> Float,
    bottomBarVisibilityState: MutableTransitionState<Boolean>,
    isReturningFromDetail: Boolean,
    navMotionSpec: AppNavigationMotionSpec,
    finalBottomBarVisible: Boolean,
    isBottomBarBlurEnabled: Boolean,
    mainHazeState: HazeState?,
    bottomBarBackdrop: Backdrop?,
    liquidGlassRenderConfig: LiquidGlassRenderConfig,
    isBottomBarFloating: Boolean,
    phoneDockPlacement: PhoneDockPlacement,
    isBookPosture: Boolean,
    currentBottomNavItem: BottomNavItem,
    onNavItemClick: (BottomNavItem) -> Unit,
    homeScrollChannel: Channel<HomeScrollRequest>,
    dynamicScrollChannel: Channel<DynamicScrollRequest>,
    onSearchClick: () -> Unit,
    onSearchKeywordSubmit: (String) -> Unit,
    bottomBarSearchSuggestionEnabled: Boolean = false,
    bottomBarSearchLaunchKey: Int,
    bottomBarLabelMode: Int,
    visibleBottomBarItems: List<BottomNavItem>,
    bottomBarItemColors: Map<String, Int>,
    bottomBarItemLabels: Map<String, String>,
    dynamicUnreadDisplay: State<Int>,
    bottomBarHomeSettings: HomeSettings,
    isPagerTransitionRunning: Boolean,
    isFeedScrollInProgress: Boolean,
    collapseLinkedPlaybackDock: Boolean,
    mainBottomPagerState: MainBottomPagerState,
    bottomPagerDraggingProvider: () -> Boolean,
    bottomBarUiSkinDecoration: BottomBarUiSkinDecoration?,
    linkedDockPhase: LinkedDockPhase,
    onLinkedDockPhaseChange: (LinkedDockPhase) -> Unit,
    isTopLevelDestination: Boolean,
    isBottomBarSearchSelected: Boolean,
    canToggleSidebar: Boolean,
) {
    val usesFloatingDock = isBottomBarFloating || phoneDockPlacement != PhoneDockPlacement.Horizontal
    val alignHorizontalDockForBook = isBookPosture && phoneDockPlacement == PhoneDockPlacement.Horizontal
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
        .foldableHingeDockParallax(enabled = !driveBottomBarByProgress)

    Box(modifier = bottomBarModifier) {
        BottomBarMatchedDockVisibility(
            visibleState = bottomBarVisibilityState,
            edge = BottomBarMatchedDockEdge.BOTTOM,
            // 普通视频返回只保留滑入和淡入；玻璃与原生共用，其他显隐沿用默认缩放。
            animateScale = !isReturningFromDetail,
            animateEnter = true,
            enterFadeDurationMillis = navMotionSpec.slowFadeDurationMillis,
            exitFadeDurationMillis = navMotionSpec.fastFadeDurationMillis,
        ) {
            // The dock may remain mounted at zero reveal during a card handoff.
            // Gate visual sampling explicitly instead of relying on viewport bounds.
            CompositionLocalProvider(
                LocalVisualWorkAllowed provides (finalBottomBarVisible && !driveBottomBarByProgress),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val toggleSidebarAction: (() -> Unit)? = if (canToggleSidebar) {
                        {
                            coroutineScope.launch {
                                SettingsManager.setTabletUseSidebar(context, true)
                            }
                        }
                    } else {
                        null
                    }
                    if (usesFloatingDock) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (alignHorizontalDockForBook) {
                                        Modifier.padding(start = 24.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = if (alignHorizontalDockForBook) Alignment.CenterStart else Alignment.Center,
                        ) {
                            FrostedBottomBar(
                                currentItem = currentBottomNavItem,
                                onItemClick = onNavItemClick,
                                onHomeDoubleTap = {
                                    homeScrollChannel.trySend(HomeScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                                },
                                onDynamicDoubleTap = {
                                    dynamicScrollChannel.trySend(DynamicScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                                },
                                onSearchClick = onSearchClick,
                                onSearchKeywordSubmit = onSearchKeywordSubmit,
                                bottomBarSearchSuggestionEnabled = bottomBarSearchSuggestionEnabled,
                                searchLaunchKey = bottomBarSearchLaunchKey,
                                hazeState = if (isBottomBarBlurEnabled) mainHazeState else null,
                                isFloating = true,
                                phoneDockPlacement = phoneDockPlacement,
                                dockInteractive = finalBottomBarVisible && !driveBottomBarByProgress,
                                labelMode = bottomBarLabelMode,
                                visibleItems = visibleBottomBarItems,
                                itemColorIndices = bottomBarItemColors,
                                itemLabels = bottomBarItemLabels,
                                dynamicUnreadCount = dynamicUnreadDisplay.value,
                                homeSettings = bottomBarHomeSettings,
                                miuixBackdrop = bottomBarBackdrop,
                                motionTier = MotionTier.Normal,
                                isTransitionRunning = isPagerTransitionRunning,
                                // 底栏是独立的常驻材质层。栏目切换时保持液态玻璃渲染树，
                                // 避免先卸载折射效果、页面落定后再等待 backdrop 重新捕获。
                                forceLowBlurBudget = false,
                                isFeedScrollInProgress = isFeedScrollInProgress,
                                collapseLinkedDock = collapseLinkedPlaybackDock,
                                indicatorPositionProvider = mainBottomPagerState.indicatorPositionProvider,
                                isPagerScrollInProgressProvider = mainBottomPagerState.scrollInProgressProvider,
                                isPagerDraggingProvider = bottomPagerDraggingProvider,
                                pagerTargetPositionProvider = mainBottomPagerState.targetPositionProvider,
                                isPagerNavigatingProvider = mainBottomPagerState.programmaticNavigationProvider,
                                uiSkinDecoration = bottomBarUiSkinDecoration,
                                linkedDockPhase = linkedDockPhase,
                                onLinkedDockPhaseChange = onLinkedDockPhaseChange,
                                isTopLevelDestination = isTopLevelDestination,
                                isSearchSelected = isBottomBarSearchSelected,
                                onToggleSidebar = toggleSidebarAction,
                            )
                        }
                    } else {
                        FrostedBottomBar(
                            currentItem = currentBottomNavItem,
                            onItemClick = onNavItemClick,
                            onHomeDoubleTap = {
                                homeScrollChannel.trySend(HomeScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                            },
                            onDynamicDoubleTap = {
                                dynamicScrollChannel.trySend(DynamicScrollRequest.SCROLL_TO_TOP_AND_REFRESH)
                            },
                            onSearchClick = onSearchClick,
                            onSearchKeywordSubmit = onSearchKeywordSubmit,
                            bottomBarSearchSuggestionEnabled = bottomBarSearchSuggestionEnabled,
                            searchLaunchKey = bottomBarSearchLaunchKey,
                            hazeState = if (isBottomBarBlurEnabled) mainHazeState else null,
                            isFloating = false,
                            labelMode = bottomBarLabelMode,
                            visibleItems = visibleBottomBarItems,
                            itemColorIndices = bottomBarItemColors,
                            itemLabels = bottomBarItemLabels,
                            dynamicUnreadCount = dynamicUnreadDisplay.value,
                            homeSettings = bottomBarHomeSettings,
                            miuixBackdrop = bottomBarBackdrop,
                            motionTier = MotionTier.Normal,
                            isTransitionRunning = isPagerTransitionRunning,
                            // 固定底栏同样保持材质连续，切页预算只作用于页面内容。
                            forceLowBlurBudget = false,
                            isFeedScrollInProgress = isFeedScrollInProgress,
                            collapseLinkedDock = collapseLinkedPlaybackDock,
                            indicatorPositionProvider = mainBottomPagerState.indicatorPositionProvider,
                            isPagerScrollInProgressProvider = mainBottomPagerState.scrollInProgressProvider,
                            isPagerDraggingProvider = bottomPagerDraggingProvider,
                            pagerTargetPositionProvider = mainBottomPagerState.targetPositionProvider,
                            isPagerNavigatingProvider = mainBottomPagerState.programmaticNavigationProvider,
                            uiSkinDecoration = bottomBarUiSkinDecoration,
                            linkedDockPhase = linkedDockPhase,
                            onLinkedDockPhaseChange = onLinkedDockPhaseChange,
                            isTopLevelDestination = isTopLevelDestination,
                            isSearchSelected = isBottomBarSearchSelected,
                            onToggleSidebar = toggleSidebarAction,
                        )
                    }
                }
            }
        }
    }
}
