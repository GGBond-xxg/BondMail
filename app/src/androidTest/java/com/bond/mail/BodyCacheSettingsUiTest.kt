package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.BodyCacheLimitDialog
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.theme.BondDialogHost
import com.bond.mail.ui.theme.BondMailTheme
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class BodyCacheSettingsUiTest {
    @Test fun numberEditorValidatesAndSavesInAllThreeStylesAndBothColorModes() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val device=UiDevice.getInstance(instrumentation)
        val settings=mutableStateOf(AppSettings())
        val open=mutableStateOf(false)
        val saved=AtomicInteger(-1)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed=false
            val deadline=System.currentTimeMillis()+20_000
            while (!installed && System.currentTimeMillis()<deadline) {
                scenario.onActivity { installed=MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible=true }.getBoolean(it) }
                if (!installed) Thread.sleep(50)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(settings.value) { JsonStringsProvider("zh") {
                    Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
                        key(settings.value.uiStyle,settings.value.themeMode) {
                            BondDialogHost(open.value) {
                                BodyCacheLimitDialog(100,onSave={ saved.set(it);open.value=false },onDismiss={open.value=false})
                            }
                        }
                    }
                } }
            } }
            for (style in UiStyle.entries) for (mode in listOf(ThemeMode.LIGHT,ThemeMode.DARK)) {
                saved.set(-1)
                instrumentation.runOnMainSync {
                    settings.value=AppSettings(uiStyle=style,themeMode=mode,dynamicColor=false)
                    open.value=true
                }
                assertTrue("Editor appears for $style/$mode",device.wait(Until.hasObject(By.clazz("android.widget.EditText")),5000))
                instrumentation.waitForIdleSync();Thread.sleep(500)
                if (style == UiStyle.MIUIX) {
                    fun actionBounds(label: String): android.graphics.Rect {
                        var node = device.findObject(By.text(label))!!
                        while (!node.isClickable && node.parent != null) node = node.parent
                        assertTrue("$label is a button", node.isClickable)
                        return node.visibleBounds
                    }
                    val cancel = actionBounds("取消")
                    val save = actionBounds("保存")
                    assertEquals("Actions share a row in $mode", cancel.top, save.top)
                    assertEquals("Actions share a height in $mode", cancel.height(), save.height())
                    assertTrue("Actions have equal widths in $mode", kotlin.math.abs(cancel.width() - save.width()) <= 1)
                    assertTrue("Actions fill their half of the dialog in $mode", cancel.width() > device.displayWidth * 0.32)
                    assertTrue("Cancel precedes save with a gap in $mode", cancel.right < save.left)
                }
                val shot=instrumentation.uiAutomation.takeScreenshot()
                java.io.File(instrumentation.targetContext.getExternalFilesDir(null),"cache-settings-$style-$mode.png")
                    .outputStream().use { shot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                shot.recycle()
                val field=device.findObject(By.clazz("android.widget.EditText"))!!
                field.text="0"
                assertTrue(device.wait(Until.hasObject(By.text("请输入 1–10000 之间的整数")),3000))
                device.findObject(By.text("保存"))?.click()
                Thread.sleep(150)
                assertEquals("Invalid input must not save",-1,saved.get())
                field.text="42"
                instrumentation.waitForIdleSync()
                device.waitForIdle()
                var saveBounds: android.graphics.Rect? = null
                val buttonBy = System.currentTimeMillis() + 3000
                while (saveBounds == null && System.currentTimeMillis() < buttonBy) {
                    try { saveBounds = device.findObject(By.text("保存"))?.visibleBounds }
                    catch (_: androidx.test.uiautomator.StaleObjectException) { Thread.sleep(30) }
                }
                assertNotNull("Save button remains available for $style/$mode", saveBounds)
                val bounds = saveBounds!!
                device.click(bounds.centerX(), bounds.centerY())
                val savedBy=System.currentTimeMillis()+3000
                while (saved.get()!=42 && System.currentTimeMillis()<savedBy) Thread.sleep(30)
                assertEquals("Valid input saves for $style/$mode",42,saved.get())
                instrumentation.waitForIdleSync();Thread.sleep(450)
            }
        }
    }
}
