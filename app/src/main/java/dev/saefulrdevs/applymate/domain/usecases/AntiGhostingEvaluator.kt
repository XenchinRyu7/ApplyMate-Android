package dev.saefulrdevs.applymate.domain.usecases

import dev.saefulrdevs.applymate.domain.entities.ApplicationStage
import dev.saefulrdevs.applymate.domain.entities.ApplyMatePreferences
import dev.saefulrdevs.applymate.domain.entities.GhostingRisk
import dev.saefulrdevs.applymate.domain.entities.JobApplication

data class PipelineMetrics(
    val totalCount: Int,
    val activeCount: Int,
    val interviewCount: Int,
    val offerCount: Int,
    val needsFollowUpCount: Int,
    val responseRate: Double
)

object AntiGhostingEvaluator {
    fun applicationsNeedingAttention(
        applications: List<JobApplication>,
        preferences: ApplyMatePreferences,
        referenceEpochMillis: Long = System.currentTimeMillis()
    ): List<JobApplication> = applications
        .filter { !it.isArchived }
        .filter {
            val risk = it.ghostingRisk(
                followUpThresholdDays = preferences.followUpThresholdDays,
                ghostedThresholdDays = preferences.ghostedThresholdDays,
                referenceEpochMillis = referenceEpochMillis
            )
            risk == GhostingRisk.FOLLOW_UP_DUE || risk == GhostingRisk.LIKELY_GHOSTED
        }
        .sortedBy { it.lastUpdatedAtEpochMillis }

    fun upcomingScheduled(
        applications: List<JobApplication>,
        referenceEpochMillis: Long = System.currentTimeMillis()
    ): List<JobApplication> = applications
        .filter { !it.isArchived && !it.stage.isClosed }
        .filter { (it.nextStepEpochMillis ?: Long.MIN_VALUE) >= referenceEpochMillis }
        .sortedBy { it.nextStepEpochMillis ?: Long.MAX_VALUE }

    fun computeMetrics(
        applications: List<JobApplication>,
        preferences: ApplyMatePreferences,
        referenceEpochMillis: Long = System.currentTimeMillis()
    ): PipelineMetrics {
        val active = applications.filter { !it.isArchived }
        val submitted = active.filter { it.stage != ApplicationStage.SAVED }
        val responded = submitted.count {
            it.stage == ApplicationStage.ASSESSMENT ||
                it.stage == ApplicationStage.INTERVIEW ||
                it.stage == ApplicationStage.OFFER ||
                it.stage == ApplicationStage.REJECTED
        }
        val rate = if (submitted.isEmpty()) 0.0 else responded.toDouble() / submitted.size.toDouble()
        return PipelineMetrics(
            totalCount = active.size,
            activeCount = active.count { !it.stage.isClosed },
            interviewCount = active.count { it.stage == ApplicationStage.INTERVIEW },
            offerCount = active.count { it.stage == ApplicationStage.OFFER },
            needsFollowUpCount = applicationsNeedingAttention(active, preferences, referenceEpochMillis).size,
            responseRate = rate
        )
    }
}
