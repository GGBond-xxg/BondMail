package com.bond.mail.ui.components

import org.jsoup.nodes.Document
import java.net.URI

/** Verified OKX assets are opaque, single-color tiles (#f4f4f4 and #fafafa), not artwork.
 * Keep their authored background-color so the normal night palette can adapt the whole panel.
 */
internal fun removeVerifiedSolidBackgroundImages(document: Document) {
    val tiles = setOf(
        "/cdn/assets/imgs/2411/48BF7422C81F88F4.png",
        "/cdn/assets/imgs/245/490940FE70FB2B95.png",
    )
    val url = Regex("""(?i)url\(\s*(['"]?)([^)'"\s]+)\1\s*\)""")
    document.select("[style]").forEach { element ->
        val original = element.attr("style")
        val style = url.replace(original) { match ->
            val uri = runCatching { URI(match.groupValues[2]) }.getOrNull()
            if (uri?.host.equals("static.coinall.ltd", ignoreCase = true) && uri?.path in tiles) "none"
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
