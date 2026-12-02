package com.bond.mail.ui.theme

import androidx.compose.runtime.*
import com.bond.mail.data.settings.UiStyle

internal class BondDialogVisibility(val visible: Boolean, val onDismissFinished: () -> Unit)
internal val LocalBondDialogVisibility = staticCompositionLocalOf<BondDialogVisibility?> { null }

/** Keep a MIUIX window and its last payload alive until its native exit animation finishes.
 * Call at the place that owns visibility, instead of wrapping the dialog in `if` or `?.let`.
 * Actions update application state immediately; animation completion only releases UI content.
 */
@Composable
internal fun <T : Any> BondDialogHost(value: T?, content: @Composable (T) -> Unit) {
    if (LocalUiStyle.current != UiStyle.MIUIX) {
        value?.let { content(it) }
        return
    }
    var retained by remember { mutableStateOf(value) }
    if (value != null && value != retained) retained = value
    val visible by rememberUpdatedState(value != null)
    val payload = value ?: retained ?: return
    CompositionLocalProvider(LocalBondDialogVisibility provides BondDialogVisibility(value != null) {
        // An interrupted close must not dispose a newly reopened dialog.
        if (!visible) retained = null
    }) {
        content(payload)
    }
}

@Composable
internal fun BondDialogHost(visible: Boolean, content: @Composable () -> Unit) {
    BondDialogHost(value = Unit.takeIf { visible }) { content() }
}
