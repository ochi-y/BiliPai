package com.android.purebilibili.core.ui.wallpaper

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import com.android.purebilibili.core.ui.LocalGlobalWallpaperBackdropVisible
import com.android.purebilibili.core.ui.blur.ChromeBackdropSource

/** A wallpaper-only recording. Never attach page/chrome content to this source. */
val LocalGlobalWallpaperBackdropSource = compositionLocalOf<ChromeBackdropSource?> { null }
val LocalGlobalWallpaperUri = compositionLocalOf { "" }


/** Replay in screen coordinates, so retained entries never reveal the previous page. */
@Composable
fun Modifier.sharedGlobalWallpaperBackground(
    fallbackColor: Color,
    fallbackColorProvider: (() -> Color)? = null,
): Modifier {
    // Existing constant-color callers retain their background modifier. Moving surfaces
    // can provide a color read in draw, without subscribing composition to their position.
    fun Modifier.fallbackBackground(opaque: Boolean): Modifier =
        if (fallbackColorProvider == null) {
            background(if (opaque) fallbackColor.copy(alpha = 1f) else fallbackColor)
        } else {
            drawBehind {
                val color = fallbackColorProvider()
                drawRect(if (opaque) color.copy(alpha = 1f) else color)
            }
        }
    return fallbackBackground(opaque = false)
}
