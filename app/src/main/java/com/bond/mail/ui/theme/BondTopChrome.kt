package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.motion.animateChromeOffset
import com.kyant.backdrop.Backdrop

/** Shared top chrome: measured slide distance, animation, glass source and opaque fallback. */
@Composable
fun BondTopChrome(
    visible: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var heightPx by remember { mutableIntStateOf(0) }
    val height = with(LocalDensity.current) { heightPx.toDp() }
    val offset = animateChromeOffset(visible, -height, "top-chrome-slide")
    val glass = LocalUiStyle.current == UiStyle.LIQUID_GLASS && LocalGlassEffects.current
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop.takeIf { glass }) {
        Surface(
            modifier = modifier.fillMaxWidth().onSizeChanged { heightPx = it.height }
                .graphicsLayer { translationY = offset.toPx() }
                .glassSurface(backdrop.takeIf { glass }, RectangleShape, chrome = true),
            color = if (glass) Color.Transparent else MaterialTheme.bondSurfaces.chrome,
            content = content,
        )
    }
}
