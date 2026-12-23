// 文件路径: core/ui/blur/UnifiedBlur.kt
package com.android.purebilibili.core.ui.blur

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.android.purebilibili.core.ui.LocalAppThemeConfig
import com.android.purebilibili.core.ui.adaptive.MotionTier
import com.android.purebilibili.core.ui.adaptive.minMotionTier
import com.android.purebilibili.core.ui.performance.LocalRuntimeVisualGuard
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape

private val LocalUnifiedBlurIntensity = staticCompositionLocalOf<BlurIntensity?> { null }

@Composable
fun ProvideUnifiedBlurIntensity(
    blurIntensity: BlurIntensity = LocalAppThemeConfig.current.blurIntensity,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalUnifiedBlurIntensity provides blurIntensity,
        content = content
    )
}

@Composable
fun currentUnifiedBlurIntensity(): BlurIntensity {
    val providedBlurIntensity = LocalUnifiedBlurIntensity.current
    return providedBlurIntensity ?: LocalAppThemeConfig.current.blurIntensity
}
