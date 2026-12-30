package com.bond.mail.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bond.mail.data.db.AccountEntity
import com.bond.mail.ui.theme.BondMenuEntry
import com.bond.mail.ui.theme.BondPopupMenu
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.BondIcon as Icon
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.bondSurfaces

/** Window dimensions, rather than the physical device, also support tablet split-screen. */
internal data class TabletWindowLayout(val useRail: Boolean, val twoPane: Boolean) {
    companion object {
        fun calculate(widthDp: Float, heightDp: Float) = TabletWindowLayout(
            useRail = widthDp >= 600f && heightDp >= 480f,
            twoPane = widthDp >= 1000f && heightDp >= 480f,
        )
    }
}

internal val LocalTabletLayout = staticCompositionLocalOf { false }

/** Native subject measurement and the HTML viewport must share the reader pane's width. */
internal val LocalMailViewportWidthPx = staticCompositionLocalOf<Int?> { null }

/** App-owned adaptive chrome, using the same semantic palette as the existing theme adapters. */
@Composable
internal fun TabletNavigationRail(
    selectedTab: Int,
    accounts: List<AccountEntity>,
    selectedAccountId: String?,
    onSelectAccount: (String?) -> Unit,
    onAddAccount: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onCompose: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.colorScheme
    val icons = when (LocalUiStyle.current) {
        UiStyle.MIUIX -> com.bond.mail.ui.theme.MiuixDockIcons.Main
        UiStyle.LIQUID_GLASS -> listOf(com.bond.mail.ui.theme.GlassIcons.Mail,
            com.bond.mail.ui.theme.GlassIcons.People, com.bond.mail.ui.theme.GlassIcons.Settings)
        else -> listOf(Icons.Default.Email, Icons.Default.Contacts, Icons.Default.Settings)
    }
    val composeIcon = when (LocalUiStyle.current) {
        UiStyle.MIUIX -> com.bond.mail.ui.theme.MiuixDockIcons.Compose
        UiStyle.LIQUID_GLASS -> com.bond.mail.ui.theme.GlassIcons.Compose
        else -> Icons.Default.Create
    }
    val labels = listOf(tr("mail"), tr("contacts"), tr("settings"))
    Column(
        modifier.width(96.dp).fillMaxHeight()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical))
            .padding(horizontal = 10.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TabletAccountSwitcher(accounts, selectedAccountId, onSelectAccount, onAddAccount, enabled)
        Column(Modifier.weight(1f).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEachIndexed { index, label ->
                if (index == 2) Spacer(Modifier.weight(1f))
                val selected = selectedTab == index
                Box(
                    Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(20.dp))
                            .background(if (selected) palette.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                            .selectable(selected, enabled = enabled, role = Role.Tab, onClick = { onSelectTab(index) })
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icons[index], null,
                            tint = if (selected) palette.onSecondaryContainer else palette.onSurfaceVariant)
                    }
                }
            }
        }
        Surface(
            onClick = onCompose,
            enabled = enabled,
            shape = RoundedCornerShape(20.dp),
            color = palette.primary,
            contentColor = palette.onPrimary,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(composeIcon, contentDescription = tr("compose_mail"))
            }
        }
    }
}

/** Account scope is separate from the selected feature tab, and always reachable on Pad. */
@Composable
private fun TabletAccountSwitcher(
    accounts: List<AccountEntity>, selectedAccountId: String?,
    onSelectAccount: (String?) -> Unit, onAddAccount: () -> Unit, enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val account = accounts.firstOrNull { it.id == selectedAccountId }
    val label = account?.displayName ?: tr("all_mailboxes")
    val description = tr("switch_mailbox") + ": " + (account?.email ?: label)
    BondPopupMenu(expanded, { expanded = false },
        entries = listOf(BondMenuEntry(tr("all_mailboxes"),
            onClick = { expanded = false; onSelectAccount(null) },
            leadingContent = { BondBrandIcon(size = 28.dp) },
            selected = selectedAccountId == null)) + accounts.map { item ->
            BondMenuEntry(item.displayName + "\n" + (item.displayEmail ?: item.email),
                onClick = { expanded = false; onSelectAccount(item.id) }, selected = item.id == selectedAccountId,
                leadingContent = { TabletAccountAvatar(item, 28.dp) })
        } + BondMenuEntry(tr("add_mailbox"), { expanded = false; onAddAccount() }, icon = Icons.Default.Add),
    ) {
        Surface(onClick = { expanded = true }, enabled = enabled,
            modifier = Modifier.size(56.dp).semantics { contentDescription = description },
            color = androidx.compose.ui.graphics.Color.Transparent, shape = RoundedCornerShape(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (account == null) BondBrandIcon(size = 40.dp) else TabletAccountAvatar(account, 40.dp)
                Box(Modifier.align(Alignment.BottomEnd).size(18.dp)
                    .background(MaterialTheme.bondSurfaces.page, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ExpandMore, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Match account settings, with an email initial when no custom avatar is configured. */
@Composable
private fun TabletAccountAvatar(account: AccountEntity, size: androidx.compose.ui.unit.Dp) {
    AccountAvatar(account.copy(displayName = account.email.trim()), size = size)
}

@Composable
internal fun TabletReaderPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(MaterialTheme.bondSurfaces.page).padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.MarkEmailRead, null, modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .35f))
        Spacer(Modifier.height(18.dp))
        Text(tr("tablet_select_mail"), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(tr("tablet_reader_hint"), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}
