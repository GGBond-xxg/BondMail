package com.bond.mail

import androidx.activity.BackEventCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.UiDevice
import com.bond.mail.data.model.visibleEmail
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.loadJsonStrings
import com.bond.mail.widget.WidgetStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Uses existing mailboxes without creating, editing or deleting account data. */
@RunWith(AndroidJUnit4::class)
class DrawerNavigationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val container = (context.applicationContext as MailApplication).container
    private val device = UiDevice.getInstance(instrumentation)

    @Test fun collapsingMainTitlesAndSettingsAccountSelection() = runBlocking {
        val original = container.settings.settings.first()
        val strings = loadJsonStrings(context, original.languageCode)
        val store = WidgetStore(context)
        val originalAccount = store.lastAccount()
        val accounts = container.database.accountDao().allNow()
        assertTrue("Requires an existing mailbox", accounts.isNotEmpty())
        fun clickText(text: String) {
            val node = device.wait(Until.findObject(By.text(text)), 7000)
            assertNotNull("Visible text missing: $text", node)
            node.click()
        }
        fun settle() { device.waitForIdle(); android.os.SystemClock.sleep(650) }
        fun tab(key: String) {
            val target = (device.findObjects(By.desc(strings.text(key))) + device.findObjects(By.text(strings.text(key))))
                .maxBy { it.visibleBounds.centerY() }
            var button = target
            while (!button.isClickable && button.parent != null) button = button.parent
            button.click()
            settle()
            device.takeScreenshot(File(context.getExternalFilesDir(null), "followup-main-after-tab-$key.png"))
        }
        fun headerTop(key: String): Int {
            val deadline = android.os.SystemClock.uptimeMillis() + 5000
            while (device.findObjects(By.text(strings.text(key))).none { it.visibleBounds.top < device.displayHeight / 4 } &&
                android.os.SystemClock.uptimeMillis() < deadline) android.os.SystemClock.sleep(200)
            val title = device.findObjects(By.text(strings.text(key)))
                .minBy { it.visibleBounds.top }.visibleBounds
            assertTrue("$key title must remain at the top", title.top < device.displayHeight / 4)
            return title.top
        }
        fun assertHeaderHidden(key: String) {
            assertTrue("$key header should hide after scrolling", device.findObjects(By.text(strings.text(key)))
                .none { it.visibleBounds.top < device.displayHeight / 4 && it.visibleBounds.height() > 0 })
        }
        fun clickDescription(description: String) {
            val deadline = android.os.SystemClock.uptimeMillis() + 7000
            while (android.os.SystemClock.uptimeMillis() < deadline) {
                try {
                    device.findObject(By.desc(description))?.let { it.click(); return }
                } catch (_: StaleObjectException) {
                    // Theme/press animations may replace a node between lookup and click.
                }
                android.os.SystemClock.sleep(100)
            }
            error("No stable control: $description")
        }
        fun expandAccounts() {
            clickDescription(strings.text("expand_accounts"))
            settle()
        }
        fun swipeUp() { device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
            device.displayWidth / 2, device.displayHeight / 3, 30); settle() }
        fun swipeDown() { device.swipe(device.displayWidth / 2, device.displayHeight / 3,
            device.displayWidth / 2, device.displayHeight * 3 / 4, 30); settle() }
        fun screenshot(name: String) {
            device.takeScreenshot(File(context.getExternalFilesDir(null), "followup-main-$name.png"))
        }
        try {
            for (style in UiStyle.entries) {
                container.settings.setUiStyle(style)
                ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                    settle()
                    val top = headerTop("mail")
                    assertFalse(device.hasObject(By.desc(strings.text("open_navigation_drawer"))))
                    screenshot("mail-$style")
                    repeat(2) { swipeUp() }
                    assertHeaderHidden("mail")
                    screenshot("mail-scrolled-$style")
                    repeat(2) { swipeDown() }
                    tab("contacts")
                    assertEquals(top, headerTop("contacts"))
                    screenshot("contacts-$style")
                    repeat(2) { swipeUp() }
                    assertHeaderHidden("contacts")
                    screenshot("contacts-scrolled-$style")
                    repeat(2) { swipeDown() }
                    tab("settings")
                    assertEquals(top, headerTop("settings"))
                    assertTrue(device.wait(Until.hasObject(By.desc(strings.text("expand_accounts"))), 7000))
                    screenshot("settings-$style")
                    if (style == UiStyle.LIQUID_GLASS) {
                        val lineHeight = device.findObject(By.text(strings.text("language"))).visibleBounds.height()
                        device.findObjects(By.text(strings.text("follow_system"))).forEach { value ->
                            assertTrue("Short dropdown values must stay on one line",
                                value.visibleBounds.height() <= lineHeight * 1.25f)
                        }
                    }
                    repeat(3) { swipeUp() }
                    assertHeaderHidden("settings")
                    screenshot("settings-scrolled-$style")
                    repeat(6) { swipeDown() }
                    assertFalse("Account rows start collapsed", device.hasObject(By.text(accounts.first().visibleEmail)))
                    accounts.take(2).forEach { account ->
                        expandAccounts()
                        clickText(account.visibleEmail)
                        settle()
                        assertEquals(account.id, store.lastAccount())
                        assertEquals(top, headerTop("mail"))
                        tab("settings")
                    }
                    expandAccounts()
                    clickText(strings.text("all_mail"))
                    settle()
                    assertNull(store.lastAccount())
                    assertEquals(top, headerTop("mail"))
                    tab("settings")
                    assertFalse(device.hasObject(By.text(strings.text("add_mailbox"))))
                    clickDescription(strings.text("add_mailbox"))
                    settle()
                    assertTrue(device.wait(Until.hasObject(By.text(strings.text("select_provider_title"))), 7000))
                    scenario.onActivity {
                        it.onBackPressedDispatcher.dispatchOnBackStarted(BackEventCompat(0f, 700f, 0f, BackEventCompat.EDGE_LEFT))
                        it.onBackPressedDispatcher.dispatchOnBackProgressed(BackEventCompat(300f, 700f, .75f, BackEventCompat.EDGE_LEFT))
                        it.onBackPressedDispatcher.dispatchOnBackCancelled()
                    }
                    settle()
                    device.pressBack()
                    settle()
                    assertEquals(top, headerTop("settings"))
                    assertTrue(device.wait(Until.hasObject(By.text(strings.text("all_mailboxes"))), 7000))
                }
            }
        } finally {
            container.settings.setUiStyle(original.uiStyle)
            store.rememberAccount(originalAccount)
        }
    }
}
