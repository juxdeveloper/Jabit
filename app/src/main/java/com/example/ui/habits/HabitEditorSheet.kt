package com.example.ui.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.HabitEntity
import com.example.data.model.HabitProfileEntity
import java.util.Locale

private val EventTriggerSuggestions = listOf(
    "On waking up",
    "After breakfast",
    "When arriving home",
    "When opening laptop",
    "After dinner",
    "Before bed",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    profiles: List<HabitProfileEntity>,
    activeProfileId: String?,
    editingHabit: HabitEntity?,
    initialAssignedProfileIds: Set<String>,
    onSave: (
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
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingHabit) { mutableStateOf(editingHabit?.title ?: "") }
    var fullGoal by remember(editingHabit) { mutableStateOf(editingHabit?.fullGoal ?: "") }
    var minGoal by remember(editingHabit) { mutableStateOf(editingHabit?.minGoal ?: "") }
    var timeTrigger by remember(editingHabit) { mutableStateOf(editingHabit?.timeTrigger ?: "") }
    var eventTrigger by remember(editingHabit) { mutableStateOf(editingHabit?.eventTrigger ?: "") }
    var hasBranch by remember(editingHabit) { mutableStateOf(editingHabit?.hasBranch ?: false) }
    var branchA by remember(editingHabit) { mutableStateOf(editingHabit?.branchALabel ?: "") }
    var branchB by remember(editingHabit) { mutableStateOf(editingHabit?.branchBLabel ?: "") }
    var description by remember(editingHabit) { mutableStateOf(editingHabit?.description ?: "") }
    var reward by remember(editingHabit) { mutableStateOf(editingHabit?.reward ?: "") }
    var selectedProfileIds by remember(editingHabit, activeProfileId) {
        val defaultSet = when {
            initialAssignedProfileIds.isNotEmpty() -> initialAssignedProfileIds
            activeProfileId != null -> setOf(activeProfileId)
            profiles.isNotEmpty() -> setOf(profiles.first().id)
            else -> emptySet()
        }
        mutableStateOf(defaultSet)
    }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingHabit == null) "New habit" else "Edit habit",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Button(
                    onClick = {
                        onSave(
                            editingHabit?.id,
                            title,
                            description,
                            timeTrigger,
                            eventTrigger,
                            fullGoal,
                            minGoal,
                            hasBranch,
                            branchA,
                            branchB,
                            reward,
                            selectedProfileIds,
                        ) { res ->
                            res.onSuccess { onDismiss() }
                                .onFailure { errorMessage = it.message }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("save_habit_button"),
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

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 30) { title = it; errorMessage = null } },
                label = { Text("Title *") },
                placeholder = { Text("e.g., Deep study session") },
                singleLine = true,
                supportingText = { Text("${title.length}/30") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input"),
            )

            OutlinedTextField(
                value = fullGoal,
                onValueChange = { fullGoal = it; errorMessage = null },
                label = { Text("Full goal *") },
                placeholder = { Text("e.g., 45 min focused work") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_full_goal_input"),
            )

            OutlinedTextField(
                value = minGoal,
                onValueChange = { minGoal = it; errorMessage = null },
                label = { Text("Minimum goal (low-energy floor) *") },
                placeholder = { Text("e.g., 10 min quick review") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_min_goal_input"),
            )

            // Dual Independent Triggers
            Text(
                text = "Triggers (optional)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("habit_time_picker_button"),
                ) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (timeTrigger.isBlank()) "Set clock time" else timeTrigger)
                }
                if (timeTrigger.isNotBlank()) {
                    IconButton(onClick = { timeTrigger = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear time trigger")
                    }
                }
            }

            OutlinedTextField(
                value = eventTrigger,
                onValueChange = { eventTrigger = it },
                label = { Text("Context / event cue") },
                placeholder = { Text("e.g., On waking up") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_event_trigger_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                EventTriggerSuggestions.forEach { cue ->
                    SuggestionChip(
                        onClick = { eventTrigger = cue },
                        label = { Text(cue, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }

            // Optional A/B Context Branching (max 2 options)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "A / B context branch",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Two alternative routes for this slot (A defaults)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = hasBranch,
                            onCheckedChange = { hasBranch = it },
                            modifier = Modifier.testTag("habit_branch_switch"),
                        )
                    }
                    AnimatedVisibility(visible = hasBranch) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = branchA,
                                onValueChange = { branchA = it },
                                label = { Text("Option A (default) *") },
                                placeholder = { Text("e.g., Gym workout") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("habit_branch_a_input"),
                            )
                            OutlinedTextField(
                                value = branchB,
                                onValueChange = { branchB = it },
                                label = { Text("Option B (alternative) *") },
                                placeholder = { Text("e.g., Home mobility") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("habit_branch_b_input"),
                            )
                        }
                    }
                }
            }

            // Assigned Weekly Profiles
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Assigned weekly profiles *",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    profiles.forEach { profile ->
                        val selected = profile.id in selectedProfileIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedProfileIds = if (selected) {
                                    selectedProfileIds - profile.id
                                } else {
                                    selectedProfileIds + profile.id
                                }
                            },
                            label = { Text(profile.name) },
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
            }

            // Motivation fields (Hidden on daily card, visible in Detail/Edit only)
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Purpose / Why (detail view only)") },
                placeholder = { Text("Why this habit matters to you long-term…") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_description_input"),
            )

            OutlinedTextField(
                value = reward,
                onValueChange = { reward = it },
                label = { Text("Post-habit reward (detail view only)") },
                placeholder = { Text("e.g., Espresso & 5 min sunlight") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_reward_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTimePicker) {
        val parts = timeTrigger.split(":")
        val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val timeState = rememberTimePickerState(
            initialHour = initHour,
            initialMinute = initMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Trigger time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeTrigger = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
