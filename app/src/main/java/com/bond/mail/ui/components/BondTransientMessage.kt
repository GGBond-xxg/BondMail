package com.bond.mail.ui.components

import android.widget.Toast
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

internal const val TRANSIENT_MESSAGE_DURATION_MS = 3_000L

private val transientMessageHandler = Handler(Looper.getMainLooper())
private var activeTransientToast: Toast? = null
private var dismissTransientToast: Runnable? = null

/** Replace queued feedback and bound its lifetime, including OEM long-toast variants. */
internal fun showBondTransientMessage(context: Context, message: CharSequence) {
    transientMessageHandler.post {
        dismissTransientToast?.let(transientMessageHandler::removeCallbacks)
        activeTransientToast?.cancel()
        val toast = Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG)
        activeTransientToast = toast
        toast.show()
        val dismiss = Runnable {
            toast.cancel()
            if (activeTransientToast === toast) {
                activeTransientToast = null
                dismissTransientToast = null
            }
        }
        dismissTransientToast = dismiss
        transientMessageHandler.postDelayed(dismiss, TRANSIENT_MESSAGE_DURATION_MS)
    }
}

internal fun showBondTransientMessage(context: Context, messageResId: Int) =
    showBondTransientMessage(context, context.getText(messageResId))

/** Native feedback follows the device placement and never covers mail actions indefinitely. */
@Composable
internal fun BondTransientMessage(message: String?, onShown: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(message) {
        if (message != null) {
            showBondTransientMessage(context, message)
            onShown()
        }
    }
}
