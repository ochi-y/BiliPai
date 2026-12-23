// File: feature/video/ui/section/VideoActionSection.kt
package com.android.purebilibili.feature.video.ui.section

import com.android.purebilibili.core.ui.motion.AppMotionEasing
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.components.appElasticPress
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.appActionWithFeedback
import com.android.purebilibili.core.ui.components.AppText

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.android.purebilibili.core.ui.components.appCombinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.semantics.onClick as semanticsClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import com.android.purebilibili.core.theme.LocalAppUiStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.purebilibili.R
import com.android.purebilibili.core.ui.rememberAppCoinIcon
import com.android.purebilibili.core.ui.rememberAppLikeFilledIcon
import com.android.purebilibili.core.ui.rememberAppLikeIcon
import com.android.purebilibili.core.ui.rememberAppShareIcon
import com.android.purebilibili.core.util.FormatUtils
import com.android.purebilibili.feature.video.ui.components.FavoriteFolderMenuControl
import com.android.purebilibili.feature.video.ui.components.favoriteFolderMenuSource
import com.android.purebilibili.core.util.HapticType
import com.android.purebilibili.core.util.rememberHapticFeedback
import com.android.purebilibili.data.model.response.ViewInfo
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import com.android.purebilibili.feature.video.ui.feedback.VideoActionCountRequests
import com.android.purebilibili.feature.video.ui.feedback.VideoActionCountText
import com.android.purebilibili.feature.video.ui.feedback.shouldAnimateVideoActionActivation
import kotlinx.coroutines.launch
import com.android.purebilibili.feature.video.ui.feedback.rememberVideoTriplePressState
import com.android.purebilibili.feature.video.ui.feedback.favoriteActionAnchor
import com.android.purebilibili.feature.video.ui.feedback.likeBurstAnchor
import com.android.purebilibili.feature.video.ui.feedback.resolveVideoDetailActionActiveColors
import com.android.purebilibili.feature.video.ui.feedback.resolveVideoActionCountTint
import com.android.purebilibili.feature.video.ui.feedback.resolveVideoActionTint
import androidx.compose.ui.res.stringResource

internal fun resolveVideoDetailShareActionText(
    shareCount: Int,
    context: android.content.Context? = com.android.purebilibili.core.network.NetworkModule.appContext,
    statFormatter: (Long) -> String = FormatUtils::formatStat,
): String {
    return if (shareCount > 0) {
        statFormatter(shareCount.toLong())
    } else {
        context?.getString(R.string.w10v_share) ?: "分享"
    }
}

internal const val VIDEO_DETAIL_BASE_ACTION_COUNT = 4
internal val DetailActionSpacing = 2.dp
internal val DetailActionPadding = 4.dp

@Composable
fun ActionButtonsRow(
    info: ViewInfo,
    isFavorited: Boolean = false,
    isLiked: Boolean = false,
    likeStatusKnown: Boolean = false,
    coinCount: Int = 0,
    onFavoriteClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onCoinClick: () -> Unit = {},
    onTripleClick: () -> Unit = {},
    onFavoriteLongClick: () -> Unit = {}, // [New] 长按收藏
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lfmtContext = androidx.compose.ui.platform.LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val uiStyle = LocalAppUiStyle.current
    val activeColors = remember(
        uiStyle,
        colorScheme.primary,
        colorScheme.secondary
    ) {
        resolveVideoDetailActionActiveColors(
            primary = colorScheme.primary,
            secondary = colorScheme.secondary,
            uiStyle = uiStyle,
        )
    }
    val haptic = rememberHapticFeedback(com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS)
    val countRequests = remember(info.bvid) { VideoActionCountRequests() }
    val latestOnLikeClick by rememberUpdatedState(onLikeClick)
    val triplePress = rememberVideoTriplePressState(info.bvid, likeStatusKnown) {
        countRequests.requestTriple()
        haptic(HapticType.MEDIUM)
        onTripleClick()
    }
    val tripleProgress = triplePress.progress
    LaunchedEffect(triplePress.isPressing) {
        if (triplePress.isPressing) haptic(HapticType.LIGHT)
    }

    val shareIcon = rememberAppShareIcon()
    val hideActionNumbers = com.android.purebilibili.core.ui.LocalAppThemeConfig.current.focusViewingHideStatsEnabled
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(DetailActionSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Like - 支持长按触发三连
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            TripleProgressActionButton(
                actionLabel = stringResource(R.string.w10v_like),
                icon = if (isLiked) rememberAppLikeFilledIcon() else rememberAppLikeIcon(),
                text = if (hideActionNumbers) stringResource(R.string.w10v_like) else com.android.purebilibili.core.util.LocalizedFormatUtils.formatStat(lfmtContext, info.stat.like.toLong()),
                isActive = isLiked,
                activeColor = activeColors.primaryAction,
                progress = tripleProgress,
                countAnimationRequest = countRequests.like,
                countValue = info.stat.like,
                countIdentity = info.bvid,
                onClick = {
                    if (likeStatusKnown) {
                        haptic(HapticType.LIGHT)
                        countRequests.requestLike()
                        latestOnLikeClick()
                    }
                },
                horizontalPadding = DetailActionPadding,
                modifier = Modifier
                    .likeBurstAnchor()
                    .pointerInput(info.bvid, likeStatusKnown) {
                        if (!likeStatusKnown) return@pointerInput
                        // Progress must not be a pointerInput key: its frame updates would
                        // cancel the very long press that is filling the progress rings.
                        detectTapGestures(
                            onTap = {
                                haptic(HapticType.LIGHT)
                                countRequests.requestLike()
                                latestOnLikeClick()
                            },
                            onLongPress = { triplePress.start() },
                            onPress = {
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    triplePress.release()
                                }
                            },
                        )
                    },
                disableInternalClick = true
            )
        }

        // Coin
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            TripleProgressActionButton(
                actionLabel = stringResource(R.string.w10v_coin),
                icon = rememberAppCoinIcon(),
                text = if (hideActionNumbers) stringResource(R.string.w10v_coin) else com.android.purebilibili.core.util.LocalizedFormatUtils.formatStat(lfmtContext, info.stat.coin.toLong()),
                isActive = coinCount > 0,
                activeColor = activeColors.primaryAction,
                progress = tripleProgress,
                countAnimationRequest = countRequests.coin,
                countValue = info.stat.coin,
                countIdentity = info.bvid,
                onClick = {
                    haptic(HapticType.LIGHT)
                    countRequests.requestCoin()
                    onCoinClick()
                },
                horizontalPadding = DetailActionPadding
            )
        }

        // Favorite
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            TripleProgressActionButton(
                actionLabel = stringResource(R.string.w10v_favorite),
                icon = if (isFavorited) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                text = if (hideActionNumbers) stringResource(R.string.w10v_favorite) else com.android.purebilibili.core.util.LocalizedFormatUtils.formatStat(lfmtContext, info.stat.favorite.toLong()),
                isActive = isFavorited,
                activeColor = activeColors.primaryAction,
                progress = tripleProgress,
                countAnimationRequest = countRequests.favorite,
                countValue = info.stat.favorite,
                countIdentity = info.bvid,
                onClick = {
                    haptic(HapticType.LIGHT)
                    countRequests.requestFavorite()
                    onFavoriteClick()
                },
                onLongClick = {
                    countRequests.requestFavorite()
                    onFavoriteLongClick()
                },
                horizontalPadding = DetailActionPadding,
                modifier = Modifier.favoriteFolderMenuSource(FavoriteFolderMenuControl.DETAIL).favoriteActionAnchor()
            )
        }

        // Share
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            com.android.purebilibili.feature.video.share.VideoShareActionAnchor(onShareClick) { anchoredShare ->
                BiliActionButton(
                    icon = shareIcon,
                    text = if (hideActionNumbers) stringResource(R.string.w10v_share) else resolveVideoDetailShareActionText(info.stat.share, context = lfmtContext) { com.android.purebilibili.core.util.LocalizedFormatUtils.formatStat(lfmtContext, it) },
                    isActive = false,
                    activeColor = activeColors.primaryAction,
                    onClick = anchoredShare,
                    horizontalPadding = DetailActionPadding
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun TripleProgressActionButton(
    actionLabel: String,
    icon: ImageVector,
    text: String,
    isActive: Boolean,
    activeColor: Color,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    disableInternalClick: Boolean = false,
    countAnimationRequest: Int = 0,
    countIdentity: Any? = Unit,
    countValue: Int? = null,
    horizontalPadding: Dp = 4.dp
) {
    val feedbackClick = appActionWithFeedback(com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS, onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val inactiveTint = AppContentColors.secondaryText()
    val iconTint = resolveVideoActionTint(
        isActive = isActive,
        activeColor = activeColor,
        inactiveColor = inactiveTint
    )
    val textTint = resolveVideoActionCountTint(
        isActive = isActive,
        activeColor = activeColor,
        inactiveColor = inactiveTint
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .appElasticPress(
                enabled = !disableInternalClick,
                dragEnabled = onLongClick == null,
            )
            .then(
                if (disableInternalClick) {
                    Modifier.semantics(mergeDescendants = true) {
                        semanticsClick {
                            onClick()
                            true
                        }
                    }
                } else {
                    Modifier.appCombinedClickable(
                        longPressScene = com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS,
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = feedbackClick,
                        onLongClick = onLongClick
                    )
                }
            )
            .padding(horizontal = horizontalPadding, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            val reducedMotion = com.android.purebilibili.core.ui.LocalSystemReduceMotion.current ||
                !com.android.purebilibili.core.ui.LocalComponentMotionEnabled.current
            val popScale = remember(countIdentity) { androidx.compose.animation.core.Animatable(1f) }
            val burstProgress = remember(countIdentity) { androidx.compose.animation.core.Animatable(0f) }
            var wasActive by remember(countIdentity) { mutableStateOf(isActive) }
            var consumedRequest by remember(countIdentity) { mutableIntStateOf(countAnimationRequest) }
            LaunchedEffect(countIdentity, isActive, reducedMotion) {
                // 状态回填不代表用户点击。取消激活时也消费请求，避免下次刷新误播。
                val animateActivation = shouldAnimateVideoActionActivation(
                    wasActive, isActive, countAnimationRequest, consumedRequest, reducedMotion,
                )
                wasActive = isActive
                consumedRequest = countAnimationRequest
                if (animateActivation) {
                    launch {
                        popScale.snapTo(0.84f)
                        popScale.animateTo(
                            targetValue = 1f,
                            initialVelocity = 3.2f,
                            animationSpec = spring(
                                dampingRatio = 0.48f,
                                stiffness = 560f,
                                visibilityThreshold = 0.002f,
                            ),
                        )
                    }
                    launch {
                        burstProgress.snapTo(0.01f)
                        burstProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 340, easing = AppMotionEasing.EmphasizedEnter),
                        )
                        burstProgress.snapTo(0f)
                    }
                } else {
                    popScale.snapTo(1f)
                    burstProgress.snapTo(0f)
                }
            }
            if (progress > 0f) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val stroke = 2.5.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)

                    drawArc(
                        color = activeColor.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            // 激活瞬态单次矢量光环与微星芒（仅在 false->true 播放 340ms，静止态零绘制、零重组）
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val b = burstProgress.value
                        if (b <= 0.001f || b >= 0.999f) return@drawBehind
                        val fade = (1f - b) * (1f - b)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension * 0.62f
                        drawCircle(
                            color = activeColor.copy(alpha = 0.42f * fade),
                            radius = maxRadius * (0.42f + 0.62f * b),
                            center = center,
                            style = Stroke(width = (1.6f * (1f - 0.5f * b)).dp.toPx()),
                        )
                        val rayCount = 6
                        val innerR = maxRadius * (0.55f + 0.40f * b)
                        val outerR = maxRadius * (0.72f + 0.46f * b)
                        val rayStroke = 1.4.dp.toPx()
                        for (i in 0 until rayCount) {
                            val angleRad = (i * (360.0 / rayCount) - 90.0) * kotlin.math.PI / 180.0
                            val cosA = kotlin.math.cos(angleRad).toFloat()
                            val sinA = kotlin.math.sin(angleRad).toFloat()
                            drawLine(
                                color = activeColor.copy(alpha = 0.65f * fade),
                                start = Offset(center.x + cosA * innerR, center.y + sinA * innerR),
                                end = Offset(center.x + cosA * outerR, center.y + sinA * outerR),
                                strokeWidth = rayStroke,
                                cap = StrokeCap.Round,
                            )
                        }
                    },
            )

            // 只绘制当前图标，操作反馈由缩放和粒子承担。
            AppIcon(
                imageVector = icon,
                contentDescription = actionLabel,
                tint = iconTint,
                modifier = Modifier.size(24.dp).graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                },
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        VideoActionCountText(
            text = text,
            request = countAnimationRequest,
            identity = countIdentity,
            countValue = countValue,
            color = textTint,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

/**
 * 带圆形进度环的图标（进度值支持延迟至 drawBehind 阶段读取，零重组）。
 */
@Composable
fun TripleProgressIcon(
    icon: ImageVector,
    text: String,
    progress: Float,
    progressColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    progressProvider: (() -> Float)? = null,
) {
    val inactiveTint = AppContentColors.secondaryText()
    val iconTint = resolveVideoActionTint(
        isActive = isActive,
        activeColor = progressColor,
        inactiveColor = inactiveTint
    )
    val textTint = resolveVideoActionCountTint(
        isActive = isActive,
        activeColor = progressColor,
        inactiveColor = inactiveTint
    )
    val iconSize = 24.dp
    val ringSize = iconSize
    val strokeWidth = 2.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(ringSize)
                .drawBehind {
                    val currentProgress = (progressProvider?.invoke() ?: progress).coerceIn(0f, 1f)
                    if (currentProgress <= 0f) return@drawBehind
                    val stroke = strokeWidth.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
                    drawArc(
                        color = progressColor.copy(alpha = 0.2f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * currentProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // 图标
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
        AppText(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textTint,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Bilibili Official Style Action Button - icon + number, no circle background
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun BiliActionButton(
    icon: ImageVector,
    text: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null, // [New] Long click support
    enableActivePulse: Boolean = false,
    horizontalPadding: Dp = 4.dp,
    enabled: Boolean = true,
) {
    val feedbackClick = appActionWithFeedback(com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS, onClick)
    val interactionSource = remember { MutableInteractionSource() }

    // Active state pulse animation: impulse-driven single spring cycle (no mid-air pause)
    val pulseScale = remember { androidx.compose.animation.core.Animatable(1f) }
    var wasActive by remember { mutableStateOf(isActive) }
    LaunchedEffect(isActive, enableActivePulse) {
        val activated = isActive && !wasActive
        wasActive = isActive
        if (!enableActivePulse) {
            pulseScale.snapTo(1f)
        } else if (activated) {
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.55f,
                    stiffness = 700f,
                ),
                initialVelocity = 4.2f,
            )
        }
    }

    val inactiveTint = AppContentColors.secondaryText()
    val iconTint = resolveVideoActionTint(
        isActive = isActive,
        activeColor = activeColor,
        inactiveColor = inactiveTint
    )
    val textTint = resolveVideoActionCountTint(
        isActive = isActive,
        activeColor = activeColor,
        inactiveColor = inactiveTint
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .appElasticPress(enabled = enabled, dragEnabled = onLongClick == null)
            .graphicsLayer {
                scaleX = pulseScale.value
                scaleY = pulseScale.value
            }
            .appCombinedClickable(
                longPressScene = com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = feedbackClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = horizontalPadding, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        AppText(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textTint,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            softWrap = false
        )
    }
}

/**
 * Enhanced Action Button - with press animation and colored icon
 */
@Composable
fun ActionButton(
    icon: ImageVector,
    text: String,
    isActive: Boolean = false,
    iconColor: Color = Color.Unspecified,
    iconSize: Dp = 24.dp,
    onClick: () -> Unit = {}
) {
    val feedbackClick = appActionWithFeedback(com.android.purebilibili.core.ui.AppHapticScene.VIDEO_ACTIONS, onClick)
    val resolvedIconColor = iconColor.takeOrElse {
        if (isActive) AppContentColors.accent() else AppContentColors.secondaryText()
    }
    val isDark = com.android.purebilibili.core.ui.isAppInDarkTheme()

    val interactionSource = remember { MutableInteractionSource() }

    // Heartbeat pulse animation - triggered only when transitioning from inactive to active
    val pulseScale = remember { androidx.compose.animation.core.Animatable(1f) }
    var wasActive by remember { mutableStateOf(isActive) }
    LaunchedEffect(isActive) {
        val activated = isActive && !wasActive
        wasActive = isActive
        if (activated) {
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = 650f,
                ),
                initialVelocity = 5.4f,
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .padding(vertical = 2.dp)
            .width(56.dp)
            .appElasticPress()
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { feedbackClick() }
    ) {
        // Icon container - uses colored background, higher alpha in dark mode
        Box(
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer {
                    scaleX = pulseScale.value
                    scaleY = pulseScale.value
                }
                .clip(CircleShape)
                .background(resolvedIconColor.copy(alpha = if (isDark) 0.15f else 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedIconColor,
                modifier = Modifier.size(iconSize)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        AppText(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) resolvedIconColor else AppContentColors.secondaryText(),
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}
