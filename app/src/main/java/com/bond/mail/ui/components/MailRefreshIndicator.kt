package com.bond.mail.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.ui.theme.LocalUiStyle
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
    val description = tr("refreshing")
    val indicator = modifier.size(28.dp).semantics {
        if (refreshing) contentDescription = description
    }
    MaterialMailSpinner(refreshing, pullProgress, indicator)
}

@Composable
private fun MaterialMailSpinner(spinning: Boolean, progress: Float, modifier: Modifier) {
    val color = mailLoadingIndicatorColor()
    if (spinning && bondMotionEnabled()) {
        CircularProgressIndicator(modifier = modifier, color = color, strokeWidth = 2.5.dp,
            trackColor = Color.Transparent)
    } else {
        CircularProgressIndicator(progress = { if (spinning) 0.75f else progress.coerceIn(0f, 1f) },
            modifier = modifier, color = color, strokeWidth = 2.5.dp, trackColor = Color.Transparent)
    }
}

/** Centered in the document loading area, with no separate container/background. */
@Composable
internal fun MailDocumentProgressIndicator(modifier: Modifier = Modifier) {
    val description = tr("loading")
    val style = LocalUiStyle.current
    val indicator = modifier.size(if (style == UiStyle.LIQUID_GLASS) 28.dp else 40.dp)
        .semantics { contentDescription = description }
    when (style) {
        UiStyle.LIQUID_GLASS -> GlassActivityIndicator(modifier = indicator)
        UiStyle.MIUIX -> {
            if (bondMotionEnabled()) {
                top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator(
                    modifier = indicator, color = mailLoadingIndicatorColor(),
                )
            } else {
                com.bond.mail.ui.theme.BondCircularProgressIndicator(
                    modifier = indicator, color = mailLoadingIndicatorColor(),
                )
            }
        }
        UiStyle.MATERIAL3 -> MaterialMailSpinner(true, 1f, indicator)
    }
}
