package com.bond.mail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.BondIcon
import com.bond.mail.ui.theme.BondIconButton
import com.bond.mail.ui.theme.BondTextAction
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.LocalGlassBackdrop
import com.bond.mail.ui.theme.glassSurface
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay

/** Shared reader/mailbox feedback. Its timer follows the visible notice, not the consumed error. */
@Composable
internal fun MailTransientErrorNotice(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    onRetry: (() -> Unit)? = null,
) {
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    var retainedMessage by remember { mutableStateOf("") }
    SideEffect { if (message != null) retainedMessage = message }
    LaunchedEffect(message) {
        if (message != null) {
            delay(TRANSIENT_MESSAGE_DURATION_MS)
            latestOnDismiss()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(160)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(120)),
    ) {
        MailErrorNotice(message ?: retainedMessage, onDismiss, backdrop = backdrop, onRetry = onRetry)
    }
}

/** Match the active theme's floating surfaces; reserve error color for the status icon. */
@Composable
internal fun MailErrorNotice(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    onRetry: (() -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.extraLarge
    // This overlay is inside the activity window: sample only the list, never the whole window.
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
            .glassSurface(backdrop, shape, prominent = true),
        shape = shape,
        color = if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        CompositionLocalProvider(LocalGlassBackdrop provides null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BondIcon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp),
                )
                Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                if (onRetry != null) BondTextAction(text = tr("retry"), onClick = onRetry)
                BondIconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    BondIcon(Icons.Default.Close, contentDescription = tr("close"), modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
