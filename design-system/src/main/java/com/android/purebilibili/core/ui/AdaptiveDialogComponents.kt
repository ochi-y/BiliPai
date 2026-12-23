package com.android.purebilibili.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.theme.LocalAppUiStyle
import com.android.purebilibili.core.ui.components.ProvideAppActionContentColor

enum class AppAlertDialogRenderer {
    MATERIAL_ALERT,
    LOCAL_DIALOG
}

fun resolveAppAlertDialogRenderer(
    uiStyle: AppUiStyle,
    nativeMiuixPopupsEnabled: Boolean = true,
): AppAlertDialogRenderer = AppAlertDialogRenderer.MATERIAL_ALERT

data class DialogActionLayoutPolicy(
    val expandToContainer: Boolean
)

/**
 * 历史 iOS 的全宽铺满操作区行为已随单向迁移删除（iOS → MIUIX 不再 expandToContainer）。
 */
fun resolveDialogActionLayoutPolicy(): DialogActionLayoutPolicy {
    return DialogActionLayoutPolicy(
        expandToContainer = false
    )
}

/**
 * Style-neutral Alert Dialog backed by the adaptive renderer.
 */
@Composable
internal fun AdaptiveAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    shape: Shape? = null,
    containerColor: Color? = null,
    tonalElevation: Dp? = null,
    properties: DialogProperties = DialogProperties(),
    contentLayout: AppContentDialogLayoutPolicy = resolveAppCompactContentDialogLayoutPolicy(),
    keepCenteredInMiuix: Boolean = false,
) {
    val sceneConfig = LocalAppThemeConfig.current
    val dialogOuterCornerDp = AppShapes.resolveContainerCornerDp(
        level = ContainerLevel.Dialog,
        uiStyle = LocalAppUiStyle.current,
        liquidGlassEnabled = sceneConfig.popupGlassEnabled,
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalAppThemeConfig provides sceneConfig.copy(liquidGlassEnabled = sceneConfig.popupGlassEnabled),
        LocalProgressiveTopChromeActive provides false,
        LocalImmersiveTopChromeActive provides false,
        LocalContainerOuterCornerDp provides dialogOuterCornerDp,
    ) popupScene@ {
        val uiStyle = LocalAppUiStyle.current
        val themeConfig = LocalAppThemeConfig.current
        val renderer = resolveAppAlertDialogRenderer(
            uiStyle = uiStyle,
            nativeMiuixPopupsEnabled = themeConfig.nativeMiuixPopupsEnabled,
        )
        // Dialog actions are drawn on the dialog fill, not on primary. Keep the picked
        // accent for fills elsewhere; only repair these standalone action foregrounds.
        val baseActionBackground = containerColor ?: if (renderer == AppAlertDialogRenderer.LOCAL_DIALOG) {
            AppSurfaceTokens.cardContainer()
        } else MaterialTheme.colorScheme.surface
        val actionBackground = if (renderer == AppAlertDialogRenderer.MATERIAL_ALERT &&
            baseActionBackground == MaterialTheme.colorScheme.surface
        ) MaterialTheme.colorScheme.surfaceColorAtElevation(tonalElevation ?: AlertDialogDefaults.TonalElevation)
            else baseActionBackground
        val confirmContentColor = resolveButtonContentColor(actionBackground, AppSurfaceTokens.primary(), MaterialTheme.colorScheme)
        val dismissContentColor = resolveButtonContentColor(actionBackground, AppSurfaceTokens.onSurface(), MaterialTheme.colorScheme)
        // 玻璃菜单需要完整的同窗坐标空间；关闭玻璃时继续下方原生 Dialog 路径。
        // 对话框自身保留既有表面，内部下拉的背景只采样本窗口，不跨窗口读取页面。
        if (themeConfig.liquidGlassEnabled && LocalAppPopupWindowHostRenderer.current != null) {
            val retainedWindow: @Composable (AppDialogExitState) -> Unit = { exit ->
                androidx.compose.runtime.CompositionLocalProvider(LocalAppDialogExitRunning provides exit.isClosing) {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = { if (!exit.isClosing) onDismissRequest() },
                        properties = DialogProperties(
                            dismissOnBackPress = properties.dismissOnBackPress,
                            dismissOnClickOutside = properties.dismissOnClickOutside,
                            securePolicy = properties.securePolicy,
                            usePlatformDefaultWidth = false,
                            decorFitsSystemWindows = false,
                        ),
                    ) {
                        val back = remember { AppDialogBackState() }
                        AppDialogPredictiveBackHandler(
                            state = back,
                            enabled = properties.dismissOnBackPress && !exit.isClosing,
                            animateCompletion = false,
                            retainPreview = { exit.isClosing },
                            onBackCompleted = onDismissRequest,
                        )
                        val visualProgress = remember(back, exit) {
                            derivedStateOf { back.progress + (1f - back.progress) * exit.progress.value }
                        }
                        AppDialogWindowExitEffect(visualProgress)

                        AppPopupWindowHost {
                            Box(Modifier.fillMaxSize().blockAppDialogExitInput(exit.isClosing)) {
                                val surface: @Composable () -> Unit = {
                                    BoxWithConstraints {
                                        AppPopupSurface(
                                            type = AppPopupSurfaceType.DIALOG,
                                            modifier = modifier
                                                .appDialogBackMotion { visualProgress.value }
                                                .widthIn(min = contentLayout.minWidthDp.dp, max = contentLayout.maxWidthDp.dp)
                                                .heightIn(max = maxHeight)
                                                .fillMaxWidth()
                                                .pointerInput(Unit) { detectTapGestures { } },
                                            shape = shape ?: com.android.purebilibili.core.ui.renderer.glass.AppGlassTokens.containerShape(
                                                ContainerLevel.Dialog
                                            ),
                                            containerColor = baseActionBackground,
                                            tonalElevation = tonalElevation ?: 0.dp,
                                        ) {
                                            // 液态玻璃渲染线：使用独立的 iOS Liquid Glass 居中对话框与胶囊操作按钮。
                                            com.android.purebilibili.core.ui.renderer.glass.AppGlassAlertDialogBody(
                                                icon = icon,
                                                title = title,
                                                text = text,
                                                confirmButton = confirmButton,
                                                dismissButton = dismissButton,
                                                confirmContentColor = confirmContentColor,
                                                dismissContentColor = dismissContentColor,
                                                constrainText = true,
                                            )
                                        }
                                    }
                                }
                                val regions = LocalHingeSafeOverlayRegions.current.dialog
                                val outsideDismiss = if (properties.dismissOnClickOutside && !exit.isClosing) onDismissRequest else null
                                if (regions != null) {
                                    HingeSafeOverlayHost(
                                        regionProvider = regions,
                                        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
                                        onDismissRequest = outsideDismiss,
                                    ) { surface() }
                                } else {
                                    Box(
                                        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
                                            .pointerInput(outsideDismiss) { detectTapGestures { outsideDismiss?.invoke() } },
                                        contentAlignment = Alignment.Center,
                                    ) { surface() }
                                }
                                AppStatusPillHost(enabled = !exit.isClosing)
                            }
                        }
                    }
                }
            }
            if (!RetainAppGlassDialog(retainedWindow)) {
                retainedWindow(AppDialogExitState(rememberUpdatedState(0f)))
            }
            return@popupScene
        }
        val nativeBack = remember { AppDialogBackState() }
        val nativeBackModifier = modifier.appDialogBackMotion(state = nativeBack) { nativeBack.progress }
        val nativeBackHandler: @Composable () -> Unit = {
            AppDialogPredictiveBackHandler(
                state = nativeBack,
                // Miuix 自带返回处理；禁用返回时由本层消费，避免落入其默认关闭逻辑。
                gesturesEnabled = properties.dismissOnBackPress,
                onBackCompleted = { if (properties.dismissOnBackPress) onDismissRequest() },
            )
        }
        // 半开折叠屏：弹窗整体收进铰链安全侧，避免横跨折缝。
        val hingeSafeRegions = LocalHingeSafeOverlayRegions.current.dialog
        if (hingeSafeRegions != null) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = onDismissRequest,
                properties = DialogProperties(
                    dismissOnBackPress = properties.dismissOnBackPress,
                    dismissOnClickOutside = properties.dismissOnClickOutside,
                    securePolicy = properties.securePolicy,
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false,
                ),
            ) {
                nativeBackHandler()

                AppPopupStatusPillHost()
                HingeSafeOverlayHost(
                    regionProvider = hingeSafeRegions,
                    modifier = Modifier.fillMaxSize().imePadding(),
                    onDismissRequest = if (properties.dismissOnClickOutside) onDismissRequest else null,
                ) {
                    BoxWithConstraints {
                        AppPopupSurface(
                            type = AppPopupSurfaceType.DIALOG,
                            modifier = nativeBackModifier
                                .widthIn(max = contentLayout.maxWidthDp.dp)
                                .heightIn(max = maxHeight)
                                .fillMaxWidth()
                                .pointerInput(Unit) { detectTapGestures { } },
                            shape = shape ?: if (renderer == AppAlertDialogRenderer.LOCAL_DIALOG) {
                                AppShapes.resolveContainerShape(ContainerLevel.Dialog, uiStyle, liquidGlassEnabled = false)
                            } else MaterialTheme.shapes.extraLarge,
                            containerColor = containerColor ?: if (renderer == AppAlertDialogRenderer.LOCAL_DIALOG) {
                                AppSurfaceTokens.cardContainer()
                            } else MaterialTheme.colorScheme.surface,
                            tonalElevation = tonalElevation ?: if (renderer == AppAlertDialogRenderer.LOCAL_DIALOG) {
                                0.dp
                            } else AlertDialogDefaults.TonalElevation,
                        ) {
                            MiuixAlertDialogBody(icon, title, text, confirmButton, dismissButton,
                                confirmContentColor, dismissContentColor, constrainText = true)
                        }
                    }
                }
            }
            return@popupScene
        }
        when (renderer) {
        AppAlertDialogRenderer.LOCAL_DIALOG,
            AppAlertDialogRenderer.MATERIAL_ALERT -> {
                AlertDialog(
                    onDismissRequest = onDismissRequest,
                    modifier = nativeBackModifier,
                    icon = icon,
                    title = title,
                    text = text,
                    confirmButton = {
                        nativeBackHandler()

                        AppPopupStatusPillHost()
                        ProvideAppActionContentColor(confirmContentColor) {
                            confirmButton?.invoke() ?: Spacer(modifier = Modifier)
                        }
                    },
                    dismissButton = dismissButton?.let { dismiss ->
                        { ProvideAppActionContentColor(dismissContentColor, dismiss) }
                    },
                    properties = properties,
                    shape = shape ?: MaterialTheme.shapes.extraLarge,
                    containerColor = containerColor ?: MaterialTheme.colorScheme.surface,
                    tonalElevation = tonalElevation ?: AlertDialogDefaults.TonalElevation,
                )
                return@popupScene
            }
        }
    }
}

@Composable
private fun MiuixAlertDialogBody(
    icon: @Composable (() -> Unit)?,
    title: @Composable (() -> Unit)?,
    text: @Composable (() -> Unit)?,
    confirmButton: @Composable (() -> Unit)?,
    dismissButton: @Composable (() -> Unit)?,
    confirmContentColor: Color,
    dismissContentColor: Color,
    constrainText: Boolean = false,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        }
        if (title != null) {
            Box(
                modifier = Modifier.padding(
                    top = if (icon != null) 12.dp else 8.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
                contentAlignment = Alignment.Center
            ) {
                ProvideAppTextStyle(
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    title()
                }
            }
        }
        if (text != null) {
            Box(
                modifier = Modifier
                    .then(if (constrainText) Modifier.weight(1f, fill = false) else Modifier)
                    .padding(
                        top = if (title != null) 8.dp else 12.dp,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 12.dp,
                    ),
                contentAlignment = Alignment.Center
            ) {
                ProvideAppTextStyle(
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = AppContentColors.secondaryText()
                    )
                ) {
                    text()
                }
            }
        }
        if (confirmButton != null || dismissButton != null) {
            run {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (dismissButton != null) {
                        Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                            ProvideAppActionContentColor(dismissContentColor, dismissButton)
                        }
                    }
                    if (confirmButton != null) {
                        Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                            ProvideAppActionContentColor(confirmContentColor, confirmButton)
                        }
                    }
                }
            }
        }
    }
}

private val LocalNativeMiuixDialogActionRow = androidx.compose.runtime.staticCompositionLocalOf { false }

private val LocalNativeMiuixConfirmAction = androidx.compose.runtime.staticCompositionLocalOf { false }


/**
 * A helper for buttons inside the adaptive alert dialog if you need absolute control,
 * basically a wrapper that removes TextButton padding issues if standard TextButton is used.
 * But actually providing TextStyle above might be enough for simple Text() children.
 * If user passes TextButton, we might need to conform it.
 */
enum class AppDialogActionVisualRole {
    NEUTRAL,
    PRIMARY,
    DESTRUCTIVE,
}

internal fun resolveAppDialogActionVisualRole(
    isConfirm: Boolean,
    tone: AppDialogActionTone,
): AppDialogActionVisualRole = when {
    tone == AppDialogActionTone.DESTRUCTIVE -> AppDialogActionVisualRole.DESTRUCTIVE
    isConfirm -> AppDialogActionVisualRole.PRIMARY
    else -> AppDialogActionVisualRole.NEUTRAL
}

@Composable
internal fun AdaptiveDialogAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: AppDialogActionTone = AppDialogActionTone.DEFAULT,
    content: @Composable () -> Unit
) {
    if (com.android.purebilibili.core.ui.renderer.glass.LocalGlassDialogActionRow.current) {
        com.android.purebilibili.core.ui.renderer.glass.AppGlassDialogPillAction(
            onClick = onClick,
            isConfirm = com.android.purebilibili.core.ui.renderer.glass.LocalGlassDialogConfirmAction.current,
            modifier = modifier,
            enabled = enabled,
            tone = tone,
            content = content,
        )
        return
    }
    val layoutPolicy = resolveDialogActionLayoutPolicy()
    val visualRole = resolveAppDialogActionVisualRole(isConfirm = false, tone = tone)
    val baseContentColor = if (visualRole == AppDialogActionVisualRole.DESTRUCTIVE) {
        MaterialTheme.colorScheme.error
    } else {
        androidx.compose.material3.LocalContentColor.current
    }
    val resolvedContentColor = if (enabled) baseContentColor else baseContentColor.copy(alpha = 0.38f)
    Box(
        modifier = modifier
            .then(
                if (layoutPolicy.expandToContainer) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                }
            )
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        ProvideAppActionContentColor(resolvedContentColor, content)
    }
}
