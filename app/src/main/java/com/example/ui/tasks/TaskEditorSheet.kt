package com.example.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.Priority
import com.example.data.model.SubjectEntity
import com.example.data.model.TaskWithDetails
import com.example.ui.components.MarkdownFormattingBar
import com.example.ui.components.PriorityTrafficDots
import com.example.ui.components.RenderedMarkdownText
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils
import com.example.util.MarkdownParser

private data class DraftStep(
    val existingId: String?,
    val text: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    subjects: List<SubjectEntity>,
    defaultSubject: SubjectEntity?,
    editingTask: TaskWithDetails?,
    onSave: (
        existingTaskId: String?,
        subjectId: String,
        title: String,
        dueDate: String,
        priority: Priority,
        notes: String,
        steps: List<Pair<String?, String>>,
        existingCompletedAt: Long?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val titleFocusRequester = remember { FocusRequester() }
    val initialSubject = editingTask?.subject ?: defaultSubject ?: subjects.firstOrNull()

    var title by remember(editingTask) { mutableStateOf(editingTask?.task?.title ?: "") }
    var selectedSubjectId by remember(editingTask, initialSubject) {
        mutableStateOf(initialSubject?.id ?: "")
    }
    val draftSteps = remember(editingTask) {
        mutableStateListOf<DraftStep>().apply {
            editingTask?.steps?.forEach { step ->
                add(DraftStep(step.id, step.text))
            }
            add(DraftStep(null, ""))
        }
    }
    var dueDate by remember(editingTask) { mutableStateOf(editingTask?.task?.dueDate ?: DateUtils.today()) }
    var priority by remember(editingTask, initialSubject) {
        mutableStateOf(editingTask?.task?.priority ?: initialSubject?.defaultPriority ?: Priority.MEDIUM)
    }
    var priorityManuallyOverridden by remember(editingTask) { mutableStateOf(editingTask != null) }
    var notes by remember(editingTask) { mutableStateOf(editingTask?.task?.notes ?: "") }
    var previewNotes by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val today = remember { DateUtils.today() }
    val tomorrow = remember { DateUtils.tomorrow() }
    val nextWeek = remember { DateUtils.plusDays(today, 7) }

    LaunchedEffect(editingTask) {
        if (editingTask == null) {
            runCatching { titleFocusRequester.requestFocus() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (editingTask == null) "Quick capture" else "Edit task",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            errorMessage = "Please enter a title"
                            return@Button
                        }
                        if (selectedSubjectId.isEmpty()) {
                            errorMessage = "Please select a subject"
                            return@Button
                        }
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            editingTask?.task?.id,
                            selectedSubjectId,
                            title.trim().take(30),
                            dueDate,
                            priority,
                            notes,
                            draftSteps.map { it.existingId to it.text },
                            editingTask?.task?.completedAt,
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_task_button"),
                ) {
                    Text("Save")
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // 1. TITLE (Required, max 30 chars, auto-focused for zero-friction capture)
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 30) { title = it; errorMessage = null } },
                label = { Text("Title *") },
                placeholder = { Text("e.g., Linear Algebra problem set") },
                singleLine = true,
                supportingText = { Text("${title.length}/30") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester)
                    .testTag("task_title_input"),
            )

            // 2. SUBJECT (Required, preselected to last used subject)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Subject *",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { subj ->
                        val color = parseHexColor(subj.color)
                        val selected = subj.id == selectedSubjectId
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSubjectId = subj.id
                                if (!priorityManuallyOverridden) {
                                    priority = subj.defaultPriority
                                }
                            },
                            label = { Text(subj.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color.copy(alpha = 0.16f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = color,
                                selectedBorderWidth = 1.5.dp,
                            ),
                            modifier = Modifier.testTag("subject_chip_${subj.id}"),
                        )
                    }
                }
            }

            // 3. STEP CHAIN (Optional, 0..N steps, max 50 chars each, auto-appends empty field)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Step chain (optional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                draftSteps.forEachIndexed { idx, step ->
                    val isTrailingEmpty = idx == draftSteps.lastIndex && step.text.isEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = step.text,
                            onValueChange = { incoming ->
                                val clipped = incoming.take(50)
                                draftSteps[idx] = step.copy(text = clipped)
                                if (idx == draftSteps.lastIndex && clipped.isNotEmpty()) {
                                    draftSteps.add(DraftStep(null, ""))
                                }
                            },
                            placeholder = {
                                Text(if (idx == 0) "Step 1…" else "Next step…")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("task_step_input_$idx"),
                        )
                        if (!isTrailingEmpty && draftSteps.size > 1) {
                            IconButton(
                                onClick = { draftSteps.removeAt(idx) },
                                modifier = Modifier.testTag("remove_step_$idx"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove step ${idx + 1}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 4. DUE DATE (Required: Quick chips + Full Calendar Date Picker)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Due date *",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = DateUtils.formatShortDate(dueDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = dueDate == today,
                        onClick = { dueDate = today },
                        label = { Text("Today") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("due_chip_today"),
                    )
                    FilterChip(
                        selected = dueDate == tomorrow,
                        onClick = { dueDate = tomorrow },
                        label = { Text("Tomorrow") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("due_chip_tomorrow"),
                    )
                    FilterChip(
                        selected = dueDate == nextWeek,
                        onClick = { dueDate = nextWeek },
                        label = { Text("+1 week") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("due_chip_next_week"),
                    )
                    FilterChip(
                        selected = dueDate != today && dueDate != tomorrow && dueDate != nextWeek,
                        onClick = { showDatePicker = true },
                        label = { Text("Pick date") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("due_chip_calendar"),
                    )
                }
            }

            // 5. PRIORITY (Optional override — defaults from selected Subject)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (priorityManuallyOverridden) "Priority (custom)" else "Priority (from subject)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Priority.entries.forEach { level ->
                        val selected = priority == level
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                priority = level
                                priorityManuallyOverridden = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("priority_option_${level.name.lowercase()}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = if (selected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                PriorityTrafficDots(priority = level)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = level.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // 6. NOTES (Optional Markdown + formatting bar + preview toggle)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Notes (Markdown)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                        onClick = { previewNotes = !previewNotes },
                        modifier = Modifier.testTag("task_notes_preview_toggle"),
                    ) {
                        Icon(
                            imageVector = if (previewNotes) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (previewNotes) "Edit notes" else "Preview Markdown",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (previewNotes) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RenderedMarkdownText(
                            markdown = notes.ifBlank { "*No notes yet*" },
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    MarkdownFormattingBar(
                        onInsert = { token ->
                            notes = MarkdownParser.applyFormattingSnippet(notes, token)
                        },
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Write instructions, links, or **Markdown** notes…") },
                        minLines = 3,
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_notes_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoDateToUtcPickerMillis(dueDate),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDate = DateUtils.utcPickerMillisToIsoDate(millis)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
