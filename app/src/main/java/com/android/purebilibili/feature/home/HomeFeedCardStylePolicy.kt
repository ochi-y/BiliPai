package com.android.purebilibili.feature.home

import androidx.compose.ui.layout.ContentScale
import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.store.SingleColumnCardStyle
import com.android.purebilibili.core.util.WindowWidthSizeClass

internal const val HOME_GRID_GAP_DP = 5

internal data class HomeFeedCardLayout(
    val coverAspectRatio: Float,
    val outerPaddingDp: Int,
    val itemSpacingDp: Int,
    val verticalItemSpacingDp: Int = itemSpacingDp,
    val storyCardHorizontalPaddingDp: Int,
    val density: HomeFeedCardDensityPolicy,
    val cardCornerOverrideDp: Int? = null,
) {
    val compactMetadata: Boolean get() = density.compactMetadata
    val titleMinLines: Int get() = density.titleMinLines
    val titleMaxLines: Int get() = density.titleMaxLines
    val compactStatsOnCover: Boolean get() = density.compactStatsOnCover
}

/** 4:3 列表框，等比铺满封面。 */
internal const val HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO = 4f / 3f

internal const val HOME_FEED_FULL_COVER_ASPECT_RATIO = 16f / 9f

@Suppress("UNUSED_PARAMETER")
internal fun resolveHomeFeedCoverContentScale(coverAspectRatio: Float): ContentScale = ContentScale.Crop

@Suppress("UNUSED_PARAMETER")
internal fun resolveHomeFeedCoverAspectRatio(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
): Float = HOME_FEED_FULL_COVER_ASPECT_RATIO

/** 列数为 1 时是否使用左封面右文字。大封面继续走通栏封面在上的网格卡片。 */
internal fun useHorizontalSingleColumnCard(
    columns: Int,
    style: SingleColumnCardStyle,
): Boolean = columns == 1 && style == SingleColumnCardStyle.HORIZONTAL

internal fun resolveHomeFeedCardLayout(
    style: HomeFeedCardStyle,
    gridColumns: Int = 2,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    nativeMiuix: Boolean = false,
    homeGrid: Boolean = false,
): HomeFeedCardLayout {
    val coverAspectRatio = resolveHomeFeedCoverAspectRatio(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    val density = resolveHomeFeedCardDensityPolicy(
        style = style,
        gridColumns = gridColumns,
        widthSizeClass = widthSizeClass,
    )
    if (homeGrid) {
        return HomeFeedCardLayout(
            coverAspectRatio = HOME_FEED_OFFICIAL_COVER_ASPECT_RATIO,
            outerPaddingDp = HOME_GRID_GAP_DP,
            itemSpacingDp = HOME_GRID_GAP_DP,
            storyCardHorizontalPaddingDp = HOME_GRID_GAP_DP,
            density = density,
            cardCornerOverrideDp = 4,
        )
    }
    return HomeFeedCardLayout(
        coverAspectRatio = coverAspectRatio,
        outerPaddingDp = 12,
        itemSpacingDp = 6,
        verticalItemSpacingDp = 8,
        storyCardHorizontalPaddingDp = 12,
        density = density,
        cardCornerOverrideDp = 4,
    )
}
