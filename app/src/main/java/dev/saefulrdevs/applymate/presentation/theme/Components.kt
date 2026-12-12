package dev.saefulrdevs.applymate.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk
import dev.saefulrdevs.applymate.domain.entities.JobPlatform

@Composable
fun GroupedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ApplyMateTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(0.5.dp, colors.hairline.copy(alpha = 0.55f))
    ) {
        Column(content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        modifier = modifier.padding(start = 4.dp, bottom = 6.dp, top = 4.dp),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = ApplyMateTheme.colors.textSecondary
    )
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = ApplyMateTheme.colors.hairline
    )
}

@Composable
fun CompanyMonogram(
    initials: String,
    stage: ApplicationStage,
    size: Dp = 40.dp
) {
    val tint = ApplyMateTheme.colors.stageColor(stage)
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(tint.copy(alpha = 0.11f))
            .border(0.75.dp, tint.copy(alpha = 0.18f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials.ifEmpty { "?" },
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
    }
}

@Composable
fun StageBadge(stage: ApplicationStage) {
    val tint = ApplyMateTheme.colors.stageColor(stage)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.11f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Text(
            text = stage.shortTitle,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
fun RiskBadge(risk: GhostingRisk, days: Int) {
    if (risk != GhostingRisk.FOLLOW_UP_DUE && risk != GhostingRisk.LIKELY_GHOSTED) return
    val tint = ApplyMateTheme.colors.riskColor(risk)
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (risk == GhostingRisk.LIKELY_GHOSTED) Icons.Rounded.Error else Icons.Rounded.AccessTimeFilled,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = "${days}d",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                color = tint
            )
        )
    }
}

@Composable
fun PlatformTag(platform: JobPlatform) {
    val colors = ApplyMateTheme.colors
    Text(
        text = platform.title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = colors.textSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(colors.chipNeutral)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
