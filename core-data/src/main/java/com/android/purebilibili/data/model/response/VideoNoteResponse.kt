package com.android.purebilibili.data.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VideoNoteTagData(
    val cid: Long = 0L,
    val status: Int = 0,
    val index: Int = 0,
    val seconds: Long = 0L,
    val pos: Int = 0
)

@Serializable
data class VideoNoteArc(
    val oid: Long = 0L,
    @SerialName("oid_type")
    val oidType: Int = 0,
    val title: String = "",
    val pic: String = "",
    val status: Int = 0,
    val desc: String = ""
)

@Serializable
data class VideoNoteAuthor(
    val mid: Long = 0L,
    val name: String = "",
    val face: String = "",
    val level: Int = 0,
    @SerialName("is_senior_member")
    val isSeniorMember: Int = 0
)

@Serializable
data class PublicVideoNoteInfoResponse(
    val code: Int = 0,
    val message: String = "",
    val data: PublicVideoNoteInfoData? = null
)

@Serializable
data class PublicVideoNoteInfoData(
    val cvid: Long = 0L,
    @SerialName("note_id")
    val noteId: Long = 0L,
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    @SerialName("cid_count")
    val cidCount: Int = 0,
    @SerialName("pub_status")
    val pubStatus: Int = 0,
    val tags: List<VideoNoteTagData> = emptyList(),
    val arc: VideoNoteArc? = null,
    val author: VideoNoteAuthor? = null,
    @SerialName("forbid_note_entrance")
    val forbidNoteEntrance: Boolean = false
)
