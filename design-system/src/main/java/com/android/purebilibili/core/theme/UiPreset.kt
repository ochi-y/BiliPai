package com.android.purebilibili.core.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiPreset(val value: Int, val label: String) {
    MD3(1, "安卓原生");

    companion object {
        fun fromValue(value: Int): UiPreset = fromValueOrNull(value) ?: MD3

        fun fromValueOrNull(value: Int): UiPreset? = entries.find { it.value == value }
    }
}

enum class AndroidNativeVariant(val value: Int, val label: String) {
    MATERIAL3(0, "Material 3");

    companion object {
        private const val LEGACY_REMOVED_VARIANT_VALUE = 2

        fun fromValue(value: Int): AndroidNativeVariant = fromValueOrNull(value) ?: MATERIAL3


        fun fromValueOrNull(value: Int): AndroidNativeVariant? {
            if (value == LEGACY_REMOVED_VARIANT_VALUE) return MATERIAL3
            return entries.find { it.value == value }
        }
    }
}


enum class AppUiStyle { MATERIAL3 }

fun resolveUiStyle(
    uiPreset: UiPreset,
    androidNativeVariant: AndroidNativeVariant
): AppUiStyle = AppUiStyle.MATERIAL3


val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.MATERIAL3 }
val LocalDynamicColorActive = staticCompositionLocalOf { false }
val LocalSettingsLiquidGlassEnabled = staticCompositionLocalOf { false }
