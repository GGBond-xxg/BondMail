package com.bond.mail.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.motion.bondMotionEnabled

/** Eight rounded spokes: finger-driven reveal, then a stepped clockwise brightness chase. */
@Composable
internal fun GlassActivityIndicator(
    modifier: Modifier = Modifier,
    spinning: Boolean = true,
    pullProgress: Float = 1f,
    color: Color = mailLoadingIndicatorColor(),
) {
    val progress = pullProgress.coerceIn(0f, 1f)
    val phase = if (spinning && bondMotionEnabled()) {
        val frame by rememberInfiniteTransition(label = "glass-activity").animateFloat(
            initialValue = 0f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)),
            label = "glass-activity-spoke",
        )
        frame.toInt() % 8
    } else 0
    Canvas(modifier.size(28.dp).semantics {
        progressBarRangeInfo = if (spinning) ProgressBarRangeInfo.Indeterminate
        else ProgressBarRangeInfo(progress, 0f..1f)
    }) {
        val diameter = size.minDimension
        repeat(8) { index ->
            val reveal = if (spinning) 1f else (progress * 8f - index).coerceIn(0f, 1f)
            val age = (index - phase + 8) % 8
            val opacity = if (spinning) 1f - age / 8f * 0.75f else 1f - index / 8f * 0.65f
            rotate(index * 45f) {
                drawLine(
                    color = color.copy(alpha = color.alpha * opacity * reveal),
                    start = Offset(center.x, center.y - diameter * 0.24f),
                    end = Offset(center.x, center.y - diameter * 0.41f),
                    strokeWidth = diameter * 0.105f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
