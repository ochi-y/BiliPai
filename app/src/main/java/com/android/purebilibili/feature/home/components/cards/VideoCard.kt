package com.android.purebilibili.feature.home.components.cards

import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R
import com.android.purebilibili.core.ui.transition.NavigationReturnLandingStyle
import com.android.purebilibili.core.ui.common.copyPlainTextToClipboard
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.rememberAppDownloadIcon
import com.android.purebilibili.feature.download.BatchDownloadReportDialog
import com.android.purebilibili.feature.download.FeedBatchDownloadModalHost
import com.android.purebilibili.feature.download.FeedBatchDownloadReport
import com.android.purebilibili.feature.download.FeedDownloadVideo
import com.android.purebilibili.feature.download.summarizeBatchDownloadQueueResult
import com.android.purebilibili.feature.download.supportsBatchVideoDownload

import coil3.request.crossfade
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppText

import com.android.purebilibili.core.ui.AppSpacingTokens
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.components.AppDropdownMenu
import com.android.purebilibili.core.ui.components.AppDropdownMenuItem
import com.android.purebilibili.core.ui.components.AppSurface

import com.android.purebilibili.core.ui.MediaContrastPalette

import com.android.purebilibili.core.ui.components.appActionClickable
import com.android.purebilibili.core.ui.components.appActionWithFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.android.purebilibili.core.store.HomeWallpaperEffectMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.purebilibili.feature.home.LocalHomeCardCoverLoadingAllowed
import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import com.android.purebilibili.core.ui.components.LocalPageImageLoadingAllowed
import com.android.purebilibili.core.util.homeCoverDecodePolicy
import coil3.request.ImageRequest
import com.android.purebilibili.core.util.rememberHapticFeedback
import com.android.purebilibili.core.util.CardPositionManager
import com.android.purebilibili.core.ui.transition.videoCardSourceBoundsInRoot
import com.android.purebilibili.core.ui.transition.VideoCardSourceChromeSnapshot
import com.android.purebilibili.core.ui.transition.VideoCardSourceCoverPresentation
import com.android.purebilibili.core.ui.transition.VideoCardSourceLayout
import com.android.purebilibili.data.model.resolveVideoCardStatsTexts
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.core.store.HomeCardBadgeEffectMode
import com.android.purebilibili.core.store.HomeCardInfoGlassMode
import com.android.purebilibili.core.store.HomeDurationStyle
import com.android.purebilibili.core.util.HapticType
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.ExperimentalSharedTransitionApi
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.feedContentTypography
import com.android.purebilibili.feature.home.HomeCoverRequestSpec
import com.android.purebilibili.feature.home.resolveHomeCoverImageSource
import com.android.purebilibili.core.ui.ContainerLevel
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick as semanticClick
import androidx.compose.material.icons.outlined.OpenInNew
import com.android.purebilibili.core.ui.adaptive.MotionTier
import com.android.purebilibili.core.ui.adaptive.adaptiveExternalTextDragSource
import com.android.purebilibili.core.ui.adaptive.buildVideoDragShareText
import com.android.purebilibili.core.ui.adaptive.onSecondaryClick
import com.android.purebilibili.core.util.LocalAppWindowAdaptiveInfo
import com.android.purebilibili.feature.video.VideoActivityLauncher
import com.android.purebilibili.core.ui.components.UpBadgeName
import com.android.purebilibili.core.ui.transition.LocalVideoCardSharedElementSourceRoute
import kotlinx.coroutines.launch
import com.android.purebilibili.core.ui.transition.videoCardSourceAnchor
import com.android.purebilibili.core.ui.transition.resolveVideoSharedCoverCacheKey
import com.android.purebilibili.core.player.PlaybackProgressManager

import com.android.purebilibili.core.ui.AppStatusPillAction
import com.android.purebilibili.core.ui.AppStatusPillBus
import com.android.purebilibili.core.ui.AppDialogAction
import com.android.purebilibili.core.ui.AppDialogActionTone

private val VideoCardCoverScrimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        MediaContrastPalette.Scrim.copy(alpha = 0.3f),
        MediaContrastPalette.Scrim.copy(alpha = 0.78f),
    )
)

internal fun resolveVideoCardMenuOffset(
    rootBoundsInRoot: androidx.compose.ui.geometry.Rect?,
    anchorBoundsInRoot: androidx.compose.ui.geometry.Rect?,
    density: Float,
    pressOffsetInAnchorPx: Offset? = null
): DpOffset {
    if (rootBoundsInRoot == null || anchorBoundsInRoot == null || density <= 0f) {
        return DpOffset.Zero
    }

    val anchorPointInRoot = if (pressOffsetInAnchorPx != null) {
        Offset(
            x = anchorBoundsInRoot.left + pressOffsetInAnchorPx.x,
            y = anchorBoundsInRoot.top + pressOffsetInAnchorPx.y
        )
    } else {
        Offset(
            x = anchorBoundsInRoot.left,
            y = anchorBoundsInRoot.bottom
        )
    }

    val localX = (anchorPointInRoot.x - rootBoundsInRoot.left).coerceAtLeast(0f)
    val localY = (anchorPointInRoot.y - rootBoundsInRoot.top).coerceAtLeast(0f)
    return DpOffset(
        x = (localX / density).dp,
        y = (localY / density).dp
    )
}

internal fun resolveVideoCardCoverCacheKey(
    video: VideoItem,
    useLowQualityCover: Boolean,
    requestSpec: HomeCoverRequestSpec? = null,
    rawCoverUrl: String = video.pic,
): String {
    val trimmedCoverUrl = rawCoverUrl.trim()
    val normalizedIdentity = video.bvid.trim().ifEmpty {
        trimmedCoverUrl.ifEmpty {
            "fallback_${video.id.coerceAtLeast(0L)}_${video.cid.coerceAtLeast(0L)}_${video.title.hashCode()}"
        }
    }
    val baseKey = resolveVideoSharedCoverCacheKey(normalizedIdentity, useLowQualityCover)
    // The same video may have distinct feed (e.g. pic_4_3) and archive cover assets.
    return when {
        requestSpec != null -> "$baseKey|$trimmedCoverUrl|${requestSpec.cacheKeySuffix}"
        trimmedCoverUrl.isNotEmpty() && trimmedCoverUrl != video.pic.trim() -> "$baseKey|$trimmedCoverUrl"
        else -> baseKey
    }
}

private data class VideoCardScreenMetrics(
    val widthPx: Float,
    val heightPx: Float,
    val density: Float
)

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun VideoCardDurationPublishRow(
    durationText: String,
    publishTimeText: String,
    emphasizePublishTime: Boolean,
    publishTimeColor: Color,
    topSpacing: Dp,
    singleLine: Boolean = false,
    modifier: Modifier = Modifier,
    reserveTextLine: Boolean = false,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val hasText = durationText.isNotBlank() || publishTimeText.isNotBlank()
    if (!hasText && trailingContent == null && !reserveTextLine) return
    val contentTypography = feedContentTypography()

    Spacer(modifier = Modifier.height(topSpacing))
    if (trailingContent != null) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacingTokens.ExtraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasText) {
                AppText(
                    text = listOf(publishTimeText, durationText).filter { it.isNotBlank() }.joinToString(" · "),
                    style = contentTypography.statistic,
                    color = publishTimeColor,
                    maxLines = if (singleLine) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            trailingContent()
        }
        return
    }
    if (singleLine) {
        AppText(
            text = listOf(publishTimeText, durationText).filter { it.isNotBlank() }.joinToString(" · "),
            modifier = modifier,
            style = contentTypography.statistic,
            color = publishTimeColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacingTokens.ExtraSmall + AppSpacingTokens.Micro),
        verticalArrangement = Arrangement.spacedBy(AppSpacingTokens.Micro)
    ) {
        if (publishTimeText.isNotBlank()) {
            VideoCardPublishTime(
                text = publishTimeText,
                emphasized = emphasizePublishTime,
                color = publishTimeColor,
                modifier = Modifier.wrapContentWidth(),
            )
        }

        if (durationText.isNotBlank()) {
            AppText(
                text = durationText,
                color = AppContentColors.secondaryText(),
                style = contentTypography.statistic.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
        }
    }
}

@Composable
private fun VideoCardPublishTime(
    text: String,
    emphasized: Boolean,
    color: Color,
    modifier: Modifier,
) {
    val contentTypography = feedContentTypography()
    if (emphasized) {
        AppSurface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
            shape = AppShapes.container(ContainerLevel.Pill),
            modifier = modifier
        ) {
            AppText(
                text = text,
                style = contentTypography.statistic.copy(fontWeight = FontWeight.Medium),
                color = color.copy(alpha = 0.92f),
                softWrap = true,
                overflow = TextOverflow.Visible,
                modifier = Modifier.padding(horizontal = AppSpacingTokens.Small, vertical = AppSpacingTokens.ExtraSmall - AppSpacingTokens.Micro / 2)
            )
        }
    } else {
        AppText(
            text = text,
            style = contentTypography.statistic,
            color = color,
            softWrap = true,
            overflow = TextOverflow.Visible,
            modifier = modifier
        )
    }
}

@Immutable
internal data class VideoCardStyleConfig(
    val animationEnabled: Boolean = true,
    val motionTier: MotionTier = MotionTier.Normal,
    val transitionEnabled: Boolean = false,
    val sharedElementSourceRoute: String? = null,
    val isReturningFromVideoDetail: Boolean = false,
    val isQuickReturningFromVideoDetail: Boolean = false,
    val scrollLiteModeEnabled: Boolean = false,
    val showPublishTime: Boolean = false,
    val replaceOwnerWithPublishTime: Boolean = false,
    val isDataSaverActive: Boolean = false,
    val preferLowQualityCover: Boolean = false,
    val coverRequestSpec: HomeCoverRequestSpec? = null,
    val glassEnabled: Boolean = true,
    val blurEnabled: Boolean = true,
    val compactStatsOnCover: Boolean = false,
    val showCoverGlassBadges: Boolean = false,
    val showInfoGlassBadges: Boolean = false,
    val badgeEffectMode: HomeCardBadgeEffectMode = HomeCardBadgeEffectMode.OFF,
    val infoGlassMode: HomeCardInfoGlassMode = HomeCardInfoGlassMode.OFF,
    val wallpaperTintEnabled: Boolean = false,
    val wallpaperEffectMode: HomeWallpaperEffectMode = HomeWallpaperEffectMode.SOFT_BLUR,
    val showUpBadge: Boolean? = null,
    val showUpAvatar: Boolean? = null,
    val homeDurationStyle: HomeDurationStyle = HomeDurationStyle.OUTSIDE_COVER,
    val coverAspectRatio: Float = 16f / 9f,
    val compactMetadata: Boolean = true,
    val titleMinLines: Int = 2,
    val titleMaxLines: Int = 2,
    val regularGridMetadata: Boolean = false,
    val compactCornerFooter: Boolean = false,
    val bottomAlignedMetadata: Boolean = false,
    val showOnlineCount: Boolean = false,
    val dismissMenuText: String = com.android.purebilibili.feature.home.w11HomeStr(R.string.w11_not_interested, "不感兴趣"),
    val singleColumn: Boolean = false,
    val cardWidthDp: Float? = null,
    val cardCornerRadiusDp: Int? = null,
    val homeGrid: Boolean = false,
)

/**
 *  官方 B 站风格视频卡片
 * 采用与 Bilibili 官方 App 一致的设计：
 * - 封面比例由首页卡片样式统一配置
 * - 左下角：播放量 + 弹幕数
 * - 右下角：时长
 * - 标题：2行
 * - 底部：「已关注」标签 + UP主名称
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun ElegantVideoCard(
    video: VideoItem,
    index: Int,
    refreshKey: Long = 0L,
    isFollowing: Boolean = false,  //  是否已关注该 UP 主
    animationEnabled: Boolean = true,   //  卡片进场动画开关
    motionTier: MotionTier = MotionTier.Normal,
    transitionEnabled: Boolean = false, //  卡片过渡动画开关
    sharedElementSourceRoute: String? = null,
    isReturningFromVideoDetail: Boolean = false,
    isQuickReturningFromVideoDetail: Boolean = false,
    scrollLiteModeEnabled: Boolean = false,
    showPublishTime: Boolean = false,   //  是否显示发布时间（搜索结果用）
    isDataSaverActive: Boolean = false, // 🚀 [性能优化] 从父级传入，避免每个卡片重复计算
    preferLowQualityCover: Boolean = false,
    coverRequestSpec: HomeCoverRequestSpec? = null,
    glassEnabled: Boolean = true,
    blurEnabled: Boolean = true,
    compactStatsOnCover: Boolean = false, // 播放/弹幕默认位于信息区
    showCoverGlassBadges: Boolean = false,
    showInfoGlassBadges: Boolean = false,
    badgeEffectMode: HomeCardBadgeEffectMode = HomeCardBadgeEffectMode.OFF,
    infoGlassMode: HomeCardInfoGlassMode = HomeCardInfoGlassMode.OFF,
    wallpaperTintEnabled: Boolean = false,
    wallpaperEffectMode: HomeWallpaperEffectMode = HomeWallpaperEffectMode.SOFT_BLUR,
    showUpBadge: Boolean? = null,
    showUpAvatar: Boolean? = null,
    homeDurationStyle: HomeDurationStyle = HomeDurationStyle.OUTSIDE_COVER,
    // All video cards follow the selected ratio; callers can explicitly override artwork geometry.
    coverAspectRatio: Float = com.android.purebilibili.core.ui.videoCardCoverAspectRatio(),
    compactMetadata: Boolean = true,
    titleMinLines: Int = 2,
    titleMaxLines: Int = 2,
    // Home's regular grid bounds metadata to rows; other lists retain wrapping metadata.
    regularGridMetadata: Boolean = false,
    compactCornerFooter: Boolean = false,
    // Only equal-height rows should consume spare height; carousels remain content-sized.
    bottomAlignedMetadata: Boolean = false,
    highlightedTitle: AnnotatedString? = null,
    showOnlineCount: Boolean = false,
    upFollowerCount: Int? = null,
    upVideoCount: Int? = null,
    onDismiss: (() -> Unit)? = null,    //  [新增] 删除/过滤回调（长按触发）
    onWatchLater: (() -> Unit)? = null,  //  [新增] 稍后再看回调
    onUnfavorite: (() -> Unit)? = null,  //  [新增] 取消收藏回调
    dismissMenuText: String = stringResource(R.string.w8h_not_interested), //  [新增] 自定义长按菜单删除文案
    onLongClick: ((VideoItem) -> Unit)? = null, // [Feature] Long Press Preview
    onUpClick: ((Long) -> Unit)? = null,
    singleColumn: Boolean = false,
    cardWidthDp: Float? = null,
    modifier: Modifier = Modifier,
    onClick: (String, Long) -> Unit
) {
    ElegantVideoCard(
        video = video,
        index = index,
        styleConfig = VideoCardStyleConfig(
            animationEnabled = animationEnabled,
            motionTier = motionTier,
            transitionEnabled = transitionEnabled,
            sharedElementSourceRoute = sharedElementSourceRoute,
            isReturningFromVideoDetail = isReturningFromVideoDetail,
            isQuickReturningFromVideoDetail = isQuickReturningFromVideoDetail,
            scrollLiteModeEnabled = scrollLiteModeEnabled,
            showPublishTime = showPublishTime,
            isDataSaverActive = isDataSaverActive,
            preferLowQualityCover = preferLowQualityCover,
            coverRequestSpec = coverRequestSpec,
            glassEnabled = glassEnabled,
            blurEnabled = blurEnabled,
            compactStatsOnCover = compactStatsOnCover,
            showCoverGlassBadges = showCoverGlassBadges,
            showInfoGlassBadges = showInfoGlassBadges,
            badgeEffectMode = badgeEffectMode,
            infoGlassMode = infoGlassMode,
            wallpaperTintEnabled = wallpaperTintEnabled,
            wallpaperEffectMode = wallpaperEffectMode,
            showUpBadge = showUpBadge,
            showUpAvatar = showUpAvatar,
            homeDurationStyle = homeDurationStyle,
            coverAspectRatio = coverAspectRatio,
            compactMetadata = compactMetadata,
            titleMinLines = titleMinLines,
            titleMaxLines = titleMaxLines,
            regularGridMetadata = regularGridMetadata,
            compactCornerFooter = compactCornerFooter,
            bottomAlignedMetadata = bottomAlignedMetadata,
            showOnlineCount = showOnlineCount,
            dismissMenuText = dismissMenuText,
            singleColumn = singleColumn,
            cardWidthDp = cardWidthDp,
        ),
        refreshKey = refreshKey,
        isFollowing = isFollowing,
        highlightedTitle = highlightedTitle,
        upFollowerCount = upFollowerCount,
        upVideoCount = upVideoCount,
        onDismiss = onDismiss,
        onWatchLater = onWatchLater,
        onUnfavorite = onUnfavorite,
        onLongClick = onLongClick,
        onUpClick = onUpClick,
        modifier = modifier,
        onClick = onClick,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun ElegantVideoCard(
    video: VideoItem,
    index: Int,
    styleConfig: VideoCardStyleConfig,
    refreshKey: Long = 0L,
    isFollowing: Boolean = false,
    highlightedTitle: AnnotatedString? = null,
    upFollowerCount: Int? = null,
    upVideoCount: Int? = null,
    onDismiss: (() -> Unit)? = null,
    onWatchLater: (() -> Unit)? = null,
    onUnfavorite: (() -> Unit)? = null,
    onLongClick: ((VideoItem) -> Unit)? = null,
    onUpClick: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: (String, Long) -> Unit,
) {
    val isLongPressEnabled = com.android.purebilibili.core.ui.LocalVideoCardLongPressEnabled.current
    // 单列窗口菜单与网格下拉菜单共用操作及对话框。
    val context = LocalContext.current
    var showBlockDialog by remember(video.bvid) { mutableStateOf(false) }
    var pendingDownloadVideos by remember(video.bvid) { mutableStateOf<List<FeedDownloadVideo>?>(null) }
    var pendingDownloadReport by remember(video.bvid) { mutableStateOf<FeedBatchDownloadReport?>(null) }
    val downloadVideo = { pendingDownloadVideos = listOf(FeedDownloadVideo(video.bvid, video.title)) }
    val openBlockDialog = { showBlockDialog = true }
    VideoCardActionDialogs(
        video = video,
        showBlockDialog = showBlockDialog,
        pendingDownloadVideos = pendingDownloadVideos,
        pendingDownloadReport = pendingDownloadReport,
        onDismissBlock = { showBlockDialog = false },
        onDismissDownload = { pendingDownloadVideos = null },
        onDownloadReport = { pendingDownloadReport = it },
        onDismissDownloadReport = { pendingDownloadReport = null },
    )

    val isCompanionActive = com.android.purebilibili.feature.video.screen.isCompanionActiveVideoCard(
        activeBvid = com.android.purebilibili.feature.video.screen.LocalCompanionActiveVideoBvid.current,
        cardBvid = video.bvid,
    )
    if (styleConfig.singleColumn) {
        val activeBorderColor = if (isCompanionActive) {
            AppContentColors.selectionAccent(com.android.purebilibili.core.ui.LocalAppThemeConfig.current.liquidGlassEnabled)
        } else null
        val singleColumnCorner = styleConfig.cardCornerRadiusDp?.dp ?: AppShapes.containerCornerDp(ContainerLevel.Card)
        SingleColumnVideoCard(
            video = video,
            styleConfig = styleConfig,
            modifier = if (activeBorderColor != null) {
                modifier.border(2.dp, activeBorderColor, androidx.compose.foundation.shape.RoundedCornerShape(singleColumnCorner))
            } else modifier,
            isFollowing = isFollowing,
            highlightedTitle = highlightedTitle,
            isLongPressEnabled = isLongPressEnabled,
            onLongClick = onLongClick,
            onClick = onClick,
            onUpClick = onUpClick,
            onDismiss = onDismiss,
            onWatchLater = onWatchLater,
            onUnfavorite = onUnfavorite,
            onDownloadVideo = downloadVideo,
            onBlockAuthor = openBlockDialog,
        )
        return
    }
    val haptic = rememberHapticFeedback(com.android.purebilibili.core.ui.AppHapticScene.MENUS)
    val longPressHaptic = rememberHapticFeedback(com.android.purebilibili.core.ui.AppHapticScene.LONG_PRESS)
    val contentTypography = feedContentTypography()
    val playbackProgressManager = remember(context) {
        PlaybackProgressManager.getInstance(context)
    }

    val cardTexts = remember(video.duration, video.stat.view, video.stat.danmaku, video.playbackCounts, video.progress) {
        resolveVideoCardStatsTexts(video)
    }
    val historyProgressState = remember(video.bvid, video.cid, video.view_at, video.duration, video.progress, refreshKey) {
        val localPositionMs = if (video.bvid.isNotBlank()) {
            playbackProgressManager.getCachedPosition(video.bvid, video.cid)
        } else {
            0L
        }
        resolveVideoCardHistoryProgressState(
            viewAt = video.view_at,
            durationSec = video.duration,
            progressSec = video.progress,
            localPositionMs = localPositionMs
        )
    }

    // No popup anchor or menu content is composed until the first open.
    var menuState by remember(video.bvid, video.cid) { mutableStateOf<VideoCardMenuState?>(null) }
    var showUnfavoriteDialog by remember(video.bvid) { mutableStateOf(false) }

    val useLowQualityCover = styleConfig.isDataSaverActive && styleConfig.preferLowQualityCover
    val coverCacheKey: String
    val coverUrl: String
    val premiumBadgeLabel: String?
    // Cover identity does not depend on playback progress or live statistics. Keep unrelated
    // VideoItem updates from rebuilding the cover URL/cache key on the UI thread.
    remember(
        video.bvid,
        video.id,
        video.cid,
        video.title,
        video.pic,
        video.rights,
        video.isChargingArc,
        video.isUpowerExclusive,
        video.isUpowerExclusiveWithQa,
        video.elecArcType,
        video.chargingPay,
        useLowQualityCover,
        styleConfig.coverRequestSpec,
        styleConfig.coverAspectRatio,
    ) {
        val source = resolveHomeCoverImageSource(
            video = video,
            useLowQualityCover = useLowQualityCover,
            requestSpec = styleConfig.coverRequestSpec,
            coverAspectRatio = styleConfig.coverAspectRatio,
        )
        Triple(
            source.cacheKey,
            source.url,
            resolveVideoPremiumBadgeLabel(video)
        )
    }.let { (cache, url, badge) ->
        coverCacheKey = cache
        coverUrl = url
        premiumBadgeLabel = badge
    }
    val cardVisibility = rememberVideoCardVisibility(video.bvid, video.cid)
    val imageWorkAllowed = rememberCardImageWorkAllowed(cardVisibility)
    val measuredCoverSize = remember(coverCacheKey) {
        mutableStateOf(androidx.compose.ui.unit.IntSize.Zero)
    }
    RegisterVideoCardCover(
        allowed = imageWorkAllowed,
        bvid = video.bvid,
        url = coverUrl,
        cacheKey = coverCacheKey,
        spec = styleConfig.coverRequestSpec,
        measuredSize = measuredCoverSize,
    )
    val showStats = !com.android.purebilibili.core.ui.LocalAppThemeConfig.current.focusViewingHideStatsEnabled
    val onlineCountState = rememberVideoCardOnlineCount(
        video = video,
        showOnlineCount = styleConfig.showOnlineCount && showStats,
        imageWorkAllowed = imageWorkAllowed,
    )

    //  获取屏幕尺寸用于计算归一化坐标
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenMetrics = remember(
        configuration.screenWidthDp,
        configuration.screenHeightDp,
        density
    ) {
        VideoCardScreenMetrics(
            widthPx = with(density) { configuration.screenWidthDp.dp.toPx() },
            heightPx = with(density) { configuration.screenHeightDp.dp.toPx() },
            density = density.density
        )
    }
    val coordsRefs = remember { VideoCardCoordsRefs() }
    val sharedSourceInstanceId = rememberSaveable(video.bvid) {
        CardPositionManager.newVideoCardSourceInstanceId()
    }
    val localSharedElementSourceRoute = LocalVideoCardSharedElementSourceRoute.current
    val effectiveSharedElementSourceRoute = remember(styleConfig.sharedElementSourceRoute, localSharedElementSourceRoute) {
        styleConfig.sharedElementSourceRoute ?: localSharedElementSourceRoute
    }

    val homeGrid = styleConfig.homeGrid
    val inset = if (homeGrid) 8.dp else 0.dp
    val corner = if (homeGrid) styleConfig.cardCornerRadiusDp ?: 4 else 6
    val coverShape = remember(corner) { androidx.compose.foundation.shape.RoundedCornerShape(corner.dp) }
    val preview = com.android.purebilibili.feature.home.components.LocalVideoPreviewPeekSession.current
    val hasMenu = onDismiss != null || onWatchLater != null || onUnfavorite != null
    val longPressEnabled = isLongPressEnabled && (onLongClick != null || hasMenu)
    val openMenu: (LayoutCoordinates?, Offset?) -> Unit = { anchor, offset ->
        val position = resolveVideoCardMenuOffset(
            coordsRefs.card?.takeIf { it.isAttached }?.boundsInRoot(),
            anchor?.takeIf { it.isAttached }?.boundsInRoot(),
            screenMetrics.density,
            offset,
        )
        menuState = VideoCardMenuState(position, fromOverflowButton = offset == null)
    }
    val longPress by rememberUpdatedState<(Offset) -> Unit> { position ->
        longPressHaptic(HapticType.HEAVY)
        when {
            onLongClick != null -> {
                preview?.captureSource(coordsRefs.cover?.takeIf { it.isAttached }?.boundsInRoot())
                onLongClick(video)
            }
            onUnfavorite != null && onDismiss == null && onWatchLater == null -> showUnfavoriteDialog = true
            else -> openMenu(coordsRefs.card, position)
        }
    }
    // 只在点击时读取坐标，导航可以复用卡片已有的封面，不再为每张卡片单独录制图层。
    val play by rememberUpdatedState(appActionWithFeedback {
        if (CardPositionManager.isVideoNavigationDebounceActive()) return@appActionWithFeedback
        coordsRefs.card?.takeIf { it.isAttached }?.videoCardSourceBoundsInRoot()?.let { bounds ->
            CardPositionManager.recordVideoCardPosition(
                bvid = video.bvid,
                sourceRoute = effectiveSharedElementSourceRoute,
                bounds = bounds,
                screenWidth = screenMetrics.widthPx,
                screenHeight = screenMetrics.heightPx,
                density = screenMetrics.density,
                sourceCornerDp = corner,
                coverBounds = coordsRefs.cover?.takeIf { it.isAttached }?.videoCardSourceBoundsInRoot(),
                sourceLayout = VideoCardSourceLayout.STACKED,
                sourceInstanceId = sharedSourceInstanceId,
                sourceChromeSnapshot = VideoCardSourceChromeSnapshot(
                    title = video.title,
                    ownerName = video.owner.name,
                    ownerFaceUrl = video.owner.face,
                    viewText = cardTexts.primaryStatText,
                    danmakuText = cardTexts.secondaryStatText.orEmpty(),
                    durationText = cardTexts.durationText,
                    followed = isFollowing || video.isFollowed,
                    coverUrl = coverUrl,
                    coverCacheKey = coverCacheKey,
                    coverDecodeWidthPx = styleConfig.coverRequestSpec?.widthPx ?: 0,
                    coverDecodeHeightPx = styleConfig.coverRequestSpec?.heightPx ?: 0,
                    coverPresentation = VideoCardSourceCoverPresentation(
                        showStatsOnCover = showStats,
                        showSecondaryStatOnCover = showStats && cardTexts.secondaryStatText != null,
                        showDurationOnCover = true,
                        showGradientMask = true,
                        showHistoryProgressBar = historyProgressState.showProgressBar,
                        historyProgressFraction = historyProgressState.progressFraction,
                        cornerRadiusDp = corner.toFloat(),
                    ),
                ),
            )
        }
        onClick(video.bvid, video.cid)
    })
    val playLabel = stringResource(R.string.w8h_play_video)
    val titleColor = if (isCompanionActive) AppContentColors.accent() else AppContentColors.primaryText()
    val metaColor = AppContentColors.secondaryText()
    val showPublishTime = styleConfig.replaceOwnerWithPublishTime ||
        (styleConfig.showPublishTime && styleConfig.coverRequestSpec == null)
    val publishTime = rememberVideoCardPublishTimeText(video, showPublishTime, imageWorkAllowed)
    val upClickable = com.android.purebilibili.core.ui.LocalVideoCardOpenUpSpace.current &&
        video.owner.mid > 0 && onUpClick != null
    val coverRequest = remember(context, coverUrl, coverCacheKey, styleConfig.coverRequestSpec) {
        ImageRequest.Builder(context)
            .data(coverUrl)
            .homeCoverDecodePolicy()
            .apply { styleConfig.coverRequestSpec?.let { size(it.widthPx, it.heightPx) } }
            .placeholderMemoryCacheKey(coverCacheKey)
            .crossfade(false)
            .memoryCacheKey(coverCacheKey)
            .diskCacheKey(coverCacheKey)
            .build()
    }
    Box(
        modifier = modifier.fillMaxWidth()
            .videoCardSourceAnchor(
                video.bvid,
                coverShape,
                preloadCid = video.cid,
                resumeMs = historyProgressState.progressSec.coerceAtLeast(0) * 1000L,
                sourceInstanceId = sharedSourceInstanceId,
                landingStyle = NavigationReturnLandingStyle.VIDEO_CARD,
                sourceLayout = VideoCardSourceLayout.STACKED,
                sourceFeedback = cardVisibility.observerModifier,
            )
            .onPlaced { coordsRefs.card = it }
            .semantics { semanticClick(label = playLabel) { play(); true } }
            .then(if (longPressEnabled) Modifier.onSecondaryClick(longPress) else Modifier)
            .pointerInput(video.bvid, video.cid, longPressEnabled) {
                detectTapGestures(
                    onLongPress = if (longPressEnabled) ({ press -> longPress(press) }) else null,
                    onTap = { play() },
                )
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().then(
                if (homeGrid) Modifier.clip(coverShape).background(MaterialTheme.colorScheme.surface)
                else Modifier
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .adaptiveExternalTextDragSource(
                        label = video.bvid.ifBlank { "BiliPai" },
                        textProvider = { buildVideoDragShareText(video.bvid, video.title) },
                        previewTitleProvider = { video.title.ifBlank { video.bvid } },
                    )
                    .aspectRatio(styleConfig.coverAspectRatio)
                    .then(if (homeGrid) Modifier else Modifier.clip(coverShape))
                    .onPlaced { coordsRefs.cover = it }
                    .then(if (styleConfig.coverRequestSpec == null) {
                        Modifier.onSizeChanged { measuredCoverSize.value = it }
                    } else Modifier)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                PageAwareAsyncImage(
                    model = coverRequest,
                    dimInDarkTheme = true,
                    loadingAllowed = LocalHomeCardCoverLoadingAllowed.current ?: LocalPageImageLoadingAllowed.current,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                onlineCountState?.value?.takeIf { it.isNotBlank() }?.let { count ->
                    AppText(
                        text = count, style = contentTypography.coverBadge,
                        modifier = Modifier.align(Alignment.TopStart).padding(5.dp)
                            .background(MediaContrastPalette.Scrim.copy(alpha = 0.55f), coverShape)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        color = MediaContrastPalette.Foreground, maxLines = 1,
                    )
                }
                VideoCardStatusBadges(
                    video, premiumBadgeLabel, Modifier.align(Alignment.TopEnd).padding(5.dp),
                )
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp).background(VideoCardCoverScrimBrush))
                val statStyle = contentTypography.coverBadge.copy(
                    fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium,
                )
                PersonalVideoCardCoverMetadata(
                    playText = if (showStats) cardTexts.primaryStatText else "",
                    danmakuText = if (showStats) cardTexts.secondaryStatText.orEmpty() else "",
                    textStyle = statStyle,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 5.dp, vertical = 4.dp),
                ) {
                    AppText(
                        text = cardTexts.durationText,
                        style = statStyle,
                        color = MediaContrastPalette.Foreground,
                        maxLines = 1,
                        tapToCopyEnabled = false,
                    )
                }
                if (historyProgressState.showProgressBar) {
                    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp)
                        .background(MediaContrastPalette.Foreground.copy(alpha = 0.24f))) {
                        Box(Modifier.fillMaxWidth(historyProgressState.progressFraction).height(2.dp)
                            .background(Color(0xFFFB7299)))
                    }
                }
            }
            AppText(
                text = highlightedTitle ?: AnnotatedString(video.title),
                style = contentTypography.title.copy(
                    fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal, color = titleColor,
                ),
                modifier = Modifier.fillMaxWidth().padding(start = inset, end = inset, top = if (homeGrid) inset else 5.dp),
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                tapToCopyEnabled = false,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(
                    start = inset, end = inset, top = if (homeGrid) 6.dp else 3.dp, bottom = inset,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val authorStyle = contentTypography.author.copy(fontSize = 12.sp, lineHeight = 16.sp)
                if (styleConfig.replaceOwnerWithPublishTime && publishTime.isNotBlank()) {
                    AppText(
                        text = publishTime, style = authorStyle, color = metaColor, maxLines = 1,
                        modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    UpBadgeName(
                        name = video.owner.name,
                        modifier = Modifier.weight(1f).then(
                            if (upClickable) Modifier.appActionClickable { onUpClick?.invoke(video.owner.mid) }
                            else Modifier,
                        ),
                        nameStyle = authorStyle,
                        nameColor = metaColor,
                        badgeCornerRadius = 3.dp,
                        badgeHorizontalPadding = 2.dp,
                        badgeVerticalPadding = 0.dp,
                        spacing = 3.dp,
                        nameEndPadding = 0.dp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        showUpBadge = styleConfig.showUpBadge ?: true,
                    )
                    if (publishTime.isNotBlank()) {
                        AppText(text = publishTime, style = authorStyle, color = metaColor, maxLines = 1)
                    }
                }
                if (hasMenu) {
                    Box(
                        Modifier.size(width = 26.dp, height = 20.dp)
                            .onPlaced { coordsRefs.menuButton = it }
                            .appActionClickable {
                                haptic(HapticType.LIGHT)
                                openMenu(coordsRefs.menuButton, null)
                            },
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        AppIcon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.w8h_more_actions),
                            tint = metaColor,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }

        VideoCardOverflowMenu(
            menuState = menuState,
            video = video,
            onWatchLater = onWatchLater,
            onUpClick = onUpClick,
            onDismiss = onDismiss,
            onUnfavorite = onUnfavorite,
            dismissMenuText = styleConfig.dismissMenuText,
            onDownloadVideo = downloadVideo,
            onConfirmUnfavorite = { showUnfavoriteDialog = true },
            onBlockAuthor = openBlockDialog,
        )
    }

    if (showUnfavoriteDialog) {
        VideoCardUnfavoriteDialog(
            onDismiss = { showUnfavoriteDialog = false },
            onConfirm = {
                showUnfavoriteDialog = false
                onUnfavorite?.invoke()
            },
        )
    }
}

private class VideoCardCoordsRefs {
    var card: LayoutCoordinates? = null
    var cover: LayoutCoordinates? = null
    var menuButton: LayoutCoordinates? = null
}

@Composable
private fun VideoCardUnfavoriteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { AppText(stringResource(R.string.w8h_unfavorite)) },
        text = { AppText(stringResource(R.string.w8h_unfavorite_confirm_body)) },
        confirmButton = {
            AppDialogAction(onClick = onConfirm, tone = AppDialogActionTone.DESTRUCTIVE) {
                AppText(stringResource(R.string.w8h_remove))
            }
        },
        dismissButton = {
            AppDialogAction(onClick = onDismiss) {
                AppText(stringResource(R.string.w8h_cancel))
            }
        },
    )
}

@Composable
private fun VideoCardActionDialogs(
    video: VideoItem,
    showBlockDialog: Boolean,
    pendingDownloadVideos: List<FeedDownloadVideo>?,
    pendingDownloadReport: FeedBatchDownloadReport?,
    onDismissBlock: () -> Unit,
    onDismissDownload: () -> Unit,
    onDownloadReport: (FeedBatchDownloadReport) -> Unit,
    onDismissDownloadReport: () -> Unit,
) {
    val context = LocalContext.current
    if (showBlockDialog) {
        AppAlertDialog(
            onDismissRequest = onDismissBlock,
            title = { AppText(stringResource(R.string.w8h_block_up_title)) },
            text = { AppText(stringResource(R.string.w8h_block_up_confirm, video.owner.name)) },
            confirmButton = {
                AppDialogAction(
                    onClick = {
                        onDismissBlock()
                        val appContext = context.applicationContext
                        val targetMid = video.owner.mid
                        val targetName = video.owner.name
                        val targetFace = video.owner.face
                        com.android.purebilibili.core.coroutines.AppScope.mainScope.launch {
                            val repo = com.android.purebilibili.data.repository.BlockedUpRepository(appContext)
                            val result = repo.blockUpWithBilibiliSync(targetMid, targetName, targetFace)
                            AppStatusPillBus.showOrToast(
                                context = appContext,
                                message = result.message,
                                action = if (result.localChanged) {
                                    AppStatusPillAction("撤销") {
                                        com.android.purebilibili.core.coroutines.AppScope.mainScope.launch {
                                            val undoResult = repo.unblockUpWithBilibiliSync(targetMid)
                                            AppStatusPillBus.showOrToast(
                                                context = appContext,
                                                message = undoResult.message,
                                                replaceKey = "block_up_$targetMid",
                                            )
                                        }
                                    }
                                } else null,
                                replaceKey = "block_up_$targetMid",
                            )
                        }
                    }
                ) {
                    AppText(stringResource(R.string.w8h_confirm))
                }
            },
            dismissButton = {
                AppDialogAction(onClick = onDismissBlock) {
                    AppText(stringResource(R.string.w8h_cancel))
                }
            }
        )
    }

    FeedBatchDownloadModalHost(
        request = pendingDownloadVideos,
        onDismissRequest = onDismissDownload,
        onCompleted = { completed ->
            if (completed.failures.isNotEmpty()) {
                onDownloadReport(completed)
            } else {
                AppStatusPillBus.showOrToast(
                    context,
                    summarizeBatchDownloadQueueResult(completed.result),
                )
            }
        },
    )

    pendingDownloadReport?.let { completed ->
        BatchDownloadReportDialog(
            report = completed,
            onDismiss = onDismissDownloadReport,
        )
    }
}

@Composable
private fun SingleColumnVideoCard(
    video: VideoItem,
    styleConfig: VideoCardStyleConfig,
    modifier: Modifier,
    isFollowing: Boolean,
    highlightedTitle: AnnotatedString?,
    isLongPressEnabled: Boolean,
    onLongClick: ((VideoItem) -> Unit)?,
    onClick: (String, Long) -> Unit,
    onUpClick: ((Long) -> Unit)?,
    onDismiss: (() -> Unit)?,
    onWatchLater: (() -> Unit)?,
    onUnfavorite: (() -> Unit)?,
    onDownloadVideo: () -> Unit,
    onBlockAuthor: () -> Unit,
) {
    val context = LocalContext.current
    val actions = buildList {
        if (video.bvid.isNotBlank()) {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(
                label = stringResource(R.string.w8h_copy_bvid),
                onClick = {
                    copyPlainTextToClipboard(context, video.bvid, context.getString(R.string.w8h_bvid_label))
                    AppStatusPillBus.showOrToast(context, context.getString(R.string.w8h_copied_value, video.bvid))
                },
            ))
        }
        onUpClick?.let { visit ->
            add(com.android.purebilibili.core.ui.components.AppWindowAction(
                label = stringResource(R.string.w8h_visit_up), onClick = { visit(video.owner.mid) },
            ))
        }
        onWatchLater?.let {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(label = stringResource(R.string.w8h_menu_watch_later), onClick = it))
        }
        if (video.supportsBatchVideoDownload()) {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(
                label = stringResource(R.string.w8h_cache_video),
                icon = rememberAppDownloadIcon(),
                onClick = onDownloadVideo,
            ))
        }
        if (video.owner.mid > 0L) {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(
                label = stringResource(R.string.w8h_block_name_format, video.owner.name), onClick = onBlockAuthor,
            ))
        }
        onUnfavorite?.let {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(label = stringResource(R.string.w8h_unfavorite), onClick = it))
        }
        onDismiss?.let {
            add(com.android.purebilibili.core.ui.components.AppWindowAction(label = styleConfig.dismissMenuText, onClick = it))
        }
    }
    HomeStyleSingleColumnVideoCard(
        video = video,
        sourceRoute = styleConfig.sharedElementSourceRoute
            ?: com.android.purebilibili.core.ui.transition.LocalVideoCardSharedElementSourceRoute.current.orEmpty(),
        transitionEnabled = styleConfig.transitionEnabled,
        isFollowing = isFollowing,
        showUpBadge = styleConfig.showUpBadge ?: com.android.purebilibili.core.ui.LocalUpBadgeVisibility.current.showBadges,
        durationStyle = styleConfig.homeDurationStyle,
        showPublishTime = styleConfig.showPublishTime,
        replaceOwnerWithPublishTime = styleConfig.replaceOwnerWithPublishTime,
        useLowQualityCover = styleConfig.isDataSaverActive && styleConfig.preferLowQualityCover,
        coverAspectRatio = styleConfig.coverAspectRatio,
        modifier = modifier,
        highlightedTitle = highlightedTitle,
        onClick = { onClick(video.bvid, video.cid) },
        onLongClick = if (isLongPressEnabled) onLongClick?.let { callback -> { callback(video) } } else null,
        trailingContent = if (actions.isEmpty()) null else ({
            com.android.purebilibili.core.ui.components.AppWindowActionMenu(groups = listOf(actions)) {
                AppIcon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.w8h_more_actions))
            }
        }),
    )
}

@Composable
internal fun VideoCardStatusBadges(
    video: VideoItem,
    premiumBadgeLabel: String?,
    modifier: Modifier,
) {
    com.android.purebilibili.core.ui.components.VideoStatusBadges(
        labels = video.statusLabels.ifEmpty { listOfNotNull(premiumBadgeLabel) },
        modifier = modifier,
    )
}

@Composable
private fun BoxScope.VideoCardOverflowMenu(
    menuState: VideoCardMenuState?,
    video: VideoItem,
    onWatchLater: (() -> Unit)?,
    onUpClick: ((Long) -> Unit)?,
    onDismiss: (() -> Unit)?,
    onUnfavorite: (() -> Unit)?,
    dismissMenuText: String,
    onDownloadVideo: () -> Unit,
    onConfirmUnfavorite: () -> Unit,
    onBlockAuthor: () -> Unit,
) {
    val context = LocalContext.current
    menuState?.let { menu ->
        // Equal-height feed rows give this card tight height constraints. The root propagates
        // those minima, so isolate the small popup anchor in an overlay that clears them.
        // matchParentSize keeps the overlay out of the card's intrinsic height calculation.
        Box(modifier = Modifier.matchParentSize(), propagateMinConstraints = false) {
            // 菜单需要挂在一个本地小锚点上，避免 DropdownMenu 在整张卡片根节点右侧 fallback 时反向偏移。
            Box(
                modifier = Modifier
                    .offset(x = menu.offset.x, y = menu.offset.y)
                    .size(AppSpacingTokens.Micro / 2)
            ) {
                AppDropdownMenu(
                    expanded = menu.expanded,
                    onDismissRequest = { menu.expanded = false },
                    offset = DpOffset.Zero,
                ) {
                    // 卡片菜单只提供当前视频与作者相关操作。
                    if (video.bvid.isNotBlank()) {
                        AppDropdownMenuItem(
                            text = { AppText(video.bvid, color = AppContentColors.primaryText()) },
                            leadingIcon = { AppIcon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                            onClick = {
                                menu.expanded = false
                                copyPlainTextToClipboard(context, video.bvid, context.getString(R.string.w8h_bvid_label))
                                AppStatusPillBus.showOrToast(context, context.getString(R.string.w8h_copied_value, video.bvid))
                            }
                        )
                        val adaptiveInfo = LocalAppWindowAdaptiveInfo.current
                        if (
                            com.android.purebilibili.core.ui.adaptive.canLaunchAdjacentMultiInstance(
                                isLargeScreen = adaptiveInfo.windowSizeClass.isTablet,
                                isInMultiWindowMode = adaptiveInfo.displayContext.isInMultiWindowMode,
                            )
                        ) {
                            AppDropdownMenuItem(
                                leadingIcon = { AppIcon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                                text = { AppText(stringResource(R.string.w8h_open_split_window), color = AppContentColors.primaryText()) },
                                onClick = {
                                    menu.expanded = false
                                    VideoActivityLauncher.openInAdjacentWindow(
                                        context = context,
                                        bvid = video.bvid,
                                        cid = video.cid,
                                        title = video.title,
                                        coverUrl = video.pic,
                                    )
                                }
                            )
                        }
                    }

                    // 稍后再看
                    if (onWatchLater != null) {
                        AppDropdownMenuItem(
                            leadingIcon = { AppIcon(Icons.Outlined.WatchLater, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                            text = {
                                AppText(
                                    stringResource(R.string.w8h_watch_later_short),
                                    color = AppContentColors.primaryText()
                                )
                            },
                            onClick = {
                                menu.expanded = false
                                onWatchLater.invoke()
                            }
                        )
                    }

                    if (video.bvid.isNotBlank()) {
                        AppDropdownMenuItem(
                            leadingIcon = {
                                AppIcon(
                                    Icons.Outlined.SkipNext,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = AppContentColors.primaryText(),
                                )
                            },
                            text = { AppText(stringResource(R.string.w8h_play_next), color = AppContentColors.primaryText()) },
                            onClick = {
                                menu.expanded = false
                                val added = com.android.purebilibili.feature.video.player.PlaylistManager.enqueuePlayNext(
                                    com.android.purebilibili.feature.video.player.PlaylistItem(
                                        bvid = video.bvid,
                                        cid = video.cid,
                                        title = video.title,
                                        cover = video.pic,
                                        owner = video.owner.name,
                                        ownerFace = video.owner.face,
                                        duration = video.duration.toLong(),
                                    )
                                )
                                AppStatusPillBus.showOrToast(
                                    context,
                                    context.getString(if (added) R.string.w8h_added_play_next else R.string.w8h_already_playing_now)
                                )
                            }
                        )
                        AppDropdownMenuItem(
                            leadingIcon = {
                                AppIcon(
                                    Icons.AutoMirrored.Outlined.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = AppContentColors.primaryText(),
                                )
                            },
                            text = { AppText(stringResource(R.string.w8h_add_to_queue), color = AppContentColors.primaryText()) },
                            onClick = {
                                menu.expanded = false
                                val added = com.android.purebilibili.feature.video.player.PlaylistManager.enqueueToEnd(
                                    com.android.purebilibili.feature.video.player.PlaylistItem(
                                        bvid = video.bvid,
                                        cid = video.cid,
                                        title = video.title,
                                        cover = video.pic,
                                        owner = video.owner.name,
                                        ownerFace = video.owner.face,
                                        duration = video.duration.toLong(),
                                    )
                                )
                                AppStatusPillBus.showOrToast(
                                    context,
                                    context.getString(if (added) R.string.w8h_added_to_queue else R.string.w8h_already_in_queue)
                                )
                            }
                        )
                        if (video.supportsBatchVideoDownload()) {
                            AppDropdownMenuItem(
                                leadingIcon = {
                                    AppIcon(
                                        rememberAppDownloadIcon(),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = AppContentColors.primaryText(),
                                    )
                                },
                                text = { AppText(stringResource(R.string.w8h_cache_video), color = AppContentColors.primaryText()) },
                                onClick = {
                                    menu.expanded = false
                                    onDownloadVideo()
                                }
                            )
                        }
                    }

                    // AI 总结（需要 cid 才能请求）

                    // 访问 UP 主
                    if (onUpClick != null && video.owner.mid > 0L) {
                        AppDropdownMenuItem(
                            leadingIcon = { AppIcon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                            text = { AppText(stringResource(R.string.w8h_visit_name_format, video.owner.name), color = AppContentColors.primaryText()) },
                            onClick = {
                                menu.expanded = false
                                onUpClick.invoke(video.owner.mid)
                            }
                        )
                    }

                    // 不感兴趣
                    if (onDismiss != null) {
                        AppDropdownMenuItem(
                            leadingIcon = { AppIcon(Icons.Outlined.NotInterested, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                            text = {
                                AppText(
                                    dismissMenuText,
                                    color = AppContentColors.primaryText()
                                )
                            },
                            onClick = {
                                menu.expanded = false
                                onDismiss.invoke()
                            }
                        )
                    }

                    // 取消收藏 (仅在收藏页显示)
                    if (onUnfavorite != null) {
                         AppDropdownMenuItem(
                            leadingIcon = { AppIcon(Icons.Outlined.BookmarkRemove, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.error()) },
                            text = {
                                AppText(
                                    stringResource(R.string.w8h_unfavorite),
                                    color = AppContentColors.error()  // 使用错误色强调删除操作
                                )
                            },
                            onClick = {
                                menu.expanded = false
                                // onUnfavorite.invoke() -> 改为弹窗确认
                                onConfirmUnfavorite()
                            }
                        )
                    }

                    // 拉黑 UP 主：本地屏蔽并同步 B 站关系
                    if (video.owner.mid > 0L) {
                        AppDropdownMenuItem(
                            leadingIcon = { AppIcon(Icons.Outlined.PersonOff, contentDescription = null, modifier = Modifier.size(20.dp), tint = AppContentColors.primaryText()) },
                            text = { AppText(stringResource(R.string.w8h_block_name_format, video.owner.name), color = AppContentColors.primaryText()) },
                            onClick = {
                                menu.expanded = false
                                onBlockAuthor()
                            }
                        )
                    }

                }
            }
        }
    }
}

/**
 * 简化版视频网格项 (用于搜索结果等)
 * 注意: onClick 只接收 bvid，不接收 cid
 */
@Composable
fun VideoGridItem(video: VideoItem, index: Int, onLongClick: ((VideoItem) -> Unit)? = null, onClick: (String) -> Unit) {
    ElegantVideoCard(video, index, onLongClick = onLongClick) { bvid, _ -> onClick(bvid) }
}
