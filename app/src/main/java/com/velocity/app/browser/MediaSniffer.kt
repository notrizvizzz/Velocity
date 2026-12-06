package com.velocity.app.browser

import android.net.Uri
import android.webkit.MimeTypeMap
import com.velocity.app.data.model.SniffedMedia

object MediaSniffer {
    private val mediaExtensions = mapOf(
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "mkv" to "video/x-matroska",
        "webm" to "video/webm",
        "mov" to "video/quicktime",
        "avi" to "video/x-msvideo",
        "flv" to "video/x-flv",
        "3gp" to "video/3gpp",
        "ts" to "video/mp2t",
        "m3u8" to "application/vnd.apple.mpegurl",
        "mpd" to "application/dash+xml",
        "mp3" to "audio/mpeg",
        "m4a" to "audio/mp4",
        "aac" to "audio/aac",
        "ogg" to "audio/ogg",
        "flac" to "audio/flac",
        "wav" to "audio/wav",
        "opus" to "audio/opus",
        "apk" to "application/vnd.android.package-archive",
        "zip" to "application/zip",
        "rar" to "application/vnd.rar",
        "7z" to "application/x-7z-compressed",
        "pdf" to "application/pdf"
    )

    private val urlPathSignals = listOf(
        ".mp4", ".mkv", ".webm", ".m4v", ".mov",
        ".mp3", ".m4a", ".aac", ".flac",
        ".m3u8", ".mpd", "mime=video", "mime=audio", "videoplayback"
    )

    fun inspectUrl(
        url: String,
        sourcePageUrl: String,
        pageTitle: String,
        headers: Map<String, String> = emptyMap()
    ): SniffedMedia? {
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) return null

        val lower = url.lowercase()
        // Skip tiny ad/tracking pixels or static web assets
        if (lower.endsWith(".js") || lower.endsWith(".css") || lower.endsWith(".svg") ||
            lower.endsWith(".woff2") || lower.endsWith(".ico")
        ) return null

        val uri = Uri.parse(url)
        val lastSeg = uri.lastPathSegment.orEmpty()
        val ext = lastSeg.substringAfterLast('.', "").lowercase()
        val matchedMime = mediaExtensions[ext]

        val hasQueryMediaSignal = urlPathSignals.any { lower.contains(it) }
        if (matchedMime == null && !hasQueryMediaSignal) return null

        val resolvedMime = matchedMime
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when {
                lower.contains("audio") -> "audio/mp4"
                else -> "video/mp4"
            }

        val cleanTitle = when {
            lastSeg.isNotBlank() && lastSeg.contains('.') -> lastSeg
            pageTitle.isNotBlank() -> {
                val safe = pageTitle.take(40).replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
                val fallbackExt = if (resolvedMime.startsWith("audio/")) "mp3" else "mp4"
                "$safe.$fallbackExt"
            }
            else -> "media_${System.currentTimeMillis()}.mp4"
        }

        return SniffedMedia(
            url = url,
            title = cleanTitle,
            mimeType = resolvedMime,
            sourcePageUrl = sourcePageUrl,
            headers = headers
        )
    }

    /**
     * Injected into loaded WebView pages to surface <video>, <audio>, and <source> elements
     * back to Velocity's Android JavascriptInterface.
     */
    val domSnifferScript: String = """
        (function() {
            if (window.__velocitySnifferInstalled) return;
            window.__velocitySnifferInstalled = true;
            function scanDom() {
                try {
                    var els = document.querySelectorAll('video, audio, source');
                    els.forEach(function(el) {
                        var src = el.currentSrc || el.src || el.getAttribute('src');
                        if (src && (src.startsWith('http://') || src.startsWith('https://'))) {
                            if (window.VelocityBridge && window.VelocityBridge.onMediaFound) {
                                window.VelocityBridge.onMediaFound(src, document.title || '');
                            }
                        }
                    });
                } catch(e) {}
            }
            scanDom();
            setInterval(scanDom, 2500);
        })();
    """.trimIndent()
}
