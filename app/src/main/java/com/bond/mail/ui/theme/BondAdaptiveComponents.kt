package com.bond.mail.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.LocalJsonStrings
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.window.WindowDialog as MiuixWindowDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.utils.SinkFeedback
import androidx.compose.foundation.indication
import kotlinx.coroutines.delay

/** Shared secondary-screen top bar that follows the selected UI system. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BondTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.bondSurfaces.chrome,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassTopAppBar(title, modifier, navigationIcon, actions)
        UiStyle.MATERIAL3 -> TopAppBar(
            title = { Text(title, modifier = Modifier.offset(x = (-8).dp), color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = containerColor,
                scrolledContainerColor = MaterialTheme.bondSurfaces.chrome,
            ),
        )

        UiStyle.MIUIX -> Row(
            modifier.fillMaxWidth().background(if (LocalTopChromeBackdropActive.current) Color.Transparent else containerColor).statusBarsPadding()
                .height(64.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { navigationIcon() }
            Text(title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            actions()
        }
    }
}

/** Icon actions use MIUIX's elastic press response instead of Material ripple. */
@Composable
fun BondIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassIconButton(onClick, modifier, enabled, content)
        UiStyle.MATERIAL3 -> IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )

        UiStyle.MIUIX -> MiuixIconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            content = content,
        )
    }
}

/** One entry in a themed anchored popup menu. */
class BondMenuEntry(
    val text: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val leadingContent: (@Composable () -> Unit)? = null,
    val selected: Boolean = false,
    val destructive: Boolean = false,
)

/**
 * Anchored popup menu. Material keeps DropdownMenu; MIUIX uses its smooth floating surface,
 * sink press response and haptics instead of Material ripple.
 */
@Composable
fun BondPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<BondMenuEntry>,
    modifier: Modifier = Modifier,
    anchor: @Composable () -> Unit,
) {
    var anchorHeight by remember { mutableStateOf(0) }
    val uiStyle = LocalUiStyle.current
    Box(modifier = modifier.onSizeChanged { anchorHeight = it.height }) {
        anchor()
        when (uiStyle) {
            UiStyle.LIQUID_GLASS -> GlassPopup(expanded, onDismissRequest, entries, anchorHeight)
            UiStyle.MATERIAL3 -> DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
            ) {
                entries.forEach { entry ->
                    DropdownMenuItem(
                        text = { Text(entry.text) },
                        leadingIcon = entry.leadingContent ?: entry.icon?.let { icon ->
                            ({ androidx.compose.material3.Icon(icon, contentDescription = null) })
                        },
                        trailingIcon = if (entry.selected) {
                            ({
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Check,
                                    contentDescription = null,
                                )
                            })
                        } else {
                            null
                        },
                        onClick = entry.onClick,
                    )
                }
            }

            UiStyle.MIUIX -> top.yukonga.miuix.kmp.window.WindowListPopup(
                show = expanded,
                onDismissRequest = onDismissRequest,
                alignment = top.yukonga.miuix.kmp.basic.PopupPositionProvider.Align.End,
            ) {
                top.yukonga.miuix.kmp.basic.ListPopupColumn {
                    entries.forEachIndexed { index, entry ->
                        val foreground = if (entry.destructive) MiuixTheme.colorScheme.error
                            else MiuixTheme.colorScheme.onSurfaceContainer
                        top.yukonga.miuix.kmp.basic.DropdownImpl(
                            item = top.yukonga.miuix.kmp.basic.DropdownItem(
                                text = entry.text,
                                selected = entry.selected,
                                icon = if (entry.icon != null || entry.leadingContent != null) ({ iconModifier ->
                                    Box(iconModifier) {
                                        entry.leadingContent?.invoke() ?: entry.icon?.let {
                                            androidx.compose.material3.Icon(it, null, tint = foreground)
                                        }
                                    }
                                }) else null,
                            ),
                            optionSize = entries.size,
                            index = index,
                            isSelected = entry.selected,
                            dropdownColors = top.yukonga.miuix.kmp.basic.DropdownDefaults.dropdownColors(
                                contentColor = foreground,
                            ),
                            onSelectedIndexChange = {
                                onDismissRequest()
                                entry.onClick()
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Text-only actions used by sheets and confirmation dialogs. */
internal val LocalBondDialogAction = staticCompositionLocalOf { false }

/**
 * Keeps three dialog actions on one even row while their natural widths fit. If translated labels
 * or the user's font scale make that unsafe, all actions switch to a predictable full-width stack
 * instead of letting AlertDialog wrap one button onto a seemingly random row.
 */
@Composable
private fun BondThreeActionLayout(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    third: @Composable () -> Unit,
    horizontalSpacing: Dp,
    verticalSpacing: Dp,
) {
    BondAdaptiveActionRow(horizontalSpacing = horizontalSpacing, verticalSpacing = verticalSpacing) {
        Box(contentAlignment = Alignment.Center) { first() }
        Box(contentAlignment = Alignment.Center) { second() }
        Box(contentAlignment = Alignment.Center) { third() }
    }
}

/** Keep actions on equal-width slots only while every complete label fits. */
@Composable
internal fun BondAdaptiveActionRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    Layout(modifier = modifier.fillMaxWidth(), content = content) { measurables, constraints ->
        val horizontalGap = horizontalSpacing.roundToPx()
        val verticalGap = verticalSpacing.roundToPx()
        val availableWidth = constraints.maxWidth
        val count = measurables.size.coerceAtLeast(1)
        val rowContentWidth = (availableWidth - horizontalGap * (count - 1)).coerceAtLeast(0)
        val slotWidth = rowContentWidth / count
        val naturalWidths = measurables.map { measurable ->
            measurable.maxIntrinsicWidth(Constraints.Infinity)
        }
        val canStayHorizontal = constraints.hasBoundedWidth &&
            slotWidth > 0 &&
            naturalWidths.all { width -> width <= slotWidth }

        if (canStayHorizontal) {
            val childConstraints = Constraints(
                minWidth = slotWidth,
                maxWidth = slotWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )
            val placeables = measurables.map { it.measure(childConstraints) }
            val measuredHeight = placeables.maxOfOrNull { it.height } ?: 0
            val layoutHeight = constraints.constrainHeight(measuredHeight)
            layout(constraints.constrainWidth(availableWidth), layoutHeight) {
                var x = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(x, (layoutHeight - placeable.height) / 2)
                    x += slotWidth + horizontalGap
                }
            }
        } else {
            val preferredStackWidth = if (constraints.hasBoundedWidth) {
                availableWidth
            } else {
                naturalWidths.maxOrNull() ?: constraints.minWidth
            }
            val childWidth = constraints.constrainWidth(preferredStackWidth)
            val childConstraints = Constraints(
                minWidth = childWidth,
                maxWidth = childWidth,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )
            val placeables = measurables.map { it.measure(childConstraints) }
            val measuredHeight = placeables.sumOf { it.height } +
                verticalGap * (placeables.size - 1).coerceAtLeast(0)
            val layoutHeight = constraints.constrainHeight(measuredHeight)
            layout(childWidth, layoutHeight) {
                var y = 0
                placeables.forEach { placeable ->
                    placeable.placeRelative(0, y)
                    y += placeable.height + verticalGap
                }
            }
        }
    }
}

@Composable
fun BondTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    destructive: Boolean = false,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassButton(
            onClick, modifier.bondDialogActionSize(),
            enabled, primary = primary, destructive = destructive,
        ) { Text(text, style = MaterialTheme.typography.labelLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        UiStyle.MATERIAL3 -> TextButton(
            onClick = onClick,
            modifier = modifier.bondDialogActionSize(),
            enabled = enabled,
        ) {
            Text(
                text = text,
                color = if (destructive) MaterialTheme.colorScheme.error else Color.Unspecified,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }

        UiStyle.MIUIX -> MiuixTextButton(
            text = text,
            onClick = onClick,
            modifier = modifier.bondDialogActionSize(),
            enabled = enabled,
            colors = if (destructive) {
                top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors(
                    color = MaterialTheme.colorScheme.errorContainer,
                    disabledColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = MaterialTheme.colorScheme.onErrorContainer,
                    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (primary) {
                top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary()
            } else {
                top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColors()
            },
        )
    }
}

/**
 * Form input adapter. MIUIX uses its filled smooth-corner field and places help/error copy below
 * the field; Material keeps the standard outlined field behavior.
 */
@Composable
fun BondTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    cornerRadius: Dp = 18.dp,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassTextField(value, onValueChange, label, modifier, placeholder, supportingText,
            enabled, readOnly, isError, singleLine, minLines, maxLines, keyboardOptions, keyboardActions,
            visualTransformation, leadingIcon, trailingIcon)
        UiStyle.MATERIAL3 -> OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = { Text(label) },
            placeholder = placeholder?.let { hint -> ({ Text(hint) }) },
            supportingText = supportingText?.let { help -> ({ Text(help) }) },
            enabled = enabled,
            readOnly = readOnly,
            isError = isError,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius),
        )

        UiStyle.MIUIX -> {
            val normalizedFieldModifier: (Modifier) -> Modifier = { base ->
                if (singleLine) base.heightIn(min = 64.dp) else base
            }
            val field: @Composable (Modifier) -> Unit = { fieldModifier ->
                MiuixTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = normalizedFieldModifier(fieldModifier),
                insideMargin = DpSize(16.dp, if (singleLine) 14.dp else 16.dp),
                cornerRadius = cornerRadius,
                label = if (value.isEmpty() && placeholder != null) placeholder else label,
                colors = top.yukonga.miuix.kmp.basic.TextFieldDefaults.textFieldColors(
                backgroundColor = MiuixTheme.colorScheme.secondaryContainer,
                labelColor = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.onSecondaryContainer
                },
                borderColor = if (isError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.primary
                },
                ),
                enabled = enabled,
                readOnly = readOnly,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                visualTransformation = visualTransformation,
                )
            }
            if (supportingText == null) {
                field(modifier)
            } else {
                Column(modifier = modifier) {
                    field(Modifier.fillMaxWidth())
                    MiuixText(
                        text = supportingText,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
                        color = if (isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MiuixTheme.colorScheme.onSurfaceVariantSummary
                        },
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
        }
    }
}

/** Search input used by the expanding mail-search overlay. */
@Composable
fun BondSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS, UiStyle.MATERIAL3 -> TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            singleLine = true,
            placeholder = { Text(placeholder) },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )

        UiStyle.MIUIX -> top.yukonga.miuix.kmp.basic.InputField(
            query = value,
            onQueryChange = onValueChange,
            onSearch = {},
            expanded = true,
            onExpandedChange = {},
            modifier = modifier,
            label = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
        )
    }
}

/** AlertDialog-compatible slots; use BondDialogHost at the caller's visibility boundary. */
@Composable
fun BondAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    neutralButton: @Composable (() -> Unit)? = null,
    equalWidthActions: Boolean = false,
) {
    when (LocalUiStyle.current) {
        UiStyle.LIQUID_GLASS -> GlassAlertDialog(onDismissRequest, title, text, confirmButton, dismissButton, neutralButton, equalWidthActions)
        UiStyle.MATERIAL3 -> {
            val materialDismissButton = dismissButton
            val materialNeutralButton = neutralButton
            val pairedActions = equalWidthActions && materialDismissButton != null && materialNeutralButton == null
            val hasThreeActions = materialDismissButton != null && materialNeutralButton != null
            AlertDialog(
                onDismissRequest = onDismissRequest,
                title = title,
                text = text,
                confirmButton = if (pairedActions) {
                    ({ BondEqualDialogActions({ materialDismissButton?.invoke() }, confirmButton) })
                } else if (hasThreeActions) {
                    ({
                        BondThreeActionLayout(
                            first = { materialDismissButton?.invoke() },
                            second = { materialNeutralButton?.invoke() },
                            third = confirmButton,
                            horizontalSpacing = 4.dp,
                            verticalSpacing = 4.dp,
                        )
                    })
                } else {
                    confirmButton
                },
                dismissButton = if (hasThreeActions || pairedActions) {
                    null
                } else if (materialDismissButton != null || materialNeutralButton != null) {
                    ({
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            materialDismissButton?.invoke()
                            materialNeutralButton?.invoke()
                        }
                    })
                } else {
                    null
                },
            )
        }

        UiStyle.MIUIX -> {
            val visibility = LocalBondDialogVisibility.current
            val jsonStrings = LocalJsonStrings.current
            MiuixWindowDialog(
                show = visibility?.visible ?: true,
                onDismissRequest = onDismissRequest,
                onDismissFinished = visibility?.onDismissFinished,
            ) {
                CompositionLocalProvider(
                    LocalJsonStrings provides jsonStrings,
                    LocalContentColor provides MiuixTheme.colorScheme.onSurface,
                    androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(
                        color = MiuixTheme.colorScheme.onSurface,
                    ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(
                                androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.titleLarge.copy(
                                    color = MiuixTheme.colorScheme.onSurface,
                                ),
                            ) {
                                title()
                            }
                        }
                        // Measure actions first so a scrollable form cannot push them below the IME.
                        if (text != null) Box(Modifier.weight(1f, fill = false)) { text() }
                        Spacer(Modifier.height(2.dp))
                        if (dismissButton != null && neutralButton != null) {
                            BondThreeActionLayout(
                                first = {
                                    CompositionLocalProvider(LocalBondDialogAction provides true) {
                                        dismissButton()
                                    }
                                },
                                second = {
                                    CompositionLocalProvider(LocalBondDialogAction provides true) {
                                        neutralButton()
                                    }
                                },
                                third = {
                                    CompositionLocalProvider(LocalBondDialogAction provides true) {
                                        confirmButton()
                                    }
                                },
                                horizontalSpacing = 10.dp,
                                verticalSpacing = 10.dp,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (dismissButton != null) {
                                    Row(Modifier.weight(1f)) {
                                        CompositionLocalProvider(LocalBondDialogAction provides true) {
                                            dismissButton()
                                        }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    CompositionLocalProvider(LocalBondDialogAction provides true) {
                                        confirmButton()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Keep paired form actions equal across all theme adapters. */
@Composable
internal fun BondEqualDialogActions(dismiss: @Composable () -> Unit, confirm: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBondDialogAction provides true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { dismiss() }
            Box(Modifier.weight(1f)) { confirm() }
        }
    }
}
