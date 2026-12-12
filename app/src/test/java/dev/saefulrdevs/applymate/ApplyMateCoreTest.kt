package dev.saefulrdevs.applymate

import dev.saefulrdevs.applymate.data.repositories.JsonApplicationRepository
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.ApplyMateSnapshot
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.domain.usecases.AntiGhostingEvaluator
import dev.saefulrdevs.applymate.domain.usecases.JobURLParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit

class ApplyMateCoreTest {
    @Test
    fun urlParserDetectsPortalsAndSlugs() {
        val dealls = JobURLParser.parse("https://dealls.com/loker/software-engineer-intern-mobile~bibit?utm_source=ig")
        assertEquals(JobPlatform.DEALLS, dealls?.platform)
        assertEquals("Bibit", dealls?.suggestedCompany)
        assertEquals("Software Engineer Intern Mobile", dealls?.suggestedRole)
        assertFalse(dealls?.normalizedURL?.contains("utm_source") ?: true)

        val kalibrr = JobURLParser.parse("https://www.kalibrr.com/c/flip/jobs/241920/product-engineering-intern")
        assertEquals(JobPlatform.KALIBRR, kalibrr?.platform)
        assertEquals("Flip", kalibrr?.suggestedCompany)
        assertEquals("Product Engineering Intern", kalibrr?.suggestedRole)

        val glints = JobURLParser.parse("https://glints.com/id/opportunities/jobs/ios-developer-intern/99120")
        assertEquals(JobPlatform.GLINTS, glints?.platform)
        assertEquals("iOS Developer Intern", glints?.suggestedRole)

        val linkedin = JobURLParser.parse("https://www.linkedin.com/jobs/view/android-engineer-at-goto-financial-3984210012?trk=public")
        assertEquals(JobPlatform.LINKEDIN, linkedin?.platform)
        assertEquals("Goto Financial", linkedin?.suggestedCompany)
        assertEquals("Android Engineer", linkedin?.suggestedRole)
        assertFalse(linkedin?.normalizedURL?.contains("trk=") ?: true)

        val greenhouse = JobURLParser.parse("boards.greenhouse.io/xendit/jobs/5901283")
        assertEquals(JobPlatform.GREENHOUSE, greenhouse?.platform)
        assertEquals("Xendit", greenhouse?.suggestedCompany)

        assertTrue(JobURLParser.isLikelyJobURL("https://id.jobstreet.com/id/job/78441230"))
        assertFalse(JobURLParser.isLikelyJobURL("https://google.com"))
    }

    @Test
    fun antiGhostingThresholdsAndScheduledOverride() {
        val now = Instant.now()
        val nowMs = now.toEpochMilli()
        val threeDaysAgo = now.minus(3, ChronoUnit.DAYS).toEpochMilli()
        val eightDaysAgo = now.minus(8, ChronoUnit.DAYS).toEpochMilli()
        val fifteenDaysAgo = now.minus(15, ChronoUnit.DAYS).toEpochMilli()
        val tomorrow = now.plus(1, ChronoUnit.DAYS).toEpochMilli()

        val fresh = JobApplication(company = "A", role = "Android", stage = ApplicationStage.APPLIED, lastUpdatedAtEpochMillis = threeDaysAgo)
        assertEquals(GhostingRisk.HEALTHY, fresh.ghostingRisk(7, 14, nowMs))

        val due = JobApplication(company = "B", role = "Android", stage = ApplicationStage.APPLIED, lastUpdatedAtEpochMillis = eightDaysAgo)
        assertEquals(GhostingRisk.FOLLOW_UP_DUE, due.ghostingRisk(7, 14, nowMs))

        val ghosted = JobApplication(company = "C", role = "Android", stage = ApplicationStage.APPLIED, lastUpdatedAtEpochMillis = fifteenDaysAgo)
        assertEquals(GhostingRisk.LIKELY_GHOSTED, ghosted.ghostingRisk(7, 14, nowMs))

        val scheduled = JobApplication(company = "D", role = "Android", stage = ApplicationStage.INTERVIEW, nextStepEpochMillis = tomorrow, lastUpdatedAtEpochMillis = fifteenDaysAgo)
        assertEquals(GhostingRisk.HEALTHY, scheduled.ghostingRisk(7, 14, nowMs))

        val offer = JobApplication(company = "E", role = "Android", stage = ApplicationStage.OFFER, lastUpdatedAtEpochMillis = fifteenDaysAgo)
        assertEquals(GhostingRisk.INACTIVE, offer.ghostingRisk(7, 14, nowMs))

        val attention = AntiGhostingEvaluator.applicationsNeedingAttention(
            listOf(fresh, due, ghosted, scheduled, offer),
            ApplyMatePreferences(7, 14),
            nowMs
        )
        assertEquals(listOf("C", "B"), attention.map { it.company })
    }

    @Test
    fun jsonRepositoryRoundTrip() {
        val tempFile = File.createTempFile("applymate-repo-", ".json")
        tempFile.delete()
        try {
            val repo = JsonApplicationRepository(tempFile)
            val app = JobApplication(company = "GoTo", role = "Android Intern", platform = JobPlatform.LINKEDIN)
            val snapshot = ApplyMateSnapshot(
                preferences = ApplyMatePreferences(followUpThresholdDays = 5, ghostedThresholdDays = 12, candidateName = "Saeful"),
                applications = listOf(app)
            )
            assertTrue(repo.save(snapshot))
            val loaded = repo.load()
            assertNotNull(loaded)
            assertEquals(1, loaded?.applications?.size)
            assertEquals("GoTo", loaded?.applications?.first()?.company)
            assertEquals(5, loaded?.preferences?.followUpThresholdDays)
        } finally {
            tempFile.delete()
        }
    }
}
