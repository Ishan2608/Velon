package com.example.domain

import com.example.data.ExerciseEntity
import com.example.data.PlayerStep
import com.example.data.RoundEntity
import com.example.data.WorkoutEntity

/**
 * Pure domain helpers for workout step sequencing and duration estimation.
 * Keeping these outside the ViewModel makes them easier to reuse, maintain, and unit-test.
 */
object WorkoutPlanning {

    fun buildPlayerSteps(
        workout: WorkoutEntity,
        allRounds: List<RoundEntity>,
        allExercises: List<ExerciseEntity>,
    ): List<PlayerStep> {
        val wRounds = allRounds
            .filter { it.workoutId == workout.id }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
        if (wRounds.isEmpty()) return emptyList()

        val exercisesByRound = allExercises
            .groupBy { it.roundId }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.sortOrder }, { it.id })) }

        val steps = mutableListOf<PlayerStep>()
        var idx = 0
        val totalWorkoutLoops = workout.loopCount.coerceAtLeast(1)

        for (wl in 1..totalWorkoutLoops) {
            wRounds.forEachIndexed { rIdx, round ->
                val exs = exercisesByRound[round.id].orEmpty()
                val totalRoundLoops = round.loopCount.coerceAtLeast(1)
                for (rl in 1..totalRoundLoops) {
                    exs.forEachIndexed { eIdx, ex ->
                        val isLastExInRoundLoop = eIdx == exs.lastIndex
                        val isVeryLastStep =
                            wl == totalWorkoutLoops &&
                                rIdx == wRounds.lastIndex &&
                                rl == totalRoundLoops &&
                                isLastExInRoundLoop
                        steps.add(
                            PlayerStep(
                                stepIndex = idx++,
                                roundIndex = rIdx + 1,
                                roundTitle = round.title,
                                roundLoopCurrent = rl,
                                roundLoopTotal = totalRoundLoops,
                                workoutLoopCurrent = wl,
                                workoutLoopTotal = totalWorkoutLoops,
                                exercise = ex,
                                exerciseIndexInRound = eIdx + 1,
                                exercisesInRound = exs.size,
                                roundBreakAfterSec = if (isLastExInRoundLoop && !isVeryLastStep) {
                                    round.breakSec.coerceAtLeast(0)
                                } else {
                                    0
                                },
                            )
                        )
                    }
                }
            }
        }
        return steps
    }

    /**
     * Estimates `(minutes, exerciseCount)` for a workout across all rounds and loops.
     */
    fun estimateWorkoutMinutes(
        workout: WorkoutEntity,
        allRounds: List<RoundEntity>,
        allExercises: List<ExerciseEntity>,
    ): Pair<Int, Int> {
        val wRounds = allRounds.filter { it.workoutId == workout.id }
        val exercisesByRound = allExercises.groupBy { it.roundId }
        var totalSec = 0
        var totalExercises = 0

        wRounds.forEach { round ->
            val exs = exercisesByRound[round.id].orEmpty()
            totalExercises += exs.size
            val roundSec = exs.sumOf { ex ->
                if (ex.type == "timed") {
                    ex.workSec.coerceAtLeast(0) + ex.breakSec.coerceAtLeast(0)
                } else {
                    val sets = ex.sets.coerceAtLeast(1)
                    (sets * 30) + ((sets - 1).coerceAtLeast(0) * ex.breakSec.coerceAtLeast(0))
                }
            }
            totalSec += (roundSec * round.loopCount.coerceAtLeast(1)) + round.breakSec.coerceAtLeast(0)
        }
        totalSec *= workout.loopCount.coerceAtLeast(1)
        val mins = (totalSec / 60).coerceAtLeast(1)
        return mins to totalExercises
    }
}
