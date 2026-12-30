package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.motion.animateChromeOffset
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur

internal val LocalTopChromeBackdropActive = staticCompositionLocalOf { false }

/** Shared top chrome: measured slide distance, animation, glass source and opaque fallback. */
@Composable
fun BondTopChrome(
    visible: Boolean,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    immersiveOnTablet: Boolean = false,
    content: @Composable () -> Unit,
) {
    var heightPx by remember { mutableIntStateOf(0) }
    val height = with(LocalDensity.current) { heightPx.toDp() }
    val offset = animateChromeOffset(visible, -height, "top-chrome-slide")
    val glass = LocalUiStyle.current == UiStyle.LIQUID_GLASS && LocalGlassEffects.current
    val tablet = com.bond.mail.ui.components.LocalTabletLayout.current
    val glassChrome = glass && (!tablet || immersiveOnTablet)
    val miuix = !tablet && LocalUiStyle.current == UiStyle.MIUIX && LocalTopChromeEffects.current && backdrop != null
    val surface = MaterialTheme.bondSurfaces.chrome
    val lightSurface = surface.luminance() > .5f
    CompositionLocalProvider(LocalGlassBackdrop provides backdrop.takeIf { glass },
        LocalTopChromeBackdropActive provides miuix) {
        Box(
            modifier = modifier.fillMaxWidth().onSizeChanged { heightPx = it.height }
                .graphicsLayer { translationY = offset.toPx() },
        ) {
            // Fade only the backdrop, never the title or its buttons.
            Box(Modifier.matchParentSize().then(if (miuix) Modifier
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // Native light pages wash content out over a wider area; dark pages
                    // keep the compact edge so bright text cannot shine through the title.
                    val fadeLength = if (lightSurface) 56.dp else 12.dp
                    val fadeStart = (1f - fadeLength.toPx() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val mask = if (lightSurface) Brush.verticalGradient(
                        0f to Color.Black, fadeStart to Color.Black,
                        (fadeStart + (1f - fadeStart) * .45f) to Color.Black.copy(alpha = .9f),
                        1f to Color.Transparent,
                    ) else Brush.verticalGradient(0f to Color.Black, fadeStart to Color.Black,
                        1f to Color.Transparent)
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
                .drawBackdrop(backdrop!!, shape = { RectangleShape }, effects = { blur(20.dp.toPx()) },
                    highlight = null, shadow = null,
                    onDrawSurface = {
                        drawRect(Brush.verticalGradient(0f to surface.copy(alpha = .995f),
                            .5f to surface.copy(alpha = .985f), 1f to surface.copy(alpha = .96f)))
                    })
                else if (glassChrome) Modifier.glassSurface(backdrop, RectangleShape, chrome = true) else Modifier))
            Surface(color = if (glassChrome || miuix) Color.Transparent else surface, content = content)
        }
    }
}
