package dev.saefulrdevs.applymate.presentation.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.JobPlatform
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.GroupedCard
import dev.saefulrdevs.applymate.presentation.theme.HairlineDivider
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader
import dev.saefulrdevs.applymate.presentation.viewmodel.ApplicationUiState
import kotlin.math.roundToInt

private data class PortalStat(
    val platform: JobPlatform,
    val total: Int,
    val replied: Int
)

@Composable
fun InsightsScreen(
    state: ApplicationUiState,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val colors = ApplyMateTheme.colors
    val metrics = state.metrics
    val activeApps = state.activeApplications

    val funnelStages = ApplicationStage.pipelineStages + ApplicationStage.terminalStages.filter { terminal ->
        activeApps.any { it.stage == terminal }
    }
    val stageCounts = funnelStages.map { stage -> stage to activeApps.count { it.stage == stage } }
    val maxStageCount = (stageCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    val portalStats = activeApps
        .groupBy { it.platform }
        .map { (platform, list) ->
            val replied = list.count {
                it.stage == ApplicationStage.ASSESSMENT ||
                    it.stage == ApplicationStage.INTERVIEW ||
                    it.stage == ApplicationStage.OFFER ||
                    it.stage == ApplicationStage.REJECTED
            }
            PortalStat(platform = platform, total = list.size, replied = replied)
        }
        .sortedWith(compareByDescending<PortalStat> { it.total }.thenByDescending { it.replied })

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
        // Large Header + Settings Gear Button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Insights",
                    fontSize = 31.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = colors.textPrimary
                )
                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.7f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 3-Column Overview KPI Strip
        item {
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InsightsMetricCell(
                        value = "${metrics.totalCount}",
                        label = "Tracked",
                        tint = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(32.dp), thickness = 0.5.dp, color = colors.hairline)
                    InsightsMetricCell(
                        value = "${(metrics.responseRate * 100).roundToInt()}%",
                        label = "Response Rate",
                        tint = colors.success,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(modifier = Modifier.height(32.dp), thickness = 0.5.dp, color = colors.hairline)
                    InsightsMetricCell(
                        value = "${metrics.offerCount}",
                        label = "Offers",
                        tint = colors.accent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pipeline Funnel Horizontal Bar Chart
        item {
            Column {
                SectionHeader("Pipeline Funnel")
                GroupedCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        stageCounts.forEach { (stage, count) ->
                            val targetFraction = if (count == 0) 0f else (count.toFloat() / maxStageCount.toFloat()).coerceIn(0.08f, 1f)
                            val animatedFraction by animateFloatAsState(
                                targetValue = targetFraction,
                                animationSpec = tween(durationMillis = 380),
                                label = "funnelBar_${stage.name}"
                            )
                            val barColor = colors.stageColor(stage)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stage.shortTitle,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.width(74.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.chipNeutral)
                                ) {
                                    if (animatedFraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedFraction)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(barColor)
                                        )
                                    }
                                }
                                Text(
                                    text = "$count",
                                    style = TextStyle(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                        color = if (count > 0) colors.textPrimary else colors.textTertiary,
                                        textAlign = TextAlign.End
                                    ),
                                    modifier = Modifier.width(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Portal Breakdown Card
        item {
            Column {
                SectionHeader("Portals")
                GroupedCard {
                    if (portalStats.isEmpty()) {
                        Text(
                            text = "Add applications to see which job portals give the highest response rate.",
                            fontSize = 13.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        portalStats.forEachIndexed { idx, stat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.chipNeutral),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stat.platform.shortCode,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textSecondary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stat.platform.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "${stat.replied}/${stat.total} replied",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            color = colors.textSecondary,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                                val ratePct = ((stat.replied.toDouble() / stat.total.toDouble()) * 100).roundToInt()
                                Text(
                                    text = "$ratePct%",
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                        color = if (stat.replied > 0) colors.success else colors.textTertiary
                                    )
                                )
                            }
                            if (idx < portalStats.lastIndex) {
                                HairlineDivider(startIndent = 60.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsMetricCell(
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = value,
            style = TextStyle(
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = tint
            )
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = ApplyMateTheme.colors.textSecondary
        )
    }
}
