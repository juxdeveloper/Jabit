package com.example.util

import com.example.data.model.HabitDayCell
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitProfileEntity
import com.example.data.model.HabitStatus
import com.example.data.model.HabitStrengthMetric
import com.example.data.model.ObstacleMetric
import com.example.data.model.ProfileMetric
import kotlin.math.roundToInt

object ConsistencyCalculator {
    private const val ALPHA = 0.16

    /**
     * 30-day Exponential Moving Average (alpha = 0.16):
     * FULL = 1.0, MIN = 0.65, NO = 0.0, PAUSE or unlogged = ignored (score unchanged).
     */
    fun compute30DayConsistency(
        habitId: String,
        logsByHabit: Map<String, List<HabitLogEntity>>,
        referenceToday: String = DateUtils.today(),
    ): Int {
        val logMap = logsByHabit[habitId].orEmpty().associateBy { it.date }
        val dates = DateUtils.lastNDates(30, referenceToday)
        var ema: Double? = null
        for (date in dates) {
            val status = logMap[date]?.status ?: continue
            val value = when (status) {
                HabitStatus.FULL -> 1.0
                HabitStatus.MIN -> 0.65
                HabitStatus.NO -> 0.0
                HabitStatus.PAUSE -> continue
            }
            ema = if (ema == null) value else (ALPHA * value + (1.0 - ALPHA) * ema)
        }
        return ((ema ?: 0.0) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun buildHabitStrengthMetrics(
        habits: List<HabitEntity>,
        allLogs: List<HabitLogEntity>,
        referenceToday: String = DateUtils.today(),
    ): List<HabitStrengthMetric> {
        val logsByHabit = allLogs.groupBy { it.habitId }
        val last14 = DateUtils.lastNDates(14, referenceToday)
        return habits.map { habit ->
            val logMap = logsByHabit[habit.id].orEmpty().associateBy { it.date }
            HabitStrengthMetric(
                habit = habit,
                consistencyPercent = compute30DayConsistency(habit.id, logsByHabit, referenceToday),
                last14Days = last14.map { d -> HabitDayCell(date = d, status = logMap[d]?.status) },
            )
        }.sortedByDescending { it.consistencyPercent }
    }

    fun buildProfileMetrics(
        profiles: List<HabitProfileEntity>,
        allLogs: List<HabitLogEntity>,
    ): List<ProfileMetric> {
        val logsByProfile = allLogs.filter { it.profileId != null }.groupBy { it.profileId!! }
        return profiles.map { profile ->
            val pLogs = logsByProfile[profile.id].orEmpty()
            val nonPauseLogs = pLogs.filter { it.status != HabitStatus.PAUSE }
            val distinctDays = nonPauseLogs.map { it.date }.distinct().size
            val rate = if (nonPauseLogs.isEmpty()) {
                0
            } else {
                val sum = nonPauseLogs.sumOf {
                    when (it.status) {
                        HabitStatus.FULL -> 1.0
                        HabitStatus.MIN -> 0.65
                        HabitStatus.NO -> 0.0
                        HabitStatus.PAUSE -> 0.0
                    }
                }
                ((sum / nonPauseLogs.size) * 100.0).roundToInt().coerceIn(0, 100)
            }
            ProfileMetric(
                profile = profile,
                completionRatePercent = rate,
                loggedDaysCount = distinctDays,
            )
        }
    }

    fun buildObstacleMetrics(allLogs: List<HabitLogEntity>): List<ObstacleMetric> {
        val noLogsWithObstacle = allLogs.filter { it.status == HabitStatus.NO && it.obstacle != null }
        val total = noLogsWithObstacle.size
        return HabitObstacle.entries.map { obstacle ->
            val count = noLogsWithObstacle.count { it.obstacle == obstacle }
            ObstacleMetric(
                obstacle = obstacle,
                count = count,
                fraction = if (total == 0) 0f else count.toFloat() / total.toFloat(),
            )
        }
    }

    fun computeActivityLevel(
        completedTasksCount: Int,
        habitLogs: List<HabitLogEntity>,
        hasJournalEntry: Boolean,
    ): Int {
        val habitScore = habitLogs.sumOf {
            when (it.status) {
                HabitStatus.FULL -> 1.0
                HabitStatus.MIN -> 0.65
                HabitStatus.NO, HabitStatus.PAUSE -> 0.0
            }
        }
        val taskScore = completedTasksCount.coerceAtMost(3).toDouble()
        val journalScore = if (hasJournalEntry) 1.0 else 0.0
        val total = habitScore + taskScore + journalScore
        return when {
            total <= 0.0 -> 0
            total < 1.5 -> 1
            total < 3.0 -> 2
            total < 4.5 -> 3
            else -> 4
        }
    }
}
