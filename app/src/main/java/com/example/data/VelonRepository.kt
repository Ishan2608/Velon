package com.example.data

import com.example.reminders.VelonReminderScheduler
import kotlinx.coroutines.flow.Flow

class VelonRepository(
    private val dao: VelonDao,
    private val prefs: PreferencesManager,
) {
    val routines: Flow<List<RoutineEntity>> = dao.observeRoutines()
    val workouts: Flow<List<WorkoutEntity>> = dao.observeWorkouts()
    val rounds: Flow<List<RoundEntity>> = dao.observeRounds()
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val soloActivities: Flow<List<SoloActivityEntity>> = dao.observeSoloActivities()
    val notes: Flow<List<RoutineNoteEntity>> = dao.observeNotes()
    val quotes: Flow<List<MotivationQuoteEntity>> = dao.observeQuotes()
    val progressEntries: Flow<List<ProgressEntryEntity>> = dao.observeProgress()
    val sessionLogs: Flow<List<SessionLogEntity>> = dao.observeSessionLogs()
    val flows: Flow<List<WorkoutFlowEntity>> = dao.observeFlows()
    val preferences: Flow<VelonPreferences> = prefs.preferences

    suspend fun seedIfEmpty() {
        if (!prefs.isInitialized()) {
            if (dao.getAllRoutines().isEmpty()) {
                seedDefaultData()
            }
            prefs.setInitialized(true)
        }
    }

    suspend fun cleanSlate() {
        dao.clearExercises()
        dao.clearRounds()
        dao.clearWorkouts()
        dao.clearSoloActivities()
        dao.clearNotes()
        dao.clearFlows()
        dao.clearRoutines()
        dao.clearQuotes()
        dao.clearProgress()
        dao.clearSessionLogs()
        prefs.clearAllStats()
    }

    suspend fun resetToDefaultData() {
        dao.clearExercises()
        dao.clearRounds()
        dao.clearWorkouts()
        dao.clearSoloActivities()
        dao.clearNotes()
        dao.clearFlows()
        dao.clearRoutines()
        dao.clearQuotes()
        dao.clearProgress()
        dao.clearSessionLogs()
        prefs.resetDefaults()
        seedDefaultData()
    }

    private suspend fun seedDefaultData() {
        // Active Routine 1: Strength & Mobility
        val strengthId = dao.insertRoutine(
            RoutineEntity(
                name = "Strength & Mobility",
                startedLabel = "Nov 10",
                weeksActive = 6,
                sortOrder = 0,
            )
        )
        // Active Routine 2: Morning Cut
        val morningCutId = dao.insertRoutine(
            RoutineEntity(
                name = "Morning Cut",
                startedLabel = "Dec 1",
                weeksActive = 3,
                sortOrder = 1,
            )
        )
        // Completed Vault Routines
        dao.insertRoutine(
            RoutineEntity(
                name = "4-Week Foundation",
                startedLabel = "Oct 11",
                weeksActive = 4,
                isCompleted = true,
                completedDateLabel = "Completed Nov 8",
                completedSummaryMeta = "24 workouts · 92% notes",
                sortOrder = 10,
            )
        )
        dao.insertRoutine(
            RoutineEntity(
                name = "Couch to 5K Walk",
                startedLabel = "Sep 1",
                weeksActive = 6,
                isCompleted = true,
                completedDateLabel = "Completed Oct 12",
                completedSummaryMeta = "18 solo walks · 12h",
                sortOrder = 11,
            )
        )

        // Workout 1 for Strength & Mobility
        val w1 = dao.insertWorkout(
            WorkoutEntity(
                routineId = strengthId,
                title = "Isometric Holds",
                description = "Full-body core and lower body endurance circuit",
                loopCount = 3,
                assignedDaysCsv = "Mon,Wed,Fri",
                reminderTime = "07:30",
                notes = "Keep core braced during wall sits. Hydrate 15 min before starting.",
                sortOrder = 0,
            )
        )
        val r1 = dao.insertRound(
            RoundEntity(
                workoutId = w1,
                title = "Lower Body",
                loopCount = 2,
                breakSec = 90,
                sortOrder = 0,
            )
        )
        dao.insertExercise(ExerciseEntity(roundId = r1, name = "Jumping Jacks", type = "timed", workSec = 45, breakSec = 5, sortOrder = 0))
        dao.insertExercise(ExerciseEntity(roundId = r1, name = "Wall Sit", type = "timed", workSec = 60, breakSec = 15, sortOrder = 1))
        dao.insertExercise(ExerciseEntity(roundId = r1, name = "Bulgarian Split Squat", type = "reps", sets = 3, targetReps = 12, breakSec = 30, sortOrder = 2))

        val r2 = dao.insertRound(
            RoundEntity(
                workoutId = w1,
                title = "Upper & Core",
                loopCount = 2,
                breakSec = 60,
                sortOrder = 1,
            )
        )
        dao.insertExercise(ExerciseEntity(roundId = r2, name = "Push-ups", type = "reps", sets = 3, targetReps = 15, breakSec = 30, sortOrder = 0))
        dao.insertExercise(ExerciseEntity(roundId = r2, name = "Forearm Plank", type = "timed", workSec = 45, breakSec = 15, sortOrder = 1))

        // Workout 2 for Strength & Mobility
        val w2 = dao.insertWorkout(
            WorkoutEntity(
                routineId = strengthId,
                title = "Upper Power & Core",
                description = "Controlled tempo push, pull, and anti-rotation work",
                loopCount = 2,
                assignedDaysCsv = "Tue,Thu,Sat",
                reminderTime = "18:00",
                notes = "Control eccentric tempo on push-ups. Use 90s rest between heavy rounds.",
                sortOrder = 1,
            )
        )
        val r3 = dao.insertRound(
            RoundEntity(
                workoutId = w2,
                title = "Push & Pull",
                loopCount = 2,
                breakSec = 75,
                sortOrder = 0,
            )
        )
        dao.insertExercise(ExerciseEntity(roundId = r3, name = "Tempo Push-ups", type = "reps", sets = 3, targetReps = 12, breakSec = 30, sortOrder = 0))
        dao.insertExercise(ExerciseEntity(roundId = r3, name = "Bicep Curls", type = "reps", sets = 3, targetReps = 12, breakSec = 30, sortOrder = 1))
        val r4 = dao.insertRound(
            RoundEntity(
                workoutId = w2,
                title = "Core Finisher",
                loopCount = 2,
                breakSec = 45,
                sortOrder = 1,
            )
        )
        dao.insertExercise(ExerciseEntity(roundId = r4, name = "Forearm Plank", type = "timed", workSec = 60, breakSec = 15, sortOrder = 0))
        dao.insertExercise(ExerciseEntity(roundId = r4, name = "Hollow Hold", type = "timed", workSec = 35, breakSec = 15, sortOrder = 1))

        // Morning Cut Workout
        val w3 = dao.insertWorkout(
            WorkoutEntity(
                routineId = morningCutId,
                title = "Metabolic Ignition",
                description = "Fast 18-minute morning conditioning circuit",
                loopCount = 2,
                assignedDaysCsv = "Mon,Tue,Thu,Fri",
                reminderTime = "06:45",
                notes = "Light joint warm-up for 2 minutes before round 1.",
                sortOrder = 0,
            )
        )
        val r5 = dao.insertRound(
            RoundEntity(
                workoutId = w3,
                title = "Sweat Circuit",
                loopCount = 3,
                breakSec = 45,
                sortOrder = 0,
            )
        )
        dao.insertExercise(ExerciseEntity(roundId = r5, name = "Jumping Jacks", type = "timed", workSec = 40, breakSec = 10, sortOrder = 0))
        dao.insertExercise(ExerciseEntity(roundId = r5, name = "Mountain Climbers", type = "timed", workSec = 35, breakSec = 15, sortOrder = 1))
        dao.insertExercise(ExerciseEntity(roundId = r5, name = "Bodyweight Squats", type = "reps", sets = 2, targetReps = 20, breakSec = 20, sortOrder = 2))

        // Solo Activities
        dao.insertSoloActivity(
            SoloActivityEntity(
                routineId = strengthId,
                name = "40-Min Brisk Walk",
                durationMin = 40,
                subtitle = "Zone 2 recovery",
                assignedDaysCsv = "Mon,Fri",
                loggedCount = 3,
                weeklyGoal = 3,
                sortOrder = 0,
            )
        )
        dao.insertSoloActivity(
            SoloActivityEntity(
                routineId = strengthId,
                name = "20-Min Mobility Flow",
                durationMin = 20,
                subtitle = "Hip & shoulder",
                assignedDaysCsv = "Wed",
                loggedCount = 1,
                weeklyGoal = 2,
                sortOrder = 1,
            )
        )
        dao.insertSoloActivity(
            SoloActivityEntity(
                routineId = strengthId,
                name = "45-Min Easy Walk",
                durationMin = 45,
                subtitle = "Recovery day",
                assignedDaysCsv = "Sun",
                loggedCount = 1,
                weeklyGoal = 1,
                sortOrder = 2,
            )
        )
        dao.insertSoloActivity(
            SoloActivityEntity(
                routineId = morningCutId,
                name = "30-Min Incline Walk",
                durationMin = 30,
                subtitle = "Steady cardio",
                assignedDaysCsv = "Wed,Sat",
                loggedCount = 2,
                weeklyGoal = 2,
                sortOrder = 0,
            )
        )

        // Notes & Constraints
        dao.insertNote(
            RoutineNoteEntity(
                routineId = strengthId,
                prompt = "Walk after each meal",
                type = "counter",
                dailyTarget = 3,
                currentCount = 2,
                adherenceLogged = 18,
                adherenceTotal = 21,
                sortOrder = 0,
            )
        )
        dao.insertNote(
            RoutineNoteEntity(
                routineId = strengthId,
                prompt = "Avoided sugar in tea today?",
                type = "yesno",
                yesNoValue = true,
                adherenceLogged = 6,
                adherenceTotal = 7,
                sortOrder = 1,
            )
        )
        dao.insertNote(
            RoutineNoteEntity(
                routineId = morningCutId,
                prompt = "Drink 3L water",
                type = "counter",
                dailyTarget = 6,
                currentCount = 4,
                adherenceLogged = 34,
                adherenceTotal = 42,
                sortOrder = 0,
            )
        )

        // Quotes
        val q1 = dao.insertQuote(MotivationQuoteEntity(text = "Discipline is choosing between what you want now and what you want most.", sortOrder = 0))
        dao.insertQuote(MotivationQuoteEntity(text = "Small daily reps compound into unshakeable strength.", sortOrder = 1))
        dao.insertQuote(MotivationQuoteEntity(text = "Show up on the low-energy days; that is where the real progress lives.", sortOrder = 2))
        prefs.setQuoteState("shuffle", q1)

        // Timed Progress History
        listOf(
            ProgressEntryEntity(exerciseName = "Forearm Plank", type = "timed", weekLabel = "Wk 1 (45s)", value = 45, targetValue = 60, sortOrder = 0),
            ProgressEntryEntity(exerciseName = "Forearm Plank", type = "timed", weekLabel = "Wk 2 (50s)", value = 50, targetValue = 60, sortOrder = 1),
            ProgressEntryEntity(exerciseName = "Forearm Plank", type = "timed", weekLabel = "Wk 3 (55s)", value = 55, targetValue = 60, sortOrder = 2),
            ProgressEntryEntity(exerciseName = "Forearm Plank", type = "timed", weekLabel = "Now (60s)", value = 60, targetValue = 60, sortOrder = 3),
            ProgressEntryEntity(exerciseName = "Wall Sit", type = "timed", weekLabel = "Wk 1 (40s)", value = 40, targetValue = 60, sortOrder = 0),
            ProgressEntryEntity(exerciseName = "Wall Sit", type = "timed", weekLabel = "Wk 2 (48s)", value = 48, targetValue = 60, sortOrder = 1),
            ProgressEntryEntity(exerciseName = "Wall Sit", type = "timed", weekLabel = "Wk 3 (54s)", value = 54, targetValue = 60, sortOrder = 2),
            ProgressEntryEntity(exerciseName = "Wall Sit", type = "timed", weekLabel = "Now (60s)", value = 60, targetValue = 60, sortOrder = 3),
            ProgressEntryEntity(exerciseName = "Jumping Jacks", type = "timed", weekLabel = "Wk 1 (30s)", value = 30, targetValue = 60, sortOrder = 0),
            ProgressEntryEntity(exerciseName = "Jumping Jacks", type = "timed", weekLabel = "Wk 2 (35s)", value = 35, targetValue = 60, sortOrder = 1),
            ProgressEntryEntity(exerciseName = "Jumping Jacks", type = "timed", weekLabel = "Wk 3 (40s)", value = 40, targetValue = 60, sortOrder = 2),
            ProgressEntryEntity(exerciseName = "Jumping Jacks", type = "timed", weekLabel = "Now (45s)", value = 45, targetValue = 60, sortOrder = 3),
        ).forEach { dao.insertProgress(it) }

        // Rep Progress History
        listOf(
            ProgressEntryEntity(exerciseName = "Push-ups", type = "reps", weekLabel = "Wk 1", value = 10, targetValue = 15, barLabel = "3×10", sortOrder = 0),
            ProgressEntryEntity(exerciseName = "Push-ups", type = "reps", weekLabel = "Wk 2", value = 12, targetValue = 15, barLabel = "3×12", sortOrder = 1),
            ProgressEntryEntity(exerciseName = "Push-ups", type = "reps", weekLabel = "Wk 3", value = 14, targetValue = 15, barLabel = "3×14", sortOrder = 2),
            ProgressEntryEntity(exerciseName = "Push-ups", type = "reps", weekLabel = "Now", value = 15, targetValue = 15, barLabel = "3×15", sortOrder = 3),
            ProgressEntryEntity(exerciseName = "Bulgarian Split Squat", type = "reps", weekLabel = "Wk 1", value = 8, targetValue = 12, barLabel = "3×8", sortOrder = 0),
            ProgressEntryEntity(exerciseName = "Bulgarian Split Squat", type = "reps", weekLabel = "Wk 2", value = 10, targetValue = 12, barLabel = "3×10", sortOrder = 1),
            ProgressEntryEntity(exerciseName = "Bulgarian Split Squat", type = "reps", weekLabel = "Wk 3", value = 11, targetValue = 12, barLabel = "3×11", sortOrder = 2),
            ProgressEntryEntity(exerciseName = "Bulgarian Split Squat", type = "reps", weekLabel = "Now", value = 12, targetValue = 12, barLabel = "3×12", sortOrder = 3),
        ).forEach { dao.insertProgress(it) }
    }

    // Mutations
    suspend fun createRoutine(name: String): Long {
        val todayIso = VelonReminderScheduler.todayIso()
        return dao.insertRoutine(
            RoutineEntity(
                name = name.trim().ifEmpty { "New Routine" },
                startedLabel = VelonReminderScheduler.formatIsoShort(todayIso),
                startDateIso = todayIso,
                weeksActive = 1,
            )
        )
    }

    suspend fun updateRoutine(routine: RoutineEntity) = dao.updateRoutine(routine)

    suspend fun deleteRoutine(id: Long) {
        dao.getAllWorkouts().filter { it.routineId == id }.forEach { w ->
            dao.updateWorkout(w.copy(routineId = 0L))
        }
        dao.getAllSoloActivities().filter { it.routineId == id }.forEach { s ->
            dao.deleteSoloActivity(s.id)
        }
        dao.getAllNotes().filter { it.routineId == id }.forEach { n ->
            dao.deleteNote(n.id)
        }
        dao.getAllFlows().filter { it.routineId == id }.forEach { f ->
            dao.deleteFlow(f.id)
        }
        dao.deleteRoutine(id)
    }

    suspend fun completeRoutine(routine: RoutineEntity, sessionsText: String) {
        val completedShort = VelonReminderScheduler.formatIsoShort(VelonReminderScheduler.todayIso())
        dao.updateRoutine(
            routine.copy(
                isCompleted = true,
                completedDateLabel = "Completed $completedShort",
                completedSummaryMeta = sessionsText,
            )
        )
    }

    suspend fun saveWorkout(workout: WorkoutEntity): Long =
        if (workout.id == 0L) dao.insertWorkout(workout) else { dao.updateWorkout(workout); workout.id }

    suspend fun createNewWorkout(routineId: Long, title: String): Long {
        val allWorkouts = dao.getAllWorkouts()
        val nextOrder = (allWorkouts.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val nextRoutineOrder = if (routineId != 0L) {
            (allWorkouts.filter { it.routineId == routineId }.maxOfOrNull { it.routineSortOrder } ?: -1) + 1
        } else {
            0
        }
        val wid = dao.insertWorkout(
            WorkoutEntity(
                routineId = routineId,
                title = title,
                description = "Custom structured circuit",
                loopCount = 2,
                assignedDaysCsv = "Mon,Thu",
                reminderTime = "08:00",
                notes = "",
                sortOrder = nextOrder,
                routineSortOrder = nextRoutineOrder,
            )
        )
        dao.insertRound(RoundEntity(workoutId = wid, title = "Main Round", loopCount = 2, breakSec = 60, sortOrder = 0))
        return wid
    }

    suspend fun assignWorkoutToRoutine(workout: WorkoutEntity, routineId: Long) {
        val nextRoutineOrder = if (routineId != 0L) {
            (dao.getAllWorkouts()
                .filter { it.routineId == routineId && it.id != workout.id }
                .maxOfOrNull { it.routineSortOrder } ?: -1) + 1
        } else {
            0
        }
        dao.updateWorkout(workout.copy(routineId = routineId, routineSortOrder = nextRoutineOrder))
        if (routineId == 0L) {
            removeWorkoutFromFlows(workout.id)
        }
    }

    suspend fun reorderRoutineWorkouts(orderedWorkouts: List<WorkoutEntity>) {
        if (orderedWorkouts.isEmpty()) return
        dao.updateWorkouts(orderedWorkouts.mapIndexed { idx, workout -> workout.copy(routineSortOrder = idx) })
    }

    suspend fun deleteWorkout(id: Long) {
        val roundsToDelete = dao.getAllRounds().filter { it.workoutId == id }
        val roundIds = roundsToDelete.map { it.id }.toSet()
        dao.getAllExercises().filter { it.roundId in roundIds }.forEach { dao.deleteExercise(it.id) }
        roundsToDelete.forEach { dao.deleteRound(it.id) }
        dao.deleteWorkout(id)
        removeWorkoutFromFlows(id)
    }

    private suspend fun removeWorkoutFromFlows(workoutId: Long) {
        dao.getAllFlows().forEach { flow ->
            val ids = flow.orderedWorkoutIds()
            if (workoutId in ids) {
                val filtered = ids.filter { it != workoutId }
                dao.updateFlow(flow.copy(workoutIdsCsv = filtered.joinToString(",")))
            }
        }
    }

    suspend fun saveFlow(flow: WorkoutFlowEntity): Long =
        if (flow.id == 0L) dao.insertFlow(flow) else { dao.updateFlow(flow); flow.id }

    suspend fun deleteFlow(id: Long) = dao.deleteFlow(id)

    suspend fun reorderWorkouts(orderedWorkouts: List<WorkoutEntity>) {
        if (orderedWorkouts.isEmpty()) return
        dao.updateWorkouts(orderedWorkouts.mapIndexed { idx, workout -> workout.copy(sortOrder = idx) })
    }

    suspend fun insertRound(round: RoundEntity): Long = dao.insertRound(round)
    suspend fun updateRound(round: RoundEntity) = dao.updateRound(round)
    suspend fun deleteRound(id: Long) {
        dao.getAllExercises().filter { it.roundId == id }.forEach { dao.deleteExercise(it.id) }
        dao.deleteRound(id)
    }

    suspend fun reorderRounds(orderedRounds: List<RoundEntity>) {
        if (orderedRounds.isEmpty()) return
        dao.updateRounds(orderedRounds.mapIndexed { idx, round -> round.copy(sortOrder = idx) })
    }

    suspend fun insertExercise(exercise: ExerciseEntity): Long = dao.insertExercise(exercise)
    suspend fun updateExercise(exercise: ExerciseEntity) = dao.updateExercise(exercise)
    suspend fun deleteExercise(id: Long) = dao.deleteExercise(id)

    suspend fun reorderExercises(orderedExercises: List<ExerciseEntity>) {
        if (orderedExercises.isEmpty()) return
        dao.updateExercises(orderedExercises.mapIndexed { idx, ex -> ex.copy(sortOrder = idx) })
    }

    suspend fun insertSoloActivity(solo: SoloActivityEntity): Long = dao.insertSoloActivity(solo)
    suspend fun updateSoloActivity(solo: SoloActivityEntity) = dao.updateSoloActivity(solo)
    suspend fun deleteSoloActivity(id: Long) = dao.deleteSoloActivity(id)

    suspend fun insertNote(note: RoutineNoteEntity): Long = dao.insertNote(note)
    suspend fun updateNote(note: RoutineNoteEntity) = dao.updateNote(note)
    suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    suspend fun insertQuote(text: String): Long =
        dao.insertQuote(MotivationQuoteEntity(text = text.trim()))
    suspend fun updateQuote(quote: MotivationQuoteEntity) = dao.updateQuote(quote)
    suspend fun deleteQuote(id: Long) = dao.deleteQuote(id)

    suspend fun recordSession(
        log: SessionLogEntity,
        countTowardGoal: Boolean = true,
        incrementGoalStat: Boolean = countTowardGoal,
    ) {
        dao.insertSessionLog(log.copy(countedForGoal = countTowardGoal))
        val mins = if (log.durationSec > 0) (log.durationSec / 60).coerceAtLeast(1) else 0
        prefs.recordSessionStats(addedMinutes = mins, incrementGoalCount = incrementGoalStat)
    }

    suspend fun adjustWeeklySessionsDone(delta: Int) = prefs.adjustWeeklySessionsDone(delta)

    suspend fun setTheme(themeId: String) = prefs.setTheme(themeId)
    suspend fun setDarkMode(isDark: Boolean) = prefs.setDarkMode(isDark)
    suspend fun setSoundCues(enabled: Boolean) = prefs.setSoundCues(enabled)
    suspend fun setAutoRotate(enabled: Boolean) = prefs.setAutoRotate(enabled)
    suspend fun setKeepAwake(enabled: Boolean) = prefs.setKeepAwake(enabled)
    suspend fun setQuoteState(mode: String, quoteId: Long) = prefs.setQuoteState(mode, quoteId)

    suspend fun getAllRoutines(): List<RoutineEntity> = dao.getAllRoutines()
    suspend fun getAllWorkouts(): List<WorkoutEntity> = dao.getAllWorkouts()
    suspend fun getAllFlows(): List<WorkoutFlowEntity> = dao.getAllFlows()
    suspend fun getAllSoloActivities(): List<SoloActivityEntity> = dao.getAllSoloActivities()

    suspend fun exportBackupJson(): String = VelonBackupHelper.exportJson(dao)
    suspend fun importBackupJson(json: String): Boolean = VelonBackupHelper.importJson(dao, json)
}
