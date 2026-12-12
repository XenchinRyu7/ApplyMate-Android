package dev.saefulrdevs.applymate.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk

@Immutable
data class ApplyMateColors(
    val canvas: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val hairline: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val chipNeutral: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val info: Color
) {
    fun stageColor(stage: ApplicationStage): Color = when (stage) {
        ApplicationStage.SAVED -> textSecondary
        ApplicationStage.APPLIED -> Color(0xFF59709E)
        ApplicationStage.ASSESSMENT -> Color(0xFF6E5CC7)
        ApplicationStage.INTERVIEW -> info
        ApplicationStage.OFFER -> success
        ApplicationStage.REJECTED -> danger
        ApplicationStage.GHOSTED -> warning
        ApplicationStage.WITHDRAWN -> textTertiary
    }

    fun riskColor(risk: GhostingRisk): Color = when (risk) {
        GhostingRisk.INACTIVE, GhostingRisk.HEALTHY -> textSecondary
        GhostingRisk.FOLLOW_UP_DUE -> warning
        GhostingRisk.LIKELY_GHOSTED -> danger
    }
}

private val LightApplyMateColors = ApplyMateColors(
    canvas = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    elevatedSurface = Color(0xFFECECF1),
    hairline = Color(0x2E3C3C43),
    accent = Color(0xFF3D54C7),
    textPrimary = Color(0xFF111114),
    textSecondary = Color(0xFF6E6E73),
    textTertiary = Color(0xFF8E8E93),
    chipNeutral = Color(0x14767680),
    success = Color(0xFF219E63),
    warning = Color(0xFFD9851F),
    danger = Color(0xFFD14045),
    info = Color(0xFF2E7AE0)
)

private val DarkApplyMateColors = ApplyMateColors(
    canvas = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    elevatedSurface = Color(0xFF2C2C2E),
    hairline = Color(0xFF38383A),
    accent = Color(0xFF7385F0),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFAEAEB2),
    textTertiary = Color(0xFF636366),
    chipNeutral = Color(0x28787880),
    success = Color(0xFF30BA78),
    warning = Color(0xFFF09D38),
    danger = Color(0xFFE8565B),
    info = Color(0xFF5299F5)
)

val LocalApplyMateColors = staticCompositionLocalOf { LightApplyMateColors }

object ApplyMateTheme {
    val colors: ApplyMateColors
        @Composable get() = LocalApplyMateColors.current
}

private val ApplyMateTypography = Typography(
    headlineLarge = TextStyle(fontSize = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun ApplyMateTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val customColors = if (darkTheme) DarkApplyMateColors else LightApplyMateColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = customColors.accent,
            onPrimary = Color.White,
            background = customColors.canvas,
            onBackground = customColors.textPrimary,
            surface = customColors.surface,
            onSurface = customColors.textPrimary,
            surfaceVariant = customColors.elevatedSurface,
            onSurfaceVariant = customColors.textSecondary,
            outline = customColors.hairline,
            error = customColors.danger
        )
    } else {
        lightColorScheme(
            primary = customColors.accent,
            onPrimary = Color.White,
            background = customColors.canvas,
            onBackground = customColors.textPrimary,
            surface = customColors.surface,
            onSurface = customColors.textPrimary,
            surfaceVariant = customColors.elevatedSurface,
            onSurfaceVariant = customColors.textSecondary,
            outline = customColors.hairline,
            error = customColors.danger
        )
    }

    CompositionLocalProvider(LocalApplyMateColors provides customColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = ApplyMateTypography,
            content = content
        )
    }
}
