package com.android.purebilibili.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R

@Composable
internal fun SettingsCategoryBreadcrumb(
    title: String,
    onSettingsHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settingsTitle = stringResource(R.string.settings_title)
    androidx.compose.material3.TextButton(onClick = onSettingsHome, modifier = modifier) {
        androidx.compose.material3.Text("$settingsTitle / $title")
    }
}
