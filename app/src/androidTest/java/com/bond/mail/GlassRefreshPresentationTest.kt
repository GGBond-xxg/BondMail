package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.ElasticRefreshContainer
import com.bond.mail.ui.theme.BondMailTheme
import org.junit.Assert.*
import org.junit.Test

class GlassRefreshPresentationTest {
    @Test fun pullThresholdAndRefreshLifecycle() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        var refreshing by mutableStateOf(false)
        var style by mutableStateOf(UiStyle.LIQUID_GLASS)
        var refreshCount = 0
        var density = 1f
        fun settle() {
            instrumentation.waitForIdleSync()
            android.os.SystemClock.sleep(350)
        }
        fun touch(time: Long, action: Int, y: Float) {
            val event = android.view.MotionEvent.obtain(time, android.os.SystemClock.uptimeMillis(),
                action, device.displayWidth / 2f, y, 0)
            event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
            try { assertTrue(instrumentation.uiAutomation.injectInputEvent(event, true)) }
            finally { event.recycle() }
        }
        fun capture(name: String) {
            val bitmap = instrumentation.uiAutomation.takeScreenshot()
            try {
                java.io.File(instrumentation.targetContext.getExternalFilesDir(null), name)
                    .outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            } finally { bitmap.recycle() }
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = android.os.SystemClock.uptimeMillis() + 20_000
            while (!installed && android.os.SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it) }
                if (!installed) android.os.SystemClock.sleep(100)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style)) {
                    density = LocalDensity.current.density
                    JsonStringsProvider("en") {
                        ElasticRefreshContainer(refreshing, { refreshCount++; refreshing = true },
                            modifier = Modifier.fillMaxSize(), indicatorTop = 80.dp) {
                            LazyColumn(Modifier.fillMaxSize(), overscrollEffect = null,
                                contentPadding = PaddingValues(top = 80.dp)) {
                                items(30) { Text("Mail $it", Modifier.fillMaxWidth().height(64.dp)) }
                            }
                        }
                    }
                }
            } }
            settle()
            val restingY = device.findObject(By.text("Mail 0")).visibleBounds.top
            val startY = 180f * density
            val shortTime = android.os.SystemClock.uptimeMillis()
            touch(shortTime, android.view.MotionEvent.ACTION_DOWN, startY)
            repeat(8) { step ->
                touch(shortTime, android.view.MotionEvent.ACTION_MOVE, startY + (step + 1) * 10 * density)
                android.os.SystemClock.sleep(16)
            }
            settle()
            capture("glass-pull-partial.png")
            assertTrue(device.findObject(By.text("Mail 0")).visibleBounds.top > restingY)
            touch(shortTime, android.view.MotionEvent.ACTION_UP, startY + 80 * density)
            settle()
            instrumentation.runOnMainSync { assertEquals(0, refreshCount) }
            assertEquals(restingY, device.findObject(By.text("Mail 0")).visibleBounds.top)

            val fullTime = android.os.SystemClock.uptimeMillis()
            touch(fullTime, android.view.MotionEvent.ACTION_DOWN, startY)
            repeat(24) { step ->
                touch(fullTime, android.view.MotionEvent.ACTION_MOVE, startY + (step + 1) * 16 * density)
                android.os.SystemClock.sleep(16)
            }
            settle()
            capture("glass-pull-armed.png")
            instrumentation.runOnMainSync { assertEquals("Holding only animates; release commits refresh", 0, refreshCount) }
            touch(fullTime, android.view.MotionEvent.ACTION_UP, startY + 384 * density)
            assertTrue(device.wait(Until.hasObject(By.desc("Refreshing…")), 3_000))
            settle()
            instrumentation.runOnMainSync { assertEquals(1, refreshCount) }
            assertEquals("Refresh keeps a 56dp gap", restingY + 56 * density,
                device.findObject(By.text("Mail 0")).visibleBounds.top.toFloat(), 2f)
            capture("glass-pull-loading.png")
            instrumentation.runOnMainSync { refreshing = false }
            settle()
            assertTrue(device.wait(Until.gone(By.desc("Refreshing…")), 2_000))
            assertEquals("Completed refresh fully collapses", restingY,
                device.findObject(By.text("Mail 0")).visibleBounds.top)
            instrumentation.runOnMainSync { style = UiStyle.MIUIX; refreshing = true }
            settle()
            android.os.SystemClock.sleep(700)
            assertFalse("Miuix refresh has no visible status text", device.hasObject(By.textContains("refresh")))
            assertFalse(device.hasObject(By.textContains("Refresh")))
            capture("miuix-pull-loading.png")
            instrumentation.runOnMainSync { refreshing = false }
        }
    }
}
