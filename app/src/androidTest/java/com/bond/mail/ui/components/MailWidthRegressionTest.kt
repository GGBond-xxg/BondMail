package com.bond.mail.ui.components

import android.database.sqlite.SQLiteDatabase
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class MailWidthRegressionTest {
    @Test fun fixedNewsletterCardColumnsShrinkTogetherOnPhones() = runBlocking {
        verifyWidth("""<table width='480'><tr><td><table width='100%'><tr>
            <td width='128' style='padding-right:15px'>First newsletter card</td>
            <td width='128' style='padding-right:15px'>Second newsletter card</td>
            <td width='128'>Third newsletter card</td></tr></table></td></tr></table>""", expectDataTableScroll = false)
    }

    @Test fun rightAlignedNewsletterPortraitIsNotTreatedAsAnAmountColumn() = runBlocking {
        verifyWidth("""<table width='600' style='width:600px'><tr><td width='200'>Speaker introduction and event details that wrap on a phone.</td>
            <td align='right'><table width='100%'><tr><td align='right'><img width='276' height='367' src='cid:portrait'></td></tr></table></td></tr></table>""", expectDataTableScroll = false)
    }

    @Test fun nestedDataTableScrollsWithoutWideningTheMessage() = runBlocking {
        verifyWidth("""<html><body><table width="100%"><tr><td style="padding:16px">
          <h2>Release workflow results</h2><table width="100%"><tr><td>
          <table><thead><tr><th>Status</th><th>Job</th><th>Artifacts</th></tr></thead><tbody>
          <tr><td>Failed</td><td>Release and update proposal with a detailed explanation</td><td>Build log</td></tr>
          <tr><td>Skipped</td><td>Validate the reviewed main branch before publishing</td><td>No artifacts</td></tr>
          </tbody></table></td></tr></table></td></tr></table></body></html>""")
    }

    @Test fun reportedGitHubNotificationFitsViewport() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("auditReportedMail") == "true")
        val context = instrumentation.targetContext
        // Read only the explicitly reported cached message; never export the mailbox database.
        val html = SQLiteDatabase.openDatabase(context.getDatabasePath("bond_mail.db").path, null,
            SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT bodyHtml FROM messages WHERE subject LIKE ? AND bodyLoaded=1 AND senderAddress LIKE ? ORDER BY receivedAt DESC LIMIT 1",
                arrayOf("%GGBond-xxg/rea%Release%", "%@github.com")).use {
                assertTrue("Reported notification must be cached", it.moveToFirst()); it.getString(0)
            }
        }
        verifyWidth(html)
    }

    private suspend fun verifyWidth(html: String, expectDataTableScroll: Boolean = true) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val document = MailWebViewCache.preparedDocument(key = "reported-width-${System.nanoTime()}", html = html,
            header = MailWebHeader(subject = "Layout check", senderName = "GitHub", senderAddress = "notifications@github.com",
                recipient = "reader@example.invalid", dateLabel = "Today", avatarText = "G"),
            foregroundCss = "#eeeeee", backgroundCss = "#000000", linkCss = "#4488dd", mutedCss = "#888888",
            headerSurfaceCss = "#222222", avatarBackgroundCss = "#333333", avatarForegroundCss = "#ffffff",
            darkMode = true, topContentInsetCssPx = 56, subjectBlockHeightCssPx = 56, subjectFontSizeSp = 20f,
            subjectLineHeightSp = 26f, senderBlockHeightCssPx = 80, viewportWidthCssPx = 360, fontScale = 1f)
        lateinit var view: WebView
        val loaded = CountDownLatch(1)
        instrumentation.runOnMainSync {
            view = WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.useWideViewPort = true
                layout(0, 0, (360 * resources.displayMetrics.density).toInt(), 2400)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView, url: String?) { loaded.countDown() }
                }
                loadDataWithBaseURL("https://example.invalid", document.html, "text/html", "UTF-8", null)
            }
        }
        try {
            assertTrue(loaded.await(20, TimeUnit.SECONDS))
            val adapted = CountDownLatch(1)
            instrumentation.runOnMainSync { view.applyMailPresentation { adapted.countDown() } }
            assertTrue(adapted.await(5, TimeUnit.SECONDS))
            val done = CountDownLatch(1)
            var geometry = JSONArray()
            instrumentation.runOnMainSync {
                view.evaluateJavascript("""(function(){
                  const root=document.getElementById('bondmail-message-body');
                  const wrap=root.querySelector('bondmail-table-scroll');
                  if(wrap)wrap.scrollLeft=80;
                  return [!!wrap,root.scrollWidth,root.clientWidth,wrap?.clientWidth || 0,wrap?.scrollWidth || 0,wrap?.scrollLeft || 0,
                    [...root.querySelectorAll('table')].filter(e=>!e.closest('bondmail-table-scroll'))
                    .every(e=>e.getBoundingClientRect().right<=root.getBoundingClientRect().right+2)];
                })()""") {
                    geometry = JSONArray(it); done.countDown()
                }
            }
            assertTrue(done.await(5, TimeUnit.SECONDS))
            assertEquals("Data table scroll region", expectDataTableScroll, geometry.getBoolean(0))
            assertTrue("Body must fit the viewport: $geometry", geometry.getInt(1) <= geometry.getInt(2) + 2)
            if (expectDataTableScroll) assertTrue("Table must remain independently scrollable: $geometry", geometry.getInt(4) > geometry.getInt(3))
            if (expectDataTableScroll) assertTrue("Horizontal table scroll must work", geometry.getInt(5) > 0)
            assertTrue("Outer layout must not clip titles or buttons", geometry.getBoolean(6))
        } finally { instrumentation.runOnMainSync { view.destroy() } }
    }
}
