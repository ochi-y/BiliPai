// Shared BiliPai liquid-glass dock shell + moving indicator (theme-independent chrome).
// Used by FloatingBottomBar (bottom) and home top tabs so both share one material stack —
// no legacy backdrop / BottomBarGlassMaterialPreset / LiquidIndicator mix-ins.
package com.android.purebilibili.feature.home.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxSize

import com.android.purebilibili.core.ui.animation.rememberLiquidIndicatorWobble
import com.android.purebilibili.core.ui.animation.liquidWobbleScaleX
import com.android.purebilibili.core.ui.animation.liquidWobbleScaleY

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import com.android.purebilibili.core.ui.AppSurfaceTokens
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import kotlin.math.abs
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.android.purebilibili.feature.home.components.liquid.innerShadow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.android.purebilibili.core.ui.adaptive.MotionTier


/**
 * Outer floating dock shell — BiliPai FloatingBottomBar base layer:
 * dropShadow + tuning-driven vibrancy / blur / lens + gravity highlight.
 */
@Composable
internal fun Modifier.biliPaiFloatingDockShell(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    containerColor: Color,
    pressProgress: Float,
    panelOffsetPx: Float = 0f,
    shape: Shape = CircleShape,
    enabled: Boolean = true,
    blurEnabled: Boolean = false,
    motionTier: MotionTier = MotionTier.Normal,
    isTransitionRunning: Boolean = false,
    forceLowBlurBudget: Boolean = false,
    drawLens: Boolean = true,
    lensIntensity: Float = 1f,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    interactionLayerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    interactionState: com.android.purebilibili.core.ui.components.AppElasticPressState? = null,
    tint: Color = Color.Unspecified,
    darkTheme: Boolean? = null,
    // Opt-in for surfaces following an already animated theme palette. Keep the
    // native/default dock's existing black/white material unchanged.
    readabilitySurfaceColor: Color = Color.Unspecified,
): Modifier {
    return background(containerColor, shape)
}

/**
 * Hidden capture layer material — same shell glass as BiliPai foreground Row
 * Caller supplies layerBackdrop + alpha(0); material values match the visible shell.
 */
@Composable
internal fun Modifier.biliPaiFloatingDockCaptureSurface(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    containerColor: Color,
    panelOffsetPx: Float = 0f,
    shape: Shape = CircleShape,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
): Modifier {
    return background(containerColor, shape)
}
/** One optical recipe for the home indicator and every compact/vertical reuse. */
internal fun homeIndicatorOpticalScale(restHeightDp: Float): Float =
    (restHeightDp / com.android.purebilibili.core.ui.BottomBarReferenceIndicatorHeightDp).coerceIn(0f, 1f)


internal fun DrawScope.drawHomeIndicatorSurface(
    progress: Float,
    darkTheme: Boolean,
    idleColor: Color? = null,
) {
    val pressed = progress.coerceIn(0f, 1f)
    drawRect(
        color = idleColor ?: if (darkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.1f),
        alpha = 1f - pressed,
    )
    drawRect(Color.Black.copy(alpha = 0.03f * pressed))
}

/** 横纵 dock 共用同一透镜、色散、表面与阴影。形变和光学遮罩在绘制时读取相同的实时尺寸。 */
@Composable
internal fun Modifier.floatingDockIndicatorOptics(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    shape: Shape,
    thickness: Dp,
    shellExtent: Dp,
    tuning: LiquidGlassTuning,
    darkTheme: Boolean,
    progressProvider: () -> Float,
    scaleXProvider: () -> Float,
    scaleYProvider: () -> Float,
    highlightAlphaProvider: () -> Float,
    vertical: Boolean = false,
    shellScaleProvider: () -> Float = { 1f },
    idleColor: Color? = null,
    // 玻璃入口显式关闭缝隙遮罩；共享默认值保留原生调用行为。
    gapOnlyDispersion: Boolean = true,
): Modifier {
    return background(idleColor ?: androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer, shape)
}

/**
 * Moving liquid indicator — BiliPai FloatingBottomBar indicator box:
 * combined backdrop + tuning-driven lens + velocity stretch + innerShadow.
 */
@Composable
internal fun BoxScope.BiliPaiFloatingDockIndicator(
    translationXPxProvider: () -> Float,
    panelOffsetPxProvider: () -> Float,
    widthProvider: () -> Dp,
    height: Dp,
    dockHeight: Dp = height * 64f / 56f,
    gapOnlyDispersion: Boolean = true,
    combinedBackdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    pressProgressProvider: () -> Float,
    scaleXProvider: () -> Float,
    scaleYProvider: () -> Float,
    isDark: Boolean,
    shape: Shape = CircleShape,
    alignment: Alignment = Alignment.CenterStart,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    highlightEnabled: Boolean = true,
    wobbleEnabled: Boolean = false,
    wobblePositionProvider: () -> Float,
    wobbleSelectionProvider: () -> Int,
    wobbleLastIndex: Int = -1,
    wobbleEdgeInset: Dp = 4.dp,
    wobbleCanSettle: () -> Boolean,
    wobbleInteracting: Boolean = false,
    wobbleSelectionMotionActive: Boolean? = null,
) {
    val wobble = rememberLiquidIndicatorWobble(
        enabled = wobbleEnabled,
        geometryKey = wobbleLastIndex,
        canSettle = wobbleCanSettle,
        selectionKey = wobbleSelectionProvider,
        interactionActive = { wobbleInteracting },
        selectionMotionActive = { wobbleSelectionMotionActive },
        position = wobblePositionProvider,
    )
    val recoilStretch by remember(wobble, wobbleInteracting, wobbleCanSettle) {
        derivedStateOf {
            if (!wobble.enabled || wobbleInteracting) 0f else {
                com.android.purebilibili.core.ui.animation.resolveLiquidIndicatorRecoilStretch(
                    wobble.value, wobbleCanSettle(),
                )
            }
        }
    }
    val recoilDirection = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    Box(
        modifier = Modifier
            .align(alignment)
            .graphicsLayer {
                translationX = translationXPxProvider() + panelOffsetPxProvider() +
                    com.android.purebilibili.core.ui.animation.liquidWobbleEdgeTranslationPx(
                        recoilStretch, wobblePositionProvider(), wobbleLastIndex, size.width,
                        wobbleEdgeInset.toPx(), baseScale = scaleXProvider(),
                    ) * recoilDirection
            }
            .homeTopTabIndicatorWidth(widthProvider)
            .height(height)
            .zIndex(2f)
            .then(
                if (combinedBackdrop != null) {
                    Modifier.floatingDockIndicatorOptics(
                        backdrop = combinedBackdrop,
                        shape = shape,
                        thickness = height,
                        shellExtent = dockHeight,
                        tuning = liquidGlassTuning,
                        darkTheme = isDark,
                        progressProvider = pressProgressProvider,
                        scaleXProvider = {
                            liquidWobbleScaleX(
                                scaleXProvider(),
                                recoilStretch,
                            )
                        },
                        scaleYProvider = {
                            liquidWobbleScaleY(
                                scaleYProvider(),
                                recoilStretch,
                            )
                        },
                        highlightAlphaProvider = pressProgressProvider,
                        gapOnlyDispersion = gapOnlyDispersion,
                    )
                } else {
                    val solidCapsuleColor = if (!isDark) {
                        AppSurfaceTokens.surfaceContainer()
                    } else {
                        AppSurfaceTokens.surfaceContainerHighest()
                    }
                    Modifier
                        .then(
                            if (wobble.enabled) Modifier.graphicsLayer {
                                this.scaleX = liquidWobbleScaleX(1f, recoilStretch)
                                this.scaleY = liquidWobbleScaleY(1f, recoilStretch)
                            } else Modifier
                        )
                        .then(
                            if (!isDark) {
                                Modifier.dropShadow(
                                    shape = shape,
                                    shadow = Shadow(radius = 3.dp, color = Color.Black, alpha = 0.08f)
                                )
                            } else Modifier
                        )
                        .clip(shape)
                        .background(solidCapsuleColor, shape)
                }
            )
    )
}

/** The visible capsule and its drag target use the same width during layout. */
internal fun Modifier.homeTopTabIndicatorWidth(width: () -> Dp): Modifier = layout { measurable, constraints ->
    val widthPx = width().roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = widthPx, maxWidth = widthPx))
    layout(widthPx, placeable.height) { placeable.placeRelative(0, 0) }
}
