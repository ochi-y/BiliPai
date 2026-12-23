package com.android.purebilibili.core.ui.blur

enum class BlurHazeMaterial {
    ULTRA_THIN,
    THIN,
    THICK,
}

fun resolveBlurBackgroundAlpha(intensity: BlurIntensity): Float {
    return when (intensity) {
        BlurIntensity.THIN -> 0.15f
        BlurIntensity.APPLE_DOCK -> 0.6f
        BlurIntensity.THICK -> 0.4f
    }
}

val blurIntensityLevelOrder = listOf(
    BlurIntensity.THICK,
    BlurIntensity.THIN,
    BlurIntensity.APPLE_DOCK,
)

fun resolveBudgetedBlurIntensity(
    preferred: BlurIntensity,
    budget: BlurBudget,
): BlurIntensity {
    val preferredLevel = blurIntensityLevelOrder.indexOf(preferred).coerceAtLeast(0)
    val cappedLevel = minOf(preferredLevel, budget.maxBlurLevel)
    return blurIntensityLevelOrder[cappedLevel]
}
