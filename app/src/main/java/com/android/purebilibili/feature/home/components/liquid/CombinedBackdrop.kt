package com.android.purebilibili.feature.home.components.liquid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density


@Composable
fun rememberCombinedBackdrop(
    first: androidx.compose.ui.graphics.layer.GraphicsLayer,
    second: androidx.compose.ui.graphics.layer.GraphicsLayer,
    includeFirst: () -> Boolean = { true },
): androidx.compose.ui.graphics.layer.GraphicsLayer {
    return if (includeFirst()) first else second
}
