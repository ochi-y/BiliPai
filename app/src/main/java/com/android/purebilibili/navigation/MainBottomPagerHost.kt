package com.android.purebilibili.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import com.android.purebilibili.feature.home.components.BottomNavItem

/** 只挂载当前栏目，滚动位置等状态由外层 SaveableStateProvider 保存。 */
@Composable
internal fun MainBottomPagerHost(
    state: MainBottomPagerState,
    visibleItems: List<BottomNavItem>,
    modifier: Modifier = Modifier,
    content: @Composable (page: Int, item: BottomNavItem) -> Unit,
) {
    val page = state.selectedPage
    val item = visibleItems.getOrNull(page) ?: return
    Box(modifier.clipToBounds(), propagateMinConstraints = true) {
        key(item) {
            androidx.compose.runtime.DisposableEffect(item) {
                android.util.Log.i("PaiPerf", "tabMounted=" + item.name)
                onDispose { }
            }
            val owner = rememberLifecycleOwner(maxLifecycle = androidx.lifecycle.Lifecycle.State.RESUMED)
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                content(page, item)
            }
        }
    }
}
