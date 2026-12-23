package com.android.purebilibili.feature.video.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.ContainerLevel

/**
 * Semantic shapes for the video detail surface.
 *
 * Material 3 uses its native shape scale so detail cards and controls keep the
 * expressive curvature expected by the preset. Miuix retains the existing app
 * container tokens and is therefore unaffected by Material-specific tuning.
 */
object VideoDetailShapes {

    @Composable
    fun contentCard(): Shape = MaterialTheme.shapes.large

    @Composable
    fun media(): Shape = MaterialTheme.shapes.medium

    @Composable
    fun field(): Shape = MaterialTheme.shapes.medium

    @Composable
    fun leadingIcon(): Shape = MaterialTheme.shapes.medium

    @Composable
    fun compactIcon(): Shape = MaterialTheme.shapes.small

    @Composable
    fun action(): Shape = MaterialTheme.shapes.extraLarge
}
