package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.GlassSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.AiSettingsScreen
import com.bond.mail.ui.components.ReplySkillsScreen
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.i18n.loadJsonStrings
import com.bond.mail.ui.screens.*
import com.bond.mail.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GlassChromeTest {
    @Test fun secondaryPagesScrollUnderChromeAndBackdropIsVisible() = auditSecondaryChrome(UiStyle.LIQUID_GLASS)

    @Test fun miuixSecondaryPagesUseTheSharedFadingBackdrop() = auditSecondaryChrome(UiStyle.MIUIX)

    private fun auditSecondaryChrome(style: UiStyle) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val device = UiDevice.getInstance(instrumentation)
        val page = mutableStateOf(0)
        val strings = loadJsonStrings(context, "en")
        val titles = listOf("about", "verification_rules", "glass_adjustments", "ai_settings", "ai_skills_title", "select_provider_title")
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
                BondMailTheme(AppSettings(uiStyle = style, themeMode = ThemeMode.DARK)) {
                    JsonStringsProvider("en") { key(page.value) {
                        when (page.value) {
                            0 -> AboutScreen({}, false, false, {}, {}, {}, {}, {}, {})
                            1 -> VerificationRulesScreen {}
                            2 -> GlassSettingsScreen(GlassSettings(), {}, {})
                            3 -> AiSettingsScreen(onBack = {})
                            4 -> ReplySkillsScreen(onDismiss = {})
                            5 -> ProviderPickerScreen({}, {})
                            else -> BondPageScaffold(topBar = { BondTopAppBar("Backdrop test ${page.value}") }) { padding ->
                                if (page.value == 6) {
                                    LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                                        item { Box(Modifier.fillMaxWidth().height(1800.dp).background(Color.Green)) }
                                    }
                                } else {
                                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                                        if (page.value == 8) repeat(100) {
                                            Text("Language Language Language Language Language", color = Color.Blue,
                                                fontSize = 16.sp, maxLines = 1, modifier = Modifier.height(24.dp))
                                        } else Box(Modifier.fillMaxWidth().height(1800.dp).background(Color.Green))
                                    }
                                }
                            }
                        }
                    } }
                }
            } }
            titles.forEachIndexed { index, title ->
                instrumentation.runOnMainSync { page.value = index }
                assertTrue("Missing $title", device.wait(Until.hasObject(By.text(strings.text(title))), 7000))
                device.waitForIdle()
                device.findObject(By.scrollable(true))?.let {
                    // Accessibility excludes the area obscured by the header. Verify the
                    // actual rendered underlap with the pixel assertion below instead.
                    device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
                        device.displayWidth / 2, device.displayHeight / 3, 40)
                }
                android.os.SystemClock.sleep(400)
                device.takeScreenshot(File(context.getExternalFilesDir(null), "chrome-page-$style-$index.png"))
            }
            for (fixture in 6..8) {
            val fixtureTitle = "Backdrop test $fixture"
            instrumentation.runOnMainSync { page.value = fixture }
            assertTrue(device.wait(Until.hasObject(By.text(fixtureTitle)), 7000))
            device.waitForIdle()
            val title = device.findObject(By.text(fixtureTitle)).visibleBounds
            val x = device.displayWidth * 4 / 5
            val y = title.centerY()
            val before = instrumentation.uiAutomation.takeScreenshot()!!.getPixel(x, y)
            device.swipe(device.displayWidth / 2, device.displayHeight * 3 / 4,
                device.displayWidth / 2, device.displayHeight / 3, 40)
            device.waitForIdle()
            android.os.SystemClock.sleep(500)
            assertTrue("Scroll fixture $fixture must move the title out of view",
                device.awaitChromeVisibility(fixtureTitle, false))
            // Reveal the bar while keeping the green body behind it.
            device.swipe(device.displayWidth / 2, device.displayHeight / 3,
                device.displayWidth / 2, device.displayHeight / 3 + 300, 100)
            assertTrue(device.wait(Until.hasObject(By.text(fixtureTitle)), 5000))
            device.waitForIdle()
            android.os.SystemClock.sleep(400)
            assertTrue("Scroll fixture $fixture must reveal the title on reverse scroll",
                device.awaitChromeVisibility(fixtureTitle, true))
            val screenshot = instrumentation.uiAutomation.takeScreenshot()!!
            val after = screenshot.getPixel(x, y)
            if (style == UiStyle.MIUIX && fixture != 8) {
                assertTrue("MIUIX title must suppress strong background colors",
                    android.graphics.Color.green(after) - android.graphics.Color.green(before) < 25)
            }
            if (fixture == 8) {
                // Transparent text in the recorded content must not leak its original sharp
                // glyph through the blurred image. The page color must be part of the source.
                // MIUIX intentionally exposes content at the fading bottom edge; sample the
                // solid upper title area rather than treating that fade as a glass surface.
                val sampleBottom = if (style == UiStyle.MIUIX) title.centerY() else title.bottom - 2
                var strongestBlue = 0
                for (px in device.displayWidth * 3 / 4 until device.displayWidth * 9 / 10 step 2) {
                    for (py in title.top + 2 until sampleBottom step 2) {
                        strongestBlue = maxOf(strongestBlue, android.graphics.Color.blue(screenshot.getPixel(px, py)))
                    }
                }
                assertTrue("Sharp blue labels must be obscured by $style chrome: $strongestBlue", strongestBlue < 100)
                screenshot.recycle()
                continue
            }
            screenshot.recycle()
            val minimumTint = if (style == UiStyle.MIUIX) 2 else 40
            assertTrue("Fixture $fixture must tint the header: before=$before, after=$after",
                android.graphics.Color.green(after) > android.graphics.Color.green(before) + minimumTint)
            assertTrue("The header must sample the green body",
                android.graphics.Color.green(after) > android.graphics.Color.red(after) + minimumTint)
            }
        }
    }
}
