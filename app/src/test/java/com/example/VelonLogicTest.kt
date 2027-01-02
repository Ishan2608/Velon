package com.example

import com.example.data.ExerciseEntity
import com.example.data.RoundEntity
import com.example.data.RoutineEntity
import com.example.data.SessionLogEntity
import com.example.data.SoloActivityEntity
import com.example.data.WorkoutEntity
import com.example.data.computeStreakDays
import com.example.data.isDoneInLogs
import com.example.data.isFutureStart
import com.example.domain.WorkoutPlanning
import com.example.util.VelonDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VelonLogicTest {

    private fun millisDaysAgo(daysBack: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysBack)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun logAt(
        millis: Long,
        title: String = "Full Body Activation",
        workoutId: Long = 1L,
        countedForGoal: Boolean = false,
        isManualEntry: Boolean = false,
    ) = SessionLogEntity(
        routineId = 0L,
        workoutTitle = title,
        durationSec = 600,
        loopsCompleted = 1,
        repsLogged = 0,
        completedAtMillis = millis,
        workoutId = workoutId,
        isManualEntry = isManualEntry,
        countedForGoal = countedForGoal,
    )

    @Test
    fun computeStreakDays_countsNonMainAndDeduplicatesSameDay() {
        val logs = listOf(
            logAt(millisDaysAgo(0, hour = 8), title = "Warmup", countedForGoal = false),
            logAt(millisDaysAgo(0, hour = 12), title = "LISS Cardio", workoutId = 0L, countedForGoal = false),
            logAt(millisDaysAgo(0, hour = 19), title = "Cool Down", countedForGoal = false),
        )
        assertEquals(1, computeStreakDays(logs))
    }

    @Test
    fun computeStreakDays_handlesConsecutiveDaysYesterdayAliveAndGaps() {
        val consecutive = listOf(
            logAt(millisDaysAgo(0)),
            logAt(millisDaysAgo(1)),
            logAt(millisDaysAgo(2)),
        )
        assertEquals(3, computeStreakDays(consecutive))

        val yesterdayOnly = listOf(
            logAt(millisDaysAgo(1)),
            logAt(millisDaysAgo(2)),
        )
        assertEquals(2, computeStreakDays(yesterdayOnly))

        val broken = listOf(
            logAt(millisDaysAgo(2)),
            logAt(millisDaysAgo(3)),
        )
        assertEquals(0, computeStreakDays(broken))
        assertEquals(0, computeStreakDays(emptyList()))
    }

    @Test
    fun soloActivity_isDoneInLogs_matchesTodayOnlyAndIgnoresWorkoutsOrManualEntries() {
        val (dayStart, dayEnd) = VelonDateUtils.todayBoundsMillis()
        val solo = SoloActivityEntity(
            routineId = 0L,
            name = "LISS Cardio",
            durationMin = 40,
            isCompletedToday = true, // stale flag should not affect log-based check
        )

        val yesterdayLogs = listOf(
            logAt(millisDaysAgo(1), title = "LISS Cardio", workoutId = 0L),
        )
        assertFalse(solo.isDoneInLogs(yesterdayLogs, dayStart, dayEnd))

        val ignoredTodayLogs = listOf(
            logAt(millisDaysAgo(0, hour = 9), title = "LISS Cardio", workoutId = 5L),
            logAt(millisDaysAgo(0, hour = 10), title = "LISS Cardio", workoutId = 0L, isManualEntry = true),
            logAt(millisDaysAgo(0, hour = 11), title = "Other Solo", workoutId = 0L),
        )
        assertFalse(solo.isDoneInLogs(ignoredTodayLogs, dayStart, dayEnd))

        val matchingTodayLogs = listOf(
            logAt(millisDaysAgo(0, hour = 11), title = "liss cardio", workoutId = 0L),
        )
        assertTrue(solo.isDoneInLogs(matchingTodayLogs, dayStart, dayEnd))
    }

    @Test
    fun dateUtils_strictlyValidatesIsoDatesAndTodayBounds() {
        assertNotNull(VelonDateUtils.parseIsoToCalendar("2026-02-28"))
        assertNull(VelonDateUtils.parseIsoToCalendar("2026-02-31"))
        assertNull(VelonDateUtils.parseIsoToCalendar("2026-13-01"))
        assertNull(VelonDateUtils.parseIsoToCalendar("not-a-date"))

        val (start, end) = VelonDateUtils.todayBoundsMillis()
        assertTrue(start < end)
        assertTrue(System.currentTimeMillis() in start until end)
    }

    @Test
    fun workoutPlanning_buildsOrderedStepsWithZeroBreakOnFinalStep() {
        val workout = WorkoutEntity(id = 10L, routineId = 0L, title = "Test", loopCount = 2)
        val rounds = listOf(
            RoundEntity(id = 2L, workoutId = 10L, title = "R2", loopCount = 1, breakSec = 15, sortOrder = 1),
            RoundEntity(id = 1L, workoutId = 10L, title = "R1", loopCount = 1, breakSec = 10, sortOrder = 0),
        )
        val exercises = listOf(
            ExerciseEntity(id = 11L, roundId = 1L, name = "A", type = "timed", workSec = 30, breakSec = 5, sortOrder = 0),
            ExerciseEntity(id = 12L, roundId = 2L, name = "B", type = "timed", workSec = 45, breakSec = 0, sortOrder = 0),
        )

        val steps = WorkoutPlanning.buildPlayerSteps(workout, rounds, exercises)
        assertEquals(4, steps.size)
        assertEquals("A", steps[0].exercise.name)
        assertEquals(10, steps[0].roundBreakAfterSec)
        assertEquals("B", steps[1].exercise.name)
        assertEquals(15, steps[1].roundBreakAfterSec)
        assertEquals("A", steps[2].exercise.name)
        assertEquals(10, steps[2].roundBreakAfterSec)
        assertEquals("B", steps[3].exercise.name)
        assertEquals(0, steps[3].roundBreakAfterSec)

        val (mins, exerciseCount) = WorkoutPlanning.estimateWorkoutMinutes(workout, rounds, exercises)
        assertEquals(2, exerciseCount)
        assertEquals(3, mins) // ((35+10) + (45+15)) * 2 = 210s -> 3 min
    }

    @Test
    fun routine_isFutureStart_checksStrictComparison() {
        val today = "2027-01-02"
        assertFalse(RoutineEntity(name = "A", startDateIso = "2027-01-01").isFutureStart(today))
        assertFalse(RoutineEntity(name = "B", startDateIso = "2027-01-02").isFutureStart(today))
        assertTrue(RoutineEntity(name = "C", startDateIso = "2027-01-03").isFutureStart(today))
    }
}
