package com.bond.mail

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.MailTransientErrorNotice
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.ElasticRefreshContainer
import com.bond.mail.ui.theme.BondMailTheme
import com.bond.mail.ui.theme.BondTextAction
import com.bond.mail.ui.theme.bondSurfaces
import androidx.compose.material3.MaterialTheme
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class GlassRefreshPresentationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)

    private fun settle() {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(350)
    }

    private fun touch(time: Long, action: Int, y: Float) {
        val event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, device.displayWidth / 2f, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        try { assertTrue(instrumentation.uiAutomation.injectInputEvent(event, true)) }
        finally { event.recycle() }
    }

    private fun capture(name: String): Bitmap {
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
        File(instrumentation.targetContext.getExternalFilesDir(null), name).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return bitmap
    }

    private fun clickText(label: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.clearCache()
        fun find(node: android.view.accessibility.AccessibilityNodeInfo?): android.view.accessibility.AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.text?.toString() == label) return node
            repeat(node.childCount) { find(node.getChild(it))?.let { found -> return found } }
            return null
        }
        var node = find(instrumentation.uiAutomation.rootInActiveWindow)
        var clicked = false
        while (node != null && !clicked) {
            clicked = node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
            node = node.parent
        }
        assertTrue("Missing or inactive action: $label", clicked)
    }

    private fun launch(): ActivityScenario<MainActivity> {
        instrumentation.uiAutomation.executeShellCommand("cmd statusbar collapse").close()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        var installed = false
        val deadline = SystemClock.uptimeMillis() + 20_000
        while (!installed && SystemClock.uptimeMillis() < deadline) {
            scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                .apply { isAccessible = true }.getBoolean(it) }
            if (!installed) SystemClock.sleep(100)
        }
        assertTrue(installed)
        return scenario
    }

    @Test fun pullThresholdAndRefreshLifecycle() {
        var refreshing by mutableStateOf(false)
        var style by mutableStateOf(UiStyle.LIQUID_GLASS)
        var refreshCount = 0
        var resetIndex by mutableIntStateOf(0)
        var density = 1f
        launch().use { scenario ->
            scenario.onActivity { activity -> activity.setContent {
                key(style, resetIndex) {
                    BondMailTheme(AppSettings(uiStyle = style)) {
                        density = LocalDensity.current.density
                        JsonStringsProvider("en") {
                            val list = rememberLazyListState()
                            Surface(color = MaterialTheme.bondSurfaces.page) {
                                ElasticRefreshContainer(refreshing, { refreshCount++; refreshing = true },
                                    modifier = Modifier.fillMaxSize(), indicatorTop = 80.dp,
                                    atTop = !list.canScrollBackward) {
                                    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), overscrollEffect = null,
                                        contentPadding = PaddingValues(top = 80.dp)) {
                                        items(30) { Text("Mail $it", Modifier.fillMaxWidth().height(64.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            } }
            UiStyle.entries.forEach { current ->
                instrumentation.runOnMainSync { style = current; refreshing = false; refreshCount = 0 }
                settle()
                val prefix = current.name.lowercase()
                instrumentation.sendStatus(2, android.os.Bundle().apply { putString("stage", "$prefix-refresh") })
                val restingY = device.findObject(By.text("Mail 0")).visibleBounds.top
                val startY = 180f * density
                val shortTime = SystemClock.uptimeMillis()
                touch(shortTime, MotionEvent.ACTION_DOWN, startY)
                repeat(8) { step ->
                    touch(shortTime, MotionEvent.ACTION_MOVE, startY + (step + 1) * 10 * density)
                    SystemClock.sleep(16)
                }
                settle()
                capture("$prefix-pull-partial.png").recycle()
                touch(shortTime, MotionEvent.ACTION_UP, startY + 80 * density)
                settle()
                instrumentation.runOnMainSync { assertEquals(0, refreshCount) }
                assertEquals(restingY, device.findObject(By.text("Mail 0")).visibleBounds.top)

                val fullTime = SystemClock.uptimeMillis()
                touch(fullTime, MotionEvent.ACTION_DOWN, startY)
                var armedHeight = 0
                repeat(24) { step ->
                    touch(fullTime, MotionEvent.ACTION_MOVE, startY + (step + 1) * 16 * density)
                    SystemClock.sleep(16)
                    if (current == UiStyle.MIUIX && step == 17) {
                        settle()
                        armedHeight = device.findObject(By.desc("Release to refresh")).visibleBounds.height()
                    }
                }
                settle()
                assertTrue(device.hasObject(By.desc("Release to refresh")))
                if (current == UiStyle.MIUIX) {
                    assertFalse("MIUIX uses only the glyph, without a visible hint",
                        device.hasObject(By.text("Release to refresh")))
                    assertTrue("Capsule keeps stretching beyond the trigger",
                        device.findObject(By.desc("Release to refresh")).visibleBounds.height() > armedHeight + 4 * density)
                }
                val first = capture("$prefix-pull-armed.png")
                SystemClock.sleep(300)
                val held = capture("$prefix-pull-held.png")
                try {
                    val width = (180 * density).toInt().coerceAtMost(first.width)
                    val height = (120 * density).toInt()
                    val x = (first.width - width) / 2
                    val y = (80 * density).toInt()
                    val a = Bitmap.createBitmap(first, x, y, width, height)
                    val b = Bitmap.createBitmap(held, x, y, width, height)
                    try { assertTrue("$current must not spin while the finger is held", a.sameAs(b)) }
                    finally { a.recycle(); b.recycle() }
                } finally { first.recycle(); held.recycle() }
                instrumentation.runOnMainSync { assertEquals(0, refreshCount) }
                touch(fullTime, MotionEvent.ACTION_UP, startY + 384 * density)
                assertTrue(device.wait(Until.hasObject(By.desc("Refreshing…")), 3_000))
                settle()
                instrumentation.runOnMainSync { assertEquals(1, refreshCount) }
                assertEquals(restingY + 56 * density,
                    device.findObject(By.text("Mail 0")).visibleBounds.top.toFloat(), 2f)
                capture("$prefix-pull-loading.png").recycle()

                val scrollTime = SystemClock.uptimeMillis()
                touch(scrollTime, MotionEvent.ACTION_DOWN, 350 * density)
                repeat(16) { step ->
                    touch(scrollTime, MotionEvent.ACTION_MOVE, (350 - (step + 1) * 16) * density)
                    SystemClock.sleep(16)
                }
                touch(scrollTime, MotionEvent.ACTION_UP, 94 * density)
                assertTrue(device.wait(Until.gone(By.desc("Refreshing…")), 2_000))
                instrumentation.runOnMainSync { assertTrue("Sync still runs after its header scrolls away", refreshing) }
                settle()
                assertFalse(device.hasObject(By.text("Mail 0")))
                capture("$prefix-refresh-scrolled.png").recycle()
                instrumentation.runOnMainSync { refreshing = false }
                settle()
                instrumentation.runOnMainSync { refreshing = true }
                settle()
                assertFalse("Programmatic refresh must not expand over a scrolled list",
                    device.hasObject(By.desc("Refreshing…")))
                // Return with real gestures while the same network request is still active.
                repeat(8) {
                    if (!device.hasObject(By.desc("Refreshing…"))) {
                        val backTime = SystemClock.uptimeMillis()
                        touch(backTime, MotionEvent.ACTION_DOWN, startY)
                        repeat(24) { step ->
                            touch(backTime, MotionEvent.ACTION_MOVE, startY + (step + 1) * 16 * density)
                            SystemClock.sleep(16)
                        }
                        touch(backTime, MotionEvent.ACTION_UP, startY + 384 * density)
                        settle()
                    }
                }
                assertTrue("Returning to the top restores the running refresh",
                    device.wait(Until.hasObject(By.desc("Refreshing…")), 2_000))
                settle()
                assertEquals(restingY + 56 * density,
                    device.findObject(By.text("Mail 0")).visibleBounds.top.toFloat(), 2f)
                capture("$prefix-refresh-returned.png").recycle()
                val repeatPullTime = SystemClock.uptimeMillis()
                touch(repeatPullTime, MotionEvent.ACTION_DOWN, startY)
                repeat(24) { step ->
                    touch(repeatPullTime, MotionEvent.ACTION_MOVE, startY + (step + 1) * 16 * density)
                    SystemClock.sleep(16)
                }
                settle()
                assertTrue("The running refresh still permits an elastic pull",
                    device.findObject(By.text("Mail 0")).visibleBounds.top > restingY + 80 * density)
                capture("$prefix-refresh-pulled-again.png").recycle()
                touch(repeatPullTime, MotionEvent.ACTION_UP, startY + 384 * density)
                settle()
                instrumentation.runOnMainSync { assertEquals("Re-pulling must not start a second refresh", 1, refreshCount) }
                assertEquals(restingY + 56 * density,
                    device.findObject(By.text("Mail 0")).visibleBounds.top.toFloat(), 2f)
                instrumentation.runOnMainSync { refreshing = false }
                assertTrue("Completion after re-pulling also hides the indicator",
                    device.wait(Until.gone(By.desc("Refreshing…")), 2_000))
                settle()
                assertEquals(restingY, device.findObject(By.text("Mail 0")).visibleBounds.top)

                instrumentation.runOnMainSync { resetIndex++ }
                settle()
                instrumentation.runOnMainSync { refreshing = true }
                assertTrue(device.wait(Until.hasObject(By.desc("Refreshing…")), 2_000))
                settle()
                instrumentation.runOnMainSync { refreshing = false }
                assertTrue(device.wait(Until.gone(By.desc("Refreshing…")), 2_000))
                settle()
                assertEquals("Completed refresh collapses its gap", restingY,
                    device.findObject(By.text("Mail 0")).visibleBounds.top)
            }
        }
    }

    @Test fun runningRefreshDoesNotDelayListFlings() {
        val dispatcher = NestedScrollDispatcher()
        lateinit var scope: CoroutineScope
        launch().use { scenario ->
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = UiStyle.MIUIX)) {
                    JsonStringsProvider("en") {
                        scope = rememberCoroutineScope()
                        ElasticRefreshContainer(true, {}, atTop = false) {
                            Box(Modifier.fillMaxSize().nestedScroll(
                                remember { object : NestedScrollConnection {} }, dispatcher))
                        }
                    }
                }
            } }
            settle()
            listOf(-3000f, 3000f).forEach { speed ->
                val done = CountDownLatch(1)
                var elapsed = Long.MAX_VALUE
                var consumed = Velocity.Zero
                instrumentation.runOnMainSync {
                    scope.launch {
                        val start = SystemClock.uptimeMillis()
                        consumed = dispatcher.dispatchPreFling(Velocity(0f, speed))
                        elapsed = SystemClock.uptimeMillis() - start
                        done.countDown()
                    }
                }
                assertTrue(done.await(2, TimeUnit.SECONDS))
                assertEquals(Velocity.Zero, consumed)
                assertTrue("List fling $speed waited $elapsed ms for the refresh header", elapsed < 100)
            }
        }
    }

    @Test fun transientReaderNoticeStaysAtTopAndDismisses() {
        var message by mutableStateOf<String?>(null)
        var style by mutableStateOf(UiStyle.MATERIAL3)
        var retried = 0
        val text = "Google connection timed out. Retry."
        launch().use { scenario ->
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style)) {
                    JsonStringsProvider("en") {
                        Surface(color = MaterialTheme.bondSurfaces.page) {
                            Box(Modifier.fillMaxSize()) {
                                BondTextAction(text = "Translate", onClick = {},
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 110.dp))
                                MailTransientErrorNotice(message, { message = null },
                                    Modifier.align(Alignment.TopCenter).padding(top = 50.dp, start = 16.dp, end = 16.dp),
                                    onRetry = { retried++; message = null })
                            }
                        }
                    }
                }
            } }
            UiStyle.entries.forEach { current ->
                instrumentation.sendStatus(2, android.os.Bundle().apply { putString("stage", "${current.name}-notice") })
                instrumentation.runOnMainSync { style = current; message = text }
                assertTrue(device.wait(Until.hasObject(By.text(text)), 2_000))
                settle()
                val notice = device.findObject(By.text(text)).visibleBounds
                val translate = device.findObject(By.text("Translate")).visibleBounds
                assertTrue("Notice must remain above the floating translation action", notice.bottom < translate.top)
                capture("${current.name.lowercase()}-reader-notice.png").recycle()
                assertTrue("Notice automatically expires", device.wait(Until.gone(By.text(text)), 4_000))
                instrumentation.runOnMainSync { message = text }
                assertTrue(device.wait(Until.hasObject(By.text("Retry")), 2_000))
                settle()
                clickText("Retry")
                assertTrue(device.wait(Until.gone(By.text(text)), 2_000))
            }
            instrumentation.runOnMainSync { assertEquals(3, retried) }
        }
    }
}
