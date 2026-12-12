package dev.saefulrdevs.applymate.presentation.ui

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dev.saefulrdevs.applymate.data.connectors.DataPortability
import dev.saefulrdevs.applymate.domain.entities.ApplicationEvent
import dev.saefulrdevs.applymate.domain.entities.ApplicationEventKind
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.CompanyMonogram
import dev.saefulrdevs.applymate.presentation.theme.GroupedCard
import dev.saefulrdevs.applymate.presentation.theme.HairlineDivider
import dev.saefulrdevs.applymate.presentation.theme.PlatformTag
import dev.saefulrdevs.applymate.presentation.theme.RiskBadge
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader
import dev.saefulrdevs.applymate.presentation.theme.StageBadge
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val detailDateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy 'at' HH.mm", Locale.ENGLISH)
private val eventDateFormatter = DateTimeFormatter.ofPattern("d MMM, HH.mm", Locale.ENGLISH)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationDetailScreen(
    application: JobApplication,
    preferences: ApplyMatePreferences,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSelectStage: (ApplicationStage) -> Unit,
    onAdvanceStage: () -> Unit,
    onRecordFollowUp: (channel: String) -> Unit,
    onAddNote: (String) -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = ApplyMateTheme.colors
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var quickNote by remember { mutableStateOf("") }

    val risk = application.ghostingRisk(
        followUpThresholdDays = preferences.followUpThresholdDays,
        ghostedThresholdDays = preferences.ghostedThresholdDays
    )
    val daysSince = application.daysSinceLastUpdate()

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = application.company,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onEdit) {
                        Text("Edit", fontWeight = FontWeight.SemiBold, color = colors.accent)
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            application.stage.nextStage?.let { next ->
                                DropdownMenuItem(
                                    text = { Text("Advance to ${next.title}") },
                                    onClick = {
                                        showMenu = false
                                        onAdvanceStage()
                                    }
                                )
                            }
                            ApplicationStage.terminalStages.forEach { terminal ->
                                DropdownMenuItem(
                                    text = { Text("Mark as ${terminal.title}") },
                                    onClick = {
                                        showMenu = false
                                        onSelectStage(terminal)
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (application.isArchived) "Unarchive" else "Archive") },
                                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onToggleArchive()
                                    onBack()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = colors.danger) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.canvas,
                    titleContentColor = colors.textPrimary,
                    navigationIconContentColor = colors.textPrimary,
                    actionIconContentColor = colors.textPrimary
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity Card
            item {
                GroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CompanyMonogram(
                                initials = application.companyInitials,
                                stage = application.stage,
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = application.role,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = application.company,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textSecondary
                                    )
                                    PlatformTag(platform = application.platform)
                                }
                            }
                        }

                        val metaParts = buildList {
                            add(application.employmentType.title)
                            add(application.workMode.title)
                            if (application.location.isNotBlank()) add(application.location)
                            if (application.compensation.isNotBlank()) add(application.compensation)
                        }
                        Text(
                            text = metaParts.joinToString(" • "),
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )

                        application.normalizedWebUrl?.let { webUrl ->
                            HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                                        if (runCatching { context.startActivity(intent) }.isFailure) {
                                            Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Open on ${application.platform.title}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.accent
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Stage Pipeline Stepper Card
            item {
                Column {
                    SectionHeader("Pipeline Stage")
                    GroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StageBadge(stage = application.stage)
                                    RiskBadge(risk = risk, days = daysSince)
                                }
                                Text(
                                    text = if (daysSince == 0) "Updated today" else "${daysSince}d since update",
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = colors.textSecondary,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }

                            StagePipelineStepper(
                                currentStage = application.stage,
                                onSelectStage = onSelectStage
                            )
                        }
                    }
                }
            }

            // Upcoming Schedule Card
            application.nextStepEpochMillis?.let { nextMillis ->
                item {
                    Column {
                        SectionHeader("Upcoming Schedule")
                        GroupedCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.info.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Event,
                                            contentDescription = null,
                                            tint = colors.info,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = application.nextStepTitle.ifBlank { application.stage.title },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                        val formatted = Instant.ofEpochMilli(nextMillis)
                                            .atZone(ZoneId.systemDefault())
                                            .format(detailDateTimeFormatter)
                                        Text(
                                            text = formatted,
                                            style = TextStyle(
                                                fontSize = 13.sp,
                                                color = colors.textSecondary,
                                                fontFeatureSettings = "tnum"
                                            )
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val title = "${application.nextStepTitle.ifBlank { application.stage.title }} — ${application.company}"
                                            val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                                data = CalendarContract.Events.CONTENT_URI
                                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, nextMillis)
                                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, nextMillis + 60 * 60 * 1000L)
                                                putExtra(CalendarContract.Events.TITLE, title)
                                                putExtra(
                                                    CalendarContract.Events.DESCRIPTION,
                                                    "Role: ${application.role}\nPortal: ${application.platform.title}\n${application.jobURL}"
                                                )
                                                putExtra(
                                                    CalendarContract.Events.EVENT_LOCATION,
                                                    application.location.ifBlank { application.workMode.title }
                                                )
                                            }
                                            if (runCatching { context.startActivity(calIntent) }.isFailure) {
                                                Toast.makeText(context, "No calendar app found", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.75.dp, colors.hairline),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add to Calendar", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val file = DataPortability.writeTempICSFile(context.cacheDir, application)
                                            if (file != null) {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/calendar"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(share, "Share .ics invite"))
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.75.dp, colors.hairline),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(".ics", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recruiter & Follow-Up Card
            item {
                Column {
                    SectionHeader("Recruiter & Follow-Up")
                    GroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val hasContact = application.hrName.isNotBlank() ||
                                application.hrEmail.isNotBlank() ||
                                application.hrPhone.isNotBlank()
                            if (hasContact) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.chipNeutral),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (application.hrName.isNotBlank()) {
                                            Text(
                                                text = application.hrName,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                        }
                                        val contactDetails = listOf(application.hrEmail, application.hrPhone)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (contactDetails.isNotBlank()) {
                                            Text(
                                                text = contactDetails,
                                                fontSize = 13.sp,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "No recruiter contact saved yet. Tap Edit to add HR email or WhatsApp.",
                                    fontSize = 13.sp,
                                    color = colors.textSecondary
                                )
                            }

                            Button(
                                onClick = { showComposer = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (application.followUpCount > 0)
                                        "Compose Follow-Up (${application.followUpCount} sent)"
                                    else
                                        "Compose Follow-Up (WhatsApp / Mail)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Notes Card
            if (application.notes.isNotBlank()) {
                item {
                    Column {
                        SectionHeader("Notes")
                        GroupedCard {
                            Text(
                                text = application.notes,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }

            // Activity Timeline Card
            item {
                Column {
                    SectionHeader("Activity Timeline")
                    GroupedCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = quickNote,
                                    onValueChange = { quickNote = it },
                                    placeholder = { Text("Add quick note…", fontSize = 14.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    enabled = quickNote.isNotBlank(),
                                    onClick = {
                                        onAddNote(quickNote)
                                        quickNote = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Text("Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (application.events.isNotEmpty()) {
                                HairlineDivider()
                                application.events.forEachIndexed { idx, event ->
                                    TimelineRow(event = event)
                                    if (idx < application.events.lastIndex) {
                                        HairlineDivider(startIndent = 30.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        FollowUpComposerSheet(
            application = application,
            preferences = preferences,
            onDismiss = { showComposer = false },
            onRecordSent = onRecordFollowUp
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Application?") },
            text = { Text("Remove ${application.role} at ${application.company} permanently from your tracker?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                        onBack()
                    }
                ) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StagePipelineStepper(
    currentStage: ApplicationStage,
    onSelectStage: (ApplicationStage) -> Unit
) {
    val colors = ApplyMateTheme.colors
    val stages = ApplicationStage.pipelineStages
    val currentIndex = currentStage.pipelineIndex ?: -1

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        stages.forEachIndexed { idx, stage ->
            val reached = currentIndex >= idx
            val isCurrent = currentStage == stage
            val nodeColor = when {
                isCurrent -> colors.stageColor(stage)
                reached -> colors.accent
                else -> colors.chipNeutral
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectStage(stage) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                if (idx == 0) Color.Transparent
                                else if (currentIndex >= idx) colors.accent
                                else colors.hairline.copy(alpha = 0.6f)
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(nodeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reached && !isCurrent) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = "${idx + 1}",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                    color = if (isCurrent) Color.White else colors.textSecondary
                                )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                if (idx == stages.lastIndex) Color.Transparent
                                else if (currentIndex > idx) colors.accent
                                else colors.hairline.copy(alpha = 0.6f)
                            )
                    )
                }

                Text(
                    text = stage.shortTitle,
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isCurrent) colors.textPrimary else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TimelineRow(event: ApplicationEvent) {
    val colors = ApplyMateTheme.colors
    val dotColor = when (event.kind) {
        ApplicationEventKind.CREATED -> colors.accent
        ApplicationEventKind.STAGE_CHANGED -> colors.info
        ApplicationEventKind.FOLLOW_UP_SENT -> colors.success
        ApplicationEventKind.INTERVIEW_SCHEDULED -> colors.warning
        ApplicationEventKind.NOTE_ADDED -> colors.textSecondary
    }
    val formattedDate = Instant.ofEpochMilli(event.dateEpochMillis)
        .atZone(ZoneId.systemDefault())
        .format(eventDateFormatter)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = event.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                Text(
                    text = formattedDate,
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = colors.textTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            if (event.detail.isNotBlank()) {
                Text(
                    text = event.detail,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            }
        }
    }
}
