package com.bond.mail.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bond.mail.ui.theme.BondServiceSurface
import com.bond.mail.ui.theme.BondFormAction as TextButton
import com.bond.mail.MailApplication
import com.bond.mail.ui.i18n.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Visible above every page, including reply-from-detail and a scrolled inbox. */
@Composable
fun SendUndoNotice() {
    val container = (LocalContext.current.applicationContext as MailApplication).container
    val flow = remember { container.database.outboxDao().observeSending() }
    val tasks by flow.collectAsState(emptyList())
    val task = tasks.firstOrNull { it.state == "QUEUED" }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var undone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(task?.id) {
        now = System.currentTimeMillis()
        while (task != null && now < task.sendAfter) { delay(100); now = System.currentTimeMillis() }
    }
    LaunchedEffect(undone) { if (undone) { delay(TRANSIENT_MESSAGE_DURATION_MS); undone = false } }
    if (undone || (task != null && task.sendAfter > now)) {
        androidx.compose.ui.window.Popup(alignment = androidx.compose.ui.Alignment.BottomCenter) {
            BondServiceSurface(Modifier.padding(horizontal = 16.dp, vertical = 100.dp).widthIn(max = 600.dp).fillMaxWidth()) {
                SendStatusContent(
                    subject = if (undone) tr("send_undone") else task!!.subject.ifBlank { tr("no_subject") },
                    modifier = Modifier.padding(12.dp),
                ) {
                    if (!undone && task != null) TextButton(onClick = { scope.launch { undone = container.repository.undoSend(task.id) } }) {
                        Text(tr("send_undo") + " (${((task.sendAfter - now + 999) / 1000).coerceAtLeast(0)})")
                    }
                    if (undone) TextButton(onClick = { undone = false }) { Text(tr("close")) }
                }
            }
        }
    }
}

@Composable
fun SendQueueBanner(modifier: Modifier = Modifier) {
    val container = (LocalContext.current.applicationContext as MailApplication).container
    val flow = remember { container.database.outboxDao().observeSending() }
    val tasks by flow.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notice by remember { mutableStateOf(false) }
    LaunchedEffect(notice) {
        if (notice) {
            delay(TRANSIENT_MESSAGE_DURATION_MS)
            notice = false
        }
    }
    LaunchedEffect(tasks) { while (tasks.any { it.state == "QUEUED" && it.sendAfter > now }) { now = System.currentTimeMillis(); delay(200) } }
    // Apply the surrounding spacing only when there is actual content to show.
    if (tasks.isEmpty() && !notice) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tasks.take(3).forEach { task ->
            SendStatusContent(subject = task.subject.ifBlank { tr("no_subject") }) {
                if (task.state == "QUEUED" && task.sendAfter > now) {
                    TextButton(onClick = { scope.launch { notice = container.repository.undoSend(task.id) } }) {
                        Text(tr("send_undo") + " (${((task.sendAfter - now + 999) / 1000).coerceAtLeast(0)})")
                    }
                } else Text(tr(when (task.state) { "FAILED" -> "send_failed"; "UNKNOWN" -> "send_unknown"; else -> "send_pending" }))
            }
        }
        if (notice) TextButton(onClick = { notice = false }) { Text(tr("send_undone")) }
    }
}

/** Give the subject and the time-sensitive action independent space, including at large font sizes. */
@Composable
internal fun SendStatusContent(subject: String, modifier: Modifier = Modifier, action: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(subject, Modifier.fillMaxWidth(), maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Box(Modifier.align(androidx.compose.ui.Alignment.End)) { action() }
    }
}
