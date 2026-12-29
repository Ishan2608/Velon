package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object VelonBackupHelper {
    suspend fun exportJson(dao: VelonDao): String {
        val root = JSONObject()
        root.put("app", "Velon")
        root.put("version", 1)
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

    suspend fun importJson(dao: VelonDao, jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            if (root.optString("app") != "Velon") return false

            dao.clearExercises()
            dao.clearRounds()
            dao.clearWorkouts()
            dao.clearSoloActivities()
            dao.clearNotes()
            dao.clearNoteDailyLogs()
            dao.clearFlows()
            dao.clearRoutines()
            dao.clearQuotes()

            root.optJSONArray("routines")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertRoutine(
                        RoutineEntity(
                            id = o.optLong("id", 0),
                            name = o.getString("name"),
                            startedLabel = o.optString("startedLabel", "Dec 22"),
                            startDateIso = o.optString("startDateIso", ""),
                            weeksActive = o.optInt("weeksActive", 1),
                            endDateEnabled = o.optBoolean("endDateEnabled", false),
                            endDateIso = o.optString("endDateIso", "2026-12-31"),
                            isCompleted = o.optBoolean("isCompleted", false),
                            completedDateLabel = o.optString("completedDateLabel", ""),
                            completedSummaryMeta = o.optString("completedSummaryMeta", ""),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("workouts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertWorkout(
                        WorkoutEntity(
                            id = o.optLong("id", 0),
                            routineId = o.getLong("routineId"),
                            title = o.getString("title"),
                            description = o.optString("description", ""),
                            loopCount = o.optInt("loopCount", 1),
                            assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                            reminderTime = o.optString("reminderTime", "07:30"),
                            notes = o.optString("notes", ""),
                            sortOrder = o.optInt("sortOrder", i),
                            routineSortOrder = o.optInt("routineSortOrder", o.optInt("sortOrder", i)),
                            tag = o.optString("tag", "Main").ifBlank { "Main" },
                        )
                    )
                }
            }
            root.optJSONArray("rounds")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertRound(
                        RoundEntity(
                            id = o.optLong("id", 0),
                            workoutId = o.getLong("workoutId"),
                            title = o.getString("title"),
                            loopCount = o.optInt("loopCount", 1),
                            breakSec = o.optInt("breakSec", 60),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("exercises")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertExercise(
                        ExerciseEntity(
                            id = o.optLong("id", 0),
                            roundId = o.getLong("roundId"),
                            name = o.getString("name"),
                            type = o.optString("type", "timed"),
                            workSec = o.optInt("workSec", 45),
                            breakSec = o.optInt("breakSec", 10),
                            sets = o.optInt("sets", 3),
                            targetReps = o.optInt("targetReps", 12),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("soloActivities")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertSoloActivity(
                        SoloActivityEntity(
                            id = o.optLong("id", 0),
                            routineId = o.getLong("routineId"),
                            name = o.getString("name"),
                            durationMin = o.optInt("durationMin", 30),
                            subtitle = o.optString("subtitle", ""),
                            assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                            isCompletedToday = o.optBoolean("isCompletedToday", false),
                            loggedCount = o.optInt("loggedCount", 0),
                            weeklyGoal = o.optInt("weeklyGoal", 3),
                            sortOrder = o.optInt("sortOrder", i),
                            musicTracksJson = o.optString("musicTracksJson", "[]"),
                            loopMusic = o.optBoolean("loopMusic", true),
                            reminderTime = o.optString("reminderTime", "07:30"),
                        )
                    )
                }
            }
            root.optJSONArray("notes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertNote(
                        RoutineNoteEntity(
                            id = o.optLong("id", 0),
                            routineId = o.getLong("routineId"),
                            prompt = o.getString("prompt"),
                            type = o.optString("type", "counter"),
                            dailyTarget = o.optInt("dailyTarget", 3),
                            currentCount = o.optInt("currentCount", 0),
                            yesNoValue = o.optBoolean("yesNoValue", true),
                            adherenceLogged = o.optInt("adherenceLogged", 0),
                            adherenceTotal = o.optInt("adherenceTotal", 7),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("noteDailyLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dateIso = o.optString("dateIso", "")
                    if (dateIso.isBlank()) continue
                    dao.upsertNoteDailyLog(
                        RoutineNoteDailyLogEntity(
                            id = o.optLong("id", 0),
                            noteId = o.getLong("noteId"),
                            routineId = o.getLong("routineId"),
                            dateIso = dateIso,
                            counterValue = o.optInt("counterValue", 0),
                            yesNoState = o.optInt("yesNoState", 0),
                            noteText = o.optString("noteText", ""),
                        )
                    )
                }
            }
            root.optJSONArray("quotes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertQuote(
                        MotivationQuoteEntity(
                            id = o.optLong("id", 0),
                            text = o.getString("text"),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("flows")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertFlow(
                        WorkoutFlowEntity(
                            id = o.optLong("id", 0),
                            routineId = o.getLong("routineId"),
                            name = o.getString("name"),
                            workoutIdsCsv = o.optString("workoutIdsCsv", ""),
                            assignedDaysCsv = o.optString("assignedDaysCsv", "Mon,Wed,Fri"),
                            reminderTime = o.optString("reminderTime", "07:30"),
                            sortOrder = o.optInt("sortOrder", i),
                            breakBetweenWorkoutsSec = o.optInt("breakBetweenWorkoutsSec", 30).coerceIn(0, 600),
                        )
                    )
                }
            }
            root.optJSONArray("progressEntries")?.let { arr ->
                dao.clearProgress()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertProgress(
                        ProgressEntryEntity(
                            id = o.optLong("id", 0),
                            exerciseName = o.getString("exerciseName"),
                            type = o.optString("type", "timed"),
                            weekLabel = o.optString("weekLabel", ""),
                            value = o.optInt("value", 0),
                            targetValue = o.optInt("targetValue", 0),
                            barLabel = o.optString("barLabel", ""),
                            timeframe = o.optString("timeframe", "4W"),
                            sortOrder = o.optInt("sortOrder", i),
                        )
                    )
                }
            }
            root.optJSONArray("sessionLogs")?.let { arr ->
                dao.clearSessionLogs()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertSessionLog(
                        SessionLogEntity(
                            id = o.optLong("id", 0),
                            routineId = o.optLong("routineId", 0L),
                            workoutTitle = o.getString("workoutTitle"),
                            durationSec = o.optInt("durationSec", 0),
                            loopsCompleted = o.optInt("loopsCompleted", 1),
                            repsLogged = o.optInt("repsLogged", 0),
                            completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis()),
                            workoutId = o.optLong("workoutId", 0L),
                            isManualEntry = o.optBoolean("isManualEntry", false),
                            countedForGoal = o.optBoolean("countedForGoal", true),
                        )
                    )
                }
            }
            root.optJSONArray("trackedValues")?.let { arr ->
                dao.clearTrackedValues()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertTrackedValue(
                        TrackedValueEntity(
                            id = o.optLong("id", 0L),
                            name = o.getString("name"),
                            unit = o.optString("unit", ""),
                            sortOrder = o.optInt("sortOrder", i),
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }
            root.optJSONArray("trackedValueEntries")?.let { arr ->
                dao.clearTrackedValueEntries()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dateIso = o.optString("dateIso", "")
                    val numVal = o.optDouble("numericValue", Double.NaN)
                    if (dateIso.isBlank() || !numVal.isFinite()) continue
                    dao.insertTrackedValueEntry(
                        TrackedValueEntryEntity(
                            id = o.optLong("id", 0L),
                            valueId = o.getLong("valueId"),
                            dateIso = dateIso,
                            numericValue = numVal,
                            note = o.optString("note", ""),
                            recordedAtMillis = o.optLong("recordedAtMillis", System.currentTimeMillis()),
                        )
                    )
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
