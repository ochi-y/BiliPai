package com.android.purebilibili.feature.following

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.android.purebilibili.core.store.AccountSessionIdentity
import com.android.purebilibili.core.ui.AppAlertDialog
import com.android.purebilibili.core.ui.AppDialogAction
import com.android.purebilibili.core.ui.components.AppLinearProgressIndicator
import com.android.purebilibili.core.ui.components.AppText
import kotlinx.coroutines.delay

internal data class UnfollowProgress(
    val account: AccountSessionIdentity,
    val total: Int,
    val startedAt: Long = SystemClock.elapsedRealtime(),
    val current: String = "",
    val success: Int = 0,
    val failed: Int = 0,
    val lastFailure: String? = null,
    val stopping: Boolean = false,
    val running: Boolean = true,
    val reason: String? = null,
    val remaining: Set<Long> = emptySet(),
) {
    val done get() = success + failed
}

// 只有弹窗订阅逐条进度，避免每条结果都重组关注列表。
@Composable
internal fun UnfollowProgressDialog(
    viewModel: FollowingListViewModel,
    account: AccountSessionIdentity,
    onFinished: (Set<Long>) -> Unit,
) {
    val progress by viewModel.batch.collectAsStateWithLifecycle()
    val state = progress?.takeIf { it.account == account } ?: return
    fun close() {
        if (state.running) return
        onFinished(state.remaining)
        viewModel.dismissBatch()
    }
    AppAlertDialog(
        properties = DialogProperties(
            dismissOnBackPress = !state.running,
            dismissOnClickOutside = false,
        ),
        onDismissRequest = ::close,
        title = {
            AppText(when {
                state.stopping -> "正在停止"
                state.running -> "正在批量取关"
                state.reason != null -> "批量取关已停止"
                else -> "批量取关完成"
            })
        },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AppText("已处理 ${state.done} / ${state.total}")
                    AppText("${state.done * 100 / state.total}%", color = MaterialTheme.colorScheme.primary)
                }
                AppLinearProgressIndicator(
                    progress = { state.done.toFloat() / state.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                AppText("成功 ${state.success}   失败 ${state.failed}   未处理 ${state.total - state.done}")
                if (state.running) {
                    AppText(
                        when {
                            state.stopping -> "等待当前请求结束，不再处理下一位"
                            state.current.isEmpty() -> "正在准备…"
                            else -> "正在处理 ${state.current}"
                        },
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    BatchElapsedTime(state.startedAt)
                } else {
                    state.reason?.let { AppText(it) }
                    if (state.remaining.isNotEmpty()) {
                        AppText("失败和未处理的用户将保留勾选，可核对后再次取关。")
                    }
                }
                state.lastFailure?.let {
                    AppText("最近失败 · $it", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            if (state.running) {
                AppDialogAction(onClick = viewModel::stopBatch, enabled = !state.stopping) {
                    AppText(if (state.stopping) "正在停止…" else "停止取关")
                }
            } else {
                AppDialogAction(onClick = ::close) {
                    AppText(if (state.remaining.isEmpty()) "完成" else "查看剩余 ${state.remaining.size} 人")
                }
            }
        },
    )
}

@Composable
private fun BatchElapsedTime(start: Long) {
    var seconds by remember(start) { mutableLongStateOf(0L) }
    LaunchedEffect(start) {
        while (true) {
            seconds = (SystemClock.elapsedRealtime() - start) / 1_000
            delay(1_000)
        }
    }
    AppText("已用时 ${seconds / 60} 分 ${seconds % 60} 秒", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
