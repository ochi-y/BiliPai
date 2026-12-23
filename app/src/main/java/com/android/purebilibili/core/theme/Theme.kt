// 文件路径: core/theme/Theme.kt
package com.android.purebilibili.core.theme

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.android.purebilibili.core.ui.AppIconStyle
import com.android.purebilibili.core.ui.AppListItemStyle
import com.android.purebilibili.core.ui.LocalAppIconStyle
import com.android.purebilibili.core.ui.LocalAppListItemStyle
import com.android.purebilibili.core.ui.findHostActivity
import com.android.purebilibili.core.ui.resolveAppIconStyle
import com.android.purebilibili.core.ui.resolveAppListItemStyle
import com.android.purebilibili.core.store.ThemeRoleOverrides
import com.android.purebilibili.feature.settings.AppThemeMode
import com.android.purebilibili.feature.settings.Md3ColorSource
import com.android.purebilibili.feature.settings.normalizeMd3CustomColorHex
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec

// --- 扩展颜色定义 ---
private val LightSurfaceVariant = Color(0xFFF1F2F3)

//  [优化] 根据主题色索引生成配色方案
private fun createDarkColorScheme(primaryColor: Color) = darkColorScheme(
    primary = primaryColor,
    onPrimary = White,
    primaryContainer = primaryColor.copy(alpha = 0.3f), //  Container derived from primary
    onPrimaryContainer = primaryColor.copy(alpha = 1f), // Stronger primary for content
    secondary = primaryColor.copy(alpha = 0.85f),
    secondaryContainer = primaryColor.copy(alpha = 0.2f), //  Container derived from primary
    onSecondaryContainer = primaryColor.copy(alpha = 0.9f),
    background = DarkBackground, // iOS User Interface Black
    surface = DarkSurface, // iOS System Gray 6 (Dark)
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = DarkSurfaceElevated, // iOS System Gray 5 (Dark)
    outline = iOSSystemGray3Dark,
    outlineVariant = iOSSystemGray4Dark,
    surfaceTint = Color.Transparent
)

private fun createAmoledDarkColorScheme(primaryColor: Color) = darkColorScheme(
    primary = primaryColor,
    onPrimary = White,
    primaryContainer = primaryColor.copy(alpha = 0.32f),
    onPrimaryContainer = primaryColor,
    secondary = primaryColor.copy(alpha = 0.9f),
    secondaryContainer = primaryColor.copy(alpha = 0.22f),
    onSecondaryContainer = primaryColor,
    background = Black,
    surface = Black,
    onSurface = TextPrimaryDark,
    surfaceVariant = Color(0xFF050505),
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = Color(0xFF090909),
    outline = Color(0xFF262626),
    outlineVariant = Color(0xFF1A1A1A),
    surfaceTint = Color.Transparent
)

internal fun resolveEffectiveDynamicColorEnabled(
    dynamicColorEnabled: Boolean,
    amoledDarkTheme: Boolean,
    uiStyle: AppUiStyle
): Boolean = dynamicColorEnabled

internal fun createIosColorScheme(
    primaryColor: Color,
    darkTheme: Boolean,
    amoledDarkTheme: Boolean
): ColorScheme = when {
    darkTheme && amoledDarkTheme -> createAmoledDarkColorScheme(primaryColor)
    darkTheme -> createDarkColorScheme(primaryColor)
    else -> createLightColorScheme(primaryColor)
}

internal fun alignIosColorSchemeWithDynamicAccent(
    baseScheme: ColorScheme,
    dynamicAccentScheme: ColorScheme
): ColorScheme = baseScheme.copy(
    primary = dynamicAccentScheme.primary,
    onPrimary = dynamicAccentScheme.onPrimary,
    primaryContainer = dynamicAccentScheme.primaryContainer,
    onPrimaryContainer = dynamicAccentScheme.onPrimaryContainer,
    secondary = dynamicAccentScheme.secondary,
    onSecondary = dynamicAccentScheme.onSecondary,
    secondaryContainer = dynamicAccentScheme.secondaryContainer,
    onSecondaryContainer = dynamicAccentScheme.onSecondaryContainer,
    tertiary = dynamicAccentScheme.tertiary,
    onTertiary = dynamicAccentScheme.onTertiary,
    tertiaryContainer = dynamicAccentScheme.tertiaryContainer,
    onTertiaryContainer = dynamicAccentScheme.onTertiaryContainer
)

internal fun shouldObserveSystemWallpaperForDynamicColor(
    dynamicColorActive: Boolean,
    sdkInt: Int
): Boolean {
    return dynamicColorActive && sdkInt >= Build.VERSION_CODES.S
}

internal fun resolveMd3DynamicColorEnabled(
    source: Md3ColorSource,
    sdkInt: Int
): Boolean {
    return source != Md3ColorSource.CUSTOM && sdkInt >= Build.VERSION_CODES.S
}

internal fun resolveMd3ThemeSeedColor(
    source: Md3ColorSource,
    customColorHex: String,
    themeColorIndex: Int,
    wallpaperSeed: Color? = null,
): Color {
    return when (source) {
        Md3ColorSource.FOLLOW_WALLPAPER -> ThemeColors.getOrElse(
            normalizeThemeColorIndex(themeColorIndex)
        ) { iOSSystemBlue }
        Md3ColorSource.CUSTOM -> parseMd3CustomColorHex(customColorHex)
        Md3ColorSource.WALLPAPER_RETONED -> wallpaperSeed ?: ThemeColors.getOrElse(
            normalizeThemeColorIndex(themeColorIndex)
        ) { iOSSystemBlue }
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

private fun createLightColorScheme(primaryColor: Color) = lightColorScheme(
    primary = primaryColor,
    onPrimary = White,
    primaryContainer = primaryColor.copy(alpha = 0.15f), //  Container derived from primary (ligther for light mode)
    onPrimaryContainer = primaryColor,
    secondary = primaryColor.copy(alpha = 0.8f),
    secondaryContainer = primaryColor.copy(alpha = 0.1f), //  Container derived from primary
    onSecondaryContainer = primaryColor,
    background = iOSSystemGray6, // Use iOS System Gray 6 for main background (grouped table view style)
    surface = White, // iOS cards are usually white
    onSurface = TextPrimary,
    surfaceVariant = iOSSystemGray5, // Separators / Higher groupings
    onSurfaceVariant = TextSecondary,
    surfaceContainer = iOSSystemGray5, // iOS System Gray 5 (Light)
    outline = iOSSystemGray3,
    outlineVariant = iOSSystemGray4,
    surfaceTint = Color.Transparent
)

// 保留默认配色作为后备 (使用 iOS 系统蓝)
private val DarkColorScheme = createDarkColorScheme(iOSSystemBlue)
private val LightColorScheme = createLightColorScheme(iOSSystemBlue)

@Composable
@Suppress("DEPRECATION") // Broadcast is retained as an OEM fallback for wallpaper palette delivery.
private fun rememberSystemWallpaperRefreshToken(
    dynamicColorActive: Boolean
): Int {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var token by remember { mutableIntStateOf(0) }
    val shouldObserve = shouldObserveSystemWallpaperForDynamicColor(
        dynamicColorActive = dynamicColorActive,
        sdkInt = Build.VERSION.SDK_INT
    )

    DisposableEffect(context, lifecycleOwner, shouldObserve) {
        if (!shouldObserve || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return@DisposableEffect onDispose { }
        }
        val wallpaperManager = WallpaperManager.getInstance(context)
        val handler = Handler(Looper.getMainLooper())
        var lastPaletteRefreshAtMs: Long? = null
        val markPaletteRefreshed = {
            lastPaletteRefreshAtMs = SystemClock.uptimeMillis()
            token += 1
        }
        val settledPaletteRefresh = Runnable {
            markPaletteRefreshed()
        }
        // 只有真实壁纸变更才需要「落定后重读」：OEM 壁纸选择器可能在回调之后才应用新的
        // 运行时资源覆盖层。ON_RESUME 的兜底刷新不追加这一步，否则每次回前台都会多算一次
        // 配色方案，让整棵树重新取色。
        val requestPaletteRefreshFromWallpaperChange = {
            markPaletteRefreshed()
            handler.removeCallbacks(settledPaletteRefresh)
            handler.postDelayed(
                settledPaletteRefresh,
                SYSTEM_WALLPAPER_PALETTE_SETTLE_DELAY_MS
            )
        }
        val listener = WallpaperManager.OnColorsChangedListener { _, _ ->
            requestPaletteRefreshFromWallpaperChange()
        }
        val wallpaperChangedReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_WALLPAPER_CHANGED) {
                    requestPaletteRefreshFromWallpaperChange()
                }
            }
        }
        val lifecycleObserver = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                shouldRefreshSystemWallpaperPaletteOnResume(
                    lastRefreshAtMs = lastPaletteRefreshAtMs,
                    nowMs = SystemClock.uptimeMillis()
                )
            ) {
                // Some OEM wallpaper pickers update the runtime resource overlay after their
                // wallpaper callback. Re-read once when returning to the app as a reliable
                // fallback for callbacks that arrived early or while composition was paused.
                //
                // 但每次回前台都重算 dynamic color scheme 会让整棵树重新取色，正好和用户
                // 回前台后的第一次切页抢主线程，因此只在距上次刷新超过阈值时才重读。
                markPaletteRefreshed()
            }
        }
        wallpaperManager.addOnColorsChangedListener(
            listener,
            handler
        )
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        ContextCompat.registerReceiver(
            context,
            wallpaperChangedReceiver,
            IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            handler.removeCallbacks(settledPaletteRefresh)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            wallpaperManager.removeOnColorsChangedListener(listener)
            context.unregisterReceiver(wallpaperChangedReceiver)
        }
    }

    return token
}

private const val SYSTEM_WALLPAPER_PALETTE_SETTLE_DELAY_MS = 200L

/**
 * ON_RESUME 兜底重读系统壁纸配色的最小间隔。
 *
 * 重读会重算 dynamic color scheme 并让整棵树重新取色，成本不低。短时间内的多次前后台切换
 * （看通知、切一下别的应用再回来）不该每次都付这笔钱，因此加一个节流窗口。
 */
internal const val SYSTEM_WALLPAPER_PALETTE_RESUME_MIN_INTERVAL_MS = 10_000L

internal fun shouldRefreshSystemWallpaperPaletteOnResume(
    lastRefreshAtMs: Long?,
    nowMs: Long,
    minIntervalMs: Long = SYSTEM_WALLPAPER_PALETTE_RESUME_MIN_INTERVAL_MS,
): Boolean {
    val last = lastRefreshAtMs ?: return true
    return nowMs - last >= minIntervalMs
}


@Composable
private fun rememberBiliPaiStyleColorScheme(
    seedColor: Color,
    darkTheme: Boolean,
    amoledDarkTheme: Boolean,
    paletteStyle: PaletteStyle,
    colorSpec: ColorSpec.SpecVersion,
    uiStyle: AppUiStyle = AppUiStyle.MATERIAL3,
    dynamicBaseScheme: ColorScheme? = null,
    colorContrast: Contrast = Contrast.Default,
    seedPaletteStyle: SeedPaletteStyle = SeedPaletteStyle.Standard,
): ColorScheme = remember(
    seedColor,
    darkTheme,
    amoledDarkTheme,
    paletteStyle,
    colorSpec,
    uiStyle,
    dynamicBaseScheme,
    colorContrast,
    seedPaletteStyle,
) {
    createBiliPaiStyleColorScheme(
        seedColor = seedColor,
        darkTheme = darkTheme,
        amoledDarkTheme = amoledDarkTheme,
        paletteStyle = paletteStyle,
        colorSpec = colorSpec,
        uiStyle = uiStyle,
        dynamicBaseScheme = dynamicBaseScheme,
        colorContrast = colorContrast,
        seedPaletteStyle = seedPaletteStyle,
    )
}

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
    themeMode: AppThemeMode = AppThemeMode.FOLLOW_SYSTEM,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    amoledDarkTheme: Boolean = false,
    themeColorIndex: Int = 0, //  默认 0 = iOS 蓝色
    md3ColorSource: Md3ColorSource = if (dynamicColor) {
        Md3ColorSource.FOLLOW_WALLPAPER
    } else {
        Md3ColorSource.CUSTOM
    },
    md3CustomColorHex: String = "#007AFF",
    themeRoleOverrides: ThemeRoleOverrides = ThemeRoleOverrides(),
    wallpaperPaletteOverrides: com.android.purebilibili.core.store.WallpaperPaletteOverrides =
        com.android.purebilibili.core.store.WallpaperPaletteOverrides(),
    seedPaletteStyle: SeedPaletteStyle = SeedPaletteStyle.Standard,
    colorStyle: PaletteStyle = PaletteStyle.TonalSpot,
    colorSpec: ColorSpec.SpecVersion = ColorSpec.SpecVersion.SPEC_2025,
    colorContrast: Contrast = Contrast.Default,
    fontSizePreset: AppFontSizePreset = AppFontSizePreset.DEFAULT,
    appFontWeightPreset: AppFontWeightPreset = AppFontWeightPreset.FOLLOW_THEME,
    appFontFileName: String = "",
    appIconStyle: AppIconStyle = AppIconStyle.AUTO,
    appLineIconColor: Int? = null,
    appListItemStyle: AppListItemStyle = AppListItemStyle.AUTO,
    liquidGlassEnabled: Boolean = true,
    themeTransitionEnabled: Boolean = true,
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

    val isDynamicColorActive = resolveEffectiveDynamicColorEnabled(
        dynamicColorEnabled = resolveMd3DynamicColorEnabled(
            source = md3ColorSource,
            sdkInt = Build.VERSION.SDK_INT
        ),
        amoledDarkTheme = amoledDarkTheme,
        uiStyle = uiStyle
    )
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
    val systemWallpaperRefreshToken = rememberSystemWallpaperRefreshToken(isDynamicColorActive)
    val wallpaperCompatibility by rememberWallpaperColorCompatibility(isDynamicColorActive, systemWallpaperRefreshToken)
    val compatibilitySeed = wallpaperCompatibility.seed.takeIf { isDynamicColorActive }
    val customPrimaryColor = remember(
        context, md3ColorSource, md3CustomColorHex, themeColorIndex, systemWallpaperRefreshToken, compatibilitySeed,
    ) {
        resolveMd3ThemeSeedColor(
            source = md3ColorSource,
            customColorHex = md3CustomColorHex,
            themeColorIndex = themeColorIndex,
            wallpaperSeed = if (md3ColorSource == Md3ColorSource.WALLPAPER_RETONED) {
                compatibilitySeed ?: readSystemWallpaperSeed(context)
            } else null,
        )
    }
    val effectiveSeedPaletteStyle = if (md3ColorSource == Md3ColorSource.FOLLOW_WALLPAPER) {
        SeedPaletteStyle.Standard
    } else {
        seedPaletteStyle
    }
    val dynamicLightBaseScheme = if (
        md3ColorSource == Md3ColorSource.FOLLOW_WALLPAPER &&
        isDynamicColorActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        // key() only groups composition; it does not cache these resource-backed
        // palettes. A new ColorScheme on each theme frame changes the transition
        // endpoint by identity and can keep the entire app recomposing indefinitely.
        remember(context, systemWallpaperRefreshToken, effectiveSeedPaletteStyle, compatibilitySeed, colorStyle, colorSpec, colorContrast) {
            if (compatibilitySeed != null) createBiliPaiStyleColorScheme(
                compatibilitySeed, false, false, colorStyle, colorSpec,
                colorContrast = colorContrast, seedPaletteStyle = effectiveSeedPaletteStyle,
            ) else if (effectiveSeedPaletteStyle.enabled) readSeedWallpaperColorScheme(context, false)
            else dynamicLightColorScheme(context)
        }
    } else {
        null
    }
    val dynamicDarkBaseScheme = if (
        md3ColorSource == Md3ColorSource.FOLLOW_WALLPAPER &&
        isDynamicColorActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    ) {
        remember(context, systemWallpaperRefreshToken, effectiveSeedPaletteStyle, compatibilitySeed, colorStyle, colorSpec, colorContrast) {
            if (compatibilitySeed != null) createBiliPaiStyleColorScheme(
                compatibilitySeed, true, false, colorStyle, colorSpec,
                colorContrast = colorContrast, seedPaletteStyle = effectiveSeedPaletteStyle,
            ) else if (effectiveSeedPaletteStyle.enabled) readSeedWallpaperColorScheme(context, true)
            else dynamicDarkColorScheme(context)
        }
    } else {
        null
    }
    val lightMaterialScheme = rememberBiliPaiStyleColorScheme(
        seedColor = customPrimaryColor,
        darkTheme = false,
        amoledDarkTheme = false,
        paletteStyle = colorStyle,
        colorSpec = colorSpec,
        uiStyle = uiStyle,
        dynamicBaseScheme = dynamicLightBaseScheme,
        colorContrast = colorContrast,
        seedPaletteStyle = effectiveSeedPaletteStyle,
    )
    val darkMaterialScheme = rememberBiliPaiStyleColorScheme(
        seedColor = customPrimaryColor,
        darkTheme = true,
        amoledDarkTheme = amoledDarkTheme,
        paletteStyle = colorStyle,
        colorSpec = colorSpec,
        uiStyle = uiStyle,
        dynamicBaseScheme = dynamicDarkBaseScheme,
        colorContrast = colorContrast,
        seedPaletteStyle = effectiveSeedPaletteStyle,
    )

    val baseThemeRoleOverrides = remember(lightMaterialScheme, darkMaterialScheme, uiStyle, amoledDarkTheme, liquidGlassEnabled) {
        // 高级编辑器从当前材质的实际色板开始，保留背景、文字与控件的配对关系。
        themeRoleOverridesFromSchemes(
            lightMaterialScheme, darkMaterialScheme, uiStyle, amoledDarkTheme, liquidGlassEnabled,
        )
    }
    val effectiveThemeRoleOverrides = remember(md3ColorSource, themeRoleOverrides, uiStyle, baseThemeRoleOverrides, md3CustomColorHex, effectiveSeedPaletteStyle) {
        // Extended palettes own all generated roles. Saved advanced edits remain
        // available when returning to Standard; no seed/primary rewrite in this mode.
        val effective = resolveEffectiveThemeRoleOverrides(md3ColorSource, themeRoleOverrides)
            .let { if (effectiveSeedPaletteStyle.enabled) it.copy(enabled = false) else it }
        if (effective.enabled) {
            enableThemeRoleOverrides(effective, baseThemeRoleOverrides, md3CustomColorHex)
        } else effective
    }
    val resolvedLightMaterialScheme = remember(
        lightMaterialScheme, effectiveThemeRoleOverrides, colorStyle, colorSpec, uiStyle,
        liquidGlassEnabled, md3ColorSource, customPrimaryColor, colorContrast, effectiveSeedPaletteStyle,
    ) {
        resolveConfiguredMaterialScheme(
            lightMaterialScheme, effectiveThemeRoleOverrides, false, colorStyle, colorSpec,
            colorContrast, effectiveSeedPaletteStyle, md3ColorSource, customPrimaryColor, liquidGlassEnabled, uiStyle,
        )
    }
    val resolvedDarkMaterialScheme = remember(
        darkMaterialScheme, effectiveThemeRoleOverrides, colorStyle, colorSpec, uiStyle,
        liquidGlassEnabled, md3ColorSource, customPrimaryColor, colorContrast, effectiveSeedPaletteStyle,
    ) {
        resolveConfiguredMaterialScheme(
            darkMaterialScheme, effectiveThemeRoleOverrides, true, colorStyle, colorSpec,
            colorContrast, effectiveSeedPaletteStyle, md3ColorSource, customPrimaryColor, liquidGlassEnabled, uiStyle,
        )
    }
    val preserveGeneratedPalette = effectiveSeedPaletteStyle.enabled
    val lightEndpointPalette = remember(
        resolvedLightMaterialScheme, uiStyle, md3ColorSource, amoledDarkTheme,
        wallpaperPaletteOverrides, customPrimaryColor, effectiveThemeRoleOverrides, liquidGlassEnabled, preserveGeneratedPalette,
    ) {
        resolveAppThemeEndpointPalette(
            base = resolvedLightMaterialScheme,
            uiStyle = uiStyle,
            source = md3ColorSource,
            darkTheme = false,
            amoledDarkTheme = false,
            wallpaperOverrides = wallpaperPaletteOverrides,
            customSeed = customPrimaryColor,
            roleOverrides = effectiveThemeRoleOverrides,
            liquidGlassEnabled = liquidGlassEnabled,
            preserveGeneratedPalette = preserveGeneratedPalette,
        )
    }
    val darkEndpointPalette = remember(
        resolvedDarkMaterialScheme, uiStyle, md3ColorSource, amoledDarkTheme,
        wallpaperPaletteOverrides, customPrimaryColor, effectiveThemeRoleOverrides, liquidGlassEnabled, preserveGeneratedPalette,
    ) {
        resolveAppThemeEndpointPalette(
            base = resolvedDarkMaterialScheme,
            uiStyle = uiStyle,
            source = md3ColorSource,
            darkTheme = true,
            amoledDarkTheme = amoledDarkTheme,
            wallpaperOverrides = wallpaperPaletteOverrides,
            customSeed = customPrimaryColor,
            roleOverrides = effectiveThemeRoleOverrides,
            liquidGlassEnabled = liquidGlassEnabled,
            preserveGeneratedPalette = preserveGeneratedPalette,
        )
    }
    // Only immutable settings/resource endpoints enter the transition. Animated frame
    // palettes flow down to components and never become new generation inputs.
    val targetPalette = if (darkTheme) darkEndpointPalette else lightEndpointPalette
    val themeIconPaletteIndex = rememberAppThemeIconPaletteIndex(targetPalette.material.primary)
    if (syncLauncherIcon) {
        SyncAppThemeLauncherIcon(themeIconPaletteIndex)
    }
    val materialColorScheme = targetPalette.material

    //  [新增] 动态设置状态栏图标颜色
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

    val platformOverscrollFactory = androidx.compose.foundation.rememberPlatformOverscrollFactory()
    val wallpaperPreviewSchemes = remember(dynamicLightBaseScheme, dynamicDarkBaseScheme) {
        ThemeWallpaperPreviewSchemes(dynamicLightBaseScheme, dynamicDarkBaseScheme)
    }
    CompositionLocalProvider(
        LocalThemeWallpaperPreviewSchemes provides wallpaperPreviewSchemes,
        com.android.purebilibili.core.ui.LocalPredictiveBackGestureEnabled provides predictiveBackEnabled,
        LocalAppUiStyle provides uiStyle,
        LocalDynamicColorActive provides isDynamicColorActive,
        LocalWallpaperColorCompatibility provides wallpaperCompatibility,
        LocalBaseThemeRoleOverrides provides baseThemeRoleOverrides,
        com.android.purebilibili.core.ui.LocalLiquidControlThemeColor provides targetPalette.liquidAccent,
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
        LocalAppThemeIconPrimary provides targetPalette.material.primary,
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
