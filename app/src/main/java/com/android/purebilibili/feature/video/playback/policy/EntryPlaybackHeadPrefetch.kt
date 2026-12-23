package com.android.purebilibili.feature.video.playback.policy

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.media3.datasource.HttpDataSource
import com.android.purebilibili.core.network.NetworkModule
import com.android.purebilibili.core.player.PlaybackMediaCache
import com.android.purebilibili.core.player.buildPlaybackCacheKey
import com.android.purebilibili.core.player.shouldUsePlaybackMediaCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

internal const val ENTRY_VIDEO_HEAD_PREFETCH_BYTES = 512L * 1024L
internal const val ENTRY_AUDIO_HEAD_PREFETCH_BYTES = 128L * 1024L

internal data class EntryPlaybackHeadTarget(
    val url: String,
    val cacheKey: String,
    val lengthBytes: Long,
    val position: Long = 0L,
    val mirrorUrl: String? = null,
)

/**
 * 进场转场等待起播许可期间，为尚未启动 provisional 预缓冲的 HTTP/HTTPS 音视频轨
 * 规划头部字节预取目标，与播放器实际使用的 CDN cacheKey 保持一致。
 */
internal fun resolveEntryPlaybackHeadPrefetchTargets(
    videoUrl: String,
    audioUrl: String?,
    cdnCacheKeysByUrl: Map<String, String>,
    hasProvisionalPlayer: Boolean,
    playbackStartAllowed: Boolean,
    networkAllowed: Boolean,
): List<EntryPlaybackHeadTarget> {
    if (hasProvisionalPlayer || playbackStartAllowed || !networkAllowed) return emptyList()
    return buildList {
        val trimmedVideo = videoUrl.trim()
        if (trimmedVideo.isNotEmpty() && shouldUsePlaybackMediaCache(trimmedVideo)) {
            add(
                EntryPlaybackHeadTarget(
                    url = trimmedVideo,
                    cacheKey = cdnCacheKeysByUrl[trimmedVideo]?.takeIf { it.isNotBlank() }
                        ?: buildPlaybackCacheKey(rawUri = trimmedVideo, explicitKey = null),
                    lengthBytes = ENTRY_VIDEO_HEAD_PREFETCH_BYTES,
                )
            )
        }
        val trimmedAudio = audioUrl?.trim().orEmpty()
        if (trimmedAudio.isNotEmpty() && shouldUsePlaybackMediaCache(trimmedAudio)) {
            add(
                EntryPlaybackHeadTarget(
                    url = trimmedAudio,
                    cacheKey = cdnCacheKeysByUrl[trimmedAudio]?.takeIf { it.isNotBlank() }
                        ?: buildPlaybackCacheKey(rawUri = trimmedAudio, explicitKey = null),
                    lengthBytes = ENTRY_AUDIO_HEAD_PREFETCH_BYTES,
                )
            )
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
internal suspend fun prefetchEntryPlaybackHead(
    context: Context,
    targets: List<EntryPlaybackHeadTarget>,
    entryHead: Boolean,
): Boolean {
    if (targets.isEmpty()) return false
    val headers = mapOf(
        "Referer" to "https://www.bilibili.com",
        "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36",
    )
    return coroutineScope {
        targets.map { target ->
            async(Dispatchers.IO) {
                // 同轨备用地址沿用实际播放器的 key，CacheWriter 会跳过已提交的字节。
                var url = target.url
                repeat(2) { attempt ->
                    currentCoroutineContext().ensureActive()
                    val (upstreamFactory, cancelUpstream) = PlaybackMediaCache.buildCancelableOkHttpDataSourceFactory(
                        callFactory = NetworkModule.playbackOkHttpClient,
                        defaultRequestProperties = headers,
                    )
                    try {
                        return@async PlaybackMediaCache.prefetchRange(
                            context = context.applicationContext,
                            upstreamFactory = upstreamFactory,
                            url = Uri.parse(url),
                            cacheKey = target.cacheKey,
                            position = target.position,
                            length = target.lengthBytes,
                            onCancelUpstream = cancelUpstream,
                            entryHead = entryHead,
                        )
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        // 取消会关闭 OkHttp socket；不能把它记作网络失败，更不能因此重启请求。
                        currentCoroutineContext().ensureActive()
                        val code = (error as? HttpDataSource.InvalidResponseCodeException)?.responseCode
                        val transient = when (code ?: -1) {
                            -1 -> error is HttpDataSource.HttpDataSourceException
                            408, in 500..599 -> true
                            403, 404 -> target.mirrorUrl != null
                            else -> false
                        }
                        val retry = entryHead && attempt == 0 && transient
                        android.util.Log.i(
                            "PaiPreload",
                            "range failed type=${error.javaClass.simpleName} http=$code retry=$retry",
                        )
                        if (!retry) return@async false
                        url = target.mirrorUrl ?: target.url
                        if (target.mirrorUrl == null) delay(120L)
                    }
                }
                false
            }
        }.awaitAll().all { it }
    }
}
