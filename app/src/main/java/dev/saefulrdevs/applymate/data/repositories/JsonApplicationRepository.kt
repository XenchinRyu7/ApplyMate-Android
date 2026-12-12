package dev.saefulrdevs.applymate.data.repositories

import dev.saefulrdevs.applymate.domain.entities.ApplicationEvent
import dev.saefulrdevs.applymate.domain.entities.ApplicationEventKind
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMateSnapshot
import dev.saefulrdevs.applymate.domain.entities.EmploymentType
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.domain.entities.WorkMode
import dev.saefulrdevs.applymate.domain.repositories.ApplicationRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class JsonApplicationRepository(
    private val file: File
) : ApplicationRepository {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override fun load(): ApplyMateSnapshot? {
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<ApplyMateSnapshot>(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    override fun save(snapshot: ApplyMateSnapshot): Boolean = runCatching {
        file.parentFile?.mkdirs()
        val tempFile = File(file.parentFile, "${file.name}.tmp")
        tempFile.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
        if (!tempFile.renameTo(file)) {
            file.writeText(tempFile.readText(Charsets.UTF_8), Charsets.UTF_8)
            tempFile.delete()
        }
        true
    }.getOrDefault(false)

    companion object {
        fun makeSeedApplications(
            referenceEpochMillis: Long = System.currentTimeMillis(),
            zoneId: ZoneId = ZoneId.systemDefault()
        ): List<JobApplication> {
            val baseInstant = Instant.ofEpochMilli(referenceEpochMillis)
            fun daysAgo(days: Long): Long = baseInstant.minus(days, ChronoUnit.DAYS).toEpochMilli()
            fun daysAhead(days: Long, hour: Int): Long =
                baseInstant.atZone(zoneId).plusDays(days)
                    .withHour(hour).withMinute(0).withSecond(0).withNano(0)
                    .toInstant().toEpochMilli()

            return listOf(
                JobApplication(
                    company = "GoTo Financial",
                    role = "Android Engineer Intern",
                    platform = JobPlatform.LINKEDIN,
                    jobURL = "https://www.linkedin.com/jobs/view/3984210012",
                    stage = ApplicationStage.INTERVIEW,
                    employmentType = EmploymentType.INTERNSHIP,
                    workMode = WorkMode.HYBRID,
                    location = "Jakarta Selatan",
                    compensation = "Rp 6.500.000/bln",
                    hrName = "Nadia Putri",
                    hrEmail = "nadia.putri@gotocompany.com",
                    hrPhone = "+6281290001122",
                    nextStepTitle = "Technical Interview — Jetpack Compose & Coroutines",
                    nextStepEpochMillis = daysAhead(2, 14),
                    notes = "Fokus diskusi: Kotlin Coroutines, StateFlow, Clean Architecture, dan performa Compose.",
                    createdAtEpochMillis = daysAgo(9),
                    appliedAtEpochMillis = daysAgo(9),
                    lastUpdatedAtEpochMillis = daysAgo(1),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(1), kind = ApplicationEventKind.INTERVIEW_SCHEDULED, title = "Technical Interview scheduled", detail = "Google Meet dengan Senior Mobile Lead"),
                        ApplicationEvent(dateEpochMillis = daysAgo(5), kind = ApplicationEventKind.STAGE_CHANGED, title = "Moved to Assessment", detail = "Take-home Compose assignment selesai"),
                        ApplicationEvent(dateEpochMillis = daysAgo(9), kind = ApplicationEventKind.CREATED, title = "Applied via LinkedIn", detail = "CV v3 — Mobile & Systems")
                    )
                ),
                JobApplication(
                    company = "Traveloka",
                    role = "Mobile Software Engineer (Kotlin)",
                    platform = JobPlatform.GLINTS,
                    jobURL = "https://glints.com/id/opportunities/jobs/mobile-software-engineer-kotlin/48210",
                    stage = ApplicationStage.APPLIED,
                    employmentType = EmploymentType.FULL_TIME,
                    workMode = WorkMode.HYBRID,
                    location = "BSD City, Tangerang",
                    compensation = "Rp 14.000.000/bln",
                    hrName = "Raka Pratama",
                    hrEmail = "raka.pratama@traveloka.com",
                    hrPhone = "+6281388004455",
                    notes = "Applied langsung lewat Glints dengan link portofolio GitHub.",
                    createdAtEpochMillis = daysAgo(9),
                    appliedAtEpochMillis = daysAgo(9),
                    lastUpdatedAtEpochMillis = daysAgo(9),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(9), kind = ApplicationEventKind.CREATED, title = "Applied via Glints", detail = "Menunggu screening HR")
                    )
                ),
                JobApplication(
                    company = "Bibit.id",
                    role = "Software Engineer Intern — Mobile",
                    platform = JobPlatform.DEALLS,
                    jobURL = "https://dealls.com/loker/software-engineer-intern-mobile~bibit",
                    stage = ApplicationStage.ASSESSMENT,
                    employmentType = EmploymentType.INTERNSHIP,
                    workMode = WorkMode.REMOTE,
                    location = "Remote Indonesia",
                    compensation = "Rp 5.500.000/bln",
                    hrName = "Dina Larasati",
                    hrEmail = "talent@bibit.id",
                    nextStepTitle = "Online Coding Test (HackerRank)",
                    nextStepEpochMillis = daysAhead(1, 19),
                    notes = "Durasi 90 menit: 2 algoritma + 1 debug Kotlin.",
                    createdAtEpochMillis = daysAgo(6),
                    appliedAtEpochMillis = daysAgo(6),
                    lastUpdatedAtEpochMillis = daysAgo(2),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(2), kind = ApplicationEventKind.STAGE_CHANGED, title = "Moved to Assessment", detail = "Link HackerRank dikirim ke email"),
                        ApplicationEvent(dateEpochMillis = daysAgo(6), kind = ApplicationEventKind.CREATED, title = "Applied via Dealls", detail = "Fast-track application")
                    )
                ),
                JobApplication(
                    company = "Mekari",
                    role = "Junior Android Developer",
                    platform = JobPlatform.JOBSTREET,
                    jobURL = "https://id.jobstreet.com/id/job/78441230",
                    stage = ApplicationStage.APPLIED,
                    employmentType = EmploymentType.FULL_TIME,
                    workMode = WorkMode.HYBRID,
                    location = "Jakarta Pusat",
                    compensation = "Rp 11.000.000/bln",
                    hrName = "Hana Wijaya",
                    hrEmail = "recruitment@mekari.com",
                    notes = "Belum ada kabar sejak submit CV. Perlu follow-up singkat atau tandai ghosted.",
                    createdAtEpochMillis = daysAgo(16),
                    appliedAtEpochMillis = daysAgo(16),
                    lastUpdatedAtEpochMillis = daysAgo(16),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(16), kind = ApplicationEventKind.CREATED, title = "Applied via JobStreet", detail = "Status di portal masih 'Viewed'")
                    )
                ),
                JobApplication(
                    company = "Flip",
                    role = "Product Engineering Intern",
                    platform = JobPlatform.KALIBRR,
                    jobURL = "https://www.kalibrr.com/c/flip/jobs/241920/product-engineering-intern",
                    stage = ApplicationStage.OFFER,
                    employmentType = EmploymentType.INTERNSHIP,
                    workMode = WorkMode.REMOTE,
                    location = "Depok / Remote",
                    compensation = "Rp 6.000.000/bln",
                    hrName = "Bima Santoso",
                    hrEmail = "people@flip.id",
                    notes = "Offering letter diterima — deadline konfirmasi akhir minggu ini.",
                    createdAtEpochMillis = daysAgo(21),
                    appliedAtEpochMillis = daysAgo(21),
                    lastUpdatedAtEpochMillis = daysAgo(1),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(1), kind = ApplicationEventKind.STAGE_CHANGED, title = "Moved to Offer", detail = "Offering letter dikirim via email"),
                        ApplicationEvent(dateEpochMillis = daysAgo(8), kind = ApplicationEventKind.STAGE_CHANGED, title = "Moved to Interview", detail = "User & culture fit interview"),
                        ApplicationEvent(dateEpochMillis = daysAgo(21), kind = ApplicationEventKind.CREATED, title = "Applied via Kalibrr", detail = "Initial application")
                    )
                ),
                JobApplication(
                    company = "Xendit",
                    role = "Software Engineer Intern",
                    platform = JobPlatform.GREENHOUSE,
                    jobURL = "https://boards.greenhouse.io/xendit/jobs/5901283",
                    stage = ApplicationStage.SAVED,
                    employmentType = EmploymentType.INTERNSHIP,
                    workMode = WorkMode.REMOTE,
                    location = "Jakarta / Remote",
                    notes = "Perlu rapikan case study sebelum submit.",
                    createdAtEpochMillis = daysAgo(2),
                    appliedAtEpochMillis = null,
                    lastUpdatedAtEpochMillis = daysAgo(2),
                    events = listOf(
                        ApplicationEvent(dateEpochMillis = daysAgo(2), kind = ApplicationEventKind.CREATED, title = "Saved role", detail = "Disimpan dari Greenhouse")
                    )
                )
            )
        }
    }
}
