package com.android.purebilibili.feature.video.screen

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.ui.LocalVisualWorkAllowed
import com.android.purebilibili.core.ui.LocalVideoDetailNavigationTransitionScope
import com.android.purebilibili.data.model.response.BgmInfo
import com.android.purebilibili.feature.video.LocalVideoDetailEntryCover
import com.android.purebilibili.feature.video.rememberVideoDetailEntryCover
import com.android.purebilibili.feature.video.player.MiniPlayerManager
import com.android.purebilibili.feature.video.state.shouldReuseMiniPlayerAtEntry
import com.android.purebilibili.feature.video.ui.components.LocalPlayerPipEntryAction
import com.android.purebilibili.feature.video.ui.components.resolvePlayerPipEntryAction
import com.android.purebilibili.feature.video.viewmodel.VideoPlaybackViewModel

/**
 * Navigation-facing video detail entry point.
 *
 * ViewModel acquisition and the public route contract stay here; screen orchestration lives in
 * [VideoDetailScreenStateHolder], while transition and platform behavior have dedicated owners.
 */
@Composable
internal fun VideoDetailScreen(
    bvid: String,
    cid: Long = 0L,
    coverUrl: String = "",
    title: String = "",
    startInFullscreen: Boolean = false,
    autoEnterPortraitFromRoute: Boolean = false,
    initialVerticalFromRoute: Boolean = false,
    directPortraitEntryFromRoute: Boolean = false,
    resumePositionMsFromRoute: Long = 0L,
    linkStartPositionMs: Long? = null,
    suppressPortraitAutoEnter: Boolean = false,
    openCommentRootRpidFromRoute: Long = 0L,
    openCommentTargetRpidFromRoute: Long = 0L,
    sourceRouteForSharedElement: String? = null,
    keepLoadedContentForBackPreview: Boolean = false,
    bindLivePlayerForBackPreview: Boolean = keepLoadedContentForBackPreview,
    predictiveBackCancelRecoveryGeneration: Int = 0,
    isReturningFromDetail: Boolean = false,
    isQuickReturningFromDetail: Boolean = false,
    onMarkReturningFromDetail: () -> Unit = {},
    onClearReturningFromDetail: () -> Unit = {},
    transitionEnabled: Boolean = false,
    transitionEnterDurationMillis: Int = 320,
    onBack: () -> Unit,
    onHomeClick: () -> Unit = onBack,
    onNavigateToSearch: () -> Unit = {},
    onSearchKeywordClick: (String) -> Unit = {},
    onOpenBilibiliLink: ((String) -> Unit)? = null,
    onRedirectToBangumi: ((String) -> Unit)? = onOpenBilibiliLink,
    onVideoClick: (bvid: String, options: android.os.Bundle?, onCommitted: () -> Unit) -> Unit,
    onReplaceVideoDetail: (String, Long, String, Long) -> Boolean = { _, _, _, _ -> false },
    onUpClick: (Long) -> Unit = {},
    onUpClickWithVideo: ((Long, String) -> Unit)? = null,
    miniPlayerManager: MiniPlayerManager? = null,
    isInPipMode: Boolean = false,
    isVisible: Boolean = true,
    isPlaybackSessionActive: Boolean = isVisible,
    isOrientationOwner: Boolean = isVisible && !keepLoadedContentForBackPreview,
    onImmersivePlaybackChanged: (Boolean) -> Unit = {},
    onPlaybackIdentityChanged: (String, Long) -> Unit = { _, _ -> },
    onBgmClick: (BgmInfo) -> Unit = {},
    sourceClickNs: Long? = null,
) {
    val context = LocalContext.current
    val reuseAtEntry = remember(context, bvid, cid) {
        val manager = miniPlayerManager ?: MiniPlayerManager.getInstance(context)
        shouldReuseMiniPlayerAtEntry(
            isMiniPlayerActive = manager.isActive,
            miniPlayerBvid = manager.currentBvid,
            miniPlayerCid = manager.currentCid,
            hasMiniPlayerInstance = manager.player != null,
            requestBvid = bvid,
            requestCid = cid,
        )
    }
    val entryStartMs = remember(bvid, cid) { android.os.SystemClock.elapsedRealtime() }
    val horizontalAdaptationEnabled = rememberVideoDetailHorizontalAdaptation(context)
    val appOrientationPolicy = com.android.purebilibili.core.util.LocalAppOrientationPolicy.current
    val effectiveHorizontalAdaptation =
        com.android.purebilibili.core.util.resolveEffectiveHorizontalAdaptationEnabled(
            horizontalAdaptationEnabled = horizontalAdaptationEnabled.value,
            appOrientationPolicy = appOrientationPolicy,
        )
    val openingSeed = com.android.purebilibili.feature.video.LocalVideoDetailOpeningSeed.current
    val directPlayback = remember(bvid) {
        !transitionEnabled && !directPortraitEntryFromRoute && !startInFullscreen &&
            !isInPipMode && !reuseAtEntry && SettingsManager.getClickToPlaySync(context)
    }
    val entryCover = rememberVideoDetailEntryCover(
        bvid, sourceClickNs ?: openingSeed?.takeIf { it.bvid == bvid }?.clickNs,
        directPlayback = directPlayback,
    )
    // 转场期间只保留轻量布局。播放器、元数据在上方并行准备，避免预热命中时
    // 在滑动中途同步挂载完整详情页和视频 Surface。自动播放仍跳过封面请求。
    val navigation = LocalVideoDetailNavigationTransitionScope.current
    val deferScreen = remember {
        navigation != null && !transitionEnabled && (directPlayback || !sourceRouteForSharedElement.isNullOrBlank()) &&
            !reuseAtEntry && !isReturningFromDetail && !keepLoadedContentForBackPreview &&
            !startInFullscreen && !isInPipMode && !directPortraitEntryFromRoute
    }
    val ready = rememberVideoDetailEntryTransitionFinished(
        deferLoad = deferScreen && navigation != null && !isInPipMode,
        sharedTransitionScope = null,
        animatedVisibilityScope = null,
        fallbackDurationMillis = transitionEnterDurationMillis,
        navigationTransitionScope = navigation,
    )
    val viewModel: VideoPlaybackViewModel = viewModel()
    // 入场只预备当前路由的媒体，不提前挂载评论、推荐或视频 Surface。
    // 详情接管同一实例和进行中的请求，起播仍由页面的播放许可控制。
    val earlyEntry = deferScreen && directPlayback && !ready && isPlaybackSessionActive &&
        isVisible && !isReturningFromDetail && !keepLoadedContentForBackPreview && bvid.startsWith("BV")
    val pendingState = rememberVideoDetailEntryPlayer(
        context = context,
        bvid = bvid,
        cid = cid,
        reuseAtEntry = reuseAtEntry,
        canPrepare = isVisible || isPlaybackSessionActive,
        prebuffer = if (!earlyEntry) null else { player ->
            viewModel.initWithContext(context.applicationContext)
            viewModel.setPlaybackStartAllowed(false)
            viewModel.setRelatedPublicationAllowed(false)
            player.playWhenReady = false
            viewModel.attachPlayer(player)
            viewModel.setPlaybackPreparationAllowed(true)
            android.util.Log.i("PaiPreload", "entryPrepare entryMs=" +
                (android.os.SystemClock.elapsedRealtime() - entryStartMs))
            viewModel.loadVideo(
                bvid = bvid, cid = cid, autoPlay = true,
                fallbackResumePositionMs = resumePositionMsFromRoute,
                linkStartPositionMs = linkStartPositionMs,
                entryClickNs = entryCover.takeLoadClickNs(),
            )
        },
        onAbandon = viewModel::abandonEntryPreparation,
    )
    val pending = if (ready) pendingState.value else null
    if (!reuseAtEntry && pending == null) {
        VideoDetailOpeningPreview(
            entryCover = entryCover,
            coverUrl = coverUrl,
            isVertical = initialVerticalFromRoute,
            fullscreen = startInFullscreen || isInPipMode || (
                !suppressPortraitAutoEnter && shouldStartInPortraitFullscreenFromRouteHint(
                    autoEnterPortraitFromRoute = autoEnterPortraitFromRoute,
                    initialVerticalFromRoute = initialVerticalFromRoute,
                    directPortraitEntryFromRoute = directPortraitEntryFromRoute,
                )
            ),
            horizontalAdaptationEnabled = effectiveHorizontalAdaptation,
            directPortraitEntry = directPortraitEntryFromRoute,
        )
        return
    }

    if (deferScreen) {
        androidx.compose.runtime.LaunchedEffect(entryCover) {
            val elapsed = android.os.SystemClock.elapsedRealtime() - entryStartMs
            android.util.Log.i("PaiPreload", "detailMounted entryMs=$elapsed")
        }
    }
    val miniPlayerMode by remember(context) {
        SettingsManager.getMiniPlayerMode(context)
    }.collectAsStateWithLifecycle(
        initialValue = remember(context) { SettingsManager.getMiniPlayerModeSync(context) }
    )
    val systemPipSupported = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    val pipEntryAction = remember(miniPlayerMode, systemPipSupported) {
        resolvePlayerPipEntryAction(
            mode = miniPlayerMode,
            systemPipSupported = systemPipSupported,
        )
    }
    val takePreparedPlayer = remember(pending) { pending?.let { it::take } }
    val visualWorkAllowed = LocalVisualWorkAllowed.current && isVisible && !keepLoadedContentForBackPreview
    CompositionLocalProvider(
        com.android.purebilibili.feature.video.ui.components.LocalCommentEmojiRequest provides remember(bvid) { androidx.compose.runtime.mutableStateOf(false) },
        LocalVideoDetailEntryCover provides entryCover,
        LocalPlayerPipEntryAction provides pipEntryAction,
        LocalVisualWorkAllowed provides visualWorkAllowed,
    ) {
        ProvideVideoUiWork(viewModel) {
            VideoDetailScreenStateHolder(
                takePreparedPlayer = takePreparedPlayer,
                horizontalAdaptationEnabled = horizontalAdaptationEnabled,
                bvid = bvid,
                cid = cid,
                coverUrl = coverUrl,
                title = title,
                startInFullscreen = startInFullscreen,
                autoEnterPortraitFromRoute = autoEnterPortraitFromRoute,
                initialVerticalFromRoute = initialVerticalFromRoute,
                directPortraitEntryFromRoute = directPortraitEntryFromRoute,
                resumePositionMsFromRoute = resumePositionMsFromRoute,
                linkStartPositionMs = linkStartPositionMs,
                suppressPortraitAutoEnter = suppressPortraitAutoEnter,
                openCommentRootRpidFromRoute = openCommentRootRpidFromRoute,
                openCommentTargetRpidFromRoute = openCommentTargetRpidFromRoute,
                sourceRouteForSharedElement = sourceRouteForSharedElement,
                keepLoadedContentForBackPreview = keepLoadedContentForBackPreview,
                bindLivePlayerForBackPreview = bindLivePlayerForBackPreview,
                predictiveBackCancelRecoveryGeneration = predictiveBackCancelRecoveryGeneration,
                isReturningFromDetail = isReturningFromDetail,
                isQuickReturningFromDetail = isQuickReturningFromDetail,
                onMarkReturningFromDetail = onMarkReturningFromDetail,
                onClearReturningFromDetail = onClearReturningFromDetail,
                transitionEnabled = transitionEnabled,
                transitionEnterDurationMillis = transitionEnterDurationMillis,
                onBack = onBack,
                onHomeClick = onHomeClick,
                onNavigateToSearch = onNavigateToSearch,
                onSearchKeywordClick = onSearchKeywordClick,
                onOpenBilibiliLink = onOpenBilibiliLink,
                onRedirectToBangumi = onRedirectToBangumi,
                onVideoClick = onVideoClick,
                onReplaceVideoDetail = onReplaceVideoDetail,
                onUpClick = onUpClick,
                onUpClickWithVideo = onUpClickWithVideo,
                miniPlayerManager = miniPlayerManager,
                isInPipMode = isInPipMode,
                isVisible = isVisible,
                isPlaybackSessionActive = isPlaybackSessionActive,
                isOrientationOwner = isOrientationOwner,
                onImmersivePlaybackChanged = onImmersivePlaybackChanged,
                onPlaybackIdentityChanged = onPlaybackIdentityChanged,
                viewModel = viewModel,
                onBgmClick = onBgmClick,
            )
        }
    }

    // 小窗在后台构造期间变为可复用时，播放器侧优先接管小窗实例。
    if (pending?.isAvailable == true) SideEffect { pending.dispose() }
}
