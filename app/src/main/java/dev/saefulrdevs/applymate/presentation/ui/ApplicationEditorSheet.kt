package dev.saefulrdevs.applymate.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.data.connectors.JobMetadataFetcher
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.EmploymentType
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.domain.entities.WorkMode
import dev.saefulrdevs.applymate.domain.usecases.JobURLParser
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplicationEditorSheet(
    existing: JobApplication?,
    initialUrl: String = "",
    onDismiss: () -> Unit,
    onSave: (JobApplication) -> Unit
) {
    val colors = ApplyMateTheme.colors
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var jobUrl by remember { mutableStateOf(existing?.jobURL ?: initialUrl) }
    var platform by remember { mutableStateOf(existing?.platform ?: JobPlatform.LINKEDIN) }
    var company by remember { mutableStateOf(existing?.company ?: "") }
    var role by remember { mutableStateOf(existing?.role ?: "") }
    var stage by remember { mutableStateOf(existing?.stage ?: ApplicationStage.APPLIED) }
    var employmentType by remember { mutableStateOf(existing?.employmentType ?: EmploymentType.INTERNSHIP) }
    var workMode by remember { mutableStateOf(existing?.workMode ?: WorkMode.HYBRID) }
    var location by remember { mutableStateOf(existing?.location ?: "") }
    var compensation by remember { mutableStateOf(existing?.compensation ?: "") }
    var hasNextStep by remember { mutableStateOf(existing?.nextStepEpochMillis != null) }
    var nextStepTitle by remember { mutableStateOf(existing?.nextStepTitle ?: "") }
    var scheduleDaysAhead by remember { mutableIntStateOf(2) }
    var hrName by remember { mutableStateOf(existing?.hrName ?: "") }
    var hrEmail by remember { mutableStateOf(existing?.hrEmail ?: "") }
    var hrPhone by remember { mutableStateOf(existing?.hrPhone ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var urlHint by remember { mutableStateOf<String?>(null) }
    var isFetching by remember { mutableStateOf(false) }

    fun applyParsed(raw: String) {
        val parsed = JobURLParser.parse(raw)
        if (parsed == null) {
            urlHint = null
            return
        }
        platform = parsed.platform
        val tags = mutableListOf(parsed.platform.title)
        if (company.isBlank() && !parsed.suggestedCompany.isNullOrBlank()) {
            company = parsed.suggestedCompany
            tags.add(parsed.suggestedCompany)
        }
        if (role.isBlank() && !parsed.suggestedRole.isNullOrBlank()) {
            role = parsed.suggestedRole
            tags.add(parsed.suggestedRole)
        }
        urlHint = "Detected: ${tags.joinToString(" • ")}"
    }

    LaunchedEffect(initialUrl) {
        if (existing == null && initialUrl.isNotBlank()) {
            applyParsed(initialUrl)
        }
    }

    val canSave = company.isNotBlank() && role.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Top Sheet Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Text(
                    text = if (existing == null) "New Application" else "Edit Application",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                TextButton(
                    enabled = canSave,
                    onClick = {
                        val now = System.currentTimeMillis()
                        val normalized = JobURLParser.parse(jobUrl)?.normalizedURL ?: jobUrl.trim()
                        val computedNextDate = if (hasNextStep) {
                            existing?.nextStepEpochMillis
                                ?: Instant.now().plus(scheduleDaysAhead.toLong(), ChronoUnit.DAYS).toEpochMilli()
                        } else null
                        val result = (existing ?: JobApplication(company = company.trim(), role = role.trim())).copy(
                            company = company.trim(),
                            role = role.trim(),
                            platform = platform,
                            jobURL = normalized,
                            stage = stage,
                            employmentType = employmentType,
                            workMode = workMode,
                            location = location.trim(),
                            compensation = compensation.trim(),
                            hrName = hrName.trim(),
                            hrEmail = hrEmail.trim(),
                            hrPhone = hrPhone.trim(),
                            nextStepTitle = if (hasNextStep) nextStepTitle.trim() else "",
                            nextStepEpochMillis = computedNextDate,
                            notes = notes.trim(),
                            appliedAtEpochMillis = if (existing == null) (if (stage == ApplicationStage.SAVED) null else now) else existing.appliedAtEpochMillis
                        )
                        onSave(result)
                        onDismiss()
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader("Job Link & Portal")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = jobUrl,
                        onValueChange = {
                            jobUrl = it
                            applyParsed(it)
                        },
                        placeholder = { Text("Paste LinkedIn, Glints, Dealls, JobStreet…", fontSize = 14.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) {
                            jobUrl = pasted
                            applyParsed(pasted)
                        }
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste", tint = colors.accent)
                    }
                    if (JobURLParser.parse(jobUrl) != null) {
                        OutlinedButton(
                            enabled = !isFetching,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = {
                                val parsed = JobURLParser.parse(jobUrl) ?: return@OutlinedButton
                                scope.launch {
                                    isFetching = true
                                    val meta = JobMetadataFetcher.fetch(parsed.normalizedURL)
                                    isFetching = false
                                    if (meta != null) {
                                        if (!meta.suggestedRole.isNullOrBlank()) role = meta.suggestedRole
                                        if (!meta.suggestedCompany.isNullOrBlank()) company = meta.suggestedCompany
                                        urlHint = "Fetched from ${parsed.platform.title}"
                                    } else {
                                        urlHint = "Could not fetch page title — filled from URL"
                                    }
                                }
                            }
                        ) {
                            if (isFetching) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Fetch", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                urlHint?.let { hint ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Text(hint, fontSize = 12.sp, color = colors.accent)
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        JobPlatform.LINKEDIN, JobPlatform.GLINTS, JobPlatform.JOBSTREET,
                        JobPlatform.KALIBRR, JobPlatform.DEALLS, JobPlatform.GREENHOUSE, JobPlatform.COMPANY_SITE
                    ).forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.title, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.accent.copy(alpha = 0.16f))
                        )
                    }
                }

                SectionHeader("Role Details")
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text("Company") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Position") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ApplicationStage.pipelineStages.forEach { s ->
                        FilterChip(
                            selected = stage == s,
                            onClick = { stage = s },
                            label = { Text(s.shortTitle, fontSize = 12.sp) }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EmploymentType.entries.take(4).forEach { t ->
                        FilterChip(selected = employmentType == t, onClick = { employmentType = t }, label = { Text(t.title, fontSize = 12.sp) })
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkMode.entries.forEach { m ->
                        FilterChip(selected = workMode == m, onClick = { workMode = m }, label = { Text(m.title, fontSize = 12.sp) })
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (e.g. Jakarta / Remote)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = compensation,
                    onValueChange = { compensation = it },
                    label = { Text("Compensation (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                SectionHeader("Next Step / Schedule")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Schedule interview or test", fontSize = 14.sp, color = colors.textPrimary)
                    Switch(checked = hasNextStep, onCheckedChange = { hasNextStep = it })
                }
                if (hasNextStep) {
                    OutlinedTextField(
                        value = nextStepTitle,
                        onValueChange = { nextStepTitle = it },
                        label = { Text("Title (e.g. Technical Interview)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "Tomorrow", 2 to "In 2 days", 3 to "In 3 days", 7 to "In 1 week").forEach { (d, lbl) ->
                            FilterChip(
                                selected = scheduleDaysAhead == d,
                                onClick = { scheduleDaysAhead = d },
                                label = { Text(lbl, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                SectionHeader("Recruiter / HR Contact")
                OutlinedTextField(value = hrName, onValueChange = { hrName = it }, label = { Text("Name (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hrEmail, onValueChange = { hrEmail = it }, label = { Text("Email (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hrPhone, onValueChange = { hrPhone = it }, label = { Text("WhatsApp / Phone (e.g. +62812…)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())

                SectionHeader("Notes")
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Interview prep, CV version, notes…") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
