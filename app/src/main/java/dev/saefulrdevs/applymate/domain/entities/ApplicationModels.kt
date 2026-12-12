package dev.saefulrdevs.applymate.domain.entities

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

@Serializable
enum class ApplicationStage(val title: String, val shortTitle: String) {
    SAVED("Saved", "Saved"),
    APPLIED("Applied", "Applied"),
    ASSESSMENT("Assessment", "Test"),
    INTERVIEW("Interview", "Interview"),
    OFFER("Offer", "Offer"),
    REJECTED("Rejected", "Rejected"),
    GHOSTED("Ghosted", "Ghosted"),
    WITHDRAWN("Withdrawn", "Withdrawn");

    val isActiveAwaitingReply: Boolean
        get() = this == APPLIED || this == ASSESSMENT || this == INTERVIEW

    val isClosed: Boolean
        get() = this == OFFER || this == REJECTED || this == GHOSTED || this == WITHDRAWN

    val nextStage: ApplicationStage?
        get() = when (this) {
            SAVED -> APPLIED
            APPLIED -> ASSESSMENT
            ASSESSMENT -> INTERVIEW
            INTERVIEW -> OFFER
            OFFER, REJECTED, GHOSTED, WITHDRAWN -> null
        }

    val pipelineIndex: Int?
        get() = pipelineStages.indexOf(this).takeIf { it >= 0 }

    companion object {
        val pipelineStages: List<ApplicationStage> = listOf(SAVED, APPLIED, ASSESSMENT, INTERVIEW, OFFER)
        val terminalStages: List<ApplicationStage> = listOf(REJECTED, GHOSTED, WITHDRAWN)

        fun fromLooseString(raw: String): ApplicationStage? {
            val cleaned = raw.trim().lowercase()
            return entries.firstOrNull {
                it.name.lowercase() == cleaned ||
                    it.title.lowercase() == cleaned ||
                    it.shortTitle.lowercase() == cleaned
            }
        }
    }
}

@Serializable
enum class JobPlatform(val title: String, val shortCode: String) {
    LINKEDIN("LinkedIn", "IN"),
    GLINTS("Glints", "GL"),
    JOBSTREET("JobStreet", "JS"),
    KALIBRR("Kalibrr", "KL"),
    DEALLS("Dealls", "DL"),
    INDEED("Indeed", "ID"),
    WELLFOUND("Wellfound", "WF"),
    GREENHOUSE("Greenhouse", "GH"),
    LEVER("Lever", "LV"),
    WORKDAY("Workday", "WD"),
    COMPANY_SITE("Company Career", "WEB"),
    REFERRAL("Referral", "REF"),
    OTHER("Other", "APP");

    companion object {
        fun fromLooseString(raw: String): JobPlatform? {
            val cleaned = raw.trim().lowercase().replace("_", "").replace(" ", "")
            return entries.firstOrNull {
                it.name.lowercase().replace("_", "") == cleaned ||
                    it.title.lowercase().replace(" ", "") == cleaned
            }
        }
    }
}

@Serializable
enum class EmploymentType(val title: String) {
    INTERNSHIP("Internship"),
    FULL_TIME("Full-Time"),
    PART_TIME("Part-Time"),
    CONTRACT("Contract"),
    FREELANCE("Freelance");

    companion object {
        fun fromLooseString(raw: String): EmploymentType? {
            val cleaned = raw.trim().lowercase().replace("_", "").replace("-", "").replace(" ", "")
            return entries.firstOrNull {
                it.name.lowercase().replace("_", "") == cleaned ||
                    it.title.lowercase().replace("-", "").replace(" ", "") == cleaned
            }
        }
    }
}

@Serializable
enum class WorkMode(val title: String) {
    ONSITE("On-site"),
    HYBRID("Hybrid"),
    REMOTE("Remote");

    companion object {
        fun fromLooseString(raw: String): WorkMode? {
            val cleaned = raw.trim().lowercase().replace("-", "").replace(" ", "")
            return entries.firstOrNull {
                it.name.lowercase() == cleaned ||
                    it.title.lowercase().replace("-", "") == cleaned
            }
        }
    }
}

enum class GhostingRisk(val label: String) {
    INACTIVE(""),
    HEALTHY("On Track"),
    FOLLOW_UP_DUE("Follow-Up Due"),
    LIKELY_GHOSTED("Likely Ghosted")
}

@Serializable
enum class FollowUpLanguage(val code: String, val title: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English")
}

@Serializable
enum class ApplicationEventKind {
    CREATED,
    STAGE_CHANGED,
    FOLLOW_UP_SENT,
    INTERVIEW_SCHEDULED,
    NOTE_ADDED
}

@Serializable
data class ApplicationEvent(
    val id: String = UUID.randomUUID().toString(),
    val dateEpochMillis: Long,
    val kind: ApplicationEventKind,
    val title: String,
    val detail: String = ""
)

@Serializable
data class JobApplication(
    val id: String = UUID.randomUUID().toString(),
    val company: String,
    val role: String,
    val platform: JobPlatform = JobPlatform.LINKEDIN,
    val jobURL: String = "",
    val stage: ApplicationStage = ApplicationStage.APPLIED,
    val employmentType: EmploymentType = EmploymentType.INTERNSHIP,
    val workMode: WorkMode = WorkMode.HYBRID,
    val location: String = "",
    val compensation: String = "",
    val hrName: String = "",
    val hrEmail: String = "",
    val hrPhone: String = "",
    val nextStepTitle: String = "",
    val nextStepEpochMillis: Long? = null,
    val notes: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val appliedAtEpochMillis: Long? = System.currentTimeMillis(),
    val lastUpdatedAtEpochMillis: Long = System.currentTimeMillis(),
    val followUpCount: Int = 0,
    val events: List<ApplicationEvent> = emptyList(),
    val isArchived: Boolean = false
) {
    fun daysSinceLastUpdate(
        referenceEpochMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val start = Instant.ofEpochMilli(lastUpdatedAtEpochMillis).atZone(zoneId).toLocalDate()
        val end = Instant.ofEpochMilli(referenceEpochMillis).atZone(zoneId).toLocalDate()
        return ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(0)
    }

    fun ghostingRisk(
        followUpThresholdDays: Int = 7,
        ghostedThresholdDays: Int = 14,
        referenceEpochMillis: Long = System.currentTimeMillis()
    ): GhostingRisk {
        if (isArchived || !stage.isActiveAwaitingReply) return GhostingRisk.INACTIVE
        if (nextStepEpochMillis != null && nextStepEpochMillis > referenceEpochMillis) {
            return GhostingRisk.HEALTHY
        }
        val days = daysSinceLastUpdate(referenceEpochMillis)
        val ghostCutoff = maxOf(ghostedThresholdDays, followUpThresholdDays + 1)
        return when {
            days >= ghostCutoff -> GhostingRisk.LIKELY_GHOSTED
            days >= maxOf(1, followUpThresholdDays) -> GhostingRisk.FOLLOW_UP_DUE
            else -> GhostingRisk.HEALTHY
        }
    }

    val companyInitials: String
        get() {
            val words = company.trim().split(Regex("[\\s\\-.]+")).filter { it.isNotEmpty() }
            return when {
                words.size >= 2 -> "${words[0].first()}${words[1].first()}".uppercase()
                words.size == 1 -> words[0].take(2).uppercase()
                else -> "?"
            }
        }

    val normalizedWebUrl: String?
        get() {
            val trimmed = jobURL.trim()
            if (trimmed.isEmpty()) return null
            return if (trimmed.contains("://")) trimmed else "https://$trimmed"
        }
}

@Serializable
enum class AppThemeMode(val title: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
data class ApplyMatePreferences(
    val followUpThresholdDays: Int = 7,
    val ghostedThresholdDays: Int = 14,
    val defaultFollowUpLanguage: FollowUpLanguage = FollowUpLanguage.INDONESIAN,
    val candidateName: String = "Saeful",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
)

@Serializable
data class ApplyMateSnapshot(
    val version: Int = 1,
    val preferences: ApplyMatePreferences = ApplyMatePreferences(),
    val applications: List<JobApplication> = emptyList()
)
