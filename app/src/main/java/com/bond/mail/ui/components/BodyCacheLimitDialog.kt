package com.bond.mail.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bond.mail.data.db.MAX_MESSAGE_BODY_CACHE_LIMIT
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.tr
import com.bond.mail.ui.theme.BondAlertDialog
import com.bond.mail.ui.theme.BondFormAction
import com.bond.mail.ui.theme.BondTextField
import com.bond.mail.ui.theme.LocalUiStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun BodyCacheLimitDialog(currentLimit: Int, onSave: suspend (Int) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf(currentLimit.toString()) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val value = input.toIntOrNull()?.takeIf { it in 1..MAX_MESSAGE_BODY_CACHE_LIMIT }
    val actionModifier = if (LocalUiStyle.current == UiStyle.MIUIX) Modifier.fillMaxWidth() else Modifier
    fun save() {
        val limit = value ?: return
        if (saving) return
        scope.launch {
            saving = true; failed = false
            try { onSave(limit); onDismiss() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { saving = false }
        }
    }
    BondAlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(tr("body_cache_limit")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(tr("body_cache_limit_note"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                BondTextField(input, { input = it; failed = false }, label = tr("body_cache_limit_count"),
                    modifier = Modifier.fillMaxWidth().testTag("body-cache-limit-input"),
                    singleLine = true, enabled = !saving, isError = value == null,
                    supportingText = tr(if (value == null) "body_cache_limit_range" else "body_cache_limit_default"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }))
                if (failed) Text(tr("body_cache_limit_failed"), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { BondFormAction(onClick = { save() }, enabled = value != null && !saving,
            modifier = actionModifier.testTag("body-cache-limit-save")) { Text(tr("save")) } },
        dismissButton = { BondFormAction(onClick = onDismiss, modifier = actionModifier,
            enabled = !saving) { Text(tr("cancel")) } },
    )
}
