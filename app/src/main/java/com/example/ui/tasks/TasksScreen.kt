package com.example.ui.tasks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TaskWithDetails
import com.example.ui.PulsoUiState
import com.example.ui.components.ExpressiveSegmentedBar
import com.example.ui.components.PriorityTrafficDots
import com.example.ui.components.PulsoEmptyState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils

@Composable
fun TasksScreen(
    uiState: PulsoUiState,
    onOpenFolders: () -> Unit,
    onOpenAppearance: () -> Unit,
    onCreateTask: () -> Unit,
    onOpenTaskDetail: (String) -> Unit,
    onAdvanceStepOrComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var selectedSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Pending, 1 = Completed
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubjectFilterId by rememberSaveable { mutableStateOf<String?>(null) }

    // Clear stale subject filter if folder switched
    val activeSubjectFilter = remember(selectedSubjectFilterId, uiState.currentFolderSubjects) {
        selectedSubjectFilterId?.takeIf { id -> uiState.currentFolderSubjects.any { it.id == id } }
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredPendingGrouped = remember(uiState.pendingTasksGrouped, activeSubjectFilter, normalizedQuery) {
        uiState.pendingTasksGrouped.mapNotNull { (header, tasks) ->
            val filtered = tasks.filter { item ->
                val matchesSubject = activeSubjectFilter == null || item.subject.id == activeSubjectFilter
                val matchesQuery = normalizedQuery.isEmpty() ||
                    item.task.title.lowercase().contains(normalizedQuery) ||
                    item.subject.name.lowercase().contains(normalizedQuery) ||
                    item.task.notes.lowercase().contains(normalizedQuery) ||
                    item.steps.any { it.text.lowercase().contains(normalizedQuery) }
                matchesSubject && matchesQuery
            }
            if (filtered.isEmpty()) null else header to filtered
        }
    }

    val filteredCompleted = remember(uiState.completedTasksInCurrentFolder, activeSubjectFilter, normalizedQuery) {
        uiState.completedTasksInCurrentFolder.filter { item ->
            val matchesSubject = activeSubjectFilter == null || item.subject.id == activeSubjectFilter
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.task.title.lowercase().contains(normalizedQuery) ||
                item.subject.name.lowercase().contains(normalizedQuery) ||
                item.task.notes.lowercase().contains(normalizedQuery)
            matchesSubject && matchesQuery
        }
    }

    val pendingCount = remember(filteredPendingGrouped) { filteredPendingGrouped.sumOf { it.second.size } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateTask()
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New task") },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_task_fab"),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            // Calm Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        },
                        modifier = Modifier.testTag("tasks_search_toggle"),
                    ) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (searchExpanded) "Close search" else "Search tasks",
                            tint = if (searchExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenAppearance,
                        modifier = Modifier.testTag("appearance_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Appearance and backup settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Active Folder Pill (48.dp touch target) + Global All-Time Counter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onOpenFolders,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_folders_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "Manage folders and subjects",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = uiState.currentFolder?.name ?: "Folder",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {
                            contentDescription = "${uiState.totalCompletedTasksAllTime} completed tasks across all folders"
                        }
                        .testTag("global_completed_counter"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${uiState.totalCompletedTasksAllTime} all-time",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Collapsible Live Search Bar
            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter by title, subject, step, or note…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("tasks_search_input"),
                )
            }

            // Segmented Switcher: Pending / Completed
            ExpressiveSegmentedBar(
                options = listOf("Pending ($pendingCount)", "Completed (${filteredCompleted.size})"),
                selectedIndex = selectedSegment,
                onSelect = { selectedSegment = it },
                testTagPrefix = "tasks_segment",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )

            // Discreet Subject Filter Strip when folder has multiple subjects
            if (uiState.currentFolderSubjects.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = activeSubjectFilter == null,
                        onClick = { selectedSubjectFilterId = null },
                        label = { Text("All") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("filter_subject_all"),
                    )
                    uiState.currentFolderSubjects.forEach { subj ->
                        val color = parseHexColor(subj.color)
                        val isSelected = activeSubjectFilter == subj.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedSubjectFilterId = if (isSelected) null else subj.id
                            },
                            label = { Text(subj.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier.testTag("filter_subject_${subj.id}"),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedSegment,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tasks_tab_content",
            ) { tab ->
                if (tab == 0) {
                    if (filteredPendingGrouped.isEmpty()) {
                        val hasFilter = activeSubjectFilter != null || normalizedQuery.isNotEmpty()
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            PulsoEmptyState(
                                icon = Icons.Rounded.TaskAlt,
                                title = if (hasFilter) "No matching tasks" else "Clear runway",
                                subtitle = if (hasFilter) {
                                    "Try clearing your search or subject filter."
                                } else {
                                    "Capture an assignment or task in seconds with the button below."
                                },
                                actionLabel = if (hasFilter) "Clear filters" else "Create task",
                                onAction = {
                                    if (hasFilter) {
                                        searchQuery = ""
                                        selectedSubjectFilterId = null
                                    } else {
                                        onCreateTask()
                                    }
                                },
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 104.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            filteredPendingGrouped.forEach { (header, groupTasks) ->
                                item(key = "header_$header", contentType = "header") {
                                    DueDateGroupHeader(
                                        header = header,
                                        count = groupTasks.size,
                                        isOverdue = header == "Overdue",
                                    )
                                }
                                items(
                                    items = groupTasks,
                                    key = { it.task.id },
                                    contentType = { "pending_task" },
                                ) { item ->
                                    TaskTicketCard(
                                        item = item,
                                        onOpenDetail = { onOpenTaskDetail(item.task.id) },
                                        onStepOrCompleteTap = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAdvanceStepOrComplete(item.task.id)
                                        },
                                        modifier = Modifier.animateItem(
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        ),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (filteredCompleted.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            PulsoEmptyState(
                                icon = Icons.Rounded.CheckCircleOutline,
                                title = "No finished tasks yet",
                                subtitle = "Completed tasks stay preserved here and count toward your all-time progress.",
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = 104.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = filteredCompleted,
                                key = { it.task.id },
                                contentType = { "completed_task" },
                            ) { item ->
                                CompletedTaskCard(
                                    item = item,
                                    onClick = { onOpenTaskDetail(item.task.id) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DueDateGroupHeader(
    header: String,
    count: Int,
    isOverdue: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    ),
            )
            Text(
                text = header,
                style = MaterialTheme.typography.titleSmall,
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TaskTicketCard(
    item: TaskWithDetails,
    onOpenDetail: () -> Unit,
    onStepOrCompleteTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subjectColor = parseHexColor(item.subject.color)
    val firstIncomplete = item.firstIncompleteStep

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_card_${item.task.id}"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Touch Zone 1: Task Title & Subject Body -> Opens Task Detail View
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Open task details",
                        onClick = onOpenDetail,
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
                    .testTag("task_body_${item.task.id}"),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .width(4.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(subjectColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.task.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = item.subject.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = subjectColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.task.dueDate < DateUtils.today()) {
                            Text(
                                text = "· ${DateUtils.formatShortDate(item.task.dueDate)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                PriorityTrafficDots(
                    priority = item.task.priority,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            // Touch Zone 2 (Separated, >= 48.dp): Step Row or Direct Complete Action
            Surface(
                onClick = onStepOrCompleteTap,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = if (firstIncomplete != null) {
                            "Complete step: ${firstIncomplete.text}. ${item.completedStepsCount} of ${item.totalStepsCount} steps done."
                        } else {
                            "Mark ${item.task.title} as completed"
                        }
                    }
                    .testTag("task_step_action_${item.task.id}"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = subjectColor,
                        modifier = Modifier.size(20.dp),
                    )
                    if (firstIncomplete != null) {
                        Text(
                            text = firstIncomplete.text,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ) {
                            Text(
                                text = "${item.completedStepsCount}/${item.totalStepsCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        Text(
                            text = "Mark as completed",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedTaskCard(
    item: TaskWithDetails,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subjectColor = parseHexColor(item.subject.color)
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("completed_task_card_${item.task.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Completed",
                tint = subjectColor,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = TextDecoration.LineThrough,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val completedDateText = item.task.completedAt?.let {
                    DateUtils.formatShortDate(DateUtils.epochMillisToIsoDate(it))
                } ?: ""
                Text(
                    text = "${item.subject.name} · Done $completedDateText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (item.totalStepsCount > 0) {
                Text(
                    text = "${item.completedStepsCount}/${item.totalStepsCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
