package com.android.purebilibili.feature.video.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import com.android.purebilibili.core.ui.components.AppText
import com.android.purebilibili.core.util.FormatUtils

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun resolvePersistentProgressFraction(current: Long, duration: Long): Float {
    return resolveProgressFraction(
        positionMs = current,
        durationMs = duration
    )
}

/** 绘制阶段延迟读取进度，避免常驻底条每次采样都触发组合与重新布局。 */
@Composable
internal fun PersistentBottomProgressBar(
    progressProvider: () -> PlayerProgress,
    modifier: Modifier = Modifier,
) {
    val activeColor = PlayerProgressPink
    val trackColor = Color.White.copy(alpha = 0.3f)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .drawBehind {
                val progress = progressProvider()
                if (progress.duration <= 0L) return@drawBehind
                val fraction = resolvePersistentProgressFraction(
                    current = progress.current,
                    duration = progress.duration,
                )
                drawRect(color = trackColor)
                if (fraction > 0f) {
                    drawRect(
                        color = activeColor,
                        size = Size(width = size.width * fraction, height = size.height),
                    )
                }
            }
    )
}

@Composable
internal fun PersistentBottomProgressBar(
    current: Long,
    duration: Long,
    modifier: Modifier = Modifier
) {
    if (duration <= 0L) return
    val activeColor = PlayerProgressPink
    val trackColor = Color.White.copy(alpha = 0.3f)
    val fraction = resolvePersistentProgressFraction(current = current, duration = duration)
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .drawBehind {
                drawRect(color = trackColor)
                if (fraction > 0f) {
                    drawRect(
                        color = activeColor,
                        size = Size(width = size.width * fraction, height = size.height),
                    )
                }
            }
    )
}

internal val PlayerProgressPink = Color(0xFFFB7299)

@Composable
internal fun SeekTargetReadout(
    targetMs: Long,
    originMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val target = targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
    val offsetSeconds = (target - originMs.coerceAtLeast(0L)) / 1000L
    val sign = if (offsetSeconds > 0) "+" else ""
    fun time(ms: Long) = FormatUtils.formatDuration((ms.coerceAtLeast(0L) / 1000L).toInt())
    Column(
        modifier = modifier.background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppText(
            text = time(target) + " / " + time(durationMs),
            color = Color.White, fontSize = 14.sp, lineHeight = 18.sp,
            tapToCopyEnabled = false, maxLines = 1,
        )
        AppText(
            text = sign + offsetSeconds + " 秒",
            color = PlayerProgressPink, fontSize = 13.sp, lineHeight = 17.sp,
            tapToCopyEnabled = false, maxLines = 1,
        )
    }
}
