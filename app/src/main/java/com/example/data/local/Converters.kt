package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.HabitBranch
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitStatus
import com.example.data.model.Priority

class Converters {
    @TypeConverter
    fun fromPriority(value: Priority): String = value.name

    @TypeConverter
    fun toPriority(value: String): Priority = runCatching { Priority.valueOf(value) }.getOrDefault(Priority.MEDIUM)

    @TypeConverter
    fun fromHabitStatus(value: HabitStatus): String = value.name

    @TypeConverter
    fun toHabitStatus(value: String): HabitStatus = runCatching { HabitStatus.valueOf(value) }.getOrDefault(HabitStatus.FULL)

    @TypeConverter
    fun fromHabitBranch(value: HabitBranch): String = value.name

    @TypeConverter
    fun toHabitBranch(value: String): HabitBranch = runCatching { HabitBranch.valueOf(value) }.getOrDefault(HabitBranch.A)

    @TypeConverter
    fun fromHabitObstacle(value: HabitObstacle?): String? = value?.name

    @TypeConverter
    fun toHabitObstacle(value: String?): HabitObstacle? = value?.let {
        runCatching { HabitObstacle.valueOf(it) }.getOrNull()
    }
}
