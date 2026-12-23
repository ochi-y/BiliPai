package com.android.purebilibili.feature.video.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.android.purebilibili.core.ui.LocalAppThemeConfig
import com.android.purebilibili.core.util.AppFoldPosture
import com.android.purebilibili.core.util.LocalAppWindowAdaptiveInfo

// 下屏留足标签与可滚动内容。空间不足时仍由上屏提供完整的内嵌控制栏。
internal fun shouldDockTabletopDetailControls(
    posture: AppFoldPosture,
    lowerHeightDp: Int,
    companionPane: Boolean,
): Boolean = posture == AppFoldPosture.Tabletop && !companionPane &&
    lowerHeightDp >= com.android.purebilibili.core.util.PLAYER_TABLETOP_MIN_BOTTOM_PANE_DP +
        piliPlayerBottomControlsHeightDp(hasChapters = false)

// 上屏持有播放会话和菜单，下屏只承载控件，不另建播放器监听或进度采样。
internal class TabletopDetailControls {
    var slot by mutableStateOf<State<@Composable () -> Unit>?>(null)

    @Composable
    fun Render() {
        slot?.value?.invoke()
    }
}

internal val LocalTabletopDetailControls = compositionLocalOf<TabletopDetailControls?> { null }

@Composable
internal fun BindTabletopDetailControls(
    host: TabletopDetailControls,
    content: @Composable () -> Unit,
) {
    val theme = LocalAppThemeConfig.current
    val glass = LocalPlayerControlGlassEnabled.current
    val controls = rememberUpdatedState<@Composable () -> Unit> {
        CompositionLocalProvider(
            LocalAppThemeConfig provides theme,
            LocalPlayerControlGlassEnabled provides glass,
        ) {
            Box(
                Modifier.fillMaxWidth().background(Color.Black)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                content()
            }
        }
    }
    DisposableEffect(host) {
        host.slot = controls
        onDispose {
            if (host.slot === controls) host.slot = null
        }
    }
}
