package com.android.purebilibili.core.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.android.purebilibili.core.ui.motion.AppMotionEasing

internal const val APP_THEME_COLOR_TRANSITION_DURATION_MS = 240

/** Resolved endpoint palettes: no seed generation or contrast correction runs per animation frame. */
internal data class AppThemePalette(
    val material: ColorScheme,
    val liquidAccent: Color,
)
