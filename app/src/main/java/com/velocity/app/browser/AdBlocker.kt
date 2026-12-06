package com.velocity.app.browser

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object AdBlocker {
    private val blockedDomains = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "ads.pubmatic.com",
        "adnxs.com",
        "rubiconproject.com",
        "openx.net",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "scorecardresearch.com",
        "quantserve.com",
        "moatads.com",
        "adsafeprotected.com",
        "amazon-adsystem.com",
        "media.net",
        "mgid.com",
        "revcontent.com",
        "zedo.com",
        "onclickads.net",
        "admob.com",
        "unityads.unity3d.com",
        "applovin.com"
    )

    private val blockedKeywords = listOf(
        "/pagead/",
        "/adserver",
        "/popunder",
        "doubleclick.net/gampad",
        "googlesyndication.com/pagead"
    )

    fun shouldBlock(url: String): Boolean {
        val lower = url.lowercase()
        val host = Uri.parse(lower).host ?: return false
        if (blockedDomains.any { host == it || host.endsWith(".$it") }) {
            return true
        }
        return blockedKeywords.any { lower.contains(it) }
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }
}
