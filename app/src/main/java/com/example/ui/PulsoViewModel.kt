package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.model.ConsolidatedDaySummary
import com.example.data.model.DayHabitLogDetail
import com.example.data.model.FolderEntity
import com.example.data.model.FolderWithStats
import com.example.data.model.HabitBranch
import com.example.data.model.HabitCardItem
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitProfileEntity
import com.example.data.model.HabitStatus
import com.example.data.model.HabitStrengthMetric
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.MoodTrendPoint
import com.example.data.model.ObstacleMetric
import com.example.data.model.Priority
import com.example.data.model.ProfileHabitEntity
import com.example.data.model.ProfileMetric
import com.example.data.model.SubjectEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskStepEntity
import com.example.data.model.TaskUndoSnapshot
import com.example.data.model.TaskWithDetails
import com.example.data.model.ThemeMode
import com.example.data.repository.PulsoRepository
import com.example.util.ConsistencyCalculator
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SnackbarEvent(
    val message: String,
    val undoSnapshot: TaskUndoSnapshot? = null,
)

@Immutable
data class PulsoUiState(
    val preferences: AppPreferences = AppPreferences(),
    val today: String = DateUtils.today(),
    val yesterday: String = DateUtils.yesterday(),

    // Folders & Subjects
    val foldersWithStats: List<FolderWithStats> = emptyList(),
    val currentFolder: FolderEntity? = null,
    val currentFolderSubjects: List<SubjectEntity> = emptyList(),
    val allSubjectsById: Map<String, SubjectEntity> = emptyMap(),

    // Tasks
    val pendingTasksGrouped: List<Pair<String, List<TaskWithDetails>>> = emptyList(),
    val completedTasksInCurrentFolder: List<TaskWithDetails> = emptyList(),
    val allTasksWithDetails: List<TaskWithDetails> = emptyList(),
    val totalCompletedTasksAllTime: Int = 0,

    // Habits & Profiles
    val profiles: List<HabitProfileEntity> = emptyList(),
    val activeProfile: HabitProfileEntity? = null,
    val profileHabitCounts: Map<String, Int> = emptyMap(),
    val selectedHabitDate: String = DateUtils.today(),
    val activeProfileHabits: List<HabitCardItem> = emptyList(),
    val activeProfileLoggedCount: Int = 0,
    val allHabits: List<HabitEntity> = emptyList(),
    val allProfileHabits: List<ProfileHabitEntity> = emptyList(),
    val allHabitLogs: List<HabitLogEntity> = emptyList(),

    // Journal
    val journalEntriesByDate: Map<String, JournalEntryEntity> = emptyMap(),
    val postscriptsByDate: Map<String, List<JournalPostscriptEntity>> = emptyMap(),
    val selectedJournalDate: String = DateUtils.today(),

    // Progress
    val selectedProgressDate: String = DateUtils.today(),
    val activityHeatmapByDate: Map<String, Int> = emptyMap(),
    val selectedProgressDaySummary: ConsolidatedDaySummary? = null,
    val average30DayConsistency: Int = 0,
    val totalJournalDaysLogged: Int = 0,
    val moodTrend14Days: List<MoodTrendPoint> = emptyList(),
    val profileMetrics: List<ProfileMetric> = emptyList(),
    val obstacleMetrics: List<ObstacleMetric> = emptyList(),
    val habitStrengthMetrics: List<HabitStrengthMetric> = emptyList(),
)

private data class TasksBundle(
    val folders: List<FolderEntity>,
    val subjects: List<SubjectEntity>,
    val tasks: List<TaskEntity>,
    val steps: List<TaskStepEntity>,
    val totalCompleted: Int,
)

private data class HabitsBundle(
    val profiles: List<HabitProfileEntity>,
    val habits: List<HabitEntity>,
    val profileHabits: List<ProfileHabitEntity>,
    val logs: List<HabitLogEntity>,
)

private data class JournalBundle(
    val entries: List<JournalEntryEntity>,
    val postscripts: List<JournalPostscriptEntity>,
)

private data class DateSelections(
    val habitDate: String,
    val journalDate: String,
    val progressDate: String,
)

class PulsoViewModel(
    private val repository: PulsoRepository,
) : ViewModel() {

    private val _selectedHabitDate = MutableStateFlow(DateUtils.today())
    private val _selectedJournalDate = MutableStateFlow(DateUtils.today())
    private val _selectedProgressDate = MutableStateFlow(DateUtils.today())

    // Tracks local A/B toggle before a log exists on a day, keyed by "habitId|date"
    private val _pendingBranchSelection = MutableStateFlow<Map<String, HabitBranch>>(emptyMap())
    val pendingBranchSelection: StateFlow<Map<String, HabitBranch>> = _pendingBranchSelection.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
        }
    }

    private val tasksBundleFlow = combine(
        repository.allFolders.distinctUntilChanged(),
        repository.allSubjects.distinctUntilChanged(),
        repository.allTasks.distinctUntilChanged(),
        repository.allTaskSteps.distinctUntilChanged(),
        repository.totalCompletedTasksCount.distinctUntilChanged(),
    ) { folders, subjects, tasks, steps, totalCompleted ->
        TasksBundle(folders, subjects, tasks, steps, totalCompleted)
    }

    private val habitsBundleFlow = combine(
        repository.allProfiles.distinctUntilChanged(),
        repository.allHabits.distinctUntilChanged(),
        repository.allProfileHabits.distinctUntilChanged(),
        repository.allHabitLogs.distinctUntilChanged(),
    ) { profiles, habits, links, logs ->
        HabitsBundle(profiles, habits, links, logs)
    }

    private val journalBundleFlow = combine(
        repository.allJournalEntries.distinctUntilChanged(),
        repository.allPostscripts.distinctUntilChanged(),
    ) { entries, postscripts ->
        JournalBundle(entries, postscripts)
    }

    private val dateSelectionsFlow = combine(
        _selectedHabitDate,
        _selectedJournalDate,
        _selectedProgressDate,
    ) { habitDate, journalDate, progressDate ->
        DateSelections(habitDate, journalDate, progressDate)
    }

    val uiState: StateFlow<PulsoUiState> = combine(
        repository.appPreferences.distinctUntilChanged(),
        tasksBundleFlow,
        habitsBundleFlow,
        journalBundleFlow,
        dateSelectionsFlow,
    ) { prefs, tBundle, hBundle, jBundle, dates ->
        val today = DateUtils.today()
        val yesterday = DateUtils.yesterday()

        val subjectsById = tBundle.subjects.associateBy { it.id }
        val stepsByTaskId = tBundle.steps.groupBy { it.taskId }
            .mapValues { (_, list) -> list.sortedBy { it.sortOrder } }

        val allTaskDetails = tBundle.tasks.mapNotNull { task ->
            val subj = subjectsById[task.subjectId] ?: return@mapNotNull null
            TaskWithDetails(
                task = task,
                subject = subj,
                steps = stepsByTaskId[task.id].orEmpty(),
            )
        }

        val currentFolder = tBundle.folders.firstOrNull { it.isCurrent } ?: tBundle.folders.firstOrNull()
        val subjectsByFolder = tBundle.subjects.groupBy { it.folderId }
        val tasksByFolder = tBundle.tasks.groupBy { it.folderId }
        val currentFolderSubjects = currentFolder?.let { subjectsByFolder[it.id].orEmpty() }.orEmpty()

        val foldersWithStats = tBundle.folders.map { folder ->
            val fTasks = tasksByFolder[folder.id].orEmpty()
            FolderWithStats(
                folder = folder,
                subjects = subjectsByFolder[folder.id].orEmpty(),
                pendingCount = fTasks.count { it.completedAt == null },
                completedCount = fTasks.count { it.completedAt != null },
            )
        }

        val currentFolderTasks = if (currentFolder != null) {
            allTaskDetails.filter { it.task.folderId == currentFolder.id }
        } else {
            emptyList()
        }

        // Deterministic pending task sorting: Due date asc -> Priority desc -> Step count asc -> Title asc
        val pendingComparator = Comparator<TaskWithDetails> { a, b ->
            val dateCmp = a.task.dueDate.compareTo(b.task.dueDate)
            if (dateCmp != 0) return@Comparator dateCmp
            val prioCmp = b.task.priority.weight.compareTo(a.task.priority.weight)
            if (prioCmp != 0) return@Comparator prioCmp
            val stepCmp = a.steps.size.compareTo(b.steps.size)
            if (stepCmp != 0) return@Comparator stepCmp
            a.task.title.lowercase().compareTo(b.task.title.lowercase())
        }

        val sortedPending = currentFolderTasks
            .filter { !it.isCompleted }
            .sortedWith(pendingComparator)

        val groupedMap = LinkedHashMap<String, MutableList<TaskWithDetails>>()
        sortedPending.forEach { item ->
            val header = DateUtils.formatDueHeader(item.task.dueDate, today)
            groupedMap.getOrPut(header) { mutableListOf() }.add(item)
        }
        val pendingGrouped = groupedMap.entries.map { it.key to it.value.toList() }

        val completedCurrent = currentFolderTasks
            .filter { it.isCompleted }
            .sortedByDescending { it.task.completedAt ?: 0L }

        // Habits & Profiles
        val activeProfile = hBundle.profiles.firstOrNull { it.id == prefs.activeProfileId }
            ?: hBundle.profiles.firstOrNull()
        val habitsById = hBundle.habits.associateBy { it.id }
        val logsByHabit = hBundle.logs.groupBy { it.habitId }
        val profilesByHabit = hBundle.profileHabits.groupBy { it.habitId }
            .mapValues { (_, list) -> list.map { it.profileId }.toSet() }
        val profileHabitCounts = hBundle.profileHabits.groupingBy { it.profileId }.eachCount()

        val activeProfileHabits = if (activeProfile != null) {
            hBundle.profileHabits
                .filter { it.profileId == activeProfile.id }
                .sortedBy { it.sortOrder }
                .mapNotNull { link ->
                    val habit = habitsById[link.habitId] ?: return@mapNotNull null
                    val log = logsByHabit[habit.id]?.firstOrNull { it.date == dates.habitDate }
                    HabitCardItem(
                        habit = habit,
                        sortOrder = link.sortOrder,
                        logForSelectedDate = log,
                        consistencyPercent = ConsistencyCalculator.compute30DayConsistency(
                            habitId = habit.id,
                            logsByHabit = logsByHabit,
                            referenceToday = today,
                        ),
                        assignedProfileIds = profilesByHabit[habit.id].orEmpty(),
                    )
                }
        } else {
            emptyList()
        }
        val activeProfileLoggedCount = activeProfileHabits.count { it.logForSelectedDate != null }

        // Journal
        val entriesByDate = jBundle.entries.associateBy { it.date }
        val postscriptsByDate = jBundle.postscripts.groupBy { it.entryDate }

        // Progress Heatmap & Metrics
        val completedTasksByDate = allTaskDetails
            .filter { it.task.completedAt != null }
            .groupBy { DateUtils.epochMillisToIsoDate(it.task.completedAt!!) }
        val habitLogsByDate = hBundle.logs.groupBy { it.date }
        val profilesById = hBundle.profiles.associateBy { it.id }

        val allRelevantDates = (
            completedTasksByDate.keys +
                habitLogsByDate.keys +
                entriesByDate.keys +
                postscriptsByDate.keys +
                setOf(dates.progressDate)
            )
        val heatmap = allRelevantDates.associateWith { d ->
            ConsistencyCalculator.computeActivityLevel(
                completedTasksCount = completedTasksByDate[d].orEmpty().size,
                habitLogs = habitLogsByDate[d].orEmpty(),
                hasJournalEntry = entriesByDate.containsKey(d),
            )
        }

        val selDate = dates.progressDate
        val selLogs = habitLogsByDate[selDate].orEmpty()
        val selProfileId = selLogs.firstNotNullOfOrNull { it.profileId }
        val selProfileName = selProfileId?.let { profilesById[it]?.name }
        val selDaySummary = ConsolidatedDaySummary(
            date = selDate,
            profileName = selProfileName,
            journalEntry = entriesByDate[selDate],
            postscriptCount = postscriptsByDate[selDate].orEmpty().size,
            habitLogs = selLogs.map { log ->
                val h = habitsById[log.habitId]
                DayHabitLogDetail(
                    habitTitle = h?.title ?: "Habit",
                    habit = h,
                    log = log,
                )
            },
            completedTasks = completedTasksByDate[selDate].orEmpty(),
            activityLevel = heatmap[selDate] ?: 0,
        )

        val strengthMetrics = ConsistencyCalculator.buildHabitStrengthMetrics(
            habits = hBundle.habits,
            allLogs = hBundle.logs,
            referenceToday = today,
        )
        val avgConsistency = if (strengthMetrics.isEmpty()) {
            0
        } else {
            strengthMetrics.map { it.consistencyPercent }.average().toInt()
        }

        val moodTrend14Days = DateUtils.lastNDates(14, today).map { d ->
            MoodTrendPoint(date = d, mood = entriesByDate[d]?.mood)
        }

        PulsoUiState(
            preferences = prefs,
            today = today,
            yesterday = yesterday,
            foldersWithStats = foldersWithStats,
            currentFolder = currentFolder,
            currentFolderSubjects = currentFolderSubjects,
            allSubjectsById = subjectsById,
            pendingTasksGrouped = pendingGrouped,
            completedTasksInCurrentFolder = completedCurrent,
            allTasksWithDetails = allTaskDetails,
            totalCompletedTasksAllTime = tBundle.totalCompleted,
            profiles = hBundle.profiles,
            activeProfile = activeProfile,
            profileHabitCounts = profileHabitCounts,
            selectedHabitDate = dates.habitDate,
            activeProfileHabits = activeProfileHabits,
            activeProfileLoggedCount = activeProfileLoggedCount,
            allHabits = hBundle.habits,
            allProfileHabits = hBundle.profileHabits,
            allHabitLogs = hBundle.logs,
            journalEntriesByDate = entriesByDate,
            postscriptsByDate = postscriptsByDate,
            selectedJournalDate = dates.journalDate,
            selectedProgressDate = dates.progressDate,
            activityHeatmapByDate = heatmap,
            selectedProgressDaySummary = selDaySummary,
            average30DayConsistency = avgConsistency,
            totalJournalDaysLogged = jBundle.entries.size,
            moodTrend14Days = moodTrend14Days,
            profileMetrics = ConsistencyCalculator.buildProfileMetrics(hBundle.profiles, hBundle.logs),
            obstacleMetrics = ConsistencyCalculator.buildObstacleMetrics(hBundle.logs),
            habitStrengthMetrics = strengthMetrics,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PulsoUiState(),
        )

    // --- Theme & Backup ---
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { repository.setDynamicColor(enabled) }

    fun exportBackupJson(onReady: (String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val json = repository.exportBackupJson()
        onReady(json)
    }

    fun importBackupJson(json: String, onResult: (Result<Unit>) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val res = repository.importBackupJson(json)
        res.onSuccess {
            _snackbarEvents.emit(SnackbarEvent("Backup restored"))
        }.onFailure { err ->
            _snackbarEvents.emit(SnackbarEvent(err.message ?: "Could not restore backup"))
        }
        onResult(res)
    }

    fun notifyMessage(message: String) = viewModelScope.launch {
        _snackbarEvents.emit(SnackbarEvent(message))
    }

    // --- Tasks ---
    fun resolveDefaultSubjectForCapture(): SubjectEntity? {
        val state = uiState.value
        val subjects = state.currentFolderSubjects
        if (subjects.isEmpty()) return null
        return subjects.firstOrNull { it.id == state.preferences.lastUsedSubjectId } ?: subjects.first()
    }

    fun saveTask(
        existingTaskId: String?,
        subjectId: String,
        title: String,
        dueDate: String,
        priority: Priority,
        notes: String,
        stepTexts: List<Pair<String?, String>>,
        existingCompletedAt: Long? = null,
        onResult: (Result<String>) -> Unit,
    ) = viewModelScope.launch {
        val folderId = uiState.value.currentFolder?.id
        if (folderId == null) {
            onResult(Result.failure(IllegalStateException("No active folder available")))
            return@launch
        }
        val res = repository.saveTask(
            existingTaskId = existingTaskId,
            folderId = folderId,
            subjectId = subjectId,
            title = title,
            dueDate = dueDate,
            priority = priority,
            notes = notes,
            stepTexts = stepTexts,
            existingCompletedAt = existingCompletedAt,
        )
        onResult(res)
    }

    fun advanceTaskStepOrComplete(taskId: String) = viewModelScope.launch {
        val snapshot = repository.advanceTaskStepOrComplete(taskId) ?: return@launch
        val message = when (snapshot) {
            is TaskUndoSnapshot.StepCompleted -> "Step completed"
            is TaskUndoSnapshot.TaskCompleted -> "Task completed"
            is TaskUndoSnapshot.TaskDeleted -> "Task deleted"
        }
        _snackbarEvents.emit(SnackbarEvent(message = message, undoSnapshot = snapshot))
    }

    fun toggleStepInDetail(taskId: String, stepId: String, newDone: Boolean) = viewModelScope.launch {
        val snapshot = repository.toggleStepInDetail(taskId, stepId, newDone)
        if (snapshot != null) {
            _snackbarEvents.emit(SnackbarEvent(message = "Step completed", undoSnapshot = snapshot))
        }
    }

    fun setTaskCompleted(taskId: String, completed: Boolean) = viewModelScope.launch {
        val snapshot = repository.setTaskCompleted(taskId, completed)
        if (snapshot != null) {
            _snackbarEvents.emit(SnackbarEvent(message = "Task completed", undoSnapshot = snapshot))
        }
    }

    fun deleteTask(taskId: String, onDeleted: () -> Unit = {}) = viewModelScope.launch {
        val snapshot = repository.deleteTask(taskId)
        if (snapshot != null) {
            _snackbarEvents.emit(SnackbarEvent(message = "Task deleted", undoSnapshot = snapshot))
            onDeleted()
        }
    }

    fun undoTaskAction(snapshot: TaskUndoSnapshot) = viewModelScope.launch {
        repository.undoTaskAction(snapshot)
    }

    // --- Folders & Subjects ---
    fun createActiveFolder(name: String, onResult: (Result<FolderEntity>) -> Unit) = viewModelScope.launch {
        onResult(repository.createActiveFolder(name))
    }

    fun renameFolder(folderId: String, name: String, onResult: (Result<Unit>) -> Unit) = viewModelScope.launch {
        onResult(repository.renameFolder(folderId, name))
    }

    fun switchCurrentFolder(folderId: String) = viewModelScope.launch {
        repository.setCurrentFolder(folderId)
    }

    fun createSubject(
        folderId: String,
        name: String,
        colorHex: String,
        defaultPriority: Priority,
        onResult: (Result<SubjectEntity>) -> Unit,
    ) = viewModelScope.launch {
        onResult(repository.createSubject(folderId, name, colorHex, defaultPriority))
    }

    fun updateSubject(
        subject: SubjectEntity,
        newName: String,
        newColorHex: String,
        newPriority: Priority,
        onResult: (Result<Unit>) -> Unit,
    ) = viewModelScope.launch {
        onResult(repository.updateSubject(subject, newName, newColorHex, newPriority))
    }

    fun deleteSubject(subjectId: String) = viewModelScope.launch {
        repository.deleteSubject(subjectId)
    }

    // --- Habits & Profiles ---
    fun selectHabitDate(isoDate: String) {
        _selectedHabitDate.value = isoDate
    }

    fun selectActiveProfile(profileId: String) = viewModelScope.launch {
        repository.setActiveProfileId(profileId)
    }

    fun createProfile(name: String, note: String?, onResult: (Result<HabitProfileEntity>) -> Unit) =
        viewModelScope.launch {
            val res = repository.createProfile(name, note)
            res.onSuccess { repository.setActiveProfileId(it.id) }
            onResult(res)
        }

    fun renameProfile(profileId: String, name: String, note: String?, onResult: (Result<Unit>) -> Unit) =
        viewModelScope.launch {
            onResult(repository.renameProfile(profileId, name, note))
        }

    fun deleteProfile(profileId: String, onResult: (Result<Unit>) -> Unit) = viewModelScope.launch {
        onResult(repository.deleteProfile(profileId))
    }

    fun saveHabit(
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
        onResult: (Result<String>) -> Unit,
    ) = viewModelScope.launch {
        onResult(
            repository.saveHabit(
                existingHabitId = existingHabitId,
                title = title,
                description = description,
                timeTrigger = timeTrigger,
                eventTrigger = eventTrigger,
                fullGoal = fullGoal,
                minGoal = minGoal,
                hasBranch = hasBranch,
                branchALabel = branchALabel,
                branchBLabel = branchBLabel,
                reward = reward,
                profileIds = profileIds,
            ),
        )
    }

    fun deleteHabit(habitId: String, onDeleted: () -> Unit = {}) = viewModelScope.launch {
        repository.deleteHabit(habitId)
        _snackbarEvents.emit(SnackbarEvent("Habit deleted"))
        onDeleted()
    }

    fun reorderActiveProfileHabits(orderedHabitIds: List<String>) = viewModelScope.launch {
        val profileId = uiState.value.activeProfile?.id ?: return@launch
        repository.reorderHabitsInProfile(profileId, orderedHabitIds)
    }

    fun moveHabitByOffset(habitId: String, delta: Int) = viewModelScope.launch {
        val profileId = uiState.value.activeProfile?.id ?: return@launch
        val ids = uiState.value.activeProfileHabits.map { it.habit.id }.toMutableList()
        val idx = ids.indexOf(habitId)
        if (idx == -1) return@launch
        val target = (idx + delta).coerceIn(0, ids.lastIndex)
        if (target == idx) return@launch
        val moved = ids.removeAt(idx)
        ids.add(target, moved)
        repository.reorderHabitsInProfile(profileId, ids)
    }

    fun sortActiveProfileHabitsByTime() = viewModelScope.launch {
        val profileId = uiState.value.activeProfile?.id ?: return@launch
        repository.sortProfileHabitsByTime(profileId)
        _snackbarEvents.emit(SnackbarEvent("Sorted by trigger time"))
    }

    fun toggleHabitStatus(habitId: String, status: HabitStatus) = viewModelScope.launch {
        val date = _selectedHabitDate.value
        val key = "$habitId|$date"
        val defaultBranch = _pendingBranchSelection.value[key] ?: HabitBranch.A
        repository.toggleHabitLogStatus(
            habitId = habitId,
            date = date,
            status = status,
            activeProfileId = uiState.value.activeProfile?.id,
            defaultBranch = defaultBranch,
        )
    }

    fun selectHabitBranch(habitId: String, branch: HabitBranch) = viewModelScope.launch {
        val date = _selectedHabitDate.value
        val key = "$habitId|$date"
        _pendingBranchSelection.value = _pendingBranchSelection.value + (key to branch)
        val hasLog = uiState.value.activeProfileHabits
            .firstOrNull { it.habit.id == habitId }
            ?.logForSelectedDate != null
        if (hasLog) {
            repository.setHabitLogBranch(
                habitId = habitId,
                date = date,
                branch = branch,
                activeProfileId = uiState.value.activeProfile?.id,
            )
        }
    }

    fun selectHabitObstacle(habitId: String, obstacle: HabitObstacle) = viewModelScope.launch {
        repository.setHabitLogObstacle(
            habitId = habitId,
            date = _selectedHabitDate.value,
            obstacle = obstacle,
            activeProfileId = uiState.value.activeProfile?.id,
        )
    }

    // --- Journal ---
    fun selectJournalDate(isoDate: String) {
        _selectedJournalDate.value = isoDate
    }

    fun saveJournalEntry(
        date: String,
        title: String,
        mood: Int,
        note: String,
        photoPath: String?,
        showToast: Boolean = true,
        onResult: (Result<Unit>) -> Unit = {},
    ) = viewModelScope.launch {
        val res = repository.saveJournalEntry(date, title, mood, note, photoPath)
        if (showToast) {
            res.onSuccess {
                _snackbarEvents.emit(SnackbarEvent("Journal saved"))
            }
        }
        onResult(res)
    }

    fun addPostscript(date: String, text: String, onResult: (Result<Unit>) -> Unit) = viewModelScope.launch {
        onResult(repository.addPostscript(date, text))
    }

    fun deletePostscript(postscriptId: String) = viewModelScope.launch {
        repository.deletePostscript(postscriptId)
    }

    // --- Progress ---
    fun selectProgressDate(isoDate: String) {
        _selectedProgressDate.value = isoDate
    }

    class Factory(private val repository: PulsoRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PulsoViewModel(repository) as T
        }
    }
}
