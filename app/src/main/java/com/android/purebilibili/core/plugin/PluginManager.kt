// 文件路径: core/plugin/PluginManager.kt
package com.android.purebilibili.core.plugin

import com.android.purebilibili.core.filter.keepsVideo
import com.android.purebilibili.core.filter.recordFilteredVideo
import com.android.purebilibili.core.store.ContentFilterReason

import android.content.Context
import com.android.purebilibili.core.util.Logger
import com.android.purebilibili.data.model.response.VideoItem
import com.android.purebilibili.plugin.sdk.DanmakuPluginApi
import com.android.purebilibili.plugin.sdk.PlayerPluginApi
import com.android.purebilibili.plugin.sdk.FeedKind
import com.android.purebilibili.plugin.sdk.FeedPlugin
import com.android.purebilibili.plugin.sdk.FeedTransformPlugin
import com.android.purebilibili.plugin.sdk.RecommendationPluginApi
import com.android.purebilibili.plugin.sdk.Plugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

private const val TAG = "PluginManager"


/**
 *  插件管理器
 * 
 * 负责管理所有插件的注册、启用/禁用、生命周期调用等。
 * 使用单例模式，在 Application 启动时初始化。
 */
object PluginManager {

    val pluginsFlow: StateFlow<List<PluginInfo>> = MutableStateFlow(emptyList())
    /** Immutable execution-state snapshot; lifecycle effects complete before publication. */
    val plugins: List<PluginInfo> get() = pluginsFlow.value

    /** 弹幕插件更新信号（用于播放中热刷新当前弹幕） */
    private val _danmakuPluginUpdateToken = MutableStateFlow(0L)
    val danmakuPluginUpdateToken: StateFlow<Long> = _danmakuPluginUpdateToken.asStateFlow()

    private var isInitialized = false
    private lateinit var appContext: Context

    /**
     * 初始化插件管理器
     * 应在 Application.onCreate() 中调用
     */
    fun initialize(context: Context) {
        if (isInitialized) return
        appContext = context.applicationContext
        isInitialized = true
    }

    /** 获取Application Context供插件使用 */
    fun getContext(): Context = appContext

    suspend fun awaitPluginReady(pluginId: String, awaitContentRules: Boolean = true) {
        if (awaitContentRules) com.android.purebilibili.core.store.ContentFilterRules.snapshot(appContext)
    }


    fun isEnabled(pluginId: String): Boolean =
        plugins.firstOrNull { it.plugin.id == pluginId }?.enabled == true

    fun <T : Plugin> getPlugins(type: KClass<T>): List<T> =
        plugins.mapNotNull { if (type.isInstance(it.plugin)) type.java.cast(it.plugin) else null }

    fun <T : Plugin> getEnabledPlugins(type: KClass<T>): List<T> =
        plugins.mapNotNull {
            if (it.enabled && type.isInstance(it.plugin)) type.java.cast(it.plugin) else null
        }

    fun <T : Plugin> getPlugin(type: KClass<T>): T? =
        plugins.firstOrNull { type.isInstance(it.plugin) }?.let { type.java.cast(it.plugin) }

    fun <T : Plugin> getEnabledPlugin(type: KClass<T>): T? =
        plugins.firstOrNull { it.enabled && type.isInstance(it.plugin) }
            ?.let { type.java.cast(it.plugin) }

    /** Enabled definitions; mutable execution is owned by each player's session host. */
    fun getEnabledPlayerPlugins(): List<PlayerPluginApi> = getEnabledPlugins(PlayerPluginApi::class)

    fun getEnabledDanmakuPlugins(): List<DanmakuPluginApi> =
        getEnabledPlugins(DanmakuPluginApi::class)

    /** Video capabilities bind directly to the host's VideoItem without DTO projections. */
    @Suppress("UNCHECKED_CAST")
    fun getEnabledFeedPlugins(): List<FeedPlugin<VideoItem>> =
        getEnabledPlugins(FeedPlugin::class) as List<FeedPlugin<VideoItem>>

    @Suppress("UNCHECKED_CAST")
    fun getEnabledFeedTransformPlugins(): List<FeedTransformPlugin<VideoItem>> =
        getEnabledPlugins(FeedTransformPlugin::class) as List<FeedTransformPlugin<VideoItem>>

    @Suppress("UNCHECKED_CAST")
    fun getEnabledRecommendationPlugins(): List<RecommendationPluginApi<VideoItem>> =
        getEnabledPlugins(RecommendationPluginApi::class) as List<RecommendationPluginApi<VideoItem>>

    /**
     *  使用所有启用的 FeedPlugin 过滤视频列表
     * 用于首页推荐和搜索结果
     *
     * @param feedKind 信息流来源(首页推荐/热门/排行/分区/搜索), 默认 GENERIC
     */
    fun filterFeedItems(
        items: List<com.android.purebilibili.data.model.response.VideoItem>,
        feedKind: FeedKind = FeedKind.GENERIC,
        applyContentRules: Boolean = true,
    ): List<com.android.purebilibili.data.model.response.VideoItem> {
        if (!applyContentRules) return items
        val rules = com.android.purebilibili.core.store.ContentFilterRules.current.value
        return items.filter { rules?.keepsVideo(it, feedKind) != false }
    }

    /** 页面保留原始批次时，共享规则由其展示投影应用，解除屏蔽无需重新请求。 */
    internal fun filterFeedItemsBeforeContentProjection(
        items: List<com.android.purebilibili.data.model.response.VideoItem>,
        feedKind: FeedKind = FeedKind.GENERIC,
    ) = filterFeedItems(items, feedKind, applyContentRules = false)

    /**
     * 获取已启用插件数量
     */
    fun getEnabledCount(): Int = plugins.count { it.enabled }

    fun notifyDanmakuPluginsUpdated() {
        _danmakuPluginUpdateToken.value = System.currentTimeMillis()
    }
}
/**
 * 插件信息包装类
 */
data class PluginInfo(
    val plugin: BuiltinPlugin,
    val enabled: Boolean
)
