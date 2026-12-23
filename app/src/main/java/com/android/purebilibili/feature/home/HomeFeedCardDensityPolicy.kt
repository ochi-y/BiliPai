package com.android.purebilibili.feature.home

import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.util.WindowWidthSizeClass

/** Information-density decisions kept separate from the selected visual card style. */
internal data class HomeFeedCardDensityPolicy(
    val compactMetadata: Boolean,
    val titleMinLines: Int,
    val titleMaxLines: Int,
    val compactStatsOnCover: Boolean,
)

@Suppress("UNUSED_PARAMETER")
internal fun resolveHomeFeedCardDensityPolicy(
    style: HomeFeedCardStyle,
    gridColumns: Int,
    widthSizeClass: WindowWidthSizeClass,
): HomeFeedCardDensityPolicy = HomeFeedCardDensityPolicy(
    compactMetadata = true,
    titleMinLines = 2,
    titleMaxLines = 2,
    compactStatsOnCover = true,
)
