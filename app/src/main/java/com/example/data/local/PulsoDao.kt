package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.FolderEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitProfileEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.ProfileHabitEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskStepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PulsoDao {
    // --- Folders ---
    @Query("SELECT * FROM folders ORDER BY isCurrent DESC, archivedAt DESC, name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE isCurrent = 1 LIMIT 1")
    fun observeCurrentFolder(): Flow<FolderEntity?>

    @Query("SELECT * FROM folders WHERE isCurrent = 1 LIMIT 1")
    suspend fun getCurrentFolder(): FolderEntity?

    @Query("SELECT COUNT(*) FROM folders")
    suspend fun countFolders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Query("UPDATE folders SET isCurrent = 0, archivedAt = :archivedAt WHERE isCurrent = 1")
    suspend fun archiveCurrentFolders(archivedAt: String)

    @Query("UPDATE folders SET isCurrent = 1, archivedAt = NULL WHERE id = :folderId")
    suspend fun markFolderAsCurrent(folderId: String)

    @Transaction
    suspend fun createAndActivateFolder(newFolder: FolderEntity, archiveDate: String) {
        archiveCurrentFolders(archiveDate)
        insertFolder(newFolder.copy(isCurrent = true, archivedAt = null))
    }

    @Transaction
    suspend fun switchCurrentFolder(folderId: String, archiveDate: String) {
        archiveCurrentFolders(archiveDate)
        markFolderAsCurrent(folderId)
    }

    // --- Subjects ---
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE ASC")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE folderId = :folderId ORDER BY name COLLATE NOCASE ASC")
    fun observeSubjectsByFolder(folderId: String): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE folderId = :folderId")
    suspend fun getSubjectsByFolder(folderId: String): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubject(subject: SubjectEntity)

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :subjectId")
    suspend fun deleteSubject(subjectId: String)

    // --- Tasks & Steps ---
    @Query("SELECT * FROM tasks")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_steps ORDER BY sortOrder ASC")
    fun observeAllTaskSteps(): Flow<List<TaskStepEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE completedAt IS NOT NULL")
    fun observeTotalCompletedTasksCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY sortOrder ASC")
    suspend fun getStepsForTask(taskId: String): List<TaskStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskSteps(steps: List<TaskStepEntity>)

    @Query("DELETE FROM task_steps WHERE taskId = :taskId")
    suspend fun deleteStepsForTask(taskId: String)

    @Transaction
    suspend fun upsertTaskWithSteps(task: TaskEntity, steps: List<TaskStepEntity>) {
        insertTask(task)
        deleteStepsForTask(task.id)
        if (steps.isNotEmpty()) {
            insertTaskSteps(steps)
        }
    }

    @Query("UPDATE task_steps SET isDone = :isDone WHERE id = :stepId")
    suspend fun setStepDone(stepId: String, isDone: Boolean)

    @Query("UPDATE tasks SET completedAt = :completedAt WHERE id = :taskId")
    suspend fun setTaskCompletedAt(taskId: String, completedAt: Long?)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    // --- Habit Profiles ---
    @Query("SELECT * FROM habit_profiles ORDER BY name COLLATE NOCASE ASC")
    fun observeAllProfiles(): Flow<List<HabitProfileEntity>>

    @Query("SELECT COUNT(*) FROM habit_profiles")
    suspend fun countProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: HabitProfileEntity)

    @Query("UPDATE habit_profiles SET name = :name, note = :note WHERE id = :profileId")
    suspend fun updateProfile(profileId: String, name: String, note: String?)

    @Query("DELETE FROM habit_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)

    // --- Habits & ProfileHabits ---
    @Query("SELECT * FROM habits")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM profile_habits ORDER BY sortOrder ASC")
    fun observeAllProfileHabits(): Flow<List<ProfileHabitEntity>>

    @Query("SELECT * FROM profile_habits WHERE profileId = :profileId ORDER BY sortOrder ASC")
    suspend fun getProfileHabits(profileId: String): List<ProfileHabitEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM profile_habits WHERE profileId = :profileId")
    suspend fun getMaxSortOrderForProfile(profileId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :habitId")
    suspend fun deleteHabit(habitId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfileHabits(items: List<ProfileHabitEntity>)

    @Query("DELETE FROM profile_habits WHERE habitId = :habitId AND profileId NOT IN (:keepProfileIds)")
    suspend fun removeHabitFromUnselectedProfiles(habitId: String, keepProfileIds: List<String>)

    @Query("DELETE FROM profile_habits WHERE habitId = :habitId")
    suspend fun removeHabitFromAllProfiles(habitId: String)

    @Query("UPDATE profile_habits SET sortOrder = :sortOrder WHERE profileId = :profileId AND habitId = :habitId")
    suspend fun updateProfileHabitOrder(profileId: String, habitId: String, sortOrder: Int)

    @Transaction
    suspend fun updateProfileHabitOrders(profileId: String, orderedHabitIds: List<String>) {
        orderedHabitIds.forEachIndexed { index, habitId ->
            updateProfileHabitOrder(profileId, habitId, index)
        }
    }

    // --- Habit Logs ---
    @Query("SELECT * FROM habit_logs")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getHabitLog(habitId: String, date: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteHabitLog(habitId: String, date: String)

    // --- Journal Entries & Postscripts ---
    @Query("SELECT * FROM journal_entries ORDER BY date DESC")
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE date = :date LIMIT 1")
    fun observeJournalEntry(date: String): Flow<JournalEntryEntity?>

    @Query("SELECT * FROM journal_entries WHERE date = :date LIMIT 1")
    suspend fun getJournalEntry(date: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE date = :date")
    suspend fun deleteJournalEntry(date: String)

    @Query("SELECT * FROM journal_postscripts ORDER BY createdAt ASC")
    fun observeAllPostscripts(): Flow<List<JournalPostscriptEntity>>

    @Query("SELECT * FROM journal_postscripts WHERE entryDate = :date ORDER BY createdAt ASC")
    fun observePostscriptsForDate(date: String): Flow<List<JournalPostscriptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostscript(postscript: JournalPostscriptEntity)

    @Query("DELETE FROM journal_postscripts WHERE id = :postscriptId")
    suspend fun deletePostscript(postscriptId: String)

    // --- Folder Rename & Full Backup Restore ---
    @Query("UPDATE folders SET name = :name WHERE id = :folderId")
    suspend fun renameFolder(folderId: String, name: String)

    @Query("DELETE FROM journal_postscripts")
    suspend fun clearPostscripts()

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()

    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()

    @Query("DELETE FROM profile_habits")
    suspend fun clearProfileHabits()

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_profiles")
    suspend fun clearProfiles()

    @Query("DELETE FROM task_steps")
    suspend fun clearTaskSteps()

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    @Query("DELETE FROM subjects")
    suspend fun clearSubjects()

    @Query("DELETE FROM folders")
    suspend fun clearFolders()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolders(items: List<FolderEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(items: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(items: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(items: List<HabitProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(items: List<HabitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitLogs(items: List<HabitLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJournalEntries(items: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostscripts(items: List<JournalPostscriptEntity>)

    @Transaction
    suspend fun replaceAllFromBackup(
        folders: List<FolderEntity>,
        subjects: List<SubjectEntity>,
        tasks: List<TaskEntity>,
        steps: List<TaskStepEntity>,
        profiles: List<HabitProfileEntity>,
        habits: List<HabitEntity>,
        profileHabits: List<ProfileHabitEntity>,
        habitLogs: List<HabitLogEntity>,
        journalEntries: List<JournalEntryEntity>,
        postscripts: List<JournalPostscriptEntity>,
    ) {
        clearPostscripts()
        clearJournalEntries()
        clearHabitLogs()
        clearProfileHabits()
        clearHabits()
        clearProfiles()
        clearTaskSteps()
        clearTasks()
        clearSubjects()
        clearFolders()

        if (folders.isNotEmpty()) insertFolders(folders)
        if (subjects.isNotEmpty()) insertSubjects(subjects)
        if (tasks.isNotEmpty()) insertTasks(tasks)
        if (steps.isNotEmpty()) insertTaskSteps(steps)
        if (profiles.isNotEmpty()) insertProfiles(profiles)
        if (habits.isNotEmpty()) insertHabits(habits)
        if (profileHabits.isNotEmpty()) insertProfileHabits(profileHabits)
        if (habitLogs.isNotEmpty()) insertHabitLogs(habitLogs)
        if (journalEntries.isNotEmpty()) insertJournalEntries(journalEntries)
        if (postscripts.isNotEmpty()) insertPostscripts(postscripts)
    }
}
