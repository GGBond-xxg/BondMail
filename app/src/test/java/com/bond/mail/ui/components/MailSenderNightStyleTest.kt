package com.bond.mail.ui.components

import org.jsoup.Jsoup
import org.junit.Assert.*
import org.junit.Test

class MailSenderNightStyleTest {
    @Test fun okxMonochromeIconsInvertButStoreBadgesAndOtherArtworkDoNot() {
        val doc = Jsoup.parse("""<img id='social' src='https://static.coinall.ltd/cdn/assets/imgs/249/FC95E4839EE41214.png'>
            <img id='store' src='https://static.coinall.ltd/cdn/assets/imgs/249/4F9D9526100A3439.png'>
            <img id='other' src='https://example.org/cdn/assets/imgs/249/FC95E4839EE41214.png'>""")
        markOkxNightArtwork(doc)
        assertEquals("monochrome", doc.getElementById("social")!!.attr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("store")!!.hasAttr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("other")!!.hasAttr("data-bondmail-night-artwork"))
    }

    @Test fun onlyVerifiedSolidTilesAreRemovedWithoutChangingArtworkOrPanelColor() {
        val doc = Jsoup.parse("""<div id='tile' style='background-color:#fafafa;background-image:url("https://static.coinall.ltd/cdn/assets/imgs/245/490940FE70FB2B95.png")'></div>
            <div id='art' style='background-image:url("https://static.coinall.ltd/artwork.png")'></div>
            <div id='lookalike' style='background-image:url("https://static.coinall.ltd.example.org/cdn/assets/imgs/245/490940FE70FB2B95.png")'></div>""")
        val artwork = doc.getElementById("art")!!.attr("style")
        val lookalike = doc.getElementById("lookalike")!!.attr("style")
        removeVerifiedSolidBackgroundImages(doc)
        assertEquals("background-color:#fafafa;background-image:none", doc.getElementById("tile")!!.attr("style"))
        assertEquals(artwork, doc.getElementById("art")!!.attr("style"))
        assertEquals(lookalike, doc.getElementById("lookalike")!!.attr("style"))
    }

    @Test fun viewportOrIncompleteMobileCssCannotOptInFixedStatements() {
        assertFalse(hasCathayPhoneLayout(Jsoup.parse("""<meta name='viewport' content='width=device-width'>
            <style>@media(max-width:620px){.deviceWidth{width:100%}}</style>
            <table class='deviceWidth' width='700'><tr><td>Fixed content</td></tr></table>""")))
    }

    @Test fun onlyVerifiedTransparentAssetsReceiveNightArtworkTreatment() {
        val doc = Jsoup.parse("""<img id='icon' src='https://www.cathaypacific.com/content/dam/cx/applications/email/assets-lrp/member-icon.png'>
            <img id='brand' src='https://www.cathaypacific.com/content/dam/cx/applications/email/header-lrp/cathay80-zh.png'>
            <img id='qr' src='https://www.cathaypacific.com/qr.png' data-bondmail-night-artwork='monochrome'>
            <img id='lookalike' src='https://www.cathaypacific.com.example.org/content/dam/cx/applications/email/assets-lrp/member-icon.png'>""")
        markCathayNightArtwork(doc)
        assertEquals("monochrome", doc.getElementById("icon")!!.attr("data-bondmail-night-artwork"))
        assertEquals("brand", doc.getElementById("brand")!!.attr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("qr")!!.hasAttr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("lookalike")!!.hasAttr("data-bondmail-night-artwork"))
    }
}
