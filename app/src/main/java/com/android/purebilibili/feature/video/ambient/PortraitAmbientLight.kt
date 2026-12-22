package com.android.purebilibili.feature.video.ambient

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.MutableState
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView

/** 竖屏和直播没有外部采样宿主。玻璃可独立请求底图，不开启额外的氛围光。 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun rememberStandaloneAmbientPresentation(
    player: Player,
    playerView: PlayerView?,
    identity: Any,
    quality: Int,
    width: Int,
    height: Int,
    enabled: Boolean,
    firstFrameReady: Boolean,
    hdr: Boolean,
    glassFrame: MutableState<AmbientRenderFrame?>? = null,
): AmbientPresentation? {
    if (!enabled && glassFrame == null) return null
    val presentation = remember(player, identity) { AmbientPresentation() }
    val controller = remember(presentation) { AmbientFrameController(presentation) }
    CompositionLocalProvider(
        LocalAmbientPresentation provides presentation,
        LocalAmbientController provides controller,
    ) {
    }
    return presentation.takeIf { enabled }
}
