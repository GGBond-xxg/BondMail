package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassFloatingActionButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Reply
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.symbol.toImageVector

internal val LocalMiuixBackdrop = staticCompositionLocalOf<Backdrop?> { null }
private val EmptyDockIcon = ImageVector.Builder("DockContentSlot", 25.dp, 25.dp, 25f, 25f).build()

/** Native 0.9.5 glass/drag physics, with persistent content slots for main ↔ reader morphing. */
@Composable
internal fun RowScope.MiuixDockNavigation(
    selectedTab: Int,
    labels: List<String>,
    indicatorAlpha: Float,
    enabled: Boolean,
    actions: List<(() -> Unit)?>,
    icon: @Composable (Int, Color) -> Unit,
) {
    val tint = MiuixTheme.colorScheme.onBackground
    val items = remember(labels) { labels.map { GlassNavigationItem(EmptyDockIcon, contentDescription = it) } }
    val indicator = GlassNavigationBarDefaults.indicatorColor()
    Box(Modifier.weight(1f)) {
        GlassNavigationBar(
            items = items,
            selectedIndex = selectedTab,
            onSelect = { if (enabled) actions[it]?.invoke() },
            backdrop = LocalMiuixBackdrop.current,
            defaultWindowInsetsPadding = false,
            height = bottomDockHeight(),
            indicatorColor = indicator.copy(alpha = indicator.alpha * indicatorAlpha),
        )
        // Only glyphs are overlaid. The native bar owns the single surface, selection
        // capsule and pointer handling; the overlay contributes no duplicate accessibility nodes.
        Row(Modifier.matchParentSize().padding(horizontal = 6.dp).clearAndSetSemantics { },
            verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { index ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    icon(index, tint)
                }
            }
        }
    }
}

@Composable
internal fun MiuixDockAction(onClick: () -> Unit, modifier: Modifier, fill: Color,
    foreground: Color, content: @Composable () -> Unit) {
    GlassFloatingActionButton(
        onClick = onClick, modifier = modifier,
        backdrop = LocalMiuixBackdrop.current,
        size = bottomDockHeight(),
        fill = fill,
        material = top.yukonga.miuix.kmp.glass.GlassFloatingActionButtonDefaults.material().copy(
            third = top.yukonga.miuix.kmp.material.GlassColorLayer(fill.copy(alpha = .92f),
                top.yukonga.miuix.kmp.material.GlassColorBlendMode.SrcOver),
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground, content = content)
    }
}

internal object MiuixDockIcons {
    val Main by lazy { listOf(MiuixIcons.Symbol.Email, MiuixIcons.Symbol.Contacts, MiuixIcons.Symbol.Settings).map { it.toImageVector() } }
    val Reader by lazy { listOf(MiuixIcons.Symbol.Reply, MiuixIcons.Symbol.Forward, MiuixIcons.Symbol.Share).map { it.toImageVector() } }
    val Compose by lazy { MiuixIcons.Symbol.Edit.toImageVector() }
    val Delete by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
}
