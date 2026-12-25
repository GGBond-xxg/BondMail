package com.bond.mail.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.Text
import com.bond.mail.ui.theme.BondCircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.motion.bondMotionEnabled
import top.yukonga.miuix.kmp.basic.PullToRefreshDefaults

/** The reader and mailbox use the same neutral loading color within each theme. */
@Composable
internal fun mailLoadingIndicatorColor(): Color = when (LocalUiStyle.current) {
    UiStyle.MIUIX -> PullToRefreshDefaults.color
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
internal fun MailRefreshIndicator(
    refreshing: Boolean,
    pullProgress: Float,
    modifier: Modifier = Modifier,
) {
    val description = tr(if (refreshing) "refreshing" else if (pullProgress >= 1f) "release_to_refresh_hint" else "pull_to_refresh_hint")
    val indicator = modifier.semantics {
        contentDescription = description
        progressBarRangeInfo = if (refreshing) ProgressBarRangeInfo.Indeterminate
            else ProgressBarRangeInfo(pullProgress.coerceIn(0f, 1f), 0f..1f)
    }
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        Column(indicator, horizontalAlignment = Alignment.CenterHorizontally) {
            MiuixRefreshGlyph(refreshing, pullProgress)
            if (!refreshing && pullProgress >= .8f) {
                Text(
                    tr(if (pullProgress >= 1f) "release_to_refresh_hint" else "pull_to_refresh_hint"),
                    color = mailLoadingIndicatorColor(),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.height(20.dp),
                )
            }
        }
    } else {
        BondCircularProgressIndicator(modifier = indicator.size(28.dp), color = mailLoadingIndicatorColor(),
            strokeWidth = 2.5.dp, spinning = refreshing, progress = pullProgress)
    }
}

internal fun mailRefreshIndicatorHeight(style: UiStyle, refreshing: Boolean, progress: Float): Dp =
    if (style != UiStyle.MIUIX || refreshing) 28.dp
    else miuixPullGlyphHeight(progress) + if (progress >= .8f) 20.dp else 0.dp

private fun miuixPullGlyphHeight(progress: Float): Dp =
    (24f + 24f * ((progress.coerceIn(0f, 1f) - .35f) / .65f).coerceIn(0f, 1f)).dp

/** Application-owned refresh glyph: finger-stretched capsule, then a ring with an orbiting dot. */
@Composable
private fun MiuixRefreshGlyph(refreshing: Boolean, pullProgress: Float) {
    val color = mailLoadingIndicatorColor()
    val rotation = if (refreshing && bondMotionEnabled()) {
        val angle by rememberInfiniteTransition(label = "miuix-refresh").animateFloat(
            0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "refresh-dot",
        )
        angle
    } else 0f
    Canvas(Modifier.width(28.dp).height(if (refreshing) 28.dp else miuixPullGlyphHeight(pullProgress))) {
        val stroke = 1.8.dp.toPx()
        val diameter = PullToRefreshDefaults.circleSize.toPx()
        val left = (size.width - diameter) / 2f
        if (refreshing) {
            val radius = diameter / 2f
            drawCircle(color, radius, style = Stroke(stroke))
            rotate(rotation) {
                drawCircle(color, stroke, center + Offset(0f, -(radius - stroke * 2f)))
            }
        } else {
            drawRoundRect(
                color = color,
                topLeft = Offset(left, stroke / 2f),
                size = Size(diameter, (size.height - stroke).coerceAtLeast(diameter)),
                cornerRadius = CornerRadius(diameter / 2f),
                style = Stroke(stroke),
            )
        }
    }
}

/** Centered in the document loading area, with no separate container/background. */
@Composable
internal fun MailDocumentProgressIndicator(modifier: Modifier = Modifier) {
    val description = tr("loading")
    val style = LocalUiStyle.current
    val indicator = modifier.size(if (style == UiStyle.LIQUID_GLASS) 28.dp else 40.dp)
        .semantics { contentDescription = description }
    BondCircularProgressIndicator(modifier = indicator, color = mailLoadingIndicatorColor(), strokeWidth = 2.5.dp)
}
