package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.MaterialTheme
import com.bond.mail.ui.theme.bondSurfaces
import com.bond.mail.data.settings.ThemeMode
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.*
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.MailInformationHeader
import com.bond.mail.ui.screens.rememberMailHeaderLayout
import com.bond.mail.ui.theme.BondMailTheme
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.flow.first
import java.util.concurrent.atomic.AtomicReference

/** Fixtures are rendered directly; no test accounts or messages enter the user's database. */
class TabletWorkspaceUiTest {
    private fun awaitHost(scenario: ActivityScenario<MainActivity>) {
        var installed = false
        val deadline = android.os.SystemClock.uptimeMillis() + 15_000
        while (!installed && android.os.SystemClock.uptimeMillis() < deadline) {
            scenario.onActivity {
                installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it)
            }
            if (!installed) Thread.sleep(50)
        }
        assertTrue("Activity content must finish loading", installed)
    }

    @Test fun readerPaneStaysInPlaceWhileTheCenterChangesTabs() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        org.junit.Assume.assumeTrue(device.displayWidth / instrumentation.targetContext.resources.displayMetrics.density >= 1000f)
        val config = androidx.test.uiautomator.Configurator.getInstance()
        val previousIdleTimeout = config.waitForIdleTimeout
        config.waitForIdleTimeout = 100
        val app = instrumentation.targetContext.applicationContext as MailApplication
        val settings = kotlinx.coroutines.runBlocking { app.container.settings.settings.first() }
        val store = androidx.lifecycle.ViewModelStore()
        val owner = object : androidx.lifecycle.ViewModelStoreOwner {
            override val viewModelStore = store
        }
        var selectedTab by mutableIntStateOf(0)
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitHost(scenario)
                scenario.onActivity { activity -> activity.setContent {
                    BondMailTheme(settings) { JsonStringsProvider("en") {
                        CompositionLocalProvider(androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides owner) {
                            com.bond.mail.ui.MailApp(app.container, null, null, selectedTab,
                                onSelectedMainTabChange = { selectedTab = it }, onExternalComposeRequestConsumed = {})
                        }
                    } }
                } }
                assertTrue(device.wait(Until.hasObject(By.text("Reading pane")), 7000))
                val bounds = device.findObject(By.text("Reading pane")).visibleBounds
                device.findObject(By.desc("Contacts")).click()
                assertTrue(device.wait(Until.hasObject(By.text("Saved and recent")), 5000))
                assertEquals(1, selectedTab)
                assertEquals(bounds, device.findObject(By.text("Reading pane")).visibleBounds)
                device.findObject(By.desc("Settings")).click()
                assertTrue(device.wait(Until.hasObject(By.text("Accounts and preferences")), 5000))
                assertEquals(2, selectedTab)
                assertEquals(bounds, device.findObject(By.text("Reading pane")).visibleBounds)
            }
        } finally {
            config.waitForIdleTimeout = previousIdleTimeout
            instrumentation.runOnMainSync { store.clear() }
        }
    }

    @Test fun mainTabsShareCanvasAndHeaderInEveryTheme() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val density = instrumentation.targetContext.resources.displayMetrics.density
        org.junit.Assume.assumeTrue(device.displayWidth / density >= 1000f)
        val app = instrumentation.targetContext.applicationContext as MailApplication
        val store = androidx.lifecycle.ViewModelStore()
        val owner = object : androidx.lifecycle.ViewModelStoreOwner { override val viewModelStore = store }
        var selectedTab by mutableIntStateOf(0)
        var settings by mutableStateOf(AppSettings(uiStyle = UiStyle.LIQUID_GLASS, themeMode = ThemeMode.LIGHT))
        val expectedCanvas = java.util.concurrent.atomic.AtomicInteger()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitHost(scenario)
                scenario.onActivity { activity -> activity.setContent {
                    BondMailTheme(settings) { JsonStringsProvider("en") {
                        val canvas = MaterialTheme.bondSurfaces.page.toArgb()
                        SideEffect { expectedCanvas.set(canvas) }
                        CompositionLocalProvider(androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner provides owner) {
                            com.bond.mail.ui.MailApp(app.container, null, null, selectedTab,
                                onSelectedMainTabChange = { selectedTab = it }, onExternalComposeRequestConsumed = {})
                        }
                    } }
                } }
                for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) for (style in UiStyle.entries) {
                    scenario.onActivity { settings = settings.copy(uiStyle = style, themeMode = mode) }
                    for (tab in 0..2) {
                        scenario.onActivity { selectedTab = tab }
                        instrumentation.waitForIdleSync()
                        // Let the window present the composed frame before sampling its pixels.
                        Thread.sleep(350)
                        val bitmap = instrumentation.uiAutomation.takeScreenshot()
                        try {
                            // Four dp inside the center pane, outside all padded cards and controls.
                            val x = (100 * density).toInt()
                            for (yDp in listOf(70, 200)) {
                                assertEquals("$style $mode tab=$tab y=$yDp must use the common canvas",
                                    expectedCanvas.get(), bitmap.getPixel(x, (yDp * density).toInt()))
                            }
                        } finally { bitmap.recycle() }
                    }
                }
            }
        } finally { instrumentation.runOnMainSync { store.clear() } }
    }

    @Test fun glassRemoteImagesValueStaysBesideItsTitleOnPhone() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        var selected by mutableIntStateOf(0)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitHost(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = UiStyle.LIQUID_GLASS, themeMode = ThemeMode.LIGHT)) {
                    Column(Modifier.width(360.dp).statusBarsPadding().padding(30.dp)) {
                        com.bond.mail.ui.theme.GlassSettingDropdown("远程图片", null,
                            listOf(0 to "仅 Wi-Fi 自动加载", 1 to "始终加载"), selected, { selected = it }, null)
                    }
                }
            } }
            assertTrue(device.wait(Until.hasObject(By.text("仅 Wi-Fi 自动加载")), 5000))
            val title = device.findObject(By.text("远程图片")).visibleBounds
            val value = device.findObject(By.text("仅 Wi-Fi 自动加载")).visibleBounds
            assertTrue("The value must stay to the right of the title", value.left >= title.right)
            assertTrue("The title and value must share a row", kotlin.math.abs(title.centerY() - value.centerY()) < 12)
            device.findObject(By.text("仅 Wi-Fi 自动加载")).click()
            assertTrue(device.wait(Until.hasObject(By.text("始终加载")), 5000))
            device.findObject(By.text("始终加载")).click()
            instrumentation.waitForIdleSync()
            assertEquals(1, selected)
        }
    }

    @Test fun railSwitchesAccountScopeAndOffersAccountSetupInEveryTheme() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val accounts = listOf(com.bond.mail.data.db.AccountEntity("fixture-work", "custom", "work@example.invalid", "Work",
            authType = "password", createdAt = 0),
            com.bond.mail.data.db.AccountEntity("fixture-personal", "custom", "personal@example.invalid", "Personal",
                authType = "password", createdAt = 0))
        var selected by mutableStateOf<String?>(null)
        var style by mutableStateOf(UiStyle.LIQUID_GLASS)
        val addRequested = java.util.concurrent.atomic.AtomicBoolean()
        val config = androidx.test.uiautomator.Configurator.getInstance()
        val previousIdleTimeout = config.waitForIdleTimeout
        config.waitForIdleTimeout = 100
        try {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitHost(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style, themeMode = ThemeMode.LIGHT)) { JsonStringsProvider("en") {
                    TabletNavigationRail(0, accounts, selected, { selected = it }, { addRequested.set(true) }, {}, {}, true)
                } }
            } }
            for (theme in UiStyle.entries) {
                scenario.onActivity { style = theme; selected = null }
                instrumentation.waitForIdleSync()
                assertTrue(device.wait(Until.hasObject(By.descStartsWith("Switch mailbox")), 5000))
                assertFalse("The rail must not render clipped English tab labels", device.hasObject(By.text("Mail")))
                assertTrue(device.hasObject(By.desc("Contacts")))
                device.findObject(By.descStartsWith("Switch mailbox")).click()
                assertTrue(device.wait(Until.hasObject(By.textContains("work@example.invalid")), 5000))
                device.findObject(By.textContains("work@example.invalid")).click()
                instrumentation.waitForIdleSync()
                assertEquals("$theme must select the account", "fixture-work", selected)
                assertTrue(device.wait(Until.hasObject(By.descContains("work@example.invalid")), 5000))
                device.findObject(By.descStartsWith("Switch mailbox")).click()
                assertTrue(device.wait(Until.hasObject(By.text("All Mailboxes")), 5000))
                device.findObject(By.text("All Mailboxes")).click()
                instrumentation.waitForIdleSync()
                assertNull("$theme must restore the combined inbox", selected)
                device.findObject(By.descStartsWith("Switch mailbox")).click()
                assertTrue(device.wait(Until.hasObject(By.text("Add mailbox")), 5000))
                device.findObject(By.text("Add mailbox")).click()
                instrumentation.waitForIdleSync()
                assertTrue(addRequested.getAndSet(false))
            }
        }
        } finally { config.waitForIdleTimeout = previousIdleTimeout }
    }

    @Test fun longSubjectIsMeasuredAgainstTheReaderPane() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val measuredHeight = AtomicReference(0f)
        val measuredWidth = AtomicReference(0f)
        var paneWidth by mutableStateOf(680.dp)
        val subject = "Quarterly project review: design updates, delivery milestones and the next steps for our team"
        val header = MailWebHeader(subject = subject, senderName = "Workspace Test",
            senderAddress = "sender@example.invalid", recipient = "reader@example.invalid",
            dateLabel = "10:13 AM", avatarText = "W")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            awaitHost(scenario)
            scenario.onActivity { activity -> activity.setContent {
                val density = LocalDensity.current
                BondMailTheme(AppSettings(uiStyle = UiStyle.MIUIX)) { JsonStringsProvider("en") {
                    CompositionLocalProvider(LocalMailViewportWidthPx provides with(density) { paneWidth.roundToPx() }) {
                        val layout = rememberMailHeaderLayout(subject)
                        SideEffect {
                            measuredHeight.set(layout.subjectBlockHeight.value)
                            measuredWidth.set(paneWidth.value)
                        }
                        Column(Modifier.width(paneWidth).systemBarsPadding().padding(horizontal = 12.dp)) {
                            MailInformationHeader(header, layout)
                        }
                    }
                } }
            } }
            assertTrue(device.wait(Until.hasObject(By.text("Workspace Test")), 5000))
            instrumentation.waitForIdleSync()
            val wideHeight = measuredHeight.get()
            scenario.onActivity { paneWidth = 320.dp }
            val reflowDeadline = android.os.SystemClock.uptimeMillis() + 5000
            while (measuredWidth.get() != 320f && android.os.SystemClock.uptimeMillis() < reflowDeadline) {
                instrumentation.waitForIdleSync()
                Thread.sleep(16)
            }
            assertEquals("The resized pane must complete a composition", 320f, measuredWidth.get(), .1f)
            assertTrue("A narrower reading pane must reserve more subject height: wide=$wideHeight narrow=${measuredHeight.get()}",
                measuredHeight.get() > wideHeight)
            device.waitForIdle()
            val subjectBounds = device.findObject(By.text(subject)).visibleBounds
            val senderBounds = device.findObject(By.text("Workspace Test")).visibleBounds
            assertTrue("Long subjects must not overlap the sender", subjectBounds.bottom <= senderBounds.top)
        }
    }
}
