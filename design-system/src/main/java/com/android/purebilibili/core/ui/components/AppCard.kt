package com.android.purebilibili.core.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.android.purebilibili.core.ui.AppThemeRenderer
import com.android.purebilibili.core.ui.ContainerLevel
import com.android.purebilibili.core.ui.rememberAppThemeRenderer
import com.android.purebilibili.core.ui.renderer.material3.AppMaterial3Card

@Immutable
sealed interface AppCardShape {
    @Immutable
    data class Semantic(val level: ContainerLevel) : AppCardShape

    @Immutable
    data class Uniform(val cornerRadius: Dp) : AppCardShape
}

@Immutable
data class AppCardColors(
    val containerColor: Color,
    val contentColor: Color = Color.Unspecified,
)

enum class AppCardVariant {
    Filled,
    Elevated,
}

object AppCardDefaults {
    fun colors(
        containerColor: Color,
        contentColor: Color = Color.Unspecified,
    ): AppCardColors = AppCardColors(
        containerColor = containerColor,
        contentColor = contentColor,
    )
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: AppCardShape? = null,
    colors: AppCardColors? = null,
    variant: AppCardVariant = AppCardVariant.Filled,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val resolvedColors = colors ?: AppCardColors(
        containerColor = com.android.purebilibili.core.ui.AppSurfaceTokens.cardContainer(),
        contentColor = com.android.purebilibili.core.ui.AppContentColors.primaryText(),
    )
    AppMaterial3Card(
            modifier = modifier,
            shape = shape,
            colors = resolvedColors,
            variant = variant,
            onClick = onClick,
            onLongClick = onLongClick,
            content = content,
        )
}
