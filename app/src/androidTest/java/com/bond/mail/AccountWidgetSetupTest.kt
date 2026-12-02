package com.bond.mail

import android.os.SystemClock
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.loadJsonStrings
import com.bond.mail.widget.WidgetConfigActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Exercise real entry points without saving account edits or adding launcher widgets. */
class AccountWidgetSetupTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val container = (context.applicationContext as MailApplication).container
    private val device = UiDevice.getInstance(instrumentation)

    @Test fun widgetEditorOpensDirectlyAndKeepsSettingsAcrossSizeChanges() = runBlocking {
        val original = container.settings.settings.first()
        val strings = loadJsonStrings(context, original.languageCode)
        try {
            for (style in UiStyle.entries) {
                container.settings.setUiStyle(style)
                ActivityScenario.launch(WidgetConfigActivity::class.java).use { scenario ->
                    assertTrue(device.wait(Until.hasObject(By.text(strings.text("widget_preview_title"))), 15_000))
                    assertTrue(device.hasObject(By.text(strings.text("widget_add"))))
                    assertTrue(device.hasObject(By.text(strings.text("widget_account"))))
                    assertFalse(device.hasObject(By.text(strings.text("widget_add_size", "2 × 2"))))
                    for (size in listOf("2 × 2", "4 × 4", "4 × 2")) {
                        device.findObject(By.text(size)).click()
                        SystemClock.sleep(250)
                        assertTrue(device.hasObject(By.text(strings.text("widget_add"))))
                        assertTrue(device.hasObject(By.text(strings.text("widget_account"))))
                    }
                    scenario.recreate()
                    assertTrue(device.wait(Until.hasObject(By.text(strings.text("widget_preview_title"))), 15_000))
                    device.takeScreenshot(File(context.getExternalFilesDir(null), "widget-editor-$style.png"))
                }
            }
        } finally { container.settings.setUiStyle(original.uiStyle) }
    }

    @Test fun miuixAccountActionsRemainVisibleAboveKeyboard() = runBlocking {
        val original = container.settings.settings.first()
        val strings = loadJsonStrings(context, original.languageCode)
        fun button(text: String): UiObject2 {
            var node = device.findObject(By.text(text))
            while (!node.isClickable && node.parent != null) node = node.parent
            return node
        }
        try {
            container.settings.setUiStyle(UiStyle.MIUIX)
            ActivityScenario.launch(MainActivity::class.java).use {
                assertTrue(device.wait(Until.hasObject(By.desc(strings.text("settings"))), 15_000))
                device.findObjects(By.desc(strings.text("settings")))
                    .maxBy { it.visibleBounds.centerY() }.click()
                assertTrue(device.wait(Until.hasObject(By.text(strings.text("all_mailboxes"))), 5_000))
                SystemClock.sleep(500)
                device.findObject(By.desc(strings.text("expand_accounts"))).click()
                SystemClock.sleep(500)
                val headingBottom = device.findObject(By.text(strings.text("all_mailboxes"))).visibleBounds.bottom
                device.findObjects(By.desc(strings.text("more")))
                    .filter { it.visibleBounds.centerY() > headingBottom }
                    .minBy { it.visibleBounds.centerY() }.click()
                assertTrue(device.wait(Until.hasObject(By.text(strings.text("edit_mail_account"))), 5_000))
                device.findObject(By.text(strings.text("edit_mail_account"))).click()
                assertTrue(device.wait(Until.hasObject(By.text(strings.text("account_authorization"))), 5_000))
                SystemClock.sleep(500)
                val save = button(strings.text("save")).visibleBounds
                val cancel = button(strings.text("cancel")).visibleBounds
                assertTrue("Dialog actions have matching widths", kotlin.math.abs(cancel.width() - save.width()) <= 3)
                assertTrue("Dialog actions have matching heights", kotlin.math.abs(cancel.height() - save.height()) <= 3)
                device.takeScreenshot(File(context.getExternalFilesDir(null), "account-editor-MIUIX.png"))
                assertFalse(device.hasObject(By.text(strings.text("replace_authorization_code"))))
                device.findObject(By.text(strings.text("account_authorization"))).click()
                assertTrue(device.wait(Until.hasObject(By.text(strings.text("replace_authorization_code"))), 5_000))
                device.findObject(By.text(strings.text("replace_authorization_code"))).click()
                SystemClock.sleep(700)
                val visibleSave = button(strings.text("save")).visibleBounds
                assertTrue("Save stays above the keyboard", visibleSave.height() > 0 && visibleSave.bottom < device.displayHeight * .75)
                device.takeScreenshot(File(context.getExternalFilesDir(null), "account-editor-keyboard.png"))
                device.pressBack()
                SystemClock.sleep(300)
                device.findObject(By.text(strings.text("cancel"))).click()
            }
        } finally { container.settings.setUiStyle(original.uiStyle) }
    }
}
