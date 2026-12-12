package dev.saefulrdevs.applymate.domain.usecases

import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import java.net.URI

data class ParsedJobLink(
    val normalizedURL: String,
    val platform: JobPlatform,
    val suggestedCompany: String? = null,
    val suggestedRole: String? = null
)

object JobURLParser {
    private val trackingKeys = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content",
        "refid", "trackingid", "trk", "fbclid", "gclid", "lipi", "ebp"
    )

    private val acronyms = setOf("qa", "ui", "ux", "api", "sre", "ml", "ai", "hr", "it", "sdk")

    fun parse(rawInput: String): ParsedJobLink? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (!host.contains(".")) return null

        val filteredQuery = uri.rawQuery
            ?.split("&")
            ?.filter { param ->
                val key = param.substringBefore("=").lowercase()
                key.isNotEmpty() && key !in trackingKeys
            }
            ?.joinToString("&")
            ?.takeIf { it.isNotEmpty() }

        val cleanUri = runCatching {
            URI(uri.scheme, uri.userInfo, uri.host, uri.port, uri.path, filteredQuery, null).toString()
        }.getOrDefault(candidate)

        val path = uri.path.orEmpty()
        val segments = path.split("/").filter { it.isNotEmpty() }
        val platform = detectPlatform(host, path.lowercase())
        val (company, role) = extractHints(platform, host, segments)

        return ParsedJobLink(
            normalizedURL = cleanUri,
            platform = platform,
            suggestedCompany = company,
            suggestedRole = role
        )
    }

    fun isLikelyJobURL(rawInput: String): Boolean {
        val parsed = parse(rawInput) ?: return false
        return when (parsed.platform) {
            JobPlatform.LINKEDIN, JobPlatform.GLINTS, JobPlatform.JOBSTREET,
            JobPlatform.KALIBRR, JobPlatform.DEALLS, JobPlatform.INDEED,
            JobPlatform.WELLFOUND, JobPlatform.GREENHOUSE, JobPlatform.LEVER,
            JobPlatform.WORKDAY -> true
            JobPlatform.COMPANY_SITE -> {
                val lower = parsed.normalizedURL.lowercase()
                lower.contains("/job") || lower.contains("/career") ||
                    lower.contains("/loker") || lower.contains("careers.")
            }
            JobPlatform.REFERRAL, JobPlatform.OTHER -> false
        }
    }

    private fun detectPlatform(host: String, path: String): JobPlatform = when {
        host.contains("linkedin.com") -> JobPlatform.LINKEDIN
        host.contains("glints.com") -> JobPlatform.GLINTS
        host.contains("jobstreet.") -> JobPlatform.JOBSTREET
        host.contains("kalibrr.com") -> JobPlatform.KALIBRR
        host.contains("dealls.com") -> JobPlatform.DEALLS
        host.contains("indeed.") -> JobPlatform.INDEED
        host.contains("wellfound.com") || host.contains("angel.co") -> JobPlatform.WELLFOUND
        host.contains("greenhouse.io") -> JobPlatform.GREENHOUSE
        host.contains("lever.co") -> JobPlatform.LEVER
        host.contains("myworkdayjobs.com") || host.contains("workday.com") -> JobPlatform.WORKDAY
        host.startsWith("careers.") || host.startsWith("jobs.") ||
            path.contains("career") || path.contains("jobs") -> JobPlatform.COMPANY_SITE
        else -> JobPlatform.OTHER
    }

    private fun extractHints(
        platform: JobPlatform,
        host: String,
        segments: List<String>
    ): Pair<String?, String?> = when (platform) {
        JobPlatform.DEALLS -> {
            val last = segments.lastOrNull().orEmpty()
            if (last.contains("~")) {
                val parts = last.split("~", limit = 2)
                humanizeSlug(parts.getOrNull(1).orEmpty()) to humanizeSlug(parts[0])
            } else {
                null to null
            }
        }
        JobPlatform.KALIBRR -> {
            val cIdx = segments.indexOf("c")
            val company = if (cIdx >= 0 && cIdx + 1 < segments.size) humanizeSlug(segments[cIdx + 1]) else null
            val last = segments.lastOrNull()
            val role = if (last != null && !last.all { it.isDigit() }) humanizeSlug(last) else null
            company to role
        }
        JobPlatform.GLINTS -> {
            val jobsIdx = segments.indexOf("jobs")
            val slug = if (jobsIdx >= 0 && jobsIdx + 1 < segments.size) segments[jobsIdx + 1] else null
            val role = if (slug != null && !slug.all { it.isDigit() }) humanizeSlug(slug) else null
            null to role
        }
        JobPlatform.GREENHOUSE -> {
            val first = segments.firstOrNull()
            (if (first != null && first != "embed") humanizeSlug(first) else null) to null
        }
        JobPlatform.LEVER -> {
            val first = segments.firstOrNull()
            (first?.let { humanizeSlug(it) }) to null
        }
        JobPlatform.WORKDAY -> {
            val sub = host.substringBefore(".")
            (sub.takeIf { it.isNotEmpty() }?.let { humanizeSlug(it) }) to null
        }
        JobPlatform.LINKEDIN -> {
            val viewIdx = segments.indexOf("view")
            val slug = if (viewIdx >= 0 && viewIdx + 1 < segments.size) segments[viewIdx + 1] else ""
            val atIdx = slug.indexOf("-at-")
            if (atIdx >= 0) {
                val rolePart = slug.substring(0, atIdx)
                val tokens = slug.substring(atIdx + 4).split("-")
                val companyPart = if (tokens.lastOrNull()?.all { it.isDigit() } == true) {
                    tokens.dropLast(1).joinToString("-")
                } else {
                    tokens.joinToString("-")
                }
                humanizeSlug(companyPart) to humanizeSlug(rolePart)
            } else {
                null to null
            }
        }
        JobPlatform.COMPANY_SITE -> {
            val noise = setOf("www", "careers", "jobs", "career", "com", "id", "co", "io", "org", "net")
            val core = host.split(".").firstOrNull { it !in noise }
            (core?.let { humanizeSlug(it) }) to null
        }
        else -> null to null
    }

    fun humanizeSlug(slug: String): String? {
        val cleaned = slug.replace("-", " ").replace("_", " ").trim()
        if (cleaned.isEmpty()) return null
        return cleaned.split(Regex("\\s+")).joinToString(" ") { word ->
            val lower = word.lowercase()
            when {
                lower == "ios" -> "iOS"
                lower in acronyms -> lower.uppercase()
                else -> lower.replaceFirstChar { it.uppercase() }
            }
        }
    }
}
