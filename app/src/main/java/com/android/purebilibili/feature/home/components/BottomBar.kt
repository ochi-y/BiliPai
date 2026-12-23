// 文件路径: feature/home/components/BottomBar.kt
package com.android.purebilibili.feature.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize

import com.android.purebilibili.core.ui.animation.rememberLiquidIndicatorWobble
import com.android.purebilibili.core.ui.animation.liquidWobbleScaleX
import com.android.purebilibili.core.ui.animation.liquidWobbleScaleY

import com.android.purebilibili.core.ui.resolveMatchedLiquidIndicatorHeightDp
import com.android.purebilibili.core.ui.AppSpacingTokens

import com.android.purebilibili.core.ui.OpticalContrastPalette

import android.os.Build
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.MaterialTheme
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.appTabularNumberTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.android.purebilibili.R
import com.android.purebilibili.navigation.ScreenRoutes
import com.android.purebilibili.core.ui.rememberDecorativeAnimationGate
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import com.android.purebilibili.core.ui.blur.shouldAllowHomeChromeLiquidGlass
import com.android.purebilibili.core.ui.blur.BlurStyles
import com.android.purebilibili.core.ui.adaptive.MotionTier
import com.android.purebilibili.core.ui.resolveGlobalWallpaperProtectiveColor
import com.android.purebilibili.core.util.HapticType
import com.android.purebilibili.core.util.rememberHapticFeedback
import com.android.purebilibili.core.theme.iOSSystemGray6
import com.android.purebilibili.core.theme.iOSRed

import com.android.purebilibili.feature.home.HomeVisualPalette
import com.android.purebilibili.core.ui.motion.resolveBottomBarMotionSpec
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.AppSurfaceTokens
import androidx.compose.ui.Modifier.Companion.then
import com.android.purebilibili.core.store.BottomBarLiquidGlassPreset
import com.android.purebilibili.core.store.LiquidGlassStyle // [New] Top-level enum
import androidx.compose.animation.core.EaseOut
import kotlin.math.sign

/**
 * 底部导航项枚举。图标由当前主题的导航图标策略统一解析。
 */
enum class BottomNavItem(
    val label: String,
    @StringRes val labelRes: Int,
    @StringRes val contentDescriptionRes: Int,
    val legacyAliases: List<String> = emptyList(),
    val route: String // [新增] 路由地址
) {
    HOME(
        "推荐",
        R.string.bottom_nav_home,
        R.string.bottom_nav_home,
        emptyList(),
        ScreenRoutes.Home.route
    ),
    DYNAMIC(
        "动态",
        R.string.bottom_nav_dynamic,
        R.string.bottom_nav_dynamic,
        emptyList(),
        ScreenRoutes.Dynamic.route
    ),
    STORY(
        "刷视频",
        R.string.bottom_nav_story,
        R.string.bottom_nav_story,
        emptyList(),
        ScreenRoutes.Story.baseRoute
    ),
    HISTORY(
        "历史",
        R.string.bottom_nav_history,
        R.string.bottom_nav_history_desc,
        listOf("历史记录"),
        ScreenRoutes.History.route
    ),
    PROFILE(
        "我的",
        R.string.bottom_nav_profile,
        R.string.bottom_nav_profile_desc,
        listOf("个人中心"),
        ScreenRoutes.Profile.route
    ),
    FAVORITE(
        "收藏",
        R.string.bottom_nav_favorite,
        R.string.bottom_nav_favorite_desc,
        listOf("收藏夹"),
        ScreenRoutes.Favorite.route
    ),
    FAVORITE_SUBSCRIBED(
        "合集订阅",
        R.string.bottom_nav_favorite_subscribed,
        R.string.bottom_nav_favorite_subscribed_desc,
        listOf("订阅合集", "订阅收藏夹"),
        ScreenRoutes.FavoriteSubscribed.route
    ),
    SUBSCRIPTIONS(
        "订阅",
        R.string.bottom_nav_subscriptions,
        R.string.bottom_nav_subscriptions_desc,
        listOf("订阅源", "RSS"),
        ScreenRoutes.Subscriptions.route
    ),
    LIVE(
        "直播",
        R.string.bottom_nav_live,
        R.string.bottom_nav_live,
        emptyList(),
        ScreenRoutes.LiveList.route
    ),
    WATCHLATER(
        "稍后看",
        R.string.bottom_nav_watch_later,
        R.string.bottom_nav_watch_later_desc,
        listOf("稍后再看"),
        ScreenRoutes.WatchLater.route
    ),
    SETTINGS(
        "设置",
        R.string.bottom_nav_settings,
        R.string.bottom_nav_settings,
        emptyList(),
        ScreenRoutes.Settings.route
    ),
    PLUGINS(
        "插件",
        R.string.plugins_center_title,
        R.string.plugins_center_title,
        listOf("插件中心"),
        ScreenRoutes.PluginsSettings.createRoute()
    )
}

@Composable
internal fun resolveBottomNavItemLabel(
    item: BottomNavItem,
    customLabels: Map<String, String> = emptyMap(),
): String = customLabels[item.name]?.takeIf(String::isNotBlank) ?: stringResource(item.labelRes)

internal data class AndroidNativeBottomBarTuning(
    val cornerRadiusDp: Float,
    val shellShadowElevationDp: Float,
    val shellBlurRadiusDp: Float,
    val shellSurfaceAlpha: Float,
    val outerHorizontalPaddingDp: Float,
    val innerHorizontalPaddingDp: Float,
    val indicatorHeightDp: Float,
    val indicatorLensRadiusDp: Float
)

internal fun resolveSharedBottomBarCapsuleShape(): androidx.compose.ui.graphics.Shape =
    AppShapes.SelectionIndicator

/** 浮动 dock 内容水平内边距：对齐系统桌面浮动底栏的 12dp 基准，玻璃与原生路径共用。 */

internal fun resolveBiliPaiFloatingBottomBarContentPadding(): Dp = AppSpacingTokens.Medium

/** 浮动 dock 最小总宽下限，防止极少项数时胶囊缩得过短。 */

internal fun resolveBiliPaiFloatingBottomBarMinWidth(): Dp = 150.dp

internal fun resolveBiliPaiFloatingBottomBarWidth(
    containerWidth: Dp,
    itemCount: Int,
    minEdgePadding: Dp,
    labelMode: Int = 0,
    cornerRadius: Dp = AppSpacingTokens.DoubleExtraLarge
): Dp {
    val safeItemCount = itemCount.coerceAtLeast(1)
    val contentPadding = resolveBiliPaiFloatingBottomBarContentPadding()
    val minimumItemWidth = cornerRadius.coerceAtLeast(AppSpacingTokens.None) * 2
    val contentPreferredItemWidth = when (normalizeBottomBarLabelMode(labelMode)) {
        1 -> minimumItemWidth
        2 -> AppSpacingTokens.TripleExtraLarge + AppSpacingTokens.Large + AppSpacingTokens.ExtraSmall
        else -> AppSpacingTokens.TripleExtraLarge + AppSpacingTokens.ExtraLarge + AppSpacingTokens.ExtraSmall
    }
    val preferredItemWidth = maxOf(contentPreferredItemWidth, minimumItemWidth)
    val preferredWidth = (preferredItemWidth * safeItemCount) + (contentPadding * 2)
    val minimumWidth = (minimumItemWidth * safeItemCount) + (contentPadding * 2)
    val widthCap = (containerWidth - (minEdgePadding * 2)).coerceAtLeast(minimumWidth)
    return minOf(preferredWidth, widthCap)
        .coerceAtLeast(resolveBiliPaiFloatingBottomBarMinWidth())
        .coerceAtMost(containerWidth)
}

internal fun resolveBiliPaiBottomBarIndicatorHeight(dockHeight: Dp): Dp {
    // 照搬 HyperIsland 的静止几何：64dp 壳配 56dp 指示器，也就是指示器 = 壳高 × 56/64，
    // 静止时上下各留出 4dp（以 64dp 壳计）比例的垂直边距。
    // 原先的 minOf(dockHeight, 56dp) 会让 56dp 壳的指示器与壳同高，静止 inset 变成 0。
    // 按下 bloom 的绝对高度不受影响：resolveMatchedLiquidIndicatorPressedScale 以新基准换算。
    val scaledHeight = resolveMatchedLiquidIndicatorHeightDp(dockHeight.value)
    return minOf(dockHeight, scaledHeight.coerceAtLeast(1f).dp)
}

internal fun shouldUseBottomBarCombinedIndicatorBackdrop(
    preset: BottomBarLiquidGlassPreset
): Boolean {
    // IOS26_REFINED 在指示器路径上完全等价 BILIPAI_TUNED，仅在壳层材质链上有差异
    return when (preset) {
        BottomBarLiquidGlassPreset.BILIPAI_TUNED,
        BottomBarLiquidGlassPreset.IOS26_REFINED -> true
    }
}

internal fun resolveAndroidNativeBottomBarTuning(
    blurEnabled: Boolean,
    darkTheme: Boolean,
): AndroidNativeBottomBarTuning {
    return AndroidNativeBottomBarTuning(
        cornerRadiusDp = 32f,
        shellShadowElevationDp = if (darkTheme) 0.6f else 0.8f,
        shellBlurRadiusDp = if (blurEnabled) 12f else 0f,
        shellSurfaceAlpha = if (blurEnabled) 0.4f else 1f,
        outerHorizontalPaddingDp = 20f,
        innerHorizontalPaddingDp = 4f,
        indicatorHeightDp = 56f,
        indicatorLensRadiusDp = 24f
    )
}

internal fun resolveAndroidNativeBottomBarContainerColor(
    surfaceColor: Color,
    tuning: AndroidNativeBottomBarTuning,
    glassEnabled: Boolean,
    liquidGlassPreset: BottomBarLiquidGlassPreset = BottomBarLiquidGlassPreset.BILIPAI_TUNED,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f)
): Color {
    return resolveBottomBarGlassMaterialContainerColor(
        surfaceColor = surfaceColor,
        preset = liquidGlassPreset,
        glassEnabled = glassEnabled,
        fallbackAlpha = tuning.shellSurfaceAlpha,
        liquidGlassTuning = liquidGlassTuning
    )
}

internal fun resolveAndroidNativeFloatingBottomBarContainerColor(
    surfaceColor: Color,
    tuning: AndroidNativeBottomBarTuning,
    glassEnabled: Boolean,
    blurEnabled: Boolean,
    blurIntensity: com.android.purebilibili.core.ui.blur.BlurIntensity,
    liquidGlassPreset: BottomBarLiquidGlassPreset = BottomBarLiquidGlassPreset.BILIPAI_TUNED,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    globalWallpaperVisible: Boolean = false
): Color {
    val resolvedColor = if (glassEnabled) {
        resolveAndroidNativeBottomBarContainerColor(
            surfaceColor = surfaceColor,
            tuning = tuning,
            glassEnabled = true,
            liquidGlassPreset = liquidGlassPreset,
            liquidGlassTuning = liquidGlassTuning
        )
    } else {
        resolveBottomBarSurfaceColor(
            surfaceColor = surfaceColor,
            blurEnabled = blurEnabled,
            blurIntensity = blurIntensity
        )
    }
    if (!globalWallpaperVisible || resolvedColor.alpha == 0f) return resolvedColor
    val protectiveColor = resolveGlobalWallpaperProtectiveColor(
        baseColor = surfaceColor,
        lightAlpha = 0.68f,
        darkAlpha = 0.74f
    )
    return resolvedColor.copy(alpha = maxOf(resolvedColor.alpha, protectiveColor.alpha))
}

internal fun resolveAndroidNativeBottomBarGlassEnabled(
    liquidGlassEnabled: Boolean,
    blurEnabled: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT
): Boolean = liquidGlassEnabled && shouldAllowHomeChromeLiquidGlass(sdkInt)

internal fun resolveBiliPaiBottomBarShellColor(
    containerColor: Color,
    liquidGlassEnabled: Boolean,
    darkTheme: Boolean,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f)
): Color {
    return if (liquidGlassEnabled) {
        resolveBiliPaiBottomBarContainerColor(
            darkTheme = darkTheme,
            liquidGlassTuning = liquidGlassTuning,
            surfaceColor = containerColor,
        )
    } else {
        containerColor
    }
}

internal fun Modifier.biliPaiMiuixFloatingDockSurface(
    shape: androidx.compose.ui.graphics.Shape,
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    containerColor: Color,
    blurEnabled: Boolean,
    glassEnabled: Boolean,
    drawShellLens: Boolean = true,
    /** Scales shell lens refraction for short docks; 1f = full strength. */
    shellLensIntensity: Float = 1f,
    blurRadius: Dp,
    motionTier: MotionTier,
    isTransitionRunning: Boolean,
    forceLowBlurBudget: Boolean,
    liquidGlassPreset: BottomBarLiquidGlassPreset = BottomBarLiquidGlassPreset.BILIPAI_TUNED,
    isScrolling: Boolean = false,
    materialScrollProgress: Float = 0f,
    materialMotionProgress: Float = 0f,
    interactionState: com.android.purebilibili.core.ui.components.AppElasticPressState? = null,
    materialPressProgress: Float = 0f,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f)
): Modifier = this.background(containerColor, shape)

internal fun resolveAndroidNativeExportTintColor(
    themeColor: Color,
    darkTheme: Boolean,
    containerColor: Color = Color.Unspecified,
    glassEnabled: Boolean = false
): Color {
    return themeColor
}

internal fun resolveReadableBottomBarSkinForeground(
    preferredColor: Color,
    backgroundColor: Color,
): Color {
    val opaquePreferred = preferredColor.copy(alpha = 1f)
    if (bottomBarColorContrastRatio(opaquePreferred, backgroundColor) >= 3f) {
        return preferredColor
    }
    return listOf(OpticalContrastPalette.Shadow, OpticalContrastPalette.Highlight)
        .maxBy { candidate -> bottomBarColorContrastRatio(candidate, backgroundColor) }
}

private fun bottomBarColorContrastRatio(foreground: Color, background: Color): Float {
    val lighter = maxOf(foreground.luminance(), background.luminance())
    val darker = minOf(foreground.luminance(), background.luminance())
    return (lighter + 0.05f) / (darker + 0.05f)
}

internal fun resolveAndroidNativeIdleIndicatorSurfaceColor(
    darkTheme: Boolean
): Color {
    return if (darkTheme) {
        OpticalContrastPalette.Highlight.copy(alpha = 0.1f)
    } else {
        OpticalContrastPalette.Shadow.copy(alpha = 0.1f)
    }
}

internal fun resolveBiliPaiBottomBarContainerColor(
    darkTheme: Boolean,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    surfaceColor: Color? = null,
): Color {
    val surfaceContainer = surfaceColor ?: if (darkTheme) {
        HomeVisualPalette.BiliPaiDarkSurface
    } else {
        OpticalContrastPalette.Highlight
    }
    return surfaceContainer.copy(alpha = liquidGlassTuning.surfaceAlpha)
}

internal fun resolveBottomBarDarkTheme(backgroundColor: Color): Boolean {
    return backgroundColor.luminance() < 0.5f
}

internal fun normalizeBottomBarLabelMode(requestedLabelMode: Int): Int = when (requestedLabelMode) {
    0, 1, 2 -> requestedLabelMode
    else -> 0
}

internal const val BOTTOM_BAR_DYNAMIC_BADGE_DOT = -1

internal fun shouldShowBottomBarDynamicReminderBadge(
    item: BottomNavItem?,
    unreadCount: Int
): Boolean = item == BottomNavItem.DYNAMIC && unreadCount != 0

internal fun formatBottomBarDynamicReminderBadge(unreadCount: Int): String? {
    return when {
        unreadCount == BOTTOM_BAR_DYNAMIC_BADGE_DOT -> "•"
        unreadCount <= 0 -> null
        unreadCount > 99 -> "99+"
        else -> unreadCount.toString()
    }
}

internal data class BottomBarIndicatorVisualPolicy(
    val isInMotion: Boolean,
    val shouldRefract: Boolean,
    val useNeutralTint: Boolean
)

internal const val BOTTOM_BAR_INDICATOR_DRAG_SCALE_TARGET =
    com.android.purebilibili.core.ui.BottomBarReferencePressedScale

internal fun resolveBottomBarCaptureSafeInsetDp(
    indicatorWidthDp: Float,
    refractionHeightDp: Float,
    refractionAmountDp: Float,
    panelOffsetDp: Float,
    dragScaleTarget: Float = BOTTOM_BAR_INDICATOR_DRAG_SCALE_TARGET
): Float {
    val scaleOverflowDp = (
        indicatorWidthDp.coerceAtLeast(0f) *
            (dragScaleTarget.coerceAtLeast(1f) - 1f) /
            2f
        )
    return scaleOverflowDp +
        maxOf(refractionHeightDp, refractionAmountDp).coerceAtLeast(0f) +
        kotlin.math.abs(panelOffsetDp)
}

internal data class BottomBarRefractionMotionProfile(
    val progress: Float,
    val exportPanelOffsetFraction: Float,
    val indicatorPanelOffsetFraction: Float,
    val visiblePanelOffsetFraction: Float,
    val visibleSelectionEmphasis: Float,
    val exportSelectionEmphasis: Float,
    val exportCaptureWidthScale: Float
)

internal data class BottomBarBackdropPresetLensSpec(
    val refractionHeightDp: Float,
    val refractionAmountDp: Float
)

internal data class BottomBarItemMotionVisual(
    val coverage: Float,
    val scale: Float,
) {
    val themeWeight: Float get() = coverage
    val useSelectedIcon: Boolean get() = coverage >= 0.5f
    val selectedIconAlpha: Float get() = coverage
}

internal data class BottomBarIndicatorLayerTransform(
    val scaleX: Float,
    val scaleY: Float
)

internal fun resolveBottomBarIndicatorGlowAlpha(
    glassEnabled: Boolean,
    pressProgress: Float,
    motionProgress: Float = 0f
): Float {
    if (!glassEnabled) return 0f
    return maxOf(pressProgress, motionProgress).coerceIn(0f, 1f)
}

internal fun resolveBottomBarBackdropPresetIndicatorLens(
    progress: Float
): BottomBarBackdropPresetLensSpec {
    val clamped = progress.coerceIn(0f, 1f)
    return BottomBarBackdropPresetLensSpec(
        refractionHeightDp = 10f * clamped,
        refractionAmountDp = 14f * clamped
    )
}

@Suppress("UNUSED_PARAMETER")
internal fun resolveBottomBarIndicatorLayerTransform(
    motionProgress: Float,
    velocityItemsPerSecond: Float,
    isDragging: Boolean = true,
    dragScaleProgress: Float = if (isDragging) 1f else 0f,
    dragScaleTransform: BottomBarIndicatorLayerTransform? = null,
    dragScaleTarget: Float = BOTTOM_BAR_INDICATOR_DRAG_SCALE_TARGET,
    motionSpec: com.android.purebilibili.core.ui.motion.BottomBarMotionSpec = resolveBottomBarMotionSpec()
): BottomBarIndicatorLayerTransform {
    val clampedProgress = motionProgress.coerceIn(0f, 1f)
    val clampedDragScaleProgress = dragScaleProgress.coerceIn(0f, 1f)
    val baseScale = lerp(
        start = 1f,
        stop = dragScaleTarget.coerceAtLeast(1f),
        fraction = clampedDragScaleProgress
    )
    val baseScaleX = dragScaleTransform?.scaleX ?: baseScale
    val baseScaleY = dragScaleTransform?.scaleY ?: baseScale
    val velocity = if (isDragging || clampedDragScaleProgress > 0f) velocityItemsPerSecond else 0f
    return BottomBarIndicatorLayerTransform(
        scaleX = com.android.purebilibili.core.ui.animation.LiquidIndicatorMotion.scaleX(baseScaleX, velocity),
        scaleY = com.android.purebilibili.core.ui.animation.LiquidIndicatorMotion.scaleY(baseScaleY, velocity),
    )
}

/**
 * 指示器按下放大的进度。
 *
 * 照搬 HyperIsland LiquidGlassNavigationBar 的
 * `scaleXAnimation.animateTo(78f / 56f, spring(0.6f, 250f, 0.001f))`：
 * 进入与退出共用同一条 spring(0.6f, 250f)，不再使用 BiliPai 早先的
 * tween(90ms 进入 / 220ms 退出)。
 */

@Composable
internal fun rememberBottomBarIndicatorDragScaleProgress(
    isDragging: Boolean
): androidx.compose.runtime.State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(isDragging) {
        progress.animateTo(
            targetValue = if (isDragging) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.6f,
                stiffness = 250f,
                visibilityThreshold = 0.001f
            )
        )
    }
    return progress.asState()
}

/**
 * 指示器按下/拖拽放大的 X/Y 形变。
 *
 * 照搬 HyperIsland LiquidGlassNavigationBar 的两条独立 Animatable：
 * `scaleXAnimation.animateTo(78f / 56f, spring(0.6f, 250f, 0.001f))` 与
 * `scaleYAnimation.animateTo(78f / 56f, spring(0.7f, 250f, 0.001f))` ——
 * BiliPai 不再把两条弹簧压成单条 progress。
 */

@Composable
internal fun rememberBottomBarIndicatorLayerScaleTransform(
    active: Boolean,
    target: Float = BOTTOM_BAR_INDICATOR_DRAG_SCALE_TARGET
): androidx.compose.runtime.State<BottomBarIndicatorLayerTransform> {
    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    LaunchedEffect(active, target) {
        val resolvedTarget = if (active) target.coerceAtLeast(1f) else 1f
        launch { scaleX.animateTo(resolvedTarget, com.android.purebilibili.core.ui.animation.LiquidIndicatorMotion.scaleXSpec()) }
        launch { scaleY.animateTo(resolvedTarget, com.android.purebilibili.core.ui.animation.LiquidIndicatorMotion.scaleYSpec()) }
    }
    return remember(scaleX, scaleY) {
        derivedStateOf { BottomBarIndicatorLayerTransform(scaleX = scaleX.value, scaleY = scaleY.value) }
    }
}

@Suppress("UNUSED_PARAMETER")
internal fun resolveBottomBarItemCoverage(
    itemIndex: Int,
    indicatorPosition: Float,
    currentSelectedIndex: Int,
    motionProgress: Float
): Float {
    return (1f - abs(itemIndex.toFloat() - indicatorPosition)).coerceIn(0f, 1f)
}

internal fun resolveBottomBarItemMotionScale(
    coverage: Float,
    motionProgress: Float,
    maxScale: Float = 1.2f
): Float {
    val progress = motionProgress.coerceIn(0f, 1f)
    if (progress <= 0f) return 1f
    return lerp(1f, maxScale, coverage.coerceIn(0f, 1f) * progress)
}

internal fun resolveBottomBarItemMotionVisual(
    itemIndex: Int,
    indicatorPosition: Float,
    currentSelectedIndex: Int,
    motionProgress: Float,
    selectionEmphasis: Float,
    maxScale: Float = 1.2f
): BottomBarItemMotionVisual {
    val coverage = resolveBottomBarItemCoverage(
        itemIndex = itemIndex,
        indicatorPosition = indicatorPosition,
        currentSelectedIndex = currentSelectedIndex,
        motionProgress = motionProgress
    )
    return BottomBarItemMotionVisual(
        coverage = coverage,
        scale = resolveBottomBarItemMotionScale(
            coverage = coverage,
            motionProgress = motionProgress,
            maxScale = maxScale
        )
    )
}

internal fun resolveBottomBarRefractionMotionProfile(
    position: Float,
    velocity: Float,
    isDragging: Boolean,
    motionSpec: com.android.purebilibili.core.ui.motion.BottomBarMotionSpec = resolveBottomBarMotionSpec()
): BottomBarRefractionMotionProfile {
    val signedFractionalOffset = position - position.roundToInt().toFloat()
    val fractionalProgress = (abs(signedFractionalOffset) * 2f).coerceIn(0f, 1f)
    val speedProgress = (abs(velocity) / motionSpec.refraction.speedProgressDivisorPxPerSecond)
        .coerceIn(0f, 1f)
    val baseProgress = fractionalProgress.coerceAtLeast(speedProgress)
    val rawProgress = when {
        isDragging -> baseProgress.coerceAtLeast(motionSpec.refraction.dragProgressFloor)
        baseProgress > motionSpec.refraction.motionDeadzone -> baseProgress
        else -> 0f
    }
    if (rawProgress <= 0f) {
        return BottomBarRefractionMotionProfile(
            progress = 0f,
            exportPanelOffsetFraction = 0f,
            indicatorPanelOffsetFraction = 0f,
            visiblePanelOffsetFraction = 0f,
            visibleSelectionEmphasis = 1f,
            exportSelectionEmphasis = 1f,
            exportCaptureWidthScale = 1f
        )
    }

    val progress = (rawProgress * rawProgress * (3f - 2f * rawProgress)).coerceIn(0f, 1f)
    val direction = when {
        abs(velocity) > 24f -> sign(velocity)
        abs(signedFractionalOffset) > 0.001f -> sign(signedFractionalOffset)
        else -> 0f
    }
    val panelOffsetFraction = direction * EaseOut.transform(progress)

    return BottomBarRefractionMotionProfile(
        progress = progress,
        exportPanelOffsetFraction = panelOffsetFraction * 0.5f,
        indicatorPanelOffsetFraction = panelOffsetFraction,
        visiblePanelOffsetFraction = panelOffsetFraction * 0.25f,
        visibleSelectionEmphasis = lerp(1f, 0.28f, progress),
        exportSelectionEmphasis = lerp(1f, 0.52f, progress),
        exportCaptureWidthScale = lerp(1f, 1.16f, progress)
    )
}

internal fun resolveBottomBarMovingIndicatorSurfaceColor(isDarkTheme: Boolean): Color {
    return if (isDarkTheme) {
        iOSSystemGray6
    } else {
        OpticalContrastPalette.Highlight
    }
}

@Composable
internal fun CompactBottomBar(
    currentItem: BottomNavItem,
    visibleItems: List<BottomNavItem>,
    dynamicUnreadCount: Int,
    interactive: Boolean,
    onItemClick: (BottomNavItem) -> Unit,
    onHomeDoubleTap: () -> Unit,
    onDynamicDoubleTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surface = if (dark) Color(0xFF171719) else Color.White
    val divider = if (dark) Color(0xFF29292D) else Color(0xFFE3E5E7)
    val inactive = if (dark) Color(0xFF94949E) else Color(0xFF61666D)
    val haptic = rememberHapticFeedback(com.android.purebilibili.core.ui.AppHapticScene.NAVIGATION)
    var lastHomeClickMs by remember { mutableLongStateOf(0L) }
    var lastDynamicClickMs by remember { mutableLongStateOf(0L) }
    val resolvedItemClick: (BottomNavItem) -> Unit = { item ->
        val nowMs = SystemClock.elapsedRealtime()
        val isDynamicDoubleTap = resolveDynamicSideBarClickAction(
            item = item,
            nowMs = nowMs,
            lastDynamicClickMs = lastDynamicClickMs
        )
        if (isDynamicDoubleTap) {
            lastDynamicClickMs = 0L
            onDynamicDoubleTap()
        } else {
            when (
                resolveHomeSideBarClickAction(
                    item = item,
                    nowMs = nowMs,
                    lastHomeClickMs = lastHomeClickMs,
                )
            ) {
                HomeSideBarClickAction.HOME_DOUBLE_TAP -> {
                    lastHomeClickMs = 0L
                    onHomeDoubleTap()
                }
                HomeSideBarClickAction.NAVIGATE -> {
                    lastHomeClickMs = if (item == BottomNavItem.HOME) nowMs else 0L
                    onItemClick(item)
                }
            }
            if (item == BottomNavItem.DYNAMIC) {
                lastDynamicClickMs = nowMs
            }
        }
    }

    // 先铺实色再留出系统导航区，确保手势条和三键导航下方都不会露出列表。
    Box(
        modifier.fillMaxWidth()
            .background(surface)
            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
    ) {
        Row(
            Modifier.fillMaxWidth()
                .height(com.android.purebilibili.core.ui.AppBottomBarHeight)
                .selectableGroup()
        ) {
            visibleItems.forEach { item ->
                val selected = currentItem == item
                val tint = if (selected) Color(0xFFFB7299) else inactive
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .selectable(
                            selected = selected,
                            interactionSource = null,
                            indication = null,
                            enabled = interactive,
                            role = Role.Tab,
                            onClick = {
                                haptic(HapticType.LIGHT)
                                resolvedItemClick(item)
                            },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.size(23.dp)) {
                        androidx.compose.material3.Icon(
                            imageVector = resolveMaterialBottomBarIcon(item, selected),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (shouldShowBottomBarDynamicReminderBadge(item, dynamicUnreadCount)) {
                            formatBottomBarDynamicReminderBadge(dynamicUnreadCount)?.let { badge ->
                                BottomBarReminderBadge(
                                    badge,
                                    Modifier.align(Alignment.TopEnd)
                                        .offset(x = if (badge == "•") 3.dp else 12.dp, y = (-2).dp),
                                )
                            }
                        }
                    }
                    androidx.compose.material3.Text(
                        text = resolveBottomNavItemLabel(item),
                        color = tint,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().height(0.5.dp).background(divider))
    }
}

@Composable
internal fun BoxScope.BiliPaiMiuixBottomBarIndicatorLayer(
    visible: Boolean,
    dockContentAlpha: Float,
    indicatorTranslationXPx: Float,
    indicatorTranslationYPx: Float = 0f,
    indicatorPanelOffsetPx: Float,
    indicatorPanelOffsetYPx: Float = 0f,
    indicatorWidth: Dp,
    indicatorHeight: Dp = AppSpacingTokens.TripleExtraLarge + AppSpacingTokens.Small,
    shellShape: androidx.compose.ui.graphics.Shape,
    liquidGlassPreset: BottomBarLiquidGlassPreset,
    contentBackdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    indicatorLensSpec: BottomBarBackdropPresetLensSpec,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    effectivePressProgress: Float,
    indicatorIdleSurfaceColor: Color,
    glassEnabled: Boolean,
    indicatorEffectsEnabled: Boolean = glassEnabled,
    motionProgress: Float,
    velocityItemsPerSecond: Float,
    isDragging: Boolean,
    indicatorLayerScaleProgress: Float,
    indicatorLayerScaleTransform: BottomBarIndicatorLayerTransform? = null,
    dragScaleTarget: Float = BOTTOM_BAR_INDICATOR_DRAG_SCALE_TARGET,
    bottomBarMotionSpec: com.android.purebilibili.core.ui.motion.BottomBarMotionSpec,
    isDarkTheme: Boolean,
    swapMotionAxes: Boolean = false,
    opticalShellExtentDp: Float? = null,
    indicatorScaleTransformProvider: (() -> BottomBarIndicatorLayerTransform)? = null,
    indicatorAlignment: Alignment = Alignment.CenterStart,
    interactionModifier: Modifier = Modifier,
    wobblePosition: (() -> Float)? = null,
    wobbleSelection: (() -> Any?)? = null,
    wobbleReady: (() -> Boolean)? = null,
    wobbleLastIndex: Int = -1,
) {
    if (!visible) return
    val opticalProgress = resolveSharedLiquidIndicatorLensProgress(
        pressProgress = effectivePressProgress,
        motionProgress = motionProgress,
        isDragging = isDragging,
    )
    val effectiveIndicatorEffectsEnabled = indicatorEffectsEnabled
    // 额外形变仅属于玻璃材质，关闭独立开关时沿用原有光学与缩放进度。
    val wobbleEnabled = glassEnabled && effectiveIndicatorEffectsEnabled &&
        com.android.purebilibili.core.ui.animation.LocalLiquidIndicatorWobbleEnabled.current
    val motionExtentPx = with(LocalDensity.current) {
        (if (swapMotionAxes) indicatorHeight else indicatorWidth).toPx().coerceAtLeast(1f)
    }
    // Only the glass tail uses this gate; native transforms and timings remain unchanged.
    val canRecoil: () -> Boolean = {
        !isDragging && (wobbleReady?.invoke() ?: (
            effectivePressProgress <= 0.001f && abs(velocityItemsPerSecond) <= 0.01f &&
                indicatorLayerScaleProgress <= 0.001f &&
                abs((indicatorLayerScaleTransform?.scaleX ?: 1f) - 1f) <= 0.001f &&
                abs((indicatorLayerScaleTransform?.scaleY ?: 1f) - 1f) <= 0.001f
            ))
    }
    val wobble = rememberLiquidIndicatorWobble(
        enabled = wobbleEnabled,
        geometryKey = swapMotionAxes to wobbleLastIndex,
        canSettle = canRecoil,
        selectionKey = { wobbleSelection?.invoke() },
        interactionActive = { isDragging },
    ) {
        wobblePosition?.invoke() ?:
            ((if (swapMotionAxes) indicatorTranslationYPx else indicatorTranslationXPx) / motionExtentPx)
    }
    val rawIndicatorLayerTransform: () -> BottomBarIndicatorLayerTransform = {
        if (effectiveIndicatorEffectsEnabled) {
            resolveBottomBarIndicatorLayerTransform(
                motionProgress = motionProgress,
                velocityItemsPerSecond = velocityItemsPerSecond *
                    if (glassEnabled && !isDragging) wobble.velocityWeight else 1f,
                isDragging = isDragging,
                dragScaleProgress = indicatorLayerScaleProgress,
                dragScaleTransform = indicatorScaleTransformProvider?.invoke() ?: indicatorLayerScaleTransform,
                dragScaleTarget = dragScaleTarget,
                motionSpec = bottomBarMotionSpec,
            )
        } else {
            BottomBarIndicatorLayerTransform(scaleX = 1f, scaleY = 1f)
        }
    }
    val indicatorLayerTransform: () -> BottomBarIndicatorLayerTransform = {
        val rawTransform = rawIndicatorLayerTransform()
        if (swapMotionAxes) {
            BottomBarIndicatorLayerTransform(
                scaleX = rawTransform.scaleY,
                scaleY = rawTransform.scaleX,
            )
        } else {
            rawTransform
        }
    }
    val recoilStretch: () -> Float = {
        com.android.purebilibili.core.ui.animation.resolveLiquidIndicatorRecoilStretch(
            wobble.value, canRecoil(),
        )
    }
    val layerScaleX: () -> Float = {
        if (!glassEnabled) indicatorLayerTransform().scaleX
        else if (swapMotionAxes) liquidWobbleScaleY(indicatorLayerTransform().scaleX, recoilStretch())
        else liquidWobbleScaleX(indicatorLayerTransform().scaleX, recoilStretch())
    }
    val layerScaleY: () -> Float = {
        if (!glassEnabled) indicatorLayerTransform().scaleY
        else if (swapMotionAxes) liquidWobbleScaleX(indicatorLayerTransform().scaleY, recoilStretch())
        else liquidWobbleScaleY(indicatorLayerTransform().scaleY, recoilStretch())
    }
    val opticalProgressProvider: () -> Float = {
        if (glassEnabled) maxOf(
            opticalProgress,
            com.android.purebilibili.core.ui.animation.liquidIndicatorShapeProgress(
                layerScaleX(), layerScaleY(), dragScaleTarget,
            ),
        ) else opticalProgress
    }
    val indicatorBackdrop = if (!glassEnabled) {
        null
    } else if (shouldUseBottomBarCombinedIndicatorBackdrop(liquidGlassPreset)) {
        contentBackdrop
    } else {
        backdrop
    }
    val gravityGate = if (glassEnabled) {
        com.android.purebilibili.core.ui.rememberDecorativeAnimationGate()
    } else null
    val latestOpticalProgress = rememberUpdatedState(opticalProgressProvider)
    val highlightActive = if (glassEnabled) {
        if (swapMotionAxes) {
            effectivePressProgress > 0.001f
        } else {
            remember {
                derivedStateOf { latestOpticalProgress.value() > 0.001f }
            }.value
        }
    } else false
    Box(
        modifier = Modifier
            .alpha(dockContentAlpha)
            .graphicsLayer {
                translationX = indicatorTranslationXPx + indicatorPanelOffsetPx
                translationY = indicatorTranslationYPx + indicatorPanelOffsetYPx
                if (glassEnabled && wobbleLastIndex >= 0) {
                    val shift = com.android.purebilibili.core.ui.animation.liquidWobbleEdgeTranslationPx(
                        recoilStretch(), wobblePosition?.invoke() ?: 0f, wobbleLastIndex,
                        if (swapMotionAxes) size.height else size.width, 4.dp.toPx(),
                        baseScale = if (swapMotionAxes) indicatorLayerTransform().scaleY else indicatorLayerTransform().scaleX,
                    )
                    if (swapMotionAxes) translationY += shift else translationX += shift
                }
                if (indicatorBackdrop == null && effectiveIndicatorEffectsEnabled) {
                    scaleX = layerScaleX()
                    scaleY = layerScaleY()
                }
            }
            .width(indicatorWidth)
            .height(indicatorHeight)
            .align(indicatorAlignment)
            .zIndex(2f)
            .then(gravityGate?.modifier ?: Modifier)
            .then(interactionModifier)
            .run {
                if (indicatorBackdrop != null) {
                    floatingDockIndicatorOptics(
                        backdrop = indicatorBackdrop,
                        shape = shellShape,
                        thickness = if (swapMotionAxes) indicatorWidth else indicatorHeight,
                        shellExtent = if (swapMotionAxes) {
                            (opticalShellExtentDp ?: (indicatorWidth.value * 64f / 56f)).dp
                        } else (indicatorHeight.value * 64f / 56f).dp,
                        tuning = liquidGlassTuning,
                        darkTheme = isDarkTheme,
                        progressProvider = opticalProgressProvider,
                        scaleXProvider = layerScaleX,
                        scaleYProvider = layerScaleY,
                        vertical = swapMotionAxes,
                        // 仅玻璃材质取消缝隙遮罩，原生路径保留共享默认行为。
                        gapOnlyDispersion = !glassEnabled,
                        highlightAlphaProvider = {
                            when {
                                swapMotionAxes -> effectivePressProgress.coerceIn(0f, 1f)
                                glassEnabled -> opticalProgressProvider()
                                isDragging -> opticalProgress
                                else -> 0f
                            }
                        },
                        idleColor = indicatorIdleSurfaceColor,
                    )
                } else {
                    this
                }
            }
    )
}

@Composable
internal fun resolveMaterialBottomBarIcon(
    item: BottomNavItem,
    selected: Boolean
): ImageVector = when (item) {
    BottomNavItem.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    BottomNavItem.DYNAMIC -> if (selected) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone
    BottomNavItem.STORY -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircleOutline
    BottomNavItem.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
    BottomNavItem.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    BottomNavItem.FAVORITE -> if (selected) Icons.Filled.CollectionsBookmark else Icons.Outlined.CollectionsBookmark
    BottomNavItem.FAVORITE_SUBSCRIBED -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
    BottomNavItem.SUBSCRIPTIONS -> ImageVector.vectorResource(R.drawable.ms_rss_feed_24)
    BottomNavItem.LIVE -> if (selected) BottomBarLiveIconFilled else BottomBarLiveIconOutlined
    BottomNavItem.WATCHLATER -> if (selected) Icons.Filled.WatchLater else Icons.Outlined.WatchLater
    BottomNavItem.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
    BottomNavItem.PLUGINS -> if (selected) Icons.Filled.Extension else Icons.Outlined.Extension
}

@Composable
internal fun resolveHomeNavigationBarIcon(
    item: BottomNavItem,
    selected: Boolean
): ImageVector = resolveMiuixBottomNavigationIcon(item, selected)

@Composable
private fun BottomBarReminderBadge(
    badgeText: String,
    modifier: Modifier = Modifier,
) {
    val isDot = badgeText == "•"
    Box(
        modifier = modifier
            .size(if (isDot) 7.dp else 18.dp)
            .background(iOSRed, CircleShape)
            .border(1.dp, AppSurfaceTokens.cardContainer(), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // 红点模式直接画实心圆；数字模式限制为 99+，保持等宽等高的正圆。
        if (!isDot) {
            AppText(
                text = badgeText,
                tapToCopyEnabled = false,
                color = OpticalContrastPalette.Highlight,
                style = appTabularNumberTextStyle(),
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

internal fun resolveBottomBarSurfaceColor(
    surfaceColor: Color,
    blurEnabled: Boolean,
    blurIntensity: com.android.purebilibili.core.ui.blur.BlurIntensity
): Color {
    val alpha = if (blurEnabled) {
        BlurStyles.getBackgroundAlpha(blurIntensity)
    } else {
        return surfaceColor
    }
    return surfaceColor.copy(alpha = alpha)
}
