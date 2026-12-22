package com.android.purebilibili.core.plugin.feed

import com.android.purebilibili.core.plugin.BuiltinPluginIds

import android.content.Context
import com.android.purebilibili.plugin.sdk.PluginCapability
import com.android.purebilibili.core.plugin.PluginManager

fun isSubscriptionPluginOrFeedEnabled(
    context: Context,
    installedPlugins: List<com.android.purebilibili.core.plugin.PluginInfo> = emptyList(),
    isPluginPersistedEnabled: Boolean = false,
): Boolean {
    return false
}

fun loadEnabledFeedSources(context: Context): List<FeedSource> {
    return emptyList()
}
