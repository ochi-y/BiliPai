package com.android.purebilibili.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.localizedDescription
import com.android.purebilibili.core.ui.localizedTitle
import com.android.purebilibili.core.ui.components.AppIcon
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import com.android.purebilibili.core.ui.components.appVerticalScroll as verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppDialogAction
import com.android.purebilibili.core.ui.AppLiquidGlassScene
import com.android.purebilibili.core.ui.AppLiquidGlassSettings
import com.android.purebilibili.core.ui.components.AppTextButton
import com.android.purebilibili.core.ui.components.AppPreference
import com.android.purebilibili.core.ui.components.AppPreferenceDivider
import com.android.purebilibili.core.ui.components.AppSwitchPreference
import com.android.purebilibili.core.ui.components.AppText
import kotlinx.coroutines.launch
import com.android.purebilibili.R
import com.android.purebilibili.core.util.localizedString
import androidx.compose.ui.res.stringResource

internal const val LIQUID_GLASS_SCENES_SETTING_ID = "animation.liquid_glass_scenes"
internal val LIQUID_GLASS_SCENES_TITLE: String get() = localizedString(R.string.w16b_lg_scenes, "液态玻璃场景")

/** 原生对话框与玻璃面板仅分开外壳，开关状态、搜索锚点与保存行为共用。 */
@Composable
private fun LiquidGlassSceneList(
    settings: AppLiquidGlassSettings,
    onSceneChanged: (AppLiquidGlassScene, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        AppLiquidGlassScene.entries.forEachIndexed { index, scene ->
            SettingsItemAnchor(scene.settingId) {
                AppSwitchPreference(
                    icon = rememberSettingsSemanticIcon(scene.iconRole),
                    title = scene.localizedTitle(),
                    subtitle = scene.localizedDescription(),
                    checked = settings.isEnabled(scene),
                    onCheckedChange = { onSceneChanged(scene, it) },
                )
            }
            if (index < AppLiquidGlassScene.entries.lastIndex) AppPreferenceDivider(startIndent = 0.dp)
        }
    }
}

private val AppLiquidGlassScene.iconRole: SettingsIconRole
    get() = when (this) {
        AppLiquidGlassScene.BOTTOM_DOCK -> SettingsIconRole.GLASS_BOTTOM_DOCK
        AppLiquidGlassScene.HOME_TOP_BAR -> SettingsIconRole.TOP_DOCK_GLASS
        AppLiquidGlassScene.HOME_SEARCH -> SettingsIconRole.HOME_SEARCH_GLASS
        AppLiquidGlassScene.COMMENT_BAR -> SettingsIconRole.INTERACTION_COMMENT
        AppLiquidGlassScene.OTHER_COMPONENTS -> SettingsIconRole.GLASS_GENERAL_COMPONENTS
        AppLiquidGlassScene.PLAYER_CONTROLS -> SettingsIconRole.PLAYBACK
        AppLiquidGlassScene.MENUS_DIALOGS -> SettingsIconRole.CHOICE_MENU_STYLE
        AppLiquidGlassScene.NOW_PLAYING -> SettingsIconRole.NOW_PLAYING_BAR
    }
