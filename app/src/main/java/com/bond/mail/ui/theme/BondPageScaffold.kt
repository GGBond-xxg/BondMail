package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.motion.rememberChromeScrollConnection
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

/**
 * Keep the scroll viewport behind the chrome. Apply [content]'s padding inside
 * the scroll container (LazyColumn.contentPadding or after verticalScroll).
 * Only the body is recorded: recording the chrome in its own source causes feedback.
 */
@Composable
fun BondPageScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val chromeEffects = LocalTopChromeEffects.current
    var chromeVisible by remember { mutableStateOf(true) }
    val scrollConnection = rememberChromeScrollConnection(chromeVisible) { chromeVisible = it }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.bondSurfaces.page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            BondTopChrome(chromeVisible, backdrop.takeIf { chromeEffects }, content = topBar)
        },
        bottomBar = bottomBar,
    ) { padding ->
        CompositionLocalProvider(LocalGlassBackdrop provides null) {
            Box(Modifier.fillMaxSize().nestedScroll(scrollConnection)
                .then(if (chromeEffects) Modifier.layerBackdrop(backdrop).background(MaterialTheme.bondSurfaces.page) else Modifier)) {
                content(padding)
            }
        }
    }
}
