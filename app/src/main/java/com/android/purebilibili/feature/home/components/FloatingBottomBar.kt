// Floating bottom bar structure and interactions. Liquid effects use project-local
// Miuix-aligned helpers.
// Drag/press/highlight use the local DampedDragAnimation + InteractiveHighlight — not
// the design-system damped-drag state stack used by top tabs / segmented controls.
//
// Three layers:
//   Box (caller owns width; do not force IntrinsicSize.Min or fillMaxWidth)
//   ├─ Base Row (unselected)     // dropShadow + drawBackdrop(vibrancy+blur+lens) + shellHeight
//   ├─ Foreground Row (active)   // alpha=0 + replayed capture + drawBackdrop + indicatorHeight
//   └─ Moving indicator Box      // combinedBackdrop + lens(depth, chromatic) + innerShadow
// Segmented controls share the same captured content, lens and dispersion as the home dock.
//
// BiliPai-only knobs: nullable backdrop, shellHeight / indicatorHeight parameters.
package com.android.purebilibili.feature.home.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import android.os.SystemClock
import androidx.compose.ui.platform.LocalViewConfiguration
import com.android.purebilibili.core.ui.AppActionHaptics
import com.android.purebilibili.core.util.HapticType
import com.android.purebilibili.core.util.rememberHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import kotlin.math.roundToInt
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.android.purebilibili.feature.home.components.liquid.innerShadow
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.feature.home.components.miuix.DampedDragAnimation
import com.android.purebilibili.feature.home.components.miuix.DampedDragTrackingMode
import com.android.purebilibili.feature.home.components.miuix.InteractiveHighlight
import kotlin.math.abs
import kotlin.math.sign
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.material3.LocalContentColor as M3LocalContentColor

val LocalFloatingBottomBarContentColor = staticCompositionLocalOf { Color.Unspecified }

internal val LocalFloatingBottomBarSelectedContentColor =
    staticCompositionLocalOf { Color.Unspecified }

val LocalFloatingBottomBarTabScale = staticCompositionLocalOf { { 1f } }

private val LocalFloatingBottomBarActionFeedback = staticCompositionLocalOf<(() -> Unit) -> Unit> { { action -> action() } }
private val LocalFloatingBottomBarTapFeedback = staticCompositionLocalOf<(Int) -> Unit> { { _ -> } }
internal val LocalFloatingBottomBarSingleDragRecoil = staticCompositionLocalOf { false }

internal val LocalFloatingBottomBarIndicatorPosition = staticCompositionLocalOf { { 0f } }

internal val LocalFloatingBottomBarItemSelectionScale = staticCompositionLocalOf { { 1f } }

internal val LocalFloatingBottomBarItemAlignmentOffset =
    staticCompositionLocalOf<(Int) -> Float> { { 0f } }

internal val LocalFloatingBottomBarBaseContentAlpha =
    staticCompositionLocalOf<(Int) -> Float> { { 1f } }

private val IdentityFloatProvider: () -> Float = { 1f }

internal val LocalFloatingBottomBarIndicatorStretchX =
    staticCompositionLocalOf { IdentityFloatProvider }

/** 激活内容捕获层会为指示器提供每个槽位的选中态图标。 */
internal val LocalFloatingBottomBarActiveContent = staticCompositionLocalOf { false }

private val LocalFloatingBottomBarContentVerticalPadding = staticCompositionLocalOf { 0.dp }

// Keep wide dock shells calmer than individual elastic buttons.
internal const val DOCK_SHELL_ELASTIC_GAIN = 0.6f
internal val DockDragEdgeScrollSpeed = 360.dp
private const val DOCK_SHELL_MAX_EXTRA_STRETCH = 0.025f

internal fun resolveDockDragTranslationPx(crossAxisExtentPx: Float, dragPx: Float): Float {
    val extent = crossAxisExtentPx.coerceAtLeast(1f)
    return extent * kotlin.math.tanh(0.05f * dragPx / extent) * DOCK_SHELL_ELASTIC_GAIN
}

internal suspend fun ScrollState.scrollDockWhileDragging(
    density: Density,
    isDragging: () -> Boolean,
    slotExtentPx: () -> Float,
    slotCenterInContentPx: (Float) -> Float,
    viewportExtentPx: () -> Float,
    onConsumed: (Float, Float) -> Unit,
) {
    val speed = with(density) { DockDragEdgeScrollSpeed.toPx() }
    snapshotFlow(isDragging).collectLatest { dragging ->
        if (!dragging) return@collectLatest
        scroll {
            var previousFrame = withFrameNanos { it }
            while (isDragging()) {
                val frame = withFrameNanos { it }
                val seconds = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.032f)
                previousFrame = frame
                val slot = slotExtentPx()
                if (slot <= 0f) continue
                val viewport = viewportExtentPx()
                val center = slotCenterInContentPx(slot) - this@scrollDockWhileDragging.value
                val edge = minOf(slot * 0.65f, viewport / 3f)
                val velocity = resolveDockDragEdgeScrollFraction(center, viewport, edge) * speed
                val consumed = scrollBy(velocity * seconds)
                if (consumed != 0f) onConsumed(consumed, slot)
            }
        }
    }
}

@Immutable
class FloatingBottomBarColors(
    val containerColor: Color,
    val indicatorColor: Color,
    val contentColor: Color,
    val activeContentColor: Color
)

object FloatingBottomBarDefaults {
    @Composable
    fun colors(
        containerColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer,
        indicatorColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        contentColor: Color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
        activeContentColor: Color = indicatorColor
    ): FloatingBottomBarColors = FloatingBottomBarColors(
        containerColor = containerColor,
        indicatorColor = indicatorColor,
        contentColor = contentColor,
        activeContentColor = activeContentColor
    )
}

enum class FloatingBottomBarMode {
    LiquidGlass,
    Blur,
    None
}

/** Solid Miuix fallback: keeps BiliPai slots without creating any backdrop or glass state. */
@Composable
fun PlainMiuixFloatingBottomBar(
    selectedIndex: Int,
    onSelected: (index: Int) -> Unit,
    onReselected: () -> Unit = {},
    tabsCount: Int,
    modifier: Modifier = Modifier,
    colors: FloatingBottomBarColors = FloatingBottomBarDefaults.colors(),
    indicatorContainerColor: Color = colors.indicatorColor.copy(alpha = 0.14f),
    shellOverlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val safeCount = tabsCount.coerceAtLeast(1)
    val maxIndex = safeCount - 1
    val shape = remember { resolveSharedBottomBarCapsuleShape() }
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()
    val selectedIndexLatest = rememberUpdatedState(selectedIndex)
    val onSelectedLatest = rememberUpdatedState(onSelected)
    val onReselectedLatest = rememberUpdatedState(onReselected)
    val indicatorHorizontalOverflow = 3.dp
    val indicatorHorizontalOverflowPx = with(density) { indicatorHorizontalOverflow.toPx() }
    val offsetAnimation = remember { Animatable(0f) }
    val offsetJobHolder = remember { object { var job: Job? = null } }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                val widthPx = size.width.coerceAtLeast(1f)
                val fraction = (offsetAnimation.value / widthPx).fastCoerceIn(-1f, 1f)
                translationX = rubberBandPx * fraction.sign * EaseOut.transform(abs(fraction))
            }
            .dropShadow(
                shape = shape,
                shadow = Shadow(radius = 10.dp, color = Color.Black, alpha = 0.16f),
            )
            .background(colors.containerColor, shape),
    ) {
        if (shellOverlay != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape),
                content = shellOverlay,
            )
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
        val itemWidth = maxWidth / safeCount
        val itemWidthPx = with(density) { itemWidth.toPx() }
        val dragAnimation = remember(animationScope, safeCount, itemWidthPx, isLtr) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedIndexLatest.value.coerceIn(0, maxIndex).toFloat(),
                valueRange = 0f..maxIndex.toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 52f / 56f,
                trackingMode = DampedDragTrackingMode.DIRECT,
                onDragStarted = {
                    offsetJobHolder.job?.cancel()
                },
                onDragStopped = {
                    val targetIndex = settleSelection()
                    if (targetIndex != selectedIndexLatest.value.coerceIn(0, maxIndex)) {
                        onSelectedLatest.value(targetIndex)
                    }
                    offsetJobHolder.job?.cancel()
                    offsetJobHolder.job = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDragCancelled = {
                    val selected = selectedIndexLatest.value.coerceIn(0, maxIndex).toFloat()
                    animateToValue(selected, animatePress = false)
                    offsetJobHolder.job?.cancel()
                    offsetJobHolder.job = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    if (itemWidthPx > 0f) {
                        val direction = if (isLtr) 1f else -1f
                        dragBySlotExtent(dragAmount.x * direction, itemWidthPx)
                        offsetJobHolder.job?.cancel()
                        offsetJobHolder.job = animationScope.launch(start = CoroutineStart.UNDISPATCHED) {
                            offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x)
                        }
                    }
                },
            )
        }
        LaunchedEffect(dragAnimation, selectedIndex, maxIndex) {
            if (!dragAnimation.isDragging) {
                dragAnimation.animateToValue(
                    selectedIndex.coerceIn(0, maxIndex).toFloat(),
                    animatePress = false,
                )
            }
        }
        val indicatorVisualModifier = Modifier.graphicsLayer {
            val direction = if (isLtr) 1f else -1f
            translationX = (itemWidthPx * dragAnimation.value - indicatorHorizontalOverflowPx) * direction
            val velocityStretch = (abs(dragAnimation.velocity) / 8f * 0.18f).coerceIn(0f, 0.18f)
            scaleX = dragAnimation.scaleX * (1f + velocityStretch)
            scaleY = dragAnimation.scaleY
        }
        val indicatorHitTargetModifier = Modifier.graphicsLayer {
            val direction = if (isLtr) 1f else -1f
            translationX = itemWidthPx * dragAnimation.value * direction
        }
        Box(
            modifier = indicatorVisualModifier
                // One slot already fills the content band. Allow the pill to extend
                // into the shell padding while the row and hit target keep the slot width.
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .width(itemWidth + indicatorHorizontalOverflow * 2)
                .fillMaxHeight()
                .clip(shape)
                .background(indicatorContainerColor, shape),
        )
        CompositionLocalProvider(
            LocalFloatingBottomBarContentColor provides colors.contentColor,
            LocalFloatingBottomBarSelectedContentColor provides colors.activeContentColor,
            LocalFloatingBottomBarIndicatorPosition provides { dragAnimation.value },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
        Box(
            modifier = indicatorHitTargetModifier
                .then(if (safeCount > 1) dragAnimation.modifier else Modifier)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Tab,
                    onClick = { onReselectedLatest.value() },
                )
                .clearAndSetSemantics {}
                .width(itemWidth)
                .fillMaxHeight(),
        )
        }
    }
}

/** Flatter resting indicator; the shell and indicator retain the same capsule shape. */
val FloatingBottomBarIndicatorHeight: Dp = 56.dp

val FloatingBottomBarDefaultShellHeight: Dp = 56.dp

const val FloatingBottomBarPressedScale: Float =
    com.android.purebilibili.core.ui.BottomBarReferencePressedScale

internal const val EXTERNAL_PAGER_INDICATOR_CATCH_UP_EPSILON = 0.05f

/**
 * After the indicator is dragged onto a new tab, the host pager still reports the old page
 * for at least one frame. Keep that drag target so pager-follow cannot snap the pill back.
 */
internal fun resolveIndicatorOwnedTargetOnDragStop(
    targetIndex: Int,
    selectedIndex: Int,
    hasExternalPagerPosition: Boolean,
    indicatorPosition: Float = targetIndex.toFloat(),
): Int? {
    if (!hasExternalPagerPosition) return null
    if (targetIndex == selectedIndex && abs(indicatorPosition - targetIndex) <= 0.001f) return null
    return targetIndex
}

/**
 * Swallow pager-follow (snap + press) for the whole indicator-driven page animation.
 * Dropping ownership as soon as the pager is close re-enters follow `press()` and the
 * pill visibly blooms a second time while it is still moving.
 */
internal fun shouldSuppressExternalPagerIndicatorFollow(
    ownedTargetIndex: Int?,
    previousExternalPosition: Float?,
    externalPosition: Float?,
    isPagerScrolling: Boolean,
    catchUpEpsilon: Float = EXTERNAL_PAGER_INDICATOR_CATCH_UP_EPSILON,
    internalPosition: Float? = null,
): Boolean {
    if (ownedTargetIndex == null) return false
    val target = ownedTargetIndex.toFloat()
    if (
        previousExternalPosition != null &&
        externalPosition != null &&
        abs(externalPosition - target) > abs(previousExternalPosition - target) + 0.0001f
    ) {
        return false
    }
    if (isPagerScrolling) return true
    if (externalPosition == null) return true
    // 页面已到位时，仍让指示器完成自己的吸附，避免截断松手位置弹簧。
    if (internalPosition != null && abs(internalPosition - target) > 0.001f) return true
    return !isExternalPagerCaughtUpToOwnedTarget(
        ownedTargetIndex = ownedTargetIndex,
        externalPosition = externalPosition,
        catchUpEpsilon = catchUpEpsilon,
    )
}

internal fun isExternalPagerCaughtUpToOwnedTarget(
    ownedTargetIndex: Int?,
    externalPosition: Float?,
    catchUpEpsilon: Float = EXTERNAL_PAGER_INDICATOR_CATCH_UP_EPSILON,
): Boolean {
    if (ownedTargetIndex == null || externalPosition == null) return false
    return abs(externalPosition - ownedTargetIndex.toFloat()) <= catchUpEpsilon
}

internal fun shouldAnimateIndicatorToSelectedIndex(
    isDragging: Boolean,
    isPagerScrolling: Boolean,
    indicatorTarget: Float,
    selectedIndex: Int,
    ownedTargetIndex: Int?,
    hasExternalPagerFollow: Boolean = false,
    pendingDragSelectionOrigin: Int? = null,
): Boolean {
    if (isDragging || isPagerScrolling) return false
    if (selectedIndex == pendingDragSelectionOrigin) return false
    // Continuous external pager follow already owns the pill. A second discrete spring on top of
    // it is what makes multi-page tab switches look stepped.
    if (hasExternalPagerFollow && ownedTargetIndex == null) return false
    if (abs(indicatorTarget - selectedIndex.toFloat()) <= 0.001f) return false
    if (ownedTargetIndex != null && ownedTargetIndex != selectedIndex) return false
    return true
}

/** Pager scrolling includes tap animations; only a pointer drag may cancel a tap's shape. */
internal fun resolveFloatingDockWobbleManualInteraction(
    indicatorDragging: Boolean,
    pagerDragging: Boolean?,
    pagerScrolling: Boolean,
    tapMotionActive: Boolean,
    indicatorOwnsTarget: Boolean,
): Boolean = indicatorDragging || (pagerDragging ?:
    (pagerScrolling && !tapMotionActive && !indicatorOwnsTarget))

/** A scroll mutation without page displacement must not start a lens press pulse. */
internal fun shouldStartExternalPagerIndicatorPress(
    effectsEnabled: Boolean,
    isPagerScrolling: Boolean,
    externalPosition: Float?,
): Boolean {
    if (!effectsEnabled || !isPagerScrolling || externalPosition == null ||
        !externalPosition.isFinite()
    ) return false
    return abs(externalPosition - externalPosition.fastRoundToInt().toFloat()) > 0.001f
}

internal fun resolveFloatingDockVisualIndicatorPosition(
    internalPosition: Float,
    externalPosition: Float?,
    maxTabIndex: Int,
    externalPagerMotionEffectsEnabled: Boolean,
    isDragging: Boolean,
    ownedTargetIndex: Int?,
    isPagerScrolling: Boolean = false,
): Float {
    if (
        externalPagerMotionEffectsEnabled &&
        !isDragging &&
        ownedTargetIndex == null &&
        externalPosition != null
    ) {
        return externalPosition.coerceIn(0f, maxTabIndex.coerceAtLeast(0).toFloat())
    }
    return internalPosition
}

private class ExternalPagerIndicatorFollowGate {
    var ownedTargetIndex: Int? = null
    var previousExternalPosition: Float? = null
}

internal fun shouldStartFloatingDockPagerSelectionFeedback(
    targetIndex: Int,
    tapTargetIndex: Int?,
    dragOwnedTargetIndex: Int?,
    isDragging: Boolean,
): Boolean = !isDragging &&
    targetIndex != tapTargetIndex && targetIndex != dragOwnedTargetIndex

@Composable
fun RowScope.FloatingBottomBarItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    itemIndex: Int? = null,
    iconCrossScaleEnabled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val surface = androidx.compose.material3.MaterialTheme.colorScheme
    val foreground = if (selected) surface.onSecondaryContainer else surface.onSurfaceVariant
    Column(
        modifier = modifier.weight(1f).fillMaxHeight()
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(if (selected) surface.secondaryContainer else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides foreground) {
            content()
        }
    }
}

internal fun Modifier.floatingDockCaptureOverflow(
    contentHeight: Dp,
    verticalOverflow: Dp,
): Modifier = layout { measurable, constraints ->
    val baseHeight = contentHeight.roundToPx()
    val overflow = verticalOverflow.roundToPx().coerceAtLeast(0)
    val captureHeight = baseHeight + overflow * 2
    val placeable = measurable.measure(constraints.copy(
        minHeight = captureHeight,
        maxHeight = captureHeight,
    ))
    val height = constraints.constrainHeight(baseHeight)
    layout(placeable.width, height) {
        placeable.placeRelative(0, (height - captureHeight) / 2)
    }
}

@Composable
fun FloatingBottomBar(
    selectedIndex: () -> Int,
    onSelected: (index: Int) -> Unit,
    onReselected: () -> Unit = {},
    backdrop: androidx.compose.ui.graphics.layer.GraphicsLayer?,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    mode: FloatingBottomBarMode = FloatingBottomBarMode.LiquidGlass,
    colors: FloatingBottomBarColors = FloatingBottomBarDefaults.colors(),
    shellHeight: Dp = FloatingBottomBarDefaultShellHeight,
    indicatorHeight: Dp = FloatingBottomBarIndicatorHeight,
    indicatorWidth: Dp? = null,
    indicatorContentWidths: List<Dp>? = null,
    minimumIndicatorWidth: Dp = 0.dp,
    proportionalIndicatorReferenceWidth: Dp? = null,
    geometryMode: FloatingBottomBarGeometryMode = FloatingBottomBarGeometryMode.Dock,
    contentHorizontalPadding: Dp = 4.dp,
    contentVerticalPadding: Dp = 4.dp,
    tapPressRefractionEnabled: Boolean = true,
    indicatorIdleSurfaceColorOverride: Color? = null,
    indicatorPositionProvider: (() -> Float)? = null,
    isScrollInProgressProvider: () -> Boolean = { false },
    dragSelectionEnabled: Boolean = true,
    longPressDragSelectionEnabled: Boolean = false,
    dragTrackingMode: DampedDragTrackingMode = DampedDragTrackingMode.SPRING,
    onIndicatorPositionChanged: ((Float) -> Unit)? = null,
    onIndicatorDragStateChanged: ((Boolean) -> Unit)? = null,
    externalPagerMotionEffectsEnabled: Boolean = false,
    liquidGlassTuning: LiquidGlassTuning = resolveLiquidGlassTuning(progress = 0.5f),
    drawShell: Boolean = true,
    onDockTranslationProviderChanged: (((() -> Float)) -> Unit)? = null,
    dragScrollState: ScrollState? = null,
    dragScrollViewportWidthPx: () -> Float = { 0f },
    dragScrollShellLeadingInsetPx: () -> Float = { 0f },
    dragScrollShellTrailingInsetPx: () -> Float = { 0f },
    dragScrollHorizontalBloomPx: Float = 0f,
    initialRowWidthPx: Int = 0,
    isPagerDraggingProvider: (() -> Boolean)? = null,
    pagerTargetPositionProvider: (() -> Float)? = null,
    isPagerNavigatingProvider: (() -> Boolean)? = null,
    enabled: Boolean = true,
    shellOverlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val selected = selectedIndex()
    LaunchedEffect(selected) { onIndicatorPositionChanged?.invoke(selected.toFloat()) }
    val surface = androidx.compose.material3.MaterialTheme.colorScheme
    Box(modifier.height(shellHeight)) {
        if (drawShell) {
            Box(Modifier.matchParentSize().background(surface.surfaceContainer, androidx.compose.foundation.shape.CircleShape))
        }
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, content = content)
        shellOverlay?.invoke(this)
    }
}
