package com.bond.mail.data.mail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BundledSenderBrandsTest {
    @Test fun allBundledBrandsResolveByDomainAndExactDisplayName() {
        BundledSenderBrands.entries.forEach { entry ->
            entry.domains.forEach { domain ->
                assertEquals(domain, entry.key, BrandMatcher.match("Notice", "notice@$domain").key)
                assertEquals(domain, entry.key, BrandMatcher.match("Notice", "notice@mail.$domain").key)
            }
            entry.names.forEach { name ->
                assertEquals(name, entry.key, BrandMatcher.match(name.uppercase(), "notice@example.org").key)
            }
        }
    }

    @Test fun brandRegistryRejectsLookalikeDomainsAndPartialNames() {
        BundledSenderBrands.entries.forEach { entry ->
            entry.domains.forEach { domain ->
                // A misspelled product subdomain still belongs to the real parent company.
                val parent = if (domain == "quickbooks.intuit.com") "intuit" else null
                assertEquals(domain, parent, BundledSenderBrands.byDomain("not$domain")?.key)
                assertNull(domain, BundledSenderBrands.byDomain("$domain.example.org"))
            }
            entry.names.forEach { name ->
                assertNull(name, BundledSenderBrands.byName("example $name sender"))
            }
        }
    }

    @Test fun officialDomainsWinOverUnrelatedDisplayNamesAndProductDomainsWinOverParents() {
        assertEquals("toobit", BrandMatcher.match("Google", "notice@toobit.com").key)
        assertEquals("blofin", BrandMatcher.match("Exchange", "notice@mail.blofin.com").key)
        assertEquals("tapbit", BrandMatcher.match("Exchange", "notice@tapbit.com").key)
        assertEquals("xt", BrandMatcher.match("Exchange", "notice@xt.com").key)
        assertEquals("ebay", BrandMatcher.match("Shopping", "notice@ebay.co.uk").key)
        assertEquals("quickbooks", BrandMatcher.match("Intuit", "notice@e.quickbooks.intuit.com").key)
        assertEquals("intuit", BrandMatcher.match("QuickBooks", "notice@intuit.com").key)
        assertEquals("wechat", BrandMatcher.match("QQ", "notice@weixin.qq.com").key)
    }

    @Test fun exchangeNamesDoNotMatchArbitraryWordsAddressesOrSubjectMentions() {
        listOf("Next", "Text", "Context", "BloFinch", "Toobitcoin", "Tapbitcoin").forEach { name ->
            assertEquals(name, "unknown", BrandMatcher.match(name, "notice@example.org").key)
        }
        assertEquals("unknown", BrandMatcher.match("Notice", "xt@example.org").key)
        assertEquals("unknown", BrandMatcher.match("Notice", "notice@example.org", "Toobit BloFin Tapbit XT.COM eBay").key)
    }
    @Test fun requestedBrandFamiliesShareLogosWithoutStealingMayaMobileOrLookalikes() {
        mapOf(
            "恒生银行香港账户通知" to "hangseng", "恆生中國通知" to "hangseng",
            "Hang Seng Bank Alerts" to "hangseng", "星财富交易通知" to "fosunwealth",
            "复兴国际证券" to "fosunwealth", "復星國際證券電子結單" to "fosunwealth",
            "天猫订单提醒" to "tmall", "天星銀行通知" to "elebank", "象象銀行結單" to "elebank",
            "大象银行" to "elebank", "平安国际" to "pingan", "平安數字銀行通知" to "pingan",
            "平安保险电子保单" to "pingan", "MayaBank Notifications" to "maya", "GetBlock Updates" to "getblock",
        ).forEach { (name, expected) -> assertEquals(name, expected, BrandMatcher.match(name, "notice@example.org").key) }
        listOf("GetBlockchain", "Tmallory", "Pinganimal", "Mayan", "Airstarter", "祝你平安").forEach {
            assertEquals(it, "unknown", BrandMatcher.match(it, "notice@example.org").key)
        }
        assertEquals("simcard", BrandMatcher.match("Maya Bank", "notice@maya.net").key)
        assertEquals("simcard", BrandMatcher.match("Maya Mobile", "notice@example.org").key)
        assertEquals("maya", BrandMatcher.match("Maya eSIM", "notice@mayabank.ph").key)
        assertEquals("unknown", BrandMatcher.match("Notice", "notice@example.org", "平安 恒生 GetBlock MayaBank").key)
    }

}
