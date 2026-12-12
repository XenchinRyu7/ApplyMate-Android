package dev.saefulrdevs.applymate.data.connectors

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class JobPageMetadata(
    val suggestedRole: String? = null,
    val suggestedCompany: String? = null,
    val rawTitle: String? = null
)

object JobMetadataFetcher {
    suspend fun fetch(urlString: String): JobPageMetadata? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
                )
            }
            try {
                if (conn.responseCode !in 200..399) return@withContext null
                val bytes = conn.inputStream.use { input ->
                    val buffer = ByteArray(65_536)
                    var total = 0
                    while (total < buffer.size) {
                        val read = input.read(buffer, total, buffer.size - total)
                        if (read <= 0) break
                        total += read
                    }
                    buffer.copyOf(total)
                }
                val html = String(bytes, Charsets.UTF_8)
                extractMetadata(html)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun extractMetadata(html: String): JobPageMetadata {
        val ogTitle = extractMetaContent(html, "property", "og:title")
            ?: extractMetaContent(html, "name", "twitter:title")
            ?: extractTitleTag(html)
        val siteName = extractMetaContent(html, "property", "og:site_name")
        val raw = ogTitle?.trim()?.takeIf { it.isNotEmpty() } ?: return JobPageMetadata()
        val decoded = decodeHtmlEntities(raw)
        val (role, company) = parseRoleAndCompany(decoded, siteName)
        return JobPageMetadata(
            suggestedRole = role,
            suggestedCompany = company,
            rawTitle = decoded
        )
    }

    fun parseRoleAndCompany(title: String, siteName: String? = null): Pair<String?, String?> {
        val portalNoise = listOf(
            " | LinkedIn", " - LinkedIn", " | Glints", " - Glints",
            " | JobStreet", " - JobStreet", " | Kalibrr", " - Kalibrr",
            " | Dealls", " - Dealls", " | Indeed", " - Indeed", " | Wellfound"
        )
        var cleaned = title
        for (suffix in portalNoise) {
            val idx = cleaned.indexOf(suffix, ignoreCase = true)
            if (idx >= 0) cleaned = cleaned.substring(0, idx)
        }
        if (!siteName.isNullOrBlank()) {
            for (sep in listOf(" | ", " - ", " — ", " · ")) {
                val idx = cleaned.indexOf("$sep$siteName", ignoreCase = true)
                if (idx >= 0) cleaned = cleaned.substring(0, idx)
            }
        }
        cleaned = cleaned.trim()

        val hiringIdx = cleaned.indexOf(" hiring ", ignoreCase = true)
        if (hiringIdx >= 0) {
            val company = cleaned.substring(0, hiringIdx).trim()
            var role = cleaned.substring(hiringIdx + 8).trim()
            val inIdx = role.lastIndexOf(" in ", ignoreCase = true)
            if (inIdx >= 0) role = role.substring(0, inIdx).trim()
            return role.ifEmpty { null } to company.ifEmpty { null }
        }

        for (marker in listOf(" at ", " di ", " @ ")) {
            val idx = cleaned.indexOf(marker, ignoreCase = true)
            if (idx >= 0) {
                val role = cleaned.substring(0, idx).trim()
                val company = cleaned.substring(idx + marker.length).trim()
                return role.ifEmpty { null } to company.ifEmpty { null }
            }
        }

        for (sep in listOf(" — ", " - ", " | ")) {
            val parts = cleaned.split(sep).map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) return parts[0] to parts[1]
        }

        return cleaned.ifEmpty { null } to null
    }

    private fun extractMetaContent(html: String, attr: String, value: String): String? {
        val escaped = Regex.escape(value)
        val p1 = Regex("<meta[^>]*\\b$attr\\s*=\\s*[\"']$escaped[\"'][^>]*\\bcontent\\s*=\\s*[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
        val p2 = Regex("<meta[^>]*\\bcontent\\s*=\\s*[\"']([^\"']+)[\"'][^>]*\\b$attr\\s*=\\s*[\"']$escaped[\"']", RegexOption.IGNORE_CASE)
        return p1.find(html)?.groupValues?.getOrNull(1)
            ?: p2.find(html)?.groupValues?.getOrNull(1)
    }

    private fun extractTitleTag(html: String): String? =
        Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)

    private fun decodeHtmlEntities(text: String): String = text
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
}
