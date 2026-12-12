package dev.saefulrdevs.applymate.presentation.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import dev.saefulrdevs.applymate.BuildConfig
import dev.saefulrdevs.applymate.data.connectors.DataPortability
import dev.saefulrdevs.applymate.domain.entities.AppThemeMode
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.FollowUpLanguage
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.theme.GroupedCard
import dev.saefulrdevs.applymate.presentation.theme.HairlineDivider
import dev.saefulrdevs.applymate.presentation.theme.SectionHeader

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    preferences: ApplyMatePreferences,
    applications: List<JobApplication>,
    onUpdatePreferences: ((ApplyMatePreferences) -> ApplyMatePreferences) -> Unit,
    onImportApplications: (List<JobApplication>) -> Unit,
    onResetSampleData: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ApplyMateTheme.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var candidateName by remember(preferences.candidateName) { mutableStateOf(preferences.candidateName) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val parsed = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()?.let { DataPortability.importCSV(it) }.orEmpty()

        if (parsed.isNotEmpty()) {
            onImportApplications(parsed)
            Toast.makeText(context, "Imported ${parsed.size} applications", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "No valid rows found in CSV", Toast.LENGTH_SHORT).show()
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.width(56.dp))
                Text(
                    text = "Settings",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Appearance (System / Light / Dark)
                Column {
                    SectionHeader("Appearance")
                    GroupedCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = preferences.themeMode == mode
                                val icon = when (mode) {
                                    AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                    AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                    AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                }
                                Surface(
                                    onClick = { onUpdatePreferences { it.copy(themeMode = mode) } },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) colors.accent.copy(alpha = 0.14f) else colors.chipNeutral,
                                    border = if (selected) BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)) else null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.title,
                                            tint = if (selected) colors.accent else colors.textSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = mode.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) colors.accent else colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Candidate Profile & Language
                Column {
                    SectionHeader("Follow-Up Profile")
                    GroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = candidateName,
                                onValueChange = { next ->
                                    candidateName = next
                                    onUpdatePreferences { it.copy(candidateName = next) }
                                },
                                label = { Text("Your Name (for follow-up drafts)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text("Default Follow-Up Language", fontSize = 13.sp, color = colors.textSecondary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FollowUpLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = preferences.defaultFollowUpLanguage == lang,
                                        onClick = {
                                            onUpdatePreferences { it.copy(defaultFollowUpLanguage = lang) }
                                        },
                                        label = { Text(lang.title, fontSize = 13.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.accent.copy(alpha = 0.16f),
                                            selectedLabelColor = colors.accent
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Anti-Ghosting Thresholds
                Column {
                    SectionHeader("Anti-Ghosting Radar")
                    GroupedCard {
                        DayStepperRow(
                            title = "Follow-Up Due",
                            subtitle = "Flag silent applications after",
                            valueDays = preferences.followUpThresholdDays,
                            minDays = 2,
                            maxDays = 21,
                            onValueChange = { nextFollowUp ->
                                onUpdatePreferences { prefs ->
                                    prefs.copy(
                                        followUpThresholdDays = nextFollowUp,
                                        ghostedThresholdDays = maxOf(prefs.ghostedThresholdDays, nextFollowUp + 1)
                                    )
                                }
                            }
                        )
                        HairlineDivider(startIndent = 16.dp)
                        DayStepperRow(
                            title = "Likely Ghosted",
                            subtitle = "Escalate to red alert after",
                            valueDays = preferences.ghostedThresholdDays,
                            minDays = preferences.followUpThresholdDays + 1,
                            maxDays = 45,
                            onValueChange = { nextGhosted ->
                                onUpdatePreferences { it.copy(ghostedThresholdDays = nextGhosted) }
                            }
                        )
                    }
                }

                // Data Portability
                Column {
                    SectionHeader("Data Portability")
                    GroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val file = DataPortability.writeTempCSVFile(context.cacheDir, applications)
                                    if (file != null) {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/csv"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(share, "Export Applications CSV"))
                                        }
                                    } else {
                                        Toast.makeText(context, "Could not create CSV file", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, colors.hairline),
                                contentPadding = PaddingValues(vertical = 11.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Export CSV (${applications.size} roles)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }

                            OutlinedButton(
                                onClick = {
                                    csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, colors.hairline),
                                contentPadding = PaddingValues(vertical = 11.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Import CSV", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }

                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.75.dp, colors.danger.copy(alpha = 0.4f)),
                                contentPadding = PaddingValues(vertical = 11.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Reset to Sample Applications",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.danger
                                )
                            }
                        }
                    }
                }

                // Footer
                Text(
                    text = "ApplyMate v${BuildConfig.VERSION_NAME}",
                    fontSize = 12.sp,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Applications?") },
            text = { Text("This will replace your current tracked roles with the starter sample applications.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetSampleData()
                        Toast.makeText(context, "Restored sample applications", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Reset", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DayStepperRow(
    title: String,
    subtitle: String,
    valueDays: Int,
    minDays: Int,
    maxDays: Int,
    onValueChange: (Int) -> Unit
) {
    val colors = ApplyMateTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = colors.textSecondary)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepperCircleButton(
                enabled = valueDays > minDays,
                onClick = { onValueChange((valueDays - 1).coerceAtLeast(minDays)) }
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
            }
            Text(
                text = "${valueDays}d",
                style = TextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.width(34.dp)
            )
            StepperCircleButton(
                enabled = valueDays < maxDays,
                onClick = { onValueChange((valueDays + 1).coerceAtMost(maxDays)) }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun StepperCircleButton(
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = ApplyMateTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colors.chipNeutral,
        contentColor = if (enabled) colors.textPrimary else colors.textTertiary,
        modifier = Modifier.size(30.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            content()
        }
    }
}
