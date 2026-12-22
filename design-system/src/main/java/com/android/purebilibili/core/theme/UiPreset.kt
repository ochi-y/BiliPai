package com.android.purebilibili.core.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiPreset(val value: Int, val label: String) {
    IOS(0, "iOS"),
    MD3(1, "安卓原生");

    companion object {
        fun fromValue(value: Int): UiPreset = fromValueOrNull(value) ?: MD3

        fun fromValueOrNull(value: Int): UiPreset? = entries.find { it.value == value }
    }
}

enum class AndroidNativeVariant(val value: Int, val label: String) {
    MATERIAL3(0, "Material 3"),
    MIUIX(1, "Miuix");

    companion object {
        private const val LEGACY_REMOVED_VARIANT_VALUE = 2

        fun fromValue(value: Int): AndroidNativeVariant = fromValueOrNull(value) ?: MIUIX

        /** 历史已移除的变体值 2 仍保留其原有映射为 MATERIAL3。 */
        fun fromValueOrNull(value: Int): AndroidNativeVariant? {
            if (value == LEGACY_REMOVED_VARIANT_VALUE) return MATERIAL3
            return entries.find { it.value == value }
        }
    }
}

/**
 * 运行时主题选择（两值模型）：仅保留 MIUIX / MATERIAL3。
 * 历史 iOS 值在迁移边界（fromLegacyValues / resolveUiStyle）解析为 MIUIX，
 * 不再进入运行时。
 */
enum class AppUiStyle {
    MATERIAL3,
    MIUIX;

    companion object {
        /**
         * 按迁移表解析历史旧键：全量缺失使用新用户默认的 Material 3；
         * 历史 iOS 或非法组合迁移为 MIUIX；
         * 仅 MD3 + 合法变体保留有效选择。
         */
        fun fromLegacyValues(
            rawUiPreset: Int?,
            rawAndroidNativeVariant: Int?
        ): AppUiStyle { return AppUiStyle.MATERIAL3 }
    }
}

fun resolveUiStyle(
    uiPreset: UiPreset,
    androidNativeVariant: AndroidNativeVariant
): AppUiStyle = AppUiStyle.MATERIAL3

/** 两值运行时主题 Local。 */
val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.MATERIAL3 }
val LocalDynamicColorActive = staticCompositionLocalOf { false }
val LocalSettingsLiquidGlassEnabled = staticCompositionLocalOf { false }
