package com.bond.mail.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

internal object M3BottomDockDefaults {
    val Gap = 10.dp
    const val SelectionMillis = 300
}

/** Miuix-style capsule and separate circular action, using the current M3 color scheme. */
@Composable
internal fun RowScope.M3BottomDockParts(
    selectedTab: Int,
    readerMode: Boolean,
    indicatorAlpha: Float,
    enabled: Boolean,
    actions: List<(() -> Unit)?>,
    trailingEnabled: Boolean,
    onTrailingClick: () -> Unit,
    motion: Boolean,
    tabIcon: @Composable (Int, Color) -> Unit,
    trailingIcon: @Composable (Color) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val actionInteraction = remember { MutableInteractionSource() }
    val border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = .38f))
    Surface(
        modifier = Modifier.weight(1f).height(BottomDockDefaults.Height),
        shape = RoundedCornerShape(50),
        color = palette.surfaceContainer, border = border,
        tonalElevation = 0.dp, shadowElevation = 0.dp,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = BottomDockDefaults.VerticalInset)) {
            val itemWidth = maxWidth / actions.size
            val targetX = itemWidth * selectedTab + BottomDockDefaults.IndicatorHorizontalInset
            val animatedX by animateDpAsState(targetX,
                tween(if (motion) M3BottomDockDefaults.SelectionMillis else 0, easing = FastOutSlowInEasing),
                label = "split-dock-selection")
            val indicatorX = if (motion) animatedX else targetX
            Surface(
                Modifier.offset { IntOffset(indicatorX.roundToPx(), BottomDockDefaults.IndicatorItemInset.roundToPx()) }
                    .width(itemWidth - BottomDockDefaults.IndicatorHorizontalInset * 2)
                    .height(BottomDockDefaults.IndicatorHeight).graphicsLayer { alpha = indicatorAlpha },
                shape = RoundedCornerShape(50), color = palette.primaryContainer,
                tonalElevation = 0.dp, shadowElevation = 0.dp,
            ) {}
            Row(Modifier.fillMaxWidth().then(if (readerMode) Modifier else Modifier.selectableGroup())) {
                actions.forEachIndexed { index, action ->
                    val navigationInteraction = remember { MutableInteractionSource() }
                    val mainTint by animateColorAsState(
                        if (selectedTab == index) palette.onPrimaryContainer else palette.onSurfaceVariant,
                        tween(if (motion) M3BottomDockDefaults.SelectionMillis else 0), label = "split-dock-icon")
                    Box(
                        Modifier.weight(1f).height(BottomDockDefaults.ItemHeight)
                            .clip(RoundedCornerShape(50))
                            .clickable(interactionSource = navigationInteraction, indication = ripple(),
                                enabled = enabled && action != null,
                                role = if (readerMode) Role.Button else Role.Tab,
                                onClick = { action?.invoke() })
                            .semantics { if (!readerMode) selected = selectedTab == index },
                        contentAlignment = Alignment.Center,
                    ) { tabIcon(index, lerp(palette.onSurfaceVariant, mainTint, indicatorAlpha)) }
                }
            }
        }
    }
    Surface(
        modifier = Modifier.size(BottomDockDefaults.Height),
        shape = RoundedCornerShape(50),
        color = lerp(palette.primary, palette.error, 1f - indicatorAlpha),
        tonalElevation = 0.dp, shadowElevation = 0.dp,
    ) {
        Box(Modifier.fillMaxSize().clickable(interactionSource = actionInteraction, indication = ripple(),
            enabled = trailingEnabled, role = Role.Button, onClick = onTrailingClick),
            contentAlignment = Alignment.Center) { trailingIcon(lerp(palette.onPrimary, palette.onError, 1f - indicatorAlpha)) }
    }
}

