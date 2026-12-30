package com.bond.mail

import android.graphics.Bitmap
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.bond.mail.data.db.MessageListRow
import com.bond.mail.data.settings.MailDensity
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.mail.data.mail.TranslatedHtmlMail
import com.bond.mail.data.mail.TranslationProvider
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.data.settings.UiStyle
import com.bond.mail.ui.components.*
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.theme.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/** Offline component fixtures: no accounts, messages, translation requests or clipboard writes. */
class TabletReaderChromeTest {
    @Test fun toolsAndDocumentActionsRemainSeparateAndRespondAcrossThemesAndWidths() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val state = InlineMailTranslationState(TranslationProvider.GOOGLE, "zh").apply {
            result = TranslatedHtmlMail("Example", "<p>Offline fixture</p>")
        }
        var style by mutableStateOf(UiStyle.LIQUID_GLASS)
        var width by mutableStateOf(640.dp)
        var conditionalVisible by mutableStateOf(true)
        var verificationVisible by mutableStateOf(true)
        var resetVisible by mutableStateOf(true)
        val composed = AtomicReference("")
        val tools = AtomicReference(Rect())
        val footer = AtomicReference(Rect())
        val replies = AtomicInteger()
        val forwards = AtomicInteger()
        val shares = AtomicInteger()
        val deletes = AtomicInteger()
        val copied = AtomicInteger()
        fun await(condition: () -> Boolean) {
            val deadline = android.os.SystemClock.uptimeMillis() + 8000
            while (!condition() && android.os.SystemClock.uptimeMillis() < deadline) Thread.sleep(32)
            if (!condition()) {
                val screenshot = instrumentation.uiAutomation.takeScreenshot()
                File(instrumentation.targetContext.getExternalFilesDir(null), "Pad-reader-failure.png").outputStream().use {
                    screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                screenshot.recycle()
                val dump = StringBuilder()
                fun describe(n: AccessibilityNodeInfo, depth: Int) {
                    dump.append(" ".repeat(depth)).append(n.contentDescription).append(" | ").append(n.text).append("\n")
                    for (i in 0 until n.childCount) n.getChild(i)?.let { describe(it, depth + 1) }
                }
                instrumentation.uiAutomation.rootInActiveWindow?.let { describe(it, 0) }
                File(instrumentation.targetContext.getExternalFilesDir(null), "Pad-reader-failure.txt").writeText(dump.toString())
            }
            assertTrue("The fixture must finish composing/responding: $style $width busy=${state.busy}", condition())
        }
        fun node(label: String): AccessibilityNodeInfo? {
            fun visit(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
                if (n.contentDescription?.toString() == label) return n
                for (i in 0 until n.childCount) n.getChild(i)?.let { visit(it)?.let { found -> return found } }
                return null
            }
            instrumentation.uiAutomation.clearCache()
            return instrumentation.uiAutomation.rootInActiveWindow?.let(::visit)
        }
        fun click(label: String) {
            await { node(label) != null }
            val bounds = Rect().also { node(label)!!.getBoundsInScreen(it) }
            assertFalse("$label must have a visible touch target", bounds.isEmpty)
            val time = android.os.SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val event = MotionEvent.obtain(time, time + if (action == MotionEvent.ACTION_UP) 20 else 0,
                    action, bounds.exactCenterX(), bounds.exactCenterY(), 0)
                assertTrue(instrumentation.uiAutomation.injectInputEvent(event, true))
                event.recycle()
            }
            // Keep successive gestures chronological (UP is timestamped 20ms after DOWN).
            Thread.sleep(64)
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            await { scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                .apply { isAccessible = true }.getBoolean(it) }; installed }
            scenario.onActivity { activity -> activity.setContent {
                BondMailTheme(AppSettings(uiStyle = style, themeMode = ThemeMode.LIGHT)) { JsonStringsProvider("en") {
                    val marker = "$style:${width.value}"
                    SideEffect { composed.set(marker) }
                    CompositionLocalProvider(LocalTabletLayout provides true) {
                    Row(Modifier.fillMaxSize().background(MaterialTheme.bondSurfaces.page).systemBarsPadding().padding(12.dp)) {
                        Column(Modifier.width(360.dp).padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text("Mail selection · offline preview", style = MaterialTheme.typography.titleLarge)
                            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.bondSurfaces.content) {
                                Column {
                                    for (index in 0..2) MessageCard(
                                        MessageListRow("fixture-$index", "offline", "INBOX", "Workspace Team", "team@example.invalid", "",
                                            if (index == 1) "Your next project update" else "Notes for the week", "An offline preview of the mail list.",
                                            0, index == 2, false, ""), null, density = MailDensity.STANDARD,
                                        monetBrandIcons = true, onOpen = {}, onLongClick = {}, onStar = {},
                                        active = index == 1, shape = MailContentDefaults.animatedItemShape(index, 3, false), showDivider = index < 2,
                                    )
                                }
                            }
                        }
                        TabletReaderSurface(Modifier.width(width).fillMaxHeight()) {
                            val backdrop = rememberLayerBackdrop()
                            Box(Modifier.fillMaxSize()) {
                                Column(Modifier.fillMaxSize().layerBackdrop(backdrop).background(MaterialTheme.bondSurfaces.page)
                                    .padding(start = 24.dp, end = 24.dp, top = 180.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text("Your next project update", style = MaterialTheme.typography.headlineSmall)
                                    Text("Workspace Team · today", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("This offline example shows where reading tools and message actions live. The document remains clear while tools wrap within the pane.")
                                }
                                BondTopChrome(true, backdrop, immersiveOnTablet = true,
                                    modifier = Modifier.onGloballyPositioned {
                                        val r = it.boundsInWindow(); tools.set(Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt()))
                                    }) {
                                    Column {
                                        val fixtureTools: @Composable () -> Unit = { TabletReaderTools(state, true, listOf(BondMenuEntry("Reset view", {})), {},
                                            verificationAction = if (verificationVisible) ({ TabletMailToolButton(Icons.Default.ContentCopy, "Copy verification code", iconOnly = true, onClick = { copied.incrementAndGet() }) }) else null,
                                            resetAction = if (resetVisible) ({ TabletMailToolButton(Icons.Default.RestartAlt, "Reset view", iconOnly = true, onClick = {}) }) else null,
                                            inline = width >= 560.dp, showConditional = conditionalVisible) }
                                        BondTopAppBar("Offline preview", containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                            actions = { if (width >= 560.dp) fixtureTools() })
                                        if (width < 560.dp) fixtureTools()
                                    }
                                }
                                CompositionLocalProvider(LocalGlassBackdrop provides backdrop) {
                                    TabletReaderActionBar({ replies.incrementAndGet() }, { forwards.incrementAndGet() },
                                        { shares.incrementAndGet() }, { deletes.incrementAndGet() }, Modifier.align(Alignment.BottomEnd).onGloballyPositioned {
                                            val r = it.boundsInWindow(); footer.set(Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt()))
                                        })
                                }
                            }
                        }
                    }
                    }
                } }
            } }
            var wrappedHeaderHeight = 0
            for (theme in UiStyle.entries) for (paneWidth in listOf(440.dp, 640.dp)) {
                scenario.onActivity { style = theme; width = paneWidth; state.showOriginal = false; state.busy = false }
                await { composed.get() == "$theme:${paneWidth.value}" }
                Thread.sleep(150)
                if (paneWidth == 440.dp) wrappedHeaderHeight = tools.get().height()
                else assertTrue("Wide reader tools must share the title row and reduce header height",
                    tools.get().height() < wrappedHeaderHeight)
                assertTrue("Header tools must not collide with document actions", tools.get().bottom < footer.get().top)
                val ordered = listOf("Copy verification code", "View original", "Reset view",
                    "Reading tools", "Translation options", "Translate email")
                val toolBounds = ordered.map { label ->
                    await { node(label) != null }
                    Rect().also { node(label)!!.getBoundsInScreen(it) }
                }
                assertTrue("Conditional tools precede the fixed reading/options/translate tools",
                    toolBounds.zipWithNext().all { (a, b) -> a.top < b.top || (a.top == b.top && a.left < b.left) })
                val anchors = listOf("Reading tools", "Translation options").map { label ->
                    Rect().also { node(label)!!.getBoundsInScreen(it) }
                }
                scenario.onActivity { conditionalVisible = false }
                await { node("Copy verification code") == null }
                Thread.sleep(100)
                for ((index, label) in listOf("Reading tools", "Translation options").withIndex()) {
                    assertEquals("$label must stay anchored when conditional tools disappear", anchors[index],
                        Rect().also { node(label)!!.getBoundsInScreen(it) })
                }
                scenario.onActivity { conditionalVisible = true }
                await { node("Copy verification code") != null }
                Thread.sleep(100)
                for ((index, label) in listOf("Reading tools", "Translation options").withIndex()) {
                    assertEquals("$label must stay anchored when conditional tools appear", anchors[index],
                        Rect().also { node(label)!!.getBoundsInScreen(it) })
                }
                val arrivals = listOf("Copy verification code", "View original", "Reset view")
                val permutations = listOf(listOf(0, 1, 2), listOf(0, 2, 1), listOf(1, 0, 2),
                    listOf(1, 2, 0), listOf(2, 0, 1), listOf(2, 1, 0))
                for (sequence in permutations) {
                    scenario.onActivity { verificationVisible = false; resetVisible = false; state.showOriginal = true }
                    await { arrivals.all { node(it) == null } }
                    val existing = linkedMapOf<String, Rect>()
                    for (index in sequence) {
                        scenario.onActivity { when (index) {
                            0 -> verificationVisible = true
                            1 -> state.showOriginal = false
                            2 -> resetVisible = true
                        } }
                        await { node(arrivals[index]) != null }
                        Thread.sleep(100)
                        for ((label, bounds) in existing) assertEquals(
                            "Existing $label must not move when ${arrivals[index]} arrives in $sequence", bounds,
                            Rect().also { node(label)!!.getBoundsInScreen(it) })
                        for ((anchorIndex, label) in listOf("Reading tools", "Translation options").withIndex())
                            assertEquals("Common $label stays anchored for $sequence", anchors[anchorIndex],
                                Rect().also { node(label)!!.getBoundsInScreen(it) })
                        existing[arrivals[index]] = Rect().also { node(arrivals[index])!!.getBoundsInScreen(it) }
                    }
                }
                val deleteBounds = Rect().also { node("Delete")!!.getBoundsInScreen(it) }
                val replyBounds = Rect().also { node("Reply")!!.getBoundsInScreen(it) }
                assertTrue("Dock stays on the right edge", footer.get().right - deleteBounds.right < 160)
                if (paneWidth == 640.dp) assertTrue("Wide panes leave document space to the left of the dock",
                    replyBounds.left - footer.get().left > footer.get().width() / 3)
                for ((label, counter) in listOf("Reply" to replies, "Forward" to forwards, "Share" to shares,
                    "Delete" to deletes, "Copy verification code" to copied)) {
                    val before = counter.get()
                    click(label)
                    await { counter.get() == before + 1 }
                }
                click("View original")
                await { state.showOriginal }
                click("View translation")
                await { !state.showOriginal }
                scenario.onActivity { state.busy = true; state.request = 1 }
                click("Cancel translation")
                await { state.request == 0 }
                scenario.onActivity { state.busy = false }
                if (paneWidth == 640.dp) {
                    Thread.sleep(150)
                    val screenshot = instrumentation.uiAutomation.takeScreenshot()
                    File(instrumentation.targetContext.getExternalFilesDir(null), "Pad-reader-$theme.png").outputStream().use {
                        screenshot.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                    screenshot.recycle()
                }
            }
            assertEquals(6, replies.get())
            assertEquals(6, copied.get())
        }
    }
}
