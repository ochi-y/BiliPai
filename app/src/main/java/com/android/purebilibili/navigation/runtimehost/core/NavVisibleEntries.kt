package com.android.purebilibili.navigation.runtimehost.core

import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import com.android.purebilibili.navigation.runtimehost.runtime.NavPresentation
import com.android.purebilibili.navigation.runtimehost.runtime.isVisibleAt
import com.android.purebilibili.navigation.runtimehost.runtime.relativeDepth
import com.android.purebilibili.navigation.runtimehost.transition.NavTransition

/** 每帧只计算可见性布尔值；成员、顺序或转场元数据变化时才重建结果列表。 */
internal fun navVisibleEntriesState(
    presentation: NavPresentation,
    transition: NavTransition,
    indexByContentKey: Map<Any, Int>,
): State<List<NavEntry<*>>> {
    val candidates = derivedStateOf {
        val presented = presentation.presented
        var windowDepth = transition.opaqueDepth
        // 连续打开推荐视频时，只额外保留最近的非视频来源页。它处于 CREATED，
        // 不参与绘制。返回上一条视频时无需同时重建下面的列表，旧视频仍正常裁剪。
        var sourceIndex = -1
        var topIndex = -1
        for (entry in presented) {
            val entryTransition = entry.metadata[NAV_TRANSITION_METADATA_KEY] as? NavTransition ?: transition
            windowDepth = maxOf(windowDepth, entryTransition.opaqueDepth)
            if (!entry.presentation.isRemoving) {
                val index = indexByContentKey[entry.contentKey] ?: continue
                topIndex = maxOf(topIndex, index)
                if (!entryTransition.motion.instantPop) sourceIndex = maxOf(sourceIndex, index)
            }
        }
        val depth = windowDepth
        presented.mapNotNull { entry ->
            val index = indexByContentKey[entry.contentKey] ?: return@mapNotNull null
            val entryTransition = entry.metadata[NAV_TRANSITION_METADATA_KEY] as? NavTransition ?: transition
            val retainSource = index == sourceIndex && index < topIndex && !entry.presentation.isRemoving
            Triple(index, entry, derivedStateOf(structuralEqualityPolicy()) {
                val d = relativeDepth(presentation.animatedTop.value, index)
                val settlingSpring = entry.presentation.isRemoving &&
                    entryTransition.retainsSpringOvershoot && presentation.animatedTop.isRunning
                val preparingEnter = !entry.presentation.isRemoving && d == -1f &&
                    entryTransition.preparesEnterFrame
                isVisibleAt(d, depth) || (retainSource && d > depth) || settlingSpring || preparingEnter
            })
        }.sortedBy { it.first }
    }
    return derivedStateOf {
        val entries = candidates.value
        buildList {
            for ((_, entry, visible) in entries) {
                if (visible.value) add(entry)
            }
        }
    }
}
