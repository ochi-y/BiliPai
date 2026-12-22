package com.android.purebilibili.feature.video.ui.components

private val commentTranslationUrl = Regex("(?i)\\b(?:https?://|www\\.)\\S+")
private val commentTranslationMention = Regex("@[^\\s@:：]+")
private val commentTranslationEmote = Regex("\\[[^\\]\\n]{1,30}]")
private val commentTranslationReplyPrefix = Regex("^\\s*回复\\s*(?:@[^\\s@:：]+|[^\\s:：]+)\\s*[:：]")

/** Server language detection is a hint: mixed-language replies can be marked unavailable. */
internal fun shouldOfferCommentTranslation(
    switch: Int?,
    message: String,
    oid: Long,
    rpid: Long,
): Boolean { return false }
