package com.android.purebilibili.core.store


/**
 * Global liquid-glass reuse master switch ("安卓液态玻璃").
 * When enabled, every reusable chrome surface shares the bottom-bar liquid material.
 */
internal fun resolveGlobalLiquidGlassReuseEnabled(
    androidNativeLiquidGlassEnabled: Boolean
): Boolean = androidNativeLiquidGlassEnabled

internal enum class LiquidGlassReuseSurface {
    HOME_BOTTOM_BAR,
    COMMENT_BOTTOM_BAR,
    HOME_TOP_DOCK,
    HOME_SEARCH,
}

internal fun resolveEffectiveHomeSettings(
    homeSettings: HomeSettings,
): HomeSettings = homeSettings
