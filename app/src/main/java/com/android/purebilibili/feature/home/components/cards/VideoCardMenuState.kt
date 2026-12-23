package com.android.purebilibili.feature.home.components.cards

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpOffset

/** Created on open; retained while closing so native and glass popups can finish their exit. */
internal class VideoCardMenuState(
    val offset: DpOffset,
    val fromOverflowButton: Boolean,
) {
    var expanded by mutableStateOf(true)
}
