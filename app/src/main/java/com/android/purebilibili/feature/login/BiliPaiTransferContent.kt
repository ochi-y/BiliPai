package com.android.purebilibili.feature.login

import android.content.Context
import android.util.Base64
import com.android.purebilibili.core.store.SettingsManager
import com.android.purebilibili.feature.settings.share.SettingsShareService
import com.android.purebilibili.feature.personal.CompletionKeepsakeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.android.purebilibili.R
import com.android.purebilibili.core.util.localizedString

/** Category-level selection of what a transfer carries besides the login session. */
data class BiliPaiTransferContentSelection(
    val settings: Boolean = false,
    val keepsakes: Boolean = false,
) {
    fun isNothingSelected(): Boolean = !settings && !keepsakes
}


data class BiliPaiTransferContentInventory(
    val settingCount: Int,
    val keepsakeCount: Int = 0,
)

data class BiliPaiTransferImportItemResult(val name: String, val success: Boolean, val message: String? = null)

data class BiliPaiTransferImportReport(
    val items: List<BiliPaiTransferImportItemResult>,
)


/**
 * Collects transferable settings/plugins on the sender and applies a payload on the receiver.
 * Session credentials are handled by [BiliPaiTransferSession]; this file only moves content.
 */
object BiliPaiTransferContent {

    suspend fun inventory(context: Context): BiliPaiTransferContentInventory {
        val keepsakeCount = CompletionKeepsakeStore.loadRecords(context).size
        return BiliPaiTransferContentInventory(
            settingCount = SettingsManager.getShareableSettingsEntryDefinitions().size,
            keepsakeCount = keepsakeCount,
        )
    }

    suspend fun collect(
        context: Context,
        selection: BiliPaiTransferContentSelection,
        session: BiliPaiSessionBundle,
        contentOnly: Boolean = false,
    ): BiliPaiTransferPayload = withContext(Dispatchers.IO) {
        if (selection.isNothingSelected()) {
            require(!contentOnly) { localizedString(R.string.w14_tr_select_one_item, "仅转移备份时请至少勾选一项设置或数据") }
            return@withContext BiliPaiTransferPayload(session = session, contentOnly = false)
        }
        BiliPaiTransferPayload(
            session = if (contentOnly) BiliPaiSessionBundle(mid = 0L, sessData = "") else session,
            contentOnly = contentOnly,
            settingsJson = if (selection.settings) transferCatching {
                transferSettingsBridge(context).exportJson()
            }.getOrElse { throw IllegalStateException(localizedString(R.string.w14_tr_settings_export_failed_fmt, "设置导出失败：${it.message}", it.message.orEmpty()), it) } else null,
            keepsakes = if (selection.keepsakes) {
                CompletionKeepsakeStore.loadRecords(context, accountMid = session.mid.takeIf { it > 0L })
            } else {
                emptyList()
            },
        )
    }

    /** Applies everything except the login session; each item fails independently. */
    suspend fun apply(
        context: Context,
        payload: BiliPaiTransferPayload,
        keepsakeAccountMidOverride: Long? = null,
    ): BiliPaiTransferImportReport = withContext(Dispatchers.IO) {
        val results = mutableListOf<BiliPaiTransferImportItemResult>()
        payload.settingsJson?.let { json ->
            results += transferCatching {
                transferSettingsBridge(context).applyJson(json)
            }.fold(
                onSuccess = { BiliPaiTransferImportItemResult(localizedString(R.string.w14_tr_item_settings, "设置"), true) },
                onFailure = { BiliPaiTransferImportItemResult(localizedString(R.string.w14_tr_item_settings, "设置"), false, it.message) },
            )
        }
        if (payload.keepsakes.isNotEmpty()) {
            results += transferCatching {
                val targetMid = keepsakeAccountMidOverride ?: payload.session.mid.takeIf { it > 0L }
                payload.keepsakes.asReversed().forEach { record ->
                    CompletionKeepsakeStore.saveRecord(context, record, accountMid = targetMid)
                }
            }.fold(
                onSuccess = { BiliPaiTransferImportItemResult(localizedString(R.string.w14_tr_item_keepsakes_fmt, "完结纪念（${payload.keepsakes.size} 条）", payload.keepsakes.size), true) },
                onFailure = { BiliPaiTransferImportItemResult(localizedString(R.string.w14_tr_item_keepsakes, "完结纪念"), false, it.message) },
            )
        }
        BiliPaiTransferImportReport(items = results)
    }

    private fun transferSettingsBridge(context: Context) = BiliPaiTransferSettingsBridge(context)

}

/**
 * Thin adapter over [SettingsShareService] so transfer stays in-memory: export/import
 * work on raw JSON strings without going through share Uris.
 */
internal class BiliPaiTransferSettingsBridge(private val context: Context) {
    private val service = SettingsShareService(context)

    suspend fun exportJson(): String =
        service.createExportArtifact(profileName = localizedString(R.string.w14_tr_device_transfer, "设备传输"), includeDeviceDebug = false).json

    suspend fun applyJson(rawJson: String) {
        val session = service.buildTransferImportSession(rawJson).getOrThrow()
        service.applyImport(session).getOrThrow()
    }
}
