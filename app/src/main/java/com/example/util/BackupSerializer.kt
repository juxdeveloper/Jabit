package com.example.util

import com.example.data.model.FolderEntity
import com.example.data.model.HabitBranch
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitObstacle
import com.example.data.model.HabitProfileEntity
import com.example.data.model.HabitStatus
import com.example.data.model.JournalEntryEntity
import com.example.data.model.JournalPostscriptEntity
import com.example.data.model.Priority
import com.example.data.model.ProfileHabitEntity
import com.example.data.model.SubjectEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskStepEntity
import org.json.JSONArray
import org.json.JSONObject

data class PulsoBackupSnapshot(
    val folders: List<FolderEntity>,
    val subjects: List<SubjectEntity>,
    val tasks: List<TaskEntity>,
    val steps: List<TaskStepEntity>,
    val profiles: List<HabitProfileEntity>,
    val habits: List<HabitEntity>,
    val profileHabits: List<ProfileHabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val journalEntries: List<JournalEntryEntity>,
    val postscripts: List<JournalPostscriptEntity>,
)

object BackupSerializer {
    private const val SCHEMA_VERSION = 1

    fun toJson(snapshot: PulsoBackupSnapshot): String {
        val root = JSONObject().apply {
            put("app", "Pulso")
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("folders", JSONArray().apply {
                snapshot.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("isCurrent", f.isCurrent)
                        put("archivedAt", f.archivedAt ?: JSONObject.NULL)
                    })
                }
            })

            put("subjects", JSONArray().apply {
                snapshot.subjects.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("folderId", s.folderId)
                        put("name", s.name)
                        put("color", s.color)
                        put("defaultPriority", s.defaultPriority.name)
                    })
                }
            })

            put("tasks", JSONArray().apply {
                snapshot.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("folderId", t.folderId)
                        put("subjectId", t.subjectId)
                        put("title", t.title)
                        put("dueDate", t.dueDate)
                        put("priority", t.priority.name)
                        put("notes", t.notes)
                        put("completedAt", t.completedAt ?: JSONObject.NULL)
                    })
                }
            })

            put("taskSteps", JSONArray().apply {
                snapshot.steps.forEach { st ->
                    put(JSONObject().apply {
                        put("id", st.id)
                        put("taskId", st.taskId)
                        put("text", st.text)
                        put("isDone", st.isDone)
                        put("sortOrder", st.sortOrder)
                    })
                }
            })

            put("habitProfiles", JSONArray().apply {
                snapshot.profiles.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("note", p.note ?: JSONObject.NULL)
                    })
                }
            })

            put("habits", JSONArray().apply {
                snapshot.habits.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("title", h.title)
                        put("description", h.description ?: JSONObject.NULL)
                        put("timeTrigger", h.timeTrigger ?: JSONObject.NULL)
                        put("eventTrigger", h.eventTrigger ?: JSONObject.NULL)
                        put("fullGoal", h.fullGoal)
                        put("minGoal", h.minGoal)
                        put("hasBranch", h.hasBranch)
                        put("branchALabel", h.branchALabel ?: JSONObject.NULL)
                        put("branchBLabel", h.branchBLabel ?: JSONObject.NULL)
                        put("reward", h.reward ?: JSONObject.NULL)
                    })
                }
            })

            put("profileHabits", JSONArray().apply {
                snapshot.profileHabits.forEach { ph ->
                    put(JSONObject().apply {
                        put("profileId", ph.profileId)
                        put("habitId", ph.habitId)
                        put("sortOrder", ph.sortOrder)
                    })
                }
            })

            put("habitLogs", JSONArray().apply {
                snapshot.habitLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("habitId", l.habitId)
                        put("date", l.date)
                        put("status", l.status.name)
                        put("branch", l.branch.name)
                        put("obstacle", l.obstacle?.name ?: JSONObject.NULL)
                        put("profileId", l.profileId ?: JSONObject.NULL)
                    })
                }
            })

            put("journalEntries", JSONArray().apply {
                snapshot.journalEntries.forEach { e ->
                    put(JSONObject().apply {
                        put("date", e.date)
                        put("title", e.title)
                        put("mood", e.mood)
                        put("note", e.note)
                        put("photoPath", e.photoPath ?: JSONObject.NULL)
                    })
                }
            })

            put("journalPostscripts", JSONArray().apply {
                snapshot.postscripts.forEach { ps ->
                    put(JSONObject().apply {
                        put("id", ps.id)
                        put("entryDate", ps.entryDate)
                        put("text", ps.text)
                        put("createdAt", ps.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun fromJson(json: String): Result<PulsoBackupSnapshot> = runCatching {
        val root = JSONObject(json)
        require(root.optString("app") == "Pulso") { "Invalid backup file: not a Pulso backup" }

        val folders = root.optJSONArray("folders").mapObjects { o ->
            FolderEntity(
                id = o.getString("id"),
                name = o.getString("name").take(22),
                isCurrent = o.optBoolean("isCurrent", false),
                archivedAt = o.optNullableString("archivedAt"),
            )
        }
        val subjects = root.optJSONArray("subjects").mapObjects { o ->
            SubjectEntity(
                id = o.getString("id"),
                folderId = o.getString("folderId"),
                name = o.getString("name").take(20),
                color = o.getString("color"),
                defaultPriority = runCatching { Priority.valueOf(o.getString("defaultPriority")) }
                    .getOrDefault(Priority.MEDIUM),
            )
        }
        val tasks = root.optJSONArray("tasks").mapObjects { o ->
            TaskEntity(
                id = o.getString("id"),
                folderId = o.getString("folderId"),
                subjectId = o.getString("subjectId"),
                title = o.getString("title").take(30),
                dueDate = o.getString("dueDate"),
                priority = runCatching { Priority.valueOf(o.getString("priority")) }
                    .getOrDefault(Priority.MEDIUM),
                notes = o.optString("notes", ""),
                completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
            )
        }
        val steps = root.optJSONArray("taskSteps").mapObjects { o ->
            TaskStepEntity(
                id = o.getString("id"),
                taskId = o.getString("taskId"),
                text = o.getString("text").take(50),
                isDone = o.optBoolean("isDone", false),
                sortOrder = o.optInt("sortOrder", 0),
            )
        }
        val profiles = root.optJSONArray("habitProfiles").mapObjects { o ->
            HabitProfileEntity(
                id = o.getString("id"),
                name = o.getString("name"),
                note = o.optNullableString("note"),
            )
        }
        val habits = root.optJSONArray("habits").mapObjects { o ->
            HabitEntity(
                id = o.getString("id"),
                title = o.getString("title").take(30),
                description = o.optNullableString("description"),
                timeTrigger = o.optNullableString("timeTrigger"),
                eventTrigger = o.optNullableString("eventTrigger"),
                fullGoal = o.getString("fullGoal"),
                minGoal = o.getString("minGoal"),
                hasBranch = o.optBoolean("hasBranch", false),
                branchALabel = o.optNullableString("branchALabel"),
                branchBLabel = o.optNullableString("branchBLabel"),
                reward = o.optNullableString("reward"),
            )
        }
        val profileHabits = root.optJSONArray("profileHabits").mapObjects { o ->
            ProfileHabitEntity(
                profileId = o.getString("profileId"),
                habitId = o.getString("habitId"),
                sortOrder = o.optInt("sortOrder", 0),
            )
        }
        val habitLogs = root.optJSONArray("habitLogs").mapObjects { o ->
            HabitLogEntity(
                habitId = o.getString("habitId"),
                date = o.getString("date"),
                status = runCatching { HabitStatus.valueOf(o.getString("status")) }
                    .getOrDefault(HabitStatus.FULL),
                branch = runCatching { HabitBranch.valueOf(o.optString("branch", "A")) }
                    .getOrDefault(HabitBranch.A),
                obstacle = o.optNullableString("obstacle")?.let {
                    runCatching { HabitObstacle.valueOf(it) }.getOrNull()
                },
                profileId = o.optNullableString("profileId"),
            )
        }
        val journalEntries = root.optJSONArray("journalEntries").mapObjects { o ->
            JournalEntryEntity(
                date = o.getString("date"),
                title = o.getString("title").take(30),
                mood = o.optInt("mood", 3).coerceIn(1, 5),
                note = o.optString("note", ""),
                photoPath = o.optNullableString("photoPath"),
            )
        }
        val postscripts = root.optJSONArray("journalPostscripts").mapObjects { o ->
            JournalPostscriptEntity(
                id = o.getString("id"),
                entryDate = o.getString("entryDate"),
                text = o.getString("text"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }

        PulsoBackupSnapshot(
            folders = folders,
            subjects = subjects,
            tasks = tasks,
            steps = steps,
            profiles = profiles,
            habits = habits,
            profileHabits = profileHabits,
            habitLogs = habitLogs,
            journalEntries = journalEntries,
            postscripts = postscripts,
        )
    }

    private fun JSONObject.optNullableString(key: String): String? {
        return if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    }

    private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) {
            list.add(transform(getJSONObject(i)))
        }
        return list
    }
}
