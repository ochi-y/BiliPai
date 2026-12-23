package com.android.purebilibili.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.ui.motion.rubberBandDistance

internal enum class AppPullRefreshIndicatorRenderer {
    MATERIAL3,
    MIUIX,
}

enum class AppPullRefreshMotionStyle { CUPERTINO, PLATFORM }

enum class AppPullRefreshIndicatorStyle {
    CUPERTINO,
    MATERIAL_DEFAULT,
    MATERIAL_SCREENSHOT_HANDLE,
    MIUIX_NATIVE,
}

data class AppPullRefreshProfile(
    val motionStyle: AppPullRefreshMotionStyle,
    val indicatorStyle: AppPullRefreshIndicatorStyle,
)

fun resolveAppPullRefreshProfile(
    renderer: PresetPrimitiveRenderer,
): AppPullRefreshProfile = AppPullRefreshProfile(
        AppPullRefreshMotionStyle.PLATFORM,
        AppPullRefreshIndicatorStyle.MATERIAL_DEFAULT,
    )

@Composable
fun rememberAppPullRefreshProfile(): AppPullRefreshProfile =
    resolveAppPullRefreshProfile(rememberPresetPrimitiveRenderer())

internal fun resolveAppPullRefreshIndicatorRenderer(
    uiStyle: AppUiStyle,
): AppPullRefreshIndicatorRenderer = AppPullRefreshIndicatorRenderer.MATERIAL3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPullRefreshLoadingIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    PullToRefreshDefaults.Indicator(
            state = state,
            isRefreshing = isRefreshing,
            modifier = modifier,
            color = AppContentColors.accent(),
        )
}

/** Miuix 下拉弧线张力扫角：拉距 0..1 连续生长至 280°，越界继续按渐近橡皮筋逼近 305°。 */
fun resolveMiuixPullArcSweepDegrees(
    distanceFraction: Float,
    isRefreshing: Boolean,
): Float {
    if (isRefreshing) return 270f
    if (!distanceFraction.isFinite() || distanceFraction <= 0f) return 0f
    if (distanceFraction <= 1f) return 280f * distanceFraction
    return 280f + rubberBandDistance(
        rawDistancePx = (distanceFraction - 1f) * 45f,
        maxOffsetPx = 25f,
    )
}

/** Miuix 下拉指示器缩放：随拉距从 0.55x 生长至 1.0x，越界轻度蓄力微胀至 < 1.08x，刷新态平滑回落 1.0x。 */
fun resolveMiuixPullIndicatorScale(
    distanceFraction: Float,
    isRefreshing: Boolean,
): Float {
    if (isRefreshing) return 1f
    if (!distanceFraction.isFinite() || distanceFraction <= 0f) return 0f
    if (distanceFraction <= 1f) return 0.55f + 0.45f * distanceFraction
    return 1f + rubberBandDistance(
        rawDistancePx = (distanceFraction - 1f) * 0.14f,
        maxOffsetPx = 0.08f,
    )
}

@Composable
fun AppPullRefreshLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = AppSurfaceTokens.primary(),
) {
    AdaptiveLoadingIndicator(
            modifier = modifier,
            size = AppSpacingTokens.DoubleExtraLarge + AppSpacingTokens.ExtraSmall,
            color = color,
            density = AdaptiveLoadingDensity.PAGE,
        )
}
