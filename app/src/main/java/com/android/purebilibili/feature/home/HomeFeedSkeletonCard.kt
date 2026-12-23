package com.android.purebilibili.feature.home

import com.android.purebilibili.core.ui.AppContentColors

import com.android.purebilibili.core.ui.AppSpacingTokens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.android.purebilibili.core.ui.skeleton.skeletonBackground
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.store.HomeWallpaperEffectMode
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.ContainerLevel

/**
 * 首页骨架扫光的唯一读口。返回 [State] 而非裸 Float:
 * 调用方把 state 包进 provider 传给骨架卡,值只在 draw 阶段被 [drawBehind] 读取,
 * 骨架展示期间逐帧仅触发重绘,不再让屏幕级组合作用域逐帧失效。
 */
@Composable
internal fun rememberHomeFeedSkeletonPulseState(animated: Boolean = true): State<Float> =
    com.android.purebilibili.core.ui.skeleton.rememberSkeletonSweepState(animated = animated)

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun HomeFeedSkeletonCard(
    pulse: () -> Float,
    wallpaperTintEnabled: Boolean,
    wallpaperEffectMode: HomeWallpaperEffectMode,
    isDataSaverActive: Boolean,
    coverAspectRatio: Float = com.android.purebilibili.core.ui.videoCardCoverAspectRatio(),
    modifier: Modifier = Modifier,
    compactMetadata: Boolean = false,
    compactStatsOnCover: Boolean = false,
    titleMinLines: Int = 2,
    showPublishTime: Boolean = true,
    compactCornerFooter: Boolean = false,
    storyStyle: Boolean = false,
    storyHorizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    cardCornerRadiusDp: Int? = null,
    horizontal: Boolean = false,
) {
    val dark = AppSurfaceTokens.chromeBackground().luminance() < 0.5f
    val color = AppContentColors.primaryText()
    val coverShape = androidx.compose.foundation.shape.RoundedCornerShape((cardCornerRadiusDp ?: 4).dp)
    val lineShape = androidx.compose.foundation.shape.RoundedCornerShape(3.dp)
    Column(modifier = modifier.fillMaxWidth().clip(coverShape).background(androidx.compose.material3.MaterialTheme.colorScheme.surface)) {
        HomeFeedSkeletonBlock(pulse, color, dark, Modifier.fillMaxWidth().aspectRatio(coverAspectRatio), androidx.compose.ui.graphics.RectangleShape)
        Spacer(Modifier.height(8.dp))
        repeat(2) { index ->
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(19.dp), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                HomeFeedSkeletonBlock(
                    pulse, color, dark,
                    Modifier.fillMaxWidth(if (index == 0) 0.95f else 0.68f).height(12.dp), lineShape,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(20.dp), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
            HomeFeedSkeletonBlock(pulse, color, dark, Modifier.fillMaxWidth(0.44f).height(10.dp), lineShape)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun HomeFeedSkeletonBlock(
    pulse: () -> Float,
    baseColor: Color,
    isDarkTheme: Boolean,
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .homeFeedSkeletonBlockBackground(pulse, baseColor, isDarkTheme),
    )
}

/**
 * 首页横幅（Hero Carousel）骨架占位。
 * 与真实横幅 [HomeHeroCarousel] 对齐：垂直 padding、当前窗口限宽限高、卡片圆角。
 */
@Composable
internal fun HomeFeedHeroCarouselSkeleton(
    pulse: () -> Float,
    modifier: Modifier = Modifier
) {
    val cardShape = AppShapes.container(ContainerLevel.Card)
    val isDarkCardTheme = AppSurfaceTokens.chromeBackground().luminance() < 0.5f
    val blockBaseColor = AppContentColors.primaryText()
    val windowSizeClass = com.android.purebilibili.core.util.LocalWindowSizeClass.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacingTokens.ExtraSmall)
    ) {
        val layout = remember(
            maxWidth,
            windowSizeClass.widthDp,
            windowSizeClass.heightDp,
        ) {
            resolveHomeHeroCarouselLayout(
                containerWidthDp = maxWidth.value,
                windowWidthDp = windowSizeClass.widthDp.value,
                windowHeightDp = windowSizeClass.heightDp.value,
            )
        }
        Box(
            modifier = Modifier
                .width(layout.widthDp.dp)
                .aspectRatio(layout.aspectRatio)
                .clip(cardShape)
                .homeFeedSkeletonBlockBackground(pulse, blockBaseColor, isDarkCardTheme)
                .align(Alignment.Center)
        )
    }
}

/** 扫光仅参与绘制，不改变卡片尺寸、文字度量或材质背景。 */
private fun Modifier.homeFeedSkeletonBlockBackground(
    pulse: () -> Float,
    baseColor: Color,
    isDarkTheme: Boolean,
): Modifier = skeletonBackground(homeFeedSkeletonFill(pulse, baseColor, isDarkTheme))

private fun homeFeedSkeletonFill(pulse: () -> Float, baseColor: Color, dark: Boolean): () -> Color =
    com.android.purebilibili.core.ui.skeleton.skeletonFill(
        base = baseColor.copy(alpha = if (dark) HOME_FEED_SKELETON_DARK_MIN_ALPHA else HOME_FEED_SKELETON_LIGHT_MAX_ALPHA),
        highlight = baseColor.copy(alpha = if (dark) HOME_FEED_SKELETON_DARK_MAX_ALPHA else HOME_FEED_SKELETON_LIGHT_MIN_ALPHA),
        position = pulse,
    )

private const val HOME_FEED_SKELETON_LIGHT_MIN_ALPHA = 0.06f
private const val HOME_FEED_SKELETON_LIGHT_MAX_ALPHA = 0.11f
private const val HOME_FEED_SKELETON_DARK_MIN_ALPHA = 0.10f
private const val HOME_FEED_SKELETON_DARK_MAX_ALPHA = 0.16f
