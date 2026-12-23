package com.android.purebilibili.core.theme

import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import com.android.purebilibili.core.ui.AppShapeTokens

internal const val MD3_CORNER_RADIUS_SCALE = AppShapeTokens.MaterialCornerRadiusScale
internal const val MIUIX_CORNER_RADIUS_SCALE = AppShapeTokens.MiuixCornerRadiusScale

data class AndroidNativeChromeTokens(
    val containerCornerRadiusDp: Int,
    val pillCornerRadiusDp: Int,
    val selectedContainerAlpha: Float,
    val tonalSurfaceElevationDp: Int,
    val denseHorizontalSpacingDp: Int,
    val rowMinTouchTargetDp: Int,
    val expressiveMotionDurationMillis: Int,
    val motionScale: Float,
    val motionStandardMillis: Int,
    val motionEmphasizedMillis: Int
)

fun resolveAndroidNativeChromeTokens(
    uiStyle: AppUiStyle
): AndroidNativeChromeTokens = AndroidNativeChromeTokens(
        containerCornerRadiusDp = 24,
        pillCornerRadiusDp = 28,
        selectedContainerAlpha = 0.14f,
        tonalSurfaceElevationDp = 3,
        denseHorizontalSpacingDp = 18,
        rowMinTouchTargetDp = 48,
        expressiveMotionDurationMillis = 200,
        motionScale = 1f,
        motionStandardMillis = 200,
        motionEmphasizedMillis = 300
    )

fun resolveCornerRadiusScale(
    uiStyle: AppUiStyle
): Float = MD3_CORNER_RADIUS_SCALE

fun shouldUseMiuixSmoothRounding(
    uiStyle: AppUiStyle
): Boolean = false

fun resolveMaterialTypography(
    uiStyle: AppUiStyle,
    @Suppress("UNUSED_PARAMETER") liquidGlassEnabled: Boolean = false,
): Typography = Md3Typography

fun resolveMaterialMotionScheme(
    uiStyle: AppUiStyle
): MotionScheme = MotionScheme.standard()

fun resolveMaterialShapes(
    uiStyle: AppUiStyle
): Shapes = Md3Shapes
