package com.android.purebilibili.core.ui

import androidx.compose.ui.unit.dp

/** Semantic container categories shared by the Material 3 and MIUIX themes. */
enum class ContainerLevel {
    /** Progress tracks / hairline chips. */
    Micro,
    /** Tiny tags / badges. */
    Tag,
    /** Small chips / micro-buttons. */
    Chip,
    /** Input fields, search bars, small chip-like containers. */
    Field,
    /** Standard surface cards. */
    Card,
    /** Dense media cover. */
    MediaCover,
    /** Prominent media / hero cards with a full large-radius outline. */
    ProminentCard,
    /** Alert / confirm dialog containers. */
    Dialog,
    /** Bottom sheet / modal sheet (top-rounded). */
    Sheet,
    /** Floating elements — FABs, floating bars. */
    Floating,
    /** Pill / segmented selectors — radius comes from chrome tokens directly. */
    Pill
}

/** Pure geometry shared by phone theme adapters and TV. */
object AppShapeTokens {
    const val MaterialCornerRadiusScale = 1f
    const val MiuixCornerRadiusScale = 1.15f

    val MaterialExtraSmall = 3.dp
    val MaterialSmall = 5.dp
    val MaterialMedium = 8.dp
    val MaterialLarge = 12.dp
    val MaterialExtraLarge = 16.dp

    fun baseCornerDp(level: ContainerLevel): Float = when (level) {
        ContainerLevel.Micro -> 1.5f
        ContainerLevel.Tag -> 3f
        ContainerLevel.Chip -> 5f
        ContainerLevel.Field -> 8f
        ContainerLevel.Card -> 6f
        ContainerLevel.MediaCover -> 4f
        ContainerLevel.ProminentCard -> 10f
        ContainerLevel.Dialog -> 12f
        ContainerLevel.Sheet -> 14f
        ContainerLevel.Floating -> 22f
        ContainerLevel.Pill -> 0f
    }
}
