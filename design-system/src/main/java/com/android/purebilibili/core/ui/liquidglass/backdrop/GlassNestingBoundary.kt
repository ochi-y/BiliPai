package com.android.purebilibili.core.ui.liquidglass.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import com.android.purebilibili.core.ui.blur.AppGlassContainerContent
import com.android.purebilibili.core.ui.blur.LocalAppGlassContainer

/**
 * 玻璃嵌套角色契约：
 * - [SHELL]：外层玻璃壳，拥有完整模糊与背景采样；
 * - [SUB_SURFACE]：嵌套在玻璃壳内的次级静态面板，继承已处理材质不重复磨砂/折射；
 * - [ACTIVE_LENS]：移动指示器、滑块拇指等独立交互透镜，可在壳内执行局部折射。
 */
enum class GlassNestingRole {
    SHELL,
    SUB_SURFACE,
    ACTIVE_LENS,
}

@Immutable
data class GlassNestingState(
    val backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    val ownsDeformation: Boolean,
    val role: GlassNestingRole,
)

val LocalGlassNestingState = compositionLocalOf<GlassNestingState?> { null }
