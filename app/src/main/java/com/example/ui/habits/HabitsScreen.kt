package com.example.ui.habits

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.HabitBranch
import com.example.data.model.HabitCardItem
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitStatus
import com.example.ui.PulsoUiState
import com.example.ui.components.ExpressiveSegmentedBar
import com.example.ui.components.PulsoEmptyState
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPulsoColors

@Composable
fun HabitsScreen(
    uiState: PulsoUiState,
    pendingBranchSelection: Map<String, HabitBranch>,
    onSelectDate: (String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onOpenProfilesManager: () -> Unit,
    onSortByTime: () -> Unit,
    onOpenAppearance: () -> Unit,
    onCreateHabit: () -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onToggleStatus: (habitId: String, status: HabitStatus) -> Unit,
    onSelectBranch: (habitId: String, branch: HabitBranch) -> Unit,
    onSelectObstacle: (habitId: String, obstacle: HabitObstacle) -> Unit,
    onReorderHabits: (List<String>) -> Unit,
    onMoveHabitByOffset: (habitId: String, delta: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var profileMenuExpanded by remember { mutableStateOf(false) }

    val orderedItems = remember { mutableStateListOf<HabitCardItem>() }
    var draggingHabitId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableMapOf<String, Int>() }

    LaunchedEffect(uiState.activeProfileHabits, draggingHabitId) {
        if (draggingHabitId == null) {
            orderedItems.clear()
            orderedItems.addAll(uiState.activeProfileHabits)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateHabit()
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New habit") },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_habit_fab"),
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
                    text = "Habits",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSortByTime()
                        },
                        modifier = Modifier.testTag("sort_habits_by_time"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = "Sort habits by trigger time",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenAppearance,
                        modifier = Modifier.testTag("habits_appearance_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Appearance and backup settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Discreet Weekly Profile Selector (48.dp target) + Calm Daily Rhythm Indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box {
                    Surface(
                        onClick = { profileMenuExpanded = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_selector_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = uiState.activeProfile?.name ?: "Profile",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = "Switch weekly profile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = profileMenuExpanded,
                        onDismissRequest = { profileMenuExpanded = false },
                    ) {
                        uiState.profiles.forEach { profile ->
                            val count = uiState.profileHabitCounts[profile.id] ?: 0
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${profile.name} ($count)",
                                        fontWeight = if (profile.id == uiState.activeProfile?.id) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                    )
                                },
                                onClick = {
                                    profileMenuExpanded = false
                                    onSelectProfile(profile.id)
                                },
                                modifier = Modifier.testTag("switch_profile_${profile.id}"),
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Manage profiles…") },
                            leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            onClick = {
                                profileMenuExpanded = false
                                onOpenProfilesManager()
                            },
                            modifier = Modifier.testTag("manage_profiles_menu"),
                        )
                    }
                }

                // Compact daily rhythm counter
                if (orderedItems.isNotEmpty()) {
                    val total = orderedItems.size
                    val logged = uiState.activeProfileLoggedCount
                    Text(
                        text = "$logged / $total logged",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Today / Yesterday Logging Window Switcher
            ExpressiveSegmentedBar(
                options = listOf("Today", "Yesterday"),
                selectedIndex = if (uiState.selectedHabitDate == uiState.yesterday) 1 else 0,
                onSelect = { idx ->
                    onSelectDate(if (idx == 0) uiState.today else uiState.yesterday)
                },
                testTagPrefix = "habits_day_toggle",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )

            // Slim Animated Daily Rhythm Progress Line
            if (orderedItems.isNotEmpty()) {
                val targetProgress = uiState.activeProfileLoggedCount.toFloat() / orderedItems.size.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                    label = "habit_daily_progress",
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = LocalPulsoColors.current.statusFull,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                )
            }

            if (orderedItems.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    PulsoEmptyState(
                        icon = Icons.Rounded.SelfImprovement,
                        title = "Build a realistic routine",
                        subtitle = "Create a habit with a full target, a low-energy minimum floor, and optional A/B branching.",
                        actionLabel = "Create habit",
                        onAction = onCreateHabit,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(
                        items = orderedItems,
                        key = { _, item -> item.habit.id },
                        contentType = { _, _ -> "habit_card" },
                    ) { index, item ->
                        val isDragging = draggingHabitId == item.habit.id
                        val branchKey = "${item.habit.id}|${uiState.selectedHabitDate}"
                        val currentBranch = item.logForSelectedDate?.branch
                            ?: pendingBranchSelection[branchKey]
                            ?: HabitBranch.A

                        HabitCompactCard(
                            item = item,
                            canMoveUp = index > 0,
                            canMoveDown = index < orderedItems.lastIndex,
                            activeBranch = currentBranch,
                            isDragging = isDragging,
                            dragTranslationY = if (isDragging) dragOffsetY else 0f,
                            onMeasuredHeight = { h -> itemHeights[item.habit.id] = h },
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                draggingHabitId = item.habit.id
                                dragOffsetY = 0f
                            },
                            onDragDelta = { deltaY ->
                                dragOffsetY += deltaY
                                val currentIdx = orderedItems.indexOfFirst { it.habit.id == item.habit.id }
                                if (currentIdx != -1) {
                                    val rowHeight = (itemHeights[item.habit.id] ?: 180).coerceAtLeast(100)
                                    val threshold = rowHeight * 0.6f
                                    if (dragOffsetY > threshold && currentIdx < orderedItems.lastIndex) {
                                        val moved = orderedItems.removeAt(currentIdx)
                                        orderedItems.add(currentIdx + 1, moved)
                                        dragOffsetY -= rowHeight
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                        val moved = orderedItems.removeAt(currentIdx)
                                        orderedItems.add(currentIdx - 1, moved)
                                        dragOffsetY += rowHeight
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                val newOrder = orderedItems.map { it.habit.id }
                                draggingHabitId = null
                                dragOffsetY = 0f
                                onReorderHabits(newOrder)
                            },
                            onMoveUp = { onMoveHabitByOffset(item.habit.id, -1) },
                            onMoveDown = { onMoveHabitByOffset(item.habit.id, 1) },
                            onOpenDetail = { onOpenHabitDetail(item.habit.id) },
                            onToggleStatus = { status ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStatus(item.habit.id, status)
                            },
                            onSelectBranch = { branch ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectBranch(item.habit.id, branch)
                            },
                            onSelectObstacle = { obstacle ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectObstacle(item.habit.id, obstacle)
                            },
                            modifier = if (isDragging) {
                                Modifier
                            } else {
                                Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitCompactCard(
    item: HabitCardItem,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    activeBranch: HabitBranch,
    isDragging: Boolean,
    dragTranslationY: Float,
    onMeasuredHeight: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleStatus: (HabitStatus) -> Unit,
    onSelectBranch: (HabitBranch) -> Unit,
    onSelectObstacle: (HabitObstacle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalPulsoColors.current
    val log = item.logForSelectedDate
    val habit = item.habit

    val triggerLine = remember(habit.timeTrigger, habit.eventTrigger) {
        listOfNotNull(
            habit.timeTrigger?.takeIf { it.isNotBlank() },
            habit.eventTrigger?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }

    val targetBorder = when (log?.status) {
        HabitStatus.FULL -> ext.statusFull.copy(alpha = 0.7f)
        HabitStatus.MIN -> ext.statusMin.copy(alpha = 0.7f)
        HabitStatus.NO -> ext.statusNo.copy(alpha = 0.7f)
        HabitStatus.PAUSE -> ext.statusPause.copy(alpha = 0.7f)
        null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "habit_border_${habit.id}",
    )

    val accessibilityMoveActions = remember(canMoveUp, canMoveDown, habit.title) {
        buildList {
            if (canMoveUp) {
                add(CustomAccessibilityAction("Move ${habit.title} up") { onMoveUp(); true })
            }
            if (canMoveDown) {
                add(CustomAccessibilityAction("Move ${habit.title} down") { onMoveDown(); true })
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { onMeasuredHeight(it.height) }
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragging) 1.015f else 1f
                scaleY = if (isDragging) 1.015f else 1f
            }
            .semantics {
                if (accessibilityMoveActions.isNotEmpty()) {
                    customActions = accessibilityMoveActions
                }
            }
            .testTag("habit_card_${habit.id}"),
        shape = RoundedCornerShape(24.dp),
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(if (log != null || isDragging) 1.5.dp else 1.dp, animatedBorder),
        shadowElevation = if (isDragging) 8.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Dedicated Drag Handle (48.dp target, separated from status/detail zones)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .pointerInput(habit.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.y)
                                },
                            )
                        }
                        .testTag("habit_drag_handle_${habit.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder ${habit.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Tappable Body -> Opens Habit Detail
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Open habit details",
                            onClick = onOpenDetail,
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("habit_body_${habit.id}"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (triggerLine.isNotEmpty()) {
                        Text(
                            text = triggerLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Full: ${habit.fullGoal} · Min: ${habit.minGoal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = "${item.consistencyPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }

            // Optional A/B Context Branch (Hard cap 2 options, A defaulted, 48.dp touch target)
            if (habit.hasBranch && !habit.branchALabel.isNullOrBlank() && !habit.branchBLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BranchPill(
                        prefix = "A",
                        label = habit.branchALabel,
                        selected = activeBranch == HabitBranch.A,
                        onClick = { onSelectBranch(HabitBranch.A) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_branch_a_${habit.id}"),
                    )
                    BranchPill(
                        prefix = "B",
                        label = habit.branchBLabel,
                        selected = activeBranch == HabitBranch.B,
                        onClick = { onSelectBranch(HabitBranch.B) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("habit_branch_b_${habit.id}"),
                    )
                }
            }

            // 4 Status Logging Pills (Full / Min / No / Pause) — smooth animated colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusActionChip(
                    label = "Full",
                    selected = log?.status == HabitStatus.FULL,
                    activeColor = ext.statusFull,
                    activeContainer = ext.statusFullContainer,
                    onClick = { onToggleStatus(HabitStatus.FULL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_status_full_${habit.id}"),
                )
                StatusActionChip(
                    label = "Min",
                    selected = log?.status == HabitStatus.MIN,
                    activeColor = ext.statusMin,
                    activeContainer = ext.statusMinContainer,
                    onClick = { onToggleStatus(HabitStatus.MIN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_status_min_${habit.id}"),
                )
                StatusActionChip(
                    label = "No",
                    selected = log?.status == HabitStatus.NO,
                    activeColor = ext.statusNo,
                    activeContainer = ext.statusNoContainer,
                    onClick = { onToggleStatus(HabitStatus.NO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_status_no_${habit.id}"),
                )
                StatusActionChip(
                    label = "Pause",
                    selected = log?.status == HabitStatus.PAUSE,
                    activeColor = ext.statusPause,
                    activeContainer = ext.statusPauseContainer,
                    onClick = { onToggleStatus(HabitStatus.PAUSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("habit_status_pause_${habit.id}"),
                )
            }

            // Optional Obstacle Chips revealed when status == NO
            AnimatedVisibility(
                visible = log?.status == HabitStatus.NO,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Why:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HabitObstacle.entries.forEach { obstacle ->
                        FilterChip(
                            selected = log?.obstacle == obstacle,
                            onClick = { onSelectObstacle(obstacle) },
                            label = { Text(obstacle.label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("habit_obstacle_${obstacle.name.lowercase()}_${habit.id}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchPill(
    prefix: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        },
        label = "branch_bg_$prefix",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = prefix,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusActionChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) activeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "status_bg_$label",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(15.dp),
        color = bg,
        border = if (selected) BorderStroke(1.5.dp, activeColor) else null,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
