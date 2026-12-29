package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.HabitEntity
import com.example.data.model.TaskWithDetails
import com.example.ui.components.AppearanceBottomSheet
import com.example.ui.habits.HabitDetailScreen
import com.example.ui.habits.HabitEditorSheet
import com.example.ui.habits.HabitsScreen
import com.example.ui.habits.ProfilesManagerSheet
import com.example.ui.journal.JournalScreen
import com.example.ui.progress.ProgressScreen
import com.example.ui.tasks.FoldersManagerScreen
import com.example.ui.tasks.TaskDetailScreen
import com.example.ui.tasks.TaskEditorSheet
import com.example.ui.tasks.TasksScreen
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object PulsoRoutes {
    const val TASKS = "tasks"
    const val HABITS = "habits"
    const val JOURNAL = "journal"
    const val PROGRESS = "progress"
    const val TASK_DETAIL = "task_detail/{taskId}"
    const val HABIT_DETAIL = "habit_detail/{habitId}"
    const val FOLDERS = "folders?inspectId={inspectId}"

    fun taskDetail(id: String) = "task_detail/$id"
    fun habitDetail(id: String) = "habit_detail/$id"
    fun folders(inspectId: String? = null) = if (inspectId != null) "folders?inspectId=$inspectId" else "folders?inspectId="
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopDestinations = listOf(
    TopDestination(PulsoRoutes.TASKS, "Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    TopDestination(PulsoRoutes.HABITS, "Habits", Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement),
    TopDestination(PulsoRoutes.JOURNAL, "Journal", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    TopDestination(PulsoRoutes.PROGRESS, "Progress", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph),
)

@Composable
fun PulsoApp(viewModel: PulsoViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingBranches by viewModel.pendingBranchSelection.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Modal Sheet states
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showTaskEditor by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskWithDetails?>(null) }
    var showHabitEditor by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var showProfilesManager by remember { mutableStateOf(false) }

    // Zero-permission Storage Access Framework launchers for JSON Backup & Restore
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson { json ->
                scope.launch(Dispatchers.IO) {
                    val ok = runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                    withContext(Dispatchers.Main) {
                        viewModel.notifyMessage(if (ok) "Backup exported" else "Failed to export backup")
                    }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val json = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (json != null) {
                    viewModel.importBackupJson(json) {
                        showAppearanceSheet = false
                    }
                } else {
                    viewModel.notifyMessage("Could not read backup file")
                }
            }
        }
    }

    // Collect transient snackbar + Undo events
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoSnapshot != null) "Undo" else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && event.undoSnapshot != null) {
                viewModel.undoTaskAction(event.undoSnapshot)
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isTopLevelRoute = TopDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp,
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = PulsoRoutes.TASKS,
                        enterTransition = { fadeIn(animationSpec = tween(220)) },
                        exitTransition = { fadeOut(animationSpec = tween(180)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                        popExitTransition = { fadeOut(animationSpec = tween(180)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        composable(PulsoRoutes.TASKS) {
                            TasksScreen(
                                uiState = uiState,
                                onOpenFolders = { navController.navigate(PulsoRoutes.folders()) },
                                onOpenAppearance = { showAppearanceSheet = true },
                                onCreateTask = {
                                    editingTask = null
                                    showTaskEditor = true
                                },
                                onOpenTaskDetail = { taskId ->
                                    navController.navigate(PulsoRoutes.taskDetail(taskId))
                                },
                                onAdvanceStepOrComplete = { taskId ->
                                    viewModel.advanceTaskStepOrComplete(taskId)
                                },
                            )
                        }

                        composable(PulsoRoutes.HABITS) {
                            HabitsScreen(
                                uiState = uiState,
                                pendingBranchSelection = pendingBranches,
                                onSelectDate = { viewModel.selectHabitDate(it) },
                                onSelectProfile = { viewModel.selectActiveProfile(it) },
                                onOpenProfilesManager = { showProfilesManager = true },
                                onSortByTime = { viewModel.sortActiveProfileHabitsByTime() },
                                onOpenAppearance = { showAppearanceSheet = true },
                                onCreateHabit = {
                                    editingHabit = null
                                    showHabitEditor = true
                                },
                                onOpenHabitDetail = { habitId ->
                                    navController.navigate(PulsoRoutes.habitDetail(habitId))
                                },
                                onToggleStatus = { habitId, status ->
                                    viewModel.toggleHabitStatus(habitId, status)
                                },
                                onSelectBranch = { habitId, branch ->
                                    viewModel.selectHabitBranch(habitId, branch)
                                },
                                onSelectObstacle = { habitId, obstacle ->
                                    viewModel.selectHabitObstacle(habitId, obstacle)
                                },
                                onReorderHabits = { newOrder ->
                                    viewModel.reorderActiveProfileHabits(newOrder)
                                },
                                onMoveHabitByOffset = { habitId, delta ->
                                    viewModel.moveHabitByOffset(habitId, delta)
                                },
                            )
                        }

                        composable(PulsoRoutes.JOURNAL) {
                            JournalScreen(
                                uiState = uiState,
                                onSelectDate = { viewModel.selectJournalDate(it) },
                                onSaveEntry = { date, title, mood, note, photoPath, showToast, cb ->
                                    viewModel.saveJournalEntry(date, title, mood, note, photoPath, showToast, cb)
                                },
                                onAddPostscript = { date, text, cb ->
                                    viewModel.addPostscript(date, text, cb)
                                },
                                onDeletePostscript = { viewModel.deletePostscript(it) },
                                onOpenAppearance = { showAppearanceSheet = true },
                            )
                        }

                        composable(PulsoRoutes.PROGRESS) {
                            ProgressScreen(
                                uiState = uiState,
                                onSelectDate = { viewModel.selectProgressDate(it) },
                                onOpenDayInJournal = { date ->
                                    viewModel.selectJournalDate(date)
                                    navigateTopLevel(PulsoRoutes.JOURNAL)
                                },
                                onOpenTaskDetail = { taskId ->
                                    navController.navigate(PulsoRoutes.taskDetail(taskId))
                                },
                                onOpenHabitDetail = { habitId ->
                                    navController.navigate(PulsoRoutes.habitDetail(habitId))
                                },
                                onInspectFolder = { folderId ->
                                    navController.navigate(PulsoRoutes.folders(folderId))
                                },
                                onOpenAppearance = { showAppearanceSheet = true },
                            )
                        }

                        composable(
                            route = PulsoRoutes.TASK_DETAIL,
                            arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
                        ) { entry ->
                            val taskId = entry.arguments?.getString("taskId") ?: ""
                            val details = uiState.allTasksWithDetails.firstOrNull { it.task.id == taskId }
                            TaskDetailScreen(
                                taskDetails = details,
                                onBack = { navController.popBackStack() },
                                onEdit = {
                                    if (details != null) {
                                        editingTask = details
                                        showTaskEditor = true
                                    }
                                },
                                onToggleComplete = { completed ->
                                    viewModel.setTaskCompleted(taskId, completed)
                                },
                                onToggleStep = { stepId, newDone ->
                                    viewModel.toggleStepInDetail(taskId, stepId, newDone)
                                },
                                onDelete = {
                                    viewModel.deleteTask(taskId) {
                                        navController.popBackStack()
                                    }
                                },
                            )
                        }

                        composable(
                            route = PulsoRoutes.HABIT_DETAIL,
                            arguments = listOf(navArgument("habitId") { type = NavType.StringType }),
                        ) { entry ->
                            val habitId = entry.arguments?.getString("habitId") ?: ""
                            val habit = uiState.allHabits.firstOrNull { it.id == habitId }
                            val strength = uiState.habitStrengthMetrics.firstOrNull { it.habit.id == habitId }
                            val assignedProfileIds = uiState.allProfileHabits
                                .filter { it.habitId == habitId }
                                .map { it.profileId }
                                .toSet()
                            val assignedNames = uiState.profiles
                                .filter { it.id in assignedProfileIds }
                                .map { it.name }

                            HabitDetailScreen(
                                habit = habit,
                                strengthMetric = strength,
                                assignedProfileNames = assignedNames,
                                onBack = { navController.popBackStack() },
                                onEdit = {
                                    if (habit != null) {
                                        editingHabit = habit
                                        showHabitEditor = true
                                    }
                                },
                                onDelete = {
                                    viewModel.deleteHabit(habitId) {
                                        navController.popBackStack()
                                    }
                                },
                            )
                        }

                        composable(
                            route = PulsoRoutes.FOLDERS,
                            arguments = listOf(
                                navArgument("inspectId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                            ),
                        ) { entry ->
                            val inspectId = entry.arguments?.getString("inspectId")?.takeIf { it.isNotBlank() }
                            FoldersManagerScreen(
                                uiState = uiState,
                                initialInspectFolderId = inspectId,
                                onBack = { navController.popBackStack() },
                                onCreateActiveFolder = { name, cb ->
                                    viewModel.createActiveFolder(name) { cb(it) }
                                },
                                onRenameFolder = { folderId, name, cb ->
                                    viewModel.renameFolder(folderId, name) { cb(it) }
                                },
                                onSwitchCurrentFolder = { folderId ->
                                    viewModel.switchCurrentFolder(folderId)
                                },
                                onCreateSubject = { folderId, name, colorHex, prio, cb ->
                                    viewModel.createSubject(folderId, name, colorHex, prio) { cb(it) }
                                },
                                onUpdateSubject = { subject, name, colorHex, prio, cb ->
                                    viewModel.updateSubject(subject, name, colorHex, prio) { cb(it) }
                                },
                                onDeleteSubject = { subjectId ->
                                    viewModel.deleteSubject(subjectId)
                                },
                                onOpenTaskDetail = { taskId ->
                                    navController.navigate(PulsoRoutes.taskDetail(taskId))
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Modal Bottom Sheets ---
    if (showAppearanceSheet) {
        AppearanceBottomSheet(
            themeMode = uiState.preferences.themeMode,
            dynamicColor = uiState.preferences.dynamicColor,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onToggleDynamicColor = { viewModel.setDynamicColor(it) },
            onExportBackup = {
                exportBackupLauncher.launch("pulso-backup-${DateUtils.today()}.json")
            },
            onImportBackup = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onDismiss = { showAppearanceSheet = false },
        )
    }

    if (showTaskEditor) {
        val targetFolderSubjects = if (editingTask != null) {
            uiState.foldersWithStats
                .firstOrNull { it.folder.id == editingTask!!.task.folderId }
                ?.subjects
                .orEmpty()
                .ifEmpty { uiState.currentFolderSubjects }
        } else {
            uiState.currentFolderSubjects
        }

        TaskEditorSheet(
            subjects = targetFolderSubjects,
            defaultSubject = viewModel.resolveDefaultSubjectForCapture(),
            editingTask = editingTask,
            onSave = { existingId, subjectId, title, dueDate, priority, notes, steps, completedAt ->
                viewModel.saveTask(
                    existingTaskId = existingId,
                    subjectId = subjectId,
                    title = title,
                    dueDate = dueDate,
                    priority = priority,
                    notes = notes,
                    stepTexts = steps,
                    existingCompletedAt = completedAt,
                ) { res ->
                    res.onSuccess {
                        showTaskEditor = false
                        editingTask = null
                    }
                }
            },
            onDismiss = {
                showTaskEditor = false
                editingTask = null
            },
        )
    }

    if (showHabitEditor) {
        val assigned = editingHabit?.let { h ->
            uiState.allProfileHabits.filter { it.habitId == h.id }.map { it.profileId }.toSet()
        }.orEmpty()

        HabitEditorSheet(
            profiles = uiState.profiles,
            activeProfileId = uiState.activeProfile?.id,
            editingHabit = editingHabit,
            initialAssignedProfileIds = assigned,
            onSave = { existingId, title, desc, time, event, full, min, hasBranch, brA, brB, reward, profileIds, cb ->
                viewModel.saveHabit(
                    existingHabitId = existingId,
                    title = title,
                    description = desc,
                    timeTrigger = time,
                    eventTrigger = event,
                    fullGoal = full,
                    minGoal = min,
                    hasBranch = hasBranch,
                    branchALabel = brA,
                    branchBLabel = brB,
                    reward = reward,
                    profileIds = profileIds,
                    onResult = cb,
                )
            },
            onDismiss = {
                showHabitEditor = false
                editingHabit = null
            },
        )
    }

    if (showProfilesManager) {
        ProfilesManagerSheet(
            profiles = uiState.profiles,
            activeProfileId = uiState.activeProfile?.id,
            profileHabitCounts = uiState.profileHabitCounts,
            onSelectProfile = { viewModel.selectActiveProfile(it) },
            onCreateProfile = { name, note, cb -> viewModel.createProfile(name, note) { cb(it) } },
            onRenameProfile = { id, name, note, cb -> viewModel.renameProfile(id, name, note) { cb(it) } },
            onDeleteProfile = { id, cb -> viewModel.deleteProfile(id) { cb(it) } },
            onDismiss = { showProfilesManager = false },
        )
    }
}
