package com.android.purebilibili.feature.video.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.feature.video.ui.components.VideoDetailSkeletonLayer

/** 分栏独立交接，保留骨架直到正文完全覆盖；材质与分栏尺寸由调用方决定。 */
@Composable
internal fun VideoDetailSkeletonHandoff(
    identity: String,
    ready: Boolean,
    loading: Boolean,
    entryContentReady: Boolean = true,
    modifier: Modifier = Modifier,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) = key(identity) {
    val mountContent = ready && entryContentReady
    Box(modifier) {
        if (mountContent) {
            Box(Modifier.fillMaxSize().background(AppSurfaceTokens.surface())) { content() }
        } else if (loading || ready) {
            VideoDetailSkeletonLayer(loading = loading && !ready, content = skeleton)
        }
    }
}
