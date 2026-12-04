package com.bond.mail

import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.ui.components.MailWebHeader
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.MailHtmlView
import com.bond.mail.ui.screens.rememberMailHeaderLayout
import com.bond.mail.ui.theme.BondMailTheme
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class MailReaderChromeTest {
    @Test fun shortMailEdgeSwipeHidesActionsAndReturningRestoresThem() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val active = AtomicReference<WebView?>()
        val ready = AtomicBoolean()
        val visible = AtomicBoolean(true)
        val topVisible = AtomicBoolean(true)
        val longMail = mutableStateOf(false)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = System.currentTimeMillis() + 20_000
            while (!installed && System.currentTimeMillis() < deadline) {
                scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it) }
                if (!installed) Thread.sleep(50)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                val header = MailWebHeader(subject = "Short mail", senderName = "Test", senderAddress = "test@example.invalid",
                    recipient = "reader@example.invalid", dateLabel = "Today", avatarText = "T")
                BondMailTheme(AppSettings()) { JsonStringsProvider("en") {
                    MailHtmlView(cacheKey = if (longMail.value) "long-mail-chrome" else "short-mail-chrome",
                        html = "<p>Message footer must stay visible.</p>".repeat(if (longMail.value) 100 else 1),
                        header = header, headerLayout = rememberMailHeaderLayout(header.subject), loadImages = false,
                        topContentInset = 64.dp, onTopPullDelta = { 0f }, onTopPullRelease = {},
                        onWebViewChanged = { active.set(it) }, onRemoteImagesChanged = {}, onExternalLink = {},
                        onAttachmentClick = {}, onChromeVisibilityChanged = { visible.set(it) }, onContentScrollChanged = {},
                        onTopChromeVisibilityChanged = { topVisible.set(it) },
                        onRenderStarted = {}, onDocumentReady = { ready.set(true) },
                        onRenderFailure = { throw AssertionError("Reader failed") },
                        onRendererGone = { throw AssertionError("Renderer lost") }, modifier = Modifier.fillMaxSize())
                } }
            } }
            val readyBy = System.currentTimeMillis() + 20_000
            while (!ready.get() && System.currentTimeMillis() < readyBy) Thread.sleep(50)
            assertTrue(ready.get())
            instrumentation.waitForIdleSync()
            Thread.sleep(600) // Finish document/zoom settling before exercising gestures.
            instrumentation.runOnMainSync { assertFalse("Fixture must have no remaining scroll", active.get()!!.canScrollVertically(1)) }
            val bounds = android.graphics.Rect()
            instrumentation.runOnMainSync {
                val view = active.get()!!
                val location = IntArray(2)
                view.getLocationOnScreen(location)
                bounds.set(location[0], location[1], location[0] + view.width, location[1] + view.height)
            }
            assertTrue("Reader must be laid out", bounds.width() > 0 && bounds.height() > 0)
            val x = bounds.centerX()
            val low = bounds.top + bounds.height() * 3 / 4
            val high = bounds.top + bounds.height() / 3
            device.click(x, low)
            assertTrue("A tap must retain actions", visible.get())
            device.swipe(x, low, bounds.left + bounds.width() / 4, low, 25)
            assertTrue("Horizontal gestures must retain actions", visible.get())
            device.swipe(x, low, x, high, 30)
            instrumentation.waitForIdleSync()
            assertFalse("Reading swipe must hide actions even without content scrolling", visible.get())
            assertTrue("Short mail must retain the top bar", topVisible.get())
            device.swipe(x, high, x, low, 30)
            instrumentation.waitForIdleSync()
            assertTrue("Returning swipe must restore actions", visible.get())
            assertTrue(topVisible.get())

            instrumentation.runOnMainSync { ready.set(false); longMail.value = true }
            val longReadyBy = System.currentTimeMillis() + 20_000
            while (!ready.get() && System.currentTimeMillis() < longReadyBy) Thread.sleep(50)
            assertTrue(ready.get())
            instrumentation.waitForIdleSync()
            Thread.sleep(600)
            instrumentation.runOnMainSync { assertTrue("Long mail must scroll", active.get()!!.canScrollVertically(1)) }
            device.swipe(x, low, x, high, 30)
            instrumentation.waitForIdleSync()
            assertFalse("Long mail still hides the bottom actions", visible.get())
            assertFalse("Long mail still hides the top bar on actual content scroll", topVisible.get())
        }
    }
}
