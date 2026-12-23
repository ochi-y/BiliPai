package com.android.purebilibili.core.store


import androidx.datastore.preferences.core.Preferences
import com.android.purebilibili.feature.video.ui.components.CollectionSortMode
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun mapHomeSettingsFromPreferences(preferences: Preferences): HomeSettings {
    return SettingsManager.mapHomeSettingsFromPreferences(preferences)
}

internal fun mapAppThemeSettingsFromPreferences(preferences: Preferences): AppThemeSettings {
    return SettingsManager.mapAppThemeSettingsFromPreferences(preferences)
}

internal fun mapDanmakuSettingsFromPreferences(
    preferences: Preferences,
    scope: DanmakuSettingsScope = DanmakuSettingsScope.PORTRAIT
): DanmakuSettings {
    return SettingsManager.mapDanmakuSettingsFromPreferences(preferences, scope)
}

internal fun mapAppNavigationSettingsFromPreferences(
    preferences: Preferences,
    defaultTabletUseSidebar: Boolean = false
): AppNavigationSettings {
    return SettingsManager.mapAppNavigationSettingsFromPreferences(
        preferences = preferences,
        defaultTabletUseSidebar = defaultTabletUseSidebar
    )
}

/**
 * 平板导航首启默认值：按设备类型预设（平板默认侧栏，手机默认底栏）。
 * 与 [SettingsManager.getHorizontalAdaptationEnabled] 的 isTablet 预设机制一致。
 */
internal fun defaultTabletUseSidebar(isTabletDevice: Boolean): Boolean = false

internal fun mapHomeTopTabSettingsFromPreferences(preferences: Preferences): HomeTopTabSettings {
    return SettingsManager.mapHomeTopTabSettingsFromPreferences(preferences)
}

internal fun mapPlayerInteractionSettingsFromPreferences(
    preferences: Preferences
): PlayerInteractionSettings {
    return SettingsManager.mapPlayerInteractionSettingsFromPreferences(preferences)
}

internal fun decodeCollectionSubscriptionIds(rawValue: String?): Set<String> {
    return rawValue
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() }
        ?.toSet()
        ?: emptySet()
}

internal fun encodeCollectionSubscriptionIds(collectionIds: Set<String>): String {
    return collectionIds
        .filter { it.isNotBlank() }
        .sorted()
        .joinToString(",")
}

internal fun toggleCollectionSubscription(
    subscribedCollectionIds: Set<String>,
    collectionId: Long
): Set<String> {
    val normalizedId = collectionId.takeIf { it > 0L }?.toString() ?: return subscribedCollectionIds
    return if (normalizedId in subscribedCollectionIds) {
        subscribedCollectionIds - normalizedId
    } else {
        subscribedCollectionIds + normalizedId
    }
}

internal fun setCollectionSubscription(
    subscribedCollectionIds: Set<String>,
    collectionId: Long,
    subscribed: Boolean
): Set<String> {
    val normalizedId = collectionId.takeIf { it > 0L }?.toString() ?: return subscribedCollectionIds
    return if (subscribed) {
        subscribedCollectionIds + normalizedId
    } else {
        subscribedCollectionIds - normalizedId
    }
}

internal fun buildAccountScopedCollectionSubscriptionKey(
    accountMid: Long?,
    collectionId: Long,
): String? {
    val validMid = accountMid?.takeIf { it > 0L } ?: return null
    val validCollectionId = collectionId.takeIf { it > 0L } ?: return null
    return "${validMid}_$validCollectionId"
}

internal fun resolveAccountCollectionSubscriptionState(
    subscribedIds: Set<String>,
    knownIds: Set<String>,
    accountMid: Long?,
    collectionId: Long,
): Boolean? {
    val key = buildAccountScopedCollectionSubscriptionKey(accountMid, collectionId) ?: return null
    return when {
        key in subscribedIds -> true
        key in knownIds -> false
        else -> null
    }
}

internal fun toggleAccountCollectionSubscription(
    subscribedCollectionIds: Set<String>,
    accountMid: Long?,
    collectionId: Long,
): Set<String> {
    val key = buildAccountScopedCollectionSubscriptionKey(accountMid, collectionId)
        ?: return subscribedCollectionIds
    return if (key in subscribedCollectionIds) {
        subscribedCollectionIds - key
    } else {
        subscribedCollectionIds + key
    }
}

internal fun setAccountCollectionSubscription(
    subscribedCollectionIds: Set<String>,
    accountMid: Long?,
    collectionId: Long,
    subscribed: Boolean,
): Set<String> {
    val key = buildAccountScopedCollectionSubscriptionKey(accountMid, collectionId)
        ?: return subscribedCollectionIds
    return if (subscribed) {
        subscribedCollectionIds + key
    } else {
        subscribedCollectionIds - key
    }
}

internal fun decodeCollectionSortPreferences(rawValue: String?): Map<Long, CollectionSortMode> {
    if (rawValue.isNullOrBlank()) return emptyMap()
    return runCatching {
        Json.parseToJsonElement(rawValue).jsonObject.entries.mapNotNull { (key, value) ->
            val collectionId = key.toLongOrNull() ?: return@mapNotNull null
            val sortMode = runCatching {
                CollectionSortMode.valueOf(value.jsonPrimitive.content)
            }.getOrNull() ?: return@mapNotNull null
            collectionId to sortMode
        }.toMap()
    }.getOrDefault(emptyMap())
}

internal fun encodeCollectionSortPreferences(
    preferences: Map<Long, CollectionSortMode>
): String {
    if (preferences.isEmpty()) return "{}"
    return preferences.entries
        .sortedBy { it.key }
        .joinToString(
            separator = ",",
            prefix = "{",
            postfix = "}"
        ) { entry ->
            "\"${entry.key}\":\"${entry.value.name}\""
        }
}
