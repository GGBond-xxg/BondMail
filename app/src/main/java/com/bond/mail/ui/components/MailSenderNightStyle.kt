package com.bond.mail.ui.components

import org.jsoup.nodes.Document
import java.net.URI

/** This verified offer is one blue composition sliced into PNGs and live table cells. */
internal fun preserveGetblockOfferArtwork(document: Document) {
    val base = "/46ab3bd5/"
    val price = base + "AyEsbN1ekLX11Gb5dPzVvri8OcMZqy.png"
    val backgrounds = setOf("HFg01oJ52z7ZE4iK7nEhs7FuZqz7L5", "48VERxCcAz824mJ2BuGPPsTwHOPw1k",
        "9nuMbuiDhSlkptLZlWefQZtz9yBTq9", "vqeill1tcTURkq38TtN1PKXdNy0S0q", "PBlAVRTRNGJgVC1P2edZOCaQZnh9Jk")
        .map { "$base$it.png" }.toSet()
    val slices = setOf("GhKXIUw7OgGsUiv59MQQ4KbR3O7b3r", "1WyFYgDi43l82aXDfgzX1YhjPcGRRA",
        "AyEsbN1ekLX11Gb5dPzVvri8OcMZqy", "BW3aqERcMVSV8xwu0OygCHHbCRj5tU",
        "y1R40RUtZlZMFopCW7K2uJVaU14r0s", "Odvl8iC0GMt5kDhHO934zZ5zbXGN18")
        .map { "$base$it.png" }.toSet()
    fun path(value: String): String? = runCatching { URI(value) }.getOrNull()
        ?.takeIf { it.host.equals("img.markastorage.com", ignoreCase = true) }?.path
    for (image in document.select("img[src]").filter { path(it.attr("src")) == price }) {
        val card = image.parents().firstOrNull { parent ->
            parent.tagName() == "table" && parent.select("td[background]")
                .mapNotNull { path(it.attr("background")) }.toSet().containsAll(backgrounds)
        } ?: continue
        val assets = card.select("td[background],img[src]").filter {
            path(it.attr("background")) in backgrounds || path(it.attr("src")) in slices
        }
        for (asset in assets) {
            asset.parents().firstOrNull { it.tagName() == "tr" &&
                (it.parent() == card || it.parent()?.parent() == card) }
                ?.attr("data-bondmail-preserve-artwork", "getblock-offer")
        }
        // Keep copy readable when a sliced background is unavailable, without painting
        // blue behind the transparent outer corners of the original PNGs.
        card.select("td[background]").filter { path(it.attr("background")) in backgrounds }.forEach {
            it.attr("style", it.attr("style") + ";background-color:#266ef1!important;")
            if (path(it.attr("background")) == base + "PBlAVRTRNGJgVC1P2edZOCaQZnh9Jk.png")
                it.attr("data-bondmail-artwork-metrics", "")
        }
        card.select("[data-bondmail-preserve-artwork] span")
            .filter { it.text().matches(Regex("\\d[\\d.,]*[KMB%]?", RegexOption.IGNORE_CASE)) }
            .forEach { it.attr("data-bondmail-artwork-value", "") }
    }
}

/** Verified OKX/ZA assets are opaque single-color tiles, not artwork.
 * Keep their authored background-color so the normal night palette can adapt the whole panel.
 */
internal fun removeVerifiedSolidBackgroundImages(document: Document) {
    val tiles = setOf(
        "/cdn/assets/imgs/2411/48BF7422C81F88F4.png",
        "/cdn/assets/imgs/245/490940FE70FB2B95.png",
    )
    fun isSolidTile(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return (uri.host.equals("static.coinall.ltd", ignoreCase = true) && uri.path in tiles) ||
            (uri.host.equals("cdn.zaticdn.com", ignoreCase = true) &&
                uri.path == "/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/180/afcf706f-2a0c-4bc1-9d77-c31fdf24d9f3/white-bg.jpg")
    }
    document.select("[background]").filter { isSolidTile(it.attr("background")) }.forEach { it.removeAttr("background") }
    val url = Regex("""(?i)url\(\s*(['"]?)([^)'"\s]+)\1\s*\)""")
    document.select("[style]").forEach { element ->
        val original = element.attr("style")
        val style = url.replace(original) { match ->
            if (isSolidTile(match.groupValues[2])) "none"
            else match.value
        }
        if (style != original) element.attr("style", style)
    }
}

/** These six verified footer assets contain only black ink and transparency, no brand colors. */
internal fun markOkxNightArtwork(document: Document) {
    val icons = setOf("FC95E4839EE41214", "F153BF4668FAB7FE", "53CA7F919E1EFD5B",
        "A9D82DDDAD096345", "EF67DEF8C9EF91CE", "ABE7CA11B16F3380")
        .map { "/cdn/assets/imgs/249/$it.png" }.toSet()
    document.select("img[src]").forEach { image ->
        val uri = runCatching { URI(image.attr("src")) }.getOrNull() ?: return@forEach
        if (uri.host.equals("static.coinall.ltd", ignoreCase = true) && uri.path in icons) {
            image.attr("data-bondmail-night-artwork", "monochrome")
        }
    }
}

/** Verified transparent Spark wordmark: black lettering beside the blue paper plane. */
internal fun markSparkNightArtwork(document: Document) {
    document.select("img[src]").forEach { image ->
        val uri = runCatching { URI(image.attr("src")) }.getOrNull() ?: return@forEach
        if (uri.host == "cdn-mailguru.readdle.com" &&
            uri.path == "/images/2022.10.12_spark.announcement/bd8fbf2162c74d9b88ea2184c1dbb3d9.png") {
            image.attr("data-bondmail-night-artwork", "brand-invert")
        }
    }
}

/** Verified Samsung masthead/navigation PNGs contain only dark lettering on white paper. */
internal fun markSamsungNightArtwork(document: Document) {
    val paper = setOf("EE2903B9F9F9F42D2399B3C59DF432A0", "458793103B88D29E79AD0E80781F0388",
        "2C1FEFEC6B62BA396F435B574181526D", "AA55072E02BFB6DC26B8A9C7930E3766",
        "BCCD72F2AB282D984F1AD206FF92FC86", "B548E5F239E3ACE16D119758F6CB3D8C",
        "C04F96D568B72A781C667CD961314D2E", "9A0ACECA1249092EC738C72D12D94C44")
        .map { "/res/img/$it.png" }.toSet()
    document.select("img[src]").forEach { image ->
        val uri = runCatching { URI(image.attr("src")) }.getOrNull() ?: return@forEach
        if (uri.host == "res10.info.samsungusa.com" && uri.path in paper)
            image.attr("data-bondmail-night-artwork", "paper")
    }
}

/** Verified ZA header has dark lettering on white; its companion PNG is an empty white spacer. */
internal fun markZaNightArtwork(document: Document) {
    document.select("img[src]").forEach { image ->
        val uri = runCatching { URI(image.attr("src")) }.getOrNull() ?: return@forEach
        if (uri.host != "cdn.zaticdn.com") return@forEach
        val style = when (uri.path) {
            "/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/61/0cdfd72f-8461-4586-8496-4470959627d3/邮件Header-简体@3x.png" -> "paper"
            "/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/180/d45a38ed-08ef-49be-ba30-3f4c2e471765/footer-zabank-desc-zh.png" -> "paper"
            "/zaip/aim/prd/2026-12-03/2cfa58824d3f46c3ab9f967248ea109d.png" -> "paper-cutout"
            "/zati/zati-amp-materialcenter-service/zaml/Zaintl_PRD/zaml/180/8965e0ac-df01-451d-8cc8-38f4dbb0427d/header-placeholder-white-bg.png" -> "spacer"
            else -> null
        }
        if (style != null) image.attr("data-bondmail-night-artwork", style)
    }
}

/** Require the actual wrapper, stacking and phone-width rules, not just a viewport declaration. */
internal fun hasCathayPhoneLayout(document: Document): Boolean {
    if (document.select("table.deviceWidth").isEmpty()) return false
    val css = document.select("style").joinToString("\n") { it.data() }
    val mobile = css.substringAfter("@media", "")
    return Regex("(?i)max-width\\s*:\\s*(?:620|480)px").containsMatchIn(mobile) &&
        Regex("(?is)\\.deviceWidth\\s*\\{[^}]*width\\s*:\\s*100%").containsMatchIn(mobile) &&
        Regex("(?is)\\.deviceWidthLarger\\s*\\{[^}]*width\\s*:\\s*100%").containsMatchIn(mobile) &&
        Regex("(?is)\\.fullWidthBlock\\s*\\{[^}]*display\\s*:\\s*block").containsMatchIn(mobile)
}

/** Verified transparent assets from the sender's own preview. Never classify by vague "icon"/"QR" hints. */
internal fun markCathayNightArtwork(document: Document) {
    document.select("[data-bondmail-night-artwork]").forEach { it.removeAttr("data-bondmail-night-artwork") }
    document.select("img[src]").forEach { image ->
        val uri = runCatching { URI(image.attr("src")) }.getOrNull() ?: return@forEach
        if (uri.host != "www.cathaypacific.com") return@forEach
        val style = when (uri.path) {
            "/content/dam/cx/applications/email/assets-lrp/member-icon.png",
            "/content/dam/cx/applications/email/assets-lrp/asiamiles.png" -> "monochrome"
            "/content/dam/cx/applications/email/header-lrp/cathay80-zh.png",
            "/content/dam/cx/applications/email/assets-lrp/status_points.png",
            "/content/dam/cx/applications/email/assets-lrp/link-arrow.png" -> "brand"
            else -> null
        }
        if (style != null) image.attr("data-bondmail-night-artwork", style)
    }
}
