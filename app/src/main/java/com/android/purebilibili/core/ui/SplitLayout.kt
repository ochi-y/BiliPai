package com.android.purebilibili.core.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateBounds
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LookaheadScope
import com.android.purebilibili.core.ui.components.AppAdaptiveSplitLayout
import com.android.purebilibili.core.ui.motion.continuityTween
import com.android.purebilibili.core.util.AppFoldPosture
import com.android.purebilibili.core.util.AppHingeOrientation
import com.android.purebilibili.core.util.LocalAppWindowAdaptiveInfo
import com.android.purebilibili.core.util.LocalWindowSizeClass

// 分栏区域可能缩至零。测量动画必须在起止边界内插值，避免尺寸越过零。
internal val AppSplitPaneBoundsSpec = continuityTween<Rect>(280)

enum class AppAdaptiveSceneLayout {
    SinglePane,
    OptionalTwoPane,
    TwoPane,
    ThreePane,
    Book,
    Tabletop,
}

/**
 * Logical pane identity used by [AppSplitLayoutState].
 *
 * The identity is deliberately independent from the physical split axis, so a pane keeps the
 * same saved state while a device moves between single-pane, book and tabletop layouts.
 */
enum class AppSplitPane {
    Primary,
    Secondary,
    Tertiary,
}

/**
 * Small list/detail-style navigator for [AppSplitLayout].
 *
 * In a multi-pane layout every available pane is visible. In a single-pane layout
 * [currentPane] selects the visible destination and [navigateBack] returns through the pane
 * history. This mirrors the important ListDetailPaneScaffold behavior without coupling the app
 * shell to Material adaptive navigation: changing window size does not reset pane selection or
 * the saveable state owned by each pane.
 */
@Stable
class AppSplitLayoutState internal constructor(
    initialHistory: List<AppSplitPane>,
) {
    private var history by mutableStateOf(normalizeHistory(initialHistory))

    val currentPane: AppSplitPane
        get() = history.last()

    fun navigateTo(pane: AppSplitPane) {
        if (pane == currentPane) return
        history = history + pane
    }

    fun navigateBack(): Boolean {
        if (history.size <= 1) return false
        history = history.dropLast(1)
        return true
    }

    internal fun ensureAvailable(tertiaryAvailable: Boolean) {
        if (!tertiaryAvailable && AppSplitPane.Tertiary in history) {
            history = normalizeHistory(history.filterNot { it == AppSplitPane.Tertiary })
        }
    }

    internal fun snapshot(): List<String> = history.map(AppSplitPane::name)

    companion object {
        private fun normalizeHistory(history: List<AppSplitPane>): List<AppSplitPane> =
            history.ifEmpty { listOf(AppSplitPane.Primary) }

        val Saver: Saver<AppSplitLayoutState, List<String>> = Saver(
            save = { state -> state.snapshot() },
            restore = { names ->
                AppSplitLayoutState(
                    names.mapNotNull { name ->
                        runCatching { AppSplitPane.valueOf(name) }.getOrNull()
                    },
                )
            },
        )
    }
}

@Composable
fun rememberAppSplitLayoutState(
    initialPane: AppSplitPane = AppSplitPane.Primary,
): AppSplitLayoutState = rememberSaveable(saver = AppSplitLayoutState.Saver) {
    AppSplitLayoutState(listOf(initialPane))
}

fun resolveAppAdaptiveSceneLayout(
    adaptiveInfo: com.android.purebilibili.core.util.AppWindowAdaptiveInfo,
    allowCompactHeightTwoPane: Boolean = false,
): AppAdaptiveSceneLayout {
    return AppAdaptiveSceneLayout.SinglePane
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppSplitLayout(
    primaryContent: @Composable () -> Unit,
    secondaryContent: @Composable () -> Unit,
    tertiaryContent: (@Composable () -> Unit)? = null,
    primaryRatio: Float = 0.65f,
    secondaryPaneVisible: Boolean = true,
    allowCompactHeightTwoPane: Boolean = false,
    state: AppSplitLayoutState = rememberAppSplitLayoutState(),
    modifier: Modifier = Modifier,
) {
    androidx.compose.runtime.LaunchedEffect(tertiaryContent != null) { state.ensureAvailable(tertiaryContent != null) }
    androidx.activity.compose.BackHandler(secondaryPaneVisible && state.currentPane != AppSplitPane.Primary) { state.navigateBack() }
    Box(modifier = modifier.fillMaxSize()) {
        when (if (secondaryPaneVisible) state.currentPane else AppSplitPane.Primary) {
            AppSplitPane.Primary -> primaryContent()
            AppSplitPane.Secondary -> secondaryContent()
            AppSplitPane.Tertiary -> (tertiaryContent ?: secondaryContent)()
        }
    }
}
