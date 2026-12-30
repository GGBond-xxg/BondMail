package com.bond.mail.ui.screens

import com.bond.mail.ui.theme.BondDialogHost
import com.bond.mail.ui.theme.BondTopChrome
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.bond.mail.ui.theme.LocalGlassBackdrop
import com.bond.mail.ui.theme.LocalGlassEffects
import com.bond.mail.ui.theme.glassSurface
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.material.icons.filled.Settings

import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.AutoAwesome

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material.icons.filled.Add
import com.bond.mail.ui.components.TopActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import com.bond.mail.ui.theme.BondIcon as Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.bond.mail.ui.theme.BondFormAction as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.bond.mail.BuildConfig
import com.bond.mail.data.settings.MailDensity
import com.bond.mail.data.settings.PushAccessState
import com.bond.mail.data.settings.RemoteImagePolicy
import com.bond.mail.data.settings.ThemeColor
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.SettingsViewModel
import com.bond.mail.ui.i18n.SupportedLanguages
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.motion.BondMotionDuration
import com.bond.mail.ui.motion.BondMotionEasing
import com.bond.mail.ui.motion.BondStaggeredEntranceState
import com.bond.mail.ui.motion.LocalThemeRevealController
import com.bond.mail.ui.motion.ObserveLazyListChromeVisibility
import com.bond.mail.ui.motion.bondMotionEnabled
import com.bond.mail.ui.motion.bondStaggeredEntrance
import com.bond.mail.ui.motion.rememberBondPressInteraction
import com.bond.mail.ui.motion.rememberBondPressResetter
import com.bond.mail.ui.motion.rememberBondStaggeredEntranceState
import com.bond.mail.ui.theme.bondSurfaces
import com.bond.mail.ui.theme.BondSwitch
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.MiuixActionSetting
import com.bond.mail.ui.theme.MiuixDropdownSetting
import com.bond.mail.ui.theme.MiuixPermissionSetting
import com.bond.mail.ui.components.MainPageTopBar
import com.bond.mail.ui.components.GroupedContentColumn
import com.bond.mail.ui.components.GroupedContentScope
import com.bond.mail.ui.theme.MiuixSectionTitle
import com.bond.mail.ui.theme.MiuixSettingsCard
import com.bond.mail.ui.theme.MiuixSettingsDivider
import com.bond.mail.ui.theme.MiuixSwitchSetting

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    accountsContent: @Composable () -> Unit,
    onAddAccount: () -> Unit,
    notificationPermissionGranted: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onOpenBackgroundSettings: () -> Unit,
    onOpenPushSettings: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenVerificationRules: () -> Unit,
    onOpenGlassSettings: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenAbout: () -> Unit,
    chromeVisible: Boolean,
    onChromeVisibilityChanged: (Boolean) -> Unit,
    chromeControllerEnabled: Boolean = true,
    staggeredEntranceEnabled: Boolean = false,
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    var toolsOpen by remember { mutableStateOf(false) }
    var toolsTab by remember { mutableStateOf("tools_sync") }
    if (toolsOpen) com.bond.mail.ui.components.MailToolsDialog(initialTab = toolsTab) { toolsOpen = false }
    val bodyCacheLimit by viewModel.bodyCacheLimit.collectAsState()
    var bodyCacheLimitOpen by remember { mutableStateOf(false) }
    BondDialogHost(bodyCacheLimitOpen) {
        com.bond.mail.ui.components.BodyCacheLimitDialog(bodyCacheLimit,
            onSave = viewModel::saveBodyCacheLimit, onDismiss = { bodyCacheLimitOpen = false })
    }
    var translationSettingsOpen by remember { mutableStateOf(false) }
    BondDialogHost(translationSettingsOpen) {
        com.bond.mail.ui.components.TranslationSettingsDialog { translationSettingsOpen = false }
    }
    val downloadFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        viewModel.attachmentDownloadTreeUri(uri.toString())
    }
    val themeRevealController = LocalThemeRevealController.current
    val motionEnabled = bondMotionEnabled()
    val entranceState = rememberBondStaggeredEntranceState(
        enabled = motionEnabled && staggeredEntranceEnabled,
    )
    val listState = rememberLazyListState()
    val selectedDownloadFolderName by produceState<String?>(
        initialValue = null,
        key1 = settings.attachmentDownloadTreeUri,
        key2 = context,
    ) {
        val treeUri = settings.attachmentDownloadTreeUri.takeIf(String::isNotBlank)
        value = treeUri?.let { value ->
            // DocumentFile resolves the provider-backed display name through a ContentResolver
            // query. On Xiaomi devices the provider can be cold after memory cleanup, so doing
            // this while the lazy item first enters the viewport blocks the UI thread and causes
            // the first downward scroll to visibly hitch.
            withContext(Dispatchers.IO) {
                runCatching {
                    DocumentFile.fromTreeUri(context, Uri.parse(value))?.name
                }.getOrNull()
            }
        }
    }
    val listBottomContentPadding by animateDpAsState(
        targetValue = if (com.bond.mail.ui.components.LocalTabletLayout.current)
            24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else if (chromeVisible) 108.dp else 18.dp,
        animationSpec = tween(
            durationMillis = BondMotionDuration.ChromeReveal,
            easing = BondMotionEasing.Standard,
        ),
        label = "settings-list-bottom-content-padding",
    )
    ObserveLazyListChromeVisibility(
        listState = listState,
        visible = chromeVisible,
        onVisibilityChanged = onChromeVisibilityChanged,
        enabled = chromeControllerEnabled,
    )

    val settingsBackdrop = rememberLayerBackdrop()
    val glassEnabled = LocalUiStyle.current == UiStyle.LIQUID_GLASS && LocalGlassEffects.current
    val chromeBackdropEnabled = com.bond.mail.ui.theme.LocalTopChromeEffects.current
    val topChromeHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp

    Box(Modifier.fillMaxSize().background(MaterialTheme.bondSurfaces.page)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().then(if (chromeBackdropEnabled) Modifier.layerBackdrop(settingsBackdrop).background(MaterialTheme.bondSurfaces.page) else Modifier),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topChromeHeight + 6.dp,
                bottom = listBottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "mail-accounts-title") { SectionTitle(tr("mail_accounts")) }
            item(key = "mail-accounts") {
                SettingsGroup { item { accountsContent() } }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 1) {
                    SectionTitle(tr("language"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 2) {
                    SettingsGroup {
                        item {
                            DropdownSettingRow(
                                title = tr("language"),
                                options = SupportedLanguages.options.map { language ->
                                    language.code to tr(language.labelKey)
                                },
                                selected = settings.languageCode,
                                onSelect = viewModel::language,
                            )
                        }
                    }
                }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 3) {
                    SectionTitle(tr("appearance"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 4) {
                    SettingsGroup {
                        item {
                            DropdownSettingRow(
                                title = tr("ui_style"),
                                options = listOf(UiStyle.MIUIX, UiStyle.MATERIAL3, UiStyle.LIQUID_GLASS).map { style ->
                                    style to when (style) {
                                        UiStyle.MATERIAL3 -> tr("ui_style_material3")
                                        UiStyle.MIUIX -> tr("ui_style_miuix")
                                        UiStyle.LIQUID_GLASS -> tr("ui_style_liquid_glass")
                                    }
                                },
                                selected = settings.uiStyle,
                                onSelect = viewModel::uiStyle,
                            )
                        }

                        item {
                            DropdownSettingRow(
                                title = tr("list_density"),
                                options = MailDensity.entries.map { density ->
                                    density to when (density) {
                                        MailDensity.COMFORTABLE -> tr("comfortable")
                                        MailDensity.STANDARD -> tr("standard")
                                        MailDensity.COMPACT -> tr("compact")
                                    }
                                },
                                selected = settings.density,
                                onSelect = viewModel::density,
                            )
                        }

                        item {
                            DropdownSettingRow(
                                title = tr("theme_mode"),
                                options = ThemeMode.entries.map { mode ->
                                    mode to when (mode) {
                                        ThemeMode.SYSTEM -> tr("follow_system")
                                        ThemeMode.LIGHT -> tr("light")
                                        ThemeMode.DARK -> tr("dark")
                                    }
                                },
                                selected = settings.themeMode,
                                onSelect = viewModel::theme,
                                onSelectAt = { mode, origin ->
                                    if (mode != settings.themeMode) {
                                        themeRevealController?.switchTo(mode, origin, motionEnabled)
                                            ?: viewModel.theme(mode)
                                    }
                                },
                            )
                        }
                        if (settings.uiStyle == UiStyle.LIQUID_GLASS) {
                            item {
                                SettingsActionRow(Icons.Default.Settings, tr("glass_adjustments"), tr("glass_adjustments_summary"),
                                    onClick = onOpenGlassSettings)
                            }
                        }

                        item {
                            SettingsActionRow(Icons.Default.Settings, tr("widget_settings"), tr("widget_settings_summary"),
                                onClick = onOpenWidgets)
                        }
                        if (settings.uiStyle == UiStyle.MATERIAL3) {
                            item {
                                SwitchSettingRow(
                                    title = tr("dynamic_color"),
                                    subtitle = tr("dynamic_color_desc"),
                                    checked = settings.dynamicColor,
                                    onChecked = viewModel::dynamic,
                                )
                            }
                            if (!settings.dynamicColor) {
                                item {
                                    DropdownSettingRow(
                                        title = tr("theme_color"),
                                        options = ThemeColor.entries.map { color ->
                                            color to tr("theme_color_${color.name.lowercase()}")
                                        },
                                        selected = settings.themeColor,
                                        onSelect = viewModel::themeColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 5) {
                    SectionTitle(tr("settings_tools"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 6) {
                    SettingsGroup {
                        item {
                            DropdownSettingRow(
                                title = tr("sync_interval"),
                                options = listOf(1, 5, 10, 15).map { minutes ->
                                    minutes to tr("minutes_short", minutes.toString())
                                },
                                selected = settings.syncMinutes,
                                onSelect = viewModel::syncMinutes,
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Default.Cloud,
                                title = tr("push_settings_title"),
                                subtitle = when (settings.pushAccessState) {
                                    PushAccessState.MISSING -> tr("push_access_missing_short")
                                    PushAccessState.VERIFYING -> tr("push_access_verifying")
                                    PushAccessState.VERIFIED -> tr("push_access_verified_short")
                                    PushAccessState.REJECTED -> tr("push_access_rejected_short")
                                    PushAccessState.FAILED -> tr("push_access_failed_short")
                                },
                                onClick = onOpenPushSettings,
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Outlined.Build,
                                title = tr("mail_tools"),
                                subtitle = tr("mail_tools_summary"),
                                onClick = { toolsTab = "tools_sync"; toolsOpen = true },
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Outlined.Build,
                                title = tr("verification_rules"),
                                subtitle = tr("verification_rules_summary"),
                                onClick = onOpenVerificationRules,
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Outlined.Translate,
                                title = tr("translation_settings"),
                                subtitle = tr("translation_settings_summary"),
                                onClick = { translationSettingsOpen = true },
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Outlined.AutoAwesome,
                                title = tr("ai_settings"),
                                subtitle = tr("ai_settings_summary"),
                                onClick = onOpenAiSettings,
                            )
                        }
                    }
                }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 7) {
                    SectionTitle(tr("permissions"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 8) {
                    SettingsGroup {
                        item {
                            PermissionStatusRow(
                                icon = Icons.Default.Notifications,
                                title = tr("message_notifications"),
                                subtitle = tr("message_notifications_desc"),
                                granted = notificationPermissionGranted,
                                onAuthorize = onOpenNotificationSettings,
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Default.BatterySaver,
                                title = tr("background_run_settings"),
                                subtitle = tr("background_run_settings_note_short"),
                                onClick = onOpenBackgroundSettings,
                            )
                        }
                    }
                }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 9) {
                    SectionTitle(tr("privacy_security"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 10) {
                    SettingsGroup {
                        item {
                            DropdownSettingRow(
                                title = tr("remote_images"),
                                options = RemoteImagePolicy.entries.map { policy ->
                                    policy to when (policy) {
                                        RemoteImagePolicy.ALWAYS -> tr("always_load")
                                        RemoteImagePolicy.WIFI_ONLY -> tr("wifi_only")
                                        RemoteImagePolicy.NEVER -> tr("never_load")
                                    }
                                },
                                selected = settings.remoteImagePolicy,
                                onSelect = viewModel::remoteImages,
                            )
                        }

                        item {
                            SettingsActionRow(
                                icon = Icons.Default.Folder,
                                title = tr("attachment_download_folder"),
                                subtitle = selectedDownloadFolderName
                                    ?: tr("attachment_download_folder_not_selected"),
                                onClick = { downloadFolderPicker.launch(null) },
                            )
                        }
                    }
                }
            }

            item {
                StaggeredSettingsItem(entranceState, index = 11) {
                    SectionTitle(tr("storage_cache"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 12) {
                    SettingsGroup {
                        item {
                            SettingsActionRow(icon = Icons.Default.Folder,
                                title = tr("body_cache_limit"),
                                subtitle = tr("body_cache_limit_summary", bodyCacheLimit),
                                onClick = { bodyCacheLimitOpen = true })
                        }
                        item {
                            SettingsActionRow(icon = Icons.Outlined.Build,
                                title = tr("tools_storage"), subtitle = tr("storage_cache_summary"),
                                onClick = { toolsTab = "tools_storage"; toolsOpen = true })
                        }
                    }
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 13) {
                    SectionTitle(tr("about"))
                }
            }
            item {
                StaggeredSettingsItem(entranceState, index = 14) {
                    SettingsGroup {
                        item {
                            SettingsActionRow(
                                icon = Icons.Default.Info,
                                title = tr("about_bondmail"),
                                subtitle = tr("version_label", BuildConfig.VERSION_NAME),
                                onClick = onOpenAbout,
                            )
                        }
                    }
                }
            }
        }
        CompositionLocalProvider(LocalGlassBackdrop provides settingsBackdrop.takeIf { glassEnabled }) {
            BondTopChrome(
                visible = chromeVisible,
                backdrop = settingsBackdrop.takeIf { chromeBackdropEnabled },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    MainPageTopBar(title = tr("settings"), subtitle = if (com.bond.mail.ui.components.LocalTabletLayout.current)
                        tr("tablet_settings_subtitle") else null) {
                        TopActionButton(onClick = onAddAccount) {
                            Icon(Icons.Default.Add, contentDescription = tr("add_mailbox"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggeredSettingsItem(
    state: BondStaggeredEntranceState,
    index: Int,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bondStaggeredEntrance(state, index = index),
    ) {
        content()
    }
}

@Composable
private fun SectionTitle(text: String) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixSectionTitle(text)
        return
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp),
    )
}

@Composable
internal fun SettingsGroup(content: GroupedContentScope.() -> Unit) {
    val rows = GroupedContentScope().apply(content).rows
    val legacyContent: @Composable ColumnScope.() -> Unit = {
        rows.forEachIndexed { index, row ->
            if (index > 0) SettingsDivider()
            row()
        }
    }
    when (LocalUiStyle.current) {
        UiStyle.MIUIX -> MiuixSettingsCard(legacyContent)
        UiStyle.LIQUID_GLASS -> Surface(
            shape = RoundedCornerShape(26.dp), color = MaterialTheme.bondSurfaces.content,
        ) {
            Column(Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp), content = legacyContent)
        }
        UiStyle.MATERIAL3 -> GroupedContentColumn(rows, contentPadding = PaddingValues(12.dp))
    }
}

@Composable
private fun <T> DropdownSettingRow(
    title: String,
    subtitle: String? = null,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onSelectAt: ((T, Offset) -> Unit)? = null,
) {
    if (LocalUiStyle.current == UiStyle.LIQUID_GLASS) {
        com.bond.mail.ui.theme.GlassSettingDropdown(title, subtitle, options, selected, onSelect, onSelectAt)
        return
    }
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        MiuixDropdownSetting(
            title = title,
            summary = subtitle,
            labels = options.map { it.second },
            selectedIndex = selectedIndex,
            onSelectedIndexChange = { index, centerInWindow ->
                val value = options[index].first
                if (value != selected) {
                    onSelectAt?.invoke(value, centerInWindow) ?: onSelect(value)
                }
            },
        )
        return
    }
    var expanded by remember { mutableStateOf(false) }
    var popupMounted by remember { mutableStateOf(false) }
    var selectorCenterInWindow by remember { mutableStateOf(Offset.Unspecified) }
    var selectorSize by remember { mutableStateOf(IntSize.Zero) }
    var pendingSelection by remember { mutableStateOf<Pair<T, Offset>?>(null) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second.orEmpty()
    val density = LocalDensity.current

    LaunchedEffect(pendingSelection) {
        val (value, origin) = pendingSelection ?: return@LaunchedEffect
        // Draw the closed menu before a theme/style change repaints the root UI.
        withFrameNanos { }
        pendingSelection = null
        onSelectAt?.invoke(value, origin) ?: onSelect(value)
    }
    LaunchedEffect(expanded) {
        if (expanded) {
            popupMounted = true
        } else if (popupMounted) {
            delay(130L)
            popupMounted = false
        }
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = BondMotionDuration.EffectShort),
        label = "settings-dropdown-arrow",
    )

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .widthIn(min = 154.dp, max = 210.dp)
                     .onGloballyPositioned { coordinates ->
                         selectorCenterInWindow = coordinates.boundsInWindow().center
                         selectorSize = coordinates.size
                     },
        ) {
            Surface(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border =
                    BorderStroke(
                        1.dp,
                        if (expanded) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                color =
                    if (expanded) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                    },
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
                    )
                }
            }
            if (popupMounted) {
                val popupWidth = with(density) {
                    selectorSize.width.toDp().coerceIn(190.dp, 230.dp)
                }
                Popup(
                    alignment = Alignment.TopStart,
                    offset = IntOffset(
                        x = 0,
                        y = selectorSize.height + with(density) { 4.dp.roundToPx() },
                    ),
                    onDismissRequest = { expanded = false },
                    properties = PopupProperties(focusable = true),
                ) {
                    val popupProgress by animateFloatAsState(
                        targetValue = if (expanded) 1f else 0f,
                        animationSpec = tween(durationMillis = if (expanded) 190 else 130),
                        label = "settings-dropdown-popup-progress",
                    )
                        Surface(
                            modifier = Modifier
                                .width(popupWidth)
                                .graphicsLayer {
                                    alpha = popupProgress
                                    scaleX = 0.92f + 0.08f * popupProgress
                                    scaleY = 0.92f + 0.08f * popupProgress
                                    transformOrigin = TransformOrigin(0.86f, 0f)
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.bondSurfaces.popup,
                            tonalElevation = 6.dp,
                            shadowElevation = 10.dp,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                        // Material DropdownMenu always inserts an 8dp vertical margin. This custom
                        // anchored surface keeps Material ripple but removes those empty bands.
                            Column {
                            options.forEach { (value, label) ->
                                val isSelected = value == selected
                                DropdownMenuItem(
                                    modifier = Modifier.heightIn(min = 52.dp),
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (isSelected) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                    onClick = {
                                        expanded = false
                                        if (value != selected) {
                                            pendingSelection = value to selectorCenterInWindow
                                        }
                                    },
                                )
                            }
                            }
                        }
                }
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixSwitchSetting(
            title = title,
            summary = subtitle,
            checked = checked,
            onCheckedChange = onChecked,
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, end = 12.dp),
            )
        }
        BondSwitch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onAuthorize: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixPermissionSetting(
            icon = icon,
            title = title,
            summary = subtitle,
            status = if (granted) tr("permission_allowed") else tr("permission_go_authorize"),
            actionRequired = !granted,
            onClick = onAuthorize,
        )
        return
    }
    SettingsRowShell(icon = icon, title = title, subtitle = subtitle) {
        if (granted) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = tr("permission_allowed"),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        } else {
            TextButton(onClick = onAuthorize) {
                Text(tr("permission_go_authorize"))
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixActionSetting(
            icon = icon,
            title = title,
            summary = subtitle,
            onClick = onClick,
        )
        return
    }
    val pressResetter = rememberBondPressResetter()
    key(pressResetter.epoch) {
        val interactionSource = rememberBondPressInteraction()
        Surface(
            onClick = { pressResetter.resetThen(onClick) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
            interactionSource = interactionSource,
        ) {
            SettingsRowShell(icon = icon, title = title, subtitle = subtitle) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsRowShell(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        trailing()
    }
}

@Composable
private fun SettingsDivider() {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixSettingsDivider()
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(56.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
    }
}
