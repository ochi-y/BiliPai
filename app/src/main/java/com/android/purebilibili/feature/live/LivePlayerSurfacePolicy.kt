package com.android.purebilibili.feature.live

/** 根据 HDR 与共享容器转场需求选择直播播放器的输出 Surface 类型。 */
internal fun shouldUseTextureSurfaceForLivePlayer(
    hasSharedTransitionScope: Boolean,
    hasAnimatedVisibilityScope: Boolean,
    requiresHdrSurfaceOutput: Boolean = false,
    preferCompatibleTextureSurface: Boolean = com.android.purebilibili.core.util.prefersTextureVideoSurface(),
    hasContainerTransition: Boolean = false,
): Boolean {
    return !requiresHdrSurfaceOutput && (preferCompatibleTextureSurface || hasContainerTransition ||
        (hasSharedTransitionScope && hasAnimatedVisibilityScope))
}
