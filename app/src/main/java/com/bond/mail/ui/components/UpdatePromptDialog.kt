package com.bond.mail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bond.mail.BuildConfig
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.data.update.AppUpdateInfo
import com.bond.mail.data.update.AppUpdateInstaller
import com.bond.mail.data.update.AppUpdateInstaller.DownloadStatus
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.i18n.LocalJsonStrings
import com.bond.mail.ui.theme.BondAdaptiveActionRow
import com.bond.mail.ui.theme.LocalUiStyle
import com.bond.mail.ui.theme.LocalGlassBackdrop
import com.bond.mail.ui.theme.BondLinearProgressIndicator
import com.bond.mail.ui.theme.BondPrimaryButton
import com.bond.mail.ui.theme.BondSecondaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Versions, download progress and actions stay visible while only release notes scroll. */
@Composable
internal fun UpdatePromptDialog(
    update: AppUpdateInfo,
    installer: AppUpdateInstaller,
    onCancel: () -> Unit,
    onIgnore: () -> Unit,
    onDownloadStarted: () -> Unit,
    onInstallLaunched: () -> Unit,
) {
    var download by remember(update.version) { mutableStateOf(installer.snapshot(update.version)) }
    var error by remember(update.version) { mutableStateOf<String?>(null) }
    var requestRevision by remember(update.version) { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(update.version, installer, lifecycle, requestRevision) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                download = withContext(Dispatchers.IO) { installer.snapshot(update.version) }
                delay(500)
            }
        }
    }
    val downloading = download.status == DownloadStatus.DOWNLOADING
    val ready = download.status == DownloadStatus.READY
    val configuration = LocalConfiguration.current
    val notesHeight = (configuration.screenHeightDp.dp * .32f).coerceIn(100.dp, 260.dp)
    val content: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().heightIn(max = configuration.screenHeightDp.dp * .82f),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(tr("update_available_title"), Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge)
            Column(Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(tr("update_available_body", BuildConfig.VERSION_NAME, update.version),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SelectionContainer(Modifier.weight(1f, fill = false)) {
                    Text(update.releaseNotes.ifBlank { tr("update_no_notes") },
                        Modifier.fillMaxWidth().heightIn(max = notesHeight).verticalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (downloading || ready) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val percent = download.progress
                        if (percent == null) BondLinearProgressIndicator(Modifier.fillMaxWidth())
                        else BondLinearProgressIndicator(percent / 100f, Modifier.fillMaxWidth())
                        Text(when {
                            ready -> tr("update_ready")
                            percent != null -> tr("update_download_progress", percent)
                            else -> tr("update_downloading")
                        }, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val message = error ?: if (download.status == DownloadStatus.FAILED) "update_download_failed" else null
                message?.let { Text(tr(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            BondAdaptiveActionRow {
                BondSecondaryButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)) { Text(tr("update_cancel")) }
                BondSecondaryButton(onClick = onIgnore, enabled = !downloading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)) { Text(tr("ignore_update")) }
                BondPrimaryButton(enabled = !downloading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp), onClick = {
                        error = null
                        if (ready) {
                            when (installer.installIfReady()) {
                                AppUpdateInstaller.InstallState.INSTALL_LAUNCHED -> onInstallLaunched()
                                AppUpdateInstaller.InstallState.PERMISSION_REQUIRED -> error = "update_install_permission"
                                else -> error = "update_install_failed"
                            }
                        } else if (installer.start(update)) {
                            download = AppUpdateInstaller.DownloadSnapshot(DownloadStatus.DOWNLOADING, 0)
                            requestRevision++
                            onDownloadStarted()
                        } else error = "update_download_failed"
                    }) { Text(tr(if (ready) "update_install" else "update_now")) }
            }
        }
    }
    val style = LocalUiStyle.current
    val strings = LocalJsonStrings.current
    if (style == UiStyle.MIUIX) {
        val visibility = com.bond.mail.ui.theme.LocalBondDialogVisibility.current
        WindowDialog(show = visibility?.visible ?: true, onDismissRequest = onCancel,
            onDismissFinished = visibility?.onDismissFinished) {
            CompositionLocalProvider(LocalContentColor provides MiuixTheme.colorScheme.onSurface,
                LocalUiStyle provides style, LocalJsonStrings provides strings) { content() }
        }
    } else {
        Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.BottomCenter) {
                // A solid surface keeps long release notes legible in the Glass style as well.
                Surface(Modifier.widthIn(max = 420.dp).fillMaxWidth(), shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.surface) {
                    CompositionLocalProvider(LocalGlassBackdrop provides null) {
                        Box(Modifier.padding(24.dp)) { content() }
                    }
                }
            }
        }
    }
}
