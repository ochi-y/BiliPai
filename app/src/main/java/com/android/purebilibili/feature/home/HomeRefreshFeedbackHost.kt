package com.android.purebilibili.feature.home

import androidx.compose.ui.res.stringResource
import com.android.purebilibili.R
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppContentColors
import com.android.purebilibili.core.ui.AppSurfaceTokens
import com.android.purebilibili.core.ui.components.AppBulletinController
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.ui.components.AppTextButton
import com.android.purebilibili.core.ui.components.LocalAppBulletinController
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.android.purebilibili.core.ui.AppDialogAction
import com.android.purebilibili.core.ui.AppDialogActionTone

/** 提示事件及计时在独立组合范围内处理，不让提示变化重组首页分页与导航。 */
@Composable
internal fun HomeRefreshFeedbackHost(
    viewModel: HomeViewModel,
    snackbarHostState: SnackbarHostState,
    easterEggEnabled: Boolean,
    easterEggDialogVisible: MutableState<Boolean>,
    bulletinController: AppBulletinController? = LocalAppBulletinController.current,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val refreshKey by viewModel.refreshKey.collectAsStateWithLifecycle()
    val refreshMessage by viewModel.refreshMessage.collectAsStateWithLifecycle()
    val refreshMessageHandledKey by viewModel.refreshMessageHandledKey.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, snackbarHostState, bulletinController) {
        viewModel.feedbackEvents.collect { message ->
            if (bulletinController != null) {
                bulletinController.show(message = message)
            } else {
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    var showEasterEggDialog by easterEggDialogVisible

    //  [彩蛋] 下拉刷新成功后显示趣味提示（仅在开关开启时）
    LaunchedEffect(refreshKey, easterEggEnabled, bulletinController) {
        val currentRefreshKey = refreshKey
        val message = refreshMessage
        if (
            message != null &&
            shouldHandleRefreshMessage(currentRefreshKey, refreshMessageHandledKey) &&
            easterEggEnabled
        ) {
            viewModel.markRefreshMessageHandled(currentRefreshKey)
            if (bulletinController != null) {
                bulletinController.show(
                    message = message,
                    actionLabel = context.getString(R.string.w8h_close_easter_egg),
                    onAction = { showEasterEggDialog = true },
                )
            } else {
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = context.getString(R.string.w8h_close_easter_egg),
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    showEasterEggDialog = true
                }
            }
        }
    }
    //  [彩蛋] 关闭确认对话框
    if (showEasterEggDialog) {
        AppAlertDialog(
            onDismissRequest = { showEasterEggDialog = false },
            title = {
                AppText(
                    stringResource(R.string.w8h_easter_egg_dialog_title),
                    color = AppContentColors.primaryText()
                )
            },
            text = {
                AppText(
                    stringResource(R.string.w8h_easter_egg_dialog_body),
                    color = AppContentColors.secondaryText()
                )
            },
            confirmButton = {
                AppDialogAction(
                    onClick = {
                        coroutineScope.launch {
                            SettingsManager.setEasterEggEnabled(context, false)
                        }
                        showEasterEggDialog = false
                    }
                , tone = AppDialogActionTone.DESTRUCTIVE) { AppText(stringResource(R.string.w8h_close_easter_egg)) }
            },
            dismissButton = {
                AppDialogAction(
                    onClick = { showEasterEggDialog = false }
                ) { AppText(stringResource(R.string.w8h_keep_easter_egg)) }
            },
            containerColor = AppSurfaceTokens.cardContainer()
        )
    }
}
