package com.android.purebilibili.feature.home

import com.android.purebilibili.core.plugin.PluginManager
import com.android.purebilibili.core.util.appendDistinctByKey
import com.android.purebilibili.core.util.prependDistinctByKey
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.plugin.sdk.FeedKind
import kotlinx.collections.immutable.toImmutableList

internal fun trimIncrementalRefreshVideosToEvenCount(videos: List<VideoItem>): List<VideoItem> {
    val size = videos.size
    if (size <= 1 || size % 2 == 0) return videos
    return videos.dropLast(1)
}

internal fun selectHomeFeedIncomingVideos(
    responseVideos: List<VideoItem>,
    currentVideos: List<VideoItem>,
    isLoadMore: Boolean,
    isIncrementalRefresh: Boolean,
): List<VideoItem> {
    val responseDistinct = responseVideos.distinctBy { it.bvid }
    val currentBvids = currentVideos.asSequence().map { it.bvid }.filter { it.isNotBlank() }.toHashSet()
    val outsideCurrentList = if (isLoadMore || isIncrementalRefresh) {
        responseDistinct.filter { it.bvid !in currentBvids }
    } else {
        responseDistinct
    }
    return if (isIncrementalRefresh) {
        trimIncrementalRefreshVideosToEvenCount(outsideCurrentList)
    } else {
        outsideCurrentList
    }
}

internal data class PreparedHomeFeedMerge(
    val incomingVideos: List<VideoItem>,
    val videos: kotlinx.collections.immutable.ImmutableList<VideoItem>,
)

/** 在后台过滤增量刷新保留的旧卡片，再合并新内容；调用方负责发布前的列表身份检查。 */
internal suspend fun prepareHomeFeedMerge(
    currentVideos: List<VideoItem>,
    responseVideos: List<VideoItem>,
    isLoadMore: Boolean,
    isIncrementalRefresh: Boolean,
    keySelector: (VideoItem) -> String,
    requestVideos: List<VideoItem> = currentVideos,
    preserveLoadedPages: Boolean = false,
    reuseRecommendationAvatars: Boolean = false,
    filterRetainedVideos: suspend (List<VideoItem>) -> List<VideoItem> = { it },
): PreparedHomeFeedMerge {
    val removedKeys = if (requestVideos === currentVideos) emptySet() else {
        val currentKeys = currentVideos.mapTo(HashSet(), keySelector)
        requestVideos.mapNotNullTo(HashSet()) { video ->
            keySelector(video).takeUnless { it in currentKeys }
        }
    }
    val eligibleResponse = if (removedKeys.isEmpty()) responseVideos else {
        responseVideos.filterNot { keySelector(it) in removedKeys }
    }
    val retainedVideos = if (isIncrementalRefresh) filterRetainedVideos(currentVideos) else currentVideos
    val incoming = selectHomeFeedIncomingVideos(
        eligibleResponse, retainedVideos, isLoadMore || preserveLoadedPages, isIncrementalRefresh,
    )
    val merged = when {
        isLoadMore -> appendDistinctByKey(currentVideos, incoming, keySelector)
        isIncrementalRefresh -> {
            val prepended = prependDistinctByKey(retainedVideos, incoming, keySelector)
            val addedCount = (prepended.size - retainedVideos.size).coerceAtLeast(0)
            val keptOldCount = resolveHomeRefreshKeptOldItemCount(retainedVideos.size)
            if (keptOldCount < retainedVideos.size) prepended.take(addedCount + keptOldCount)
            else prepended
        }
        preserveLoadedPages -> {
            val remainingSlots = (HOME_FEED_MAX_CARDS - currentVideos.size).coerceAtLeast(0)
            prependDistinctByKey(currentVideos, incoming.take(remainingSlots), keySelector)
        }
        else -> incoming
    }
    val visible = if (reuseRecommendationAvatars) {
        fillHomeRecommendationAvatars(merged.ifEmpty { retainedVideos }, eligibleResponse, retainedVideos)
    } else {
        merged
    }
    return PreparedHomeFeedMerge(incoming, visible.toImmutableList())
}

internal fun fillHomeRecommendationAvatars(
    videos: List<VideoItem>,
    recentVideos: List<VideoItem> = videos,
    retainedVideos: List<VideoItem> = emptyList(),
): List<VideoItem> {
    val missingMids = videos.asSequence()
        .filter { it.owner.mid > 0L && it.owner.face.isBlank() }
        .map { it.owner.mid }
        .toSet()
    if (missingMids.isEmpty()) return videos

    val knownFaces = HashMap<Long, String>()
    for (source in listOf(recentVideos, retainedVideos)) {
        for (video in source) {
            val owner = video.owner
            if (owner.mid in missingMids && owner.face.isNotBlank()) {
                knownFaces.getOrPut(owner.mid) { owner.face }
            }
        }
    }
    if (knownFaces.isEmpty()) return videos
    return videos.map { video ->
        val face = knownFaces[video.owner.mid]
        if (face != null && video.owner.face.isBlank()) {
            video.copy(owner = video.owner.copy(face = face))
        } else {
            video
        }
    }
}

internal fun collectMissingHomeAvatarMids(
    videos: List<VideoItem>,
    attemptedMids: Set<Long> = emptySet(),
    maxCount: Int = 24,
): List<Long> {
    if (videos.isEmpty() || maxCount <= 0) return emptyList()
    val result = ArrayList<Long>(minOf(videos.size, maxCount))
    val seen = HashSet<Long>()
    for (video in videos) {
        val mid = video.owner.mid
        if (mid > 0L && video.owner.face.isBlank() && mid !in attemptedMids && seen.add(mid)) {
            result.add(mid)
            if (result.size >= maxCount) break
        }
    }
    return result
}

internal fun applyResolvedHomeAvatars(
    videos: List<VideoItem>,
    resolvedFaces: Map<Long, String>,
): List<VideoItem> {
    if (videos.isEmpty() || resolvedFaces.isEmpty()) return videos
    var changed = false
    val updated = videos.map { video ->
        val face = resolvedFaces[video.owner.mid]?.takeIf { it.isNotBlank() }
        if (face != null && video.owner.face.isBlank()) {
            changed = true
            video.copy(owner = video.owner.copy(face = face))
        } else {
            video
        }
    }
    return if (changed) updated else videos
}

internal data class PreparedHomeFeedVideos(
    val validVideoCount: Int,
    val filteredVideos: List<VideoItem>,
)

internal suspend fun prepareHomeFeedVideos(
    videos: List<VideoItem>,
    blockedMids: Set<Long>,
    feedKind: FeedKind,
    feedbackFilter: (List<VideoItem>) -> List<VideoItem>,
    appContext: android.content.Context? = null,
    consumedBvids: Set<String> = emptySet(),
): PreparedHomeFeedVideos {
    val validVideos = videos.filter { it.bvid.isNotEmpty() && it.title.isNotEmpty() }
    val blockedFiltered = validVideos.filter { video -> video.owner.mid !in blockedMids }
    val feedbackFiltered = feedbackFilter(blockedFiltered)
    val ruleFiltered = com.android.purebilibili.feature.plugin.filterVideoTagMatchesCachedAndPrefetch(
        feedbackFiltered,
        bvid = { it.bvid },
        asVideoItem = { it },
    )
    val filteredVideos = ruleFiltered
    return PreparedHomeFeedVideos(
        validVideoCount = validVideos.size,
        filteredVideos = filteredVideos,
    )
}

internal fun shouldRefreshHomeUserInfoAfterFeedLoad(isLoadMore: Boolean): Boolean {
    return !isLoadMore
}

internal fun applyHomeFeedLoadFailure(
    current: CategoryContent,
    isLoadMore: Boolean,
    message: String,
): CategoryContent {
    val hasContent = current.videos.isNotEmpty() || current.liveRooms.isNotEmpty() ||
        current.followedLiveRooms.isNotEmpty()
    return current.copy(
        isLoading = false,
        error = message.takeIf { !isLoadMore && !hasContent },
        loadMoreError = message.takeIf { isLoadMore },
        refreshError = message.takeIf { !isLoadMore && hasContent },
    )
}
