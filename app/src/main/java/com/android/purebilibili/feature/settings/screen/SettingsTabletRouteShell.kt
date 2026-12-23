package com.android.purebilibili.feature.settings.screen

import androidx.compose.runtime.Composable
import com.android.purebilibili.feature.settings.ui.SettingsOpaqueSurfaceHost
import com.android.purebilibili.navigation3.BiliPaiNavKey

@Composable
internal fun settingsHasPersistentPanes(): Boolean = false

@Composable
internal fun SettingsTabletNavEntryShell(
    key: BiliPaiNavKey,
    onSystemBack: () -> Unit,
    onPushKey: (BiliPaiNavKey) -> Unit,
    content: @Composable () -> Unit,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        com.android.purebilibili.feature.settings.LocalSettingsSectionPush provides onPushKey,
    ) {
        SettingsOpaqueSurfaceHost {
            content()
        }
    }
}
