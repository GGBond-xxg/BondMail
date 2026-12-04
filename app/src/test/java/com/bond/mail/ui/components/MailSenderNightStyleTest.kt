package com.bond.mail.ui.components

import org.jsoup.Jsoup
import org.junit.Assert.*
import org.junit.Test

class MailSenderNightStyleTest {
    @Test fun samsungPaperLabelsAdaptWithoutTouchingProductPhotography() {
        val doc = Jsoup.parse("""<img id='logo' src='https://res10.info.samsungusa.com/res/img/EE2903B9F9F9F42D2399B3C59DF432A0.png'>
            <img id='photo' src='https://res10.info.samsungusa.com/res/img/A042AB6DB060CA9D2D5941790CEF1858.jpg'>
            <img id='lookalike' src='https://other.example/res/img/EE2903B9F9F9F42D2399B3C59DF432A0.png'>""")
        markSamsungNightArtwork(doc)
        assertEquals("paper", doc.getElementById("logo")!!.attr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("photo")!!.hasAttr("data-bondmail-night-artwork"))
        assertFalse(doc.getElementById("lookalike")!!.hasAttr("data-bondmail-night-artwork"))
    }
    @Test fun zaHeaderIsRecoloredWhileItsBlankSpacerKeepsGeometry() {
        val base = "https://cdn.zaticdn.com/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/"
        val doc = Jsoup.parse("""<img id='header' src='${base}61/0cdfd72f-8461-4586-8496-4470959627d3/邮件Header-简体@3x.png'>
            <img id='spacer' width='234' height='96' src='${base}180/8965e0ac-df01-451d-8cc8-38f4dbb0427d/header-placeholder-white-bg.png'>
            <img id='footer' src='${base}180/d45a38ed-08ef-49be-ba30-3f4c2e471765/footer-zabank-desc-zh.png'>
            <img id='photo' src='https://cdn.zaticdn.com/promotion.png'>""")
        markZaNightArtwork(doc)
        assertEquals("paper", doc.getElementById("header")!!.attr("data-bondmail-night-artwork"))
        assertEquals("paper", doc.getElementById("footer")!!.attr("data-bondmail-night-artwork"))
        assertEquals("spacer", doc.getElementById("spacer")!!.attr("data-bondmail-night-artwork"))
        assertEquals("234", doc.getElementById("spacer")!!.attr("width"))
        assertFalse(doc.getElementById("photo")!!.hasAttr("data-bondmail-night-artwork"))
    }

    @Test fun verifiedZaWhiteTileIsRemovedFromCssAndLegacyBackgroundAttribute() {
        val url = "https://cdn.zaticdn.com/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/180/afcf706f-2a0c-4bc1-9d77-c31fdf24d9f3/white-bg.jpg"
        val doc = Jsoup.parse("""<table background='$url' style='background:#fff url("$url") center top / auto repeat'><tr><td>Text</td></tr></table>""")
        removeVerifiedSolidBackgroundImages(doc)
        assertFalse(doc.selectFirst("table")!!.hasAttr("background"))
        assertEquals("background:#fff none center top / auto repeat", doc.selectFirst("table")!!.attr("style"))
    }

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
