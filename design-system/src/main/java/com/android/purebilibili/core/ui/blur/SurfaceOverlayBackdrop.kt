package com.android.purebilibili.core.ui.blur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density


@Composable
fun rememberSurfaceOverlayBackdrop(content: androidx.compose.ui.graphics.layer.GraphicsLayer?, surfaceColor: Color): androidx.compose.ui.graphics.layer.GraphicsLayer? =
    content
