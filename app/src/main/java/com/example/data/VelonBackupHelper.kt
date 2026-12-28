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
            true
        } catch (_: Exception) {
            false
        }
    }
}
