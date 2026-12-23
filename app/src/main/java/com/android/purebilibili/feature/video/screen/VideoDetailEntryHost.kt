package com.android.purebilibili.feature.video.screen

import com.android.purebilibili.core.ui.components.PageAwareAsyncImage
import com.android.purebilibili.core.ui.components.rememberContentImageDimFilter
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.ExoPlayer
import coil3.BitmapImage
import coil3.imageLoader
import com.android.purebilibili.core.ui.components.RecentVideoCoverKeys
import com.android.purebilibili.core.ui.transition.resolveVideoSharedCoverCacheKey
import com.android.purebilibili.feature.video.ui.components.VideoDetailSkeleton
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.android.purebilibili.core.lifecycle.PendingResource
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.store.TabletCommentPanelWidthPreset
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.LocalHideGlobalStatusBar
import com.android.purebilibili.core.ui.components.suppressGlobalImagePlaceholder
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.core.util.LocalAppWindowAdaptiveInfo
import com.android.purebilibili.core.util.LocalWindowSizeClass
import com.android.purebilibili.feature.video.VideoDetailEntryCover
import com.android.purebilibili.feature.video.state.prepareVideoDetailPlayer
import com.android.purebilibili.feature.video.ui.overlay.rememberVideoDetailOpeningCoverImage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.CancellationException
import com.android.purebilibili.data.repository.VideoRepository
import com.android.purebilibili.data.repository.HistoryRepository
import com.android.purebilibili.feature.video.playback.policy.entryPlaybackQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.android.purebilibili.core.cooldown.PlaybackCooldownManager
import com.android.purebilibili.core.cooldown.CooldownStatus
import com.android.purebilibili.data.repository.SharedContentRepository
import kotlinx.coroutines.flow.first

/** 滑入期间并行构造播放器、查详情、取流和进度；正式播放仍确认账号与分 P。 */
internal class VideoClickWarmup {
    private var job: kotlinx.coroutines.Job? = null

    fun start(scope: CoroutineScope, context: Context, bvid: String, cid: Long) {
        job?.cancel()
        job = scope.launch(Dispatchers.IO) {
            kotlinx.coroutines.withTimeoutOrNull(5_000L) {
                startVideoEntryMetadata(this, context, bvid, cid)
            }
        }
    }
}

private fun startVideoEntryMetadata(scope: CoroutineScope, context: Context, bvid: String, cid: Long) {
    if (!bvid.startsWith("BV")) return
    val account = com.android.purebilibili.core.store.TokenManager.accountIdentity.value
    scope.launch(Dispatchers.IO) {
        fun current() = account == com.android.purebilibili.core.store.TokenManager.accountIdentity.value
        if (!current() || PlaybackCooldownManager.getCooldownStatus(bvid) !is CooldownStatus.Ready) return@launch
        val detail = async { SharedContentRepository.detail(bvid, requestedCid = cid).getOrNull() }
        if (!SettingsManager.getClickToPlaySync(context)) return@launch
        val part = cid.takeIf { it > 0 } ?: VideoRepository.cachedVideoCid(bvid).takeIf { it > 0 }
            ?: detail.await()?.cid ?: return@launch
        if (!current() || part <= 0L) return@launch
        launch {
            if (detail.await()?.cid == part && current()) {
                HistoryRepository.getPlaybackHistory(bvid, part, prefetch = true)
            }
        }
        try {
            val quality = entryPlaybackQuality(context)
            if (current()) VideoRepository.getInitialPlayUrlData(bvid, part, quality)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.i("PaiPreload", "entry warmup failed type=" + e.javaClass.simpleName)
        }
    }
}

@Composable
internal fun rememberVideoDetailEntryPlayer(
    context: Context,
    bvid: String,
    cid: Long,
    reuseAtEntry: Boolean,
    canPrepare: Boolean,
    prebuffer: ((ExoPlayer) -> Unit)?,
    onAbandon: (ExoPlayer) -> Unit,
): State<PendingResource<ExoPlayer>?> {
    val entryPlayer = remember(context, bvid, cid) {
        mutableStateOf<PendingResource<ExoPlayer>?>(null)
    }
    val prepareAllowed = rememberUpdatedState(canPrepare)
    val latestPrebuffer = rememberUpdatedState(prebuffer)
    val latestAbandon = rememberUpdatedState(onAbandon)
    LaunchedEffect(entryPlayer, reuseAtEntry) {
        if (reuseAtEntry || entryPlayer.value != null) return@LaunchedEffect
        snapshotFlow { prepareAllowed.value }.first { it }
        // 普通点击在导航提交时已发起取流；其他入口保留原来的并行预热。
        if (latestPrebuffer.value == null) startVideoEntryMetadata(this, context.applicationContext, bvid, cid)
        val pending = prepareVideoDetailPlayer(context)
        var preparing = false
        try {
            // 构造期间页面可能已被覆盖，等会话重新可用再创建完整详情。
            if (!prepareAllowed.value) snapshotFlow { prepareAllowed.value }.first { it }
            latestPrebuffer.value?.let { prepare ->
                preparing = true
                prepare(checkNotNull(pending.peek()))
            }
            entryPlayer.value = pending
            awaitCancellation()
        } finally {
            try {
                if (preparing) pending.peek()?.let(latestAbandon.value)
            } finally {
                pending.dispose()
            }
        }
    }
    return entryPlayer
}

@Composable
internal fun rememberVideoDetailHorizontalAdaptation(context: Context): State<Boolean> {
    val windowSizeClass = LocalWindowSizeClass.current
    val display = LocalAppWindowAdaptiveInfo.current.displayContext
    return remember(context) {
        SettingsManager.getHorizontalAdaptationEnabled(context)
    }.collectAsStateWithLifecycle(
        initialValue = windowSizeClass.isTabletDevice || display.isKnownFoldableDevice,
    )
}

@Composable
internal fun rememberTabletCommentPanelWidthPreset(context: Context): State<TabletCommentPanelWidthPreset> =
    remember(context) {
        SettingsManager.getTabletCommentPanelWidthPreset(context)
    }.collectAsStateWithLifecycle(initialValue = TabletCommentPanelWidthPreset.STANDARD)

/** 自动播放不请求封面，保持播放器区域尺寸直到视频输出就绪。 */
@Composable
internal fun VideoDetailOpeningPreview(
    entryCover: VideoDetailEntryCover,
    coverUrl: String,
    isVertical: Boolean,
    fullscreen: Boolean,
    horizontalAdaptationEnabled: Boolean,
    directPortraitEntry: Boolean,
) {
    val openingCover = if (entryCover.directPlayback) null else rememberVideoDetailOpeningCoverImage(entryCover.bvid)
    val context = LocalContext.current
    val cached = remember(entryCover, coverUrl, openingCover, context) {
        if (entryCover.directPlayback || openingCover != null || coverUrl.isBlank()) null else context.imageLoader.memoryCache?.let { cache ->
            RecentVideoCoverKeys.find(cache, FormatUtils.fixImageUrl(coverUrl))
                ?: RecentVideoCoverKeys.find(cache, resolveVideoSharedCoverCacheKey(entryCover.bvid))
                ?: RecentVideoCoverKeys.find(cache, resolveVideoSharedCoverCacheKey(entryCover.bvid, true))
        }
    }
    if (cached != null) {
        androidx.compose.runtime.DisposableEffect(entryCover, cached) {
            entryCover.retainPreview(cached)
            onDispose { }
        }
    }
    val display = LocalAppWindowAdaptiveInfo.current.displayContext
    BoxWithConstraints(Modifier.fillMaxSize().background(AppSurfaceTokens.background())) {
        val width = maxWidth
        val height = maxHeight
        val useLargeLayout = !fullscreen && shouldUseLargeScreenVideoLayout(
            windowWidthDp = width.value,
            windowHeightDp = height.value,
            horizontalAdaptationEnabled = horizontalAdaptationEnabled,
            isFoldableCoverWindow = display.isFoldableCoverWindow,
        )
        val metrics = if (useLargeLayout) {
            resolveLargeScreenVideoMetrics(
                windowWidthDp = width.value,
                windowHeightDp = height.value,
                isVerticalVideo = isVertical,
                enableVerticalExpand = true,
                commentWidthPreset = rememberTabletCommentPanelWidthPreset(LocalContext.current).value,
            )
        } else null
        val insets = if (fullscreen || metrics != null || LocalHideGlobalStatusBar.current) 0.dp else maxOf(
            WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding(),
            WindowInsets.displayCutout.asPaddingValues().calculateTopPadding(),
        )
        val coverWidth = metrics?.playerWidthDp?.dp ?: width
        val usePortraitInline = shouldUseOfficialInlinePortraitDetailExperience(
            useTabletLayout = useLargeLayout,
            isVerticalVideo = isVertical,
            portraitExperienceEnabled = shouldEnablePortraitExperience(),
            directPortraitEntry = directPortraitEntry,
        )
        val coverHeight = when {
            fullscreen -> height
            metrics != null -> metrics.playerHeightDp.dp
            usePortraitInline -> resolvePortraitInlinePlayerLayoutSpec(
                screenWidthDp = width.value,
                screenHeightDp = height.value,
                isCollapsed = false,
                isFoldableCoverWindow = display.isFoldableCoverWindow,
            ).heightDp.dp
            else -> resolvePhoneInlineVideoViewportHeightDp(
                width.value, height.value, display.isFoldableCoverWindow,
            ).dp
        }
        val start = if (metrics?.mode == LargeScreenVideoLayoutMode.VerticalThreePane) {
            width - coverWidth - metrics.sidePaneWidthDp.dp
        } else 0.dp
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(x = start)
                .width(coverWidth)
                .background(Color.Black)
                .padding(top = insets)
                .height(coverHeight)
                .onPlaced {
                    entryCover.defaultInlinePreviewPlaced = !fullscreen && metrics == null && !usePortraitInline
                },
        ) {
            if (openingCover != null) {
                Image(openingCover.painter, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else if (cached != null) {
                Image(
                    cached.bitmap.asImageBitmap(), null, Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop, colorFilter = rememberContentImageDimFilter(),
                )
            } else if (!entryCover.directPlayback && coverUrl.isNotBlank()) {
                val request = remember(context, coverUrl) {
                    ImageRequest.Builder(context)
                        .data(FormatUtils.fixImageUrl(coverUrl))
                        .suppressGlobalImagePlaceholder()
                        .crossfade(false)
                        .build()
                }
                PageAwareAsyncImage(
                    colorFilter = rememberContentImageDimFilter(),
                    model = request,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { success ->
                        (success.result.image as? BitmapImage)?.let(entryCover::retainPreview)
                    },
                )
            }
        }
        if (!fullscreen && metrics == null && !usePortraitInline && coverHeight + insets < height) {
            Box(Modifier.fillMaxSize().padding(top = coverHeight + insets)) {
                if (entryCover.directPlayback) {
                DirectEntryPlaceholder()
            } else {
                VideoDetailSkeleton()
            }
            }
        }
    }
}

// 短暂滑入时用一个绘制节点占位，避免创建随后就会卸载的标题、图标和推荐列表。
@Composable
private fun DirectEntryPlaceholder() {
    val color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val inset = 14.dp.toPx()
        val radius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
        fun bar(x: Float, y: Float, width: Float, height: Float) {
            if (width <= 0f || y + height > size.height) return
            drawRoundRect(color, androidx.compose.ui.geometry.Offset(x, y),
                androidx.compose.ui.geometry.Size(width, height), radius)
        }
        bar(inset, 15.dp.toPx(), 36.dp.toPx(), 13.dp.toPx())
        bar(80.dp.toPx(), 15.dp.toPx(), 54.dp.toPx(), 13.dp.toPx())
        if (size.height >= 86.dp.toPx()) {
            drawCircle(color, 16.dp.toPx(), androidx.compose.ui.geometry.Offset(inset + 16.dp.toPx(), 68.dp.toPx()))
        }
        bar(inset + 42.dp.toPx(), 61.dp.toPx(), size.width * .30f, 13.dp.toPx())
        bar(inset, 101.dp.toPx(), size.width * .78f, 16.dp.toPx())
        bar(inset, 128.dp.toPx(), size.width * .52f, 10.dp.toPx())
    }
}
