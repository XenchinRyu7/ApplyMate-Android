package dev.saefulrdevs.applymate.presentation.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.usecases.ParsedJobLink
import dev.saefulrdevs.applymate.domain.usecases.PipelineMetrics
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.CompanyMonogram
import dev.saefulrdevs.applymate.presentation.theme.GroupedCard
import dev.saefulrdevs.applymate.presentation.theme.HairlineDivider
import dev.saefulrdevs.applymate.presentation.theme.PlatformTag
import dev.saefulrdevs.applymate.presentation.theme.RiskBadge
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader
import dev.saefulrdevs.applymate.presentation.theme.StageBadge
import dev.saefulrdevs.applymate.presentation.viewmodel.ApplicationUiState
import dev.saefulrdevs.applymate.presentation.viewmodel.PipelineFilter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val scheduleFormatter = DateTimeFormatter.ofPattern("d MMM yyyy 'at' HH.mm", Locale.ENGLISH)

@Composable
fun ApplicationsScreen(
    state: ApplicationUiState,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (PipelineFilter) -> Unit,
    onOpenDetail: (String) -> Unit,
    onAddClick: (initialUrl: String) -> Unit,
    onDismissClipboard: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val colors = ApplyMateTheme.colors
    val filters = listOf(
        PipelineFilter.All,
        PipelineFilter.NeedsFollowUp,
        PipelineFilter.Stage(ApplicationStage.INTERVIEW),
        PipelineFilter.Stage(ApplicationStage.ASSESSMENT),
        PipelineFilter.Stage(ApplicationStage.APPLIED),
        PipelineFilter.Stage(ApplicationStage.OFFER),
        PipelineFilter.Stage(ApplicationStage.SAVED)
    )
    val filtered = state.filteredApplications
    val upcoming = state.upcomingItems.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Large Header + Circular Add Button (matching iOS)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Applications",
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = colors.textPrimary
                )
                Surface(
                    onClick = { onAddClick("") },
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.7f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Application",
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Calm rounded search field
        item {
            CalmSearchBar(
                query = state.searchQuery,
                placeholder = "Company, role, or portal",
                onQueryChange = onSearchChange
            )
        }

        // 4-Column Hairline KPI Strip
        item {
            SummaryMetricsStrip(metrics = state.metrics)
        }

        // Clipboard Smart Banner
        state.detectedClipboardLink?.let { clip ->
            item {
                ClipboardSmartBanner(
                    link = clip,
                    onAdd = { onAddClick(clip.normalizedURL) },
                    onDismiss = onDismissClipboard
                )
            }
        }

        // Up Next Card (only in default overview)
        if (upcoming != null && upcoming.nextStepEpochMillis != null && state.searchQuery.isBlank() && state.selectedFilter == PipelineFilter.All) {
            item {
                Column {
                    SectionHeader(title = "Up Next")
                    GroupedCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDetail(upcoming.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.info)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = upcoming.nextStepTitle.ifBlank { upcoming.stage.title },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val formatted = Instant.ofEpochMilli(upcoming.nextStepEpochMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(scheduleFormatter)
                                Text(
                                    text = "${upcoming.company} • $formatted",
                                    style = TextStyle(
                                        fontSize = 12.sp,
                                        color = colors.textSecondary,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Horizontal Capsule Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(filters, key = { it.id }) { filter ->
                    FilterPill(
                        title = filter.title,
                        count = state.count(filter),
                        selected = state.selectedFilter == filter,
                        onClick = { onSelectFilter(filter) }
                    )
                }
            }
        }

        // Applications Grouped List
        item {
            if (filtered.isEmpty()) {
                GroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.searchQuery.isBlank()) Icons.Rounded.Inbox else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (state.searchQuery.isBlank()) "No Applications" else "No Results",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (state.searchQuery.isBlank())
                                "Tap + to track a role from LinkedIn, Glints, Dealls, or JobStreet."
                            else
                                "Try another company, role, or portal name.",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                Column {
                    SectionHeader(title = "${filtered.size} ${if (filtered.size == 1) "Role" else "Roles"}")
                    GroupedCard {
                        filtered.forEachIndexed { idx, app ->
                            ApplicationRow(
                                application = app,
                                preferences = state.preferences,
                                onClick = { onOpenDetail(app.id) }
                            )
                            if (idx < filtered.lastIndex) {
                                HairlineDivider(startIndent = 68.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalmSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    val colors = ApplyMateTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.chipNeutral)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(text = placeholder, fontSize = 15.sp, color = colors.textTertiary)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear",
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun SummaryMetricsStrip(metrics: PipelineMetrics) {
    val colors = ApplyMateTheme.colors
    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricCell("${metrics.activeCount}", "Active", colors.textPrimary, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(30.dp), thickness = 0.5.dp, color = colors.hairline)
            MetricCell("${metrics.interviewCount}", "Interviews", colors.info, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(30.dp), thickness = 0.5.dp, color = colors.hairline)
            MetricCell(
                "${metrics.needsFollowUpCount}",
                "Follow-Up",
                if (metrics.needsFollowUpCount > 0) colors.warning else colors.textSecondary,
                Modifier.weight(1f)
            )
            VerticalDivider(modifier = Modifier.height(30.dp), thickness = 0.5.dp, color = colors.hairline)
            MetricCell("${(metrics.responseRate * 100).roundToInt()}%", "Response", colors.success, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCell(value: String, label: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = tint
            )
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = ApplyMateTheme.colors.textSecondary
        )
    }
}

@Composable
private fun ClipboardSmartBanner(
    link: ParsedJobLink,
    onAdd: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ApplyMateTheme.colors
    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Job link from ${link.platform.title}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = link.suggestedRole ?: link.suggestedCompany ?: link.normalizedURL,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onAdd,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) {
                Text("Add", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FilterPill(
    title: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = ApplyMateTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.accent else colors.surface,
        border = if (selected) null else BorderStroke(0.75.dp, colors.hairline.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) Color.White else colors.textPrimary
            )
            if (count > 0) {
                Text(
                    text = "$count",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = if (selected) Color.White.copy(alpha = 0.85f) else colors.textSecondary
                    )
                )
            }
        }
    }
}

@Composable
private fun ApplicationRow(
    application: JobApplication,
    preferences: ApplyMatePreferences,
    onClick: () -> Unit
) {
    val colors = ApplyMateTheme.colors
    val risk = application.ghostingRisk(
        followUpThresholdDays = preferences.followUpThresholdDays,
        ghostedThresholdDays = preferences.ghostedThresholdDays
    )
    val days = application.daysSinceLastUpdate()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompanyMonogram(initials = application.companyInitials, stage = application.stage, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = application.role,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = application.company,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                PlatformTag(platform = application.platform)
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            StageBadge(stage = application.stage)
            if (risk == GhostingRisk.FOLLOW_UP_DUE || risk == GhostingRisk.LIKELY_GHOSTED) {
                RiskBadge(risk = risk, days = days)
            } else {
                Text(
                    text = if (days == 0) "Today" else "${days}d",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = colors.textTertiary,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}
