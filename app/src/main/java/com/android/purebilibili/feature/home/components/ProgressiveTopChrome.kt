package com.android.purebilibili.feature.home.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.performance.isLowBlurBudgetForced
import com.android.purebilibili.core.ui.wallpaper.resolveWallpaperProtectionAlpha
import com.android.purebilibili.core.ui.wallpaper.sharedGlobalWallpaperBackground

internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP = 10f
internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_START_FRACTION = 0f
internal const val BILIPAI_PROGRESSIVE_TOP_BLUR_FALLOFF_CURVE = 1.25f
private const val BILIPAI_PROGRESSIVE_TOP_BLUR_MIN_EXTENSION_DP = 20f
private const val BILIPAI_PROGRESSIVE_TOP_BLUR_EXTRA_EXTENSION_DP = 28f
private val BiliPaiProgressiveTopBlurShape = RoundedCornerShape(
    bottomStart = 28.dp,
    bottomEnd = 28.dp,
)


internal fun shouldUseBiliPaiProgressiveTopBlur(
    enabled: Boolean,
    hasBackdrop: Boolean,
    sdkInt: Int = Build.VERSION.SDK_INT,
    blurRadiusDp: Float = BILIPAI_PROGRESSIVE_TOP_BLUR_RADIUS_DP,
): Boolean = enabled && hasBackdrop && sdkInt >= Build.VERSION_CODES.TIRAMISU &&
    blurRadiusDp.isFinite() && blurRadiusDp > 0.001f

internal enum class TopChromeFallback { NONE, THEME, WALLPAPER }

internal fun resolveTopChromeFallback(
    progressiveBlurActive: Boolean,
    headerBlurActive: Boolean,
    liquidGlassActive: Boolean = false,
    wallpaperVisible: Boolean = false,
): TopChromeFallback = when {
    progressiveBlurActive || headerBlurActive || liquidGlassActive -> TopChromeFallback.NONE
    wallpaperVisible -> TopChromeFallback.WALLPAPER
    else -> TopChromeFallback.THEME
}

internal fun resolveProgressiveTopBlurBottomExtension(
    enabled: Boolean,
    endFraction: Float,
): Dp = if (enabled) {
    (
        BILIPAI_PROGRESSIVE_TOP_BLUR_MIN_EXTENSION_DP +
            endFraction.coerceIn(0f, 1f) * BILIPAI_PROGRESSIVE_TOP_BLUR_EXTRA_EXTENSION_DP
    ).dp
} else {
    0.dp
}

/** 仅在壁纸实际属于当前顶栏背景时取色，避免个人头图被全局壁纸染色。 */
@androidx.compose.runtime.Composable
internal fun currentTopChromeWallpaperPalette(surfaceColor: Color): com.android.purebilibili.feature.home.components.cards.WallpaperPalette? {
    if (surfaceColor.alpha <= 0f) return null
    val route = com.android.purebilibili.core.ui.transition.LocalVideoCardSharedElementSourceRoute.current
        ?.substringBefore('?')?.substringBefore('/')
    val visible = com.android.purebilibili.core.ui.LocalGlobalWallpaperBackdropVisible.current || route == "home"
    if (!visible || route == "profile") return null
    return com.android.purebilibili.feature.home.components.cards.LocalWallpaperPalette.current
}

internal const val NON_GLASS_PROGRESSIVE_TOP_SCRIM_ALPHA = 0.78f

/** 关闭液态玻璃且启用顶部渐进模糊时，在顶部叠加柔和背景遮罩，保证状态栏与顶栏文字清晰可读。 */
internal fun shouldApplyNonGlassProgressiveTopScrim(
    liquidGlassActive: Boolean,
    progressiveBlurActive: Boolean,
    headerBlurActive: Boolean,
): Boolean = !liquidGlassActive && progressiveBlurActive && !headerBlurActive

/**
 * Draws the shared gradient beyond the chrome without enlarging its layout or touch region.
 *
 * When [extendBelowBounds] is false (default) the progressive blur is confined to the chrome's own height
 * and does not bleed below its bottom edge into content or lists under the bar.
 * The blur effect inside the chrome itself is unchanged.
 */
@androidx.compose.runtime.Composable
internal fun BiliPaiImmersiveTopBar(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    enabled: Boolean,
    /** True only when a real Haze effect is attached and ready to render. */
    headerBlurActive: Boolean = false,
    liquidGlassActive: Boolean = false,
    modifier: Modifier = Modifier,
    surfaceColor: Color = MaterialTheme.colorScheme.background,
    fadeEnabled: Boolean? = null,
    extendBelowBounds: Boolean = false,
    opaqueBackgroundFallback: Boolean = true,
    wallpaperBackgroundFallback: Boolean = false,
    progressiveCompositeEnabled: Boolean = true,
    iconSurfaceColor: Color = Color.Transparent,
    content: @androidx.compose.runtime.Composable () -> Unit,
) {
    val themeConfig = com.android.purebilibili.core.ui.LocalAppThemeConfig.current
    val active = shouldUseBiliPaiProgressiveTopBlur(enabled, backdrop != null) &&
        !isLowBlurBudgetForced()
    val solidFadeActive = (fadeEnabled ?: themeConfig.progressiveTopFadeEnabled) && !headerBlurActive
    val effectiveLiquidGlass = liquidGlassActive || themeConfig.liquidGlassEnabled
    val nonGlassProgressiveScrim = shouldApplyNonGlassProgressiveTopScrim(
        liquidGlassActive = effectiveLiquidGlass,
        progressiveBlurActive = active,
        headerBlurActive = headerBlurActive,
    )
    val wallpaperPalette = currentTopChromeWallpaperPalette(surfaceColor)
    val readability = wallpaperPalette?.readability
    // 渐隐取色属于顶部特效，玻璃和原生路径共用；特效关闭后的背景不参与。
    val baseFadeColor = resolveTopChromeFadeColor(
        surfaceColor = surfaceColor,
        foregroundColor = MaterialTheme.colorScheme.onSurface,
        blurred = active,
        backgroundColor = wallpaperPalette?.topColor,
        readabilityBand = readability?.top,
    )
    val fadeColor = if (nonGlassProgressiveScrim && surfaceColor.alpha > 0f) {
        baseFadeColor.copy(
            alpha = maxOf(baseFadeColor.alpha, NON_GLASS_PROGRESSIVE_TOP_SCRIM_ALPHA * surfaceColor.alpha),
        )
    } else {
        baseFadeColor
    }
    // Local protection is part of the enabled progressive material. With both effects off,
    // preserve the user's plain chrome choice; Haze continues to own its existing scrim.
    val drawProtectionFade = solidFadeActive ||
        nonGlassProgressiveScrim ||
        (active && !headerBlurActive && readability != null)
    val protectedFraction = when {
        readability != null -> 0.65f
        nonGlassProgressiveScrim -> 0.28f
        else -> 0f
    }
    val fadeBrush = if (drawProtectionFade) {
        remember(fadeColor, protectedFraction) {
            androidx.compose.ui.graphics.Brush.verticalGradient(
                colorStops = com.android.purebilibili.core.ui.blur.ProgressiveFadeDefaults.createStops(
                    fadeColor, protectedFraction = protectedFraction,
                ).toTypedArray(),
            )
        }
    } else null
    val fallback = if (opaqueBackgroundFallback) resolveTopChromeFallback(
        progressiveBlurActive = active || solidFadeActive,
        headerBlurActive = headerBlurActive,
        liquidGlassActive = liquidGlassActive,
        wallpaperVisible = wallpaperBackgroundFallback,
    ) else TopChromeFallback.NONE
    val fallbackColor = when (fallback) {
        TopChromeFallback.NONE -> Color.Transparent
        TopChromeFallback.THEME -> MaterialTheme.colorScheme.background.copy(alpha = 1f)
        TopChromeFallback.WALLPAPER -> readability?.top?.let { band ->
            surfaceColor.copy(alpha = resolveWallpaperProtectionAlpha(
                band, surfaceColor, MaterialTheme.colorScheme.onSurface, blurred = false,
            ))
        } ?: baseFadeColor
    }
    // 列表录制未就绪或暂停时，静态壁纸按窗口坐标回放，视频壁纸继续由根层绘制。
    val backing = if (fallback == TopChromeFallback.WALLPAPER) {
        Modifier.sharedGlobalWallpaperBackground(surfaceColor.copy(alpha = 0f))
    } else Modifier
    androidx.compose.foundation.layout.Box(
        modifier = backing.background(fallbackColor).then(modifier),
    ) {
        // 两种特效共用相同绘制边界：先绘制模糊，再叠加渐隐，不增加第二个测量层。
        // 不改变玻璃开关关闭时的原生布局，也不改变任一特效的独立开关。
        if (active || drawProtectionFade) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val extension = resolveProgressiveTopBlurBottomExtension(
                            enabled = extendBelowBounds,
                            endFraction = 1f,
                        ).roundToPx()
                        val extended = constraints.copy(
                            minHeight = constraints.minHeight + extension,
                            maxHeight = constraints.maxHeight + extension,
                        )
                        val placeable = measurable.measure(extended)
                        layout(placeable.width, placeable.height - extension) {
                            placeable.placeRelative(0, 0)
                        }
                    }

                    .then(if (fadeBrush != null) Modifier.background(fadeBrush) else Modifier),
            )
        }
        val iconBackground = if (fallback == TopChromeFallback.NONE) iconSurfaceColor
            else iconSurfaceColor.compositeOver(fallbackColor)
        androidx.compose.runtime.CompositionLocalProvider(
            com.android.purebilibili.core.ui.components.LocalAppTopBarSurfaceColor provides iconBackground,
            com.android.purebilibili.core.ui.LocalImmersiveTopChromeActive provides
                ((active || headerBlurActive) || solidFadeActive),
            com.android.purebilibili.core.ui.LocalProgressiveTopChromeActive provides
                (active || solidFadeActive),
            content = content,
        )
    }
}
