package com.android.purebilibili.feature.video.ui.overlay

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal val VideoStatusBarAmbientBlurRadius: Dp = 24.dp

internal fun shouldRenderInlineStatusBarBlur(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt >= Build.VERSION_CODES.S

/**
 * 竖屏详情横屏视频上下黑边区域的动态模糊条（与状态栏沉浸采样同源）。
 * 顶部/底部各放一条，[contentAlignment] 决定裁切采样的对齐边。
 * [videoBoundsInWindow] 非空时按 surface 实际位置做几何映射（见 [ImmersiveStatusBarBackdrop]）。
 */
@Composable
internal fun ImmersiveAmbientLetterboxBackdrop(
    ambientFrame: State<ImageBitmap?>?,
    height: Dp,
    useAmbientHaze: Boolean,
    contentAlignment: Alignment = Alignment.TopCenter,
    modifier: Modifier = Modifier,
    videoBoundsInWindow: (() -> Rect?)? = null,
) {
    if (height.value <= 0f) return
    val currentAmbientFrame = if (useAmbientHaze && shouldRenderInlineStatusBarBlur()) ambientFrame?.value else null
    var stripBoundsInWindow by remember { mutableStateOf<Rect?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .onGloballyPositioned { stripBoundsInWindow = it.boundsInWindow() }
            // Keep the blurred render target inside the letterbox rectangle so GPU edges
            // cannot bleed onto the adjacent SurfaceView video.
            .clipToBounds()
            .background(Color.Black),
    ) {
        if (currentAmbientFrame != null) {
            // 不 remember：条的位置逐帧变化（下滑缩小为连续动画），直接每次重组重算，
            // 由 onGloballyPositioned 写回 stripBoundsInWindow 驱动重组。
            val framePlacement = resolveAmbientFramePlacementInStrip(
                stripBounds = stripBoundsInWindow,
                videoBounds = videoBoundsInWindow?.invoke(),
            )
            // 直接对本条内容做本地 GPU 高斯模糊，转场期与缩放期间不依赖 Chrome androidx.compose.ui.graphics.layer.GraphicsLayer 录制。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(
                        radius = VideoStatusBarAmbientBlurRadius,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle,
                    ),
            ) {
                when {
                    // 几何映射：surface 与条重叠时（沉浸模式下视频顶到屏幕最上沿），
                    // 把采样帧按 surface 的实际投影摆放，播放器放大缩小时跟随几何变化。
                    framePlacement != null -> {
                        val density = LocalDensity.current
                        Image(
                            bitmap = currentAmbientFrame,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .offset { framePlacement.offset }
                                .size(with(density) { framePlacement.size.toDpSize() }),
                        )
                    }
                    else -> {
                        // 无重叠（常规布局：视频贴在状态栏条下方）或不知道 surface 位置：
                        // 沿用整帧 Crop + 顶对齐的切片映射，把画面顶边“延伸”进状态栏区域。
                        Image(
                            bitmap = currentAmbientFrame,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = contentAlignment,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f)),
            )
        }
    }
}

/** 采样帧在本条内的摆放位置：surface 矩形映射到条的局部坐标。 */
private data class AmbientFramePlacement(
    val offset: IntOffset,
    val size: androidx.compose.ui.geometry.Size,
)

private fun resolveAmbientFramePlacementInStrip(
    stripBounds: Rect?,
    videoBounds: Rect?,
): AmbientFramePlacement? {
    if (stripBounds == null || videoBounds == null) return null
    if (videoBounds.width <= 0f || videoBounds.height <= 0f) return null
    // 无交集（播放器缩小/下移后不再覆盖状态栏区域）时不绘制，保持黑底。
    if (videoBounds.right <= stripBounds.left || videoBounds.left >= stripBounds.right ||
        videoBounds.bottom <= stripBounds.top || videoBounds.top >= stripBounds.bottom
    ) {
        return null
    }
    return AmbientFramePlacement(
        offset = IntOffset(
            (videoBounds.left - stripBounds.left).roundToInt(),
            (videoBounds.top - stripBounds.top).roundToInt(),
        ),
        size = androidx.compose.ui.geometry.Size(videoBounds.width, videoBounds.height),
    )
}

/**
 * 竖屏页横屏视频 letterbox 上下黑边高度（各半）。
 * fillContainer 或无效尺寸时返回 0。
 */
internal fun resolvePortraitLetterboxBarHeightPx(
    containerHeightPx: Int,
    viewportHeightPx: Int,
    fillContainer: Boolean,
): Int {
    if (fillContainer || containerHeightPx <= 0 || viewportHeightPx <= 0) return 0
    val leftover = (containerHeightPx - viewportHeightPx).coerceAtLeast(0)
    if (leftover <= 1) return 0
    return leftover / 2
}
