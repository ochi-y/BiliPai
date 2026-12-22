package com.android.purebilibili.feature.settings
import com.android.purebilibili.R
import com.android.purebilibili.core.util.localizedString

enum class AppBuildInfoDialogAction {
    VIEW_BUILD_SOURCE,
    VIEW_BUILD_FINGERPRINT
}

data class AppBuildInfoDialogContent(
    val title: String,
    val value: String,
    val body: String,
    val actionLabel: String,
    val action: AppBuildInfoDialogAction
)

internal fun resolveBuildSourceValue(
    commitSha: String?,
    fallback: String = localizedString(R.string.settings_build_source_local, "本地构建")
): String {
    val normalized = commitSha?.trim().orEmpty()
    if (normalized.isBlank() || normalized.equals("local", ignoreCase = true)) return fallback
    return normalized.take(7)
}

internal fun resolveBuildSourceSubtitle(
    workflowRunId: String?,
    releaseTag: String?
): String {
    val workflow = workflowRunId?.takeIf { it.isNotBlank() }?.let { "workflow #$it" }
    val tag = releaseTag?.takeIf { it.isNotBlank() }?.let { "tag $it" }
    return listOfNotNull(workflow, tag).joinToString(" · ").ifBlank { localizedString(R.string.w16a_ver_no_rel_tag, "未关联 GitHub Release") }
}

internal fun resolveBuildFingerprintValue(
    sha256: String?,
    fallback: String = localizedString(R.string.settings_build_fingerprint_unavailable, "未读取")
): String {
    val normalized = sha256?.trim().orEmpty()
    if (normalized.isBlank()) return fallback
    return normalized.take(12)
}

internal fun resolveBuildSourceDialogContent(
    value: String,
    subtitle: String
): AppBuildInfoDialogContent {
    return AppBuildInfoDialogContent(
        title = localizedString(R.string.about_build_source_title, "版本来源"),
        value = value,
        body = subtitle,
        actionLabel = localizedString(R.string.w16a_ver_act_src, "查看来源"),
        action = AppBuildInfoDialogAction.VIEW_BUILD_SOURCE
    )
}

internal fun resolveBuildFingerprintDialogContent(
    value: String,
    fullValue: String,
    subtitle: String
): AppBuildInfoDialogContent {
    val resolvedFullValue = fullValue.ifBlank { value }
    val body = buildString {
        append(localizedString(R.string.w16a_ver_full_sha_prefix, "完整 SHA-256："))
        append('\n')
        append(resolvedFullValue)
        if (subtitle.isNotBlank()) {
            append("\n\n")
            append(subtitle)
        }
    }
    return AppBuildInfoDialogContent(
        title = "SHA-256",
        value = value,
        body = body,
        actionLabel = "GitHub",
        action = AppBuildInfoDialogAction.VIEW_BUILD_FINGERPRINT
    )
}
