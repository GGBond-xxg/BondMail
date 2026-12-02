package com.bond.mail

import android.os.SystemClock
import android.webkit.WebView
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.ui.components.MailWebHeader
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.motion.ObserveLazyListChromeVisibility
import com.bond.mail.ui.screens.MailHtmlView
import com.bond.mail.ui.screens.rememberMailHeaderLayout
import com.bond.mail.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

class ShortPageChromeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)

    private fun awaitContent(scenario: ActivityScenario<MainActivity>) {
        var ready = false
        val deadline = SystemClock.uptimeMillis() + 15000
        while (!ready && SystemClock.uptimeMillis() < deadline) {
            scenario.onActivity { ready = MainActivity::class.java.getDeclaredField("contentInstalled")
                .apply { isAccessible = true }.getBoolean(it) }
            if (!ready) SystemClock.sleep(100)
        }
        assertTrue(ready)
    }

    private fun swipeForward() {
        device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
            device.displayWidth / 2, device.displayHeight / 3, 40)
        device.waitForIdle()
    }

    @Test fun shortMailKeepsBothBarsAndLongMailStillHidesAndReveals() {
        val active = AtomicReference<WebView?>()
        val ready = AtomicBoolean(false)
        val visible = AtomicBoolean(true)
        val hideEvents = AtomicInteger()
        val header = MailWebHeader(subject = "Short chrome fixture", senderName = "Test",
            senderAddress = "test@example.invalid", recipient = "reader@example.invalid",
            dateLabel = "Today", avatarText = "T")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitContent(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings()) { JsonStringsProvider("en") {
                    MailHtmlView(cacheKey = "short-chrome-fixture", html =
                        "<html><body><div id='chrome-fixture' style='height:0px'></div></body></html>",
                        header = header, headerLayout = rememberMailHeaderLayout(header.subject),
                        loadImages = false, topContentInset = 56.dp,
                        onTopPullDelta = { 0f }, onTopPullRelease = {},
                        onWebViewChanged = { active.set(it) }, onRemoteImagesChanged = {},
                        onExternalLink = {}, onAttachmentClick = {},
                        onChromeVisibilityChanged = { visible.set(it); if (!it) hideEvents.incrementAndGet() },
                        onContentScrollChanged = {}, onRenderStarted = {},
                        onDocumentReady = { ready.set(true) }, onRenderFailure = {}, onRendererGone = {},
                        modifier = Modifier.fillMaxSize())
                } }
            } }
            val deadline = SystemClock.uptimeMillis() + 15000
            while ((!ready.get() || active.get() == null) && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(100)
            assertTrue(ready.get())
            device.waitForIdle()
            fun rangeDp(): Float {
                var range = 0f
                instrumentation.runOnMainSync { active.get()!!.let {
                    range = (it.contentHeight * it.scale - it.height) / it.resources.displayMetrics.density
                } }
                return range
            }
            fun script(script: String) {
                val done = CountDownLatch(1)
                instrumentation.runOnMainSync { active.get()!!.let {
                    // Only this synthetic fixture enables JavaScript to resize the body.
                    it.settings.javaScriptEnabled = true
                    it.evaluateJavascript(script) { done.countDown() }
                } }
                assertTrue(done.await(3, TimeUnit.SECONDS))
                SystemClock.sleep(400)
            }
            assertTrue("Fixture must fit without scrolling: ${rangeDp()}", rangeDp() < 2f)
            repeat(3) { swipeForward() }
            assertEquals("Finger travel alone must never hide the shared top/bottom state", 0, hideEvents.get())
            script("document.body.style.setProperty('min-height',(innerHeight+30)+'px','important');")
            assertTrue("Fixture must have less than the hide threshold: ${rangeDp()}", rangeDp() in 2f..50f)
            repeat(3) { swipeForward() }
            assertEquals("A little overflow must keep both bars visible", 0, hideEvents.get())
            script("document.body.style.setProperty('min-height',(innerHeight+2400)+'px','important');")
            assertTrue(rangeDp() > 500f)
            swipeForward()
            assertFalse("Long mail must still hide chrome after actual scrolling", visible.get())
            device.swipe(device.displayWidth / 2, device.displayHeight / 3,
                device.displayWidth / 2, device.displayHeight / 3 + 400, 100)
            device.waitForIdle()
            assertTrue("Reverse scrolling must reveal chrome", visible.get())
            // Shrinking a scrolled document must restore chrome as its scroll range collapses.
            swipeForward()
            assertFalse(visible.get())
            script("document.body.style.setProperty('min-height','100vh','important');")
            assertTrue(visible.get())
        }
    }

    @Test fun shortListsAndSettingsPagesKeepChromeVisible() {
        val fixture = mutableIntStateOf(0)
        val title = "Short page chrome"
        val hideEvents = AtomicInteger()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitContent(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings()) { key(fixture.intValue) {
                    val kind = fixture.intValue / 2
                    val overflow = if (fixture.intValue % 2 == 0) (-100).dp else 24.dp
                    if (kind == 0) {
                        var visible by remember { mutableStateOf(true) }
                        val list = rememberLazyListState()
                        ObserveLazyListChromeVisibility(list, visible, {
                            visible = it
                            if (!it) hideEvents.incrementAndGet()
                        })
                        BoxWithConstraints(Modifier.fillMaxSize()) {
                            val bodyHeight = maxHeight + overflow - 1.dp
                            LazyColumn(Modifier.fillMaxSize(), state = list) {
                                item { Spacer(Modifier.height(1.dp)) }
                                item { Spacer(Modifier.height(bodyHeight)) }
                            }
                            BondTopChrome(visible, null) { BondTopAppBar(title) }
                        }
                    } else {
                        BondPageScaffold(topBar = { BondTopAppBar(title) }) { padding ->
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                val bodyHeight = maxHeight - padding.calculateTopPadding() - padding.calculateBottomPadding() + overflow
                                if (kind == 1) LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                                    item { Spacer(Modifier.height(bodyHeight)) }
                                } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                                    Spacer(Modifier.height(bodyHeight))
                                }
                            }
                        }
                    }
                } }
            } }
            for (index in 0..5) {
                instrumentation.runOnMainSync { fixture.intValue = index }
                device.waitForIdle()
                assertTrue(device.awaitChromeVisibility(title, true))
                repeat(3) { swipeForward() }
                assertTrue("Short fixture $index must retain its title", device.awaitChromeVisibility(title, true))
                assertEquals("Crossing a tiny row must not count as a full hide distance", 0, hideEvents.get())
            }
        }
    }
}
