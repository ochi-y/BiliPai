package com.android.purebilibili.feature.home.components

import android.annotation.SuppressLint
import android.graphics.BlendMode
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

// setBackdropRenderEffect 公开于 37.2（SDK_INT_FULL 3_700_002）。36 起方法已存在于
// RenderNode，但真机实测（小米 13 / Android 17.0，2026-11-13 logcat）hidden API 名单
// 将其标记为 blocked，应用域反射调用被平台拒绝，回退链正常触发。因此必须按完整版本
// 号门控；反射探测仅用于 37.2 上确认方法可用，不作为 36/17.0/17.1 的启用依据。
internal const val OFFICIAL_BACKDROP_MIN_FULL_SDK = 3_700_002

/** 只接受已发布的完整版本号；方法存在检查同时防止不完整的平台实现。 */
internal fun isOfficialProgressiveBlurSupported(): Boolean = false
