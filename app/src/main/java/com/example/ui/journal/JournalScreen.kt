package com.example.ui.journal

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.MoodScale
import com.example.ui.PulsoUiState
import com.example.ui.components.ExpressiveSegmentedBar
import com.example.ui.components.MarkdownFormattingBar
import com.example.ui.components.PulsoEmptyState
import com.example.ui.components.RenderedMarkdownText
import com.example.util.DateUtils
import com.example.util.MarkdownParser
import com.example.util.PhotoStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun JournalScreen(
    uiState: PulsoUiState,
    onSelectDate: (String) -> Unit,
    onSaveEntry: (
        date: String,
        title: String,
        mood: Int,
        note: String,
        photoPath: String?,
        showToast: Boolean,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onAddPostscript: (date: String, text: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDeletePostscript: (String) -> Unit,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSubView by rememberSaveable { mutableIntStateOf(0) } // 0 = Entry, 1 = Calendar
    var fullscreenPhotoPath by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Calm Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Journal",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "${uiState.totalJournalDaysLogged} days reflected",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.selectedJournalDate != uiState.today) {
                    TextButton(
                        onClick = { onSelectDate(uiState.today) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("journal_jump_today"),
                    ) {
                        Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Today")
                    }
                }
                IconButton(
                    onClick = onOpenAppearance,
                    modifier = Modifier.testTag("journal_appearance_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = "Appearance and backup settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        ExpressiveSegmentedBar(
            options = listOf("Entry", "Calendar"),
            selectedIndex = selectedSubView,
            onSelect = { selectedSubView = it },
            testTagPrefix = "journal_subview",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        AnimatedContent(
            targetState = selectedSubView,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "journal_subview_anim",
        ) { view ->
            if (view == 0) {
                val date = uiState.selectedJournalDate
                JournalEntryView(
                    date = date,
                    today = uiState.today,
                    entry = uiState.journalEntriesByDate[date],
                    postscripts = uiState.postscriptsByDate[date].orEmpty(),
                    onSelectDate = onSelectDate,
                    onSaveEntry = onSaveEntry,
                    onAddPostscript = onAddPostscript,
                    onDeletePostscript = onDeletePostscript,
                    onInspectPhoto = { path -> fullscreenPhotoPath = path },
                )
            } else {
                JournalCalendarView(
                    selectedDate = uiState.selectedJournalDate,
                    today = uiState.today,
                    entriesByDate = uiState.journalEntriesByDate,
                    postscriptsByDate = uiState.postscriptsByDate,
                    onPickDate = { picked ->
                        onSelectDate(picked)
                        selectedSubView = 0
                    },
                )
            }
        }
    }

    // Full-screen Photo Lightbox Viewer
    val photoToView = fullscreenPhotoPath
    if (photoToView != null) {
        Dialog(
            onDismissRequest = { fullscreenPhotoPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { fullscreenPhotoPath = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = File(photoToView),
                    contentDescription = "Full-screen journal photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
                IconButton(
                    onClick = { fullscreenPhotoPath = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close photo viewer",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalEntryView(
    date: String,
    today: String,
    entry: JournalEntryEntity?,
    postscripts: List<JournalPostscriptEntity>,
    onSelectDate: (String) -> Unit,
    onSaveEntry: (String, String, Int, String, String?, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onAddPostscript: (String, String, (Result<Unit>) -> Unit) -> Unit,
    onDeletePostscript: (String) -> Unit,
    onInspectPhoto: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isEditable = DateUtils.isEditableJournalDate(date, today)
    val isFuture = date > today

    var title by remember(date) { mutableStateOf(entry?.title ?: "") }
    var mood by remember(date) { mutableIntStateOf(entry?.mood ?: 3) }
    var note by remember(date) { mutableStateOf(entry?.note ?: "") }
    var photoPath by remember(date) { mutableStateOf(entry?.photoPath) }
    var previewMarkdown by remember(date) { mutableStateOf(false) }
    var entryError by remember(date) { mutableStateOf<String?>(null) }
    var postscriptInput by remember(date) { mutableStateOf("") }

    // Synchronize if DB loads asynchronously after switching dates
    LaunchedEffect(date, entry?.date) {
        if (entry != null && title.isEmpty() && note.isEmpty() && photoPath == null) {
            title = entry.title
            mood = entry.mood
            note = entry.note
            photoPath = entry.photoPath
        }
    }

    val isDirty = remember(entry, title, mood, note, photoPath) {
        val trimmedTitle = title.trim()
        if (entry == null) {
            trimmedTitle.isNotEmpty() || note.isNotBlank() || photoPath != null
        } else {
            trimmedTitle != entry.title || mood != entry.mood || note != entry.note || photoPath != entry.photoPath
        }
    }

    // Seamless debounced auto-save when editable and valid title exists
    LaunchedEffect(date, title, mood, note, photoPath, isEditable) {
        if (isEditable && !isFuture && isDirty && title.trim().isNotEmpty()) {
            delay(850L)
            onSaveEntry(date, title, mood, note, photoPath, false) {}
        }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = PhotoStorage.saveCompressedPhoto(context, uri, date)
                if (savedPath != null) {
                    photoPath = savedPath
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Date Navigation Header
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { onSelectDate(DateUtils.plusDays(date, -1)) },
                    modifier = Modifier.testTag("journal_prev_day"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = DateUtils.formatFullDate(date),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val badge = when {
                        date == today -> "Today · Editable"
                        date == DateUtils.plusDays(today, -1) -> "Yesterday · Editable"
                        else -> "Historical · Read-only"
                    }
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isEditable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = {
                        val next = DateUtils.plusDays(date, 1)
                        if (next <= today) onSelectDate(next)
                    },
                    enabled = date < today,
                    modifier = Modifier.testTag("journal_next_day"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                }
            }
        }

        if (!isEditable || isFuture) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("journal_locked_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Main entry is locked for older dates. You can still append timestamped postscripts below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (entry != null) {
                val moodInfo = MoodScale.of(entry.mood)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(text = moodInfo.emoji, fontSize = 30.sp)
                            Column {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Mood: ${moodInfo.label} (${entry.mood}/5)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (!entry.photoPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(entry.photoPath),
                                contentDescription = "Daily journal photo, tap to expand",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onInspectPhoto(entry.photoPath) },
                            )
                        }
                        if (entry.note.isNotBlank()) {
                            RenderedMarkdownText(markdown = entry.note)
                        }
                    }
                }
            } else {
                PulsoEmptyState(
                    icon = Icons.Rounded.MenuBook,
                    title = "No main entry on this day",
                    subtitle = "Older dates are read-only, but you can still add a timestamped postscript below.",
                )
            }
        } else {
            // Editable Entry Form (Today & Yesterday only) with auto-save feedback
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "How did today feel?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entry != null && !isDirty) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        } else if (isDirty) {
                            Text(
                                text = if (title.trim().isNotEmpty()) "Auto-saving…" else "Add headline to save",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MoodScale.all.forEach { info ->
                            val isSelected = mood == info.value
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "mood_bg_${info.value}",
                            )
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    mood = info.value
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 62.dp)
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = "Mood ${info.value} of 5: ${info.label}"
                                    }
                                    .testTag("journal_mood_${info.value}"),
                                shape = RoundedCornerShape(18.dp),
                                color = bg,
                                border = if (isSelected) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                },
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(text = info.emoji, fontSize = 21.sp)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = info.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 30) { title = it; entryError = null } },
                        label = { Text("Headline *") },
                        placeholder = { Text("One line capturing today…") },
                        singleLine = true,
                        supportingText = { Text("${title.length}/30") },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("journal_title_input"),
                    )

                    // Single Daily Photo (tap to view full-screen)
                    if (!photoPath.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AsyncImage(
                                model = File(photoPath!!),
                                contentDescription = "Selected daily photo, tap to expand",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onInspectPhoto(photoPath!!) },
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Change photo")
                                }
                                TextButton(
                                    onClick = { photoPath = null },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("journal_add_photo_button"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add daily photo (1 per day)")
                        }
                    }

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
                            onClick = { previewMarkdown = !previewMarkdown },
                            modifier = Modifier.testTag("journal_preview_toggle"),
                        ) {
                            Icon(
                                imageVector = if (previewMarkdown) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (previewMarkdown) "Edit notes" else "Preview Markdown",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (previewMarkdown) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RenderedMarkdownText(
                                markdown = note.ifBlank { "*Nothing written yet*" },
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        MarkdownFormattingBar(
                            onInsert = { token ->
                                note = MarkdownParser.applyFormattingSnippet(note, token)
                            },
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            placeholder = { Text("Reflect freely with **Markdown**…") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journal_note_input"),
                        )
                    }

                    if (entryError != null) {
                        Text(
                            text = entryError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveEntry(date, title, mood, note, photoPath, true) { res ->
                                res.onFailure { entryError = it.message }
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_journal_entry_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save entry")
                    }
                }
            }
        }

        // POSTSCRIPTS (1-to-N) — Always open on every date
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Postscripts (${postscripts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Always open",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                if (postscripts.isEmpty()) {
                    Text(
                        text = "Add a future reflection or update to this date anytime. Each postscript keeps its real creation timestamp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    postscripts.forEach { ps ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ps.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Added ${DateUtils.formatTimestamp(ps.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeletePostscript(ps.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete postscript",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = postscriptInput,
                        onValueChange = { postscriptInput = it },
                        placeholder = { Text("Add a postscript…") },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("postscript_input"),
                    )
                    IconButton(
                        onClick = {
                            if (postscriptInput.isNotBlank()) {
                                val textToSave = postscriptInput
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddPostscript(date, textToSave) { res ->
                                    res.onSuccess { postscriptInput = "" }
                                }
                            }
                        },
                        modifier = Modifier.testTag("add_postscript_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Add postscript",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun JournalCalendarView(
    selectedDate: String,
    today: String,
    entriesByDate: Map<String, JournalEntryEntity>,
    postscriptsByDate: Map<String, List<JournalPostscriptEntity>>,
    onPickDate: (String) -> Unit,
) {
    val initialYm = remember(selectedDate) { DateUtils.yearMonthOf(selectedDate) }
    var currentYear by remember { mutableIntStateOf(initialYm.first) }
    var currentMonth by remember { mutableIntStateOf(initialYm.second) }
    var displayMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Mood, 1 = Photo
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val gridCells = remember(currentYear, currentMonth) {
        DateUtils.monthGridDates(currentYear, currentMonth)
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val matchingDates = remember(normalizedQuery, entriesByDate, postscriptsByDate) {
        if (normalizedQuery.isEmpty()) {
            emptyList()
        } else {
            val allDates = (entriesByDate.keys + postscriptsByDate.keys).sortedDescending()
            allDates.filter { d ->
                val e = entriesByDate[d]
                val psList = postscriptsByDate[d].orEmpty()
                (e != null && (e.title.lowercase().contains(normalizedQuery) || e.note.lowercase().contains(normalizedQuery))) ||
                    psList.any { it.text.lowercase().contains(normalizedQuery) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Search across Journal entries & Postscripts
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search entries & postscripts…") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear journal search")
                    }
                }
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("journal_search_input"),
        )

        if (normalizedQuery.isNotEmpty()) {
            if (matchingDates.isEmpty()) {
                Text(
                    text = "No matching entries or postscripts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                matchingDates.forEach { d ->
                    val entry = entriesByDate[d]
                    val psCount = postscriptsByDate[d].orEmpty().size
                    Surface(
                        onClick = { onPickDate(d) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = entry?.let { MoodScale.of(it.mood).emoji } ?: "📝",
                                fontSize = 22.sp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry?.title ?: DateUtils.formatFullDate(d),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${DateUtils.formatShortDate(d)} · $psCount postscripts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Display Mode Switcher (48.dp touch target)
            ExpressiveSegmentedBar(
                options = listOf("Mood", "Photo"),
                selectedIndex = displayMode,
                onSelect = { displayMode = it },
                testTagPrefix = "journal_cal_mode",
            )

            // Month Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = {
                        val (y, m) = DateUtils.shiftMonth(currentYear, currentMonth, -1)
                        currentYear = y
                        currentMonth = m
                    },
                    modifier = Modifier.testTag("journal_cal_prev_month"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                    text = DateUtils.formatMonthYear(currentYear, currentMonth),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = {
                        val (y, m) = DateUtils.shiftMonth(currentYear, currentMonth, 1)
                        currentYear = y
                        currentMonth = m
                    },
                    modifier = Modifier.testTag("journal_cal_next_month"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { dow ->
                    Text(
                        text = dow,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            gridCells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    week.forEach { cellDate ->
                        if (cellDate == null) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.92f))
                        } else {
                            val entry = entriesByDate[cellDate]
                            val hasPostscripts = postscriptsByDate[cellDate].orEmpty().isNotEmpty()
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                                            entry != null -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                    )
                                    .border(
                                        width = if (isToday) 1.5.dp else 0.5.dp,
                                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable(role = Role.Button) { onPickDate(cellDate) }
                                    .semantics {
                                        contentDescription = buildString {
                                            append(DateUtils.formatFullDate(cellDate))
                                            if (entry != null) append(", ${entry.title}, mood ${entry.mood} of 5")
                                            if (hasPostscripts) append(", has postscripts")
                                        }
                                        selected = isSelected
                                    }
                                    .testTag("journal_cal_cell_$cellDate"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (displayMode == 1 && !entry?.photoPath.isNullOrBlank()) {
                                    AsyncImage(
                                        model = File(entry!!.photoPath!!),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = DateUtils.dayNumberOf(cellDate),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = DateUtils.dayNumberOf(cellDate),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                        if (entry != null) {
                                            Text(
                                                text = MoodScale.of(entry.mood).emoji,
                                                fontSize = 14.sp,
                                            )
                                        }
                                    }
                                }

                                if (hasPostscripts) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                    Text(
                        text = "Has postscripts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Tap any day to open entry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
