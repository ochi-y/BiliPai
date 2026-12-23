package com.android.purebilibili.core.ui.popup

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.android.purebilibili.core.store.home.GlassPopupPalette
import com.android.purebilibili.core.store.home.LiquidGlassSettingsStore
import com.materialkolor.hct.Hct
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.android.purebilibili.feature.home.components.LiquidGlassTuning
import com.android.purebilibili.feature.home.components.resolveBiliPaiBottomBarContainerColor

/** 配色仅由玻璃弹窗入口读取，原生组件和侧栏继续使用自身材质。 */
@Composable
internal fun rememberGlassPopupPalette(): GlassPopupPalette {
    val context = LocalContext.current
    val flow = remember(context) { LiquidGlassSettingsStore.observePopupPalette(context) }
    val palette by flow.collectAsStateWithLifecycle(initialValue = GlassPopupPalette.DOCK)
    return palette
}

internal fun resolveThemeFrostedPopupColor(darkTheme: Boolean, colors: ColorScheme): Color {
    if (!darkTheme) return colors.surfaceBright.copy(alpha = 0.55f)
    val card = Hct.fromInt(colors.surfaceContainer.toArgb())
    return Color(Hct.from(card.hue, card.chroma, (card.tone + 7.0).coerceIn(0.0, 100.0)).toInt())
        .copy(alpha = 0.63f)
}

/** 菜单与侧栏共用 Dock 底色；按内容类型保留独立遮色强度。 */
internal fun resolveAppGlassSurfaceColor(
    darkTheme: Boolean,
    lowBlurBudget: Boolean,
    interactivePanel: Boolean,
    mediaBackdrop: Boolean,
    tuning: LiquidGlassTuning,
): Color = resolveBiliPaiBottomBarContainerColor(darkTheme, tuning).copy(alpha = when {
    lowBlurBudget -> 0.96f
    // 浅色模式的弹窗文字为深色，底色必须保证叠在任意亮度背景（如深色视频）上
    // 合成后仍足够浅，因此浅色各分支的白色不透明度更高；深色媒体材质配浅色文字，
    // 维持原有轻遮透明度即可满足对比，避免玻璃变成过实的深色厚板。
    interactivePanel -> if (darkTheme) 0.24f else 0.68f
    mediaBackdrop -> if (darkTheme) 0.36f else 0.72f
    else -> if (darkTheme) 0.63f else 0.70f
})

/** 侧栏保持自身布局与手势，只复用弹窗的中性磨砂、底色和轻折射。 */
@Composable
internal fun Modifier.appGlassDrawerSurface(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    shape: Shape,
    darkTheme: Boolean,
    tuning: LiquidGlassTuning,
    forceLowBlurBudget: Boolean,
): Modifier {
    return background(androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer, shape)
}

@Composable
internal fun Modifier.gestureGlassPopupSurface(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    shape: Shape,
    darkTheme: Boolean,
    tintOverride: Color? = null,
): Modifier {
    return background(tintOverride ?: androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer, shape)
}
