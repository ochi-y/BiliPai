package com.android.purebilibili.feature.video.ui.components

import com.android.purebilibili.core.ui.components.AppIconButton
import androidx.compose.material.icons.filled.Face
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background

import com.android.purebilibili.core.ui.BottomBarScrollHideIntent
import com.android.purebilibili.core.ui.BottomBarScrollHideState
import com.android.purebilibili.core.ui.BottomBarScrollHideTopRevealPx
import com.android.purebilibili.core.ui.reduceBottomBarScrollHideDelta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import com.android.purebilibili.core.ui.components.AppIcon
import androidx.compose.material3.MaterialTheme
import com.android.purebilibili.core.ui.components.AppText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.purebilibili.core.store.resolveGlobalLiquidGlassReuseEnabled
import com.android.purebilibili.core.theme.calculateContrastRatio
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R

internal const val BOTTOM_INPUT_BAR_PLACEHOLDER_MIN_CONTRAST = 4.5f

internal fun resolveBottomInputBarPlaceholderTextColor(
    inputContainerColor: Color,
    onSurfaceColor: Color,
    onSurfaceVariantColor: Color
): Color {
    return listOf(
        onSurfaceColor,
        onSurfaceVariantColor,
        if (inputContainerColor.luminance() < 0.5f) Color.White else Color.Black
    ).firstOrNull { candidate ->
        calculateContrastRatio(candidate, inputContainerColor) >= BOTTOM_INPUT_BAR_PLACEHOLDER_MIN_CONTRAST
    } ?: onSurfaceColor
}

/** The caller supplies the effective glass setting for this comment entry. */
internal fun shouldUseFloatingLiquidBottomInputBar(
    androidNativeLiquidGlassEnabled: Boolean
): Boolean = resolveGlobalLiquidGlassReuseEnabled(androidNativeLiquidGlassEnabled)

internal val CommentEntryBarHeight = 56.dp

@Composable
private fun commentReplyButtonInsets(): WindowInsets =
    WindowInsets.navigationBars.union(WindowInsets.displayCutout)

@Composable
internal fun commentReplyButtonBottomInset(): Dp =
    commentReplyButtonInsets().asPaddingValues().calculateBottomPadding()

@Composable
internal fun rememberCommentBarScrollVisible(
    autoHideOnScroll: Boolean,
    scrollSourceKey: Any? = Unit,
    scrollPositionProvider: () -> Pair<Int, Int>?,
): Boolean {
    var isVisible by remember(scrollSourceKey) { mutableStateOf(true) }
    val currentScrollPositionProvider by rememberUpdatedState(scrollPositionProvider)
    LaunchedEffect(autoHideOnScroll, scrollSourceKey) {
        if (!autoHideOnScroll) {
            isVisible = true
            return@LaunchedEffect
        }
        var previousPosition: Pair<Int, Int>? = null
        var scrollHideState = BottomBarScrollHideState()
        snapshotFlow { currentScrollPositionProvider() }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { currentPosition ->
                val previous = previousPosition
                previousPosition = currentPosition
                if (previous == null) return@collect
                val (previousItem, previousOffset) = previous
                val (currentItem, currentOffset) = currentPosition
                if (currentItem != previousItem) {
                    scrollHideState = BottomBarScrollHideState()
                    isVisible = currentItem < previousItem
                } else {
                    val update = reduceBottomBarScrollHideDelta(
                        previousState = scrollHideState,
                        deltaY = (previousOffset - currentOffset).toFloat(),
                        isAtTop = currentItem == 0 && currentOffset < BottomBarScrollHideTopRevealPx,
                    )
                    scrollHideState = update.state
                    update.intent?.let { isVisible = it == BottomBarScrollHideIntent.SHOW }
                }
            }
    }
    return !autoHideOnScroll || isVisible
}

@Composable
internal fun CommentEntryBarContent(
    textColor: Color,
    iconSize: Dp,
    iconSpacing: Dp,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(iconSpacing),
    ) {
        AppIcon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(iconSize),
        )
        AppText(
            text = stringResource(R.string.w10v_send_comment),
            modifier = if (trailingContent != null) Modifier.weight(1f, fill = false) else Modifier,
            color = textColor,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailingContent?.invoke()
    }
}

@Composable
internal fun BiliCommentEntryBar(
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emojiRequest = LocalCommentEmojiRequest.current
    val colors = MaterialTheme.colorScheme
    // 背景包住调用方传入的系统导航栏留白，按钮仍在安全区域内。
    Column(Modifier.background(colors.surface.copy(alpha = 1f)).then(modifier).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.onSurface.copy(alpha = 0.07f)))
        Row(
            modifier = Modifier.fillMaxWidth().height(CommentEntryBarHeight - 1.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f).height(48.dp)
                    .clickable(role = Role.Button) {
                        emojiRequest?.value = false
                        onClick()
                    }
                    .padding(vertical = 5.dp)
                    .background(colors.onSurface.copy(alpha = 0.055f), CircleShape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                AppText(
                    text = hint, style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            AppIconButton(
                onClick = {
                    emojiRequest?.value = true
                    onClick()
                },
                modifier = Modifier.size(48.dp),
            ) {
                AppIcon(
                    imageVector = Icons.Filled.Face,
                    contentDescription = stringResource(R.string.w10v_emoji),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
