package com.bond.mail

import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.BondTransientMessage
import com.bond.mail.ui.components.TranslationSettingsDialog
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.ElasticRefreshContainer
import com.bond.mail.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class UiRepairRegressionTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private fun settle() { instrumentation.waitForIdleSync(); SystemClock.sleep(450) }
    private fun initialized(scenario: ActivityScenario<MainActivity>) {
        val deadline = SystemClock.uptimeMillis() + 20_000
        var ready = false
        while (!ready && SystemClock.uptimeMillis() < deadline) {
            scenario.onActivity { ready = MainActivity::class.java.getDeclaredField("contentInstalled")
                .apply { isAccessible = true }.getBoolean(it) }
            if (!ready) SystemClock.sleep(100)
        }
        assertTrue("Main content initialized", ready)
    }
    private fun capture(name: String) {
        device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), name))
    }

    @Test fun listRemainsScrollableDuringAndAfterRefreshInEveryTheme() {
        val style = mutableStateOf(UiStyle.MIUIX)
        var refreshing by mutableStateOf(false)
        var refreshCount = 0
        lateinit var list: LazyListState
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            initialized(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style.value)) {
                    JsonStringsProvider("en") {
                        key(style.value) {
                            list = rememberLazyListState()
                            ElasticRefreshContainer(refreshing, { refreshCount++; refreshing = true },
                                modifier = Modifier.fillMaxSize(), indicatorTop = 60.dp) {
                                LazyColumn(Modifier.fillMaxSize(), state = list, overscrollEffect = null,
                                    contentPadding = PaddingValues(top = 80.dp)) {
                                    items(80) { Text("Mail $it", Modifier.fillMaxWidth().height(64.dp)) }
                                }
                            }
                        }
                    }
                }
            } }
            for (theme in UiStyle.entries) {
                instrumentation.runOnMainSync { style.value = theme; refreshing = false }
                settle()
                val before = refreshCount
                val x = device.displayWidth / 2
                val h = device.displayHeight
                device.swipe(x, h / 4, x, h * 4 / 5, 40)
                assertTrue("$theme triggers refresh", device.wait(Until.hasObject(By.desc("Refreshing…")), 4_000))
                settle()
                instrumentation.runOnMainSync { assertEquals(before + 1, refreshCount) }
                device.swipe(x, h * 4 / 5, x, h / 3, 30)
                settle()
                var first = 0
                instrumentation.runOnMainSync {
                    first = list.firstVisibleItemIndex
                    assertTrue("$theme can scroll while sync is still running", first > 0)
                    assertTrue(refreshing)
                    refreshing = false
                }
                settle()
                assertTrue(device.wait(Until.gone(By.desc("Refreshing…")), 3_000))
                device.swipe(x, h * 4 / 5, x, h / 3, 30)
                settle()
                instrumentation.runOnMainSync { assertTrue("$theme scrolls after completion", list.firstVisibleItemIndex > first) }
                capture("repair-refresh-${theme.name}.png")
            }
        }
    }

    private fun actionBounds(label: String): android.graphics.Rect {
        var node: UiObject2 = device.findObject(By.text(label)) ?: error("Missing $label")
        repeat(4) {
            if (node.isClickable || node.className == "android.widget.Button") return node.visibleBounds
            node = node.parent ?: return node.visibleBounds
        }
        return node.visibleBounds
    }

    @Test fun translationActionsFillTheirRowsAndFooterHalves() {
        var style by mutableStateOf(UiStyle.MIUIX)
        var showDialog by mutableStateOf(true)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            initialized(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style)) {
                    JsonStringsProvider("zh") {
                        BondDialogHost(showDialog) { TranslationSettingsDialog { showDialog = false } }
                    }
                }
            } }
            for (theme in UiStyle.entries) {
                instrumentation.runOnMainSync { showDialog = false }
                settle()
                instrumentation.runOnMainSync { style = theme; showDialog = true }
                assertTrue(device.wait(Until.hasObject(By.text("保存")), 5_000))
                settle()
                val cancel = actionBounds("取消")
                val save = actionBounds("保存")
                val test = actionBounds("测试连接")
                val delete = actionBounds("删除此服务的密钥")
                println("$theme cancel=$cancel save=$save test=$test delete=$delete")
                assertTrue("$theme footer aligned", kotlin.math.abs(cancel.centerY() - save.centerY()) < 5)
                assertTrue("$theme equal footer widths", kotlin.math.abs(cancel.width() - save.width()) <= 4)
                assertTrue("$theme half-width buttons", cancel.width() > device.displayWidth * .25)
                assertTrue("$theme test fills row", test.width() >= cancel.width() + save.width() - 4)
                assertTrue("$theme delete fills row", delete.width() >= cancel.width() + save.width() - 4)
                capture("repair-translation-${theme.name}.png")
            }
        }
    }

    @Test fun transientFeedbackIsConsumedAndDoesNotBecomePersistentPageText() {
        var message by mutableStateOf<String?>("Configure translation credentials")
        var consumed = 0
        var busy by mutableStateOf(false)
        var style by mutableStateOf(UiStyle.MIUIX)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            initialized(scenario)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style)) {
                    JsonStringsProvider("en") {
                        BondTransientMessage(message) { message = null; consumed++ }
                        Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp)) {
                            Text("Feedback fixture")
                            BondPrimaryButton({}, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                BondButtonLabel("Save", busy)
                            }
                        }
                    }
                }
            } }
            settle()
            instrumentation.runOnMainSync { assertNull(message); assertEquals(1, consumed) }
            SystemClock.sleep(3_500)
            assertFalse("Feedback disappears", device.hasObject(By.text("Configure translation credentials")))
            for (theme in UiStyle.entries) {
                instrumentation.runOnMainSync { style = theme; busy = true }
                settle()
                assertTrue(device.hasObject(By.desc("Save")))
                assertFalse("Busy action has no wrapping label", device.hasObject(By.text("Save")))
                capture("repair-busy-${theme.name}.png")
            }
            instrumentation.runOnMainSync { message = "Configure translation credentials" }
            settle()
            instrumentation.runOnMainSync { assertEquals("Same error can be shown again", 2, consumed) }
        }
    }
}
