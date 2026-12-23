package com.android.purebilibili.core.ui.foldable
import com.android.purebilibili.navigation3.BiliPaiNavKey
enum class FoldableUnfoldFrostIntensity(val storageValue: String) {
    GENTLE("gentle"),
    STANDARD("standard"),
    RICH("rich");

    companion object {
        fun fromStorageValue(raw: String?): FoldableUnfoldFrostIntensity =
            entries.firstOrNull { it.storageValue.equals(raw, ignoreCase = true) } ?: STANDARD
    }
}

enum class FoldableUnfoldFoldMode(val storageValue: String) {
    AUTO("auto"),
    SYMMETRIC("symmetric"),
    SINGLE_LEFT("single_left"),
    SINGLE_RIGHT("single_right");

    companion object {
        fun fromStorageValue(raw: String?): FoldableUnfoldFoldMode =
            entries.firstOrNull { it.storageValue.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

internal fun isSurfaceViewPlaybackNavKey(key: BiliPaiNavKey?): Boolean = when (key) {
    is BiliPaiNavKey.VideoDetail,
    is BiliPaiNavKey.BangumiPlayer,
    is BiliPaiNavKey.Live,
    is BiliPaiNavKey.OfflineVideoPlayer,
    is BiliPaiNavKey.ExternalMedia,
    is BiliPaiNavKey.Story -> true
    else -> false
}
