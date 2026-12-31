package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VelonDao {
    // Routines
    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllRoutines(): List<RoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM routines")
    suspend fun clearRoutines()

    // Workouts
    @Query("SELECT * FROM workouts ORDER BY sortOrder ASC, id ASC")
    fun observeWorkouts(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWorkouts(): List<WorkoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Update
    suspend fun updateWorkout(workout: WorkoutEntity)

    @Update
    suspend fun updateWorkouts(workouts: List<WorkoutEntity>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    @Query("DELETE FROM workouts")
    suspend fun clearWorkouts()

    // Rounds
    @Query("SELECT * FROM rounds ORDER BY sortOrder ASC, id ASC")
    fun observeRounds(): Flow<List<RoundEntity>>

    @Query("SELECT * FROM rounds ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllRounds(): List<RoundEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRound(round: RoundEntity): Long

    @Update
    suspend fun updateRound(round: RoundEntity)

    @Update
    suspend fun updateRounds(rounds: List<RoundEntity>)

    @Query("DELETE FROM rounds WHERE id = :id")
    suspend fun deleteRound(id: Long)

    @Query("DELETE FROM rounds")
    suspend fun clearRounds()

    // Exercises
    @Query("SELECT * FROM exercises ORDER BY sortOrder ASC, id ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Update
    suspend fun updateExercises(exercises: List<ExerciseEntity>)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteExercise(id: Long)

    @Query("DELETE FROM exercises")
    suspend fun clearExercises()

    // Solo Activities
    @Query("SELECT * FROM solo_activities ORDER BY sortOrder ASC, id ASC")
    fun observeSoloActivities(): Flow<List<SoloActivityEntity>>

    @Query("SELECT * FROM solo_activities ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllSoloActivities(): List<SoloActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoloActivity(solo: SoloActivityEntity): Long

    @Update
    suspend fun updateSoloActivity(solo: SoloActivityEntity)

    @Query("DELETE FROM solo_activities WHERE id = :id")
    suspend fun deleteSoloActivity(id: Long)

    @Query("UPDATE solo_activities SET isCompletedToday = 0, loggedCount = 0")
    suspend fun resetSoloProgress()

    @Query("DELETE FROM solo_activities")
    suspend fun clearSoloActivities()

    // Notes
    @Query("SELECT * FROM routine_notes ORDER BY sortOrder ASC, id ASC")
    fun observeNotes(): Flow<List<RoutineNoteEntity>>

    @Query("SELECT * FROM routine_notes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllNotes(): List<RoutineNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: RoutineNoteEntity): Long

    @Update
    suspend fun updateNote(note: RoutineNoteEntity)

    @Query("DELETE FROM routine_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("UPDATE routine_notes SET currentCount = 0, yesNoValue = 0, adherenceLogged = 0")
    suspend fun resetNoteProgress()

    @Query("DELETE FROM routine_notes")
    suspend fun clearNotes()

    // Daily Note / Constraint Logs
    @Query("SELECT * FROM routine_note_daily_logs ORDER BY dateIso DESC, id DESC")
    fun observeNoteDailyLogs(): Flow<List<RoutineNoteDailyLogEntity>>

    @Query("SELECT * FROM routine_note_daily_logs ORDER BY dateIso DESC, id DESC")
    suspend fun getAllNoteDailyLogs(): List<RoutineNoteDailyLogEntity>

    @Query("SELECT * FROM routine_note_daily_logs WHERE noteId = :noteId AND dateIso = :dateIso LIMIT 1")
    suspend fun getNoteDailyLog(noteId: Long, dateIso: String): RoutineNoteDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNoteDailyLog(log: RoutineNoteDailyLogEntity): Long

    @Query("DELETE FROM routine_note_daily_logs WHERE noteId = :noteId")
    suspend fun deleteNoteDailyLogsForNote(noteId: Long)

    @Query("DELETE FROM routine_note_daily_logs")
    suspend fun clearNoteDailyLogs()

    // Quotes
    @Query("SELECT * FROM quotes ORDER BY sortOrder ASC, id ASC")
    fun observeQuotes(): Flow<List<MotivationQuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllQuotes(): List<MotivationQuoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuote(quote: MotivationQuoteEntity): Long

    @Update
    suspend fun updateQuote(quote: MotivationQuoteEntity)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteQuote(id: Long)

    @Query("DELETE FROM quotes")
    suspend fun clearQuotes()

    // Progress
    @Query("SELECT * FROM progress_entries ORDER BY sortOrder ASC, id ASC")
    fun observeProgress(): Flow<List<ProgressEntryEntity>>

    @Query("SELECT * FROM progress_entries ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllProgress(): List<ProgressEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(entry: ProgressEntryEntity): Long

    @Query("DELETE FROM progress_entries WHERE id = :id")
    suspend fun deleteProgress(id: Long)

    @Query("DELETE FROM progress_entries")
    suspend fun clearProgress()

    // Session Logs
    @Query("SELECT * FROM session_logs ORDER BY completedAtMillis DESC")
    fun observeSessionLogs(): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM session_logs ORDER BY completedAtMillis DESC")
    suspend fun getAllSessionLogs(): List<SessionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionLog(log: SessionLogEntity): Long

    @Query("DELETE FROM session_logs WHERE id = :id")
    suspend fun deleteSessionLog(id: Long)

    @Query("DELETE FROM session_logs")
    suspend fun clearSessionLogs()

    // Workout Flows
    @Query("SELECT * FROM workout_flows ORDER BY sortOrder ASC, id ASC")
    fun observeFlows(): Flow<List<WorkoutFlowEntity>>

    @Query("SELECT * FROM workout_flows ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllFlows(): List<WorkoutFlowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlow(flow: WorkoutFlowEntity): Long

    @Update
    suspend fun updateFlow(flow: WorkoutFlowEntity)

    @Query("DELETE FROM workout_flows WHERE id = :id")
    suspend fun deleteFlow(id: Long)

    @Query("DELETE FROM workout_flows")
    suspend fun clearFlows()

    // Tracked Values
    @Query("SELECT * FROM tracked_values ORDER BY sortOrder ASC, id ASC")
    fun observeTrackedValues(): Flow<List<TrackedValueEntity>>

    @Query("SELECT * FROM tracked_values ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTrackedValues(): List<TrackedValueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackedValue(value: TrackedValueEntity): Long

    @Update
    suspend fun updateTrackedValue(value: TrackedValueEntity)

    @Query("DELETE FROM tracked_values WHERE id = :id")
    suspend fun deleteTrackedValue(id: Long)

    @Query("DELETE FROM tracked_values")
    suspend fun clearTrackedValues()

    // Tracked Value Entries
    @Query("SELECT * FROM tracked_value_entries ORDER BY dateIso ASC, recordedAtMillis ASC, id ASC")
    fun observeTrackedValueEntries(): Flow<List<TrackedValueEntryEntity>>

    @Query("SELECT * FROM tracked_value_entries ORDER BY dateIso ASC, recordedAtMillis ASC, id ASC")
    suspend fun getAllTrackedValueEntries(): List<TrackedValueEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackedValueEntry(entry: TrackedValueEntryEntity): Long

    @Query("DELETE FROM tracked_value_entries WHERE id = :id")
    suspend fun deleteTrackedValueEntry(id: Long)

    @Query("DELETE FROM tracked_value_entries WHERE valueId = :valueId")
    suspend fun deleteTrackedValueEntriesForValue(valueId: Long)

    @Query("DELETE FROM tracked_value_entries")
    suspend fun clearTrackedValueEntries()
}
