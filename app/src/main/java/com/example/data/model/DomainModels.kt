package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class TaskWithDetails(
    val task: TaskEntity,
    val subject: SubjectEntity,
    val steps: List<TaskStepEntity>,
) {
    val completedStepsCount: Int get() = steps.count { it.isDone }
    val totalStepsCount: Int get() = steps.size
    val firstIncompleteStep: TaskStepEntity? get() = steps.firstOrNull { !it.isDone }
    val isCompleted: Boolean get() = task.completedAt != null
}

@Immutable
data class FolderWithStats(
    val folder: FolderEntity,
    val subjects: List<SubjectEntity>,
    val pendingCount: Int,
    val completedCount: Int,
)

@Immutable
data class HabitCardItem(
    val habit: HabitEntity,
    val sortOrder: Int,
    val logForSelectedDate: HabitLogEntity?,
    val consistencyPercent: Int,
    val assignedProfileIds: Set<String>,
)

@Immutable
data class HabitDayCell(
    val date: String,
    val status: HabitStatus?,
)

@Immutable
data class HabitStrengthMetric(
    val habit: HabitEntity,
    val consistencyPercent: Int,
    val last14Days: List<HabitDayCell>,
)

@Immutable
data class ProfileMetric(
    val profile: HabitProfileEntity,
    val completionRatePercent: Int,
    val loggedDaysCount: Int,
)

@Immutable
data class ObstacleMetric(
    val obstacle: HabitObstacle,
    val count: Int,
    val fraction: Float,
)

@Immutable
data class DayHabitLogDetail(
    val habitTitle: String,
    val habit: HabitEntity?,
    val log: HabitLogEntity,
)

@Immutable
data class MoodTrendPoint(
    val date: String,
    val mood: Int?, // 1..5 or null if unlogged
)

@Immutable
data class ConsolidatedDaySummary(
    val date: String,
    val profileName: String?,
    val journalEntry: JournalEntryEntity?,
    val postscriptCount: Int,
    val habitLogs: List<DayHabitLogDetail>,
    val completedTasks: List<TaskWithDetails>,
    val activityLevel: Int, // 0..4
)

sealed interface TaskUndoSnapshot {
    data class StepCompleted(
        val taskId: String,
        val stepId: String,
        val previousTaskCompletedAt: Long?,
    ) : TaskUndoSnapshot

    data class TaskCompleted(
        val taskId: String,
        val previousCompletedAt: Long?,
    ) : TaskUndoSnapshot

    data class TaskDeleted(
        val task: TaskEntity,
        val steps: List<TaskStepEntity>,
    ) : TaskUndoSnapshot
}
