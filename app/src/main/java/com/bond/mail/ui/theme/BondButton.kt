package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults as MaterialButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.i18n.tr
import androidx.compose.ui.graphics.Shape
import com.bond.mail.data.settings.UiStyle
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** The dialog owns equal-width slots; all button adapters must fill their slot. */
@Composable
internal fun Modifier.bondDialogActionSize(): Modifier =
    if (LocalBondDialogAction.current || LocalGlassDialogAction.current) {
        fillMaxWidth().heightIn(min = if (LocalUiStyle.current == UiStyle.MIUIX) 58.dp else 48.dp)
    } else this

/** Busy actions keep one compact indicator instead of squeezing a spinner beside long text. */
@Composable
internal fun BondButtonLabel(text: String, busy: Boolean = false, busyDescription: String = tr("loading")) {
    Box(Modifier.heightIn(min = 24.dp), contentAlignment = Alignment.Center) {
        if (busy) BondCircularProgressIndicator(
            modifier = Modifier.size(22.dp).semantics {
                contentDescription = text
                stateDescription = busyDescription
            }, color = LocalContentColor.current, strokeWidth = 2.dp,
        ) else Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Primary action facade backed by the selected design system's real button component. */
@Composable
fun BondPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassButton(onClick, modifier.bondDialogActionSize(), enabled, primary = true, content = content)
        UiStyle.MATERIAL3 -> androidx.compose.material3.Button(
            onClick = onClick,
            modifier = modifier.bondDialogActionSize(),
            enabled = enabled,
            shape = shape ?: MaterialButtonDefaults.shape,
            contentPadding = contentPadding ?: MaterialButtonDefaults.ContentPadding,
            content = content,
        )
        UiStyle.MIUIX -> CompositionLocalProvider(
            LocalContentColor provides if (enabled) MiuixTheme.colorScheme.onPrimary
                else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ) {
            MiuixButton(
                onClick = onClick,
                modifier = modifier.bondDialogActionSize(),
                enabled = enabled,
                colors = MiuixButtonDefaults.buttonColorsPrimary(),
                insideMargin = contentPadding ?: MiuixButtonDefaults.InsideMargin,
                content = content,
            )
        }
    }
}

/** Visible secondary action: Material tonal fill or MIUIX native filled button. */
@Composable
fun BondSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    contentPadding: PaddingValues? = null,
    content: @Composable RowScope.() -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassButton(onClick, modifier.bondDialogActionSize(), enabled, primary = false, content = content)
        UiStyle.MATERIAL3 -> androidx.compose.material3.FilledTonalButton(
            onClick = onClick,
            modifier = modifier.bondDialogActionSize(),
            enabled = enabled,
            shape = shape ?: MaterialButtonDefaults.filledTonalShape,
            contentPadding = contentPadding ?: MaterialButtonDefaults.ContentPadding,
            content = content,
        )
        UiStyle.MIUIX -> CompositionLocalProvider(
            LocalContentColor provides if (enabled) MiuixTheme.colorScheme.onSurface
                else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        ) {
            MiuixButton(
                onClick = onClick,
                modifier = modifier.bondDialogActionSize(),
                enabled = enabled,
                colors = MiuixButtonDefaults.buttonColors(),
                insideMargin = contentPadding ?: MiuixButtonDefaults.InsideMargin,
                content = content,
            )
        }
    }
}
