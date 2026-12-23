package com.android.purebilibili.core.ui.popup

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.blur.ChromeBackdropSource

@Composable
internal fun MetaballGlassPopupSurface(
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer,
    morph: PopupMorphState,
    cornerRadiusPx: Float,
    densityScale: Float,
    isDark: Boolean,
    interactivePanel: Boolean,
    themeFrosted: Boolean,
    surfaceColor: Color,
    blurRadiusPx: Float,
    refractionHeightPx: Float,
    refractionAmountPx: Float,
    shouldDrawLens: Boolean,
    sourceSnapshotAvailable: () -> Boolean,
    panelSurfaceSource: ChromeBackdropSource?,
    modifier: Modifier = Modifier,
) {
    Box(modifier.background(surfaceColor, androidx.compose.foundation.shape.RoundedCornerShape(16.dp)))
}
