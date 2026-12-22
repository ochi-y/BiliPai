@file:OptIn(androidx.compose.animation.ExperimentalAnimationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.android.purebilibili.feature.settings

import com.android.purebilibili.core.ui.localizedDescription
import com.android.purebilibili.core.ui.localizedLabel
import com.android.purebilibili.app.StatusBarScrollableContent

import com.android.purebilibili.core.theme.SeedPaletteStyle
import com.android.purebilibili.core.theme.SeedPresetColors
import com.android.purebilibili.core.theme.SeedPresetColorNames
import com.android.purebilibili.core.theme.rememberSeedStyleSwatches

import com.android.purebilibili.feature.settings.screen.DarkThemeSchedulePreference

import com.android.purebilibili.core.ui.AppContentColors

import com.android.purebilibili.core.ui.components.AppColorPicker
import coil3.request.crossfade
import com.android.purebilibili.core.ui.AppIconStyle
import com.android.purebilibili.core.ui.AppListItemStyle
import com.android.purebilibili.core.ui.components.AppIcon
import com.android.purebilibili.core.ui.components.AppSliderDialogPreference
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.store.MAX_HOME_REFRESH_COUNT
import com.android.purebilibili.core.store.MIN_HOME_REFRESH_COUNT
import kotlin.math.roundToInt

import com.android.purebilibili.core.ui.components.AppSegmentOption

import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.android.purebilibili.feature.settings.ui.LocalSettingsTopContentPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import com.android.purebilibili.core.ui.components.appVerticalScroll as verticalScroll
import androidx.compose.foundation.layout.*
import com.android.purebilibili.core.ui.components.AppLazyColumn as LazyColumn
import com.android.purebilibili.core.ui.components.AppLazyRow as LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.*
import com.android.purebilibili.core.theme.AppUiStyle
import com.android.purebilibili.core.ui.AdaptivePlainTooltipBox
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppShapes
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.ContainerLevel
import androidx.compose.animation.core.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.purebilibili.R
import com.android.purebilibili.core.store.BackToTopSettingsStore
import com.android.purebilibili.core.store.DEFAULT_BACK_TO_TOP_BUTTON_ENABLED
import com.android.purebilibili.core.store.HomeDurationStyle
import com.android.purebilibili.core.store.HomeFeedCardWidthPreset
import com.android.purebilibili.core.store.HomeFeedCardStyle
import com.android.purebilibili.core.store.SingleColumnCardStyle
import com.android.purebilibili.core.store.HomeWallpaperEffectMode
import com.android.purebilibili.core.store.CommonListHeaderCollapseMode
import com.android.purebilibili.core.store.HomeWallpaperEffectScope
import com.android.purebilibili.core.store.HomeCardBackgroundMode
import com.android.purebilibili.feature.settings.homeCardBackgroundModeLabel
import com.android.purebilibili.feature.profile.ALPINE_PAGE_WALLPAPER_URI
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.store.SettingsIconGlyphs
import com.android.purebilibili.core.store.ThemeModeRoleOverrides
import com.android.purebilibili.core.store.ThemeRoleOverrides
import com.android.purebilibili.core.theme.deleteStoredAppFont
import com.android.purebilibili.core.theme.AppFontWeightPreset
import com.android.purebilibili.core.theme.importAppFontFromUri
import com.android.purebilibili.core.theme.resolveAppFontCoverageNotice
import com.android.purebilibili.core.theme.*
import com.android.purebilibili.core.ui.adaptive.resolveDeviceUiProfile
import com.android.purebilibili.core.ui.adaptive.resolveEffectiveMotionTier
import com.android.purebilibili.core.ui.blur.BlurIntensity
import com.android.purebilibili.core.ui.blur.resolveHomeChromeLiquidGlassEnabled
import com.android.purebilibili.core.ui.performance.SYSTEM_AUTO_DISPLAY_MODE_ID
import com.android.purebilibili.core.ui.performance.applyPreferredDisplayMode
import com.android.purebilibili.core.ui.performance.displayModePreferenceLabel
import com.android.purebilibili.core.ui.performance.normalizePreferredDisplayModeId
import com.android.purebilibili.core.ui.performance.supportedAppDisplayModes
import com.android.purebilibili.core.ui.getWindowNavigationBarColor
import com.android.purebilibili.core.ui.rememberAppSparklesIcon
import com.android.purebilibili.core.ui.setWindowNavigationBarColor
import com.android.purebilibili.feature.settings.ui.SettingsPageScaffold
import com.android.purebilibili.core.util.HapticType
import com.android.purebilibili.core.util.LocalWindowSizeClass
import com.android.purebilibili.feature.home.effectiveGridColumnCountForWindow
import com.android.purebilibili.core.util.rememberHapticFeedback
import kotlinx.coroutines.launch
import com.android.purebilibili.core.ui.components.*
import com.android.purebilibili.core.ui.animation.EntranceGroup
import com.android.purebilibili.core.ui.animation.entrance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.ui.AppStatusPillBus
import com.android.purebilibili.core.ui.AppDialogAction

/**
 *  外观设置二级页面
 * iOS 风格设计
 */
enum class AppearanceSettingsContentMode {
    APPEARANCE,
    HOME,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onBack: () -> Unit,
    onNavigateToIconSettings: () -> Unit = {},
    contentMode: AppearanceSettingsContentMode = AppearanceSettingsContentMode.APPEARANCE,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val homeConfiguration = rememberSettingsHomeConfiguration()
    val effectiveLiquidGlassEnabled = resolveHomeChromeLiquidGlassEnabled(
        userEnabled = homeConfiguration.otherGlassEnabled,
        sdkInt = Build.VERSION.SDK_INT,
    )
    val coroutineScope = rememberCoroutineScope()
    var pendingLanguageRestart by remember { mutableStateOf<AppLanguage?>(null) }
    val backLabel = stringResource(R.string.common_back)
    val screenTitle = when (contentMode) {
        AppearanceSettingsContentMode.APPEARANCE -> stringResource(SettingsRootCategory.APPEARANCE_THEME.titleResource())
        AppearanceSettingsContentMode.HOME -> context.getString(R.string.appearance_home_and_dynamic_title)
    }
    val restartDialogTitle = stringResource(R.string.app_language_restart_dialog_title)
    val restartDialogMessage = stringResource(R.string.app_language_restart_dialog_message)
    val restartDialogConfirm = stringResource(R.string.app_language_restart_dialog_confirm)

    val bottomContentPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    //  [修复] 设置导航栏透明，确保底部手势栏沉浸式效果
    androidx.compose.runtime.DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        val originalNavBarColor = window?.let(::getWindowNavigationBarColor)
            ?: android.graphics.Color.TRANSPARENT

        if (window != null) {
            setWindowNavigationBarColor(window, android.graphics.Color.TRANSPARENT)
        }

        onDispose {
            if (window != null) {
                setWindowNavigationBarColor(window, originalNavBarColor)
            }
        }
    }

    val navigation = rememberDetailNavigation(
        if (contentMode == AppearanceSettingsContentMode.HOME) SettingsSearchTarget.HOME_FEED else SettingsSearchTarget.APPEARANCE,
        onBack,
        if (contentMode == AppearanceSettingsContentMode.HOME) homeDetails else appearanceDetails,
    )
    SettingsPageScaffold(
        title = navigation.page?.let { stringResource(it.title) } ?: screenTitle,
        onBack = navigation.back,
        backContentDescription = backLabel,
        bottomContentPadding = bottomContentPadding,
        scrollHost = SettingsPageScrollHost.External,
        externalContentHandlesTopPadding = true,
        topBarBlurEnabled = state.headerBlurEnabled,
    ) {
        CompositionLocalProvider(LocalSettingsLiquidGlassEnabled provides effectiveLiquidGlassEnabled) {
            AppearanceSettingsContent(
                navigation = navigation,
                state = state,
                onNavigateToIconSettings = onNavigateToIconSettings,
                contentMode = contentMode,
                viewModel = viewModel,
                context = context,
                onAppLanguageChange = { language ->
                    if (shouldPromptAppRestartForLanguageChange(state.appLanguage, language)) {
                        pendingLanguageRestart = language
                    }
                },
            )
        }
    }

    pendingLanguageRestart?.let { pendingLanguage ->
        AppAlertDialog(
            onDismissRequest = { pendingLanguageRestart = null },
            title = { AppText(restartDialogTitle) },
            text = { AppText(restartDialogMessage) },
            confirmButton = {
                AppDialogAction(
                    onClick = {
                        pendingLanguageRestart = null
                        coroutineScope.launch {
                            persistAndApplyAppLanguageBeforeRestart(
                                appLanguage = pendingLanguage,
                                persist = { SettingsManager.setAppLanguage(context, it) },
                                restart = { restartApp(context) }
                            )
                        }
                    }
                ) {
                    AppText(restartDialogConfirm)
                }
            },
            dismissButton = {
                AppDialogAction(onClick = { pendingLanguageRestart = null }) {
                    AppText(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}

@Composable
fun HomeSettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onBack: () -> Unit,
) {
    AppearanceSettingsScreen(
        viewModel = viewModel,
        onBack = onBack,
        contentMode = AppearanceSettingsContentMode.HOME,
    )
}

@Composable
private fun AppearanceSettingsContent(
    navigation: DetailNavigation,
    modifier: Modifier = Modifier,
    state: SettingsUiState,
    onNavigateToIconSettings: () -> Unit,
    contentMode: AppearanceSettingsContentMode,
    viewModel: SettingsViewModel,
    context: android.content.Context,
    onAppLanguageChange: (AppLanguage) -> Unit,
) {
    val homeConfiguration = rememberSettingsHomeConfiguration()
    val themeConfiguration = rememberSettingsThemeConfiguration()
    val activity = context as? android.app.Activity
    val supportedDisplayModes = remember(activity) {
        activity?.supportedAppDisplayModes().orEmpty()
    }
    val storedScreenDisplayModeId by remember(context) { SettingsManager.getScreenDisplayModeId(context) }
        .collectAsStateWithLifecycle(initialValue = SYSTEM_AUTO_DISPLAY_MODE_ID)
    val selectedScreenDisplayModeId = remember(storedScreenDisplayModeId, supportedDisplayModes) {
        normalizePreferredDisplayModeId(
            preferredModeId = storedScreenDisplayModeId,
            supportedModes = supportedDisplayModes,
        )
    }
    val screenDisplayModeOptions = remember(supportedDisplayModes) {
        listOf(AppSegmentOption(SYSTEM_AUTO_DISPLAY_MODE_ID, context.getString(R.string.appearance_display_follow_system))) +
            supportedDisplayModes.map { mode ->
                AppSegmentOption(mode.modeId, displayModePreferenceLabel(mode))
            }
    }
    val selectedScreenDisplayModeLabel = screenDisplayModeOptions
        .firstOrNull { option -> option.value == selectedScreenDisplayModeId }
        ?.label
        ?: context.getString(R.string.appearance_display_follow_system)
    val singleChoicePresentation = themeConfiguration.singleChoicePresentation
    val pinchToChangeGridColumnsEnabled = homeConfiguration.pinchToChangeGridColumnsEnabled
    val themeSwitchTransitionOptions = ThemeSwitchTransitionStyle.entries.map { style ->
        AppSegmentOption(style, style.localizedLabel(), style.localizedDescription())
    }
    val themeSwitchTransitionController = LocalThemeSwitchTransitionController.current
    val appListItemStyleOptions = remember(context) {
        resolveAppListItemStyleOptions().map { option ->
            option.copy(label = context.getString(when (option.value) {
                AppListItemStyle.AUTO -> R.string.appearance_option_follow_preset
                AppListItemStyle.CUSTOM -> R.string.appearance_option_custom_list_items
                AppListItemStyle.NATIVE -> R.string.appearance_option_native_components
            }))
        }
    }
    val appIconStyleOptions = remember(context) {
        resolveAppIconStyleOptions().map { option ->
            option.copy(label = context.getString(when (option.value) {
                AppIconStyle.AUTO -> R.string.appearance_option_follow_preset
                AppIconStyle.SOFT_COLORFUL -> R.string.appearance_option_soft_colorful
                AppIconStyle.VIVID_COLORFUL -> R.string.appearance_option_vivid_colorful
                AppIconStyle.THEME_CONTAINER -> R.string.appearance_option_theme_container
                AppIconStyle.MD3_STANDARD -> R.string.appearance_option_monochrome_line
            }))
        }
    }
    val singleChoicePresentationOptions = remember(context) {
        listOf(
            AppSegmentOption(AppSingleChoicePresentation.WINDOW_POPUP, context.getString(R.string.appearance_display_choice_popup)),
            AppSegmentOption(AppSingleChoicePresentation.CENTERED_DIALOG, context.getString(R.string.appearance_display_choice_dialog)),
        )
    }
    val settingsIconGlyphOptions = remember(context) {
        SettingsIconGlyphs.entries.map { glyphs ->
            AppSegmentOption(
                value = glyphs,
                label = context.getString(glyphs.labelResId),
                description = context.getString(glyphs.descriptionResId),
            )
        }
    }
    val page = navigation.page
    val listState = navigation.list
    StatusBarScrollableContent(listState)
    // Animation Trigger
    val displayModeTint = rememberAdaptiveSemanticIconTint(AppContentColors.accent())

    val displayMetricsSnapshot = LocalDisplayMetricsSnapshot.current
    val windowSizeClass = LocalWindowSizeClass.current
    val isTablet = windowSizeClass.isTablet
    val sectionKeys = page?.keys ?: when (contentMode) {
        AppearanceSettingsContentMode.APPEARANCE -> listOf(
            "appearance_scene_recipes", "appearance_display_mode_title", "appearance_display_mode", "appearance_links",
        )
        AppearanceSettingsContentMode.HOME -> listOf("home_list_title", "home_mode")
    }
    SettingsSectionFocusEffect(
        listState = listState,
        target = if (contentMode == AppearanceSettingsContentMode.HOME) SettingsSearchTarget.HOME_FEED else SettingsSearchTarget.APPEARANCE,
        sectionKeys = sectionKeys,
    )
    val deviceUiProfile = remember(windowSizeClass.widthSizeClass) {
        resolveDeviceUiProfile(
            widthSizeClass = windowSizeClass.widthSizeClass
        )
    }
    val scope = rememberCoroutineScope()
    val themeModeTitle = stringResource(R.string.appearance_theme_mode_title)
    val themeModeSubtitle = stringResource(R.string.appearance_theme_mode_subtitle)
    val themeModeFollowSystemLabel = stringResource(R.string.theme_mode_follow_system)
    val themeModeLightLabel = stringResource(R.string.theme_mode_light)
    val themeModeDarkLabel = stringResource(R.string.theme_mode_dark)
    val themeModeFollowSystemShortLabel = stringResource(R.string.theme_mode_follow_system_short)
    val themeModeLightShortLabel = stringResource(R.string.theme_mode_light_short)
    val themeModeDarkShortLabel = stringResource(R.string.theme_mode_dark_short)
    val themeModeOptions = remember(
        themeModeFollowSystemShortLabel,
        themeModeLightShortLabel,
        themeModeDarkShortLabel
    ) {
        resolveThemeModeSegmentOptions(
            followSystemLabel = themeModeFollowSystemShortLabel,
            lightLabel = themeModeLightShortLabel,
            darkLabel = themeModeDarkShortLabel
        )
    }
    val selectedThemeModeLabel = remember(
        state.themeMode,
        themeModeFollowSystemLabel,
        themeModeLightLabel,
        themeModeDarkLabel
    ) {
        when (state.themeMode) {
            AppThemeMode.FOLLOW_SYSTEM -> themeModeFollowSystemLabel
            AppThemeMode.LIGHT -> themeModeLightLabel
            AppThemeMode.DARK -> themeModeDarkLabel
        }
    }
    val darkThemeStyleTitle = stringResource(R.string.appearance_dark_theme_style_title)
    val darkThemeStyleSubtitle = stringResource(R.string.appearance_dark_theme_style_subtitle)
    val darkThemeStyleDefaultLabel = stringResource(R.string.dark_theme_style_default)
    val darkThemeStyleAmoledLabel = stringResource(R.string.dark_theme_style_amoled)
    val darkThemeStyleDefaultShortLabel = stringResource(R.string.dark_theme_style_default_short)
    val darkThemeStyleAmoledShortLabel = stringResource(R.string.dark_theme_style_amoled_short)
    val darkThemeStyleOptions = remember(
        darkThemeStyleDefaultShortLabel,
        darkThemeStyleAmoledShortLabel
    ) {
        resolveDarkThemeStyleSegmentOptions(
            defaultLabel = darkThemeStyleDefaultShortLabel,
            amoledLabel = darkThemeStyleAmoledShortLabel
        )
    }
    val selectedDarkThemeStyleLabel = remember(
        state.darkThemeStyle,
        darkThemeStyleDefaultLabel,
        darkThemeStyleAmoledLabel
    ) {
        when (state.darkThemeStyle) {
            DarkThemeStyle.DEFAULT -> darkThemeStyleDefaultLabel
            DarkThemeStyle.AMOLED -> darkThemeStyleAmoledLabel
        }
    }
    val appLanguageTitle = stringResource(R.string.appearance_app_language_title)
    val appLanguageSubtitle = stringResource(R.string.appearance_app_language_subtitle)
    val appLanguageFollowSystemLabel = stringResource(R.string.app_language_follow_system)
    val appLanguageSimplifiedLabel = stringResource(R.string.app_language_simplified_chinese)
    val appLanguageTraditionalLabel = stringResource(R.string.app_language_traditional_chinese)
    val appLanguageEnglishLabel = stringResource(R.string.app_language_english)
    val appLanguageFollowSystemShortLabel = stringResource(R.string.app_language_follow_system_short)
    val appLanguageSimplifiedShortLabel = stringResource(R.string.app_language_simplified_chinese_short)
    val appLanguageTraditionalShortLabel = stringResource(R.string.app_language_traditional_chinese_short)
    val appLanguageEnglishShortLabel = stringResource(R.string.app_language_english_short)
    val appLanguageOptions = remember(
        appLanguageFollowSystemShortLabel,
        appLanguageSimplifiedShortLabel,
        appLanguageTraditionalShortLabel,
        appLanguageEnglishShortLabel
    ) {
        resolveAppLanguageSegmentOptions(
            followSystemLabel = appLanguageFollowSystemShortLabel,
            simplifiedChineseLabel = appLanguageSimplifiedShortLabel,
            traditionalChineseLabel = appLanguageTraditionalShortLabel,
            englishLabel = appLanguageEnglishShortLabel
        )
    }
    val selectedAppLanguageLabel = remember(
        state.appLanguage,
        appLanguageFollowSystemLabel,
        appLanguageSimplifiedLabel,
        appLanguageTraditionalLabel,
        appLanguageEnglishLabel
    ) {
        when (state.appLanguage) {
            AppLanguage.FOLLOW_SYSTEM -> appLanguageFollowSystemLabel
            AppLanguage.SIMPLIFIED_CHINESE -> appLanguageSimplifiedLabel
            AppLanguage.TRADITIONAL_CHINESE_TAIWAN -> appLanguageTraditionalLabel
            AppLanguage.ENGLISH -> appLanguageEnglishLabel
        }
    }
    val navigationBarBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottomPadding = resolveAppearanceBottomPadding(
        navigationBarsBottom = navigationBarBottomPadding,
        expandableSectionEnabled = true
    )
    val compactVideoStatsOnCover = homeConfiguration.compactVideoStatsOnCover
    val backToTopButtonEnabled by remember(context) { BackToTopSettingsStore.isEnabled(context) }
        .collectAsStateWithLifecycle(initialValue = DEFAULT_BACK_TO_TOP_BUTTON_ENABLED)
    val backToTopCustomOffset by remember(context) {
        BackToTopSettingsStore.getCustomOffsetDp(context)
    }.collectAsStateWithLifecycle(initialValue = BackToTopSettingsStore.getCachedOffsetDp())
    val hasCustomBackToTopOffset = backToTopCustomOffset.first != 0f || backToTopCustomOffset.second != 0f
    val homeWallpaperSelection by remember(context) { SettingsManager.getHomeWallpaperSelection(context) }
        .collectAsStateWithLifecycle(initialValue = com.android.purebilibili.core.store.home.HomeWallpaperSelection())
    val dedicatedHomeWallpaperUri = homeWallpaperSelection.uri
    val wallpaperPreviewIsTablet = com.android.purebilibili.core.util.LocalWindowSizeClass.current.isTablet
    val splashWallpaperFallbackUri by remember(context) { SettingsManager.getSplashWallpaperUri(context) }
        .collectAsStateWithLifecycle(initialValue = "")
    val resolvedHomeWallpaperUri = remember(dedicatedHomeWallpaperUri, splashWallpaperFallbackUri) {
        com.android.purebilibili.feature.home.resolveHomeWallpaperUri(dedicatedHomeWallpaperUri, splashWallpaperFallbackUri)
    }
    val homeWallpaperFollowsSplash = dedicatedHomeWallpaperUri.isBlank() && splashWallpaperFallbackUri.isNotBlank()
    val homeWallpaperIsStatic = key(resolvedHomeWallpaperUri) {
        com.android.purebilibili.core.ui.wallpaper.rememberIsStaticWallpaper(resolvedHomeWallpaperUri)
    }
    val previewIsDarkTheme = com.android.purebilibili.core.ui.isAppInDarkTheme()
    val activePreviewWallpaperUri = remember(homeWallpaperSelection, splashWallpaperFallbackUri, previewIsDarkTheme) {
        com.android.purebilibili.feature.home.resolveHomeWallpaperUri(
            homeWallpaperSelection.activeUri(previewIsDarkTheme),
            splashWallpaperFallbackUri,
        )
    }
    val activePreviewWallpaperIsStatic = key(activePreviewWallpaperUri) {
        com.android.purebilibili.core.ui.wallpaper.rememberIsStaticWallpaper(activePreviewWallpaperUri)
    }
    val previewWallpaper = PreviewWallpaper(activePreviewWallpaperUri, homeWallpaperSelection, activePreviewWallpaperIsStatic)
    val homeWallpaperEffectMode = homeConfiguration.homeWallpaperEffectMode
    val homeWallpaperEffectScope = homeConfiguration.homeWallpaperEffectScope
    val wallpaperDataSaverActive by remember(context) {
        com.android.purebilibili.core.store.DataSaverState.get(context).active
    }
    var draftWallpaperBlurDp by remember { mutableStateOf<Float?>(null) }
    var draftWallpaperDimPercent by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(homeConfiguration.homeWallpaperCustomBlurDp) {
        if (draftWallpaperBlurDp == homeConfiguration.homeWallpaperCustomBlurDp) {
            draftWallpaperBlurDp = null
        }
    }
    LaunchedEffect(homeConfiguration.homeWallpaperDimPercent) {
        if (draftWallpaperDimPercent == homeConfiguration.homeWallpaperDimPercent) {
            draftWallpaperDimPercent = null
        }
    }
    val previewHomeConfiguration = remember(homeConfiguration, draftWallpaperBlurDp, draftWallpaperDimPercent) {
        if (draftWallpaperBlurDp == null && draftWallpaperDimPercent == null) {
            homeConfiguration
        } else {
            homeConfiguration.copy(
                homeWallpaperCustomBlurDp = draftWallpaperBlurDp ?: homeConfiguration.homeWallpaperCustomBlurDp,
                homeWallpaperDimPercent = draftWallpaperDimPercent ?: homeConfiguration.homeWallpaperDimPercent,
            )
        }
    }
    val currentDraftWallpaperBlurDp by rememberUpdatedState(draftWallpaperBlurDp)
    val currentDraftWallpaperDimPercent by rememberUpdatedState(draftWallpaperDimPercent)
    val homeWallpaperEffectOptions = remember {
        listOf(
            AppSegmentOption(HomeWallpaperEffectMode.OFF, context.getString(R.string.appearance_wallpaper_effect_off)),
            AppSegmentOption(HomeWallpaperEffectMode.SOFT_BLUR, context.getString(R.string.appearance_wallpaper_effect_soft)),
            AppSegmentOption(HomeWallpaperEffectMode.STRONG_BLUR, context.getString(R.string.appearance_wallpaper_effect_strong)),
            AppSegmentOption(HomeWallpaperEffectMode.ORIGINAL, context.getString(R.string.appearance_wallpaper_effect_original))
        )
    }
    val homeWallpaperEffectScopeOptions = remember {
        listOf(
            AppSegmentOption(HomeWallpaperEffectScope.HOME_ONLY, context.getString(R.string.appearance_wallpaper_scope_home)),
            AppSegmentOption(HomeWallpaperEffectScope.BROWSING, context.getString(R.string.appearance_wallpaper_scope_browsing)),
            AppSegmentOption(HomeWallpaperEffectScope.GLOBAL, context.getString(R.string.appearance_wallpaper_scope_global))
        )
    }
    val showPgcTimeline = homeConfiguration.showPgcTimeline
    val commonListHeaderCollapseMode = homeConfiguration.commonListHeaderCollapseMode
    val commonListHeaderCollapseOptions = remember {
        listOf(
            AppSegmentOption(CommonListHeaderCollapseMode.ALWAYS_VISIBLE, context.getString(R.string.appearance_header_always)),
            AppSegmentOption(CommonListHeaderCollapseMode.SHOW_ON_REVERSE_SCROLL, context.getString(R.string.appearance_header_reverse_scroll)),
            AppSegmentOption(CommonListHeaderCollapseMode.SHOW_AT_TOP_ONLY, context.getString(R.string.appearance_header_top_only))
        )
    }
    val homeUpBadgesVisible = homeConfiguration.showHomeUpBadges
    val homeUpAvatarsVisible = homeConfiguration.showHomeUpAvatars
    val homePublishTimeVisible = homeConfiguration.showHomePublishTime
    val fullVideoCardContentVisible = homeConfiguration.showFullVideoCardContent
    val videoCardLongPressActionEnabled = homeConfiguration.videoCardLongPressActionEnabled
    val homeCardBackgroundMode = HomeCardBackgroundMode.fromSettings(
        dynamicTint = homeConfiguration.homeCardDynamicTintEnabled,
        fixedBlur = homeConfiguration.homeCardFixedBlurEnabled,
    )
    val homeCardBackgroundOptions = HomeCardBackgroundMode.entries.map { mode ->
        AppSegmentOption(mode, stringResource(homeCardBackgroundModeLabel(mode)))
    }
    val homeDurationStyle = homeConfiguration.homeDurationStyle
    val homeFeedCardStyle = homeConfiguration.homeFeedCardStyle
    val homeHeroCarouselEnabled = homeConfiguration.homeHeroCarouselEnabled
    val homeHeroCarouselAutoplayEnabled = homeConfiguration.homeHeroCarouselAutoplayEnabled
    val storedThemeRoleOverrides = themeConfiguration.themeRoleOverrides
    val baseThemeRoleOverrides = LocalBaseThemeRoleOverrides.current
    val themeRoleOverrides = remember(storedThemeRoleOverrides, baseThemeRoleOverrides, state.md3CustomColorHex) {
        if (storedThemeRoleOverrides.enabled) {
            com.android.purebilibili.core.theme.enableThemeRoleOverrides(
                storedThemeRoleOverrides, baseThemeRoleOverrides, state.md3CustomColorHex,
            )
        } else storedThemeRoleOverrides
    }
    val showOnlineCount = if (contentMode == AppearanceSettingsContentMode.HOME) {
        remember(context) { SettingsManager.getShowCardOnlineCount(context) }
            .collectAsStateWithLifecycle(initialValue = false).value
    } else {
        false
    }
    val showProfileEditButton by remember(context) { SettingsManager.getShowProfileEditButton(context) }
        .collectAsStateWithLifecycle(initialValue = false)
    val hideGlobalStatusBar by remember(context) { SettingsManager.getHideGlobalStatusBar(context) }
        .collectAsStateWithLifecycle(initialValue = false)
    val appOrientationPolicy by remember(context) { SettingsManager.getAppOrientationPolicy(context) }
        .collectAsStateWithLifecycle(initialValue = SettingsManager.getAppOrientationPolicySync(context))
    val appOrientationPolicyOptions = remember {
        com.android.purebilibili.core.store.AppOrientationPolicy.entries.map { policy ->
            AppSegmentOption(policy, policy.label)
        }
    }
    val sleepReminderConfig = if (contentMode == AppearanceSettingsContentMode.HOME) {
        remember(context) { SettingsManager.getSleepReminderConfig(context) }
            .collectAsStateWithLifecycle(initialValue = com.android.purebilibili.feature.home.SleepReminderConfig()).value
    } else {
        com.android.purebilibili.feature.home.SleepReminderConfig()
    }
    var showSleepReminderDialog by remember { mutableStateOf(false) }
    var showSleepReminderPreview by remember { mutableStateOf(false) }
    val effectiveLiquidGlassEnabled = resolveHomeChromeLiquidGlassEnabled(
        userEnabled = homeConfiguration.otherGlassEnabled,
        sdkInt = Build.VERSION.SDK_INT,
    )
    val wallpaperPreviewOverrides = themeConfiguration.wallpaperPaletteOverrides
    val palettePreviewConfiguration = ThemePreviewConfiguration(
        uiStyle = LocalAppUiStyle.current,
        source = state.md3ColorSource,
        liquidGlassEnabled = effectiveLiquidGlassEnabled,
        amoledDarkTheme = state.darkThemeStyle == DarkThemeStyle.AMOLED,
        roleOverrides = themeRoleOverrides,
        wallpaperOverrides = wallpaperPreviewOverrides,
        wallpaperSchemes = com.android.purebilibili.core.theme.LocalThemeWallpaperPreviewSchemes.current,
    )
    val showThemeColorPicker = shouldShowMd3CustomColorControls(state.md3ColorSource)
    val md3ColorSourceOptions = remember { resolveMd3ColorSourceOptions() }
    val selectedMd3ColorSourceLabel = md3ColorSourceOptions
        .firstOrNull { it.value == state.md3ColorSource }
        ?.label ?: state.md3ColorSource.label
    val selectedCustomThemeColor = remember(state.md3CustomColorHex) {
        parseMd3CustomColorHex(state.md3CustomColorHex)
    }
    val displayedThemeColors = if (state.seedPaletteStyle.enabled) SeedPresetColors else ThemeColors
    val displayedThemeColorNames = if (state.seedPaletteStyle.enabled) SeedPresetColorNames else LocalizedThemeColorNames
    val selectedThemeColorName = remember(selectedCustomThemeColor, state.seedPaletteStyle) {
        val selectedIndex = displayedThemeColors.indexOf(selectedCustomThemeColor)
        displayedThemeColorNames.getOrNull(selectedIndex) ?: context.getString(R.string.appearance_custom_theme_color_title)
    }
    var themeColorPaletteExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(showThemeColorPicker) {
        if (!showThemeColorPicker) themeColorPaletteExpanded = false
    }
    val colorStyleOptions = remember { resolveColorStyleOptions() }
    val colorSpecOptions = remember(state.colorStyle, state.seedPaletteStyle) {
        resolveColorSpecOptions(state.colorStyle, state.seedPaletteStyle)
    }
    val effectiveColorSpec = resolveSelectedColorSpec(state.colorSpec, state.colorStyle, state.seedPaletteStyle)
    val colorContrastOptions = remember { resolveColorContrastOptions() }
    // 主题模式 / 深色主题风格选项示意图的种子与预览方案：与色板小样共用同一来源和
    // 配置推导，输入变化时一次性重算，后面嵌套的色板预览也复用这份种子。
    val themePreviewCompatibilitySeed = com.android.purebilibili.core.theme.LocalWallpaperColorCompatibility.current.seed
    val themePreviewSeed = remember(
        state.md3ColorSource, state.md3CustomColorHex, state.themeColorIndex,
        MaterialTheme.colorScheme.primary, themePreviewCompatibilitySeed,
    ) {
        resolveMd3ThemeSeedColor(
            state.md3ColorSource, state.md3CustomColorHex, state.themeColorIndex,
            wallpaperSeed = if (state.md3ColorSource == Md3ColorSource.WALLPAPER_RETONED) {
                themePreviewCompatibilitySeed ?: com.android.purebilibili.core.theme.readSystemWallpaperSeed(context)
            } else null,
        )
    }

    var previewWindow by rememberSaveable(contentMode, windowSizeClass.widthDp, windowSizeClass.heightDp) {
        mutableStateOf(PreviewWindow.Current)
    }
    val previewDetail = page == SettingsDetail.Layout || page == SettingsDetail.Cards ||
        page == SettingsDetail.Wallpaper || page == SettingsDetail.Modules
    val pinPreview = previewDetail && windowSizeClass.heightDp >= 600.dp && windowSizeClass.widthDp >= 320.dp &&
        androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.3f
    val topInset = LocalSettingsTopContentPadding.current
    Column(modifier.fillMaxSize()) {
        if (pinPreview) {
            Spacer(Modifier.height(topInset))
            HomeCardSettingsPreview(previewHomeConfiguration, showOnlineCount, previewWindow, previewWallpaper) { previewWindow = it }
        }
    EntranceGroup {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = if (pinPreview) 0.dp else topInset, bottom = contentBottomPadding),
    ) {
        if (page == null && contentMode == AppearanceSettingsContentMode.HOME) {
            //  首页与列表
            item(key = "home_list_title") {
                Box(modifier = Modifier.entrance()) {
                    AppPreferenceSectionTitle(context.getString(R.string.home_settings_section_list))
                }
            }
            item(key = "home_mode", contentType = "settings_preference_group") {
                AppPreferenceGroup(modifier = Modifier.padding(bottom = 16.dp)) {
                    val displayMode = homeConfiguration.displayMode
                    val currentDisplayMode = DisplayMode.entries
                        .firstOrNull { it.value == displayMode }
                    SettingsSingleChoicePreference(
                        title = context.getString(R.string.home_settings_display_style_title),
                        subtitle = context.getString(when (currentDisplayMode) {
                            DisplayMode.DoubleGrid -> R.string.home_settings_display_mode_grid_desc
                            DisplayMode.SingleColumn -> R.string.home_settings_display_mode_single_desc
                            null -> R.string.home_settings_display_style_summary
                        }),
                        options = DisplayMode.entries.map { mode ->
                            AppSegmentOption(mode.value, context.getString(when (mode) {
                                DisplayMode.DoubleGrid -> R.string.home_settings_display_mode_grid
                                DisplayMode.SingleColumn -> R.string.home_settings_display_mode_single
                            }))
                        },
                        selectedValue = displayMode,
                        optionLeading = { value ->
                            val sample = resolveHomePreviewLayout(
                                homeConfiguration.copy(displayMode = value), previewWindow.resolve(windowSizeClass),
                                com.android.purebilibili.core.ui.isMiuixNonGlassEnabled(),
                            )
                            SettingsOptionPreviewThumb(SettingsOptionPreview.Feed(sample.columns, sample.horizontal))
                        },
                        icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_FEED),
                        iconTint = displayModeTint,
                        onSelectionChange = viewModel::setDisplayMode,
                    )
                    SettingsDetailRows(navigation.links, navigation.open, hasLeadingRow = true) { detail ->
                        when (detail) {
                            SettingsDetail.Layout -> context.getString(
                                R.string.home_settings_grid_columns_count,
                                resolveHomePreviewLayout(
                                    homeConfiguration, previewWindow.resolve(windowSizeClass), nativeMiuix = false,
                                ).columns,
                            )
                            SettingsDetail.Cards -> homeFeedCardStyle.label
                            else -> null
                        }
                    }
                }
            }
        }
        if (page == SettingsDetail.Layout) {
            item(key = "home_list", contentType = "settings_preference_group") {
                AppPreferenceGroup {
                    if (!pinPreview) {
                        HomeCardSettingsPreview(homeConfiguration, showOnlineCount, previewWindow, previewWallpaper) { previewWindow = it }
                        AppPreferenceDivider()
                    }
                    if (homeConfiguration.displayMode == DisplayMode.SingleColumn.value) {
                        AppText(
                            text = stringResource(R.string.home_sample_story_hint),
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppContentColors.secondaryText(),
                        )
                        AppPreferenceDivider()
                    }
                    SettingsItemAnchor("appearance.single_column_card_style") {
                        val singleColumnCardStyle = homeConfiguration.singleColumnCardStyle
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.SINGLE_COLUMN_CARD_STYLE),
                            title = context.getString(R.string.home_settings_single_column_style_title),
                            subtitle = if (homeConfiguration.displayMode == DisplayMode.SingleColumn.value) {
                                context.getString(R.string.home_sample_horizontal_hint)
                            } else context.getString(when (singleColumnCardStyle) {
                                SingleColumnCardStyle.HORIZONTAL -> R.string.home_settings_single_column_style_horizontal_desc
                                SingleColumnCardStyle.LARGE_COVER -> R.string.home_settings_single_column_style_large_cover_desc
                            }),
                            options = SingleColumnCardStyle.entries.map { style ->
                                AppSegmentOption(style, context.getString(when (style) {
                                    SingleColumnCardStyle.HORIZONTAL -> R.string.home_settings_single_column_style_horizontal
                                    SingleColumnCardStyle.LARGE_COVER -> R.string.home_settings_single_column_style_large_cover
                                }))
                            },
                            selectedValue = singleColumnCardStyle,
                            optionLeading = { value ->
                                SettingsOptionPreviewThumb(SettingsOptionPreview.Feed(
                                    columns = 1,
                                    horizontalCards = value == SingleColumnCardStyle.HORIZONTAL,
                                ))
                            },
                            onSelectionChange = { style ->
                                scope.launch { SettingsManager.setSingleColumnCardStyle(context, style) }
                            },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor(com.android.purebilibili.feature.settings.GRID_CUSTOMIZATION_SETTING_ID) {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.GRID_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle(com.android.purebilibili.feature.settings.GRID_CUSTOMIZATION_SETTING_ID, context),
                            subtitle = context.getString(R.string.home_settings_grid_customization_summary),
                            checked = homeConfiguration.gridColumnCustomizationEnabled,
                            onCheckedChange = { scope.launch { SettingsManager.setGridColumnCustomizationEnabled(context, it) } },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.pinch_to_change_grid_columns_enabled") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.PINCH_GRID_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle("appearance.pinch_to_change_grid_columns_enabled", context),
                            subtitle = context.getString(R.string.home_settings_pinch_columns_summary),
                            checked = pinchToChangeGridColumnsEnabled,
                            enabled = homeConfiguration.gridColumnCustomizationEnabled,
                            onCheckedChange = { scope.launch { SettingsManager.setPinchToChangeGridColumnsEnabled(context, it) } },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor(com.android.purebilibili.feature.settings.GRID_SHARE_SETTING_ID) {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.GRID_SHARE_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle(com.android.purebilibili.feature.settings.GRID_SHARE_SETTING_ID, context),
                            subtitle = context.getString(R.string.home_settings_grid_share_summary),
                            checked = homeConfiguration.gridColumnsSharedAcrossPages,
                            enabled = homeConfiguration.gridColumnCustomizationEnabled,
                            onCheckedChange = { scope.launch { SettingsManager.setGridColumnsSharedAcrossPages(context, it) } },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor(com.android.purebilibili.feature.settings.GRID_COMPACT_SETTING_ID) {
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.COMPACT_GRID_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle(com.android.purebilibili.feature.settings.GRID_COMPACT_SETTING_ID, context),
                            subtitle = context.getString(R.string.home_settings_grid_default_summary),
                            enabled = homeConfiguration.gridColumnCustomizationEnabled,
                            options = (0..4).map { count ->
                                AppSegmentOption(
                                    value = count,
                                    label = if (count == 0) context.getString(R.string.home_settings_grid_columns_auto)
                                    else context.getString(R.string.home_settings_grid_columns_count, count),
                                )
                            },
                            selectedValue = homeConfiguration.gridColumnCountCompact,
                            optionLeading = { value -> SettingsOptionPreviewThumb(SettingsOptionPreview.Feed(columns = value)) },
                            onSelectionChange = { count ->
                                scope.launch { SettingsManager.setGridColumnCountCompact(context, count) }
                                previewWindow = PreviewWindow.Compact.forEditing(windowSizeClass)
                            },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor(com.android.purebilibili.feature.settings.GRID_WIDE_PORTRAIT_SETTING_ID) {
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.WIDE_PORTRAIT_GRID_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle(com.android.purebilibili.feature.settings.GRID_WIDE_PORTRAIT_SETTING_ID, context),
                            subtitle = context.getString(R.string.home_settings_grid_wide_portrait_summary),
                            enabled = homeConfiguration.gridColumnCustomizationEnabled,
                            options = (0..7).map { count ->
                                AppSegmentOption(
                                    value = count,
                                    label = if (count == 0) context.getString(R.string.home_settings_grid_columns_auto)
                                    else context.getString(R.string.home_settings_grid_columns_count, count),
                                )
                            },
                            selectedValue = homeConfiguration.gridColumnCountWidePortrait,
                            optionLeading = { value -> SettingsOptionPreviewThumb(SettingsOptionPreview.Feed(columns = value)) },
                            onSelectionChange = { count ->
                                scope.launch { SettingsManager.setGridColumnCountWidePortrait(context, count) }
                                previewWindow = PreviewWindow.Portrait.forEditing(windowSizeClass)
                            },
                        )
                    }
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.grid_column_count") {
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.WIDE_GRID_COLUMNS),
                            title = com.android.purebilibili.feature.settings.settingItemTitle("appearance.grid_column_count", context),
                            subtitle = context.getString(R.string.home_settings_grid_wide_landscape_summary),
                            enabled = homeConfiguration.gridColumnCustomizationEnabled,
                            options = (0..7).map { count ->
                                AppSegmentOption(
                                    value = count,
                                    label = if (count == 0) context.getString(R.string.home_settings_grid_columns_auto)
                                    else context.getString(R.string.home_settings_grid_columns_count, count),
                                )
                            },
                            selectedValue = homeConfiguration.gridColumnCount,
                            optionLeading = { value -> SettingsOptionPreviewThumb(SettingsOptionPreview.Feed(columns = value)) },
                            onSelectionChange = { count ->
                                scope.launch { SettingsManager.setGridColumnCount(context, count) }
                                previewWindow = PreviewWindow.Landscape.forEditing(windowSizeClass)
                            },
                        )
                    }
                    if (isTablet && homeConfiguration.displayMode == 0) {
                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.home_feed_card_width_preset") {
                            SettingsSingleChoicePreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_CARD_WIDTH),
                                title = context.getString(R.string.home_settings_card_width_title),
                                subtitle = if (homeConfiguration.gridColumnCustomizationEnabled && homeConfiguration.effectiveGridColumnCountForWindow(windowSizeClass) > 0) {
                                    context.getString(R.string.home_settings_card_width_current, homeConfiguration.effectiveGridColumnCountForWindow(windowSizeClass))
                                } else {
                                    context.getString(R.string.home_settings_card_width_auto)
                                },
                                options = resolveHomeFeedCardWidthPresetSegmentOptions().map { option ->
                                    option.copy(label = context.getString(when (option.value) {
                                        HomeFeedCardWidthPreset.AUTO -> R.string.home_settings_card_width_auto_option
                                        HomeFeedCardWidthPreset.COMPACT -> R.string.home_settings_card_width_compact
                                        HomeFeedCardWidthPreset.BALANCED -> R.string.home_settings_card_width_balanced
                                        HomeFeedCardWidthPreset.WIDE -> R.string.home_settings_card_width_wide
                                        HomeFeedCardWidthPreset.ULTRA_WIDE -> R.string.home_settings_card_width_ultra_wide
                                    }))
                                },
                                selectedValue = homeConfiguration.homeFeedCardWidthPreset,
                                onSelectionChange = viewModel::setHomeFeedCardWidthPreset,
                            )
                        }
                    }
                }
            }
        }
        if (page == SettingsDetail.Cards) {
            item(key = HOME_LIST_CARD_ITEMS, contentType = "settings_preference_group") {
                AppPreferenceGroup {
                    if (!pinPreview) {
                        HomeCardSettingsPreview(homeConfiguration, showOnlineCount, previewWindow, previewWallpaper) { previewWindow = it }
                        AppPreferenceDivider()
                    }
                    SettingsItemAnchor("appearance.full_video_card_content_visible") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.FULL_VIDEO_CARD_CONTENT),
                            title = context.getString(R.string.home_settings_full_card_title),
                            subtitle = context.getString(
                                if (fullVideoCardContentVisible) R.string.home_settings_full_card_on
                                else R.string.home_settings_full_card_off,
                            ),
                            checked = fullVideoCardContentVisible,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setFullVideoCardContentVisible(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_feed_card_style") {
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.CARD_COVER_RATIO),
                            title = context.getString(R.string.home_settings_card_ratio_title),
                            subtitle = context.getString(when (homeFeedCardStyle) {
                                HomeFeedCardStyle.CURRENT -> R.string.home_settings_card_ratio_current
                                HomeFeedCardStyle.OFFICIAL -> R.string.home_settings_card_ratio_official
                                HomeFeedCardStyle.BILIPAI -> R.string.home_settings_card_ratio_bilipai
                            }) + context.getString(R.string.home_settings_card_ratio_global_scope),
                            options = HomeFeedCardStyle.displayOrder.map {
                                AppSegmentOption(it, context.getString(when (it) {
                                    HomeFeedCardStyle.CURRENT -> R.string.appearance_home_card_ratio_current_label
                                    HomeFeedCardStyle.OFFICIAL -> R.string.appearance_home_card_ratio_official_label
                                    HomeFeedCardStyle.BILIPAI -> R.string.appearance_home_card_ratio_bilipai_label
                                }))
                            },
                            selectedValue = homeFeedCardStyle,
                            onSelectionChange = {
                                scope.launch {
                                    SettingsManager.setHomeFeedCardStyle(context, it)
                                }
                            }
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.compact_video_stats_on_cover") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_CARD_STATS_COMPACT),
                            title = settingItemTitle("appearance.compact_video_stats_on_cover"),
                            subtitle = if (compactVideoStatsOnCover) {
                                context.getString(R.string.appearance_home_compact_stats_on)
                            } else {
                                context.getString(R.string.appearance_home_compact_stats_off)
                            },
                            checked = compactVideoStatsOnCover,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setCompactVideoStatsOnCover(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_duration_style") {
                        SettingsSingleChoicePreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.VIDEO_DURATION_BADGES),
                            title = settingItemTitle("appearance.home_duration_style"),
                            subtitle = context.getString(R.string.appearance_home_duration_subtitle),
                            options = HomeDurationStyle.entries.map {
                                AppSegmentOption(it, context.getString(when (it) {
                                    HomeDurationStyle.OUTSIDE_COVER -> R.string.appearance_home_duration_outside
                                    HomeDurationStyle.OVERLAY_TEXT_ONLY -> R.string.appearance_home_duration_overlay
                                    HomeDurationStyle.HIDDEN -> R.string.appearance_home_duration_hidden
                                }))
                            },
                            selectedValue = homeDurationStyle,
                            onSelectionChange = {
                                scope.launch {
                                    SettingsManager.setHomeDurationStyle(context, it)
                                }
                            }
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_publish_time_visible") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.TIME_STATUS),
                            title = settingItemTitle("appearance.home_publish_time_visible"),
                            subtitle = if (homePublishTimeVisible) {
                                context.getString(R.string.appearance_home_publish_on)
                            } else {
                                context.getString(R.string.appearance_home_publish_off)
                            },
                            checked = homePublishTimeVisible,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setHomePublishTimeVisible(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_up_avatars_visible") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_UP_AVATAR),
                            title = settingItemTitle("appearance.home_up_avatars_visible"),
                            subtitle = if (homeUpAvatarsVisible) {
                                context.getString(R.string.appearance_home_avatars_on)
                            } else {
                                context.getString(R.string.appearance_home_avatars_off)
                            },
                            checked = homeUpAvatarsVisible,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setHomeUpAvatarsVisible(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_up_badges_visible") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_UP_BADGES),
                            title = settingItemTitle("appearance.home_up_badges_visible"),
                            subtitle = if (homeUpBadgesVisible) {
                                context.getString(R.string.appearance_home_badges_on)
                            } else {
                                context.getString(R.string.appearance_home_badges_off)
                            },
                            checked = homeUpBadgesVisible,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setHomeUpBadgesVisible(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }

                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.show_online_count") {
                        AppSwitchPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_ONLINE_COUNT),
                            title = settingItemTitle("appearance.show_online_count"),
                            subtitle = if (showOnlineCount) {
                                context.getString(R.string.appearance_home_online_on)
                            } else {
                                context.getString(R.string.appearance_home_online_off)
                            },
                            checked = showOnlineCount,
                            onCheckedChange = {
                                scope.launch {
                                    SettingsManager.setShowCardOnlineCount(context, it)
                                }
                            },
                            iconTint = AppContentColors.secondaryText()
                        )
                    }
                }
            }
        }
        if (page == SettingsDetail.Refresh) {
            item(key = HOME_LIST_REFRESH_ITEMS, contentType = "settings_preference_group") {
                AppPreferenceGroup {
                    com.android.purebilibili.feature.settings.RecommendRetentionPreference()
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    com.android.purebilibili.feature.settings.HomeBackgroundAutoRefreshPreference()
                    AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                    SettingsItemAnchor("appearance.home_refresh_count") {
                        AppSliderDialogPreference(
                            icon = rememberSettingsSemanticIcon(SettingsIconRole.REFRESH_COUNT),
                            title = settingItemTitle("appearance.home_refresh_count"),
                            subtitle = stringResource(
                                R.string.home_settings_refresh_count_summary,
                                homeConfiguration.homeRefreshCount,
                            ),
                            value = homeConfiguration.homeRefreshCount.toFloat(),
                            onValueChange = { value ->
                                scope.launch {
                                    SettingsManager.setHomeRefreshCount(context, value.roundToInt())
                                }
                            },
                            valueRange = MIN_HOME_REFRESH_COUNT.toFloat()..MAX_HOME_REFRESH_COUNT.toFloat(),
                            steps = (MAX_HOME_REFRESH_COUNT - MIN_HOME_REFRESH_COUNT - 1).coerceAtLeast(0),
                            valueFormatter = { value ->
                                context.getString(
                                    R.string.home_settings_refresh_count_value,
                                    value.roundToInt(),
                                )
                            },
                        )
                    }
                }
            }
        }
        if (page == SettingsDetail.Modules) {
            //  内容与推荐流
            item(key = "home_recommendation_title") {
                Box(modifier = Modifier.entrance()) {
                    AppPreferenceSectionTitle(context.getString(R.string.appearance_content_feed_section))
                }
            }
            item(key = "home_recommendation") {
                Box(modifier = Modifier.entrance()) {
                    AppPreferenceGroup {
                        if (!pinPreview) {
                            HomeCardSettingsPreview(previewHomeConfiguration, showOnlineCount, previewWindow, previewWallpaper) { previewWindow = it }
                            AppPreferenceDivider()
                        }
                        SettingsItemAnchor("appearance.home_hero_carousel_enabled") {
                            AppSwitchPreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_HERO_CAROUSEL),
                                title = settingItemTitle("appearance.home_hero_carousel_enabled"),
                                subtitle = if (homeHeroCarouselEnabled) {
                                    context.getString(R.string.appearance_feed_carousel_on)
                                } else {
                                    context.getString(R.string.appearance_feed_carousel_off)
                                },
                                checked = homeHeroCarouselEnabled,
                                onCheckedChange = {
                                    scope.launch {
                                        SettingsManager.setHomeHeroCarouselEnabled(context, it)
                                    }
                                },
                                iconTint = AppContentColors.secondaryText()
                            )
                        }

                        AnimatedVisibility(visible = homeHeroCarouselEnabled) {
                            Column {
                                AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                                SettingsItemAnchor("appearance.home_hero_carousel_autoplay_enabled") {
                                    AppSwitchPreference(
                                        icon = rememberSettingsSemanticIcon(SettingsIconRole.HOME_HERO_AUTOPLAY),
                                        title = settingItemTitle("appearance.home_hero_carousel_autoplay_enabled"),
                                        subtitle = if (homeHeroCarouselAutoplayEnabled) {
                                            context.getString(R.string.appearance_feed_autoplay_on)
                                        } else {
                                            context.getString(R.string.appearance_feed_autoplay_off)
                                        },
                                        checked = homeHeroCarouselAutoplayEnabled,
                                        onCheckedChange = {
                                            scope.launch {
                                                SettingsManager.setHomeHeroCarouselAutoplayEnabled(context, it)
                                            }
                                        },
                                        iconTint = AppContentColors.secondaryText()
                                    )
                                }
                            }
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.show_pgc_timeline") {
                            AppSwitchPreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.PGC_TIMELINE),
                                title = settingItemTitle("appearance.show_pgc_timeline"),
                                subtitle = context.getString(R.string.appearance_pgc_timeline),
                                checked = showPgcTimeline,
                                onCheckedChange = { value ->
                                    scope.launch {
                                        SettingsManager.setShowPgcTimeline(context, value)
                                    }
                                },
                                iconTint = AppContentColors.secondaryText()
                            )
                        }
                    }
                }
            }
        }
        if (page == SettingsDetail.Browse) {
            //  浏览交互与手势
            item(key = "home_browsing_title") {
                Box(modifier = Modifier.entrance()) {
                    AppPreferenceSectionTitle(context.getString(R.string.appearance_browse_gestures_section))
                }
            }
            item(key = "home_browsing") {
                Box(modifier = Modifier.entrance()) {
                    AppPreferenceGroup {
                        SettingsItemAnchor("appearance.common_list_header_collapse_mode") {
                            SettingsSingleChoicePreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.HEADER_COLLAPSE),
                                title = settingItemTitle("appearance.common_list_header_collapse_mode"),
                                subtitle = when (commonListHeaderCollapseMode) {
                                    CommonListHeaderCollapseMode.ALWAYS_VISIBLE ->
                                        context.getString(R.string.appearance_common_header_always)
                                    CommonListHeaderCollapseMode.SHOW_ON_REVERSE_SCROLL ->
                                        context.getString(R.string.appearance_common_header_reverse)
                                    CommonListHeaderCollapseMode.SHOW_AT_TOP_ONLY ->
                                        context.getString(R.string.appearance_common_header_top)
                                },
                                options = commonListHeaderCollapseOptions,
                                selectedValue = commonListHeaderCollapseMode,
                                onSelectionChange = { mode ->
                                    scope.launch {
                                        SettingsManager.setCommonListHeaderCollapseMode(context, mode)
                                    }
                                }
                            )
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.back_to_top_button_enabled") {
                            AppSwitchPreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.BACK_TO_TOP),
                                title = settingItemTitle("appearance.back_to_top_button_enabled"),
                                subtitle = if (hasCustomBackToTopOffset) {
                                    context.getString(R.string.appearance_back_to_top_saved)
                                } else {
                                    context.getString(R.string.appearance_back_to_top_enabled)
                                },
                                checked = backToTopButtonEnabled,
                                onCheckedChange = {
                                    scope.launch {
                                        BackToTopSettingsStore.setEnabled(context, it)
                                    }
                                },
                                iconTint = AppContentColors.secondaryText(),
                            )
                        }
                        if (backToTopButtonEnabled && hasCustomBackToTopOffset) {
                            AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                            AppPreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.BACK_TO_TOP),
                                title = context.getString(R.string.appearance_back_to_top_reset_title),
                                subtitle = context.getString(R.string.appearance_back_to_top_reset_subtitle),
                                onClick = {
                                    scope.launch {
                                        BackToTopSettingsStore.resetCustomOffset(context)
                                        AppStatusPillBus.showOrToast(context, context.getString(R.string.appearance_back_to_top_reset_toast))
                                    }
                                },
                                iconTint = AppContentColors.secondaryText(),
                            )
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.video_card_long_press_action_enabled") {
                            AppSwitchPreference(
                                icon = rememberSettingsSemanticIcon(SettingsIconRole.FULLSCREEN_GESTURE),
                                title = settingItemTitle("appearance.video_card_long_press_action_enabled"),
                                subtitle = if (videoCardLongPressActionEnabled) {
                                    context.getString(R.string.appearance_card_long_press_on)
                                } else {
                                    context.getString(R.string.appearance_card_long_press_off)
                                },
                                checked = videoCardLongPressActionEnabled,
                                onCheckedChange = {
                                    scope.launch {
                                        SettingsManager.setVideoCardLongPressActionEnabled(context, it)
                                    }
                                },
                                iconTint = AppContentColors.secondaryText()
                            )
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.video_card_open_up_space") {
                            AppSwitchPreference(
                                icon = rememberSettingsVector(R.drawable.ph_user_24, R.drawable.ms_person_24),
                                title = settingItemTitle("appearance.video_card_open_up_space", context),
                                subtitle = context.getString(R.string.appearance_card_open_up_space_summary),
                                checked = homeConfiguration.videoCardOpenUpSpace,
                                onCheckedChange = { enabled ->
                                    scope.launch { SettingsManager.setVideoCardOpenUpSpace(context, enabled) }
                                },
                            )
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.show_profile_edit_button") {
                            AppSwitchPreference(
                                icon = rememberSettingsVector(R.drawable.ph_note_pencil_24, R.drawable.ms_edit_note_24),
                                title = settingItemTitle("appearance.show_profile_edit_button"),
                                subtitle = if (showProfileEditButton) {
                                    context.getString(R.string.appearance_profile_edit_on)
                                } else {
                                    context.getString(R.string.appearance_profile_edit_off)
                                },
                                checked = showProfileEditButton,
                                onCheckedChange = {
                                    scope.launch {
                                        SettingsManager.setShowProfileEditButton(context, it)
                                    }
                                },
                                iconTint = AppContentColors.secondaryText()
                            )
                        }

                        AppPreferenceDivider(modifier = Modifier.padding(start = 16.dp))
                        SettingsItemAnchor("appearance.sleep_reminder") {
                            val effectiveMinutes = if (sleepReminderConfig.bedtimeMinutesOfDay >= 0) {
                                sleepReminderConfig.bedtimeMinutesOfDay
                            } else {
                                22 * 60 + 30
                            }
                            val formattedTime = com.android.purebilibili.feature.home.formatSleepReminderTime(effectiveMinutes)
                            val todayNightKey = remember(sleepReminderConfig.dismissedNightKey) {
                                com.android.purebilibili.feature.home.resolveSleepReminderNightKey(java.time.LocalDateTime.now())
                            }
                            val isDismissedTonight = sleepReminderConfig.enabled &&
                                sleepReminderConfig.dismissedNightKey == todayNightKey
                            val subtitleText = if (!sleepReminderConfig.enabled) {
                                context.getString(R.string.w8h_sleep_reminder_settings_off)
                            } else {
                                val base = context.getString(R.string.w8h_sleep_reminder_settings_on_fmt, formattedTime)
                                if (isDismissedTonight) {
                                    base + context.getString(R.string.w8h_sleep_reminder_settings_dismissed_suffix)
                                } else {
                                    base
                                }
                            }
                            AppPreference(
                                icon = rememberSettingsVector(R.drawable.ph_moon_stars_24, R.drawable.ms_dark_mode_24),
                                title = settingItemTitle("appearance.sleep_reminder"),
                                subtitle = subtitleText,
                                value = if (sleepReminderConfig.enabled) {
                                    formattedTime
                                } else {
                                    context.getString(R.string.w15_off)
                                },
                                showChevron = true,
                                onClick = { showSleepReminderDialog = true },
                                iconTint = AppContentColors.secondaryText(),
                            )
                        }
                    }
                }
            }
        }
        if (page == SettingsDetail.Dynamic) {
            item(key = "home_options") {
                Column {
                    AppPreferenceSectionTitle(context.getString(R.string.appearance_recommend_dynamic_section))
                    HomeFeedSettingsSection()
                }
            }
        }

    }
    }
    }

    if (showSleepReminderDialog) {
        val isDarkTheme = com.android.purebilibili.core.ui.isAppInDarkTheme()
        com.android.purebilibili.feature.home.HomeSleepReminderDialog(
            config = sleepReminderConfig,
            onDismissRequest = { showSleepReminderDialog = false },
            onSave = { enabled, bedtimeMinutes ->
                scope.launch {
                    SettingsManager.setSleepReminderEnabled(context, enabled)
                    SettingsManager.setSleepReminderBedtimeMinutes(context, bedtimeMinutes)
                    if (enabled) {
                        SettingsManager.dismissSleepReminderForNight(context, "")
                    }
                    showSleepReminderDialog = false
                }
            },
            onDismissTonight = {},
            showDismissTonightButton = false,
            onPreviewBanner = {
                showSleepReminderDialog = false
                showSleepReminderPreview = true
            },
            onSwitchToDarkMode = if (!isDarkTheme) {
                {
                    scope.launch {
                        SettingsManager.setThemeMode(context, AppThemeMode.DARK)
                        AppStatusPillBus.showOrToast(
                            context,
                            context.getString(R.string.w8h_sleep_reminder_switched_dark_toast),
                        )
                    }
                }
            } else null,
        )
    }

    if (showSleepReminderPreview) {
        com.android.purebilibili.feature.home.HomeSleepReminderBannerPreviewDialog(
            config = sleepReminderConfig,
            onDismissRequest = { showSleepReminderPreview = false },
        )
    }

}

internal enum class ThemeRoleColorTarget(val labelRes: Int) {
    LIGHT_BACKGROUND(R.string.appearance_theme_light_background),
    LIGHT_PRIMARY_TEXT(R.string.appearance_theme_light_primary_text),
    LIGHT_SECONDARY_TEXT(R.string.appearance_theme_light_secondary_text),
    LIGHT_CONTROL(R.string.appearance_theme_light_control),
    DARK_BACKGROUND(R.string.appearance_theme_dark_background),
    DARK_PRIMARY_TEXT(R.string.appearance_theme_dark_primary_text),
    DARK_SECONDARY_TEXT(R.string.appearance_theme_dark_secondary_text),
    DARK_CONTROL(R.string.appearance_theme_dark_control);

    fun read(overrides: ThemeRoleOverrides): String = when (this) {
        LIGHT_BACKGROUND -> overrides.light.backgroundHex
        LIGHT_PRIMARY_TEXT -> overrides.light.primaryTextHex
        LIGHT_SECONDARY_TEXT -> overrides.light.secondaryTextHex
        LIGHT_CONTROL -> overrides.light.controlAccentHex
        DARK_BACKGROUND -> overrides.dark.backgroundHex
        DARK_PRIMARY_TEXT -> overrides.dark.primaryTextHex
        DARK_SECONDARY_TEXT -> overrides.dark.secondaryTextHex
        DARK_CONTROL -> overrides.dark.controlAccentHex
    }

    fun write(overrides: ThemeRoleOverrides, hex: String): ThemeRoleOverrides {
        return when (this) {
            LIGHT_BACKGROUND -> overrides.copy(light = overrides.light.copy(backgroundHex = hex))
            LIGHT_PRIMARY_TEXT -> overrides.copy(light = overrides.light.copy(primaryTextHex = hex))
            LIGHT_SECONDARY_TEXT -> overrides.copy(light = overrides.light.copy(secondaryTextHex = hex))
            LIGHT_CONTROL -> overrides.copy(light = overrides.light.copy(controlAccentHex = hex))
            DARK_BACKGROUND -> overrides.copy(dark = overrides.dark.copy(backgroundHex = hex))
            DARK_PRIMARY_TEXT -> overrides.copy(dark = overrides.dark.copy(primaryTextHex = hex))
            DARK_SECONDARY_TEXT -> overrides.copy(dark = overrides.dark.copy(secondaryTextHex = hex))
            DARK_CONTROL -> overrides.copy(dark = overrides.dark.copy(controlAccentHex = hex))
        }
    }
}

internal fun resolveThemeRoleColorIconRole(
    target: ThemeRoleColorTarget,
): SettingsIconRole = when (target) {
    ThemeRoleColorTarget.LIGHT_BACKGROUND -> SettingsIconRole.THEME_LIGHT_BACKGROUND
    ThemeRoleColorTarget.LIGHT_PRIMARY_TEXT -> SettingsIconRole.THEME_LIGHT_PRIMARY_TEXT
    ThemeRoleColorTarget.LIGHT_SECONDARY_TEXT -> SettingsIconRole.THEME_LIGHT_SECONDARY_TEXT
    ThemeRoleColorTarget.LIGHT_CONTROL -> SettingsIconRole.THEME_LIGHT_CONTROL
    ThemeRoleColorTarget.DARK_BACKGROUND -> SettingsIconRole.THEME_DARK_BACKGROUND
    ThemeRoleColorTarget.DARK_PRIMARY_TEXT -> SettingsIconRole.THEME_DARK_PRIMARY_TEXT
    ThemeRoleColorTarget.DARK_SECONDARY_TEXT -> SettingsIconRole.THEME_DARK_SECONDARY_TEXT
    ThemeRoleColorTarget.DARK_CONTROL -> SettingsIconRole.THEME_DARK_CONTROL
}

@Composable
private fun ThemePaletteContrastSummary(
    seed: Color,
    style: com.materialkolor.PaletteStyle,
    spec: com.materialkolor.dynamiccolor.ColorSpec.SpecVersion,
    contrast: com.materialkolor.Contrast,
    seedStyle: SeedPaletteStyle,
    configuration: ThemePreviewConfiguration,
    modifier: Modifier = Modifier,
) {
    val lightMode = stringResource(R.string.appearance_theme_light_mode)
    val darkMode = stringResource(R.string.appearance_theme_dark_mode)
    val clearSummary = stringResource(R.string.appearance_theme_contrast_clear)
    val issueSummary = stringResource(R.string.appearance_theme_contrast_issues_summary)
    val summaries = remember(seed, style, spec, contrast, seedStyle, configuration, lightMode, darkMode, clearSummary, issueSummary) {
        listOf(false, true).map { dark ->
            val checks = assessThemeContrast(resolveThemePreviewPalette(
                seed, dark, style, spec, contrast, seedStyle, configuration,
            ).material)
            val issues = checks.filterNot { it.passes }
            val mode = if (dark) darkMode else lightMode
            if (issues.isEmpty()) "$mode: $clearSummary"
            else "$mode: $issueSummary"
        }
    }
    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AppText(stringResource(R.string.appearance_theme_contrast_readability), style = MaterialTheme.typography.titleSmall)
        summaries.forEach { AppText(it, style = MaterialTheme.typography.bodySmall,
            color = AppContentColors.secondaryText()) }
        AppText(stringResource(R.string.appearance_theme_contrast_summary),
            style = MaterialTheme.typography.bodySmall, color = AppContentColors.secondaryText())
    }
}

@Composable
private fun ThemeRoleOverrideEditor(
    overrides: ThemeRoleOverrides,
    onColorClick: (ThemeRoleColorTarget) -> Unit,
    configuration: ThemePreviewConfiguration,
    seed: Color,
    paletteStyle: com.materialkolor.PaletteStyle,
    colorSpec: com.materialkolor.dynamiccolor.ColorSpec.SpecVersion,
    colorContrast: com.materialkolor.Contrast,
    onRepair: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lightScheme = remember(seed, paletteStyle, colorSpec, colorContrast, configuration) {
        resolveThemePreviewPalette(seed, false, paletteStyle, colorSpec, colorContrast,
            SeedPaletteStyle.Standard, configuration).material
    }
    val darkScheme = remember(seed, paletteStyle, colorSpec, colorContrast, configuration) {
        resolveThemePreviewPalette(seed, true, paletteStyle, colorSpec, colorContrast,
            SeedPaletteStyle.Standard, configuration).material
    }
    Column(modifier = modifier.padding(top = 8.dp)) {
        ThemeRoleModeEditor(
            title = stringResource(R.string.appearance_theme_light_mode),
            roles = overrides.light,
            targets = ThemeRoleColorTarget.entries.take(4),
            onColorClick = onColorClick,
            finalScheme = lightScheme,
            onRepair = { onRepair(false) },
            repairAvailable = repairThemeRoleTextContrast(overrides.light, false) != overrides.light
        )
        AppPreferenceDivider()
        ThemeRoleModeEditor(
            title = stringResource(R.string.appearance_theme_dark_mode),
            roles = overrides.dark,
            targets = ThemeRoleColorTarget.entries.takeLast(4),
            onColorClick = onColorClick,
            finalScheme = darkScheme,
            onRepair = { onRepair(true) },
            repairAvailable = repairThemeRoleTextContrast(overrides.dark, true) != overrides.dark
        )
    }
}

@Composable
internal fun ThemeRoleModeEditor(
    title: String,
    roles: ThemeModeRoleOverrides,
    targets: List<ThemeRoleColorTarget>,
    onColorClick: (ThemeRoleColorTarget) -> Unit,
    finalScheme: ColorScheme? = null,
    onRepair: (() -> Unit)? = null,
    repairAvailable: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val finalChecks = remember(finalScheme) { finalScheme?.let(::assessThemeContrast).orEmpty() }
    val finalIssues = finalChecks.filterNot { it.passes }
    val warning = remember(roles) { hasThemeRoleContrastWarning(roles) }
    val primaryContrast = remember(roles) {
        themeRoleContrastRatio(roles.primaryTextHex, roles.backgroundHex)
    }
    val secondaryContrast = remember(roles) {
        themeRoleContrastRatio(roles.secondaryTextHex, roles.backgroundHex)
    }
    val colors = listOf(
        roles.backgroundHex,
        roles.primaryTextHex,
        roles.secondaryTextHex,
        roles.controlAccentHex
    )
    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        AppText(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            colors.forEach { hex ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(AppShapes.container(ContainerLevel.Field))
                        .background(parseMd3CustomColorHex(hex))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            AppShapes.container(ContainerLevel.Field)
                        )
                )
            }
        }
        targets.forEachIndexed { index, target ->
            AppPreference(
                icon = rememberSettingsSemanticIcon(resolveThemeRoleColorIconRole(target)),
                title = stringResource(target.labelRes),
                subtitle = colors[index],
                value = colors[index],
                onClick = { onColorClick(target) },
                iconTint = AppContentColors.secondaryText()
            )
        }
        AppText(
            text = stringResource(R.string.appearance_theme_contrast_ratio,
                primaryContrast,
                secondaryContrast
            ),
            color = AppContentColors.secondaryText(),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (finalScheme != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .background(finalScheme.surface, AppShapes.container(ContainerLevel.Field))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppText(stringResource(R.string.appearance_theme_preview_primary), color = finalScheme.onSurface)
                AppText(stringResource(R.string.appearance_theme_preview_secondary), color = finalScheme.onSurfaceVariant)
                AppText(stringResource(R.string.appearance_theme_preview_selected), color = finalScheme.onSecondaryContainer,
                    modifier = Modifier.background(finalScheme.secondaryContainer,
                        AppShapes.container(ContainerLevel.Field)).padding(8.dp))
            }
            AppText(
                if (finalIssues.isEmpty()) stringResource(R.string.appearance_theme_contrast_clear)
                else stringResource(
                    R.string.appearance_theme_contrast_issues,
                    finalIssues.size,
                    finalIssues.take(3).joinToString("; ") {
                        context.getString(R.string.appearance_theme_contrast_issue_item, it.label, it.ratio, it.required)
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (finalIssues.isEmpty()) AppContentColors.secondaryText() else AppContentColors.error(),
                modifier = Modifier.padding(top = 8.dp),
            )
            AppText(stringResource(R.string.appearance_theme_contrast_explain),
                style = MaterialTheme.typography.bodySmall, color = AppContentColors.secondaryText())
        }
        onRepair?.let { repair ->
            AppTextButton(onClick = repair, enabled = repairAvailable) { AppText(stringResource(R.string.appearance_theme_contrast_repair)) }
            AppText(stringResource(R.string.appearance_theme_contrast_repair_summary),
                style = MaterialTheme.typography.bodySmall, color = AppContentColors.secondaryText())
        }
        if (warning) {
            AppText(
                text = stringResource(R.string.appearance_theme_contrast_warning),
                color = AppContentColors.error(),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

internal data class Md3ColorPickerSliderLayout(
    val trackHeight: Dp,
    val frameHeight: Dp,
    val thumbRadius: Dp,
    val horizontalPadding: Dp
)

internal fun resolveMd3ColorPickerSliderLayout(): Md3ColorPickerSliderLayout =
    Md3ColorPickerSliderLayout(
        trackHeight = 28.dp,
        frameHeight = 36.dp,
        thumbRadius = 14.dp,
        horizontalPadding = 14.dp
    )

private const val MD3_COLOR_PICKER_HAPTIC_MIN_INTERVAL_MS = 72L

internal fun shouldEmitMd3ColorPickerSelectionHaptic(
    lastFeedbackAtMs: Long,
    nowMs: Long,
    minIntervalMs: Long = MD3_COLOR_PICKER_HAPTIC_MIN_INTERVAL_MS
): Boolean {
    return lastFeedbackAtMs <= 0L || nowMs - lastFeedbackAtMs >= minIntervalMs
}


internal fun restartApp(context: android.content.Context) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    launchIntent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
    (context as? android.app.Activity)?.finishAffinity()
    context.startActivity(launchIntent)
}

/**
 *  动态取色预览组件
 * 显示从壁纸提取的 Material You 颜色
 */


@Composable
fun DynamicColorPreview(title: String? = null) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        AppText(
            text = title ?: stringResource(R.string.appearance_dynamic_color_preview),
            style = MaterialTheme.typography.labelMedium,
            color = AppContentColors.secondaryText(),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Primary
            ColorPreviewItem(
                color = colorScheme.primary,
                label = stringResource(R.string.appearance_dynamic_color_primary),
                modifier = Modifier.weight(1f)
            )
            // Secondary
            ColorPreviewItem(
                color = colorScheme.secondary,
                label = stringResource(R.string.appearance_dynamic_color_secondary),
                modifier = Modifier.weight(1f)
            )
            // Tertiary
            ColorPreviewItem(
                color = colorScheme.tertiary,
                label = stringResource(R.string.appearance_dynamic_color_tertiary),
                modifier = Modifier.weight(1f)
            )
            // Primary Container
            ColorPreviewItem(
                color = colorScheme.primaryContainer,
                label = stringResource(R.string.appearance_dynamic_color_container),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ColorPreviewItem(
    color: Color,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(AppShapes.container(ContainerLevel.Field))
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        AppText(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppContentColors.secondaryText()
        )
    }
}

@Composable
private fun <T> ThemePresetChoiceSetting(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    selectedValue: T,
    options: List<AppSegmentOption<T>>,
    onSelectionChange: (T) -> Unit,
    iconTint: Color,
    subtitle: String? = null,
    optionLeading: (@Composable (T) -> Unit)? = null,
) {
    SettingsSingleChoicePreference(
        title = title,
        subtitle = subtitle,
        options = options,
        selectedValue = selectedValue,
        icon = icon,
        iconTint = iconTint,
        optionLeading = optionLeading,
        onSelectionChange = onSelectionChange,
    )
}

private const val DEFAULT_APP_DPI_OVERRIDE_PERCENT = 100

private fun resolveAppFontSizeSegmentOptions(): List<AppSegmentOption<AppFontSizePreset>> {
    return AppFontSizePreset.entries.map { preset ->
        AppSegmentOption(value = preset, label = preset.label)
    }
}

private fun resolveAppFontWeightSegmentOptions(): List<AppSegmentOption<AppFontWeightPreset>> {
    return AppFontWeightPreset.entries.map { preset ->
        AppSegmentOption(value = preset, label = preset.label)
    }
}

private fun resolveAppUiScaleSegmentOptions(): List<AppSegmentOption<AppUiScalePreset>> {
    return AppUiScalePreset.entries.map { preset ->
        AppSegmentOption(value = preset, label = preset.label)
    }
}

private fun resolveAppDpiOverrideSegmentOptions(): List<AppSegmentOption<Int>> {
    return listOf(90, 95, 100, 105, 110, 115).map { percent ->
        AppSegmentOption(value = percent, label = "$percent%")
    }
}

private fun resolveDpiOverrideSubtitle(
    context: android.content.Context,
    systemDensityDpi: Int,
    systemSmallestWidthDp: Int,
    currentOverridePercent: Int,
): String {
    val modeLabel = if (currentOverridePercent > 0) {
        context.getString(R.string.appearance_display_scale_current, currentOverridePercent)
    } else {
        context.getString(R.string.appearance_display_scale_use_preset)
    }
    return context.getString(
        R.string.appearance_display_metrics_system,
        systemDensityDpi,
        systemSmallestWidthDp,
        modeLabel,
    )
}

private fun resolveDisplayMetricsSummary(
    context: android.content.Context,
    snapshot: DisplayMetricsSnapshot,
): String {
    val dpiSuffix = snapshot.dpiOverridePercent?.let {
        context.getString(R.string.appearance_display_metrics_override, it)
    }.orEmpty()
    val narrowSuffix = if (snapshot.isNarrowWidth) {
        context.getString(R.string.appearance_display_metrics_narrow)
    } else ""
    return context.getString(
        R.string.appearance_display_metrics_applied,
        snapshot.effectiveDensityDpi,
        snapshot.effectiveSmallestWidthDp,
        dpiSuffix,
        narrowSuffix,
    )
}

internal fun resolveDisplayedAppDpiPercent(
    currentOverridePercent: Int
): Int {
    return if (currentOverridePercent > 0) {
        currentOverridePercent
    } else {
        DEFAULT_APP_DPI_OVERRIDE_PERCENT
    }
}

@Composable
private fun rememberAppFontPicker(viewModel: SettingsViewModel): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                importAppFontFromUri(context, uri)
            }
                .onSuccess { imported ->
                    viewModel.setAppFontFile(imported.fileName, imported.displayName)
                    val coverageNotice = resolveAppFontCoverageNotice(imported.coversCjk)
                    val message = if (coverageNotice == null) {
                        context.getString(R.string.appearance_font_imported, imported.displayName)
                    } else {
                        context.getString(R.string.appearance_font_imported_coverage, imported.displayName, coverageNotice)
                    }
                    AppStatusPillBus.showOrToast(context, message)
                }
                .onFailure { error ->
                    AppStatusPillBus.showOrToast(
                        context,
                        error.message ?: context.getString(R.string.appearance_font_import_failed),
                    )
                }
        }
    }
    return { fontPickerLauncher.launch(arrayOf("*/*")) }
}
