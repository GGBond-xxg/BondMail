package com.bond.mail

import android.os.SystemClock
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice

/** Offscreen Compose nodes can remain in the tree; animations can also replace them. */
internal fun UiDevice.awaitChromeVisibility(title: String, visible: Boolean): Boolean {
    val deadline = SystemClock.uptimeMillis() + 5000
    var stableReads = 0
    while (SystemClock.uptimeMillis() < deadline) {
        try {
            val shown = findObjects(By.text(title)).any { it.visibleBounds.height() > 0 }
            stableReads = if (shown == visible) stableReads + 1 else 0
            if (stableReads >= 2) return true
        } catch (_: StaleObjectException) {
            stableReads = 0
        }
        SystemClock.sleep(100)
    }
    return false
}
