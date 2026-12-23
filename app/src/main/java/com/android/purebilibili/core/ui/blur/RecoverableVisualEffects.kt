package com.android.purebilibili.core.ui.blur

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.android.purebilibili.core.lifecycle.BackgroundManager
import java.util.Collections
import java.util.WeakHashMap

internal fun shouldEnableRecoverableHeavyVisualEffects(
    userEnabled: Boolean,
    isAppInBackground: Boolean
): Boolean {
    return userEnabled && !isAppInBackground
}

internal fun shouldAllowHomeChromeLiquidGlass(
    sdkInt: Int
): Boolean { return false }

internal fun resolveHomeChromeLiquidGlassEnabled(
    userEnabled: Boolean,
    sdkInt: Int
): Boolean {
    return userEnabled && shouldAllowHomeChromeLiquidGlass(sdkInt)
}

internal fun shouldAllowRuntimeShaderBackedHazeEffect(
    sdkInt: Int
): Boolean {
    return sdkInt >= Build.VERSION_CODES.TIRAMISU
}

internal fun shouldAllowRenderEffectBackedHazeEffect(
    sdkInt: Int
): Boolean {
    return sdkInt >= Build.VERSION_CODES.S
}

internal fun shouldAllowDirectHazeLiquidGlassFallback(
    sdkInt: Int
): Boolean {
    return shouldAllowHomeChromeLiquidGlass(sdkInt) && sdkInt < 36
}
