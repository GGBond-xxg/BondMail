package com.bond.mail.ui.components

import androidx.compose.foundation.layout.size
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
    BondCircularProgressIndicator(modifier = indicator, color = mailLoadingIndicatorColor(),
        strokeWidth = 2.5.dp, spinning = refreshing, progress = pullProgress)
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
