package com.android.purebilibili.core.plugin

/**
 * 内置插件首次安装时的默认启用策略。
 *
 * 签名 CDN 智能选线与设置助手入口默认可用，已保存的启用状态优先。
 */
internal fun resolvePluginDefaultEnabled(pluginId: String): Boolean {
    return pluginId in BUILTIN_DEFAULT_ENABLED_PLUGIN_IDS
}

private val BUILTIN_DEFAULT_ENABLED_PLUGIN_IDS = setOf(
    BuiltinPluginIds.SETTINGS_ASSISTANT,
    BuiltinPluginIds.PLAYBACK_CDN,
)
