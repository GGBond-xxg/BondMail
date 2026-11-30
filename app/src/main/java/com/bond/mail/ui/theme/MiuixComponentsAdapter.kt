package com.bond.mail.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.squircleClip

@Composable
fun MiuixSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        content = content,
    )
}

@Composable
fun MiuixSectionTitle(text: String) {
    SmallTitle(
        text = text,
        insideMargin = PaddingValues(start = 16.dp, top = 12.dp, bottom = 2.dp),
    )
}

@Composable
fun MiuixDropdownSetting(
    title: String,
    summary: String? = null,
    labels: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (index: Int, centerInWindow: Offset) -> Unit,
) {
    if (labels.isEmpty()) return
    var anchorCenter by remember { mutableStateOf(Offset.Zero) }
    var pendingSelection by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    LaunchedEffect(pendingSelection) {
        val (index, origin) = pendingSelection ?: return@LaunchedEffect
        // Let the native menu handle dismissal before replacing the root theme.
        withFrameNanos { }
        pendingSelection = null
        onSelectedIndexChange(index, origin)
    }
    top.yukonga.miuix.kmp.preference.WindowDropdownPreference(
        items = labels,
        selectedIndex = selectedIndex.coerceIn(labels.indices),
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth().onGloballyPositioned { anchorCenter = it.boundsInWindow().center },
        onSelectedIndexChange = { if (it != selectedIndex) pendingSelection = it to anchorCenter },
    )
}

@Composable
fun MiuixPermissionSetting(
    icon: ImageVector,
    title: String,
    summary: String,
    status: String,
    actionRequired: Boolean,
    onClick: () -> Unit,
) {
    BasicComponent(
        title = title,
        summary = summary,
        startAction = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(end = 14.dp).size(24.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        endActions = {
            Text(
                text = status,
                modifier = Modifier.padding(end = 8.dp),
                color = if (actionRequired) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantActions
                },
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                fontWeight = FontWeight.Medium,
            )
        },
        onClick = if (actionRequired) onClick else null,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun MiuixSwitchSetting(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchPreference(
        checked = checked,
        onCheckedChange = onCheckedChange,
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun MiuixActionSetting(
    icon: ImageVector,
    title: String,
    summary: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
) {
    // Reset the MIUIX pressed overlay before navigation pauses the outgoing screen.
    val pressResetter = com.bond.mail.ui.motion.rememberBondPressResetter()
    androidx.compose.runtime.key(pressResetter.epoch) {
        ArrowPreference(
            title = title,
            summary = summary,
            startAction = {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.padding(end = 14.dp).size(24.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                    if (showDot) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(androidx.compose.material3.MaterialTheme.colorScheme.error),
                        )
                    }
                }
            },
            onClick = { pressResetter.resetThen(onClick) },
            // ArrowPreference draws its pressed overlay across its full bounds. Clip that overlay here so
            // action rows inside larger cards use the same rounded feedback as a standalone setting.
            modifier = Modifier
                .fillMaxWidth()
                .squircleClip(20.dp),
        )
    }
}

@Composable
fun MiuixSettingsDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}
