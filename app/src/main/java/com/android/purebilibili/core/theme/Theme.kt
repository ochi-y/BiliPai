// 文件路径: core/theme/Theme.kt
package com.android.purebilibili.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.android.purebilibili.core.ui.AppIconStyle
import com.android.purebilibili.core.ui.AppListItemStyle
import com.android.purebilibili.core.ui.LocalAppIconStyle
import com.android.purebilibili.core.ui.LocalAppListItemStyle
import com.android.purebilibili.core.ui.findHostActivity
import com.android.purebilibili.core.ui.resolveAppIconStyle
import com.android.purebilibili.core.ui.resolveAppListItemStyle
import com.android.purebilibili.feature.settings.Md3ColorSource
import com.android.purebilibili.feature.settings.normalizeMd3CustomColorHex
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

// 主界面与独立播放窗口共用不透明色板，系统栏根据页面明暗设置图标。
private fun biliColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val canvas = if (dark) DarkBackground else White
    val surface = if (dark) DarkSurface else White
    val field = if (dark) DarkSurfaceVariant else Color(0xFFF1F2F3)
    val text = if (dark) TextPrimaryDark else TextPrimary
    val secondaryText = if (dark) TextSecondaryDark else TextSecondary
    val divider = if (dark) Color(0xFF303035) else Color(0xFFE3E5E7)
    val selected = if (dark) Color(0xFF412532) else BiliPinkLight
    val selectedText = if (dark) Color(0xFFFFA6C0) else Color(0xFFB42D59)
    return base.copy(
        primary = BiliPink, onPrimary = White,
        primaryContainer = selected, onPrimaryContainer = selectedText,
        secondary = BiliPinkDim, onSecondary = White,
        secondaryContainer = selected, onSecondaryContainer = selectedText,
        tertiary = BiliPink, onTertiary = White,
        tertiaryContainer = selected, onTertiaryContainer = selectedText,
        background = canvas, onBackground = text,
        surface = surface, onSurface = text,
        surfaceVariant = field, onSurfaceVariant = secondaryText,
        surfaceContainerLowest = canvas, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = if (dark) DarkSurfaceElevated else Color(0xFFF6F7F8),
        surfaceContainerHighest = if (dark) Color(0xFF333338) else Color(0xFFEAECEF),
        surfaceDim = field, surfaceBright = if (dark) DarkSurfaceElevated else White,
        surfaceTint = Color.Transparent,
        outline = if (dark) TextSecondaryDark else TextTertiary,
        outlineVariant = divider,
        inversePrimary = if (dark) selectedText else Color(0xFFFFA6C0),
        inverseSurface = if (dark) White else Color(0xFF28282C),
        inverseOnSurface = if (dark) TextPrimary else White,
    )
}

private val lightPalette = biliColorScheme(false)
private val darkPalette = biliColorScheme(true)
private val blackPalette = applyAmoledSurfaceOverrides(darkPalette)

internal fun resolveMd3ThemeSeedColor(
    source: Md3ColorSource,
    customColorHex: String,
    themeColorIndex: Int,
    wallpaperSeed: Color? = null,
): Color {
    return when (source) {
        Md3ColorSource.FOLLOW_WALLPAPER -> ThemeColors.getOrElse(
            normalizeThemeColorIndex(themeColorIndex)
        ) { BiliPink }
        Md3ColorSource.CUSTOM -> parseMd3CustomColorHex(customColorHex)
        Md3ColorSource.WALLPAPER_RETONED -> wallpaperSeed ?: ThemeColors.getOrElse(
            normalizeThemeColorIndex(themeColorIndex)
        ) { BiliPink }
    }
}

internal fun parseMd3CustomColorHex(
    rawValue: String
): Color {
    val normalized = normalizeMd3CustomColorHex(rawValue)
    val rgb = normalized.removePrefix("#").toLong(radix = 16)
    return Color(0xFF000000 or rgb)
}

internal fun formatMd3CustomColorHex(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return "#${rgb.toString(16).uppercase().padStart(6, '0')}"
}


internal fun resolvePaletteStylePreference(rawValue: String?): PaletteStyle {
    return runCatching {
        rawValue?.let(PaletteStyle::parse)
    }.getOrNull() ?: PaletteStyle.TonalSpot
}

internal fun resolveColorSpecPreference(rawValue: String?): ColorSpec.SpecVersion {
    return runCatching {
        rawValue?.let(ColorSpec.SpecVersion::valueOf)
    }.getOrNull() ?: ColorSpec.SpecVersion.SPEC_2025
}

/**
 * 对比度档。PiliPlus 用 flex_seed_scheme 的 FlexTones 变体覆盖高对比需求
 * （highContrast / ultraContrast），MaterialKolor 这边用原生的 Contrast 表达同一意图。
 */
internal fun resolveColorContrastPreference(rawValue: String?): Contrast {
    return runCatching {
        rawValue?.let(Contrast::valueOf)
    }.getOrNull() ?: Contrast.Default
}


internal fun applyAmoledSurfaceOverrides(
    baseScheme: ColorScheme
): ColorScheme = baseScheme.copy(
    background = Black,
    surface = Black,
    surfaceVariant = Color(0xFF050505),
    surfaceContainerLowest = Black,
    surfaceContainerLow = Color(0xFF050505),
    surfaceContainer = Color(0xFF090909),
    surfaceContainerHigh = Color(0xFF121212),
    surfaceContainerHighest = Color(0xFF1A1A1A),
    surfaceBright = Color(0xFF0D0D0D),
    surfaceDim = Black,
    outline = Color(0xFF262626),
    outlineVariant = Color(0xFF1A1A1A)
)

internal fun createBiliPaiStyleColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    amoledDarkTheme: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ColorSpec.SpecVersion,
    uiStyle: AppUiStyle = AppUiStyle.MATERIAL3,
    dynamicBaseScheme: ColorScheme? = null,
    colorContrast: Contrast = Contrast.Default,
    seedPaletteStyle: SeedPaletteStyle = SeedPaletteStyle.Standard,
): ColorScheme {
    // AndroidX already returns the user's final wallpaper-derived light/dark scheme.
    // Re-generating it from resolved roles changes the palette selected in system settings.
    if (dynamicBaseScheme != null) {
        // Wallpaper dynamic colors supply accents, but their surface roles must not
        // replace the globally selected AMOLED black surfaces.
        return if (darkTheme && amoledDarkTheme) {
            if (seedPaletteStyle.enabled) enforceSeedTextContrast(darkenSeedColorScheme(dynamicBaseScheme))
            else applyAmoledSurfaceOverrides(dynamicBaseScheme)
        } else {
            if (seedPaletteStyle.enabled) enforceSeedTextContrast(dynamicBaseScheme) else dynamicBaseScheme
        }
    }

    if (seedPaletteStyle.enabled) {
        return createSeedColorScheme(seedColor, darkTheme, seedPaletteStyle, amoledDarkTheme, colorSpec)
    }

    val scheme = dynamicColorScheme(
        seedColor = seedColor,
        isDark = darkTheme,
        isAmoled = amoledDarkTheme,
        style = paletteStyle,
        specVersion = resolveMaterialPaletteSpec(paletteStyle, colorSpec),
        contrastLevel = colorContrast.value,
    )

    val readableScheme = enforceDynamicTextContrast(scheme)
    // 不再把原始种子 hex 盖进 surfaceTint：tonal elevation 表面（弹窗、菜单等）
    // 会把 surfaceTint 混入容器色，未调和的亮种子会将其染成过饱和色。保留
    // materialkolor 原生调和的 surfaceTint，与壁纸取色路径行为一致。
    return readableScheme
}

@Composable
fun PureBiliBiliTheme(
    uiStyle: AppUiStyle = AppUiStyle.MATERIAL3,
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledDarkTheme: Boolean = false,
    fontSizePreset: AppFontSizePreset = AppFontSizePreset.DEFAULT,
    appFontWeightPreset: AppFontWeightPreset = AppFontWeightPreset.FOLLOW_THEME,
    appFontFileName: String = "",
    appIconStyle: AppIconStyle = AppIconStyle.AUTO,
    appLineIconColor: Int? = null,
    appListItemStyle: AppListItemStyle = AppListItemStyle.AUTO,
    liquidGlassEnabled: Boolean = false,
    syncLauncherIcon: Boolean = false,
    syncSystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val predictiveBackEnabled by remember(context) {
        com.android.purebilibili.core.store.SettingsManager.getAppNavigationSettings(context)
            .map { it.predictiveBackEnabled }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)

    val shapes = resolveMaterialShapes(uiStyle)
    val appFontFamily by androidx.compose.runtime.produceState<androidx.compose.ui.text.font.FontFamily?>(
        initialValue = cachedStoredAppFontFamily(appFontFileName),
        key1 = context,
        key2 = appFontFileName,
    ) {
        if (appFontFileName.isBlank()) {
            value = null
            return@produceState
        }
        val cached = cachedStoredAppFontFamily(appFontFileName)
        if (cached != null) {
            value = cached
            return@produceState
        }
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadStoredAppFontFamily(context, appFontFileName)
        }
    }
    val materialTypography = remember(uiStyle, liquidGlassEnabled, fontSizePreset, appFontFamily, appFontWeightPreset) {
        resolveMaterialTypography(uiStyle, liquidGlassEnabled)
            .scaled(fontSizePreset.multiplier)
            .withFontFamily(appFontFamily)
            .withFontWeight(appFontWeightPreset.fontWeight)
    }
    val materialMotionScheme = remember(uiStyle) {
        resolveMaterialMotionScheme(uiStyle)
    }
    val materialColorScheme = when {
        !darkTheme -> lightPalette
        amoledDarkTheme -> blackPalette
        else -> darkPalette
    }
    val themeIconPaletteIndex = rememberAppThemeIconPaletteIndex(BiliPink)
    if (syncLauncherIcon) SyncAppThemeLauncherIcon(themeIconPaletteIndex)

    val view = LocalView.current
    val themeDefaultLightBars = materialColorScheme.background.luminance() > 0.5f
    if (syncSystemBars && !view.isInEditMode) {
        // Apply only when the brightness boundary changes. Reapplying on every color
        // frame would overwrite player/immersive pages that own their system-bar style.
        LaunchedEffect(view, themeDefaultLightBars) {
            val window = view.context.findHostActivity()?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            // 设置状态栏图标颜色：
            // - 深色模式：使用浅色图标 (isAppearanceLightStatusBars = false)
            // - 浅色模式：使用深色图标 (isAppearanceLightStatusBars = true)
            // 这里是主题默认外观的兜底出口；有场景外观的页面（首页皮肤、视频沉浸等）
            // 会在自己的 effect 中覆盖。仅在明暗边界变化时更新主题默认值，
            // 避免逐帧配色更新与页面 effect 争抢状态栏外观。
            if (controller.isAppearanceLightStatusBars != themeDefaultLightBars) {
                controller.isAppearanceLightStatusBars = themeDefaultLightBars
            }
            if (controller.isAppearanceLightNavigationBars != themeDefaultLightBars) {
                controller.isAppearanceLightNavigationBars = themeDefaultLightBars
            }
        }
    }

    CompositionLocalProvider(
        com.android.purebilibili.core.ui.LocalPredictiveBackGestureEnabled provides predictiveBackEnabled,
        LocalAppUiStyle provides uiStyle,
        LocalDynamicColorActive provides false,
        com.android.purebilibili.core.ui.LocalLiquidControlThemeColor provides BiliPink,
        com.android.purebilibili.core.ui.LocalAppLineIconColor provides (appLineIconColor?.let { Color(it) } ?: Color.Unspecified),
        LocalAppIconStyle provides resolveAppIconStyle(
            iconStyle = appIconStyle,
            uiStyle = uiStyle
        ),
        LocalAppListItemStyle provides resolveAppListItemStyle(
            style = appListItemStyle,
            uiStyle = uiStyle
        ),
        LocalAppThemeIconPaletteIndex provides themeIconPaletteIndex,
        LocalAppThemeIconPrimary provides BiliPink,
        LocalCornerRadiusScale provides resolveCornerRadiusScale(uiStyle)
    ) {
            MaterialTheme(
                colorScheme = materialColorScheme,
                typography = materialTypography,
                shapes = shapes,
                motionScheme = materialMotionScheme,
                content = {
                        com.android.purebilibili.core.ui.ProvideAppContentColors(
                            nativeInteractionColors = com.android.purebilibili.core.ui.isMiuixNonGlassEnabled(uiStyle, liquidGlassEnabled),
                            miuixContentColors = false,
                            content = content,
                        )
                }
            )
    }
}
