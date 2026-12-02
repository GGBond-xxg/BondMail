package com.bond.mail.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** Shared main/reader dock geometry. See docs/BOTTOM_DOCK_SPEC.md. */
internal object BottomDockDefaults {
    val MaxWidth = 324.dp // 300dp visible controls + 12dp outer padding on each side.
    val Height = 52.dp
    val ItemHeight = 48.dp
    val IndicatorHeight = 40.dp // 6dp visual breathing room inside the 52dp capsule.
    val IndicatorHorizontalInset = 6.dp
    val PressHeight = 44.dp // 2dp larger on every side than the selected capsule.
    val PressHorizontalInset = 4.dp
    val IndicatorItemInset = (ItemHeight - IndicatorHeight) / 2
    val VerticalInset = (Height - ItemHeight) / 2
    // Keep a compact gap above the system bar without hugging the edge when it is hidden.
    val BottomSpacing: Dp
        @Composable get() = when {
            WindowInsets.navigationBars.getBottom(LocalDensity.current) == 0 -> 20.dp
            WindowInsets.tappableElement.getBottom(LocalDensity.current) > 0 -> 8.dp
            else -> 2.dp // Gesture handle: match the compact clearance of native File Manager.
        }
    val AuxiliarySize = 48.dp
    val AuxiliaryEndPadding = 12.dp + (Height - AuxiliarySize) / 2
    val OuterPadding: PaddingValues
        @Composable get() = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = BottomSpacing)
}

/** Preserve the native MIUIX capsule height; every theme uses icon-only navigation. */
@androidx.compose.runtime.Composable
internal fun bottomDockHeight(): Dp = if (LocalUiStyle.current == com.bond.mail.data.settings.UiStyle.MIUIX) {
    54.dp
} else BottomDockDefaults.Height

/** Apply to a bottom-centered Box/Row; its end-aligned action shares the dock button's axis. */
@androidx.compose.runtime.Composable
internal fun Modifier.bottomDockAuxiliaryBounds(bottom: Dp): Modifier =
    widthIn(max = BottomDockDefaults.MaxWidth).fillMaxWidth().navigationBarsPadding()
        .padding(start = 12.dp, end = 12.dp + (bottomDockHeight() - BottomDockDefaults.AuxiliarySize) / 2, bottom = bottom)

/** Repositions without remeasurement, while notifying coordinate-dependent glass consumers. */
internal fun Modifier.bottomDockOffset(verticalOffset: Dp): Modifier =
    offset { IntOffset(0, verticalOffset.roundToPx()) }
