package com.example.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.HabitProfileEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesManagerSheet(
    profiles: List<HabitProfileEntity>,
    activeProfileId: String?,
    profileHabitCounts: Map<String, Int>,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (name: String, note: String?, onResult: (Result<*>) -> Unit) -> Unit,
    onRenameProfile: (id: String, name: String, note: String?, onResult: (Result<*>) -> Unit) -> Unit,
    onDeleteProfile: (id: String, onResult: (Result<*>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingProfile by remember { mutableStateOf<HabitProfileEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var feedbackError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly profiles",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Each profile keeps its own habit order without changing past logs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_profile_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create profile")
                }
            }

            if (feedbackError != null) {
                Text(
                    text = feedbackError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            profiles.forEach { profile ->
                val isActive = profile.id == activeProfileId
                val habitCount = profileHabitCounts[profile.id] ?: 0
                Surface(
                    onClick = { onSelectProfile(profile.id) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isActive) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_row_${profile.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active profile",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 10.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            val subtitle = listOfNotNull(
                                "$habitCount ${if (habitCount == 1) "habit" else "habits"}",
                                profile.note?.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { editingProfile = profile }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename ${profile.name}")
                        }
                        if (profiles.size > 1) {
                            IconButton(
                                onClick = {
                                    onDeleteProfile(profile.id) { res ->
                                        res.onFailure { feedbackError = it.message }
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${profile.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreateDialog) {
        ProfileNameDialog(
            title = "New weekly profile",
            initialName = "",
            initialNote = "",
            onConfirm = { name, note, setErr ->
                onCreateProfile(name, note) { res ->
                    res.onSuccess { showCreateDialog = false }
                        .onFailure { setErr(it.message ?: "Error") }
                }
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    val toEdit = editingProfile
    if (toEdit != null) {
        ProfileNameDialog(
            title = "Rename profile",
            initialName = toEdit.name,
            initialNote = toEdit.note.orEmpty(),
            onConfirm = { name, note, setErr ->
                onRenameProfile(toEdit.id, name, note) { res ->
                    res.onSuccess { editingProfile = null }
                        .onFailure { setErr(it.message ?: "Error") }
                }
            },
            onDismiss = { editingProfile = null },
        )
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    initialName: String,
    initialNote: String,
    onConfirm: (name: String, note: String?, setError: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var note by remember { mutableStateOf(initialNote) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) { name = it; error = null } },
                    label = { Text("Profile name *") },
                    placeholder = { Text("e.g., Exams, Travel") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Short context note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, note, { error = it }) },
                modifier = Modifier.testTag("confirm_profile_dialog"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
