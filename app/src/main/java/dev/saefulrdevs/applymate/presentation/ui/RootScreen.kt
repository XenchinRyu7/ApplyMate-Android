package dev.saefulrdevs.applymate.presentation.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.presentation.theme.ApplyMateTheme
import dev.saefulrdevs.applymate.presentation.viewmodel.ApplicationViewModel

private enum class RootTab(val label: String, val icon: ImageVector) {
    PIPELINE("Pipeline", Icons.Rounded.WorkOutline),
    FOLLOW_UP("Follow-Up", Icons.Rounded.NotificationsActive),
    INSIGHTS("Insights", Icons.Rounded.BarChart)
}

@Composable
fun RootScreen(viewModel: ApplicationViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = ApplyMateTheme.colors
    val clipboard = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedTab by remember { mutableStateOf(RootTab.PIPELINE) }
    var selectedDetailId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<JobApplication?>(null) }
    var editorInitialUrl by remember { mutableStateOf("") }

    // Inspect clipboard for supported job URLs whenever app resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val clipText = runCatching { clipboard.getText()?.text }.getOrNull()
                viewModel.inspectClipboardText(clipText)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val detailApp = selectedDetailId?.let { id -> state.applications.firstOrNull { it.id == id } }

    if (detailApp != null) {
        BackHandler { selectedDetailId = null }
        ApplicationDetailScreen(
            application = detailApp,
            preferences = state.preferences,
            onBack = { selectedDetailId = null },
            onEdit = {
                editingApp = detailApp
                editorInitialUrl = ""
                showEditor = true
            },
            onSelectStage = { viewModel.setStage(detailApp.id, it) },
            onAdvanceStage = { viewModel.advanceStage(detailApp.id) },
            onRecordFollowUp = { viewModel.recordFollowUp(detailApp.id, it) },
            onAddNote = { viewModel.addNote(detailApp.id, it) },
            onToggleArchive = { viewModel.toggleArchive(detailApp.id) },
            onDelete = { viewModel.delete(detailApp.id) }
        )
    } else {
        Scaffold(
            containerColor = colors.canvas,
            bottomBar = {
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp
                ) {
                    val followUpBadge = state.attentionItems.size
                    RootTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            icon = {
                                if (tab == RootTab.FOLLOW_UP && followUpBadge > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = colors.danger,
                                                contentColor = Color.White
                                            ) {
                                                Text("$followUpBadge", fontSize = 10.sp)
                                            }
                                        }
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.accent,
                                selectedTextColor = colors.accent,
                                indicatorColor = colors.accent.copy(alpha = 0.12f),
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            when (selectedTab) {
                RootTab.PIPELINE -> ApplicationsScreen(
                    state = state,
                    onSearchChange = viewModel::setSearchQuery,
                    onSelectFilter = viewModel::setFilter,
                    onOpenDetail = { selectedDetailId = it },
                    onAddClick = { url ->
                        editingApp = null
                        editorInitialUrl = url
                        showEditor = true
                    },
                    onDismissClipboard = viewModel::dismissClipboardBanner,
                    contentPadding = innerPadding
                )

                RootTab.FOLLOW_UP -> FollowUpQueueScreen(
                    state = state,
                    onOpenDetail = { selectedDetailId = it },
                    contentPadding = innerPadding
                )

                RootTab.INSIGHTS -> InsightsPlaceholder(contentPadding = innerPadding)
            }
        }
    }

    if (showEditor) {
        ApplicationEditorSheet(
            existing = editingApp,
            initialUrl = editorInitialUrl,
            onDismiss = {
                showEditor = false
                editingApp = null
                editorInitialUrl = ""
            },
            onSave = { saved ->
                if (editingApp == null) {
                    viewModel.add(saved)
                    viewModel.dismissClipboardBanner()
                } else {
                    viewModel.update(saved)
                }
            }
        )
    }
}

@Composable
private fun InsightsPlaceholder(contentPadding: PaddingValues) {
    val colors = ApplyMateTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Insights", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("Funnel analytics & settings coming in Phase 3", fontSize = 13.sp, color = colors.textSecondary)
        }
    }
}
