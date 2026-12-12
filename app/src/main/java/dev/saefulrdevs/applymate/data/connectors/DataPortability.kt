package dev.saefulrdevs.applymate.data.connectors

import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.EmploymentType
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.domain.entities.WorkMode
import dev.saefulrdevs.applymate.domain.usecases.JobURLParser
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object DataPortability {
    private val icsFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
        .withZone(ZoneOffset.UTC)

    fun makeICS(app: JobApplication, durationMinutes: Long = 60): String? {
        val startMillis = app.nextStepEpochMillis ?: return null
        val start = Instant.ofEpochMilli(startMillis)
        val end = start.plusSeconds(durationMinutes * 60)
        val summary = escapeICS("${app.nextStepTitle.ifBlank { app.stage.title }} — ${app.company}")
        val descParts = buildList {
            add("Role: ${app.role}")
            add("Portal: ${app.platform.title}")
            if (app.hrName.isNotBlank()) add("Contact: ${app.hrName}")
            if (app.jobURL.isNotBlank()) add("Link: ${app.jobURL}")
            if (app.notes.isNotBlank()) add("Notes: ${app.notes}")
        }
        val description = escapeICS(descParts.joinToString("\n"))
        val location = escapeICS(app.location.ifBlank { app.workMode.title })

        return listOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//ApplyMate//Android//EN",
            "BEGIN:VEVENT",
            "UID:${app.id}@applymate.local",
            "DTSTAMP:${icsFormatter.format(Instant.now())}",
            "DTSTART:${icsFormatter.format(start)}",
            "DTEND:${icsFormatter.format(end)}",
            "SUMMARY:$summary",
            "DESCRIPTION:$description",
            "LOCATION:$location",
            "BEGIN:VALARM",
            "TRIGGER:-PT30M",
            "ACTION:DISPLAY",
            "DESCRIPTION:Upcoming $summary",
            "END:VALARM",
            "END:VEVENT",
            "END:VCALENDAR"
        ).joinToString("\r\n")
    }

    fun writeTempICSFile(cacheDir: File, app: JobApplication): File? {
        val content = makeICS(app) ?: return null
        val safeCompany = app.company.filter { it.isLetterOrDigit() }.ifEmpty { "Interview" }
        val file = File(cacheDir, "ApplyMate-$safeCompany.ics")
        return runCatching {
            file.writeText(content, Charsets.UTF_8)
            file
        }.getOrNull()
    }

    private fun escapeICS(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    const val CSV_HEADER = "Company,Role,Platform,Stage,Type,WorkMode,Location,Compensation,URL,HRName,HREmail,HRPhone,Notes"

    fun exportCSV(applications: List<JobApplication>): String {
        val lines = mutableListOf(CSV_HEADER)
        for (app in applications) {
            val fields = listOf(
                app.company,
                app.role,
                app.platform.name.lowercase(),
                app.stage.name.lowercase(),
                app.employmentType.name.lowercase(),
                app.workMode.name.lowercase(),
                app.location,
                app.compensation,
                app.jobURL,
                app.hrName,
                app.hrEmail,
                app.hrPhone,
                app.notes
            )
            lines.add(fields.joinToString(",") { escapeCSV(it) })
        }
        return lines.joinToString("\n")
    }

    fun writeTempCSVFile(cacheDir: File, applications: List<JobApplication>): File? {
        val file = File(cacheDir, "ApplyMate-Applications.csv")
        return runCatching {
            file.writeText(exportCSV(applications), Charsets.UTF_8)
            file
        }.getOrNull()
    }

    fun importCSV(csv: String): List<JobApplication> {
        val rows = parseCSVRows(csv)
        if (rows.size < 2) return emptyList()
        return rows.drop(1).mapNotNull { row ->
            if (row.size < 2) return@mapNotNull null
            val company = row[0].trim()
            val role = row[1].trim()
            if (company.isEmpty() || role.isEmpty()) return@mapNotNull null
            fun field(index: Int): String = row.getOrNull(index)?.trim().orEmpty()

            val rawUrl = field(8)
            val platform = JobPlatform.fromLooseString(field(2))
                ?: JobURLParser.parse(rawUrl)?.platform
                ?: JobPlatform.OTHER
            val stage = ApplicationStage.fromLooseString(field(3)) ?: ApplicationStage.APPLIED
            val empType = EmploymentType.fromLooseString(field(4)) ?: EmploymentType.INTERNSHIP
            val workMode = WorkMode.fromLooseString(field(5)) ?: WorkMode.HYBRID

            JobApplication(
                company = company,
                role = role,
                platform = platform,
                jobURL = rawUrl,
                stage = stage,
                employmentType = empType,
                workMode = workMode,
                location = field(6),
                compensation = field(7),
                hrName = field(9),
                hrEmail = field(10),
                hrPhone = field(11),
                notes = field(12)
            )
        }
    }

    private fun escapeCSV(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun parseCSVRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        rows.add(currentRow.toList())
                        currentRow.clear()
                        field.clear()
                    }
                    '\r' -> Unit
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
