package com.android.purebilibili.core.ui.blur

import androidx.compose.runtime.Composable

/**
 *  模糊样式管理
 * 
 * 模糊 + 饱和度增强 + 半透明底色 + 顶部高光 + 精细边框
 */
object BlurStyles {
    
    fun getBackgroundAlpha(intensity: BlurIntensity): Float {
        return resolveBlurBackgroundAlpha(intensity)
    }

    fun getBackgroundAlpha(
        intensity: BlurIntensity,
        budget: BlurBudget?
    ): Float {
        val effectiveIntensity = if (budget != null) {
            resolveBudgetedBlurIntensity(intensity, budget)
        } else {
            intensity
        }
        val alpha = getBackgroundAlpha(effectiveIntensity)
        val multiplier = budget?.backgroundAlphaMultiplier ?: 1f
        return (alpha * multiplier).coerceIn(0f, 1f)
    }
}
