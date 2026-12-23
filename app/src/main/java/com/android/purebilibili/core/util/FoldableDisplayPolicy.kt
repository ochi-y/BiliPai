package com.android.purebilibili.core.util

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import androidx.window.layout.WindowMetricsCalculator

internal const val LARGE_SCREEN_SMALLEST_WIDTH_DP = 600

enum class AppFoldableDisplayRole {
    Standard,
    Cover,
    Inner,
    UnknownFoldable,
}

enum class AppDisplayNaturalOrientation {
    Portrait,
    Landscape,
    Unknown,
}

enum class AppFoldableDetectionBasis {
    None,
    CurrentFoldingFeature,
    HingeAngleSensor,
    WindowMetricsFallback,
}

data class AppDisplayContext(
    val currentWindowWidthDp: Int,
    val currentWindowHeightDp: Int,
    val maximumWindowWidthDp: Int? = null,
    val maximumWindowHeightDp: Int? = null,
    val displayModeWidthPx: Int? = null,
    val displayModeHeightPx: Int? = null,
    val displayRotation: Int? = null,
    val foldableDisplayRole: AppFoldableDisplayRole = AppFoldableDisplayRole.Standard,
    val naturalOrientation: AppDisplayNaturalOrientation = AppDisplayNaturalOrientation.Unknown,
    val detectionBasis: AppFoldableDetectionBasis = AppFoldableDetectionBasis.None,
    val isInMultiWindowMode: Boolean = false,
    val smallestScreenWidthDp: Int = 0,
    val foldPosture: AppFoldPosture = AppFoldPosture.None,
) {
    val isFoldableCoverWindow: Boolean
        get() = foldableDisplayRole == AppFoldableDisplayRole.Cover

    val isKnownFoldableDevice: Boolean
        get() = foldableDisplayRole != AppFoldableDisplayRole.Standard

    val usesInWindowFullscreen: Boolean
        get() = isFoldableCoverWindow &&
            naturalOrientation == AppDisplayNaturalOrientation.Landscape
}

internal data class AppDisplayContextInput(
    val currentWindowWidthDp: Int,
    val currentWindowHeightDp: Int,
    val maximumWindowWidthDp: Int? = null,
    val maximumWindowHeightDp: Int? = null,
    val configurationOrientation: Int = Configuration.ORIENTATION_UNDEFINED,
    val displayRotation: Int? = null,
    val displayModeWidthPx: Int? = null,
    val displayModeHeightPx: Int? = null,
    val hasCurrentFoldingFeature: Boolean = false,
    val hasHingeAngleSensor: Boolean = false,
    val isInMultiWindowMode: Boolean = false,
    val smallestScreenWidthDp: Int = 0,
    val foldPosture: AppFoldPosture = AppFoldPosture.None,
)

internal fun resolveAppDisplayContext(input: AppDisplayContextInput): AppDisplayContext {
    return AppDisplayContext(
        currentWindowWidthDp = input.currentWindowWidthDp,
        currentWindowHeightDp = input.currentWindowHeightDp,
        maximumWindowWidthDp = input.maximumWindowWidthDp,
        maximumWindowHeightDp = input.maximumWindowHeightDp,
        displayModeWidthPx = input.displayModeWidthPx,
        displayModeHeightPx = input.displayModeHeightPx,
        displayRotation = input.displayRotation,
        naturalOrientation = resolveDisplayNaturalOrientation(
            configurationOrientation = input.configurationOrientation,
            displayRotation = input.displayRotation,
            displayModeWidthPx = input.displayModeWidthPx,
            displayModeHeightPx = input.displayModeHeightPx,
        ),
        isInMultiWindowMode = input.isInMultiWindowMode,
        smallestScreenWidthDp = input.smallestScreenWidthDp,
        foldPosture = input.foldPosture,
    )
}

internal fun resolveDisplayNaturalOrientation(
    configurationOrientation: Int,
    displayRotation: Int?,
    displayModeWidthPx: Int? = null,
    displayModeHeightPx: Int? = null,
): AppDisplayNaturalOrientation {
    val fromRotation = when (displayRotation) {
        Surface.ROTATION_0,
        Surface.ROTATION_180 -> when (configurationOrientation) {
            Configuration.ORIENTATION_LANDSCAPE -> AppDisplayNaturalOrientation.Landscape
            Configuration.ORIENTATION_PORTRAIT -> AppDisplayNaturalOrientation.Portrait
            else -> AppDisplayNaturalOrientation.Unknown
        }

        Surface.ROTATION_90,
        Surface.ROTATION_270 -> when (configurationOrientation) {
            Configuration.ORIENTATION_LANDSCAPE -> AppDisplayNaturalOrientation.Portrait
            Configuration.ORIENTATION_PORTRAIT -> AppDisplayNaturalOrientation.Landscape
            else -> AppDisplayNaturalOrientation.Unknown
        }

        else -> AppDisplayNaturalOrientation.Unknown
    }

    if (fromRotation != AppDisplayNaturalOrientation.Unknown) {
        return fromRotation
    }

    if (
        displayModeWidthPx != null &&
        displayModeHeightPx != null &&
        displayModeWidthPx > 0 &&
        displayModeHeightPx > 0 &&
        displayModeWidthPx != displayModeHeightPx
    ) {
        return if (displayModeWidthPx > displayModeHeightPx) {
            AppDisplayNaturalOrientation.Landscape
        } else {
            AppDisplayNaturalOrientation.Portrait
        }
    }

    return AppDisplayNaturalOrientation.Unknown
}

internal fun isLandscapeNaturalDisplay(
    configurationOrientation: Int,
    displayRotation: Int?,
    displayModeWidthPx: Int? = null,
    displayModeHeightPx: Int? = null,
): Boolean = resolveDisplayNaturalOrientation(
    configurationOrientation = configurationOrientation,
    displayRotation = displayRotation,
    displayModeWidthPx = displayModeWidthPx,
    displayModeHeightPx = displayModeHeightPx,
) == AppDisplayNaturalOrientation.Landscape

@Suppress("DEPRECATION")
internal fun Activity.resolveAppDisplayContext(
    configuration: Configuration = resources.configuration,
    hasCurrentFoldingFeature: Boolean = false,
    foldPosture: AppFoldPosture = AppFoldPosture.None,
): AppDisplayContext {
    val density = resources.displayMetrics.density.coerceAtLeast(1f)
    val maximumBounds = runCatching {
        WindowMetricsCalculator.getOrCreate().computeMaximumWindowMetrics(this).bounds
    }.getOrNull()
    val currentDisplay = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display
        else windowManager.defaultDisplay
    }.getOrNull()
    val displayMode = runCatching { currentDisplay?.mode }.getOrNull()

    return resolveAppDisplayContext(
        AppDisplayContextInput(
            currentWindowWidthDp = configuration.screenWidthDp,
            currentWindowHeightDp = configuration.screenHeightDp,
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            maximumWindowWidthDp = maximumBounds?.let { (it.width() / density).toInt() },
            maximumWindowHeightDp = maximumBounds?.let { (it.height() / density).toInt() },
            configurationOrientation = configuration.orientation,
            displayRotation = currentDisplay?.rotation,
            displayModeWidthPx = displayMode?.physicalWidth,
            displayModeHeightPx = displayMode?.physicalHeight,
            hasCurrentFoldingFeature = hasCurrentFoldingFeature,
            isInMultiWindowMode = isInMultiWindowMode,
            foldPosture = foldPosture,
        )
    )
}

internal fun android.content.Context.isLargeScreenConfiguration(): Boolean =
    resources.configuration.smallestScreenWidthDp >= LARGE_SCREEN_SMALLEST_WIDTH_DP
