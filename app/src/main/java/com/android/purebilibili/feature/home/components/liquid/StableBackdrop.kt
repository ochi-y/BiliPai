package com.android.purebilibili.feature.home.components.liquid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density


@Composable
internal fun rememberStableBackdrop(source: androidx.compose.ui.graphics.layer.GraphicsLayer): androidx.compose.ui.graphics.layer.GraphicsLayer {
    return source
}
