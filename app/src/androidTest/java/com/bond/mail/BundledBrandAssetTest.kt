package com.bond.mail

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.mail.data.mail.BundledSenderBrands
import com.bond.mail.ui.components.contactLogoBitmap
import com.bond.mail.ui.components.contactLogoSvgMarkup
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BundledBrandAssetTest {
    @Test fun allNewBrandsRenderRealVectorsAndCorrectAliases() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val aliases = context.assets.open("contact_logos/domains.json").bufferedReader().use { JSONObject(it.readText()) }
        val failures = mutableListOf<String>()
        BundledSenderBrands.entries.chunked(52).forEachIndexed { sheetIndex, entries ->
            val sheet = Bitmap.createBitmap(1040, ((entries.size + 3) / 4) * 132, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheet)
            canvas.drawColor(Color.WHITE)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            entries.forEachIndexed { index, entry ->
                entry.domains.forEach { assertEquals(it, entry.key, aliases.getString(it)) }
                val address = "icon-check@mail.${entry.domains.first()}"
                val markup = contactLogoSvgMarkup(context, "Notice", address)
                assertNotNull("${entry.key} vector is missing", markup)
                // An exact display name must select the same SVG when the domain is unknown.
                assertEquals(entry.key, markup, contactLogoSvgMarkup(context, entry.title, "icon-check@example.org"))
                val x = (index % 4) * 260f
                val y = (index / 4) * 132f
                for (dark in listOf(false, true)) {
                    val dx = x + if (dark) 130f else 0f
                    paint.color = if (dark) Color.rgb(26, 30, 40) else Color.rgb(238, 243, 250)
                    canvas.drawRect(dx + 4, y + 4, dx + 126, y + 96, paint)
                    val tint = if (dark) Color.rgb(177, 202, 255) else Color.rgb(40, 88, 173)
                    val icon = requireNotNull(contactLogoBitmap(context, "Notice", address, tint, 72)) { entry.key }
                    canvas.drawBitmap(icon, dx + 29, y + 14, null)
                    if (!dark) {
                        val pixels = IntArray(72 * 72)
                        icon.getPixels(pixels, 0, 72, 0, 0, 72, 72)
                        val coverage = pixels.count { Color.alpha(it) > 128 }.toFloat() / pixels.size
                        val maxCoverage = if (entry.key in setOf("canva", "eventbrite", "rippling", "runway")) .75f else .94f
                        if (coverage < .015f || coverage > maxCoverage) failures += "${entry.key}: coverage=$coverage"
                    }
                    icon.recycle()
                }
                paint.color = Color.BLACK
                paint.textSize = 16f
                canvas.drawText(entry.title, x + 8, y + 118, paint)
            }
            File(context.getExternalFilesDir(null), "brand-catalog-${sheetIndex + 1}.png").outputStream().use {
                sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            sheet.recycle()
        }
        assertTrue("Blank or opaque icons: $failures", failures.isEmpty())
    }
    @Test fun requestedBrandMarksRenderAtMailAvatarSize() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixtures = listOf("天猫" to "tmall.com", "恒生银行" to "hangseng.com", "星财富" to "fosunwealth.hk",
            "GetBlock" to "getblock.io", "MayaBank" to "mayabank.ph", "天星银行" to "elebank.com", "平安数字" to "pingandb.com")
        val sheet = Bitmap.createBitmap(980, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fixtures.forEachIndexed { index, (name, domain) ->
            val markup = requireNotNull(contactLogoSvgMarkup(context, name, "notice@$domain"))
            assertEquals(name, markup, contactLogoSvgMarkup(context, name, "notice@example.org"))
            if (domain == "pingandb.com") assertTrue("An must retain its transparent counters", markup.contains("evenodd"))
            listOf(false, true).forEachIndexed { row, dark ->
                val x = index * 140f
                val y = row * 150f
                paint.color = if (dark) Color.rgb(26, 30, 40) else Color.rgb(238, 243, 250)
                canvas.drawRect(x, y, x + 140, y + 150, paint)
                val tint = if (dark) Color.rgb(177, 202, 255) else Color.rgb(40, 88, 173)
                val icon = requireNotNull(contactLogoBitmap(context, name, "notice@$domain", tint, 48))
                canvas.drawBitmap(icon, x + 12, y + 18, null)
                val large = requireNotNull(contactLogoBitmap(context, name, "notice@$domain", tint, 72))
                canvas.drawBitmap(large, x + 64, y + 6, null)
                paint.color = if (dark) Color.WHITE else Color.BLACK
                paint.textSize = 17f
                canvas.drawText(name, x + 8, y + 112, paint)
                icon.recycle(); large.recycle()
            }
        }
        File(context.getExternalFilesDir(null), "requested-brands-v1.6.8.png").outputStream().use {
            sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        sheet.recycle()
    }

}
