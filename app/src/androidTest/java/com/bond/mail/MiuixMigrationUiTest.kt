package com.bond.mail

import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.GroupedListSurface
import com.bond.mail.ui.components.MailContentDefaults
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.theme.*
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Native controls and persistent dock against a real sampled background; no account/prefs writes. */
@RunWith(AndroidJUnit4::class)
class MiuixMigrationUiTest {
    @Test fun nativeControlsDockCancellationAndReaderRoundTrip() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var selected by mutableIntStateOf(0)
        var choice by mutableIntStateOf(0)
        var reader by mutableStateOf(false)
        var dialog by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        var sample by mutableStateOf(true)
        var field by mutableStateOf("")
        var navCalls = 0
        var composeCalls = 0
        var replies = 0
        var forwards = 0
        var shares = 0
        var deletes = 0
        val readerActions = ReaderDockActions("fixture", { replies++ }, { forwards++ }, { shares++ }, { deletes++ })
        fun settle() { instrumentation.waitForIdleSync(); SystemClock.sleep(500) }
        fun click(description: String) {
            checkNotNull(device.wait(Until.findObject(By.desc(description)), 5_000)).click(); settle()
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = SystemClock.uptimeMillis() + 20_000
            while (!installed && SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it) }
                if (!installed) SystemClock.sleep(100)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = UiStyle.MIUIX, themeMode = mode)) {
                    JsonStringsProvider("en") {
                        val backdrop = rememberLayerBackdrop()
                        Box(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize().layerBackdrop(backdrop)
                                .background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("MIUIX migration", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                                MiuixSettingsCard {
                                    MiuixDropdownSetting("Display", labels = listOf("Standard", "Compact"), selectedIndex = choice,
                                        onSelectedIndexChange = { index, _ -> choice = index })
                                    MiuixSwitchSetting("Notifications", "Native switch", enabled, { enabled = it })
                                }
                                BondFormField(field, { field = it }, Modifier.fillMaxWidth(), label = { Text("Name", color = MaterialTheme.colorScheme.onSurface) }, singleLine = true)
                                Column {
                                    repeat(3) { index ->
                                        GroupedListSurface(MailContentDefaults.animatedItemShape(index, 3, false),
                                            MaterialTheme.colorScheme.surface, onClick = {}, showDivider = index < 2) {
                                            Text("Grouped row ${index + 1}", Modifier.fillMaxWidth().padding(20.dp))
                                        }
                                    }
                                }
                                BondSecondaryButton({ dialog = true }) { Text("Open dialog") }
                                Spacer(Modifier.weight(1f))
                                Row(Modifier.fillMaxWidth().height(100.dp)) {
                                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF287AD0)))
                                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF9C426F)))
                                }
                            }
                            CompositionLocalProvider(LocalMiuixBackdrop provides backdrop.takeIf { sample }) {
                                AppBottomDock(selected, { selected = it; navCalls++ }, { composeCalls++ },
                                    readerMode = reader, readerActions = readerActions,
                                    modifier = Modifier.align(Alignment.BottomCenter))
                            }
                            if (dialog) BondAlertDialog({ dialog = false }, title = { Text("Native dialog") },
                                text = { Text("Dialog content") }, confirmButton = {
                                    BondTextAction("Done", { dialog = false }, primary = true)
                                })
                        }
                    }
                }
            } }
            settle()
            checkNotNull(device.wait(Until.findObject(By.text("Standard")), 5_000)).click()
            checkNotNull(device.wait(Until.findObject(By.text("Compact")), 5_000)).click()
            settle(); instrumentation.runOnMainSync { assertEquals(1, choice) }
            checkNotNull(device.findObject(By.text("Open dialog"))).click()
            assertTrue(device.wait(Until.hasObject(By.text("Native dialog")), 5_000))
            checkNotNull(device.findObject(By.text("Done"))).click(); settle()
            for (theme in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
                instrumentation.runOnMainSync { mode = theme; reader = false; sample = true }
                settle()
                for (label in listOf("Settings", "Mail", "Contacts")) click(label)
                instrumentation.runOnMainSync { assertEquals(1, selected) }
                click("Compose")
                // Interrupt native selection movement with rapid taps, then drag to the last tab.
                for (label in listOf("Settings", "Mail", "Contacts")) {
                    checkNotNull(device.findObject(By.desc(label))).click()
                }
                settle(); instrumentation.runOnMainSync { assertEquals(1, selected) }
                val from = checkNotNull(device.findObject(By.desc("Mail"))).visibleBounds
                val to = checkNotNull(device.findObject(By.desc("Settings"))).visibleBounds
                device.swipe(from.centerX(), from.centerY(), to.centerX(), to.centerY(), 18)
                settle(); instrumentation.runOnMainSync { assertEquals(2, selected) }
                click("Contacts")
                val tab = checkNotNull(device.findObject(By.desc("Settings"))).visibleBounds
                val before = navCalls
                val down = SystemClock.uptimeMillis()
                fun touch(action: Int) {
                    val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                        tab.exactCenterX(), tab.exactCenterY(), 0)
                    instrumentation.uiAutomation.injectInputEvent(event, true); event.recycle()
                }
                touch(MotionEvent.ACTION_DOWN); SystemClock.sleep(350); touch(MotionEvent.ACTION_CANCEL); settle()
                instrumentation.runOnMainSync { assertEquals(before, navCalls); assertEquals(1, selected) }
                assertTrue(device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), "miuix-native-$theme.png")))
                instrumentation.runOnMainSync { reader = true }; settle()
                click("Reply"); click("Forward"); click("Share"); click("Delete")
                instrumentation.runOnMainSync { reader = false }; settle()
                assertTrue(device.wait(Until.hasObject(By.desc("Mail")), 5_000))
                assertEquals(1, device.findObjects(By.desc("Mail")).size)
                assertFalse("Dock captions must remain hidden", device.hasObject(By.text("Mail")))
                instrumentation.runOnMainSync { sample = false }; settle()
                assertTrue(device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), "miuix-fallback-$theme.png")))
            }
            instrumentation.runOnMainSync {
                assertEquals(2, composeCalls); assertEquals(2, replies); assertEquals(2, forwards)
                assertEquals(2, shares); assertEquals(2, deletes)
            }
        }
    }
}
