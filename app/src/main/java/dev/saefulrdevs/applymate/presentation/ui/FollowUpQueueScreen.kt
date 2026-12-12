package dev.saefulrdevs.applymate.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.CompanyMonogram
import dev.saefulrdevs.applymate.presentation.theme.GroupedCard
import dev.saefulrdevs.applymate.presentation.theme.HairlineDivider
import dev.saefulrdevs.applymate.presentation.theme.RiskBadge
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader
import dev.saefulrdevs.applymate.presentation.viewmodel.ApplicationUiState

@Composable
fun FollowUpQueueScreen(
    state: ApplicationUiState,
    onOpenDetail: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val colors = ApplyMateTheme.colors
    val attentionItems = state.attentionItems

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Follow-Up",
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (attentionItems.isEmpty()) {
            item {
                GroupedCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "All Caught Up",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "No applications have gone silent past your ${state.preferences.followUpThresholdDays}-day follow-up threshold.",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        } else {
            item {
                Column {
                    SectionHeader(title = "Anti-Ghosting Radar (${attentionItems.size})")
                    GroupedCard {
                        attentionItems.forEachIndexed { idx, app ->
                            val days = app.daysSinceLastUpdate()
                            val risk = app.ghostingRisk(
                                followUpThresholdDays = state.preferences.followUpThresholdDays,
                                ghostedThresholdDays = state.preferences.ghostedThresholdDays
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenDetail(app.id) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanyMonogram(initials = app.companyInitials, stage = app.stage, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = app.company,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = app.role,
                                        fontSize = 13.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (risk == GhostingRisk.LIKELY_GHOSTED)
                                            "Silent for $days days — consider follow-up or archive"
                                        else
                                            "No reply for $days days — good time to check in",
                                        fontSize = 12.sp,
                                        color = colors.riskColor(risk)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                RiskBadge(risk = risk, days = days)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (idx < attentionItems.lastIndex) {
                                HairlineDivider(startIndent = 68.dp)
                            }
                        }
                    }
                    Text(
                        text = "Applications awaiting a reply for ${state.preferences.followUpThresholdDays}+ days appear here automatically.",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(start = 6.dp, top = 8.dp)
                    )
                }
            }
        }
    }
}
