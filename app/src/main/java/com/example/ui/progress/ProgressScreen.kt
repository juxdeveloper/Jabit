package com.example.ui.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import com.example.data.model.ConsolidatedDaySummary
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitStatus
import com.example.data.model.MoodScale
import com.example.data.model.MoodTrendPoint
import com.example.ui.PulsoUiState
import com.example.ui.components.ExpressiveSegmentedBar
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPulsoColors
import com.example.ui.theme.contrastContentColorFor
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils
import java.io.File

@Composable
fun ProgressScreen(
    uiState: PulsoUiState,
    onSelectDate: (String) -> Unit,
    onOpenDayInJournal: (String) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
    onOpenHabitDetail: (String) -> Unit,
    onInspectFolder: (String) -> Unit,
    onOpenAppearance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSubView by rememberSaveable { mutableIntStateOf(0) } // 0 = Timeline, 1 = Metrics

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
                    text = "Progress",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Tasks · Habits · Journal unified",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectedSubView == 0 && uiState.selectedProgressDate != uiState.today) {
                    TextButton(
                        onClick = { onSelectDate(uiState.today) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("progress_jump_today"),
                    ) {
                        Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Today")
                    }
                }
                IconButton(
                    onClick = onOpenAppearance,
                    modifier = Modifier.testTag("progress_appearance_button"),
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
            options = listOf("Timeline", "Metrics"),
            selectedIndex = selectedSubView,
            onSelect = { selectedSubView = it },
            testTagPrefix = "progress_subview",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        AnimatedContent(
            targetState = selectedSubView,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "progress_subview_anim",
        ) { view ->
            if (view == 0) {
                TimelineSubView(
                    uiState = uiState,
                    onSelectDate = onSelectDate,
                    onOpenDayInJournal = onOpenDayInJournal,
                    onOpenTaskDetail = onOpenTaskDetail,
                )
            } else {
                MetricsSubView(
                    uiState = uiState,
                    onOpenHabitDetail = onOpenHabitDetail,
                    onInspectFolder = onInspectFolder,
                )
            }
        }
    }
}

@Composable
private fun TimelineSubView(
    uiState: PulsoUiState,
    onSelectDate: (String) -> Unit,
    onOpenDayInJournal: (String) -> Unit,
    onOpenTaskDetail: (String) -> Unit,
) {
    val ext = LocalPulsoColors.current
    val initialYm = remember(uiState.selectedProgressDate) { DateUtils.yearMonthOf(uiState.selectedProgressDate) }
    var currentYear by remember { mutableIntStateOf(initialYm.first) }
    var currentMonth by remember { mutableIntStateOf(initialYm.second) }
    var layerMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Activity, 1 = Mood, 2 = Photo

    val gridCells = remember(currentYear, currentMonth) {
        DateUtils.monthGridDates(currentYear, currentMonth)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ExpressiveSegmentedBar(
            options = listOf("Activity", "Mood", "Photo"),
            selectedIndex = layerMode,
            onSelect = { layerMode = it },
            testTagPrefix = "timeline_layer",
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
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
                    IconButton(
                        onClick = {
                            val (y, m) = DateUtils.shiftMonth(currentYear, currentMonth, -1)
                            currentYear = y
                            currentMonth = m
                        },
                        modifier = Modifier.testTag("timeline_prev_month"),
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
                        modifier = Modifier.testTag("timeline_next_month"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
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
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        week.forEach { cellDate ->
                            if (cellDate == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                            } else {
                                val level = (uiState.activityHeatmapByDate[cellDate] ?: 0).coerceIn(0, 4)
                                val journal = uiState.journalEntriesByDate[cellDate]
                                val isSelected = cellDate == uiState.selectedProgressDate
                                val isToday = cellDate == uiState.today

                                val bgColor = when (layerMode) {
                                    0 -> ext.heatmapLevels[level]
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                val dayTextColor = if (layerMode == 0 && level >= 3) {
                                    contrastContentColorFor(bgColor)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isSelected) 2.dp else if (isToday) 1.dp else 0.dp,
                                            color = when {
                                                isSelected -> MaterialTheme.colorScheme.onSurface
                                                isToday -> MaterialTheme.colorScheme.primary
                                                else -> bgColor
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                        )
                                        .clickable(role = Role.Button) { onSelectDate(cellDate) }
                                        .semantics {
                                            contentDescription = "${DateUtils.formatFullDate(cellDate)}, activity level $level of 4"
                                            selected = isSelected
                                        }
                                        .testTag("timeline_cell_$cellDate"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (layerMode == 2 && !journal?.photoPath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = File(journal!!.photoPath!!),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = DateUtils.dayNumberOf(cellDate),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = dayTextColor,
                                            )
                                            if (layerMode == 1 && journal != null) {
                                                Text(text = MoodScale.of(journal.mood).emoji, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (layerMode == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Less",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        ext.heatmapLevels.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .size(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(swatch),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "More",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        uiState.selectedProgressDaySummary?.let { summary ->
            ConsolidatedDaySummaryCard(
                summary = summary,
                onOpenDayInJournal = { onOpenDayInJournal(summary.date) },
                onOpenTaskDetail = onOpenTaskDetail,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsolidatedDaySummaryCard(
    summary: ConsolidatedDaySummary,
    onOpenDayInJournal: () -> Unit,
    onOpenTaskDetail: (String) -> Unit,
) {
    val ext = LocalPulsoColors.current

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("consolidated_day_summary"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateUtils.formatFullDate(summary.date),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (summary.profileName != null) {
                        Text(
                            text = "Profile: ${summary.profileName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
                TextButton(
                    onClick = onOpenDayInJournal,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_day_in_journal"),
                ) {
                    Text("Journal")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }

            // Journal Pillar Summary
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (summary.journalEntry != null) {
                        Text(text = MoodScale.of(summary.journalEntry.mood).emoji, fontSize = 24.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.journalEntry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${MoodScale.of(summary.journalEntry.mood).label} · ${summary.postscriptCount} postscripts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (summary.postscriptCount > 0) {
                                "No main entry · ${summary.postscriptCount} postscripts"
                            } else {
                                "No journal entry logged"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Habits Pillar Summary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val fullCount = summary.habitLogs.count { it.log.status == HabitStatus.FULL }
                val minCount = summary.habitLogs.count { it.log.status == HabitStatus.MIN }
                val pauseCount = summary.habitLogs.count { it.log.status == HabitStatus.PAUSE }
                val noCount = summary.habitLogs.count { it.log.status == HabitStatus.NO }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Habits",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$fullCount Full · $minCount Min · $pauseCount Pause" +
                            if (noCount > 0) " · $noCount No" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (summary.habitLogs.isEmpty()) {
                    Text(
                        text = "No habits logged on this day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        summary.habitLogs.forEach { detail ->
                            val (bg, fg) = when (detail.log.status) {
                                HabitStatus.FULL -> ext.statusFullContainer to ext.statusFull
                                HabitStatus.MIN -> ext.statusMinContainer to ext.statusMin
                                HabitStatus.NO -> ext.statusNoContainer to ext.statusNo
                                HabitStatus.PAUSE -> ext.statusPauseContainer to ext.statusPause
                            }
                            val extra = buildString {
                                if (detail.habit?.hasBranch == true) {
                                    append(" · ${detail.log.branch.name}")
                                }
                                if (detail.log.status == HabitStatus.NO && detail.log.obstacle != null) {
                                    append(" · ${detail.log.obstacle.label}")
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                            ) {
                                Text(
                                    text = "${detail.habitTitle} (${detail.log.status.label}$extra)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Completed Tasks Pillar Summary
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Tasks completed (${summary.completedTasks.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (summary.completedTasks.isEmpty()) {
                    Text(
                        text = "No tasks completed on this day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    summary.completedTasks.forEach { taskItem ->
                        val color = parseHexColor(taskItem.subject.color)
                        Surface(
                            onClick = { onOpenTaskDetail(taskItem.task.id) },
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
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = taskItem.task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = taskItem.subject.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color,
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
private fun MetricsSubView(
    uiState: PulsoUiState,
    onOpenHabitDetail: (String) -> Unit,
    onInspectFolder: (String) -> Unit,
) {
    val ext = LocalPulsoColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Calm Non-Saturated Top KPI Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalmKpiTile(
                value = "${uiState.totalCompletedTasksAllTime}",
                label = "Tasks done",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("kpi_tasks_done"),
            )
            CalmKpiTile(
                value = "${uiState.average30DayConsistency}%",
                label = "30d strength",
                accent = ext.statusFull,
                modifier = Modifier.weight(1f).testTag("kpi_habit_strength"),
            )
            CalmKpiTile(
                value = "${uiState.totalJournalDaysLogged}",
                label = "Journal days",
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f).testTag("kpi_journal_days"),
            )
        }

        // 2. 14-Day Mood Trend Sparkline
        MetricsCard(title = "Mood rhythm (last 14 days)") {
            MoodSparklineChart(points = uiState.moodTrend14Days)
        }

        // 3. Profile Comparison
        MetricsCard(title = "Weekly profile comparison") {
            if (uiState.profileMetrics.isEmpty()) {
                Text("No profiles yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                uiState.profileMetrics.forEach { metric ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = metric.profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${metric.completionRatePercent}% · ${metric.loggedDaysCount} days",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { metric.completionRatePercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = ext.statusFull,
                            strokeCap = StrokeCap.Round,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
        }

        // 4. Obstacle Diagnostics
        MetricsCard(title = "Obstacle diagnostics") {
            val totalObstacles = uiState.obstacleMetrics.sumOf { it.count }
            if (totalObstacles == 0) {
                Text(
                    text = "When you log \"No\" on a habit and tag an obstacle (Time, Energy, or Distraction), patterns will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                uiState.obstacleMetrics.forEach { item ->
                    val barColor = when (item.obstacle) {
                        HabitObstacle.TIME -> MaterialTheme.colorScheme.primary
                        HabitObstacle.ENERGY -> ext.statusMin
                        HabitObstacle.DISTRACTION -> MaterialTheme.colorScheme.tertiary
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = item.obstacle.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${item.count} (${(item.fraction * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = barColor,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { item.fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        // 5. Habit Strength Overview
        MetricsCard(title = "Habit strength (30d & last 14 days)") {
            if (uiState.habitStrengthMetrics.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Create habits to track their smoothed 30-day strength.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                uiState.habitStrengthMetrics.forEach { item ->
                    Surface(
                        onClick = { onOpenHabitDetail(item.habit.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.habit.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${item.consistencyPercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = ext.statusFull,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                item.last14Days.forEach { day ->
                                    val c = when (day.status) {
                                        HabitStatus.FULL -> ext.statusFull
                                        HabitStatus.MIN -> ext.statusMin
                                        HabitStatus.NO -> ext.statusNo
                                        HabitStatus.PAUSE -> ext.statusPause
                                        null -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(c),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Tasks by Folder
        MetricsCard(title = "Tasks by folder") {
            uiState.foldersWithStats.forEach { stats ->
                Surface(
                    onClick = { onInspectFolder(stats.folder.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("metrics_folder_${stats.folder.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (stats.folder.isCurrent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = if (stats.folder.isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stats.folder.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (stats.folder.isCurrent) "Current folder" else "Archived · tap to inspect",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${stats.completedCount}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "done",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun MoodSparklineChart(points: List<MoodTrendPoint>) {
    val loggedPoints = remember(points) { points.filter { it.mood != null } }
    if (loggedPoints.isEmpty()) {
        Text(
            text = "Log daily moods in Journal to visualize your 14-day emotional rhythm here.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }

    val lineColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val pointCenter = MaterialTheme.colorScheme.surfaceContainerLow

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .semantics { contentDescription = "14-day mood trend chart with ${loggedPoints.size} logged days" },
        ) {
            val w = size.width
            val h = size.height
            val stepX = if (points.size > 1) w / (points.size - 1) else w

            // Subtle reference hairlines (1..5)
            for (level in 0..4) {
                val y = h * (level / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val coords = points.mapIndexedNotNull { idx, pt ->
                val m = pt.mood ?: return@mapIndexedNotNull null
                val x = idx * stepX
                val y = h - ((m - 1) / 4f) * h
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, h)
                    lineTo(coords.first().x, h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    ),
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            coords.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = pointCenter, radius = 2.dp.toPx(), center = pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = points.firstOrNull()?.let { DateUtils.formatShortDate(it.date) } ?: "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val avgMood = loggedPoints.mapNotNull { it.mood }.average()
            Text(
                text = "Avg ${String.format(java.util.Locale.US, "%.1f", avgMood)} / 5",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = lineColor,
            )
            Text(
                text = "Today",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CalmKpiTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MetricsCard(
    title: String,
    content: @Composable () -> Unit,
) {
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
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}
