package com.android.purebilibili.core.ui.liquidglass.backdrop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.android.purebilibili.core.ui.blur.ChromeBackdropSource
import com.android.purebilibili.core.ui.blur.LocalChromeBackdropRecordingAllowed
import com.android.purebilibili.core.ui.blur.LocalFoldableChromeBackdropPaused
import com.android.purebilibili.core.ui.blur.rememberChromeBackdropSource
import com.android.purebilibili.core.ui.liquidglass.policy.GlassQualityTier
import com.android.purebilibili.core.ui.liquidglass.policy.LocalGlassQualityTier

/**
 * 纯状态机：按活跃消费者引用计数、页面曝光、折叠屏瞬态与运行预算共同决定是否录制背景。
 * 消费者计数归零即立刻停录，避免静态页面或遮挡页面浪费离屏 RenderTarget。
 */
@Stable
class BackdropRecordingController(
    private val drawContentToScreen: Boolean = true,
) {
    private val activeTokens = LinkedHashSet<Any>()
    var activeConsumerCount: Int by mutableIntStateOf(0)
        private set
    var recordingAllowed: Boolean by mutableStateOf(true)
        private set
    var foldablePaused: Boolean by mutableStateOf(false)
        private set
    var qualityTier: GlassQualityTier by mutableStateOf(GlassQualityTier.T3_FULL)
        private set

    val shouldRecord: Boolean
        get() = activeConsumerCount > 0 &&
            recordingAllowed &&
            qualityTier.allowsRealtimeBackdrop &&
            (!drawContentToScreen || !foldablePaused)

    fun acquire(token: Any) {
        if (activeTokens.add(token)) {
            activeConsumerCount = activeTokens.size
        }
    }

    fun release(token: Any) {
        if (activeTokens.remove(token)) {
            activeConsumerCount = activeTokens.size
        }
    }

    fun updateEnvironment(
        recordingAllowed: Boolean,
        foldablePaused: Boolean,
        qualityTier: GlassQualityTier,
    ) {
        this.recordingAllowed = recordingAllowed
        this.foldablePaused = foldablePaused
        this.qualityTier = qualityTier
    }
}

/**
 * 基于 `miuix-blur` 封装的统一背景源：
 * - 底层仍复用 `rememberChromeBackdropSource`（单点隔离 `rememberLayerBackdrop(onDrawUnderlay = ...)`）；
 * - 上层统一提供引用计数按需录制与就绪状态查询。
 */
@Stable
class BackdropGraphSource internal constructor(
    val controller: BackdropRecordingController,
    private val chromeSource: ChromeBackdropSource,
) {
    val backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer get() = chromeSource.backdrop
    val modifier: Modifier get() = chromeSource.modifier
    val isReady: Boolean get() = controller.shouldRecord && chromeSource.isReady
}
