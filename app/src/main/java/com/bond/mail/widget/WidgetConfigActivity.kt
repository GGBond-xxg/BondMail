package com.bond.mail.widget

import com.bond.mail.ui.theme.BondPageScaffold
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.bond.mail.MailApplication
import com.bond.mail.MainActivity
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.i18n.loadJsonStrings
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID && !WidgetUpdates.owns(this, id)) { finish(); return }
        lifecycleScope.launch {
            val container = (application as MailApplication).container
            val settings = container.settings.settings.first()
            setContent {
                BondMailTheme(settings) {
                    JsonStringsProvider(settings.languageCode) {
                        WidgetSettingsHost(settings, id, intent.getStringExtra("widget_size"),
                            onBack = { finish() }, onSaved = { savedId ->
                                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, savedId))
                                finish()
                            })
                    }
                }
            }
        }
    }

}

/** One editor for in-app setup and the launcher's APPWIDGET_CONFIGURE entry point. */
@Composable
fun WidgetSettingsHost(
    settings: AppSettings,
    initialId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
    initialSize: String? = null,
    onBack: () -> Unit,
    onSaved: (Int) -> Unit = { onBack() },
) {
    var editingId by rememberSaveable { mutableIntStateOf(initialId) }
    val drafts = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    drafts.SaveableStateProvider(editingId) {
        WidgetSettingsScreen(editingId, initialSize, settings,
            allowWidgetSelection = initialId == AppWidgetManager.INVALID_APPWIDGET_ID,
            onBack = onBack, onConfigure = { editingId = it }, onSaved = onSaved)
    }
}

@Composable
private fun WidgetSettingsScreen(
    id: Int, initialSize: String?, settings: AppSettings, allowWidgetSelection: Boolean,
    onBack: () -> Unit, onConfigure: (Int) -> Unit, onSaved: (Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val container = (context.applicationContext as MailApplication).container
    val accounts by container.repository.accounts.collectAsState(initial = emptyList())
    val store = remember { WidgetStore(context) }
    val manager = remember { AppWidgetManager.getInstance(context) }
    val isNew = id == AppWidgetManager.INVALID_APPWIDGET_ID
    var selectedSize by rememberSaveable {
        mutableStateOf(initialSize ?: when (manager.getAppWidgetInfo(id)?.provider?.className?.substringAfterLast('.')) {
            "SmallMailWidget" -> "small"
            "LargeMailWidget" -> "large"
            else -> "medium"
        })
    }
    var encoded by rememberSaveable { mutableStateOf(store.get(id)?.encode()) }
    LaunchedEffect(accounts) {
        if (encoded == null) {
            val initial = accounts.firstOrNull { it.enabled && it.id == store.lastAccount() } ?: accounts.firstOrNull { it.enabled }
            initial?.let { encoded = WidgetConfig(it.id, settings.uiStyle, settings.themeMode).encode() }
        }
    }
    val config = encoded?.let(WidgetConfig::decode)
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var loadedSnapshot by remember { mutableStateOf<Pair<String?, WidgetSnapshot>>(null to WidgetSnapshot()) }
    val snapshot = loadedSnapshot.takeIf { it.first == encoded }?.second ?: WidgetSnapshot()
    LaunchedEffect(encoded, accounts) {
        val result = try { config?.let { withContext(Dispatchers.IO) { widgetSnapshot(container.database, it) } } ?: WidgetSnapshot() }
            catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
            catch (_: Exception) { WidgetSnapshot(readError = true) }
        loadedSnapshot = encoded to result
    }
    fun change(value: WidgetConfig) { encoded = value.encode(); error = false }
    fun saveWidget() {
        val draft = config ?: return
        if (saving || !snapshot.valid) return
        saving = true
        scope.launch {
            try {
                if (!isNew) {
                    withContext(Dispatchers.IO) { WidgetUpdates.save(context, id, draft) }
                    onSaved(id)
                } else {
                    val provider = when (selectedSize) { "small" -> SmallMailWidget::class.java; "large" -> LargeMailWidget::class.java; else -> MediumMailWidget::class.java }
                    val callback = Intent(context, WidgetPinReceiver::class.java).setAction("widget.pin")
                        .setData(android.net.Uri.parse("bondmail-widget://pin/${java.util.UUID.randomUUID()}"))
                        .putExtra("config", draft.encode())
                    // Explicit receiver: only the launcher fills in the allocated widget ID.
                    val pending = PendingIntent.getBroadcast(context, 0, callback, PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_MUTABLE)
                    val accepted = manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(ComponentName(context, provider), null, pending)
                    if (accepted) onSaved(id) else error = true
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
              catch (_: Exception) { error = true }
            saving = false
        }
    }
    BondPageScaffold(
        topBar = { BondTopAppBar(title = tr("widget_settings"), navigationIcon = {
            BondIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("back")) }
        }) },
        bottomBar = {
            if (config != null && accounts.any { it.enabled }) {
                Surface(color = MaterialTheme.bondSurfaces.page) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        if (error) Text(tr("widget_save_error"), color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 8.dp))
                        BondPrimaryButton(enabled = !saving && snapshot.valid, modifier = Modifier.fillMaxWidth(), onClick = ::saveWidget) {
                            Text(tr(if (isNew) "widget_add" else "save"))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(
            top = padding.calculateTopPadding(),
            bottom = maxOf(padding.calculateBottomPadding(), WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
        ).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val existing = WidgetUpdates.ids(context).toList()
            if (allowWidgetSelection && existing.isNotEmpty()) WidgetSection {
                Choice(tr("widget_edit_target"), id,
                    listOf(AppWidgetManager.INVALID_APPWIDGET_ID to tr("widget_new")) + existing.map { widgetId ->
                        val saved = store.get(widgetId)
                        val name = accounts.firstOrNull { it.id == saved?.accountId }?.displayName ?: tr("widget_account_missing")
                        widgetId to "$name · #$widgetId"
                    }, onConfigure)
            }
            if (accounts.none { it.enabled }) {
                Text(tr("widget_no_accounts"), modifier = Modifier.padding(vertical = 24.dp))
                BondPrimaryButton(onClick = { context.startActivity(Intent(context, MainActivity::class.java)); onBack() }) { Text(tr("widget_open_app")) }
            } else if (config != null) {
                if (isNew) {
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("small" to "2 × 2", "medium" to "4 × 2", "large" to "4 × 4").forEach { (value, label) ->
                            val selected = selectedSize == value
                            Surface(modifier = Modifier.weight(1f).selectable(selected, enabled = !saving,
                                role = androidx.compose.ui.semantics.Role.RadioButton, onClick = { selectedSize = value }),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.bondSurfaces.content,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) {
                                Box(Modifier.heightIn(min = 48.dp).padding(12.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                Text(tr("widget_preview_title"), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                val size = when (selectedSize) {
                    "small" -> SizeF(160f, 170f)
                    "large" -> SizeF(320f, 380f)
                    else -> SizeF(320f, 190f)
                }
                WidgetPreview(config, snapshot, size, settings.languageCode)
                WidgetSection {
                    Choice(tr("widget_account"), config.accountId, accounts.filter { it.enabled }.map { it.id to "${it.displayName} · ${it.email}" }) { change(config.copy(accountId = it)) }
                    Choice(tr("ui_style"), config.style, listOf(UiStyle.MIUIX to "MIUI / HyperOS", UiStyle.MATERIAL3 to "Material 3", UiStyle.LIQUID_GLASS to "Liquid Glass")) { change(config.copy(style = it)) }
                    Choice(tr("theme_mode"), config.mode, listOf(ThemeMode.SYSTEM to tr("follow_system"), ThemeMode.LIGHT to tr("light"), ThemeMode.DARK to tr("dark"))) { change(config.copy(mode = it)) }
                }
                Text(tr("widget_independent"), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                WidgetSection {
                    Choice(tr("widget_privacy"), config.privacy, listOf(WidgetPrivacy.NORMAL to tr("widget_privacy_normal"), WidgetPrivacy.HIDE_PREVIEW to tr("widget_privacy_preview"), WidgetPrivacy.HIDE_CONTENT to tr("widget_privacy_content"))) { change(config.copy(privacy = it)) }
                }
                Text(tr("widget_display"), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
                WidgetSection {
                    Toggle("widget_show_unread", config.unread) { change(config.copy(unread = it)) }
                    Toggle("widget_show_sender", config.sender) { change(config.copy(sender = it)) }
                    Toggle("widget_show_subject", config.subject, config.privacy != WidgetPrivacy.HIDE_CONTENT) { change(config.copy(subject = it)) }
                    Toggle("widget_show_preview", config.preview, config.privacy == WidgetPrivacy.NORMAL) { change(config.copy(preview = it)) }
                    Toggle("widget_show_time", config.time) { change(config.copy(time = it)) }
                    Toggle("widget_show_compose", config.compose) { change(config.copy(compose = it)) }
                    Toggle("widget_show_refresh", config.refresh) { change(config.copy(refresh = it)) }
                }
                Text(tr("widget_limits"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (config.style == UiStyle.LIQUID_GLASS) Text(tr("widget_glass_note"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WidgetSection(content: @Composable ColumnScope.() -> Unit) {
    if (LocalUiStyle.current == UiStyle.MIUIX) MiuixSettingsCard(content)
    else Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = MaterialTheme.bondSurfaces.content) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun <T> Choice(label: String, selected: T, choices: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    if (LocalUiStyle.current == UiStyle.MIUIX) {
        MiuixDropdownSetting(title = label, labels = choices.map { it.second },
            selectedIndex = choices.indexOfFirst { it.first == selected }.coerceAtLeast(0),
            onSelectedIndexChange = { index, _ -> onSelect(choices[index].first) })
        return
    }
    var expanded by remember { mutableStateOf(false) }
    BondPopupMenu(expanded, { expanded = false }, entries = choices.map { (value, title) ->
        BondMenuEntry(title, { expanded = false; onSelect(value) }, selected = value == selected)
    }, anchor = {
        Row(Modifier.fillMaxWidth().clickable { expanded = true }.padding(16.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                Text(choices.firstOrNull { it.first == selected }?.second.orEmpty(), maxLines = 2,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    })
}

@Composable
private fun Toggle(key: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(tr(key), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .38f))
        BondSwitch(checked, onChange, enabled = enabled)
    }
}

@Composable
private fun WidgetPreview(config: WidgetConfig, snapshot: WidgetSnapshot, size: SizeF, language: String) {
    val context = LocalContext.current
    val density = context.resources.displayMetrics.density
    val views = remember(config, snapshot, size, language) { WidgetRenderer(context, loadJsonStrings(context, language)).render(-1, config, snapshot, size, false) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        val scale = minOf(1f, maxWidth.value / size.width, 220f / size.height)
        AndroidView(factory = { FrameLayout(it).apply { importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS } },
            modifier = Modifier.width((size.width * scale).dp).height((size.height * scale).dp), update = { frame ->
                frame.removeAllViews()
                val preview = views.apply(context, frame).apply {
                    pivotX = 0f; pivotY = 0f; scaleX = scale; scaleY = scale
                }
                frame.addView(preview, FrameLayout.LayoutParams((size.width * density).toInt(), (size.height * density).toInt()))
            })
    }
}

class WidgetPinReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: android.content.Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val config = intent.getStringExtra("config")?.let(WidgetConfig::decode) ?: return
        if (!WidgetUpdates.owns(context, id)) return
        WidgetStore(context).save(id, config)
        WidgetUpdates.enqueue(context)
    }
}
