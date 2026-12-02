package com.bond.mail.ui.components

import com.bond.mail.ui.theme.BondCheckbox as Checkbox
import com.bond.mail.ui.theme.BondRadioButton as RadioButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.*
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.BondAlertDialog
import com.bond.mail.ui.theme.BondTextAction


@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, modifier = Modifier.weight(1f))
    }
}

@Composable
fun SenderIconDialog(sender: String, onDismiss: () -> Unit) {
    val store = MailPresentationStore.get(LocalContext.current)
    val values by store.values.collectAsState()
    var domainScope by remember(sender) { mutableStateOf(false) }
    val target = if (domainScope) SenderPresentationRules.domain(sender) else SenderPresentationRules.address(sender)
    val key = "icon:${if (domainScope) "domain" else "email"}:$target"
    var selected by remember(key) { mutableStateOf(values[key]) }
    BondAlertDialog(onDismissRequest = onDismiss,
        title = { Text(tr("sender_icon_title")) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Text(tr("sender_icon_scope"), style = MaterialTheme.typography.labelLarge)
                Choice(tr("sender_scope_email"), !domainScope) { domainScope = false }
                Choice(tr("sender_scope_domain"), domainScope) { domainScope = true }
                Text(target, style = MaterialTheme.typography.bodySmall)
                Text(tr("sender_icon_priority"), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp))
                HorizontalDivider()
                AvatarChoiceOptions(selected) { selected = it }
            }
        },
        confirmButton = { BondTextAction(text = tr("save"), enabled = AvatarChoice.isValid(selected), onClick = { store.set("icon", sender, domainScope, selected?.trim()?.ifBlank { null }); onDismiss() }) },
        dismissButton = { BondTextAction(text = tr("cancel"), onClick = onDismiss) })
}

@Composable
fun MailDisplayModeDialog(sender: String, mode: MailDisplayMode, onSelect: (MailDisplayMode) -> Unit, onDismiss: () -> Unit) {
    val store = MailPresentationStore.get(LocalContext.current)
    var selected by remember(sender, mode) { mutableStateOf(mode) }
    var rememberSender by remember(sender) { mutableStateOf(false) }
    BondAlertDialog(onDismissRequest = onDismiss,
        title = { Text(tr("mail_display_title")) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MailDisplayMode.entries.forEach { value ->
                        val active = selected == value
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                        ) {
                            Row(
                                Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) { selected = value }
                                    .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(tr("mail_display_${value.name.lowercase()}"),
                                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Text(tr("mail_display_${value.name.lowercase()}_description"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                RadioButton(selected = active, onClick = null, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().toggleable(rememberSender, role = Role.Checkbox) { rememberSender = it }
                    .heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Checkbox(checked = rememberSender, onCheckedChange = null, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("mail_display_remember"), style = MaterialTheme.typography.bodyMedium)
                        Text(sender, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                        store.set("display", sender, false, null)
                        onSelect(MailDisplayMode.AUTO)
                        onDismiss()
                    }.padding(horizontal = 8.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(tr("mail_display_reset"), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = { BondTextAction(text = tr("save"), onClick = {
            if (rememberSender) store.set("display", sender, false, selected.name.takeUnless { selected == MailDisplayMode.AUTO })
            onSelect(selected)
            onDismiss()
        }) },
        dismissButton = { BondTextAction(text = tr("cancel"), onClick = onDismiss) })
}
