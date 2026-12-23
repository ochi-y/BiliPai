package com.android.purebilibili.core.ui.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CompletableDeferred

private val EmptyBackdropLayerSize = IntSize(1, 1)
private val EmptyBackdropDensity = Density(1f)

internal fun interface ChromeBackdropReleasable {
    fun release(density: Density, layoutDirection: LayoutDirection)
}


/**
 * 主线程登记存活的液态玻璃背景采样源，供退后台与系统内存裁剪同步归还全屏离屏层，
 * 不依赖已停止的后台窗口继续重组或执行 LaunchedEffect。
 */
object ChromeBackdropRegistry {
    private val handles = linkedSetOf<ChromeBackdropReleasable>()

    internal fun register(handle: ChromeBackdropReleasable) {
        handles.add(handle)
    }

    internal fun unregister(handle: ChromeBackdropReleasable) {
        handles.remove(handle)
    }

    internal val activeCount: Int get() = handles.size

    fun releaseAll() {
        handles.toList().forEach { it.release(EmptyBackdropDensity, LayoutDirection.Ltr) }
    }
}

/**
 * 跨模块实时低模糊预算守卫通道：由 `:app` 根部跟随 `LocalRuntimeVisualGuard` 注入，
 * 供 `:design-system` 共享模糊/玻璃组件在高掉帧或温控降级时统一降档。
 * 使用 State 容器避免降级/恢复切换触发整树重组。
 */
val LocalAppLowBlurBudgetForced = androidx.compose.runtime.staticCompositionLocalOf<State<Boolean>> {
    mutableStateOf(false)
}

/** A source and its recording modifier; attach [modifier] to exactly one content container. */
@Stable
class ChromeBackdropSource internal constructor(
    val backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    private val recordingModifier: Modifier,
    private val pausedModifier: Modifier,
    private val recordingEnabled: State<Boolean>,
    private val recorded: State<State<Boolean>>,
) {
    val modifier: Modifier get() = if (recordingEnabled.value) recordingModifier else pausedModifier
    val isReady: Boolean get() = recordingEnabled.value && recorded.value.value
}

/**
 * Miuix's source draws its children to the screen, then invokes onDraw to record them again.
 * Record the children once and let both destinations replay the same display list instead.
 * This matters for nested home/navigation sources and the dock's hidden glass/label capture.
 *
 * This is not a bitmap snapshot or a frame cache: child invalidations still record fresh
 * content. Keep the replay layer separate from the backdrop layer to avoid recording itself.
 * By default the replay layer has no extra offscreen raster pass.
 * Miuix still owns coordinates and backdrop lifecycle.
 * Set [drawContentToScreen] to false for hidden captures: record without an alpha-zero layer
 * that can cause the renderer to skip drawing the source content.
 * [isolateContentDrawing] explicitly isolates live child commands for navigation/home sources;
 * other callers retain their existing drawing structure by default.
 * [recordingEnabled] 暂停时移除录制节点而保留源身份；普通内容照常显示，隐藏采样仍不显示。
 * [rasterizeContent] 仅供已有视口边界的导航宿主在玻璃转场时显式启用：
 * 屏幕与背景消费者复用合成纹理，子层失效仍更新画面，不冻结视频或动画。
 * 离屏纹理按源尺寸裁切，不能用于需要越界绘制的图标或隐藏光学采样。
 * [drawScreenContentDirectly] 让包含 AndroidView 的源直接绘制屏幕，背景采样单独录制。
 */
@Composable
fun rememberChromeBackdropSource(
    drawContentToScreen: Boolean = true,
    recordingBackground: Color = Color.Unspecified,
    isolateContentDrawing: Boolean = false,
    recordingEnabled: Boolean = LocalChromeBackdropRecordingAllowed.current,
    rasterizeContent: Boolean = false,
    backdropBackground: Color = Color.Unspecified,
    drawScreenContentDirectly: Boolean = false,
): ChromeBackdropSource {
    val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val inactive = remember { androidx.compose.runtime.mutableStateOf(false) }
    return remember(layer) {
        ChromeBackdropSource(layer, Modifier, Modifier, inactive, androidx.compose.runtime.mutableStateOf(inactive))
    }
}
