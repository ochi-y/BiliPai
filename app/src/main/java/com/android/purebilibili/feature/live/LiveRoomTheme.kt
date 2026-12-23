package com.android.purebilibili.feature.live

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.theme.LocalAppUiStyle
import com.android.purebilibili.core.ui.AppIconStyle
import com.android.purebilibili.core.ui.AppThemeConfig
import com.android.purebilibili.core.ui.LocalAppIconStyle
import com.android.purebilibili.core.ui.LocalAppThemeConfig
import com.android.purebilibili.core.ui.ProvideAppContentColors
import com.android.purebilibili.core.ui.components.LocalAppGlassMenuBackdrop

/** 直播间保留深色播放配色与用户主色，菜单材质跟随用户液态玻璃开关。 */
internal fun liveRoomThemeConfig(appConfig: AppThemeConfig): AppThemeConfig = appConfig.copy(
    liquidControlsUseThemeColor = false,
    nativeMiuixPopupsEnabled = false,
    headerBlurEnabled = false,
    bottomBarBlurEnabled = false,
    progressiveTopBlurEnabled = false,
    progressiveTopFadeEnabled = false,
)

internal fun liveRoomColorScheme(hostScheme: ColorScheme): ColorScheme = darkColorScheme().copy(
    primary = hostScheme.primary,
    onPrimary = hostScheme.onPrimary,
    primaryContainer = hostScheme.primaryContainer,
    onPrimaryContainer = hostScheme.onPrimaryContainer,
    primaryFixed = hostScheme.primaryFixed,
    onPrimaryFixed = hostScheme.onPrimaryFixed,
    secondary = hostScheme.secondary,
    onSecondary = hostScheme.onSecondary,
    secondaryContainer = hostScheme.secondaryContainer,
    onSecondaryContainer = hostScheme.onSecondaryContainer,
    tertiary = hostScheme.tertiary,
    onTertiary = hostScheme.onTertiary,
    tertiaryContainer = hostScheme.tertiaryContainer,
    onTertiaryContainer = hostScheme.onTertiaryContainer,
    surfaceTint = hostScheme.surfaceTint,
)

@Composable
internal fun LiveRoomTheme(
    uiStyle: AppUiStyle = AppUiStyle.MATERIAL3,
    iconStyle: AppIconStyle = AppIconStyle.MD3_STANDARD,
    popupBackdrop: androidx.compose.ui.graphics.layer.GraphicsLayer? = LocalAppGlassMenuBackdrop.current,
    content: @Composable () -> Unit,
) {
    val hostColorScheme = MaterialTheme.colorScheme
    val roomColors = remember(hostColorScheme) { liveRoomColorScheme(hostColorScheme) }
    val config = liveRoomThemeConfig(LocalAppThemeConfig.current)
    // 原生弹幕菜单跟随弹窗材质，独立于播放器按钮的玻璃开关。
    val sceneConfig = config
    CompositionLocalProvider(
        LocalAppThemeConfig provides sceneConfig,
        LocalAppUiStyle provides uiStyle,
        LocalAppIconStyle provides iconStyle,
        LocalAppGlassMenuBackdrop provides popupBackdrop,
    ) {
            MaterialTheme(colorScheme = roomColors) {
                ProvideAppContentColors(nativeInteractionColors = false, content = content)
            }
    }
}
