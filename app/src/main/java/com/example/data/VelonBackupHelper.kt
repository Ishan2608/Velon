package com.example.data

import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

sealed interface BackupImportResult {
    data class Success(
        val routinesCount: Int,
        val workoutsCount: Int,
        val sessionLogsCount: Int,
    ) : BackupImportResult

    data class Error(val message: String) : BackupImportResult
}

private data class ParsedBackupPayload(
    val routines: List<RoutineEntity>,
    val workouts: List<WorkoutEntity>,
    val rounds: List<RoundEntity>,
    val exercises: List<ExerciseEntity>,
    val soloActivities: List<SoloActivityEntity>,
    val notes: List<RoutineNoteEntity>,
    val noteDailyLogs: List<RoutineNoteDailyLogEntity>,
    val quotes: List<MotivationQuoteEntity>,
    val flows: List<WorkoutFlowEntity>,
    val progressEntries: List<ProgressEntryEntity>?,
    val sessionLogs: List<SessionLogEntity>?,
    val trackedValues: List<TrackedValueEntity>?,
    val trackedValueEntries: List<TrackedValueEntryEntity>?,
)

object VelonBackupHelper {
    private const val TAG = "VelonBackupHelper"
    private const val SUPPORTED_VERSION = 1
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024 // 10 MB safety limit

    suspend fun exportJson(dao: VelonDao): String {
        val root = JSONObject()
        root.put("app", "Velon")
        root.put("version", SUPPORTED_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("routines", JSONArray().apply {
            dao.getAllRoutines().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("startedLabel", r.startedLabel)
                    put("startDateIso", r.startDateIso)
                    put("weeksActive", r.weeksActive)
                    put("endDateEnabled", r.endDateEnabled)
                    put("endDateIso", r.endDateIso)
                    put("isCompleted", r.isCompleted)
                    put("completedDateLabel", r.completedDateLabel)
                    put("completedSummaryMeta", r.completedSummaryMeta)
                    put("sortOrder", r.sortOrder)
                })
            }
        })
        root.put("workouts", JSONArray().apply {
            dao.getAllWorkouts().forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("routineId", w.routineId)
                    put("title", w.title)
                    put("description", w.description)
                    put("loopCount", w.loopCount)
                    put("assignedDaysCsv", w.assignedDaysCsv)
                    put("reminderTime", w.reminderTime)
                    put("notes", w.notes)
                    put("sortOrder", w.sortOrder)
                    put("routineSortOrder", w.routineSortOrder)
                    put("tag", w.tag)
                })
            }
        })
        root.put("rounds", JSONArray().apply {
            dao.getAllRounds().forEach { rd ->
                put(JSONObject().apply {
                    put("id", rd.id)
                    put("workoutId", rd.workoutId)
                    put("title", rd.title)
                    put("loopCount", rd.loopCount)
                    put("breakSec", rd.breakSec)
                    put("sortOrder", rd.sortOrder)
                })
            }
        })
        root.put("exercises", JSONArray().apply {
            dao.getAllExercises().forEach { ex ->
                put(JSONObject().apply {
                    put("id", ex.id)
                    put("roundId", ex.roundId)
                    put("name", ex.name)
                    put("type", ex.type)
                    put("workSec", ex.workSec)
                    put("breakSec", ex.breakSec)
                    put("sets", ex.sets)
                    put("targetReps", ex.targetReps)
                    put("sortOrder", ex.sortOrder)
                })
            }
        })
        root.put("soloActivities", JSONArray().apply {
            dao.getAllSoloActivities().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("routineId", s.routineId)
                    put("name", s.name)
                    put("durationMin", s.durationMin)
                    put("subtitle", s.subtitle)
                    put("assignedDaysCsv", s.assignedDaysCsv)
                    put("isCompletedToday", s.isCompletedToday)
                    put("loggedCount", s.loggedCount)
                    put("weeklyGoal", s.weeklyGoal)
                    put("sortOrder", s.sortOrder)
                    put("musicTracksJson", s.musicTracksJson)
                    put("loopMusic", s.loopMusic)
                    put("reminderTime", s.reminderTime)
                })
            }
        })
        root.put("notes", JSONArray().apply {
            dao.getAllNotes().forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("routineId", n.routineId)
                    put("prompt", n.prompt)
                    put("type", n.type)
                    put("dailyTarget", n.dailyTarget)
                    put("currentCount", n.currentCount)
                    put("yesNoValue", n.yesNoValue)
                    put("adherenceLogged", n.adherenceLogged)
                    put("adherenceTotal", n.adherenceTotal)
                    put("sortOrder", n.sortOrder)
                })
            }
        })
        root.put("noteDailyLogs", JSONArray().apply {
            dao.getAllNoteDailyLogs().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("noteId", l.noteId)
                    put("routineId", l.routineId)
                    put("dateIso", l.dateIso)
                    put("counterValue", l.counterValue)
                    put("yesNoState", l.yesNoState)
                    put("noteText", l.noteText)
                })
            }
        })
        root.put("quotes", JSONArray().apply {
            dao.getAllQuotes().forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("text", q.text)
                    put("sortOrder", q.sortOrder)
                })
            }
        })
        root.put("flows", JSONArray().apply {
            dao.getAllFlows().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("routineId", f.routineId)
                    put("name", f.name)
                    put("workoutIdsCsv", f.workoutIdsCsv)
                    put("assignedDaysCsv", f.assignedDaysCsv)
                    put("reminderTime", f.reminderTime)
                    put("sortOrder", f.sortOrder)
                    put("breakBetweenWorkoutsSec", f.breakBetweenWorkoutsSec)
                })
            }
        })
        root.put("progressEntries", JSONArray().apply {
            dao.getAllProgress().forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("exerciseName", p.exerciseName)
                    put("type", p.type)
                    put("weekLabel", p.weekLabel)
                    put("value", p.value)
                    put("targetValue", p.targetValue)
                    put("barLabel", p.barLabel)
                    put("timeframe", p.timeframe)
                    put("sortOrder", p.sortOrder)
                })
            }
        })
        root.put("sessionLogs", JSONArray().apply {
            dao.getAllSessionLogs().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("routineId", s.routineId)
                    put("workoutTitle", s.workoutTitle)
                    put("durationSec", s.durationSec)
                    put("loopsCompleted", s.loopsCompleted)
                    put("repsLogged", s.repsLogged)
                    put("completedAtMillis", s.completedAtMillis)
                    put("workoutId", s.workoutId)
                    put("isManualEntry", s.isManualEntry)
                    put("countedForGoal", s.countedForGoal)
                })
            }
        })
        root.put("trackedValues", JSONArray().apply {
            dao.getAllTrackedValues().forEach { v ->
                put(JSONObject().apply {
                    put("id", v.id)
                    put("name", v.name)
                    put("unit", v.unit)
                    put("sortOrder", v.sortOrder)
                    put("createdAtMillis", v.createdAtMillis)
                })
            }
        })
        root.put("trackedValueEntries", JSONArray().apply {
            dao.getAllTrackedValueEntries().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("valueId", e.valueId)
                    put("dateIso", e.dateIso)
                    put("numericValue", e.numericValue)
                    put("note", e.note)
                    put("recordedAtMillis", e.recordedAtMillis)
                })
            }
        })
        return root.toString(2)
    }

    /**
     * Validates and parses the backup completely in memory before clearing or writing any rows,
     * then commits the restore atomically inside [runInTransaction].
     */
    suspend fun importJson(
        dao: VelonDao,
        jsonString: String,
        runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    ): BackupImportResult {
        if (jsonString.isBlank()) {
            return BackupImportResult.Error("Backup file is empty")
        }
        if (jsonString.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) {
            return BackupImportResult.Error("Backup file exceeds the 10 MB limit")
        }

        val payload = try {
            parseAndValidate(jsonString)
        } catch (e: BackupValidationException) {
            Log.w(TAG, "Backup validation failed: ${e.message}")
            return BackupImportResult.Error(e.message ?: "Invalid backup file format")
        } catch (e: JSONException) {
            Log.w(TAG, "Backup JSON parse failed", e)
            return BackupImportResult.Error("Backup file is not valid JSON")
        }

        return try {
            runInTransaction {
                dao.clearExercises()
                dao.clearRounds()
                dao.clearWorkouts()
                dao.clearSoloActivities()
                dao.clearNotes()
                dao.clearNoteDailyLogs()
                dao.clearFlows()
                dao.clearRoutines()
                dao.clearQuotes()

                payload.routines.forEach { dao.insertRoutine(it) }
                payload.workouts.forEach { dao.insertWorkout(it) }
                payload.rounds.forEach { dao.insertRound(it) }
                payload.exercises.forEach { dao.insertExercise(it) }
                payload.soloActivities.forEach { dao.insertSoloActivity(it) }
                payload.notes.forEach { dao.insertNote(it) }
                payload.noteDailyLogs.forEach { dao.upsertNoteDailyLog(it) }
                payload.quotes.forEach { dao.insertQuote(it) }
                payload.flows.forEach { dao.insertFlow(it) }

                payload.progressEntries?.let { entries ->
                    dao.clearProgress()
                    entries.forEach { dao.insertProgress(it) }
                }
                payload.sessionLogs?.let { logs ->
                    dao.clearSessionLogs()
                    logs.forEach { dao.insertSessionLog(it) }
                }
                payload.trackedValues?.let { values ->
                    dao.clearTrackedValues()
                    values.forEach { dao.insertTrackedValue(it) }
                }
                payload.trackedValueEntries?.let { entries ->
                    dao.clearTrackedValueEntries()
                    entries.forEach { dao.insertTrackedValueEntry(it) }
                }
            }
            BackupImportResult.Success(
                routinesCount = payload.routines.size,
                workoutsCount = payload.workouts.size,
                sessionLogsCount = payload.sessionLogs?.size ?: 0,
            )
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Failed to restore backup transaction", e)
            BackupImportResult.Error("Could not restore backup — existing data was kept safe")
        }
    }

    private class BackupValidationException(message: String) : IllegalArgumentException(message)

    private inline fun <T> JSONArray.mapObjects(
        sectionName: String,
        transform: (index: Int, obj: JSONObject) -> T?,
    ): List<T> {
        val result = ArrayList<T>(length())
        for (i in 0 until length()) {
            val obj = optJSONObject(i)
                ?: throw BackupValidationException("Invalid entry in '$sectionName' at index $i")
            transform(i, obj)?.let(result::add)
        }
        return result
    }

    private fun parseAndValidate(jsonString: String): ParsedBackupPayload {
        val root = JSONObject(jsonString)
        if (root.optString("app") != "Velon") {
            throw BackupValidationException("Selected file is not a Velon backup")
        }
        val version = root.optInt("version", SUPPORTED_VERSION)
        if (version !in 1..SUPPORTED_VERSION) {
            throw BackupValidationException("Unsupported backup version ($version)")
        }

        val routines = root.optJSONArray("routines")?.mapObjects("routines") { i, o ->
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw BackupValidationException("Routine entry $i is missing a name")
            RoutineEntity(
                id = o.optLong("id", 0),
                name = name,
                startedLabel = o.optString("startedLabel", "Dec 22"),
                startDateIso = o.optString("startDateIso", ""),
                weeksActive = o.optInt("weeksActive", 1).coerceAtLeast(1),
                endDateEnabled = o.optBoolean("endDateEnabled", false),
                endDateIso = o.optString("endDateIso", "2026-12-31"),
                isCompleted = o.optBoolean("isCompleted", false),
                completedDateLabel = o.optString("completedDateLabel", ""),
                completedSummaryMeta = o.optString("completedSummaryMeta", ""),
                sortOrder = o.optInt("sortOrder", i),
            )
        }.orEmpty()

        val workouts = root.optJSONArray("workouts")?.mapObjects("workouts") { i, o ->
            val title = o.optString("title").trim()
            if (title.isEmpty()) throw BackupValidationException("Workout entry $i is missing a title")
            WorkoutEntity(
                id = o.optLong("id", 0),
                routineId = o.getLong("routineId"),
                title = title,
                description = o.optString("description", ""),
                loopCount = o.optInt("loopCount", 1).coerceAtLeast(1),
                assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                reminderTime = o.optString("reminderTime", "07:30"),
                notes = o.optString("notes", ""),
                sortOrder = o.optInt("sortOrder", i),
                routineSortOrder = o.optInt("routineSortOrder", o.optInt("sortOrder", i)),
                tag = o.optString("tag", "Main").ifBlank { "Main" },
            )
        }.orEmpty()

        val rounds = root.optJSONArray("rounds")?.mapObjects("rounds") { i, o ->
            val title = o.optString("title").trim()
            if (title.isEmpty()) throw BackupValidationException("Round entry $i is missing a title")
            RoundEntity(
                id = o.optLong("id", 0),
                workoutId = o.getLong("workoutId"),
                title = title,
                loopCount = o.optInt("loopCount", 1).coerceAtLeast(1),
                breakSec = o.optInt("breakSec", 60).coerceAtLeast(0),
                sortOrder = o.optInt("sortOrder", i),
            )
        }.orEmpty()

        val exercises = root.optJSONArray("exercises")?.mapObjects("exercises") { i, o ->
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw BackupValidationException("Exercise entry $i is missing a name")
            ExerciseEntity(
                id = o.optLong("id", 0),
                roundId = o.getLong("roundId"),
                name = name,
                type = o.optString("type", "timed"),
                workSec = o.optInt("workSec", 45).coerceAtLeast(0),
                breakSec = o.optInt("breakSec", 10).coerceAtLeast(0),
                sets = o.optInt("sets", 3).coerceAtLeast(1),
                targetReps = o.optInt("targetReps", 12).coerceAtLeast(1),
                sortOrder = o.optInt("sortOrder", i),
            )
        }.orEmpty()

        val soloActivities = root.optJSONArray("soloActivities")?.mapObjects("soloActivities") { i, o ->
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw BackupValidationException("Solo activity entry $i is missing a name")
            SoloActivityEntity(
                id = o.optLong("id", 0),
                routineId = o.getLong("routineId"),
                name = name,
                durationMin = o.optInt("durationMin", 30).coerceAtLeast(1),
                subtitle = o.optString("subtitle", ""),
                assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                isCompletedToday = o.optBoolean("isCompletedToday", false),
                loggedCount = o.optInt("loggedCount", 0).coerceAtLeast(0),
                weeklyGoal = o.optInt("weeklyGoal", 3).coerceAtLeast(1),
                sortOrder = o.optInt("sortOrder", i),
                musicTracksJson = o.optString("musicTracksJson", "[]"),
                loopMusic = o.optBoolean("loopMusic", true),
                reminderTime = o.optString("reminderTime", "07:30"),
            )
        }.orEmpty()

        val notes = root.optJSONArray("notes")?.mapObjects("notes") { i, o ->
            val prompt = o.optString("prompt").trim()
            if (prompt.isEmpty()) throw BackupValidationException("Note entry $i is missing a prompt")
            RoutineNoteEntity(
                id = o.optLong("id", 0),
                routineId = o.getLong("routineId"),
                prompt = prompt,
                type = o.optString("type", "counter"),
                dailyTarget = o.optInt("dailyTarget", 3).coerceAtLeast(1),
                currentCount = o.optInt("currentCount", 0).coerceAtLeast(0),
                yesNoValue = o.optBoolean("yesNoValue", true),
                adherenceLogged = o.optInt("adherenceLogged", 0).coerceAtLeast(0),
                adherenceTotal = o.optInt("adherenceTotal", 7).coerceAtLeast(1),
                sortOrder = o.optInt("sortOrder", i),
            )
        }.orEmpty()

        val noteDailyLogs = root.optJSONArray("noteDailyLogs")?.mapObjects("noteDailyLogs") { _, o ->
            val dateIso = o.optString("dateIso", "").trim()
            if (dateIso.isEmpty()) return@mapObjects null
            RoutineNoteDailyLogEntity(
                id = o.optLong("id", 0),
                noteId = o.getLong("noteId"),
                routineId = o.getLong("routineId"),
                dateIso = dateIso,
                counterValue = o.optInt("counterValue", 0).coerceAtLeast(0),
                yesNoState = o.optInt("yesNoState", 0).coerceIn(-1, 1),
                noteText = o.optString("noteText", ""),
            )
        }.orEmpty()

        val quotes = root.optJSONArray("quotes")?.mapObjects("quotes") { i, o ->
            val text = o.optString("text").trim()
            if (text.isEmpty()) return@mapObjects null
            MotivationQuoteEntity(
                id = o.optLong("id", 0),
                text = text,
                sortOrder = o.optInt("sortOrder", i),
            )
        }.orEmpty()

        val flows = root.optJSONArray("flows")?.mapObjects("flows") { i, o ->
            val name = o.optString("name").trim()
            if (name.isEmpty()) throw BackupValidationException("Flow entry $i is missing a name")
            WorkoutFlowEntity(
                id = o.optLong("id", 0),
                routineId = o.getLong("routineId"),
                name = name,
                workoutIdsCsv = o.optString("workoutIdsCsv", ""),
                assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                reminderTime = o.optString("reminderTime", "07:30"),
                sortOrder = o.optInt("sortOrder", i),
                breakBetweenWorkoutsSec = o.optInt("breakBetweenWorkoutsSec", 30).coerceIn(0, 600),
            )
        }.orEmpty()

        val progressEntries = root.optJSONArray("progressEntries")?.mapObjects("progressEntries") { i, o ->
            val exerciseName = o.optString("exerciseName").trim()
            if (exerciseName.isEmpty()) return@mapObjects null
            ProgressEntryEntity(
                id = o.optLong("id", 0),
                exerciseName = exerciseName,
                type = o.optString("type", "timed"),
                weekLabel = o.optString("weekLabel", ""),
                value = o.optInt("value", 0).coerceAtLeast(0),
                targetValue = o.optInt("targetValue", 0).coerceAtLeast(0),
                barLabel = o.optString("barLabel", ""),
                timeframe = o.optString("timeframe", "4W"),
                sortOrder = o.optInt("sortOrder", i),
            )
        }

        val sessionLogs = root.optJSONArray("sessionLogs")?.mapObjects("sessionLogs") { _, o ->
            val title = o.optString("workoutTitle").trim()
            if (title.isEmpty()) return@mapObjects null
            SessionLogEntity(
                id = o.optLong("id", 0),
                routineId = o.optLong("routineId", 0L),
                workoutTitle = title,
                durationSec = o.optInt("durationSec", 0).coerceAtLeast(0),
                loopsCompleted = o.optInt("loopsCompleted", 1).coerceAtLeast(1),
                repsLogged = o.optInt("repsLogged", 0).coerceAtLeast(0),
                completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis()),
                workoutId = o.optLong("workoutId", 0L),
                isManualEntry = o.optBoolean("isManualEntry", false),
                countedForGoal = o.optBoolean("countedForGoal", true),
            )
        }

        val trackedValues = root.optJSONArray("trackedValues")?.mapObjects("trackedValues") { i, o ->
            val name = o.optString("name").trim()
            if (name.isEmpty()) return@mapObjects null
            TrackedValueEntity(
                id = o.optLong("id", 0L),
                name = name,
                unit = o.optString("unit", ""),
                sortOrder = o.optInt("sortOrder", i),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            )
        }

        val trackedValueEntries = root.optJSONArray("trackedValueEntries")?.mapObjects("trackedValueEntries") { _, o ->
            val dateIso = o.optString("dateIso", "").trim()
            val numVal = o.optDouble("numericValue", Double.NaN)
            if (dateIso.isEmpty() || !numVal.isFinite()) return@mapObjects null
            TrackedValueEntryEntity(
                id = o.optLong("id", 0L),
                valueId = o.getLong("valueId"),
                dateIso = dateIso,
                numericValue = numVal,
                note = o.optString("note", ""),
                recordedAtMillis = o.optLong("recordedAtMillis", System.currentTimeMillis()),
            )
        }

        return ParsedBackupPayload(
            routines = routines,
            workouts = workouts,
            rounds = rounds,
            exercises = exercises,
            soloActivities = soloActivities,
            notes = notes,
            noteDailyLogs = noteDailyLogs,
            quotes = quotes,
            flows = flows,
            progressEntries = progressEntries,
            sessionLogs = sessionLogs,
            trackedValues = trackedValues,
            trackedValueEntries = trackedValueEntries,
        )
    }
}
