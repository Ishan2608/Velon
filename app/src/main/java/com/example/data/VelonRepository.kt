package com.example.data

import com.example.util.VelonDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class VelonRepository(
    private val dao: VelonDao,
    private val prefs: PreferencesManager,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
) {
    val routines: Flow<List<RoutineEntity>> = dao.observeRoutines()
    val workouts: Flow<List<WorkoutEntity>> = dao.observeWorkouts()
    val rounds: Flow<List<RoundEntity>> = dao.observeRounds()
    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val soloActivities: Flow<List<SoloActivityEntity>> = dao.observeSoloActivities()
    val notes: Flow<List<RoutineNoteEntity>> = dao.observeNotes()
    val noteDailyLogs: Flow<List<RoutineNoteDailyLogEntity>> = dao.observeNoteDailyLogs()
    val quotes: Flow<List<MotivationQuoteEntity>> = dao.observeQuotes()
    val progressEntries: Flow<List<ProgressEntryEntity>> = dao.observeProgress()
    val sessionLogs: Flow<List<SessionLogEntity>> = dao.observeSessionLogs()
    val flows: Flow<List<WorkoutFlowEntity>> = dao.observeFlows()
    val trackedValues: Flow<List<TrackedValueEntity>> = dao.observeTrackedValues()
    val trackedValueEntries: Flow<List<TrackedValueEntryEntity>> = dao.observeTrackedValueEntries()
    val preferences: Flow<VelonPreferences> = prefs.preferences

    companion object {
        val BUILT_IN_QUOTES = listOf(
            "No man is free who is not master of himself.",
            "Decisions, not conditions, determine what a man is.",
            "Circumstances don't make the man, they only reveal him to himself.",
            "Discipline is the highest form of self love. It shows the respect and dedication you have for your goals",
        )
    }

    suspend fun seedIfEmpty() {
        if (!prefs.isInitialized()) {
            seedDefaultData()
            prefs.setInitialized(true)
            prefs.setProgressSeedCleanupDone(true)
            prefs.setDefaultQuotesSeeded(true)
            prefs.setCleanSlateDefaultDone(true)
            prefs.setDefaultWorkoutsSeeded(true)
        } else {
            if (!prefs.isProgressSeedCleanupDone()) {
                cleanupLegacySeededProgressEntries()
                prefs.setProgressSeedCleanupDone(true)
            }
            if (!prefs.isCleanSlateDefaultDone()) {
                removeLegacySeededSampleData()
                ensureDefaultQuotesPresent()
                prefs.setCleanSlateDefaultDone(true)
                prefs.setDefaultQuotesSeeded(true)
            } else if (!prefs.isDefaultQuotesSeeded()) {
                ensureDefaultQuotesPresent()
                prefs.setDefaultQuotesSeeded(true)
            }
            if (!prefs.isDefaultWorkoutsSeeded()) {
                seedDefaultWorkoutsAndSolo(skipIfExisting = true)
                prefs.setDefaultWorkoutsSeeded(true)
            }
        }
    }

    private suspend fun seedBuiltInQuotes(setPrefs: Boolean = true): Long {
        var firstId = 0L
        BUILT_IN_QUOTES.forEachIndexed { idx, text ->
            val id = dao.insertQuote(MotivationQuoteEntity(text = text, sortOrder = idx))
            if (idx == 0) firstId = id
        }
        if (setPrefs) {
            prefs.setQuoteState("shuffle", firstId)
        }
        return firstId
    }

    private suspend fun ensureDefaultQuotesPresent() {
        val existing = dao.getAllQuotes()
        val existingNormalized = existing.map { it.text.trim().lowercase() }.toSet()
        var nextSort = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        var firstAddedId = 0L
        BUILT_IN_QUOTES.forEach { text ->
            if (text.trim().lowercase() !in existingNormalized) {
                val id = dao.insertQuote(MotivationQuoteEntity(text = text, sortOrder = nextSort++))
                if (firstAddedId == 0L) firstAddedId = id
            }
        }
        if (existing.isEmpty() && firstAddedId != 0L) {
            prefs.setQuoteState("shuffle", firstAddedId)
        }
    }

    private suspend fun cleanupLegacySeededProgressEntries() {
        // Exact signatures of the old hardcoded example progress rows seeded in earlier builds.
        val legacyRows = setOf(
            Triple("Forearm Plank", "Wk 1 (45s)", 45 to 60),
            Triple("Forearm Plank", "Wk 2 (50s)", 50 to 60),
            Triple("Forearm Plank", "Wk 3 (55s)", 55 to 60),
            Triple("Forearm Plank", "Now (60s)", 60 to 60),
            Triple("Wall Sit", "Wk 1 (40s)", 40 to 60),
            Triple("Wall Sit", "Wk 2 (48s)", 48 to 60),
            Triple("Wall Sit", "Wk 3 (54s)", 54 to 60),
            Triple("Wall Sit", "Now (60s)", 60 to 60),
            Triple("Jumping Jacks", "Wk 1 (30s)", 30 to 60),
            Triple("Jumping Jacks", "Wk 2 (35s)", 35 to 60),
            Triple("Jumping Jacks", "Wk 3 (40s)", 40 to 60),
            Triple("Jumping Jacks", "Now (45s)", 45 to 60),
            Triple("Push-ups", "Wk 1", 10 to 15),
            Triple("Push-ups", "Wk 2", 12 to 15),
            Triple("Push-ups", "Wk 3", 14 to 15),
            Triple("Push-ups", "Now", 15 to 15),
            Triple("Bulgarian Split Squat", "Wk 1", 8 to 12),
            Triple("Bulgarian Split Squat", "Wk 2", 10 to 12),
            Triple("Bulgarian Split Squat", "Wk 3", 11 to 12),
            Triple("Bulgarian Split Squat", "Now", 12 to 12),
        )
        dao.getAllProgress().forEach { entry ->
            if (Triple(entry.exerciseName, entry.weekLabel, entry.value to entry.targetValue) in legacyRows) {
                dao.deleteProgress(entry.id)
            }
        }
    }

    suspend fun cleanSlate() {
        var firstQuoteId = 0L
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
            dao.clearProgress()
            dao.clearSessionLogs()
            dao.clearTrackedValueEntries()
            dao.clearTrackedValues()
            firstQuoteId = seedBuiltInQuotes(setPrefs = false)
        }
        prefs.clearAllStats()
        if (firstQuoteId != 0L) {
            prefs.setQuoteState("shuffle", firstQuoteId)
        }
        prefs.setDefaultQuotesSeeded(true)
        prefs.setDefaultWorkoutsSeeded(true)
    }

    suspend fun resetProgress() {
        runInTransaction {
            dao.clearSessionLogs()
            dao.clearProgress()
            dao.clearNoteDailyLogs()
            dao.clearTrackedValueEntries()
            dao.resetSoloProgress()
            dao.resetNoteProgress()
        }
        prefs.resetProgressStats()
    }

    private suspend fun removeLegacySeededSampleData() {
        val legacyRoutineNames = setOf(
            "Strength & Mobility",
            "Morning Cut",
            "4-Week Foundation",
            "Couch to 5K Walk",
        )
        val legacyWorkoutTitles = setOf(
            "Isometric Holds",
            "Upper Power & Core",
            "Metabolic Ignition",
        )
        val legacySoloNames = setOf(
            "40-Min Brisk Walk",
            "20-Min Mobility Flow",
            "45-Min Easy Walk",
            "30-Min Incline Walk",
        )
        val legacyNotePrompts = setOf(
            "Walk after each meal",
            "Avoided sugar in tea today?",
            "Drink 3L water",
        )

        val routinesToDelete = dao.getAllRoutines().filter { it.name in legacyRoutineNames }
        val legacyRoutineIds = routinesToDelete.map { it.id }.toSet()

        dao.getAllWorkouts()
            .filter { it.title in legacyWorkoutTitles || it.routineId in legacyRoutineIds }
            .forEach { w -> deleteWorkout(w.id) }

        dao.getAllSoloActivities()
            .filter { it.name in legacySoloNames || it.routineId in legacyRoutineIds }
            .forEach { s -> dao.deleteSoloActivity(s.id) }

        dao.getAllNotes()
            .filter { it.prompt in legacyNotePrompts || it.routineId in legacyRoutineIds }
            .forEach { n -> deleteNote(n.id) }

        dao.getAllFlows()
            .filter { it.routineId in legacyRoutineIds }
            .forEach { f -> dao.deleteFlow(f.id) }

        routinesToDelete.forEach { r -> dao.deleteRoutine(r.id) }

        cleanupLegacySeededProgressEntries()

        if (dao.getAllSessionLogs().isEmpty()) {
            prefs.clearAllStats()
        }
    }

    private suspend fun seedDefaultData() {
        seedBuiltInQuotes()
        seedDefaultWorkoutsAndSolo(skipIfExisting = false)
    }

    private data class DefaultExerciseSpec(
        val name: String,
        val type: String = "timed",
        val workSec: Int = 30,
        val breakSec: Int = 0,
        val sets: Int = 1,
        val targetReps: Int = 1,
    )

    private data class DefaultRoundSpec(
        val title: String,
        val breakSec: Int,
        val exercises: List<DefaultExerciseSpec>,
    )

    private data class DefaultWorkoutSpec(
        val title: String,
        val description: String,
        val tag: String,
        val loopCount: Int = 1,
        val rounds: List<DefaultRoundSpec>,
    )

    private suspend fun seedDefaultWorkoutsAndSolo(skipIfExisting: Boolean) {
        val defaultWorkouts = listOf(
            DefaultWorkoutSpec(
                title = "Full Body Activation",
                description = "Full-body warm-up mobility and quick cardio activation",
                tag = "Warm Up",
                loopCount = 1,
                rounds = listOf(
                    DefaultRoundSpec(
                        title = "Upper Body",
                        breakSec = 10,
                        exercises = listOf(
                            DefaultExerciseSpec("Neck Rolls", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Arm Circles", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Torso Twists", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Side Logs", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Knee Hugs", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Cobra 2 Child Pose", workSec = 30, breakSec = 0),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Lower Body",
                        breakSec = 15,
                        exercises = listOf(
                            DefaultExerciseSpec("Crescent Lunges", workSec = 45, breakSec = 10),
                            DefaultExerciseSpec("Deep Squat", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Hamstring Stretch", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Toe Raises", workSec = 30, breakSec = 5),
                            DefaultExerciseSpec("Cossacks", workSec = 30, breakSec = 0),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Quick Rush",
                        breakSec = 0,
                        exercises = listOf(
                            DefaultExerciseSpec("Jumping Jacks", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Jump Ropes", workSec = 30, breakSec = 0),
                        ),
                    ),
                ),
            ),
            DefaultWorkoutSpec(
                title = "Full Body Strength",
                description = "Strength training with dumbbells targeting full body",
                tag = "Main",
                loopCount = 2,
                rounds = listOf(
                    DefaultRoundSpec(
                        title = "Round 1",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Push-Ups", type = "reps", sets = 2, targetReps = 10, breakSec = 30),
                            DefaultExerciseSpec("Bicep Curls", type = "reps", sets = 3, targetReps = 15, breakSec = 30),
                            DefaultExerciseSpec("Squats", type = "reps", sets = 3, targetReps = 15, breakSec = 30),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Round 2",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Shoulder Press", type = "reps", sets = 3, targetReps = 12, breakSec = 30),
                            DefaultExerciseSpec("Renegade Rows", type = "reps", sets = 3, targetReps = 15, breakSec = 30),
                            DefaultExerciseSpec("Lunges", type = "reps", sets = 2, targetReps = 10, breakSec = 30),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Round 3",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Crunches", type = "timed", workSec = 30, breakSec = 20),
                            DefaultExerciseSpec("Knee Tuck Ins", type = "timed", workSec = 30, breakSec = 20),
                            DefaultExerciseSpec("Heel Touches", type = "timed", workSec = 30, breakSec = 10),
                        ),
                    ),
                ),
            ),
            DefaultWorkoutSpec(
                title = "Isometric Holds",
                description = "Three rounds of 60-second static strength holds",
                tag = "Main",
                loopCount = 1,
                rounds = listOf(
                    DefaultRoundSpec(
                        title = "Round 1",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Lower Plank", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Naukasana", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Glute bridge", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Push-Up Hold", workSec = 60, breakSec = 0),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Round 2",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Horse Stance", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Bear Stance", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Wall Sit", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Iron Bridge", workSec = 60, breakSec = 0),
                        ),
                    ),
                    DefaultRoundSpec(
                        title = "Round 3",
                        breakSec = 60,
                        exercises = listOf(
                            DefaultExerciseSpec("Side Plank [L]", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Side Plank [R]", workSec = 60, breakSec = 30),
                            DefaultExerciseSpec("Higher Plank", workSec = 60, breakSec = 0),
                        ),
                    ),
                ),
            ),
            DefaultWorkoutSpec(
                title = "Cool Down",
                description = "Gentle post-session recovery stretches",
                tag = "Cool Down",
                loopCount = 1,
                rounds = listOf(
                    DefaultRoundSpec(
                        title = "Main",
                        breakSec = 0,
                        exercises = listOf(
                            DefaultExerciseSpec("Cat Cow", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Child Pose", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Cat Stretch", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Butterfly", workSec = 30, breakSec = 10),
                            DefaultExerciseSpec("Quad Stretch", workSec = 30, breakSec = 0),
                        ),
                    ),
                ),
            ),
        )

        val existingWorkouts = if (skipIfExisting) dao.getAllWorkouts() else emptyList()
        val existingByTitle = existingWorkouts.associateBy { it.title.trim().lowercase() }

        defaultWorkouts.forEachIndexed { desiredOrder, wSpec ->
            val key = wSpec.title.trim().lowercase()
            val existing = existingByTitle[key]
            if (skipIfExisting && existing != null) {
                if (existing.sortOrder != desiredOrder) {
                    dao.updateWorkout(existing.copy(sortOrder = desiredOrder))
                }
                return@forEachIndexed
            }
            val workoutId = dao.insertWorkout(
                WorkoutEntity(
                    routineId = 0L,
                    title = wSpec.title,
                    description = wSpec.description,
                    loopCount = wSpec.loopCount,
                    assignedDaysCsv = "Mon,Wed,Fri",
                    reminderTime = "07:30",
                    notes = "",
                    sortOrder = desiredOrder,
                    routineSortOrder = 0,
                    tag = wSpec.tag,
                ),
            )
            wSpec.rounds.forEachIndexed { rIdx, rSpec ->
                val roundId = dao.insertRound(
                    RoundEntity(
                        workoutId = workoutId,
                        title = rSpec.title,
                        loopCount = 1,
                        breakSec = rSpec.breakSec,
                        sortOrder = rIdx,
                    ),
                )
                rSpec.exercises.forEachIndexed { eIdx, eSpec ->
                    dao.insertExercise(
                        ExerciseEntity(
                            roundId = roundId,
                            name = eSpec.name,
                            type = eSpec.type,
                            workSec = eSpec.workSec,
                            breakSec = eSpec.breakSec,
                            sets = eSpec.sets,
                            targetReps = eSpec.targetReps,
                            sortOrder = eIdx,
                        ),
                    )
                }
            }
        }

        // Keep any non-default workouts after the 4 default ones on upgrade.
        if (skipIfExisting) {
            val defaultKeys = defaultWorkouts.map { it.title.trim().lowercase() }.toSet()
            var customOrder = defaultWorkouts.size
            existingWorkouts
                .filter { it.title.trim().lowercase() !in defaultKeys }
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                .forEach { w ->
                    if (w.sortOrder != customOrder) {
                        dao.updateWorkout(w.copy(sortOrder = customOrder))
                    }
                    customOrder++
                }
        }

        val existingSolos = if (skipIfExisting) dao.getAllSoloActivities() else emptyList()
        val hasLissCardio = existingSolos.any { it.name.trim().equals("LISS Cardio", ignoreCase = true) }
        if (!hasLissCardio) {
            val nextSoloOrder = (existingSolos.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertSoloActivity(
                SoloActivityEntity(
                    routineId = 0L,
                    name = "LISS Cardio",
                    durationMin = 40,
                    subtitle = "Low-intensity steady state",
                    assignedDaysCsv = "Tue,Thu,Sat",
                    isCompletedToday = false,
                    loggedCount = 0,
                    weeklyGoal = 3,
                    sortOrder = nextSoloOrder,
                    musicTracksJson = "[]",
                    loopMusic = true,
                    reminderTime = "07:30",
                ),
            )
        }
    }

    // Mutations
    suspend fun createRoutine(name: String): Long {
        val todayIso = VelonDateUtils.todayIso()
        return dao.insertRoutine(
            RoutineEntity(
                name = name.trim().ifEmpty { "New Routine" },
                startedLabel = VelonDateUtils.formatIsoShort(todayIso),
                startDateIso = todayIso,
                weeksActive = 1,
            )
        )
    }

    suspend fun updateRoutine(routine: RoutineEntity) = dao.updateRoutine(routine)

    suspend fun deleteRoutine(id: Long) = runInTransaction {
        dao.getAllWorkouts().filter { it.routineId == id }.forEach { w ->
            dao.updateWorkout(w.copy(routineId = 0L))
        }
        dao.getAllSoloActivities().filter { it.routineId == id }.forEach { s ->
            dao.updateSoloActivity(s.copy(routineId = 0L))
        }
        dao.getAllNotes().filter { it.routineId == id }.forEach { n ->
            deleteNote(n.id)
        }
        dao.getAllFlows().filter { it.routineId == id }.forEach { f ->
            dao.deleteFlow(f.id)
        }
        dao.deleteRoutine(id)
    }

    suspend fun completeRoutine(routine: RoutineEntity, sessionsText: String) {
        val completedShort = VelonDateUtils.formatIsoShort(VelonDateUtils.todayIso())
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

    suspend fun getAllProgress(): List<ProgressEntryEntity> = dao.getAllProgress()
    suspend fun insertProgress(entry: ProgressEntryEntity): Long = dao.insertProgress(entry)

    suspend fun insertNote(note: RoutineNoteEntity): Long = dao.insertNote(note)
    suspend fun updateNote(note: RoutineNoteEntity) = dao.updateNote(note)
    suspend fun deleteNote(id: Long) {
        dao.deleteNoteDailyLogsForNote(id)
        dao.deleteNote(id)
    }

    suspend fun getNoteDailyLog(noteId: Long, dateIso: String): RoutineNoteDailyLogEntity? =
        dao.getNoteDailyLog(noteId, dateIso)

    suspend fun upsertNoteDailyLog(log: RoutineNoteDailyLogEntity): Long =
        dao.upsertNoteDailyLog(log)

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
        val streak = computeStreakDays(dao.getAllSessionLogs())
        prefs.recordSessionStats(
            addedMinutes = mins,
            incrementGoalCount = incrementGoalStat,
            streakDays = streak,
        )
    }

    suspend fun hasTodaySoloSessionLog(soloName: String, dayStartMs: Long, dayEndMs: Long): Boolean =
        dao.getAllSessionLogs().any { it.matchesSoloActivity(soloName, dayStartMs, dayEndMs) }

    suspend fun removeTodaySoloSessionLogs(soloName: String, dayStartMs: Long, dayEndMs: Long) {
        val matching = dao.getAllSessionLogs().filter { it.matchesSoloActivity(soloName, dayStartMs, dayEndMs) }
        if (matching.isEmpty()) return
        var removedMins = 0
        matching.forEach { log ->
            dao.deleteSessionLog(log.id)
            if (log.durationSec > 0) {
                removedMins += (log.durationSec / 60).coerceAtLeast(1)
            }
        }
        val streak = computeStreakDays(dao.getAllSessionLogs())
        prefs.syncSessionStatsOnRemove(removedMinutes = removedMins, streakDays = streak)
    }

    suspend fun reconcileDailySoloFlags() {
        val (dayStartMs, dayEndMs) = VelonDateUtils.todayBoundsMillis()
        runInTransaction {
            val logs = dao.getAllSessionLogs()
            dao.getAllSoloActivities().forEach { solo ->
                val doneToday = solo.isDoneInLogs(logs, dayStartMs, dayEndMs)
                if (solo.isCompletedToday != doneToday) {
                    dao.updateSoloActivity(solo.copy(isCompletedToday = doneToday))
                }
            }
        }
    }

    suspend fun adjustWeeklySessionsDone(delta: Int) = prefs.adjustWeeklySessionsDone(delta)

    suspend fun setDarkMode(isDark: Boolean) = prefs.setDarkMode(isDark)
    suspend fun setSoundCues(enabled: Boolean) = prefs.setSoundCues(enabled)
    suspend fun setAutoRotate(enabled: Boolean) = prefs.setAutoRotate(enabled)
    suspend fun setKeepAwake(enabled: Boolean) = prefs.setKeepAwake(enabled)
    suspend fun setQuoteState(mode: String, quoteId: Long) = prefs.setQuoteState(mode, quoteId)
    suspend fun setFocusTimerDuration(seconds: Int) = prefs.setFocusTimerDuration(seconds)
    suspend fun setFocusTimerMusic(tracksJson: String, loop: Boolean) = prefs.setFocusTimerMusic(tracksJson, loop)

    suspend fun getAllRoutines(): List<RoutineEntity> = dao.getAllRoutines()
    suspend fun getAllWorkouts(): List<WorkoutEntity> = dao.getAllWorkouts()
    suspend fun getAllSoloActivities(): List<SoloActivityEntity> = dao.getAllSoloActivities()

    suspend fun insertTrackedValue(value: TrackedValueEntity): Long = dao.insertTrackedValue(value)
    suspend fun updateTrackedValue(value: TrackedValueEntity) = dao.updateTrackedValue(value)
    suspend fun deleteTrackedValue(id: Long) {
        dao.deleteTrackedValueEntriesForValue(id)
        dao.deleteTrackedValue(id)
    }

    suspend fun insertTrackedValueEntry(entry: TrackedValueEntryEntity): Long = dao.insertTrackedValueEntry(entry)
    suspend fun deleteTrackedValueEntry(id: Long) = dao.deleteTrackedValueEntry(id)

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        VelonBackupHelper.exportJson(dao)
    }

    suspend fun importBackupJson(json: String): BackupImportResult = withContext(Dispatchers.IO) {
        val result = VelonBackupHelper.importJson(dao, json, runInTransaction)
        if (result is BackupImportResult.Success) {
            reconcileDailySoloFlags()
            prefs.setStreakDays(computeStreakDays(dao.getAllSessionLogs()))
        }
        result
    }
}
