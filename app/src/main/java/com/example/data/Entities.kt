package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startedLabel: String = "Dec 22",
    val startDateIso: String = "",
    val weeksActive: Int = 1,
    val endDateEnabled: Boolean = false,
    val endDateIso: String = "2026-12-31",
    val isCompleted: Boolean = false,
    val completedDateLabel: String = "",
    val completedSummaryMeta: String = "",
    val sortOrder: Int = 0,
)

/** Returns true when this routine's configured startDateIso is strictly after [todayIso] (YYYY-MM-DD). */
fun RoutineEntity.isFutureStart(todayIso: String): Boolean {
    val start = startDateIso.trim()
    return start.length == 10 && start > todayIso
}

val WORKOUT_TAGS = listOf("Warm Up", "Main", "Cool Down", "Endurance")

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val description: String = "",
    val loopCount: Int = 1,
    val assignedDaysCsv: String = "Mon,Wed,Fri",
    val reminderTime: String = "07:30",
    val notes: String = "",
    val sortOrder: Int = 0,
    val routineSortOrder: Int = 0,
    val tag: String = "Main",
)

val WEEKDAY_ORDER = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

val WEEKDAY_PAIRS = listOf(
    "Mon" to "M",
    "Tue" to "T",
    "Wed" to "W",
    "Thu" to "T",
    "Fri" to "F",
    "Sat" to "S",
    "Sun" to "S",
)

fun String.parseDaysList(): List<String> =
    split(",").map(String::trim).filter { it.isNotEmpty() }

fun String.isScheduledOnDay(dayShort: String): Boolean =
    parseDaysList().any { it.equals(dayShort, ignoreCase = true) }

fun WorkoutEntity.isMainWorkout(): Boolean = tag.equals("Main", ignoreCase = true)

fun WorkoutEntity.isScheduledOn(dayShort: String): Boolean =
    assignedDaysCsv.isScheduledOnDay(dayShort)

@Entity(tableName = "workout_flows")
data class WorkoutFlowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val name: String,
    val workoutIdsCsv: String = "",
    val assignedDaysCsv: String = "Mon,Wed,Fri",
    val reminderTime: String = "07:30",
    val sortOrder: Int = 0,
    val breakBetweenWorkoutsSec: Int = 30,
)

fun WorkoutFlowEntity.orderedWorkoutIds(): List<Long> =
    workoutIdsCsv.split(",")
        .mapNotNull { it.trim().toLongOrNull() }
        .filter { it > 0L }

fun WorkoutFlowEntity.assignedDaysList(): List<String> =
    assignedDaysCsv.parseDaysList()

fun WorkoutFlowEntity.isScheduledOn(dayShort: String): Boolean =
    assignedDaysCsv.isScheduledOnDay(dayShort)

@Entity(tableName = "rounds")
data class RoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val title: String,
    val loopCount: Int = 1,
    val breakSec: Int = 60,
    val sortOrder: Int = 0,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: Long,
    val name: String,
    val type: String, // "timed" | "reps"
    val workSec: Int = 45,
    val breakSec: Int = 10,
    val sets: Int = 3,
    val targetReps: Int = 12,
    val sortOrder: Int = 0,
)

data class SoloMusicTrack(
    val uri: String,
    val name: String,
)

@Entity(tableName = "solo_activities")
data class SoloActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val name: String,
    val durationMin: Int = 30,
    val subtitle: String = "Zone 2 recovery",
    val assignedDaysCsv: String = "Mon,Wed,Fri",
    val isCompletedToday: Boolean = false,
    val loggedCount: Int = 0,
    val weeklyGoal: Int = 3,
    val sortOrder: Int = 0,
    val musicTracksJson: String = "[]",
    val loopMusic: Boolean = true,
    val reminderTime: String = "07:30",
)

fun SessionLogEntity.matchesSoloActivity(
    soloName: String,
    dayStartMs: Long,
    dayEndMs: Long,
): Boolean = !isManualEntry &&
    workoutId == 0L &&
    workoutTitle.equals(soloName, ignoreCase = true) &&
    completedAtMillis in dayStartMs until dayEndMs

fun SoloActivityEntity.isDoneInLogs(
    logs: List<SessionLogEntity>,
    dayStartMs: Long,
    dayEndMs: Long,
): Boolean = logs.any { it.matchesSoloActivity(name, dayStartMs, dayEndMs) }

fun encodeMusicTracks(tracks: List<SoloMusicTrack>): String {
    val arr = org.json.JSONArray()
    tracks.forEach { t ->
        arr.put(
            org.json.JSONObject().apply {
                put("uri", t.uri)
                put("name", t.name)
            }
        )
    }
    return arr.toString()
}

fun decodeMusicTracks(json: String): List<SoloMusicTrack> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = org.json.JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val uri = obj.optString("uri")
                val name = obj.optString("name", "Audio track ${i + 1}")
                if (uri.isNotBlank()) add(SoloMusicTrack(uri = uri, name = name))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

@Entity(tableName = "routine_notes")
data class RoutineNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val prompt: String,
    val type: String, // "counter" | "yesno" | "text"
    val dailyTarget: Int = 3,
    val currentCount: Int = 0,
    val yesNoValue: Boolean = false,
    val adherenceLogged: Int = 0,
    val adherenceTotal: Int = 7,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "routine_note_daily_logs",
    indices = [androidx.room.Index(value = ["noteId", "dateIso"], unique = true)],
)
data class RoutineNoteDailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val routineId: Long,
    val dateIso: String, // yyyy-MM-dd
    val counterValue: Int = 0,
    val yesNoState: Int = 0, // 0 = unanswered today, 1 = Yes, -1 = No
    val noteText: String = "",
)

fun recentDaysIso(count: Int = 7): List<String> =
    com.example.util.VelonDateUtils.recentDaysIso(count)

fun computeStreakDays(logs: List<SessionLogEntity>): Int {
    if (logs.isEmpty()) return 0
    val activeDates = logs.mapTo(HashSet()) {
        com.example.util.VelonDateUtils.formatIsoFromMillis(it.completedAtMillis)
    }
    val cal = java.util.Calendar.getInstance()
    if (com.example.util.VelonDateUtils.formatCalendarIso(cal) !in activeDates) {
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        if (com.example.util.VelonDateUtils.formatCalendarIso(cal) !in activeDates) return 0
    }
    var streak = 0
    while (com.example.util.VelonDateUtils.formatCalendarIso(cal) in activeDates) {
        streak++
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

@Entity(tableName = "quotes")
data class MotivationQuoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val sortOrder: Int = 0,
)

@Entity(tableName = "progress_entries")
data class ProgressEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseName: String,
    val type: String, // "timed" | "reps"
    val weekLabel: String,
    val value: Int,
    val targetValue: Int,
    val barLabel: String = "",
    val timeframe: String = "4W", // "4W" | "3M" | "All"
    val sortOrder: Int = 0,
)

@Entity(tableName = "tracked_values")
data class TrackedValueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "tracked_value_entries",
    indices = [androidx.room.Index(value = ["valueId"])],
)
data class TrackedValueEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val valueId: Long,
    val dateIso: String, // yyyy-MM-dd
    val numericValue: Double,
    val note: String = "",
    val recordedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val workoutTitle: String,
    val durationSec: Int,
    val loopsCompleted: Int,
    val repsLogged: Int,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val workoutId: Long = 0L,
    val isManualEntry: Boolean = false,
    val countedForGoal: Boolean = true,
)

data class PlayerStep(
    val stepIndex: Int,
    val roundIndex: Int,
    val roundTitle: String,
    val roundLoopCurrent: Int,
    val roundLoopTotal: Int,
    val workoutLoopCurrent: Int,
    val workoutLoopTotal: Int,
    val exercise: ExerciseEntity,
    val exerciseIndexInRound: Int,
    val exercisesInRound: Int,
    val roundBreakAfterSec: Int = 0,
)

data class LastSessionSummary(
    val workoutTitle: String,
    val roundsCount: Int,
    val loopsCompleted: Int,
    val totalLoops: Int,
    val durationSec: Int,
    val repsLogged: Int,
    val highlights: List<Pair<String, String>>,
    val workoutTag: String = "Main",
    val countedForGoal: Boolean = true,
)
