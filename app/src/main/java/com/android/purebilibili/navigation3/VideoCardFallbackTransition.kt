package com.android.purebilibili.navigation3

import com.android.purebilibili.core.ui.motion.AppMotionEasing
import com.android.purebilibili.navigation3.predictiveback.BiliPaiPredictiveBackAnimationStyle
import com.android.purebilibili.navigation.runtimehost.transition.NavMotion
import com.android.purebilibili.navigation.runtimehost.transition.NavSettleSpec
import com.android.purebilibili.navigation.runtimehost.transition.NavTransition
import com.android.purebilibili.navigation.runtimehost.transition.NavTransitionScope
import com.android.purebilibili.navigation.runtimehost.transition.NavTransitions

// 仅关闭一镜到底后的默认视频侧滑使用短时钟和轻遮罩；各材质共用，
// 不改变其他页面、显式选择的转场及卡片形变。手势提交/取消沿用原有弹簧。
private val OrdinaryVideoTransition: NavTransition = object : NavTransition by NavTransitions.Default {
    override val motion = NavMotion(
        programmatic = NavSettleSpec.Tween(260, AppMotionEasing.Continuity),
        commit = NavTransitions.Default.motion.commit,
        cancel = NavTransitions.Default.motion.cancel,
    )

    override fun scrimFraction(scope: NavTransitionScope): Float =
        NavTransitions.Default.scrimFraction(scope) * 0.4f
}

internal fun resolveVideoCardFallbackTransition(
    cardTransitionEnabled: Boolean,
    animationStyle: BiliPaiPredictiveBackAnimationStyle,
    globalTransition: NavTransition,
    cardEnabledFallback: NavTransition,
): NavTransition = when {
    cardTransitionEnabled -> cardEnabledFallback
    animationStyle == BiliPaiPredictiveBackAnimationStyle.MIUIX -> OrdinaryVideoTransition
    else -> globalTransition
}
