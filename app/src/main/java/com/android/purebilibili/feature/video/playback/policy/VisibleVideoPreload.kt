package com.android.purebilibili.feature.video.playback.policy

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.Player
import com.android.purebilibili.core.network.cdn.CdnUrlClassifier
import com.android.purebilibili.core.player.PlaybackMediaCache
import com.android.purebilibili.core.store.DataSaverState
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.store.TokenManager
import com.android.purebilibili.core.ui.components.LocalPageImageLoadingAllowed
import com.android.purebilibili.core.util.NetworkQualityGuard
import com.android.purebilibili.core.util.NetworkUtils
import com.android.purebilibili.core.util.resolvePlaybackDefaultQualityId
import com.android.purebilibili.data.repository.VideoRepository
import com.android.purebilibili.data.repository.videoPlaybackAccountScope
import com.android.purebilibili.feature.home.components.cards.LocalHomeCardScrolling
import com.android.purebilibili.feature.plugin.parseCdnByteRange
import com.android.purebilibili.feature.plugin.parseCdnSidx
import com.android.purebilibili.feature.video.usecase.VideoPlaybackUseCase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private data class Candidate(val bvid: String, val cid: Long, val resumeMs: Long)
private class VisibleCard(
    val target: Candidate,
    val scrolling: State<Boolean>?,
    val lifecycle: State<Lifecycle.State>,
    val allowed: State<Boolean>,
) {
    fun ready() = lifecycle.value.isAtLeast(Lifecycle.State.RESUMED) && allowed.value && scrolling?.value != true
}
private val visible = mutableStateMapOf<VisibleCard, Candidate>()
private val bufferedPlayers = mutableStateMapOf<Player, String>()
private data class Click(val bvid: String, val cid: Long, val time: Long) {
    fun matches(card: Candidate) = card.bvid == bvid && (cid <= 0 || card.cid <= 0 || card.cid == cid)
}
private var latestClick by mutableStateOf<Click?>(null)
private var timedClick: Click? = null

internal fun takePreloadClickTime(bvid: String, cid: Long): Long? {
    val click = latestClick ?: return null
    if (click === timedClick || !click.matches(Candidate(bvid, cid, 0L)) ||
        SystemClock.elapsedRealtime() - click.time !in 0L..5_000L) return null
    timedClick = click
    return click.time
}

private val permits = Semaphore(2)
private const val AUDIO_BYTES = 256L * 1024L

internal fun prioritizeVideoClick(bvid: String, cid: Long) {
    latestClick = Click(bvid, cid, SystemClock.elapsedRealtime())
    android.util.Log.i("PaiPreload", "click")
}

@Composable
internal fun Modifier.preloadVisibleVideo(identity: String, cid: Long = 0, resumeMs: Long = 0): Modifier {
    val bvid = identity.substringAfterLast(':')
    if (bvid.length != 12 || !bvid.startsWith("BV")) return this
    // 让调度器读取生命周期和页面状态，返回时复用原有可见性监听器。
    val allowed = rememberUpdatedState(LocalPageImageLoadingAllowed.current)
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val scrolling = LocalHomeCardScrolling.current
    val target = remember(bvid, cid, resumeMs) { Candidate(bvid, cid, resumeMs) }
    val card = remember(target, scrolling, lifecycle) { VisibleCard(target, scrolling, lifecycle, allowed) }
    DisposableEffect(card) {
        onDispose { visible.remove(card) }
    }
    // 可见性和滚动只更新调度器，不让整张卡片随滚动重组。
    return then(remember(card) {
        Modifier.onVisibilityChanged(minFractionVisible = 0.5f) { shown ->
            if (shown) visible[card] = card.target else visible.remove(card)
        }
    })
}

// 正在播放的视频优先。仅当推荐卡片可见时检查播放器实际缓冲，避免依赖 CDN 插件开关。
@Composable
internal fun ObserveListPlaybackBuffer(player: Player, bvid: String, active: Boolean) {
    val hasCards by remember { derivedStateOf { visible.keys.any { it.ready() } } }
    if (!active || !hasCards) return
    val context = LocalContext.current.applicationContext
    val saver = remember(context) { DataSaverState.get(context) }
    if (saver.preloadNetwork.value == null) return
    val enabled by remember(context) { SettingsManager.getPrefetchVideo(context) }.collectAsState(false)
    if (!enabled) return
    LaunchedEffect(player, bvid) {
        try {
            while (isActive) {
                val safe = player.playbackState == Player.STATE_ENDED ||
                    (player.playbackState == Player.STATE_READY &&
                        (player.totalBufferedDuration >= 15_000L || !player.isLoading))
                if (safe) bufferedPlayers[player] = bvid else bufferedPlayers.remove(player)
                delay(750)
            }
        } finally {
            bufferedPlayers.remove(player)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun VisibleVideoPreloadHost(active: Boolean, playingBvid: String?) {
    if (!active) return
    val context = LocalContext.current.applicationContext
    val saver = remember(context) { DataSaverState.get(context) }
    val enabled by remember(context) { SettingsManager.getPrefetchVideo(context) }.collectAsState(false)
    if (!enabled) return
    val network = saver.preloadNetwork.value ?: return
    val slow by NetworkQualityGuard.slowNetworkFlow.collectAsState()
    if (slow) return
    val account by TokenManager.accountIdentity.collectAsState()
    val playing by rememberUpdatedState(playingBvid)
    // 返回时让列表先完成首帧和滚动位置恢复，快速打开下一个视频会取消等待。
    var returning by remember { mutableStateOf(playingBvid != null) }
    LaunchedEffect(playingBvid) {
        if (playingBvid != null) {
            returning = true
        } else if (returning) {
            withFrameNanos { }
            delay(220L)
            returning = false
        }
    }
    LaunchedEffect(context, network, account) {
        // 切入播放页时来源卡片会先消失，给目标页留出领取播放器的时间。
        snapshotFlow { playing == null && !returning && visible.keys.any { it.ready() } }
            .mapLatest { needed ->
                delay(if (needed) 180L else 1_500L)
                needed
            }.distinctUntilChanged().collectLatest { needed ->
                if (!needed) return@collectLatest
                try {
                    com.android.purebilibili.feature.video.state.holdStandbyPlayer(context)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.i("PaiPreload", "standby unavailable type=" + e.javaClass.simpleName)
                }
            }
    }
    LaunchedEffect(context, account, network, saver.active.value) {
        // 将成功预取与失败退避分开，避免把失败重试窗口计为命中。
        val recent = android.util.LruCache<Candidate, Long>(48)
        val retryAfter = android.util.LruCache<Candidate, Long>(24)
        var loggedClick = latestClick
        val running = mutableMapOf<Candidate, Job>()
        val scope = videoPlaybackAccountScope()
        val workers = this
        snapshotFlow {
            val current = playing
            val blocked = if (current == null) returning else current !in bufferedPlayers.values
            val cards = if (blocked) emptyList()
            else visible.keys.asSequence().filter { it.ready() }
                .map { it.target }.filter { it.bvid != current }
                .distinctBy { it.bvid to it.cid }.take(6).toList()
            latestClick to cards
        }.collectLatest { (click, cards) ->
            val nowMs = SystemClock.elapsedRealtime()
            val wait = (click?.time ?: 0L) + 1200L - nowMs
            if (click != null && loggedClick !== click) {
                loggedClick = click
                val status = when {
                    recent.snapshot().any { (card, expiry) -> expiry > nowMs && click.matches(card) } -> "ready"
                    running.any { (card, job) -> job.isActive && click.matches(card) } -> "pending"
                    else -> "cold"
                }
                android.util.Log.i("PaiPreload", "clickPrefetch=$status")
            }
            // 仅取消离屏项；可见列表变化时保留相同任务，点击项继续写入共享缓存。
            val toCancel = running.filter { (card, job) ->
                job.isActive && (wait > 0 || card !in cards) && !(wait > 0 && click?.matches(card) == true)
            }
            running.entries.removeAll { !it.value.isActive || it.key in toCancel }
            if (toCancel.isNotEmpty()) {
                // 一次性撤掉未取得许可的任务，再释放其他连接，避免点击期间误唤醒排队的非目标。
                val reason = if (wait > 0) "click" else "offscreen"
                workers.launch(Dispatchers.IO) {
                    toCancel.values.toList().asReversed().forEach { it.cancel() }
                    android.util.Log.i("PaiPreload", "cancel=$reason count=${toCancel.size}")
                }
            }
            if (cards.isEmpty()) return@collectLatest
            // 滚动、离屏和点击立即撤下无关请求；可见集合稳定后再启动新请求。
            delay(maxOf(wait, 160L))
            if (NetworkQualityGuard.isSlowNetwork()) return@collectLatest
            var started = false
            cards.forEach { card ->
                if (running[card]?.isActive == true ||
                    maxOf(recent.get(card) ?: 0L, retryAfter.get(card) ?: 0L) >
                        SystemClock.elapsedRealtime()) return@forEach
                if (started) delay(60L)
                started = true
                running[card] = workers.launch {
                    permits.withPermit {
                        val start = SystemClock.elapsedRealtime()
                        val success = try {
                            withTimeoutOrNull(15_000L) {
                                withContext(Dispatchers.IO) { preload(context, card, scope) }
                            } ?: run {
                                android.util.Log.i("PaiPreload", "cancel=timeout")
                                false
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            android.util.Log.i("PaiPreload", "failed type=" + e.javaClass.simpleName)
                            false
                        }
                        val now = SystemClock.elapsedRealtime()
                        if (success) recent.put(card, now + 120_000L)
                        else retryAfter.put(card, now + 3_000L)
                        android.util.Log.i("PaiPreload", "mediaReady=$success durationMs=" + (now - start))
                    }
                }
            }
        }
    }
}

private suspend fun preload(context: Context, card: Candidate, account: String): Boolean = coroutineScope {
    if (com.android.purebilibili.core.cooldown.PlaybackCooldownManager.getCooldownStatus(card.bvid)
        !is com.android.purebilibili.core.cooldown.CooldownStatus.Ready) return@coroutineScope false
    val detail = async {
        VideoRepository.getVideoInfoOnly(bvid = card.bvid, requestedCid = card.cid).getOrNull()
    }
    val cid = card.cid.takeIf { it > 0 }
        ?: VideoRepository.cachedVideoCid(card.bvid).takeIf { it > 0 }
        ?: detail.await()?.cid ?: return@coroutineScope false
    if (cid <= 0) return@coroutineScope false
    launch {
        if (detail.await()?.cid == cid && account == videoPlaybackAccountScope()) {
            com.android.purebilibili.data.repository.HistoryRepository.getPlaybackHistory(
                card.bvid, cid, prefetch = true,
            )
        }
    }
    preloadMedia(context, card, account, cid)
}

internal fun entryPlaybackQuality(context: Context): Int {
    val saver = DataSaverState.get(context)
    val preferredQuality = resolvePlaybackDefaultQualityId(
        storedQuality = NetworkUtils.getDefaultQualityId(context, isOnWifi = saver.isOnWifi),
        autoHighestEnabled = SettingsManager.getAutoHighestQualitySync(context),
        isLoggedIn = VideoRepository.isPlaybackLoggedIn(),
        isVip = VideoRepository.isPlaybackVip(),
    )
    return if (saver.active.value) preferredQuality.coerceAtMost(32) else preferredQuality
}

private suspend fun preloadMedia(context: Context, card: Candidate, account: String, cid: Long): Boolean {
    val saver = DataSaverState.get(context)
    suspend fun allowed(): Boolean {
        currentCoroutineContext().ensureActive()
        return saver.preloadNetwork.value != null &&
            !NetworkQualityGuard.isSlowNetwork() && videoPlaybackAccountScope() == account
    }
    if (!allowed()) return false
    val quality = entryPlaybackQuality(context)
    val tracks = resolvePreloadTracks(
        context, card.bvid, cid, quality, SettingsManager.getAudioQuality(context).first(),
        SettingsManager.getPreferredPlaybackSpeedSync(context), SettingsManager.getVideoCodecSync(context),
        SettingsManager.getVideoSecondCodecSync(context), account, VideoPlaybackUseCase(),
    ) ?: return false
    val targets = resolveEntryPlaybackHeadPrefetchTargets(
        tracks.videoUrl, tracks.audioUrl,
        buildNextContinuationCacheKeys(tracks.videoUrl, tracks.audioUrl, tracks.adaptiveDashSource),
        hasProvisionalPlayer = false, playbackStartAllowed = false, networkAllowed = saver.preloadNetwork.value != null,
    )
    if (targets.isEmpty()) return false
    // 首段音视频各自提交，避免视频连接较慢时音频一直排在后面。
    val bps = tracks.videoBandwidth?.takeIf { it > 0 } ?: 2_097_152
    val videoBytes = (bps.toLong() * 4 / 8).coerceIn(512L * 1024, 6L * 1024 * 1024)
    suspend fun fetch(target: EntryPlaybackHeadTarget): Boolean =
        allowed() && prefetchEntryPlaybackHead(context, listOf(target), entryHead = true)

    // 返回后续需要补齐的范围；首段失败不再竞争后续带宽。
    val heads = coroutineScope {
        targets.map { target ->
            async {
                val video = target.url == tracks.videoUrl.trim()
                val budget = if (video) videoBytes else AUDIO_BYTES
                val v = if (video) tracks.cachedDashVideos.firstOrNull { it.getValidUrl() == target.url } else null
                val a = if (!video) tracks.cachedDashAudios.firstOrNull { it.getValidUrl() == target.url } else null
                val mirror = CdnUrlClassifier.collectOrderedDashBaseUrls(
                    primaryUrl = target.url,
                    baseUrl = v?.baseUrl ?: a?.baseUrl.orEmpty(),
                    backupUrls = v?.backupUrl ?: a?.backupUrl,
                    maxUrls = 2,
                ).getOrNull(1)
                val source = target.copy(mirrorUrl = mirror)
                val range = parseCdnByteRange(v?.segmentBase?.indexRange ?: a?.segmentBase?.indexRange)
                    ?.takeIf { card.resumeMs > 0 && it.start >= 0 && it.endInclusive in 1L..65535L }
                val header = if (range != null) range.endInclusive + 1 else 0L
                val position = if (range == null) {
                    0L
                } else {
                    if (!fetch(source.copy(lengthBytes = header))) return@async null
                    resumeOffset(context, source, range.start, range.length, card.resumeMs) ?: header
                }
                val first = minOf(budget - header, 256L * 1024)
                if (!fetch(source.copy(position = position, lengthBytes = first))) return@async null
                source.copy(position = position + first, lengthBytes = budget - header - first)
            }
        }.awaitAll()
    }
    if (heads.any { it == null }) return false
    // 点击后优先让播放器接管剩余字节，避免新的长写锁和播放请求重复下载。
    val click = latestClick
    if (click != null && click.matches(card) && SystemClock.elapsedRealtime() - click.time in 0L..1200L) {
        android.util.Log.i("PaiPreload", "headReady=true tail=player")
        return true
    }
    return heads.filterNotNull().all { it.lengthBytes == 0L || fetch(it) }
}

@SuppressLint("UnsafeOptInUsageError")
private fun resumeOffset(
    context: Context, target: EntryPlaybackHeadTarget, start: Long, length: Long, resumeMs: Long,
): Long? {
    val bytes = PlaybackMediaCache.cachedIndex(context, Uri.parse(target.url), target.cacheKey, start, length)
        ?: return null
    val segments = parseCdnSidx(bytes, start)?.segments ?: return null
    val timeUs = resumeMs * 1000L
    return segments.firstOrNull { timeUs >= it.startTimeUs && timeUs - it.startTimeUs < it.durationUs }
        ?.range?.start?.takeIf { it >= start + length }
}
