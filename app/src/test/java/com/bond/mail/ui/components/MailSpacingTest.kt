package com.bond.mail.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class MailSpacingTest {
    @Test fun mobileShorthandsKeepEveryValueAndTheirPriority() {
        val css = "@media(max-width:480px){.subtitle{padding:14px 10px 10px!important;}" +
            ".title{padding:18px 10px 20px 10px!important;}}"
        assertEquals(css, MailWebViewCache.capHorizontalSpacing(css))
    }

    @Test fun desktopGuttersAreCappedWithoutChangingVerticalInsets() {
        assertEquals("padding:14px 24px 0!important;margin:20px 24px 30px 24px;",
            MailWebViewCache.capHorizontalSpacing("padding:14px 110px 0!important;margin:20px 80px 30px 90px;"))
        assertEquals("padding:60px 24px;margin-left:24px;",
            MailWebViewCache.capHorizontalSpacing("padding:60px;margin-left:110px;"))
    }

    @Test fun relativeAndCalculatedSpacingIsPreserved() {
        val css = "padding:calc(10px + 2vw) 20px;margin:0 auto;padding-left:10%;"
        assertEquals(css, MailWebViewCache.capHorizontalSpacing(css))
    }
}
