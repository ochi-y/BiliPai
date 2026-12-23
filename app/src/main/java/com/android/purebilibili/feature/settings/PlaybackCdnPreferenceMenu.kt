package com.android.purebilibili.feature.settings

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.android.purebilibili.core.ui.components.AppPreference
import com.android.purebilibili.feature.plugin.CdnSpeedTest
import com.android.purebilibili.feature.plugin.CdnSpeedTestUpdate
import com.android.purebilibili.feature.plugin.PlaybackCdnPreference
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
internal fun PlaybackCdnPreferenceMenu(
    title: String,
    icon: ImageVector,
    preference: PlaybackCdnPreference,
    onPreferenceChange: (PlaybackCdnPreference) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    AppPreference(
        title = title, icon = icon, value = preference.displayName,
        subtitle = "自动模式优先采用本次网络的测速结果，无结果时使用原始线路",
        onClick = { open = true }
    )
    if (open) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { open = false },
            title = { androidx.compose.material3.Text(title) },
            text = {
                androidx.compose.foundation.layout.Column(Modifier.verticalScroll(rememberScrollState())) {
                    listOf(PlaybackCdnPreference.AUTO, PlaybackCdnPreference.BASE_URL,
                        PlaybackCdnPreference.BACKUP_URL, PlaybackCdnPreference.ALI,
                        PlaybackCdnPreference.COS, PlaybackCdnPreference.HW).forEach { choice ->
                        androidx.compose.material3.TextButton(onClick = {
                            onPreferenceChange(choice)
                            open = false
                        }) {
                            androidx.compose.material3.Text((if (choice == preference) "✓ " else "") + choice.displayName)
                        }
                    }
                    if (status.isNotEmpty()) androidx.compose.material3.Text(status)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { open = false }) { androidx.compose.material3.Text("关闭") }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(enabled = !testing, onClick = {
                    testing = true
                    scope.launch {
                        try {
                            CdnSpeedTest.measure(context).collect { update ->
                                status = when (update) {
                                    is CdnSpeedTestUpdate.Testing -> "测速中 · " + update.preference.displayName
                                    is CdnSpeedTestUpdate.Failed -> update.message
                                    CdnSpeedTestUpdate.Preparing -> "正在获取测速地址"
                                    CdnSpeedTestUpdate.Finished -> CdnSpeedTest.recommendedPreference()?.let {
                                        "推荐线路 · " + it.displayName
                                    } ?: "没有可用的测速结果"
                                }
                            }
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            status = "测速失败，请稍后再试"
                        } finally {
                            testing = false
                        }
                    }
                }) { androidx.compose.material3.Text(if (testing) "测速中" else "测三条线路") }
            }
        )
    }
}
