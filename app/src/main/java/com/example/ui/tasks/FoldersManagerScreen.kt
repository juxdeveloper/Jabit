package com.example.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FolderWithStats
import com.example.data.model.Priority
import com.example.data.model.SubjectEntity
import com.example.data.model.SubjectPalette
import com.example.data.model.TaskWithDetails
import com.example.ui.PulsoUiState
import com.example.ui.components.ColorDotSwatch
import com.example.ui.components.PriorityTrafficDots
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoldersManagerScreen(
    uiState: PulsoUiState,
    initialInspectFolderId: String? = null,
    onBack: () -> Unit,
    onCreateActiveFolder: (name: String, onResult: (Result<*>) -> Unit) -> Unit,
    onRenameFolder: (folderId: String, name: String, onResult: (Result<*>) -> Unit) -> Unit,
    onSwitchCurrentFolder: (folderId: String) -> Unit,
    onCreateSubject: (
        folderId: String,
        name: String,
        colorHex: String,
        priority: Priority,
        onResult: (Result<*>) -> Unit,
    ) -> Unit,
    onUpdateSubject: (
        subject: SubjectEntity,
        name: String,
        colorHex: String,
        priority: Priority,
        onResult: (Result<*>) -> Unit,
    ) -> Unit,
    onDeleteSubject: (subjectId: String) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
) {
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<FolderWithStats?>(null) }
    var subjectSheetFolder by remember { mutableStateOf<FolderWithStats?>(null) }
    var editingSubjectPair by remember { mutableStateOf<Pair<FolderWithStats, SubjectEntity>?>(null) }
    var expandedHistoryFolderId by remember(initialInspectFolderId) {
        mutableStateOf(initialInspectFolderId)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Folders & Subjects") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("folders_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNewFolderDialog = true },
                        modifier = Modifier.testTag("create_folder_button"),
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New active folder")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "One folder is active at a time. Starting a new folder archives the previous one while keeping all completed tasks in your statistics. Tap any subject to edit it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            items(uiState.foldersWithStats, key = { it.folder.id }) { stats ->
                val isCurrent = stats.folder.isCurrent
                val folderTasks = remember(uiState.allTasksWithDetails, stats.folder.id) {
                    uiState.allTasksWithDetails
                        .filter { it.task.folderId == stats.folder.id }
                        .sortedByDescending { it.task.completedAt ?: 0L }
                }
                val isExpanded = expandedHistoryFolderId == stats.folder.id

                FolderCard(
                    stats = stats,
                    folderTasks = folderTasks,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedHistoryFolderId = if (isExpanded) null else stats.folder.id
                    },
                    onActivate = { onSwitchCurrentFolder(stats.folder.id) },
                    onRename = { renamingFolder = stats },
                    onAddSubject = { subjectSheetFolder = stats },
                    onEditSubject = { subj -> editingSubjectPair = stats to subj },
                    onOpenTaskDetail = onOpenTaskDetail,
                    isCurrent = isCurrent,
                )
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New active folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your current folder will be archived automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { if (it.length <= 22) { folderName = it; error = null } },
                        label = { Text("Folder name") },
                        placeholder = { Text("e.g., Spring 2027, Q1 Projects") },
                        singleLine = true,
                        supportingText = { Text("${folderName.length}/22") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_folder_name_input"),
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateActiveFolder(folderName) { res ->
                            res.onSuccess { showNewFolderDialog = false }
                                .onFailure { error = it.message }
                        }
                    },
                    modifier = Modifier.testTag("confirm_new_folder"),
                ) {
                    Text("Create & activate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    val folderToRename = renamingFolder
    if (folderToRename != null) {
        var name by remember(folderToRename.folder.id) { mutableStateOf(folderToRename.folder.name) }
        var error by remember(folderToRename.folder.id) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text("Rename folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 22) { name = it; error = null } },
                        label = { Text("Folder name") },
                        singleLine = true,
                        supportingText = { Text("${name.length}/22") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameFolder(folderToRename.folder.id, name) { res ->
                            res.onSuccess { renamingFolder = null }
                                .onFailure { error = it.message }
                        }
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingFolder = null }) { Text("Cancel") }
            },
        )
    }

    val targetFolder = subjectSheetFolder
    if (targetFolder != null) {
        SubjectEditorBottomSheet(
            folderStats = targetFolder,
            editingSubject = null,
            canDelete = false,
            onSave = { name, color, prio, cb ->
                onCreateSubject(targetFolder.folder.id, name, color, prio, cb)
            },
            onDelete = {},
            onDismiss = { subjectSheetFolder = null },
        )
    }

    val editPair = editingSubjectPair
    if (editPair != null) {
        val (folderStats, subj) = editPair
        SubjectEditorBottomSheet(
            folderStats = folderStats,
            editingSubject = subj,
            canDelete = folderStats.subjects.size > 1,
            onSave = { name, color, prio, cb ->
                onUpdateSubject(subj, name, color, prio, cb)
            },
            onDelete = {
                onDeleteSubject(subj.id)
                editingSubjectPair = null
            },
            onDismiss = { editingSubjectPair = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SubjectEditorBottomSheet(
    folderStats: FolderWithStats,
    editingSubject: SubjectEntity?,
    canDelete: Boolean,
    onSave: (name: String, colorHex: String, priority: Priority, onResult: (Result<*>) -> Unit) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val usedColors = folderStats.subjects
        .filter { it.id != editingSubject?.id }
        .map { it.color.lowercase() }
        .toSet()
    val defaultColor = editingSubject?.color
        ?: SubjectPalette.hexColors.firstOrNull { it.lowercase() !in usedColors }
        ?: SubjectPalette.hexColors.first()

    var subjectName by remember(editingSubject, folderStats.folder.id) { mutableStateOf(editingSubject?.name ?: "") }
    var selectedColor by remember(editingSubject, folderStats.folder.id) { mutableStateOf(defaultColor) }
    var defaultPriority by remember(editingSubject, folderStats.folder.id) {
        mutableStateOf(editingSubject?.defaultPriority ?: Priority.MEDIUM)
    }
    var error by remember(editingSubject, folderStats.folder.id) { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingSubject == null) {
                        "Add subject to ${folderStats.folder.name}"
                    } else {
                        "Edit subject"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                if (editingSubject != null && canDelete) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete subject",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = subjectName,
                onValueChange = { if (it.length <= 20) { subjectName = it; error = null } },
                label = { Text("Subject name *") },
                placeholder = { Text("e.g., Calculus, Design") },
                singleLine = true,
                supportingText = { Text("${subjectName.length}/20 · Unique within folder") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_name_input"),
            )

            Text(
                text = "Unique color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SubjectPalette.hexColors.forEach { hex ->
                    val isUsed = hex.lowercase() in usedColors
                    ColorDotSwatch(
                        color = parseHexColor(hex),
                        selected = selectedColor.equals(hex, ignoreCase = true),
                        disabled = isUsed,
                        onClick = { selectedColor = hex; error = null },
                        contentDescriptionText = if (isUsed) "Color $hex already used" else "Select color $hex",
                    )
                }
            }

            Text(
                text = "Default priority",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { prio ->
                    FilterChip(
                        selected = defaultPriority == prio,
                        onClick = { defaultPriority = prio },
                        label = { Text(prio.label) },
                        leadingIcon = { PriorityTrafficDots(priority = prio) },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }

            if (error != null) {
                Text(
                    text = error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    onSave(subjectName, selectedColor, defaultPriority) { res ->
                        res.onSuccess { onDismiss() }
                            .onFailure { error = it.message }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_subject_button"),
            ) {
                Text("Save subject")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (confirmDelete && editingSubject != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${editingSubject.name}?") },
            text = { Text("Deleting this subject will also remove any tasks assigned to it in this folder.") },
            confirmButton = {
                Button(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FolderCard(
    stats: FolderWithStats,
    folderTasks: List<TaskWithDetails>,
    isCurrent: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onActivate: () -> Unit,
    onRename: () -> Unit,
    onAddSubject: () -> Unit,
    onEditSubject: (SubjectEntity) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (isCurrent) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_card_${stats.folder.id}"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stats.folder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Text(
                                text = if (isCurrent) "Current" else "Archived",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    val archivedLabel = stats.folder.archivedAt?.let {
                        " · Archived ${DateUtils.formatShortDate(it)}"
                    } ?: ""
                    Text(
                        text = "${stats.completedCount} completed · ${stats.pendingCount} pending$archivedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRename) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Rename ${stats.folder.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!isCurrent) {
                        OutlinedButton(
                            onClick = onActivate,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("activate_folder_${stats.folder.id}"),
                        ) {
                            Text("Set current")
                        }
                    }
                }
            }

            // Tappable Subject Chips (edit/delete)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stats.subjects.forEach { subject ->
                    val subjColor = parseHexColor(subject.color)
                    Surface(
                        onClick = { onEditSubject(subject) },
                        shape = RoundedCornerShape(14.dp),
                        color = subjColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, subjColor.copy(alpha = 0.35f)),
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(subjColor),
                            )
                            Text(
                                text = subject.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            PriorityTrafficDots(priority = subject.defaultPriority)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onAddSubject,
                    modifier = Modifier.testTag("add_subject_btn_${stats.folder.id}"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add subject")
                }

                if (folderTasks.isNotEmpty()) {
                    TextButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.testTag("inspect_folder_tasks_${stats.folder.id}"),
                    ) {
                        Text(if (isExpanded) "Hide tasks" else "Inspect tasks (${folderTasks.size})")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    folderTasks.forEach { item ->
                        val color = parseHexColor(item.subject.color)
                        Surface(
                            onClick = { onOpenTaskDetail(item.task.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (item.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = color,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = item.subject.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = color,
                                    )
                                }
                                Text(
                                    text = if (item.isCompleted) "Done" else DateUtils.formatShortDate(item.task.dueDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
