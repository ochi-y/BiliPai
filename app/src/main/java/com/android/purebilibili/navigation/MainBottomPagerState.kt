package com.android.purebilibili.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable

@Stable
internal class MainBottomPagerState(
    private val selection: MutableIntState,
    private val pageCount: State<Int>,
) {
    val selectedPage: Int get() = selection.intValue

    fun switchToPage(targetIndex: Int) {
        val count = pageCount.value
        if (count <= 0) return
        val page = targetIndex.coerceIn(0, count - 1)
        if (page == selectedPage) return
        android.util.Log.i("PaiPerf", "tabSwitch=$selectedPage->$page")
        selection.intValue = page
    }
}

@Composable
internal fun rememberMainBottomPagerState(
    pageCount: Int,
    initialPage: Int = 0,
): MainBottomPagerState {
    val selection = rememberSaveable { mutableIntStateOf(initialPage) }
    val count = rememberUpdatedState(pageCount)
    return remember(selection) { MainBottomPagerState(selection, count) }
}
