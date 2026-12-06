package com.velocity.app.browser

import android.net.Uri
import android.util.Patterns
import java.net.URLEncoder

object BrowserUrlHelper {
    const val GOOGLE_HOME = "https://www.google.com"
    const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun resolveInputToUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return GOOGLE_HOME

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }

        val hasSpaces = trimmed.contains(' ')
        val looksLikeDomain = !hasSpaces &&
            (trimmed.contains('.') && Patterns.WEB_URL.matcher("https://$trimmed").matches())

        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            "https://www.google.com/search?q=$encoded"
        }
    }

    fun extractHost(url: String): String {
        return runCatching { Uri.parse(url).host?.removePrefix("www.") ?: url }.getOrDefault(url)
    }
}
