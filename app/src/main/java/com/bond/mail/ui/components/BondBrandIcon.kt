package com.bond.mail.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bond.mail.R
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.theme.LocalUiStyle

/** Transparent foreground branding with compact bounds and theme tint in M3. */
@Composable
internal fun BondBrandIcon(modifier: Modifier = Modifier, size: Dp = 28.dp, glassIconSize: Dp = size) {
    val glass = LocalUiStyle.current == UiStyle.LIQUID_GLASS
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.bondmail_brand_foreground),
            contentDescription = null,
            modifier = Modifier.size(if (glass) glassIconSize else size),
            colorFilter = if (LocalUiStyle.current == UiStyle.MATERIAL3) {
                ColorFilter.tint(MaterialTheme.colorScheme.primary)
            } else null,
        )
    }
}
