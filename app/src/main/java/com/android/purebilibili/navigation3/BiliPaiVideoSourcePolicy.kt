package com.android.purebilibili.navigation3

internal data class BiliPaiVideoSource(
    val route: String?,
    val key: String?
)

internal fun resolveBiliPaiVideoSource(
    bvid: String,
    explicitSourceRoute: String?,
    currentKey: BiliPaiNavKey?,
    previousSourceRoute: String?
): BiliPaiVideoSource {
    val route = normalizeBiliPaiVideoSourceRoute(
        explicitSourceRoute ?: when (currentKey) {
            // A nested link returns to its immediate parent. The parent's list origin is
            // retained separately in BiliPaiReturnSessionState, not borrowed by the child.
            is BiliPaiNavKey.VideoDetail -> "video/${currentKey.bvid}"
            null -> previousSourceRoute
            else -> currentKey.toLegacyRoute()
        }
    )
    return BiliPaiVideoSource(
        route = route,
        key = route?.takeIf { bvid.isNotBlank() }?.let { "$it:$bvid" }
    )
}

internal fun normalizeBiliPaiVideoSourceRoute(route: String?): String? {
    val normalized = route?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return if (normalized.startsWith("home?category=")) {
        normalized
    } else {
        normalized.substringBefore("?")
    }
}

/** Related-detail hops use source route `video/{parentBvid}`. */
internal fun isRelatedVideoCardMorphSourceRoute(sourceRoute: String?): Boolean {
    val route = sourceRoute?.substringBefore('?')?.trim().orEmpty()
    return route.startsWith("video/")
}

/**
 * Card morph mode is part of the navigation meaning, not a card-local animation choice.
 * Every video-card source, including a related card inside a retained detail page, uses the same
 * whole-card treatment so cover and metadata always travel as one visual unit.
 */
internal enum class BiliPaiVideoCardMorphMode {
    NONE,
    PRIMARY_WHOLE_CARD,
}

internal fun resolveBiliPaiVideoCardMorphMode(
    cardTransitionEnabled: Boolean,
    reduceMotion: Boolean,
    sourceRoute: String?,
    hasUsableSourceBounds: Boolean,
): BiliPaiVideoCardMorphMode {
    if (
        !cardTransitionEnabled ||
        reduceMotion ||
        sourceRoute?.substringBefore('?').isNullOrBlank() ||
        !hasUsableSourceBounds
    ) {
        return BiliPaiVideoCardMorphMode.NONE
    }
    return BiliPaiVideoCardMorphMode.PRIMARY_WHOLE_CARD
}
