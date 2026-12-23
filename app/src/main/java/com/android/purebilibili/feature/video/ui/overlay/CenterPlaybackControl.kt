package com.android.purebilibili.feature.video.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.motion.continuityTween
import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R

/** 横竖屏和各材质读取同一份选择；设置未到达时也默认隐藏中央按钮。 */
@Composable
internal fun rememberHideCenterPlayback(): Boolean {
    val context = LocalContext.current
    val hidden by remember(context) {
        com.android.purebilibili.core.store.player.PlayerSettingsStore.getHideCenterPlayback(context)
    }.collectAsStateWithLifecycle(initialValue = true)
    return hidden
}

/** The central play/pause target follows the visibility of the rest of the player controls. */
@Composable
internal fun CenterPlaybackControl(
    visible: Boolean,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    diameter: Dp,
    modifier: Modifier = Modifier,
    viewportTopInset: Dp = 0.dp,
    loading: Boolean = false,
) {
    // Inline chrome also covers the status-bar backdrop; that band is not part of the video viewport.
    Box(
        modifier = modifier.fillMaxSize().padding(top = viewportTopInset),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.testTag("player_play_pause"),
            enter = fadeIn(continuityTween(200)),
            exit = fadeOut(continuityTween(200)),
        ) {
            PlayerControlTouchBounds(height = diameter) {
                Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
                    PlayerControlPlayPauseAction(
                        isPlaying = isPlaying,
                        description = stringResource(if (isPlaying) R.string.w9v_play_pause else R.string.w9v_play_start),
                        width = diameter,
                        height = diameter,
                        iconSize = diameter * 0.58f,
                        onClick = onPlayPause,
                    )
                    if (visible && loading) {
                        BiliTvAnimatedBufferingIndicator(
                            tint = AppContentColors.accent(),
                            size = 20.dp,
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp),
                        )
                    }
                }
            }
        }
    }
}
