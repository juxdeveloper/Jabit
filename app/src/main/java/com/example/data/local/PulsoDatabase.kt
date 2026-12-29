package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.FolderEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitProfileEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.ProfileHabitEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskStepEntity

@Database(
    entities = [
        FolderEntity::class,
        SubjectEntity::class,
        TaskEntity::class,
        TaskStepEntity::class,
        HabitProfileEntity::class,
        HabitEntity::class,
        ProfileHabitEntity::class,
        HabitLogEntity::class,
        JournalEntryEntity::class,
        JournalPostscriptEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class PulsoDatabase : RoomDatabase() {
    abstract fun pulsoDao(): PulsoDao

    companion object {
        @Volatile
        private var INSTANCE: PulsoDatabase? = null

        fun getInstance(context: Context): PulsoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PulsoDatabase::class.java,
                    "pulso_local.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
