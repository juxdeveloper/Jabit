package com.example.data.repository

import com.example.data.local.AppPreferences
import com.example.data.local.PreferencesManager
import com.example.data.local.PulsoDao
import com.example.data.model.FolderEntity
import com.example.data.model.HabitBranch
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitProfileEntity
import com.example.data.model.HabitStatus
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.Priority
import com.example.data.model.ProfileHabitEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.SubjectPalette
import com.example.data.model.TaskEntity
import com.example.data.model.TaskStepEntity
import com.example.data.model.TaskUndoSnapshot
import com.example.data.model.ThemeMode
import com.example.util.DateUtils
import com.example.util.PhotoStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class PulsoRepository(
    private val dao: PulsoDao,
    private val preferencesManager: PreferencesManager,
) {
    val allFolders: Flow<List<FolderEntity>> = dao.observeAllFolders()
    val currentFolder: Flow<FolderEntity?> = dao.observeCurrentFolder()
    val allSubjects: Flow<List<SubjectEntity>> = dao.observeAllSubjects()
    val allTasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val allTaskSteps: Flow<List<TaskStepEntity>> = dao.observeAllTaskSteps()
    val totalCompletedTasksCount: Flow<Int> = dao.observeTotalCompletedTasksCount()

    val allProfiles: Flow<List<HabitProfileEntity>> = dao.observeAllProfiles()
    val allHabits: Flow<List<HabitEntity>> = dao.observeAllHabits()
    val allProfileHabits: Flow<List<ProfileHabitEntity>> = dao.observeAllProfileHabits()
    val allHabitLogs: Flow<List<HabitLogEntity>> = dao.observeAllHabitLogs()

    val allJournalEntries: Flow<List<JournalEntryEntity>> = dao.observeAllJournalEntries()
    val allPostscripts: Flow<List<JournalPostscriptEntity>> = dao.observeAllPostscripts()

    val appPreferences: Flow<AppPreferences> = preferencesManager.preferencesFlow

    /**
     * Ensures structural invariants exist on first launch:
     * - Exactly 1 active Folder with starter subjects so immediate task capture works.
     * - Default Weekly Profiles ("Classes", "Vacation") with an active profile selected.
     */
    suspend fun ensureDefaultsInitialized() {
        if (dao.countFolders() == 0) {
            val defaultFolderId = UUID.randomUUID().toString()
            dao.insertFolder(
                FolderEntity(
                    id = defaultFolderId,
                    name = "Current",
                    isCurrent = true,
                    archivedAt = null,
                ),
            )
            val starterSubjects = listOf(
                SubjectEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = defaultFolderId,
                    name = "General",
                    color = SubjectPalette.hexColors[0],
                    defaultPriority = Priority.MEDIUM,
                ),
                SubjectEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = defaultFolderId,
                    name = "Studies",
                    color = SubjectPalette.hexColors[2],
                    defaultPriority = Priority.HIGH,
                ),
                SubjectEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = defaultFolderId,
                    name = "Personal",
                    color = SubjectPalette.hexColors[1],
                    defaultPriority = Priority.LOW,
                ),
            )
            starterSubjects.forEach { dao.insertSubject(it) }
            preferencesManager.setLastUsedSubjectId(starterSubjects.first().id)
        } else if (dao.getCurrentFolder() == null) {
            val firstFolder = dao.observeAllFolders().first().firstOrNull()
            if (firstFolder != null) {
                dao.markFolderAsCurrent(firstFolder.id)
            }
        }

        if (dao.countProfiles() == 0) {
            val classesId = UUID.randomUUID().toString()
            val vacationId = UUID.randomUUID().toString()
            dao.insertProfile(
                HabitProfileEntity(
                    id = classesId,
                    name = "Classes",
                    note = "Regular study & work rhythm",
                ),
            )
            dao.insertProfile(
                HabitProfileEntity(
                    id = vacationId,
                    name = "Vacation",
                    note = "Flexible recharge routine",
                ),
            )
            preferencesManager.setActiveProfileId(classesId)
        } else {
            val prefs = preferencesManager.preferencesFlow.first()
            if (prefs.activeProfileId.isBlank()) {
                val firstProfile = dao.observeAllProfiles().first().firstOrNull()
                if (firstProfile != null) {
                    preferencesManager.setActiveProfileId(firstProfile.id)
                }
            }
        }
    }

    // --- Theme & Preferences ---
    suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)

    suspend fun setDynamicColor(enabled: Boolean) = preferencesManager.setDynamicColor(enabled)

    suspend fun setActiveProfileId(profileId: String) = preferencesManager.setActiveProfileId(profileId)

    // --- Folders & Subjects ---
    suspend fun createActiveFolder(name: String): Result<FolderEntity> {
        val cleaned = name.trim().take(22)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Folder name is required"))
        val newFolder = FolderEntity(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            isCurrent = true,
            archivedAt = null,
        )
        dao.createAndActivateFolder(newFolder, DateUtils.today())
        // Add one default subject so the newly active folder is immediately ready for task capture
        val starter = SubjectEntity(
            id = UUID.randomUUID().toString(),
            folderId = newFolder.id,
            name = "General",
            color = SubjectPalette.hexColors[0],
            defaultPriority = Priority.MEDIUM,
        )
        dao.insertSubject(starter)
        preferencesManager.setLastUsedSubjectId(starter.id)
        return Result.success(newFolder)
    }

    suspend fun setCurrentFolder(folderId: String) {
        dao.switchCurrentFolder(folderId, DateUtils.today())
        val folderSubjects = dao.getSubjectsByFolder(folderId)
        if (folderSubjects.isNotEmpty()) {
            val prefs = preferencesManager.preferencesFlow.first()
            if (folderSubjects.none { it.id == prefs.lastUsedSubjectId }) {
                preferencesManager.setLastUsedSubjectId(folderSubjects.first().id)
            }
        }
    }

    suspend fun createSubject(
        folderId: String,
        name: String,
        colorHex: String,
        defaultPriority: Priority,
    ): Result<SubjectEntity> {
        val cleaned = name.trim().take(20)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Subject name is required"))
        val existing = dao.getSubjectsByFolder(folderId)
        if (existing.any { it.name.equals(cleaned, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("A subject named \"$cleaned\" already exists in this folder"))
        }
        if (existing.any { it.color.equals(colorHex, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Choose a unique color for this folder"))
        }
        val subject = SubjectEntity(
            id = UUID.randomUUID().toString(),
            folderId = folderId,
            name = cleaned,
            color = colorHex,
            defaultPriority = defaultPriority,
        )
        dao.insertSubject(subject)
        return Result.success(subject)
    }

    suspend fun updateSubject(
        subject: SubjectEntity,
        newName: String,
        newColor: String,
        newPriority: Priority,
    ): Result<Unit> {
        val cleaned = newName.trim().take(20)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Subject name is required"))
        val existing = dao.getSubjectsByFolder(subject.folderId).filter { it.id != subject.id }
        if (existing.any { it.name.equals(cleaned, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("A subject named \"$cleaned\" already exists in this folder"))
        }
        if (existing.any { it.color.equals(newColor, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Choose a unique color for this folder"))
        }
        dao.updateSubject(subject.copy(name = cleaned, color = newColor, defaultPriority = newPriority))
        return Result.success(Unit)
    }

    suspend fun deleteSubject(subjectId: String) = dao.deleteSubject(subjectId)

    // --- Tasks ---
    suspend fun saveTask(
        existingTaskId: String?,
        folderId: String,
        subjectId: String,
        title: String,
        dueDate: String,
        priority: Priority,
        notes: String,
        stepTexts: List<Pair<String?, String>>, // (existingStepId?, text)
        existingCompletedAt: Long? = null,
    ): Result<String> {
        val cleanedTitle = title.trim().take(30)
        if (cleanedTitle.isEmpty()) return Result.failure(IllegalArgumentException("Task title is required"))
        val taskId = existingTaskId ?: UUID.randomUUID().toString()
        val existingStepsMap = if (existingTaskId != null) {
            dao.getStepsForTask(existingTaskId).associateBy { it.id }
        } else {
            emptyMap()
        }

        val cleanedSteps = stepTexts
            .map { (id, text) -> id to text.trim().take(50) }
            .filter { (_, text) -> text.isNotEmpty() }
            .mapIndexed { index, (id, text) ->
                val preserved = id?.let { existingStepsMap[it] }
                TaskStepEntity(
                    id = preserved?.id ?: UUID.randomUUID().toString(),
                    taskId = taskId,
                    text = text,
                    isDone = preserved?.isDone ?: false,
                    sortOrder = index,
                )
            }

        val task = TaskEntity(
            id = taskId,
            folderId = folderId,
            subjectId = subjectId,
            title = cleanedTitle,
            dueDate = dueDate,
            priority = priority,
            notes = notes,
            completedAt = existingCompletedAt,
        )
        dao.upsertTaskWithSteps(task, cleanedSteps)
        preferencesManager.setLastUsedSubjectId(subjectId)
        return Result.success(taskId)
    }

    /**
     * Completes the first incomplete step; if it's the final step (or task has 0 steps), marks task completed.
     * Returns an exact Undo snapshot.
     */
    suspend fun advanceTaskStepOrComplete(taskId: String): TaskUndoSnapshot? {
        val task = dao.getTaskById(taskId) ?: return null
        val steps = dao.getStepsForTask(taskId)
        val firstIncomplete = steps.firstOrNull { !it.isDone }
        return if (firstIncomplete != null) {
            val previousCompletedAt = task.completedAt
            dao.setStepDone(firstIncomplete.id, true)
            val remainingIncomplete = steps.count { !it.isDone && it.id != firstIncomplete.id }
            if (remainingIncomplete == 0) {
                dao.setTaskCompletedAt(taskId, System.currentTimeMillis())
            }
            TaskUndoSnapshot.StepCompleted(
                taskId = taskId,
                stepId = firstIncomplete.id,
                previousTaskCompletedAt = previousCompletedAt,
            )
        } else {
            val previousCompletedAt = task.completedAt
            dao.setTaskCompletedAt(taskId, System.currentTimeMillis())
            TaskUndoSnapshot.TaskCompleted(
                taskId = taskId,
                previousCompletedAt = previousCompletedAt,
            )
        }
    }

    suspend fun toggleStepInDetail(taskId: String, stepId: String, newDone: Boolean): TaskUndoSnapshot? {
        val task = dao.getTaskById(taskId) ?: return null
        val steps = dao.getStepsForTask(taskId)
        val previousCompletedAt = task.completedAt
        dao.setStepDone(stepId, newDone)
        if (newDone) {
            val allDoneNow = steps.all { if (it.id == stepId) true else it.isDone }
            if (allDoneNow && task.completedAt == null) {
                dao.setTaskCompletedAt(taskId, System.currentTimeMillis())
            }
            return TaskUndoSnapshot.StepCompleted(taskId, stepId, previousCompletedAt)
        } else {
            if (task.completedAt != null) {
                dao.setTaskCompletedAt(taskId, null)
            }
            return null
        }
    }

    suspend fun setTaskCompleted(taskId: String, completed: Boolean): TaskUndoSnapshot? {
        val task = dao.getTaskById(taskId) ?: return null
        val prev = task.completedAt
        dao.setTaskCompletedAt(taskId, if (completed) System.currentTimeMillis() else null)
        return if (completed) TaskUndoSnapshot.TaskCompleted(taskId, prev) else null
    }

    suspend fun deleteTask(taskId: String): TaskUndoSnapshot.TaskDeleted? {
        val task = dao.getTaskById(taskId) ?: return null
        val steps = dao.getStepsForTask(taskId)
        dao.deleteTaskById(taskId)
        return TaskUndoSnapshot.TaskDeleted(task, steps)
    }

    suspend fun undoTaskAction(snapshot: TaskUndoSnapshot) {
        when (snapshot) {
            is TaskUndoSnapshot.StepCompleted -> {
                dao.setStepDone(snapshot.stepId, false)
                dao.setTaskCompletedAt(snapshot.taskId, snapshot.previousTaskCompletedAt)
            }
            is TaskUndoSnapshot.TaskCompleted -> {
                dao.setTaskCompletedAt(snapshot.taskId, snapshot.previousCompletedAt)
            }
            is TaskUndoSnapshot.TaskDeleted -> {
                dao.upsertTaskWithSteps(snapshot.task, snapshot.steps)
            }
        }
    }

    // --- Weekly Profiles ---
    suspend fun createProfile(name: String, note: String?): Result<HabitProfileEntity> {
        val cleaned = name.trim().take(24)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        val profile = HabitProfileEntity(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
        )
        dao.insertProfile(profile)
        return Result.success(profile)
    }

    suspend fun renameProfile(profileId: String, name: String, note: String?): Result<Unit> {
        val cleaned = name.trim().take(24)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        dao.updateProfile(profileId, cleaned, note?.trim()?.takeIf { it.isNotEmpty() })
        return Result.success(Unit)
    }

    suspend fun deleteProfile(profileId: String): Result<Unit> {
        val all = dao.observeAllProfiles().first()
        if (all.size <= 1) {
            return Result.failure(IllegalStateException("At least one weekly profile is required"))
        }
        dao.deleteProfile(profileId)
        val prefs = preferencesManager.preferencesFlow.first()
        if (prefs.activeProfileId == profileId) {
            val fallback = all.first { it.id != profileId }
            preferencesManager.setActiveProfileId(fallback.id)
        }
        return Result.success(Unit)
    }

    // --- Habits ---
    suspend fun saveHabit(
        existingHabitId: String?,
        title: String,
        description: String?,
        timeTrigger: String?,
        eventTrigger: String?,
        fullGoal: String,
        minGoal: String,
        hasBranch: Boolean,
        branchALabel: String?,
        branchBLabel: String?,
        reward: String?,
        profileIds: Set<String>,
    ): Result<String> {
        val cleanTitle = title.trim().take(30)
        val cleanFull = fullGoal.trim()
        val cleanMin = minGoal.trim()
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Habit title is required"))
        if (cleanFull.isEmpty()) return Result.failure(IllegalArgumentException("Full goal is required"))
        if (cleanMin.isEmpty()) return Result.failure(IllegalArgumentException("Minimum goal is required"))
        if (hasBranch && (branchALabel.isNullOrBlank() || branchBLabel.isNullOrBlank())) {
            return Result.failure(IllegalArgumentException("Both Option A and Option B labels are required"))
        }
        if (profileIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("Assign at least one weekly profile"))
        }

        val habitId = existingHabitId ?: UUID.randomUUID().toString()
        val entity = HabitEntity(
            id = habitId,
            title = cleanTitle,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            timeTrigger = timeTrigger?.trim()?.takeIf { it.isNotEmpty() },
            eventTrigger = eventTrigger?.trim()?.takeIf { it.isNotEmpty() },
            fullGoal = cleanFull,
            minGoal = cleanMin,
            hasBranch = hasBranch,
            branchALabel = if (hasBranch) branchALabel?.trim() else null,
            branchBLabel = if (hasBranch) branchBLabel?.trim() else null,
            reward = reward?.trim()?.takeIf { it.isNotEmpty() },
        )
        dao.insertHabit(entity)

        val existingLinks = dao.observeAllProfileHabits().first()
            .filter { it.habitId == habitId }
            .associateBy { it.profileId }

        dao.removeHabitFromUnselectedProfiles(habitId, profileIds.toList())
        val toInsert = profileIds.map { pid ->
            val existing = existingLinks[pid]
            if (existing != null) {
                existing
            } else {
                val nextOrder = dao.getMaxSortOrderForProfile(pid) + 1
                ProfileHabitEntity(profileId = pid, habitId = habitId, sortOrder = nextOrder)
            }
        }
        dao.insertProfileHabits(toInsert)
        return Result.success(habitId)
    }

    suspend fun deleteHabit(habitId: String) = dao.deleteHabit(habitId)

    suspend fun reorderHabitsInProfile(profileId: String, orderedHabitIds: List<String>) {
        dao.updateProfileHabitOrders(profileId, orderedHabitIds)
    }

    suspend fun sortProfileHabitsByTime(profileId: String) {
        val links = dao.getProfileHabits(profileId)
        val habitsMap = dao.observeAllHabits().first().associateBy { it.id }
        val sortedIds = links
            .sortedWith { a, b ->
                val ha = habitsMap[a.habitId]
                val hb = habitsMap[b.habitId]
                val timeCmp = DateUtils.safeCompareTimeTrigger(ha?.timeTrigger, hb?.timeTrigger)
                if (timeCmp != 0) timeCmp else a.sortOrder.compareTo(b.sortOrder)
            }
            .map { it.habitId }
        dao.updateProfileHabitOrders(profileId, sortedIds)
    }

    suspend fun toggleHabitLogStatus(
        habitId: String,
        date: String,
        status: HabitStatus,
        activeProfileId: String?,
        defaultBranch: HabitBranch = HabitBranch.A,
    ) {
        val existing = dao.getHabitLog(habitId, date)
        if (existing != null && existing.status == status) {
            // Tapping the active status clears the log
            dao.deleteHabitLog(habitId, date)
        } else {
            dao.upsertHabitLog(
                HabitLogEntity(
                    habitId = habitId,
                    date = date,
                    status = status,
                    branch = existing?.branch ?: defaultBranch,
                    obstacle = if (status == HabitStatus.NO) existing?.obstacle else null,
                    profileId = existing?.profileId ?: activeProfileId,
                ),
            )
        }
    }

    suspend fun setHabitLogBranch(
        habitId: String,
        date: String,
        branch: HabitBranch,
        activeProfileId: String?,
    ) {
        val existing = dao.getHabitLog(habitId, date)
        if (existing != null) {
            dao.upsertHabitLog(existing.copy(branch = branch))
        } else {
            // If user taps B before logging status, record a FULL log with branch B or wait?
            // Keeping branch choice persisted cleanly by storing on existing log or creating FULL?
            // Better: if not logged yet, store branch selection in UI state OR apply when logged.
            // If log exists, update immediately.
            dao.upsertHabitLog(
                HabitLogEntity(
                    habitId = habitId,
                    date = date,
                    status = HabitStatus.FULL,
                    branch = branch,
                    obstacle = null,
                    profileId = activeProfileId,
                ),
            )
        }
    }

    suspend fun setHabitLogObstacle(
        habitId: String,
        date: String,
        obstacle: HabitObstacle?,
        activeProfileId: String?,
    ) {
        val existing = dao.getHabitLog(habitId, date) ?: return
        if (existing.status != HabitStatus.NO) return
        val toggled = if (existing.obstacle == obstacle) null else obstacle
        dao.upsertHabitLog(existing.copy(obstacle = toggled, profileId = existing.profileId ?: activeProfileId))
    }

    // --- Journal (Enforces Today/Yesterday edit lock at Repository layer) ---
    suspend fun saveJournalEntry(
        date: String,
        title: String,
        mood: Int,
        note: String,
        photoPath: String?,
    ): Result<Unit> {
        if (!DateUtils.isEditableJournalDate(date)) {
            return Result.failure(IllegalStateException("Entries older than yesterday are locked. Add a postscript instead."))
        }
        val cleanTitle = title.trim().take(30)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Title is required"))
        }
        val existing = dao.getJournalEntry(date)
        if (existing?.photoPath != null && existing.photoPath != photoPath) {
            PhotoStorage.deletePhotoFile(existing.photoPath)
        }
        dao.upsertJournalEntry(
            JournalEntryEntity(
                date = date,
                title = cleanTitle,
                mood = mood.coerceIn(1, 5),
                note = note,
                photoPath = photoPath,
            ),
        )
        return Result.success(Unit)
    }

    suspend fun addPostscript(date: String, text: String): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Postscript cannot be empty"))
        dao.insertPostscript(
            JournalPostscriptEntity(
                id = UUID.randomUUID().toString(),
                entryDate = date,
                text = clean,
                createdAt = System.currentTimeMillis(),
            ),
        )
        return Result.success(Unit)
    }

    suspend fun deletePostscript(postscriptId: String) = dao.deletePostscript(postscriptId)

    suspend fun renameFolder(folderId: String, name: String): Result<Unit> {
        val cleaned = name.trim().take(22)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Folder name is required"))
        dao.renameFolder(folderId, cleaned)
        return Result.success(Unit)
    }

    suspend fun exportBackupJson(): String {
        val snapshot = com.example.util.PulsoBackupSnapshot(
            folders = dao.observeAllFolders().first(),
            subjects = dao.observeAllSubjects().first(),
            tasks = dao.observeAllTasks().first(),
            steps = dao.observeAllTaskSteps().first(),
            profiles = dao.observeAllProfiles().first(),
            habits = dao.observeAllHabits().first(),
            profileHabits = dao.observeAllProfileHabits().first(),
            habitLogs = dao.observeAllHabitLogs().first(),
            journalEntries = dao.observeAllJournalEntries().first(),
            postscripts = dao.observeAllPostscripts().first(),
        )
        return com.example.util.BackupSerializer.toJson(snapshot)
    }

    suspend fun importBackupJson(json: String): Result<Unit> {
        val parsed = com.example.util.BackupSerializer.fromJson(json).getOrElse {
            return Result.failure(it)
        }
        dao.replaceAllFromBackup(
            folders = parsed.folders,
            subjects = parsed.subjects,
            tasks = parsed.tasks,
            steps = parsed.steps,
            profiles = parsed.profiles,
            habits = parsed.habits,
            profileHabits = parsed.profileHabits,
            habitLogs = parsed.habitLogs,
            journalEntries = parsed.journalEntries,
            postscripts = parsed.postscripts,
        )
        ensureDefaultsInitialized()
        return Result.success(Unit)
    }
}
