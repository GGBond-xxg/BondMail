package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Surface
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.i18n.loadJsonStrings
import com.bond.mail.ui.screens.*
import com.bond.mail.ui.theme.BondMailTheme
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class SecondaryChromeTest {
    @Test fun aboutFamilyHasInlineBackAndEdgeToEdgeLists() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val device = UiDevice.getInstance(instrumentation)
        fun bounds(selector: BySelector): android.graphics.Rect {
            val deadline = android.os.SystemClock.uptimeMillis() + 5000
            while (android.os.SystemClock.uptimeMillis() < deadline) {
                try {
                    device.findObject(selector)?.visibleBounds?.let { if (!it.isEmpty) return it }
                } catch (_: StaleObjectException) {
                    // Theme/page recomposition can replace an accessibility node between reads.
                }
                android.os.SystemClock.sleep(100)
            }
            error("No stable bounds for $selector")
        }
        val strings = loadJsonStrings(context, "en")
        val style = mutableStateOf(UiStyle.MIUIX)
        val page = mutableStateOf(0)
        val titles = listOf("about", "sponsor_title", "ai_disclaimer_title", "open_source_licenses", "app_license", "privacy_policy")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = android.os.SystemClock.uptimeMillis() + 20_000
            while (!installed && android.os.SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity { activity -> installed = MainActivity::class.java
                    .getDeclaredField("contentInstalled").apply { isAccessible = true }.getBoolean(activity) }
                if (!installed) android.os.SystemClock.sleep(100)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style.value, themeMode = ThemeMode.DARK)) {
                    Surface { JsonStringsProvider("en") { key(style.value, page.value) {
                        when (page.value) {
                            0 -> AboutScreen({}, false, false, {}, {}, {}, {}, {}, {})
                            1 -> SponsorshipScreen {}
                            2 -> AboutNoticeScreen("ai_disclaimer") {}
                            3 -> OpenSourceLicensesScreen {}
                            4 -> AppLicenseScreen {}
                            else -> PrivacyPolicyScreen {}
                        }
                    } } }
                }
            } }
            UiStyle.entries.forEach { uiStyle ->
                titles.forEachIndexed { index, titleKey ->
                    instrumentation.runOnMainSync { style.value = uiStyle; page.value = index }
                    instrumentation.waitForIdleSync()
                    assertTrue(device.wait(Until.hasObject(By.text(strings.text(titleKey))), 7000))
                    assertTrue(device.wait(Until.hasObject(By.desc(strings.text("back"))), 7000))
                    device.waitForIdle()
                    android.os.SystemClock.sleep(350)
                    val titleBounds = bounds(By.text(strings.text(titleKey)))
                    val backBounds = bounds(By.desc(strings.text("back")))
                    assertTrue("$uiStyle/$titleKey back and title must be side by side",
                        abs(titleBounds.centerY() - backBounds.centerY()) < 24 && backBounds.centerX() < titleBounds.left)
                    assertTrue("$uiStyle/$titleKey title must stay next to the back arrow",
                        titleBounds.left < device.displayWidth / 4)
                    assertTrue("$uiStyle/$titleKey list must draw behind the gesture bar",
                        bounds(By.scrollable(true)).bottom >= device.displayHeight - 2)
                    device.takeScreenshot(File(context.getExternalFilesDir(null), "followup-about-$uiStyle-$index.png"))
                    if (index == 0 || index == 5) {
                        val titleSelector = By.text(strings.text(titleKey))
                        device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
                            device.displayWidth / 2, device.displayHeight / 3, 70)
                        device.waitForIdle()
                        android.os.SystemClock.sleep(350)
                        assertTrue("$uiStyle/$titleKey title should hide while reading",
                            device.awaitChromeVisibility(strings.text(titleKey), false))
                        device.swipe(device.displayWidth / 2, device.displayHeight / 3,
                            device.displayWidth / 2, device.displayHeight * 3 / 4, 70)
                        device.waitForIdle()
                        android.os.SystemClock.sleep(350)
                        assertTrue("$uiStyle/$titleKey title should return on reverse scroll",
                            device.awaitChromeVisibility(strings.text(titleKey), true))
                    }
                }
            }
        }
    }
}
