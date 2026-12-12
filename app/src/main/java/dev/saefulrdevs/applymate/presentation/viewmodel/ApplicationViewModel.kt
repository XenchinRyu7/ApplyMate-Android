package dev.saefulrdevs.applymate.presentation.viewmodel

import dev.saefulrdevs.applymate.data.repositories.JsonApplicationRepository
import dev.saefulrdevs.applymate.domain.entities.ApplicationEvent
import dev.saefulrdevs.applymate.domain.entities.ApplicationEventKind
import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.ApplyMateSnapshot
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import dev.saefulrdevs.applymate.domain.repositories.ApplicationRepository
import dev.saefulrdevs.applymate.domain.usecases.AntiGhostingEvaluator
import dev.saefulrdevs.applymate.domain.usecases.JobURLParser
import dev.saefulrdevs.applymate.domain.usecases.ParsedJobLink
import dev.saefulrdevs.applymate.domain.usecases.PipelineMetrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface PipelineFilter {
    val id: String
    val title: String

    data object All : PipelineFilter {
        override val id: String = "all"
        override val title: String = "All"
    }

    data object NeedsFollowUp : PipelineFilter {
        override val id: String = "followUp"
        override val title: String = "Follow-Up"
    }

    data class Stage(val stage: ApplicationStage) : PipelineFilter {
        override val id: String = stage.name
        override val title: String = stage.shortTitle
    }
}

data class ApplicationUiState(
    val applications: List<JobApplication> = emptyList(),
    val preferences: ApplyMatePreferences = ApplyMatePreferences(),
    val searchQuery: String = "",
    val selectedFilter: PipelineFilter = PipelineFilter.All,
    val detectedClipboardLink: ParsedJobLink? = null,
    val dismissedClipboardUrl: String? = null
) {
    val activeApplications: List<JobApplication>
        get() = applications.filter { !it.isArchived }

    val metrics: PipelineMetrics
        get() = AntiGhostingEvaluator.computeMetrics(applications, preferences)

    val attentionItems: List<JobApplication>
        get() = AntiGhostingEvaluator.applicationsNeedingAttention(applications, preferences)

    val upcomingItems: List<JobApplication>
        get() = AntiGhostingEvaluator.upcomingScheduled(applications)

    val filteredApplications: List<JobApplication>
        get() {
            val base = when (val f = selectedFilter) {
                PipelineFilter.All -> activeApplications
                PipelineFilter.NeedsFollowUp -> attentionItems
                is PipelineFilter.Stage -> activeApplications.filter { it.stage == f.stage }
            }
            val q = searchQuery.trim()
            val matched = if (q.isEmpty()) base else base.filter {
                it.company.contains(q, ignoreCase = true) ||
                    it.role.contains(q, ignoreCase = true) ||
                    it.platform.title.contains(q, ignoreCase = true) ||
                    it.location.contains(q, ignoreCase = true)
            }
            return matched.sortedByDescending { it.lastUpdatedAtEpochMillis }
        }

    fun count(forFilter: PipelineFilter): Int = when (forFilter) {
        PipelineFilter.All -> activeApplications.size
        PipelineFilter.NeedsFollowUp -> attentionItems.size
        is PipelineFilter.Stage -> activeApplications.count { it.stage == forFilter.stage }
    }
}

class ApplicationViewModel(
    private val repository: ApplicationRepository,
    seedIfEmpty: Boolean = true
) {
    private val _uiState = MutableStateFlow(ApplicationUiState())
    val uiState: StateFlow<ApplicationUiState> = _uiState.asStateFlow()

    init {
        val loaded = repository.load()
        if (loaded != null) {
            _uiState.value = ApplicationUiState(
                applications = loaded.applications,
                preferences = loaded.preferences
            )
        } else if (seedIfEmpty) {
            val seeded = JsonApplicationRepository.makeSeedApplications()
            _uiState.value = ApplicationUiState(applications = seeded)
            persist()
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilter(filter: PipelineFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun inspectClipboardText(rawText: String?) {
        val text = rawText?.trim().orEmpty()
        if (text.isEmpty() || !JobURLParser.isLikelyJobURL(text)) return
        val parsed = JobURLParser.parse(text) ?: return
        val current = _uiState.value
        if (parsed.normalizedURL == current.dismissedClipboardUrl) return
        if (current.applications.any { it.jobURL == parsed.normalizedURL }) return
        _uiState.update { it.copy(detectedClipboardLink = parsed) }
    }

    fun dismissClipboardBanner() {
        _uiState.update {
            it.copy(
                dismissedClipboardUrl = it.detectedClipboardLink?.normalizedURL ?: it.dismissedClipboardUrl,
                detectedClipboardLink = null
            )
        }
    }

    fun add(application: JobApplication) {
        val item = if (application.events.isEmpty()) {
            application.copy(
                events = listOf(
                    ApplicationEvent(
                        dateEpochMillis = application.appliedAtEpochMillis ?: application.createdAtEpochMillis,
                        kind = ApplicationEventKind.CREATED,
                        title = if (application.stage == ApplicationStage.SAVED) "Saved role" else "Applied via ${application.platform.title}",
                        detail = application.role
                    )
                )
            )
        } else {
            application
        }
        _uiState.update { it.copy(applications = listOf(item) + it.applications) }
        persist()
    }

    fun update(updated: JobApplication) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val list = state.applications.map { old ->
                if (old.id != updated.id) {
                    old
                } else if (old.stage != updated.stage) {
                    val newEvent = ApplicationEvent(
                        dateEpochMillis = now,
                        kind = ApplicationEventKind.STAGE_CHANGED,
                        title = "Moved to ${updated.stage.title}",
                        detail = "From ${old.stage.title}"
                    )
                    updated.copy(
                        lastUpdatedAtEpochMillis = now,
                        appliedAtEpochMillis = if (updated.stage == ApplicationStage.APPLIED && updated.appliedAtEpochMillis == null) now else updated.appliedAtEpochMillis,
                        events = listOf(newEvent) + updated.events
                    )
                } else {
                    updated
                }
            }
            state.copy(applications = list)
        }
        persist()
    }

    fun setStage(id: String, stage: ApplicationStage, note: String = "") {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val list = state.applications.map { app ->
                if (app.id != id || app.stage == stage) {
                    app
                } else {
                    val event = ApplicationEvent(
                        dateEpochMillis = now,
                        kind = ApplicationEventKind.STAGE_CHANGED,
                        title = "Moved to ${stage.title}",
                        detail = note.ifBlank { "From ${app.stage.title}" }
                    )
                    app.copy(
                        stage = stage,
                        lastUpdatedAtEpochMillis = now,
                        appliedAtEpochMillis = if (stage == ApplicationStage.APPLIED && app.appliedAtEpochMillis == null) now else app.appliedAtEpochMillis,
                        events = listOf(event) + app.events
                    )
                }
            }
            state.copy(applications = list)
        }
        persist()
    }

    fun advanceStage(id: String) {
        val app = _uiState.value.applications.firstOrNull { it.id == id } ?: return
        val next = app.stage.nextStage ?: return
        setStage(id, next)
    }

    fun recordFollowUp(id: String, channel: String) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val list = state.applications.map { app ->
                if (app.id != id) {
                    app
                } else {
                    val nextCount = app.followUpCount + 1
                    val event = ApplicationEvent(
                        dateEpochMillis = now,
                        kind = ApplicationEventKind.FOLLOW_UP_SENT,
                        title = "Follow-up sent via $channel",
                        detail = "Check-in #$nextCount"
                    )
                    app.copy(
                        followUpCount = nextCount,
                        lastUpdatedAtEpochMillis = now,
                        events = listOf(event) + app.events
                    )
                }
            }
            state.copy(applications = list)
        }
        persist()
    }

    fun addNote(id: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val list = state.applications.map { app ->
                if (app.id != id) app
                else app.copy(
                    events = listOf(
                        ApplicationEvent(
                            dateEpochMillis = now,
                            kind = ApplicationEventKind.NOTE_ADDED,
                            title = "Note",
                            detail = trimmed
                        )
                    ) + app.events
                )
            }
            state.copy(applications = list)
        }
        persist()
    }

    fun toggleArchive(id: String) {
        _uiState.update { state ->
            state.copy(applications = state.applications.map { if (it.id == id) it.copy(isArchived = !it.isArchived) else it })
        }
        persist()
    }

    fun delete(id: String) {
        _uiState.update { state ->
            state.copy(applications = state.applications.filterNot { it.id == id })
        }
        persist()
    }

    fun updatePreferences(transform: (ApplyMatePreferences) -> ApplyMatePreferences) {
        _uiState.update { it.copy(preferences = transform(it.preferences)) }
        persist()
    }

    fun importApplications(items: List<JobApplication>) {
        if (items.isEmpty()) return
        items.asReversed().forEach { add(it) }
    }

    fun resetToDemoData() {
        _uiState.update { it.copy(applications = JsonApplicationRepository.makeSeedApplications()) }
        persist()
    }

    private fun persist() {
        val state = _uiState.value
        repository.save(ApplyMateSnapshot(preferences = state.preferences, applications = state.applications))
    }
}
