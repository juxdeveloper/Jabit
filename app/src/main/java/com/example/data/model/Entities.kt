package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isCurrent: Boolean,
    val archivedAt: String? = null,
)

@Entity(
    tableName = "subjects",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["folderId", "name"], unique = true),
        Index(value = ["folderId", "color"], unique = true),
    ],
)
data class SubjectEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val name: String,
    val color: String,
    val defaultPriority: Priority = Priority.MEDIUM,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["subjectId"]),
        Index(value = ["completedAt"]),
    ],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val subjectId: String,
    val title: String,
    val dueDate: String, // YYYY-MM-DD
    val priority: Priority,
    val notes: String = "",
    val completedAt: Long? = null,
)

@Entity(
    tableName = "task_steps",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["taskId"])],
)
data class TaskStepEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val text: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0,
)

@Entity(tableName = "habit_profiles")
data class HabitProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String? = null,
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String? = null,
    val timeTrigger: String? = null, // HH:mm
    val eventTrigger: String? = null,
    val fullGoal: String,
    val minGoal: String,
    val hasBranch: Boolean = false,
    val branchALabel: String? = null,
    val branchBLabel: String? = null,
    val reward: String? = null,
)

@Entity(
    tableName = "profile_habits",
    primaryKeys = ["profileId", "habitId"],
    foreignKeys = [
        ForeignKey(
            entity = HabitProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["profileId"]),
        Index(value = ["habitId"]),
    ],
)
data class ProfileHabitEntity(
    val profileId: String,
    val habitId: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habitId"]),
        Index(value = ["date"]),
        Index(value = ["profileId"]),
    ],
)
data class HabitLogEntity(
    val habitId: String,
    val date: String, // YYYY-MM-DD
    val status: HabitStatus,
    val branch: HabitBranch = HabitBranch.A,
    val obstacle: HabitObstacle? = null,
    val profileId: String? = null,
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val title: String,
    val mood: Int, // 1..5
    val note: String = "",
    val photoPath: String? = null,
)

@Entity(
    tableName = "journal_postscripts",
    indices = [Index(value = ["entryDate"])],
)
data class JournalPostscriptEntity(
    @PrimaryKey val id: String,
    val entryDate: String, // Logical YYYY-MM-DD (allows postscripts even without main entry)
    val text: String,
    val createdAt: Long,
)
