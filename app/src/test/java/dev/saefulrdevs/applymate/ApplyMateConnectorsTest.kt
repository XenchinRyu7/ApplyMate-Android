package dev.saefulrdevs.applymate

import dev.saefulrdevs.applymate.data.connectors.DataPortability
import dev.saefulrdevs.applymate.data.connectors.JobMetadataFetcher
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.FollowUpLanguage
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.domain.usecases.FollowUpComposer
import dev.saefulrdevs.applymate.domain.usecases.FollowUpTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplyMateConnectorsTest {
    @Test
    fun openGraphMetadataExtraction() {
        val linkedInHtml = """
            <html><head>
            <meta property="og:title" content="GoTo Financial hiring Android Engineer Intern in Jakarta | LinkedIn" />
            <meta property="og:site_name" content="LinkedIn" />
            </head></html>
        """.trimIndent()
        val li = JobMetadataFetcher.extractMetadata(linkedInHtml)
        assertEquals("GoTo Financial", li.suggestedCompany)
        assertEquals("Android Engineer Intern", li.suggestedRole)

        val glintsHtml = "<html><head><title>Mobile Engineer (Kotlin) - Traveloka | Glints</title></head></html>"
        val gl = JobMetadataFetcher.extractMetadata(glintsHtml)
        assertEquals("Mobile Engineer (Kotlin)", gl.suggestedRole)
        assertEquals("Traveloka", gl.suggestedCompany)

        val deallsHtml = """<meta property="og:title" content="Software Engineer &amp; Mobile di Bibit.id | Dealls" />"""
        val dl = JobMetadataFetcher.extractMetadata(deallsHtml)
        assertEquals("Software Engineer & Mobile", dl.suggestedRole)
        assertEquals("Bibit.id", dl.suggestedCompany)
    }

    @Test
    fun followUpComposerDraftsAndDeepLinks() {
        val app = JobApplication(
            company = "Traveloka",
            role = "Android Developer",
            platform = JobPlatform.GLINTS,
            hrName = "Raka",
            hrEmail = "raka@traveloka.com",
            hrPhone = "0812-3456-7890"
        )

        val idDraft = FollowUpComposer.compose(app, FollowUpTone.POLITE_CHECK_IN, FollowUpLanguage.INDONESIAN, "Saeful")
        assertTrue(idDraft.body.contains("Halo Kak Raka"))
        assertTrue(idDraft.body.contains("Traveloka"))
        assertTrue(idDraft.body.contains("Glints"))

        val enDraft = FollowUpComposer.compose(app, FollowUpTone.POST_INTERVIEW_THANK_YOU, FollowUpLanguage.ENGLISH, "Saeful")
        assertTrue(enDraft.body.contains("Hi Raka"))
        assertTrue(enDraft.subject.contains("Thank you"))

        assertEquals("6281234567890", FollowUpComposer.normalizePhoneForWhatsApp("0812-3456-7890"))
        assertTrue(FollowUpComposer.whatsAppUrl(app.hrPhone, "Halo").startsWith("https://wa.me/6281234567890?text="))
        assertTrue(FollowUpComposer.mailtoUrl(app.hrEmail, "Test", "Body").startsWith("mailto:raka@traveloka.com?"))
    }

    @Test
    fun calendarICSAndCsvRoundTrip() {
        val original = JobApplication(
            company = "GoTo, Inc.",
            role = "Android Engineer \"Core\"",
            platform = JobPlatform.LINKEDIN,
            jobURL = "https://linkedin.com/jobs/view/123",
            stage = ApplicationStage.INTERVIEW,
            location = "Jakarta Selatan",
            compensation = "Rp 6.500.000",
            hrName = "Nadia",
            hrEmail = "nadia@goto.com",
            hrPhone = "+6281200001111",
            nextStepTitle = "Technical Interview",
            nextStepEpochMillis = 1_798_000_000_000L,
            notes = "Review Compose, Coroutines"
        )

        val ics = DataPortability.makeICS(original)
        assertNotNull(ics)
        assertTrue(ics!!.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("SUMMARY:Technical Interview — GoTo\\, Inc."))
        assertTrue(ics.contains("BEGIN:VALARM"))

        val csv = DataPortability.exportCSV(listOf(original))
        val imported = DataPortability.importCSV(csv)
        assertEquals(1, imported.size)
        assertEquals("GoTo, Inc.", imported.first().company)
        assertEquals("Android Engineer \"Core\"", imported.first().role)
        assertEquals(JobPlatform.LINKEDIN, imported.first().platform)
        assertEquals(ApplicationStage.INTERVIEW, imported.first().stage)
        assertEquals("Review Compose, Coroutines", imported.first().notes)
    }
}
