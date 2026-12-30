package com.bond.mail.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.BondIcon as Icon
import com.bond.mail.ui.theme.BondMenuEntry
import com.bond.mail.ui.theme.BondPopupMenu

/** Compact named tools sit with the document header, rather than floating over the message. */
@Composable
internal fun TabletMailToolButton(
    icon: ImageVector, label: String, modifier: Modifier = Modifier,
    enabled: Boolean = true, prominent: Boolean = false, iconOnly: Boolean = false,
    destructive: Boolean = false, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val foreground = when { !enabled -> colors.onSurface.copy(alpha = .38f)
        destructive -> colors.error; prominent -> colors.onPrimary; else -> colors.onSurface }
    Surface(onClick = onClick, enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) { contentDescription = label },
        shape = RoundedCornerShape(14.dp),
        color = if (prominent) colors.primary.copy(alpha = if (enabled) 1f else .38f) else Color.Transparent,
        contentColor = foreground,
        border = if (prominent || iconOnly) null else BorderStroke(1.dp, colors.outlineVariant.copy(alpha = .55f)),
    ) {
        Row(Modifier.padding(horizontal = if (iconOnly) 12.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Icon(icon, null, Modifier.size(if (iconOnly) 24.dp else 20.dp))
            if (!iconOnly) Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

internal enum class TabletConditionalTool { VERIFICATION, ORIGINAL, RESET }

/** New arrivals grow leftward; unrelated recompositions never reorder existing tools. */
@Composable
internal fun rememberTabletConditionalToolOrder(
    messageKey: Any, verification: Boolean, original: Boolean, reset: Boolean,
): List<TabletConditionalTool> {
    var previous by remember(messageKey) { mutableStateOf(emptyList<TabletConditionalTool>()) }
    val active = buildList {
        if (verification) add(TabletConditionalTool.VERIFICATION)
        if (original) add(TabletConditionalTool.ORIGINAL)
        if (reset) add(TabletConditionalTool.RESET)
    }
    val next = active.filterNot { it in previous } + previous.filter { it in active }
    SideEffect { if (previous != next) previous = next }
    return next
}

@Composable
internal fun TabletReaderTools(
    translation: InlineMailTranslationState,
    enabled: Boolean,
    readingEntries: List<BondMenuEntry>,
    onTranslationOptions: () -> Unit,
    verificationAction: (@Composable () -> Unit)? = null,
    resetAction: (@Composable () -> Unit)? = null,
    inline: Boolean = false,
    showCommon: Boolean = true,
    showConditional: Boolean = true,
    conditionalOrder: List<TabletConditionalTool>? = null,
) {
    var readingOpen by remember { mutableStateOf(false) }
    val order = conditionalOrder ?: rememberTabletConditionalToolOrder(translation,
        verificationAction != null, translation.displayed != null && !translation.busy, resetAction != null)
    val buttons: @Composable () -> Unit = {
        if (showConditional) {
            order.forEach { tool -> key(tool) {
                when (tool) {
                    TabletConditionalTool.VERIFICATION -> verificationAction?.invoke()
                    TabletConditionalTool.ORIGINAL -> TabletMailToolButton(Icons.Default.Restore,
                        tr("translation_original"), iconOnly = true, onClick = { translation.showOriginal = true })
                    TabletConditionalTool.RESET -> resetAction?.invoke()
                }
            } }
        }
        if (showCommon) {
            BondPopupMenu(readingOpen, { readingOpen = false }, readingEntries.map { entry ->
                BondMenuEntry(entry.text, { readingOpen = false; entry.onClick() }, entry.icon,
                    entry.leadingContent, entry.selected, entry.destructive)
            }) {
                TabletMailToolButton(Icons.Default.Tune, tr("tablet_reading_tools"), iconOnly = true, onClick = { readingOpen = true })
            }
            TabletMailToolButton(Icons.Default.Language, tr("tablet_translation_options"), iconOnly = true,
                enabled = !translation.busy, onClick = onTranslationOptions)
            TabletMailToolButton(if (translation.busy) Icons.Default.Close else Icons.Default.Translate,
                tr(when { translation.busy -> "cancel_translation"
                    translation.result != null && translation.showOriginal -> "view_translation"
                    else -> "translate_body" }), iconOnly = true,
                enabled = enabled || translation.busy, onClick = translation::translateOrCancel)

        }
    }
    if (inline) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { buttons() }
        return
    }
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(4.dp)) { buttons() }
        if (translation.busy && showCommon) {
            Text(tr("translation_working") + " ${translation.progress.first}/${translation.progress.second}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

/** The shared phone dock floats over the document at the reading pane's trailing edge. */
@Composable
internal fun TabletReaderActionBar(
    onReply: () -> Unit, onForward: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
        com.bond.mail.ui.theme.AppBottomDock(
            selectedTab = 0, onSelectTab = {}, onCompose = {}, readerMode = true,
            readerActions = com.bond.mail.ui.theme.ReaderDockActions("pad-reader", onReply, onForward, onShare, onDelete),
            visualProgress = 1f, maxDockWidth = 360.dp,
        )
    }
}
