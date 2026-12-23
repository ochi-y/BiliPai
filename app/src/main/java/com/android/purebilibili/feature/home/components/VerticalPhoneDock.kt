package com.android.purebilibili.feature.home.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.store.navigation.PhoneDockPlacement

internal val VerticalPhoneDockEdgePadding = 8.dp

internal data class VerticalPhoneDockSpace(val placement: PhoneDockPlacement, val width: Dp)

internal val LocalVerticalPhoneDockSpace = staticCompositionLocalOf<VerticalPhoneDockSpace?> { null }

@Composable
internal fun verticalPhoneDockProtectedEdges(): WindowInsets =
    WindowInsets.safeDrawing.union(WindowInsets.systemGestures)
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
