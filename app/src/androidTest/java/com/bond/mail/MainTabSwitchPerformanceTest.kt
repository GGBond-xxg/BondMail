package com.bond.mail

import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.bond.mail.data.settings.UiStyle
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.Collections
import java.util.regex.Pattern

/** Actual inbox/settings views; keeps mailbox data and restores the user's style. */
class MainTabSwitchPerformanceTest {
    @Test fun crossTabFramesAndRapidRetargeting() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val container = (context.applicationContext as MailApplication).container
        val original = container.settings.settings.first().uiStyle
        val device = UiDevice.getInstance(instrumentation)
        val handlerThread = HandlerThread("tab-frame-metrics").apply { start() }
        val report = mutableListOf<String>()
        try {
            for (style in listOf(UiStyle.MIUIX, UiStyle.LIQUID_GLASS, UiStyle.MATERIAL3)) {
                container.settings.setUiStyle(style)
                ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                    val mail = By.desc(Pattern.compile("邮件|郵件|Mail"))
                    val settings = By.desc(Pattern.compile("设置|設定|Settings"))
                    val contacts = By.desc(Pattern.compile("联系人|聯絡人|Contacts"))
                    assertTrue(device.wait(Until.hasObject(mail), 20_000))
                    SystemClock.sleep(2_500)
                    val bounds = listOf(mail, contacts, settings).map { device.findObject(it).visibleBounds }
                    fun select(index: Int) { val r = bounds[index]; device.click(r.centerX(), r.centerY()) }
                    select(2); SystemClock.sleep(600); select(0); SystemClock.sleep(600)
                    val frames = Collections.synchronizedList(mutableListOf<Double>())
                    val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                        frames.add(metrics.getMetric(FrameMetrics.TOTAL_DURATION) / 1_000_000.0)
                    }
                    scenario.onActivity { it.window.addOnFrameMetricsAvailableListener(listener, Handler(handlerThread.looper)) }
                    repeat(6) { select(2); SystemClock.sleep(450); select(0); SystemClock.sleep(450) }
                    scenario.onActivity { it.window.removeOnFrameMetricsAvailableListener(listener) }
                    val times = synchronized(frames) { frames.toList().sorted() }
                    assertTrue("Must capture live transition frames", times.isNotEmpty())
                    report += "$style frames=${times.size} p50=${times[times.size / 2]} p95=${times[(times.size * .95).toInt().coerceAtMost(times.lastIndex)]} over32=${times.count { it > 32 }} max=${times.last()}"
                    for (tab in listOf(2, 0, 1, 2, 0, 2)) { select(tab); SystemClock.sleep(60) }
                    SystemClock.sleep(600)
                    assertTrue(device.hasObject(By.text(Pattern.compile("界面样式|介面樣式|UI style|Interface style"))))
                    device.takeScreenshot(File(context.getExternalFilesDir(null), "tab-final-$style.png"))
                    select(0); SystemClock.sleep(500)
                    assertTrue(device.hasObject(By.desc(Pattern.compile("打开导航菜单|開啟導覽選單|Open navigation menu"))))
                }
            }
        } finally {
            container.settings.setUiStyle(original)
            handlerThread.quitSafely()
            val phase = InstrumentationRegistry.getArguments().getString("phase", "current")
            File(context.getExternalFilesDir(null), "tab-frames-$phase.txt").writeText(report.joinToString("\n"))
        }
    }
}
