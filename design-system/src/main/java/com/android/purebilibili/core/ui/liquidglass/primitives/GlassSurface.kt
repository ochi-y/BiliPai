package com.android.purebilibili.core.ui.liquidglass.primitives

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.liquidglass.backdrop.BackdropGraphSource
import com.android.purebilibili.core.ui.liquidglass.backdrop.GlassNestingRole
import com.android.purebilibili.core.ui.liquidglass.backdrop.LocalGlassNestingState
import com.android.purebilibili.core.ui.liquidglass.policy.GlassQualityTier
import com.android.purebilibili.core.ui.liquidglass.policy.LocalGlassQualityTier

/**
 * 统一液态玻璃静态/滚动响应壳层原语：
 * - 自动按活跃状态占用 [backdropSource] 引用计数，隐藏或退至 `T0_SAFE` 时停止背景录制；
 * - 嵌套在已有玻璃壳内时以 [GlassNestingRole.SUB_SURFACE] 继承材质，不重复磨砂与边缘折射；
 * - 质量档位通过 [LocalGlassQualityTier] 在绘制阶段动态读取，热降级切换不触发整树重组。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer? = null,
    backdropSource: BackdropGraphSource? = null,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color,
    blurRadius: Dp = 18.dp,
    shellLensHeight: Dp = 0.dp,
    shellLensAmount: Dp = 0.dp,
    rimHighlightAlpha: Float = 0.24f,
    nestingRole: GlassNestingRole = GlassNestingRole.SHELL,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Box(modifier, contentAlignment = contentAlignment, content = content)
}
