package com.bond.mail.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.motion.bondMotionEnabled

@Composable
internal fun BondCircularProgressIndicator(modifier: Modifier = Modifier,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.primary, strokeWidth: Dp = 4.dp,
    spinning: Boolean = true, progress: Float = 1f) {
    val motion = bondMotionEnabled()
    val bounded = progress.coerceIn(0f, 1f)
    val indicator = modifier.size(24.dp)
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> com.bond.mail.ui.components.GlassActivityIndicator(
            modifier = indicator, spinning = spinning, pullProgress = bounded, color = color,
        )
        UiStyle.MIUIX -> {
            if (spinning && motion) top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator(
                modifier = indicator.progressSemantics(), color = color,
            ) else top.yukonga.miuix.kmp.basic.CircularProgressIndicator(
                modifier = indicator, strokeWidth = 2.dp,
                progress = if (spinning) .75f else bounded,
                colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = color),
            )
        }
        UiStyle.MATERIAL3 -> {
            if (spinning && motion) androidx.compose.material3.CircularProgressIndicator(
                modifier = indicator, color = color, strokeWidth = strokeWidth, trackColor = Color.Transparent,
            ) else androidx.compose.material3.CircularProgressIndicator(
                progress = { if (spinning) .75f else bounded }, modifier = indicator,
                color = color, strokeWidth = strokeWidth, trackColor = Color.Transparent,
            )
        }
    }
}

@Composable
internal fun BondLinearProgressIndicator(modifier: Modifier = Modifier) {
    if (LocalUiStyle.current == UiStyle.MIUIX) top.yukonga.miuix.kmp.basic.LinearProgressIndicator(
        modifier = modifier, progress = if (bondMotionEnabled()) null else .75f,
    ) else androidx.compose.material3.LinearProgressIndicator(modifier = modifier)
}

@Composable
internal fun BondLinearProgressIndicator(progress: Float, modifier: Modifier = Modifier) {
    val bounded = progress.coerceIn(0f, 1f)
    if (LocalUiStyle.current == UiStyle.MIUIX) top.yukonga.miuix.kmp.basic.LinearProgressIndicator(
        modifier = modifier, progress = bounded,
    ) else androidx.compose.material3.LinearProgressIndicator(progress = { bounded }, modifier = modifier)
}

@Composable
internal fun BondRadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (LocalUiStyle.current == UiStyle.MIUIX) top.yukonga.miuix.kmp.basic.RadioButton(selected, onClick, modifier, enabled = enabled)
    else androidx.compose.material3.RadioButton(selected, onClick, modifier, enabled = enabled)
}

@Composable
internal fun BondCheckbox(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    if (LocalUiStyle.current == UiStyle.MIUIX) top.yukonga.miuix.kmp.basic.Checkbox(
        state = androidx.compose.ui.state.ToggleableState(checked),
        onClick = onCheckedChange?.let { { it(!checked) } }, modifier = modifier, enabled = enabled,
    ) else androidx.compose.material3.Checkbox(checked, onCheckedChange, modifier, enabled = enabled)
}
