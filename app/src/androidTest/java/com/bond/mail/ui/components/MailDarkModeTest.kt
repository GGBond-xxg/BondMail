package com.bond.mail.ui.components

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.mail.MainActivity
import com.bond.mail.data.settings.AppSettings
import com.bond.mail.data.settings.MailDisplayMode
import com.bond.mail.data.settings.ThemeMode
import com.bond.mail.ui.i18n.JsonStringsProvider
import com.bond.mail.ui.screens.MailHtmlView
import com.bond.mail.ui.screens.rememberMailHeaderLayout
import com.bond.mail.ui.theme.BondMailTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.atomic.AtomicInteger

class MailDarkModeTest {
    @Test fun responsiveMaxWidthCardsKeepTheirMarginsAndSmallLogos() = runBlocking {
        val html = """
            <style>
              @media only screen and (max-width:600px) {
                .mail-card { margin-left:16px!important;margin-right:16px!important; }
                .mail-card .mail-card { margin-left:0!important;margin-right:0!important; }
              }
            </style>
            <div class='mail-page'>
              <div id='responsive-card' class='mail-card' style='max-width:580px;margin:0 auto'>
                <table style='width:100%'><tr><td style='padding:24px'>
                  <div style='max-width:580px;margin:0 auto'>
                    <table id='logo-table' style='border-collapse:collapse'><tr><td style='width:40px'>
                      <img id='small-logo' width='40' height='auto' style='display:block;width:100%;height:auto'
                        src='data:image/svg+xml,%3Csvg xmlns="http://www.w3.org/2000/svg" width="40" height="40"%3E%3Crect width="40" height="40" fill="purple"/%3E%3C/svg%3E'>
                    </td></tr></table>
                    <div class='mail-card' style='max-width:520px;margin:0 auto'>
                      <table style='width:100%'><tr><td><p>New device sign-in</p>
                        <p>Please review this device. A long location wraps naturally on a phone.</p>
                      </td></tr></table>
                    </div>
                  </div>
                </td></tr></table>
              </div>
            </div>
        """.trimIndent()
        for (width in listOf(320, 360, 440)) render(prepare(html, false, viewportWidth = width), width) { view ->
            val result = evaluate(view, """
                const b=document.getElementById('bondmail-message-body');
                const card=document.getElementById('responsive-card').getBoundingClientRect();
                const logo=document.getElementById('small-logo').getBoundingClientRect();
                return [b.scrollWidth-b.clientWidth,card.left,card.right,b.getBoundingClientRect().right,logo.width];
            """.trimIndent())
            assertTrue("$width px responsive card must fit: $result", result.getDouble(0) <= 1)
            assertTrue("Card right edge must remain inside the body", result.getDouble(2) <= result.getDouble(3) + 1)
            assertTrue("A max-width wrapper must not stretch nested logo tables: $result",
                result.getDouble(4) in 36.0..41.0)
        }
    }

    @Test fun krakenStaticIconsDecodeWithoutNetworkAndKeepAuthoredSize() = runBlocking {
        val base = "https://assets-email.kraken.com/org_01gwmnxpysbvdf75dgxxh1nz5n/"
        val html = """
            <img id='mark' width='40' src='${base}e448de72-67e6-4907-93e9-7dc233f1a4b7_kraken-short-lightmode.png'>
            <img id='warning' width='32' src='${base}UkGxJCRQmyBhf5B7pT0Q_icon-warning.png'>
            <img id='social' width='32' src='${base}ca0a54bd-aa0d-4e5f-b0a0-3a98538702c3_logo-facebook-onLight.png'>
            <img id='unrecognized' src='${base}unrecognized.png'>
            <img id='other-host' src='https://example.invalid/e448de72-67e6-4907-93e9-7dc233f1a4b7_kraken-short-lightmode.png'>
        """.trimIndent()
        for (night in listOf(false, true)) render(prepare(html, night, sender = "noreply@kraken.com"), 360) { view ->
            adapt(view)
            val result = evaluate(view, """
                return [['mark','warning','social'].map(id=>{
                  const e=document.getElementById(id);
                  return [e.naturalWidth,e.getBoundingClientRect().width,e.src.startsWith('data:image/png;base64,')];
                }),document.getElementById('unrecognized').src.startsWith('https:'),
                  document.getElementById('other-host').src.startsWith('https:')];
            """.trimIndent())
            repeat(3) { index ->
                val icon = result.getJSONArray(0).getJSONArray(index)
                assertTrue("Static artwork decodes with network blocked", icon.getInt(0) > 0)
                assertEquals(if (index == 0) 40.0 else 32.0, icon.getDouble(1), 1.0)
                assertTrue(icon.getBoolean(2))
            }
            assertTrue("Unknown resources retain remote-image policy", result.getBoolean(1))
            assertTrue("Lookalike paths on another host stay unchanged", result.getBoolean(2))
        }
        render(prepare(html, false, sender = "test@example.invalid"), 360) { view ->
            assertTrue(evaluate(view, "return [document.getElementById('mark').src.startsWith('https:')];").getBoolean(0))
        }
    }

    /** Local opt-in regression; the customer's message never becomes a committed fixture. */
    @Test fun reportedKrakenCardsAndIconsFitPhone() = runBlocking {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("auditReportedKraken") == "true")
        val path = instrumentation.targetContext.getDatabasePath("bond_mail.db")
        val html = android.database.sqlite.SQLiteDatabase.openDatabase(path.path, null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT bodyHtml FROM messages WHERE senderAddress = ? AND bodyLoaded = 1 ORDER BY receivedAt DESC LIMIT 1",
                arrayOf("noreply@kraken.com")).use { row ->
                assertTrue("Reported message must be cached", row.moveToFirst())
                row.getString(0)
            }
        }
        for (width in listOf(320, 385, 440)) for (night in listOf(false, true)) {
            render(prepare(html, night, sender = "noreply@kraken.com", viewportWidth = width), width) { view ->
                adapt(view)
                val result = evaluate(view, """
                    const b=document.getElementById('bondmail-message-body'),r=b.getBoundingClientRect();
                    const cards=[...b.querySelectorAll('.dm-bg-content,.dm-bg-page')].filter(e=>{
                      const x=e.getBoundingClientRect();return x.width>0&&(x.right>r.right+1||x.left<r.left-1);
                    });
                    const icons=[...b.querySelectorAll('img[data-bondmail-static-artwork]')];
                    return [b.scrollWidth-b.clientWidth,cards.length,icons.length,
                      icons.filter(e=>!e.complete||e.naturalWidth===0).length,
                      icons.filter(e=>e.getBoundingClientRect().width>Number(e.getAttribute('width'))+1).length];
                """.trimIndent())
                assertTrue("$width/$night body overflow: $result", result.getInt(0) <= 1)
                assertEquals("$width/$night cards stay within the body: $result", 0, result.getInt(1))
                assertEquals(11, result.getInt(2))
                assertEquals("All known static icons decode offline", 0, result.getInt(3))
                assertEquals("No enlarged sender icons", 0, result.getInt(4))
            }
        }
    }

    @Test fun slicedOfferPreservesOriginalPaletteAndTypographyInNightMode() = runBlocking {
        val base = "https://img.markastorage.com/46ab3bd5/"
        val backgrounds = listOf("HFg01oJ52z7ZE4iK7nEhs7FuZqz7L5", "48VERxCcAz824mJ2BuGPPsTwHOPw1k",
            "9nuMbuiDhSlkptLZlWefQZtz9yBTq9", "vqeill1tcTURkq38TtN1PKXdNy0S0q", "PBlAVRTRNGJgVC1P2edZOCaQZnh9Jk")
        val html = """
            <table width='100%'><tr><td id='caption-cell' background='${base}${backgrounds[0]}.png'>
              <p id='caption' style='color:white;font-size:20px'>Offer for you</p>
              <a id='buy' href='https://example.invalid' style='display:block;background:white;color:#1e1e1f'>Buy Now</a>
              <span id='metric' style='color:white;font-size:32px'>50M</span>
            </td></tr>
            ${backgrounds.drop(1).joinToString("") { "<tr><td background='$base$it.png' style='color:white'>Offer detail</td></tr>" }}
            <tr><td><img id='price' width='100' src='${base}AyEsbN1ekLX11Gb5dPzVvri8OcMZqy.png'></td></tr>
            <tr><td id='ordinary' style='background:white;color:black'>Ordinary body still follows night mode</td></tr>
            </table>
        """.trimIndent()
        val snapshot = """
            return [['caption-cell','caption','buy','metric','price'].map(id=>{
              const e=document.getElementById(id),s=getComputedStyle(e),r=e.getBoundingClientRect();
              return [s.color,s.webkitTextFillColor,s.backgroundColor,s.backgroundImage,s.fontSize,s.lineHeight,s.filter,r.width,r.height];
            })];
        """.trimIndent()
        for (night in listOf(false, true)) render(prepare(html, night, sender="hello@getblock.io"), 320) { view ->
            val before = evaluate(view, snapshot)
            adapt(view)
            assertEquals("Preserve the complete original composition, including its white button", before.toString(), evaluate(view, snapshot).toString())
            val result = evaluate(view, """
                return [document.querySelectorAll('[data-bondmail-preserve-artwork]').length,
                  document.querySelectorAll('[data-bondmail-preserve-artwork] [data-bondmail-dark-text]').length,
                  document.getElementById('ordinary').closest('[data-bondmail-preserve-artwork]')===null,
                  getComputedStyle(document.getElementById('ordinary')).backgroundColor,
                  getComputedStyle(document.getElementById('metric')).whiteSpace,
                  getComputedStyle(document.getElementById('caption')).overflowWrap,
                  getComputedStyle(document.getElementById('caption')).wordBreak];
            """.trimIndent())
            assertEquals(6, result.getInt(0))
            assertEquals("No dark strips inside the blue composition", 0, result.getInt(1))
            assertTrue("Preservation must stop before ordinary body rows", result.getBoolean(2))
            assertEquals("nowrap", result.getString(4))
            assertEquals("normal", result.getString(5))
            assertEquals("normal", result.getString(6))
            if (night) {
                assertEquals("rgb(18, 18, 20)", result.getString(3))
                assertEquals(0, evaluate(view, fullAudit).getJSONArray(0).length())
            }
        }
    }

    @Test fun removingIllustrationPaperPreservesInternalWhiteDetailsAndColors() = runBlocking {
        val bitmap=android.graphics.Bitmap.createBitmap(320,160,android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        val canvas=android.graphics.Canvas(bitmap)
        val paint=android.graphics.Paint().apply { color=android.graphics.Color.rgb(0,200,150) }
        canvas.drawRect(30f,30f,290f,130f,paint)
        paint.color=android.graphics.Color.WHITE;canvas.drawRect(140f,60f,180f,100f,paint)
        val bytes=java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes);bitmap.recycle()
        val source="data:image/png;base64,"+android.util.Base64.encodeToString(bytes.toByteArray(),android.util.Base64.NO_WRAP)
        render(prepare("<img id='illustration' width='320' height='160' src='$source'>",true)) { view ->
            evaluate(view,"const e=document.getElementById('illustration');e.dataset.bondmailNightArtwork='paper-cutout';return [true];")
            adapt(view)
            Thread.sleep(150)
            val pixels=evaluate(view,"""
                const e=document.getElementById('illustration'),c=document.createElement('canvas');c.width=320;c.height=160;
                const x=c.getContext('2d');x.drawImage(e,0,0);
                return [[...x.getImageData(0,0,1,1).data],[...x.getImageData(50,50,1,1).data],
                  [...x.getImageData(160,80,1,1).data]];
            """.trimIndent())
            assertEquals(0,pixels.getJSONArray(0).getInt(3))
            assertEquals("[0,200,150,255]",pixels.getJSONArray(1).toString())
            assertEquals("[255,255,255,255]",pixels.getJSONArray(2).toString())
        }
    }
    /** Opt-in visual QA of explicitly selected cached mail; no links or account flags are changed. */
    @Test fun previewCachedMailWhenExplicitlyRequested() {
        val ids = InstrumentationRegistry.getArguments().getString("previewMailIds")?.split(',').orEmpty()
        org.junit.Assume.assumeTrue(ids.isNotEmpty())
        val displayMode = InstrumentationRegistry.getArguments().getString("previewDisplayMode")
            ?.let { MailDisplayMode.valueOf(it) } ?: MailDisplayMode.AUTO
        data class Sample(val id: String, val html: String, val subject: String, val sender: String, val name: String)
        val samples = android.database.sqlite.SQLiteDatabase.openDatabase(
            instrumentation.targetContext.getDatabasePath("bond_mail.db").path, null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use { db ->
            ids.map { id -> db.rawQuery("SELECT bodyHtml,subject,senderAddress,senderName FROM messages WHERE id=?", arrayOf(id)).use {
                if (android.os.Build.VERSION.SDK_INT >= 28 && it is android.database.sqlite.SQLiteCursor)
                    it.window = android.database.CursorWindow("Mail preview", 16L * 1024 * 1024)
                assertTrue(it.moveToFirst()); Sample(id,it.getString(0),it.getString(1),it.getString(2),it.getString(3))
            } }
        }
        val selected = mutableStateOf(samples.first())
        val active = AtomicReference<WebView?>()
        val ready = AtomicInteger()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = System.currentTimeMillis() + 20_000
            while (!installed && System.currentTimeMillis() < deadline) {
                scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it) }
                if (!installed) Thread.sleep(50)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                val sample = selected.value
                val header = MailWebHeader(displayMode=displayMode,subject=sample.subject,senderName=sample.name,senderAddress=sample.sender,
                    recipient="",dateLabel="",avatarText=sample.name.take(1))
                BondMailTheme(AppSettings(themeMode=ThemeMode.DARK)) { JsonStringsProvider("en") {
                    MailHtmlView(cacheKey="visual-audit-${sample.id}",html=sample.html,header=header,
                        headerLayout=rememberMailHeaderLayout(header.subject),loadImages=true,topContentInset=64.dp,
                        onTopPullDelta={0f},onTopPullRelease={},onWebViewChanged={active.set(it)},onRemoteImagesChanged={},
                        onExternalLink={},onAttachmentClick={},onChromeVisibilityChanged={},onContentScrollChanged={},
                        onRenderStarted={},onDocumentReady={ready.incrementAndGet()},onRenderFailure={throw AssertionError("Preview failed")},
                        onRendererGone={throw AssertionError("Preview renderer lost")},modifier=Modifier.fillMaxSize())
                } }
            } }
            for ((index,sample) in samples.withIndex()) {
                val before=ready.get()
                instrumentation.runOnMainSync { selected.value=sample }
                val readyBy=System.currentTimeMillis()+30_000
                while ((ready.get()==0 || (index>0 && ready.get()<=before)) && System.currentTimeMillis()<readyBy) Thread.sleep(50)
                assertTrue("Preview must load",ready.get()>0 && (index==0 || ready.get()>before))
                instrumentation.waitForIdleSync();Thread.sleep(500)
                val view=active.get()!!
                Thread.sleep(1200)
                for ((position,fraction) in listOf("top" to 0f,"card" to .12f,"middle" to .5f,"bottom" to 1f)) {
                    instrumentation.runOnMainSync { view.scrollTo(0,((view.contentHeight*view.scale-view.height).coerceAtLeast(0f)*fraction).toInt()) }
                    instrumentation.waitForIdleSync();Thread.sleep(350)
                    val bitmap=instrumentation.uiAutomation.takeScreenshot()
                    java.io.File(instrumentation.targetContext.getExternalFilesDir(null),"mail-preview-$index-$position.png")
                        .outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                    bitmap.recycle()
                }
                instrumentation.sendStatus(0,android.os.Bundle().apply {putString("stream","\nPreview ${index+1}/${samples.size} saved\n")})
            }
        }
    }

    @Test fun reportedSparkSurveyFitsAndKeepsReadableColors() = runBlocking {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("auditReportedSpark") == "true")
        val path = instrumentation.targetContext.getDatabasePath("bond_mail.db")
        val html = android.database.sqlite.SQLiteDatabase.openDatabase(path.path, null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT bodyHtml FROM messages WHERE lower(senderAddress) LIKE '%spark%' AND bodyLoaded=1 AND bodyHtml LIKE '%id=\"subtitle\"%' AND bodyHtml LIKE '%class=\"nps\"%' ORDER BY receivedAt DESC LIMIT 1", null).use {
                assertTrue("Reported survey must be cached", it.moveToFirst()); it.getString(0)
            }
        }
        for (width in listOf(320, 385)) for (night in listOf(false, true)) render(prepare(html, night), width) { view ->
            adapt(view)
            val result = evaluate(view, """
                const e=document.getElementById('subtitle'),s=getComputedStyle(e),a=document.querySelector('.nps a'),b=getComputedStyle(a);
                return [e.clientWidth-parseFloat(s.paddingLeft)-parseFloat(s.paddingRight),e.parentElement.clientWidth,
                  s.padding,s.color,b.backgroundColor,b.borderTopColor,window.innerWidth,screen.width,
                  matchMedia('(min-device-width:320px) and (max-device-width:480px)').matches];
            """.trimIndent())
            android.util.Log.i("MailSparkAudit", "width=$width night=$night styles=$result")
            assertTrue("Survey subtitle must use available phone width: $result", result.getDouble(0) >= result.getDouble(1)*.65)
            if (night) {
                assertEquals("Button fill and matching authored border must adapt together", result.getString(4), result.getString(5))
                assertEquals("Survey text must remain readable", 0, evaluate(view, fullAudit).getJSONArray(0).length())
                assertEquals("Spark wordmark must stay visible while retaining its blue hue",
                    "invert(1) hue-rotate(180deg)", evaluate(view,
                        "return [getComputedStyle(document.getElementById('logo-spark')).filter];").getString(0))
            }
        }
    }

    @Test fun actualReaderAppliesNightColorsBeforeRevealAndRestoresDayTheme() {
        val theme = mutableStateOf(ThemeMode.DARK)
        val active = AtomicReference<WebView>()
        val ready = AtomicInteger()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var installed = false
            val deadline = System.currentTimeMillis() + 20_000
            while (!installed && System.currentTimeMillis() < deadline) {
                scenario.onActivity { installed = MainActivity::class.java.getDeclaredField("contentInstalled")
                    .apply { isAccessible = true }.getBoolean(it) }
                if (!installed) Thread.sleep(50)
            }
            assertTrue(installed)
            scenario.onActivity { activity -> activity.setContent {
                val header = MailWebHeader(subject = "Night readability", senderName = "Test",
                    senderAddress = "test@example.invalid", recipient = "reader@example.invalid", dateLabel = "Today", avatarText = "T")
                BondMailTheme(AppSettings(themeMode = theme.value)) { JsonStringsProvider("en") {
                    MailHtmlView(cacheKey = "night-lifecycle-fixture", html = fixture, header = header,
                        headerLayout = rememberMailHeaderLayout(header.subject), loadImages = false,
                        topContentInset = 64.dp, onTopPullDelta = { 0f }, onTopPullRelease = {},
                        onWebViewChanged = { active.set(it) }, onRemoteImagesChanged = {}, onExternalLink = {},
                        onAttachmentClick = {}, onChromeVisibilityChanged = {}, onContentScrollChanged = {},
                        onRenderStarted = {}, onDocumentReady = { ready.incrementAndGet() },
                        onRenderFailure = { throw AssertionError("Reader failed") },
                        onRendererGone = { throw AssertionError("Renderer lost") }, modifier = Modifier.fillMaxSize())
                } }
            } }
            for ((index, mode) in listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.DARK).withIndex()) {
                instrumentation.runOnMainSync { theme.value = mode }
                val readyBy = System.currentTimeMillis() + 20_000
                while (ready.get() <= index && System.currentTimeMillis() < readyBy) Thread.sleep(50)
                assertTrue("Reader must reveal $mode", ready.get() > index)
                val view = active.get()
                val result = evaluate(view, "return [document.getElementById('bondmail-message-body').dataset.bondmailDarkReady||'',getComputedStyle(document.getElementById('light')).backgroundColor];")
                if (mode == ThemeMode.DARK) {
                    assertEquals("true", result.getString(0))
                    assertEquals(0, evaluate(view, audit).getInt(0))
                    if (index == 0) {
                        evaluate(view, "document.getElementById('padded-image').scrollIntoView({block:'center'});return [true];")
                        instrumentation.waitForIdleSync()
                        Thread.sleep(250)
                        val screenshot = instrumentation.uiAutomation.takeScreenshot()
                        assertNotNull(screenshot)
                        java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "night-mode-qa.png")
                            .outputStream().use { screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                        screenshot.recycle()
                    }
                } else {
                    assertEquals("", result.getString(0))
                    assertEquals("rgb(255, 255, 255)", result.getString(1))
                }
            }
        }
    }

    /** Explicit opt-in local QA. Read cached HTML only; never fetch, mark read or alter accounts. */
    @Test fun auditCachedMailboxWhenExplicitlyRequested() = runBlocking {
        org.junit.Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("auditCachedMail") == "true")
        val all = InstrumentationRegistry.getArguments().getString("auditAllCachedMail") == "true"
        val path = instrumentation.targetContext.getDatabasePath("bond_mail.db")
        val samples = mutableListOf<Pair<String, String>>()
        val sampleIds = mutableListOf<String>()
        val domains = mutableSetOf<String>()
        android.database.sqlite.SQLiteDatabase.openDatabase(path.path, null,
            android.database.sqlite.SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT senderAddress, bodyHtml, id FROM messages WHERE bodyLoaded = 1 AND LENGTH(bodyHtml) > 40 ORDER BY receivedAt DESC" + if (all) "" else " LIMIT 600", null).use { rows ->
                if (android.os.Build.VERSION.SDK_INT >= 28 && rows is android.database.sqlite.SQLiteCursor) {
                    rows.window = android.database.CursorWindow("Mail rendering audit", 16L * 1024 * 1024)
                }
                while (rows.moveToNext() && (all || samples.size < 40)) {
                    val sender = rows.getString(0)
                    if (all || domains.add(sender.substringAfterLast('@'))) {
                        samples += sender to rows.getString(1)
                        sampleIds += rows.getString(2)
                    }
                }
            }
        }
        assertTrue("Need locally cached mail", samples.isNotEmpty())
        var textRuns = 0
        val failures = mutableListOf<String>()
        val report = JSONArray()
        val metrics = instrumentation.targetContext.resources.displayMetrics
        val phoneWidth = (metrics.widthPixels / metrics.density).toInt()
        val dayDomains = mutableSetOf<String>()
        lateinit var auditView: WebView
        if (all) instrumentation.runOnMainSync {
            auditView = WebView(instrumentation.targetContext).apply {
                settings.javaScriptEnabled = true; settings.blockNetworkLoads = true
                settings.useWideViewPort = true; layout(0, 0, metrics.widthPixels, metrics.heightPixels)
            }
        }
        fun show(document: PreparedMailDocument, block: (WebView) -> Unit) {
            if (all) { load(auditView, document); block(auditView) } else render(document, block = block)
        }
        try {
        for ((index, sample) in samples.withIndex()) {
            val night = prepare(sample.second, true, sender = sample.first, viewportWidth = if (all) phoneWidth else 360)
            show(night) { view ->
                adapt(view)
                val result = evaluate(view, fullAudit)
                textRuns += result.getInt(1)
                if (result.getJSONArray(0).length() > 0) failures += "sample $index: ${result.getJSONArray(0)}"
                if (all) {
                    val layout = evaluate(view, layoutAudit)
                    report.put(org.json.JSONObject().put("index", index).put("id", sampleIds[index])
                        .put("domain", sample.first.substringAfterLast('@')).put("layout", night.layout.name)
                        .put("contrast", result).put("geometry", layout))
                    if (index % 25 == 0 || index == samples.lastIndex) {
                        java.io.File(instrumentation.targetContext.getExternalFilesDir(null), "mail-rendering-audit.json").writeText(report.toString())
                        instrumentation.sendStatus(0, android.os.Bundle().apply {
                            putString("stream", "\nMail audit: ${index + 1}/${samples.size}, contrast issues=${failures.size}\n")
                        })
                    }
                }
                if (!all && sample.first.substringAfterLast('@').endsWith("okx.com")) {
                    assertEquals("OKX solid footer must not turn text into dark strips", 0,
                        evaluate(view, "return [document.querySelectorAll('.footer-container [data-bondmail-dark-text]').length];").getInt(0))
                    val footer = evaluate(view, "const e=document.querySelector('.footer-container');return [e?getComputedStyle(e).backgroundImage:'none'];")
                    assertEquals("OKX footer must use the night panel color", "none", footer.getString(0))
                }
                if (!all && sample.first.substringAfterLast('@').endsWith("cathaypacific.com") &&
                    hasCathayPhoneLayout(org.jsoup.Jsoup.parse(sample.second))) {
                    assertEquals(MailDocumentLayout.FLUID, night.layout)
                    assertTrue("Actual Cathay mobile content must fit", evaluate(view,
                        "const b=document.getElementById('bondmail-message-body');return [b.scrollWidth-b.clientWidth];").getDouble(0) <= 1)
                }
            }
            if (!all || dayDomains.add(sample.first.substringAfterLast('@'))) show(prepare(sample.second, false, sender = sample.first,
                viewportWidth = if (all) phoneWidth else 360)) { view ->
                val original = evaluate(view, "return [document.documentElement.outerHTML];").toString()
                adapt(view)
                assertEquals("Day palette sample $index", original, evaluate(view, "return [document.documentElement.outerHTML];").toString())
            }
        }
        } finally { if (all) instrumentation.runOnMainSync { auditView.destroy() } }
        android.util.Log.i("MailDarkAudit", "samples=${samples.size}, textRuns=$textRuns, failures=${failures.size}")
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test fun resolvedStylesHaveReadableContrastWithoutChangingMediaOrHiddenCopy() = runBlocking {
        for (sender in listOf("test@example.com", "notice@bybit.com", "notice@bochk.com",
            "notice@apple.com", "notice@osl.com", "notice@ifastgb.com", "notice@mail.dito.ph")) {
            render(prepare(fixture, true, sender = sender)) { view ->
                val before = evaluate(view, snapshot)
                adapt(view)
                val result = evaluate(view, audit)
                assertEquals("Unreadable text for $sender: $result", 0, result.getInt(0))
                assertTrue("Main canvas must be dark", result.getDouble(1) < .13)
                assertEquals("Media pixels/geometry and hidden copy must survive", before.getString(0), evaluate(view, snapshot).getString(0))
                val plates = evaluate(view, "return [getComputedStyle(document.getElementById('white-logo')).backgroundColor,getComputedStyle(document.getElementById('black-logo')).backgroundColor,getComputedStyle(document.getElementById('current-color')).fill];")
                assertEquals("rgba(0, 0, 0, 0)", plates.getString(0))
                assertEquals("rgba(0, 0, 0, 0)", plates.getString(1))
                assertEquals("rgb(0, 128, 0)", plates.getString(2))
                assertEquals("All visible text, including inherited colors, must remain readable",
                    0, evaluate(view, fullAudit).getJSONArray(0).length())
                val footer = evaluate(view, """
                    const e=document.getElementById('okx-footer'),s=getComputedStyle(e);
                    return [s.backgroundImage,s.backgroundColor,e.querySelectorAll('[data-bondmail-dark-text]').length];
                """.trimIndent())
                assertEquals("Verified solid image must not remain as a bright background", "none", footer.getString(0))
                assertEquals("rgb(19, 19, 21)", footer.getString(1))
                assertEquals("Footer copy must have one continuous background", 0, footer.getInt(2))
                val fallback = evaluate(view, "const s=getComputedStyle(document.getElementById('expired-background'));return [s.backgroundColor,s.backgroundImage];")
                assertEquals("Unavailable artwork must not preserve a white paper fallback", "rgb(18, 18, 20)", fallback.getString(0))
                assertTrue("Authored background artwork remains available", fallback.getString(1).contains("url("))
                val flat = evaluate(view, """
                    return [['flat-gradient','clipped-gradient'].map(id=>{
                      const e=document.getElementById(id),s=getComputedStyle(e);
                      return [s.backgroundImage,e.querySelectorAll('[data-bondmail-dark-text]').length,s.webkitTextFillColor];
                    })];
                """.trimIndent()).getJSONArray(0)
                for (i in 0 until flat.length()) {
                    assertEquals("Solid gradient fills must adapt like solid colors", "none", flat.getJSONArray(i).getString(0))
                    assertEquals("Solid gradient copy needs no opaque text strips", 0, flat.getJSONArray(i).getInt(1))
                }
                val media = evaluate(view, """
                    return [['padded-image','black-logo','white-logo','opaque-image','qr'].map(id=>{
                      const e=document.getElementById(id),s=getComputedStyle(e);
                      return [s.backgroundColor,s.filter,e.getBoundingClientRect().width,e.naturalWidth];
                    })];
                """.trimIndent()).getJSONArray(0)
                for (index in 0 until media.length()) {
                    val item = media.getJSONArray(index)
                    assertEquals("No rectangular image backing", "rgba(0, 0, 0, 0)", item.getString(0))
                    if (index < 4) {
                        assertEquals("Decoded pixels determine artwork contrast",
                            if (index < 2) "invert(1)" else "none", item.getString(1))
                        assertEquals("Real PNG must load", 32, item.getInt(3))
                    } else assertTrue("Unreadable media retains contour protection", item.getString(1).contains("drop-shadow"))
                }
                assertEquals("Image padding and object-fit geometry must survive",
                    JSONArray(before.getString(0)).getJSONArray(2).getDouble(4),
                    media.getJSONArray(0).getDouble(2), .1)
                val paper = evaluate(view, "const e=document.getElementById('paper-diagram'),s=getComputedStyle(e);return [e.dataset.bondmailNightPaper,s.filter,s.mixBlendMode];")
                assertEquals("true", paper.getString(0))
                assertTrue("White paper uses the neutral-ink filter", paper.getString(1).contains("bondmail-night-paper"))
                assertEquals("screen", paper.getString(2))
                assertTrue("Sender span selectors cannot hide the artwork caption", evaluate(view,
                    "return [document.querySelector('#artwork [data-bondmail-dark-text]').getBoundingClientRect().width];").getDouble(0) > 0)
                assertEquals("Script/handler must remain blocked", "undefined", result.getString(2))
                val once = evaluate(view, "return [document.getElementById('bondmail-message-body').outerHTML];")
                adapt(view)
                assertEquals("Second lifecycle callback must be idempotent", once.toString(), evaluate(view, "return [document.getElementById('bondmail-message-body').outerHTML];").toString())
            }
        }
    }

    @Test fun daytimeAndExplicitDisplayModesAreUntouched() = runBlocking {
        for ((night, mode) in listOf(false to MailDisplayMode.AUTO, true to MailDisplayMode.ORIGINAL,
            true to MailDisplayMode.LIGHT, false to MailDisplayMode.LIGHT)) {
            render(prepare(fixture, night, mode)) { view ->
                val before = evaluate(view, "return [document.documentElement.outerHTML];").toString()
                adapt(view)
                assertEquals("$night/$mode", before, evaluate(view, "return [document.documentElement.outerHTML];").toString())
            }
        }
    }

    @Test fun reusedWebViewReturnsToOriginalDayPalette() = runBlocking {
        val day = prepare(fixture, false)
        val night = prepare(fixture, true)
        render(day) { view ->
            val baseline = evaluate(view, "return [getComputedStyle(document.getElementById('plain')).color,getComputedStyle(document.getElementById('light')).backgroundColor];")
            load(view, night); adapt(view)
            assertEquals(0, evaluate(view, audit).getInt(0))
            load(view, day); adapt(view)
            assertEquals(baseline.toString(), evaluate(view, "return [getComputedStyle(document.getElementById('plain')).color,getComputedStyle(document.getElementById('light')).backgroundColor];").toString())
        }
    }

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private fun render(document: PreparedMailDocument, widthCssPx: Int? = null, block: (WebView) -> Unit) {
        lateinit var view: WebView
        instrumentation.runOnMainSync {
            view = WebView(instrumentation.targetContext).apply {
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                settings.useWideViewPort = true
                layout(0, 0, widthCssPx?.let { (it * resources.displayMetrics.density).toInt() } ?: 1080, 2400)
            }
        }
        try { load(view, document); block(view) }
        finally { instrumentation.runOnMainSync { view.destroy() } }
    }
    private fun load(view: WebView, document: PreparedMailDocument) {
        val done = CountDownLatch(1)
        instrumentation.runOnMainSync {
            view.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) { done.countDown() }
            }
            view.loadDataWithBaseURL("https://example.invalid", document.html, "text/html", "UTF-8", null)
        }
        assertTrue(done.await(20, TimeUnit.SECONDS))
        // Compare palettes after the shared layout pass; its watcher/data attributes are
        // intentionally installed in both day and night documents before color adaptation.
        evaluate(view, MAIL_LAYOUT_REPAIR_SCRIPT + "\nreturn [true];")
    }
    private fun adapt(view: WebView) {
        val done = CountDownLatch(1)
        instrumentation.runOnMainSync { view.applyMailPresentation { done.countDown() } }
        assertTrue(done.await(10, TimeUnit.SECONDS))
    }
    private fun evaluate(view: WebView, script: String): JSONArray {
        val done = CountDownLatch(1)
        val result = AtomicReference<String>()
        instrumentation.runOnMainSync {
            view.evaluateJavascript("(function(){$script})()") { result.set(it); done.countDown() }
        }
        assertTrue(done.await(10, TimeUnit.SECONDS))
        return JSONArray(result.get())
    }
    private suspend fun prepare(html: String, night: Boolean, mode: MailDisplayMode = MailDisplayMode.AUTO,
        sender: String = "test@example.com", viewportWidth: Int = 360) = MailWebViewCache.preparedDocument(
        key = "dark-test-${System.nanoTime()}", html = html,
        header = MailWebHeader(displayMode = mode, subject = "Contrast fixture", senderName = "Test", senderAddress = sender,
            recipient = "reader@example.invalid", dateLabel = "Today", avatarText = "T"),
        foregroundCss = if (night) "#eeeeee" else "#202124", backgroundCss = if (night) "#000000" else "#f7f7f7",
        linkCss = "#0b57d0", mutedCss = "#666666", headerSurfaceCss = if (night) "#1c1c1e" else "#ffffff",
        avatarBackgroundCss = "#dde7ff", avatarForegroundCss = "#123456", darkMode = night,
        topContentInsetCssPx = 64, subjectBlockHeightCssPx = 84, subjectFontSizeSp = 24f,
        subjectLineHeightSp = 30f, senderBlockHeightCssPx = 112, viewportWidthCssPx = viewportWidth, fontScale = 1f,
    )

    private val snapshot = """
        const ids=['qr','vector','padded-image','hidden','transparent','zero','preview'];
        return [JSON.stringify(ids.map(id=>{const e=document.getElementById(id),s=getComputedStyle(e);
          return [id,e.textContent,e.getAttribute('src'),e.getAttribute('fill'),e.getBoundingClientRect().width,
            s.display,s.visibility,s.opacity,id==='transparent'?s.webkitTextFillColor:''];}))];
    """.trimIndent()

    private val audit = """
        const rgb=s=>{const n=s.match(/[\d.]+/g).map(Number);return n.length===3?n.concat(1):n};
        const over=(a,b)=>a.slice(0,3).map((v,i)=>v*a[3]+b[i]*(1-a[3])).concat(1);
        const lum=c=>{const n=c.slice(0,3).map(v=>{v/=255;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4)});
          return n[0]*.2126+n[1]*.7152+n[2]*.0722};
        const background=e=>{const c=rgb(getComputedStyle(e).backgroundColor);return c[3]>=1?c:over(c,e.parentElement?background(e.parentElement):[0,0,0,1]);};
        let failures=0;
        document.querySelectorAll('[data-check]').forEach(el=>{
          const e=el.querySelector('[data-bondmail-dark-text]')||el, b=background(e);
          const fg=over(rgb(getComputedStyle(e).webkitTextFillColor),b), x=lum(fg),y=lum(b);
          if((Math.max(x,y)+.05)/(Math.min(x,y)+.05)<4.5) failures++;
        });
        return [failures,lum(background(document.getElementById('bondmail-message-body'))),typeof window.senderRan];
    """.trimIndent()

    private fun transparentArtwork(color: Int, opaque: Boolean = false): String {
        val bitmap = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888)
        if (opaque) bitmap.eraseColor(android.graphics.Color.WHITE)
        android.graphics.Canvas(bitmap).drawRect(6f, 6f, 26f, 26f,
            android.graphics.Paint().apply { this.color = color })
        val bytes = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, bytes)
        bitmap.recycle()
        return "data:image/png;base64," + android.util.Base64.encodeToString(bytes.toByteArray(), android.util.Base64.NO_WRAP)
    }

    private val fixture = """
        <html><head><style>
          .white{background:white!important;color:#111!important}.muted{color:#aaa!important}
          #artwork span{display:none!important}
          @media(prefers-color-scheme:dark){.white{color:white!important}}
        </style></head><body bgcolor='#ffffff'>
        <script>window.senderRan=true</script>
        <div id='light' class='white'><p id='plain' data-check>普通正文 Plain text</p>
          <p data-check class='muted'>浅灰页脚 Muted footer</p><a href='https://example.invalid'><span data-check style='color:navy'>Link</span></a>
          <font data-check color='white'>White on white</font>
          <p data-check style='color:#fff;-webkit-text-fill-color:#010101'>Text fill</p></div>
        <table bgcolor='#ffcc00'><tr><td data-check style='color:#ffff00'>Colored table</td></tr></table>
        <div style='background:#111;color:white'><span data-check>Native dark panel</span></div>
        <div style='background:rgba(255,255,255,.7)'><span data-check style='color:rgba(0,0,0,.2)'>Alpha colors</span></div>
        <a data-check style='background:#7132f5;color:white' href='https://example.invalid'>Call to action</a>
        <div style='background-image:linear-gradient(white,black)'><p id='artwork' data-check style='color:white'>Text over artwork</p></div>
        <div id='expired-background' style='background:white url(data:image/png;base64,invalid)'><p data-check style='color:black'>Expired background image fallback</p></div>
        <div id='flat-gradient' style='background:white;background-image:linear-gradient(white,white)'><p data-check style='color:black'>Solid paper gradient must become a continuous dark panel</p></div>
        <p id='clipped-gradient' data-check style='color:transparent;-webkit-text-fill-color:transparent;background-image:linear-gradient(black,black);background-clip:text;-webkit-background-clip:text'>Visible text drawn through a solid gradient</p>
        <div id='okx-footer' style='background-color:#fafafa;background-image:url("https://static.coinall.ltd/cdn/assets/imgs/245/490940FE70FB2B95.png")'>
          <p data-check style='color:#000'>Footer help and legal copy</p>
          <a data-check style='color:#000' href='https://example.invalid'>Customer support</a>
        </div>
        <div style='opacity:.1'><span data-check>Faint copy</span></div>
        <p id='hidden' style='display:none;color:white'>Preheader</p>
        <p id='transparent' style='color:transparent'>Transparent preheader</p>
        <p id='zero' style='opacity:0'>Invisible preheader</p>
        <p id='preview' style='max-height:0;overflow:hidden'>Clipped preview</p>
        <p data-check style='background:#000;color:#000!important'>Black authored text on black</p>
        <div style='background:#000'><a href='https://example.invalid'><strong data-check style='color:#000;-webkit-text-fill-color:#000'>Nested black link</strong></a></div>
        <img id='padded-image' width='100' height='60' style='box-sizing:content-box;padding:10px;background:#fff!important;object-fit:contain' src='${transparentArtwork(android.graphics.Color.BLACK)}'>
        <img id='opaque-image' width='50' height='50' src='${transparentArtwork(android.graphics.Color.BLACK, opaque = true)}'>
        <img id='paper-diagram' width='80' height='80' src='${transparentArtwork(android.graphics.Color.rgb(0, 200, 150), opaque = true)}'>
        <img id='qr' width='96' height='96' src='cid:test-qr' onerror='window.senderRan=true'>
        <svg width='30' height='30'><path id='vector' fill='#111111' d='M0 0h30v30H0z'/></svg>
        <div style='background:#111'><img id='white-logo' src='${transparentArtwork(android.graphics.Color.WHITE)}' width='30' height='30'></div>
        <div style='background:white'><img id='black-logo' src='${transparentArtwork(android.graphics.Color.BLACK)}' width='30' height='30'></div>
        <div style='color:green'><svg width='30' height='30'><path id='current-color' fill='currentColor' d='M0 0h30v30H0z'/></svg></div>
        </body></html>
    """.trimIndent()

    private val layoutAudit = """
        const root=document.getElementById('bondmail-message-body'),narrow=[],bright=[],tiny=[],overflow=[];
        const name=e=>e.tagName+(e.id?'#'+e.id:'')+(e.className&&typeof e.className==='string'?'.'+e.className.trim().split(/\s+/).slice(0,2).join('.'):'');
        for(const e of root.querySelectorAll('*')) {
          const s=getComputedStyle(e),r=e.getBoundingClientRect(),font=parseFloat(s.fontSize);
          if(!r.width||!r.height||s.display==='none'||s.visibility!=='visible'||Number(s.opacity)===0)continue;
          if(r.right>root.getBoundingClientRect().right+2 && overflow.length<32)
            overflow.push([name(e),Math.round(r.width),s.width,s.minWidth,s.whiteSpace,s.overflowWrap,e.getAttribute('width'),s.padding]);
          if(e.closest('svg,style,script,img,picture'))continue;
          const own=[...e.childNodes].filter(n=>n.nodeType===3).map(n=>n.textContent).join('').trim();
          const width=e.clientWidth-parseFloat(s.paddingLeft)-parseFloat(s.paddingRight);
          const p=e.parentElement,ps=getComputedStyle(p),parent=p.clientWidth-parseFloat(ps.paddingLeft)-parseFloat(ps.paddingRight);
          if(['P','DIV','SECTION'].includes(e.tagName)&&own.length>25&&width<90&&parent>180&&r.height>font*5.5)
            narrow.push([name(e),Math.round(width),Math.round(parent),Math.round(r.height),font]);
          const c=s.backgroundColor.match(/[\d.]+/g).map(Number);
          if(c.length===3||c[3]>.95)if(Math.min(...c.slice(0,3))>180&&r.width>root.clientWidth*.6&&r.height>60)
            bright.push([name(e),Math.round(r.width),Math.round(r.height),s.backgroundColor,s.backgroundImage!=='none']);
          if(own.length>35&&font>0&&font<10)tiny.push([name(e),font]);
        }
        return [root.clientWidth,root.scrollWidth,narrow,bright,root.querySelectorAll('[data-bondmail-dark-text]').length,tiny,overflow];
    """.trimIndent()

    private val fullAudit = """
        const rgb=s=>{const n=s.match(/[\d.]+/g).map(Number);return n.length===3?n.concat(1):n};
        const over=(a,b)=>a.slice(0,3).map((v,i)=>v*a[3]+b[i]*(1-a[3])).concat(1);
        const lum=c=>{const n=c.slice(0,3).map(v=>{v/=255;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4)});
          return n[0]*.2126+n[1]*.7152+n[2]*.0722};
        const bg=e=>{const c=rgb(getComputedStyle(e).backgroundColor);return c[3]>=1?c:over(c,e.parentElement?bg(e.parentElement):[0,0,0,1]);};
        const failures=[];let count=0;
        document.querySelectorAll('#bondmail-message-body *').forEach(e=>{
          if(e.closest('svg,style,script')||![...e.childNodes].some(n=>n.nodeType===3&&n.textContent.trim()))return;
          const s=getComputedStyle(e),r=e.getBoundingClientRect();
          if(!r.width||!r.height||parseFloat(s.fontSize)<1||parseFloat(s.textIndent)<-100)return;
          for(let p=e;p;p=p.parentElement){const t=getComputedStyle(p);if(t.display==='none'||t.visibility!=='visible'||
            Number(t.opacity)===0||(t.maxHeight==='0px'&&t.overflowY==='hidden'))return;}
          const c=rgb(s.webkitTextFillColor);if(c[3]===0)return;
          const b=bg(e),x=lum(over(c,b)),y=lum(b),ratio=(Math.max(x,y)+.05)/(Math.min(x,y)+.05);
          count++;
          if(ratio<4.5)failures.push([e.tagName,ratio.toFixed(2),s.webkitTextFillColor,s.backgroundColor]);
        });
        return [failures,count];
    """.trimIndent()
}
