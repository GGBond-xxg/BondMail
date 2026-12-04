package com.bond.mail

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.AttachFile
import com.bond.mail.ui.screens.MessageFloatingIconAction
import com.bond.mail.ui.screens.VerificationCodeAction
import com.bond.mail.data.db.MessageEntity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.mail.TranslatedHtmlMail
import com.bond.mail.data.mail.TranslationProvider
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.ui.theme.BondMailTheme
import com.bond.mail.ui.components.InlineMailTranslationState
import com.bond.mail.ui.components.InlineTranslationSelectors
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.motion.animateChromeOffset
import com.bond.mail.ui.motion.floatingActionBottomPadding
import com.bond.mail.ui.screens.MessageActionDock
import com.bond.mail.ui.screens.MessageTranslationActions
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class InlineTranslationLayoutTest {
    @Test fun floatingTranslationActionsFollowNavigationAndKeepOriginalToggle() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val visible = mutableStateOf(true)
        val zoomed = mutableStateOf(true)
        val imagesPending = mutableStateOf(true)
        val attachmentPending = mutableStateOf(true)
        val verificationAvailable = mutableStateOf(true)
        val copyResult = mutableStateOf<Boolean?>(null)
        val context = instrumentation.targetContext
        val container = (context.applicationContext as MailApplication).container
        val fixture = MessageEntity(id = "translation-controls-offline", accountId = "offline", folderType = "INBOX",
            remoteFolder = "INBOX", remoteUid = 0, senderName = "Offline Test", senderAddress = "test@example.invalid",
            subject = "Verification code", preview = "", bodyText = "Your verification code is 817263", bodyHtml = null,
            receivedAt = 0, unread = false, starred = false, hasAttachments = false)
        val settings = mutableStateOf(AppSettings(uiStyle = UiStyle.MATERIAL3))
        val state = InlineMailTranslationState(TranslationProvider.GOOGLE, "zh").apply {
            result = TranslatedHtmlMail("离线测试", "<p>模拟译文，不使用任何密钥。</p>")
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            // MainActivity installs its content after asynchronous preload; wait for that
            // boundary before replacing it, otherwise it can overwrite the test surface.
            var installed = false
            val deadline = android.os.SystemClock.uptimeMillis() + 10_000
            while (!installed && android.os.SystemClock.uptimeMillis() < deadline) {
                scenario.onActivity { activity ->
                    val field = MainActivity::class.java.getDeclaredField("contentInstalled").apply { isAccessible = true }
                    installed = field.getBoolean(activity)
                }
                if (!installed) Thread.sleep(100)
            }
            assertTrue("Main content initialized", installed)
            scenario.onActivity { activity ->
                activity.setContent {
                    BondMailTheme(settings.value) {
                        JsonStringsProvider("zh") {
                            Surface {
                                Box(Modifier.fillMaxSize()) {
                                    Row(Modifier.statusBarsPadding().align(Alignment.TopEnd)) { InlineTranslationSelectors(state) }
                                    val bottom = floatingActionBottomPadding(visible.value)
                                    val offset = animateChromeOffset(visible.value, 124.dp, "test-dock")
                                    MessageTranslationActions(state, true,
                                        Modifier.align(Alignment.BottomCenter).widthIn(max = com.bond.mail.ui.theme.BottomDockDefaults.MaxWidth).navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = bottom),
                                        attachmentAction = if (attachmentPending.value) { {
                                            MessageFloatingIconAction(Icons.Default.AttachFile, "Download attachments",
                                                onClick = { attachmentPending.value = false })
                                        } } else null,
                                        extraAction = if (imagesPending.value) { {
                                            MessageFloatingIconAction(Icons.Default.Image, "Load images", onClick = { imagesPending.value = false })
                                        } } else null,
                                        verificationAction = if (verificationAvailable.value) { { VerificationCodeAction(fixture, container, onResult = { copied ->
                                            copyResult.value = copied
                                        }) } } else null,
                                        zoomResetAction = if (zoomed.value) { {
                                            MessageFloatingIconAction(Icons.Default.RestartAlt, "Reset zoom", onClick = { zoomed.value = false })
                                        } } else null)
                                    MessageActionDock({}, {}, {}, {}, Modifier.align(Alignment.BottomCenter).offset { androidx.compose.ui.unit.IntOffset(0, offset.roundToPx()) })
                                }
                            }
                        }
                    }
                }
            }
            val found = device.wait(Until.hasObject(By.desc("翻译邮件")), 5000)
            if (!found) device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), "inline-translation-test-blocked.png"))
            assertTrue("Translation control visible; foreground=${device.currentPackageName}", found)
            val original = device.findObject(By.desc("查看原文"))
            val translate = device.findObject(By.desc("翻译邮件"))
            val delete = device.findObject(By.desc("删除"))
            val initial = translate.visibleBounds
            assertEquals(original.visibleBounds.width(), initial.width())
            assertEquals(original.visibleBounds.height(), initial.height())
            // dp-to-pixel rounding may differ by one pixel for the two circle sizes.
            assertTrue(kotlin.math.abs(initial.centerX() - delete.visibleBounds.centerX()) <= 1)
            assertTrue(original.visibleBounds.right < initial.left)
            assertTrue(initial.bottom < delete.visibleBounds.top)
            assertTrue(device.hasObject(By.descStartsWith("翻译语言")))
            assertTrue(device.hasObject(By.descStartsWith("翻译服务密钥")))
            val copy = device.findObject(By.desc("复制验证码"))
            val copyBounds = copy.visibleBounds
            assertEquals("Copy stays beside translate", initial.centerY(), copyBounds.centerY())
            assertTrue(original.visibleBounds.right < copyBounds.left)
            assertTrue(copyBounds.right < initial.left)
            val reset = device.findObject(By.desc("Reset zoom"))
            assertTrue("Zoom reset is above the action row", reset.visibleBounds.bottom < copyBounds.top)
            assertEquals("Zoom reset stays at the right", initial.centerX(), reset.visibleBounds.centerX())
            val images = device.findObject(By.desc("Load images"))
            assertEquals("Images share the upper row", reset.visibleBounds.centerY(), images.visibleBounds.centerY())
            val actionGap = initial.left - copyBounds.right
            assertEquals("Upper actions stay together", actionGap.toDouble(),
                (reset.visibleBounds.left - images.visibleBounds.right).toDouble(), 1.0)
            val attachment = device.findObject(By.desc("Download attachments"))
            assertEquals("Attachments share the lower row", initial.centerY(), attachment.visibleBounds.centerY())
            assertTrue("Attachments stay at the leading edge", attachment.visibleBounds.right < original.visibleBounds.left)
            assertEquals("Attachments stay beside restore", actionGap.toDouble(),
                (original.visibleBounds.left - attachment.visibleBounds.right).toDouble(), 1.0)
            device.takeScreenshot(File(context.getExternalFilesDir(null), "reader-actions-two-rows.png"))
            attachment.click()
            assertTrue(device.wait(Until.gone(By.desc("Download attachments")), 3000))
            assertFalse(attachmentPending.value)
            assertEquals(copyBounds, device.findObject(By.desc("复制验证码")).visibleBounds)
            assertEquals(initial, device.findObject(By.desc("翻译邮件")).visibleBounds)
            images.click()
            assertTrue(device.wait(Until.gone(By.desc("Load images")), 3000))
            assertFalse(imagesPending.value)
            assertEquals(copyBounds, device.findObject(By.desc("复制验证码")).visibleBounds)
            assertEquals(initial, device.findObject(By.desc("翻译邮件")).visibleBounds)
            reset.click()
            assertTrue(device.wait(Until.gone(By.desc("Reset zoom")), 3000))
            assertFalse(zoomed.value)
            assertEquals(copyBounds, device.findObject(By.desc("复制验证码")).visibleBounds)
            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
            var previousClip: android.content.ClipData? = null
            scenario.onActivity { previousClip = clipboard.primaryClip }
            try {
                copy.click()
                val copyDeadline = android.os.SystemClock.uptimeMillis() + 3000
                while (copyResult.value == null && android.os.SystemClock.uptimeMillis() < copyDeadline) Thread.sleep(50)
                assertEquals("Copy callback reports success", true, copyResult.value)
                assertEquals("Copy feedback must not move the action row", copyBounds,
                    device.findObject(By.desc("复制验证码")).visibleBounds)
                scenario.onActivity { assertEquals("817263", clipboard.primaryClip?.getItemAt(0)?.text?.toString()) }
            } finally {
                scenario.onActivity { previousClip?.let(clipboard::setPrimaryClip) ?: clipboard.clearPrimaryClip() }
            }
            original.click()
            instrumentation.waitForIdleSync()
            assertTrue(state.showOriginal)
            assertFalse(device.hasObject(By.desc("查看原文")))
            assertEquals(copyBounds, device.findObject(By.desc("复制验证码")).visibleBounds)
            translate.click() // Reuses the fake result; this state has no network/controller coroutine.
            instrumentation.waitForIdleSync()
            assertFalse(state.showOriginal)
            scenario.onActivity { visible.value = false }
            Thread.sleep(600)
            val shifted = device.findObject(By.desc("翻译邮件")).visibleBounds
            assertTrue(shifted.top > initial.top)
            scenario.onActivity { visible.value = true }
            Thread.sleep(600)
            assertEquals(initial.top, device.findObject(By.desc("翻译邮件")).visibleBounds.top)
            device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), "inline-translation-controls.png"))
            for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
                scenario.onActivity {
                    settings.value = settings.value.copy(uiStyle = UiStyle.LIQUID_GLASS, themeMode = mode)
                    state.busy = true
                    state.progress = 20 to 27
                }
                assertTrue(device.wait(Until.hasObject(By.textContains("20/27")), 5000))
                Thread.sleep(600)
                assertEquals("Translation progress must not lift copy", copyBounds, device.findObject(By.desc("复制验证码")).visibleBounds)
                assertEquals(initial, device.findObject(By.desc("取消")).visibleBounds)
                assertTrue(device.takeScreenshot(File(instrumentation.targetContext.getExternalFilesDir(null), "glass-translation-progress-${mode.name.lowercase()}.png")))
                if (mode == ThemeMode.DARK) {
                    val progressBounds = device.findObject(By.textContains("20/27")).visibleBounds
                    val replyBounds = device.findObject(By.desc("回复")).visibleBounds
                    val bitmap = instrumentation.uiAutomation.takeScreenshot()
                    try {
                        for ((x, y) in listOf(progressBounds.left - 6 to progressBounds.centerY(),
                            replyBounds.left - 8 to replyBounds.centerY())) {
                            val pixel = bitmap.getPixel(x, y)
                            assertTrue("Stale light surface at ($x, $y): $pixel",
                                android.graphics.Color.red(pixel) < 180 && android.graphics.Color.green(pixel) < 180)
                        }
                    } finally { bitmap.recycle() }
                }
                device.findObject(By.desc("取消")).click()
                instrumentation.waitForIdleSync()
                assertEquals(0, state.request)
            }
            // The reported gap occurred when there was a translation but no verification code.
            for (style in UiStyle.entries) {
                scenario.onActivity {
                    settings.value = settings.value.copy(uiStyle = style)
                    verificationAvailable.value = false
                    state.showOriginal = false
                    state.busy = false
                }
                assertTrue(device.wait(Until.gone(By.desc("复制验证码")), 3000))
                val restoredControl = device.wait(Until.findObject(By.desc("查看原文")), 5000)
                if (restoredControl == null) {
                    device.dumpWindowHierarchy(File(context.getExternalFilesDir(null), "compact-actions-missing-$style.xml"))
                }
                assertNotNull("Restore is visible in $style", restoredControl)
                val restored = restoredControl!!.visibleBounds
                val trailing = device.findObject(By.desc("翻译邮件")).visibleBounds
                assertEquals("No empty code slot in $style", actionGap.toDouble(),
                    (trailing.left - restored.right).toDouble(), 1.0)
                assertTrue("Translate remains above delete in $style", kotlin.math.abs(
                    device.findObject(By.desc("删除")).visibleBounds.centerX() - trailing.centerX()) <= 1)
                device.findObject(By.desc("查看原文")).click()
                assertTrue(device.wait(Until.gone(By.desc("查看原文")), 3000))
                assertEquals("A single action remains anchored in $style", trailing,
                    device.findObject(By.desc("翻译邮件")).visibleBounds)
            }
        }
    }
}
