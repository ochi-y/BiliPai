package com.android.purebilibili.feature.home

internal fun shouldHandleRefreshMessage(
    refreshKey: Long,
    handledKey: Long
): Boolean {
    if (refreshKey <= 0L) return false
    return refreshKey > handledKey
}

/**
 * 分区/热门综合等分页流：手动刷新时翻到下一页，避免永远拉 pn=1 看起来没换视频。
 */
internal fun resolvePagedFeedPageToFetch(
    isLoadMore: Boolean,
    isManualRefresh: Boolean,
    currentPageIndex: Int,
    advanceOnManualRefresh: Boolean
): Int = when {
    isLoadMore -> currentPageIndex + 1
    isManualRefresh && advanceOnManualRefresh -> (currentPageIndex + 1).coerceAtLeast(1)
    else -> 1
}

internal fun shouldAdvancePagedFeedOnManualRefresh(
    category: HomeCategory,
    popularSubCategory: PopularSubCategory
): Boolean = when (category) {
    HomeCategory.RECOMMEND,
    HomeCategory.FOLLOW,
    HomeCategory.LIVE -> false
    HomeCategory.POPULAR -> popularSubCategory == PopularSubCategory.COMPREHENSIVE
    else -> category.tid > 0
}

internal fun resolvePagedFeedPageIndexAfterFetch(
    isLoadMore: Boolean,
    isManualRefresh: Boolean,
    advanceOnManualRefresh: Boolean,
    pageToFetch: Int,
    incomingCount: Int,
    previousPageIndex: Int,
    preserveLoadedPages: Boolean = false,
): Int = when {
    preserveLoadedPages -> previousPageIndex
    isLoadMore -> if (incomingCount > 0) previousPageIndex + 1 else previousPageIndex
    isManualRefresh && advanceOnManualRefresh -> {
        if (incomingCount > 0) pageToFetch else 0
    }
    else -> 1
}

internal fun shouldFullReplaceFollowFeedAfterBaselineProbe(
    incrementalRefreshEnabled: Boolean,
    apiUpdateNum: Int
): Boolean = !incrementalRefreshEnabled && apiUpdateNum > 0

/**
 * 推荐流增量刷新合并后旧内容的保留上限，对齐 PiliPlus：
 * 旧内容超过 [threshold] 条时只保留最新的 [keepCount] 条，防止长期不刷新列表无限膨胀。
 * 返回应保留的旧内容条数（新内容不受影响）。
 */
internal fun resolveHomeRefreshKeptOldItemCount(
    oldCount: Int,
    threshold: Int = 200,
    keepCount: Int = 50
): Int = if (oldCount > threshold) keepCount else oldCount

internal const val HOME_BACKGROUND_AUTO_REFRESH_TIMEOUT_MS = 30 * 60 * 1_000L
internal const val HOME_FOREGROUND_AUTO_REFRESH_WINDOW_MS = 5_000L

internal fun resolveForegroundAutoRefreshCategory(entry: HomeTopTabEntry): HomeCategory? =
    (entry as? HomeTopTabEntry.Category)
        ?.takeIf { resolveHomeTopTabScrollTarget(it) == HomeTopTabScrollTarget.FEED }
        ?.category

internal fun shouldMarkPendingForegroundAutoRefresh(
    homeFeedActivated: Boolean,
    homeRouteActive: Boolean,
    enteredBackgroundAtElapsedMs: Long?,
    nowElapsedMs: Long,
    timeoutMs: Long? = HOME_BACKGROUND_AUTO_REFRESH_TIMEOUT_MS,
): Boolean {
    if (!homeFeedActivated || !homeRouteActive || enteredBackgroundAtElapsedMs == null || timeoutMs == null) return false
    return (nowElapsedMs - enteredBackgroundAtElapsedMs) >= timeoutMs
}

internal fun shouldConsumePendingForegroundAutoRefresh(
    pendingDeadlineElapsedMs: Long?,
    nowElapsedMs: Long,
    homeFeedActivated: Boolean,
    isTopLevelActive: Boolean,
    pageOnScreen: Boolean,
    homeFeedWorkAllowed: Boolean,
    isReturningFromVideoDetail: Boolean,
    videoCardReturnGestureInProgress: Boolean,
    category: HomeCategory,
    isLoading: Boolean,
    isRefreshing: Boolean,
): Boolean {
    if (pendingDeadlineElapsedMs == null || nowElapsedMs > pendingDeadlineElapsedMs) return false
    if (!homeFeedActivated || !isTopLevelActive || !pageOnScreen || !homeFeedWorkAllowed) return false
    if (isReturningFromVideoDetail || videoCardReturnGestureInProgress) return false
    if (resolveForegroundAutoRefreshCategory(HomeTopTabEntry.Category(category)) == null) return false
    return !isLoading && !isRefreshing
}
