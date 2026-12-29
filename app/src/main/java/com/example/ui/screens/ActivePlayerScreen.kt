package com.example.ui.screens

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.PlayerStep
import com.example.data.WorkoutEntity
import com.example.ui.components.StylizedTimerRing
import com.example.ui.components.TimerAmbientGlow
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.formatTimeMmSs
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.delay

private const val PREPARE_DURATION_SEC = 5

@Composable
fun ActivePlayerScreen(
    workout: WorkoutEntity,
    steps: List<PlayerStep>,
    soundCuesEnabled: Boolean,
    keepScreenAwake: Boolean,
    onExit: () -> Unit,
    onCompleteWorkout: (durationSec: Int, repsLogged: Int) -> Unit,
    flowLabel: String? = null,
    nextFlowWorkoutTitle: String? = null,
    flowBreakAfterSec: Int = 0,
    skipInitialPrepare: Boolean = false,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)
    val c = VelonTokens.colors
    val context = LocalContext.current

    DisposableEffect(keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    if (steps.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(velonScreenBackgroundColor()),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Add exercises to start playing.", color = c.onSurfaceVariant)
                Surface(
                    shape = CircleShape,
                    color = c.primaryContainer,
                    modifier = Modifier.clickable(onClick = onExit),
                ) {
                    Text(
                        "Back",
                        color = c.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
            }
        }
        return
    }

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    val currentStep = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
    val nextStep = steps.getOrNull(currentStepIndex + 1)

    // Start with a 5-second Prepare delay so user can press Play and get into position
    // (skipped when continuing from a Flow workout break so the break duration is exact)
    var isPreparePhase by rememberSaveable { mutableStateOf(!skipInitialPrepare) }
    var isBreakPhase by rememberSaveable { mutableStateOf(false) }
    var isRoundBreakPhase by rememberSaveable { mutableStateOf(false) }
    var isWorkoutBreakPhase by rememberSaveable { mutableStateOf(false) }
    var isRepSetBreak by rememberSaveable { mutableStateOf(false) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var isWideMode by rememberSaveable { mutableStateOf(false) }

    var viewMode by rememberSaveable {
        mutableStateOf(
            if (currentStepIndex == 0 && isPreparePhase) "timed"
            else if (currentStep.exercise.type == "reps") "reps"
            else "timed"
        )
    }
    var lastViewModeStepIndex by rememberSaveable { mutableIntStateOf(currentStepIndex) }
    LaunchedEffect(currentStepIndex) {
        if (lastViewModeStepIndex != currentStepIndex) {
            lastViewModeStepIndex = currentStepIndex
            viewMode = if (currentStep.exercise.type == "reps") "reps" else "timed"
        }
    }

    val phaseTotalSeconds = remember(currentStepIndex, isPreparePhase, isBreakPhase, isRoundBreakPhase, isWorkoutBreakPhase, isRepSetBreak, flowBreakAfterSec) {
        when {
            isPreparePhase -> PREPARE_DURATION_SEC
            isWorkoutBreakPhase -> flowBreakAfterSec.coerceAtLeast(1)
            isRoundBreakPhase -> currentStep.roundBreakAfterSec.coerceAtLeast(1)
            isBreakPhase || isRepSetBreak -> currentStep.exercise.breakSec.coerceAtLeast(1)
            else -> currentStep.exercise.workSec.coerceAtLeast(5)
        }
    }
    val phaseKey = "$currentStepIndex|$isPreparePhase|$isBreakPhase|$isRoundBreakPhase|$isWorkoutBreakPhase|$isRepSetBreak|$phaseTotalSeconds"
    var savedPhaseKey by rememberSaveable { mutableStateOf(phaseKey) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(phaseTotalSeconds) }
    LaunchedEffect(phaseKey) {
        if (savedPhaseKey != phaseKey) {
            savedPhaseKey = phaseKey
            remainingSeconds = phaseTotalSeconds
        }
    }

    var totalElapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var totalRepsLogged by rememberSaveable { mutableIntStateOf(0) }
    var currentReps by rememberSaveable { mutableIntStateOf(currentStep.exercise.targetReps.coerceAtLeast(1)) }
    var lastRepsStepIndex by rememberSaveable { mutableIntStateOf(currentStepIndex) }
    var completedSetsCsv by rememberSaveable { mutableStateOf("") }
    var setRepsCsv by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(currentStepIndex) {
        if (lastRepsStepIndex != currentStepIndex) {
            lastRepsStepIndex = currentStepIndex
            currentReps = currentStep.exercise.targetReps.coerceAtLeast(1)
            completedSetsCsv = ""
            setRepsCsv = ""
        }
    }

    val completedSets: Set<Int> = remember(completedSetsCsv) {
        completedSetsCsv.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }
    val setRepsMap: Map<Int, Int> = remember(setRepsCsv) {
        setRepsCsv.split(",").mapNotNull { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val k = parts[0].toIntOrNull()
                val v = parts[1].toIntOrNull()
                if (k != null && v != null) k to v else null
            } else null
        }.toMap()
    }

    val tickToneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 40)
        } catch (_: Exception) {
            null
        }
    }
    val alertToneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        } catch (_: Exception) {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                tickToneGenerator?.release()
            } catch (_: Exception) {
            }
            try {
                alertToneGenerator?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun playTickCue() {
        if (!soundCuesEnabled) return
        try {
            tickToneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
        } catch (_: Exception) {
        }
    }

    fun playCountdownCue() {
        if (!soundCuesEnabled) return
        try {
            alertToneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 140)
        } catch (_: Exception) {
        }
    }

    fun playToneCue(durationMs: Int = 220) {
        if (!soundCuesEnabled) return
        try {
            alertToneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, durationMs)
        } catch (_: Exception) {
        }
    }

    fun finishPreparePhase() {
        isPreparePhase = false
        viewMode = if (currentStep.exercise.type == "reps") "reps" else "timed"
    }

    fun finishRepSetBreak() {
        isRepSetBreak = false
        currentReps = currentStep.exercise.targetReps.coerceAtLeast(1)
        viewMode = "reps"
    }

    fun completeRepSet(setNum: Int, allowStartBreak: Boolean = true) {
        if (completedSets.contains(setNum)) return
        val setsTotal = currentStep.exercise.sets.coerceAtLeast(1)
        val repsForSet = currentReps.coerceAtLeast(0)
        val updatedSets = completedSets + setNum
        val updatedMap = setRepsMap + (setNum to repsForSet)
        completedSetsCsv = updatedSets.sorted().joinToString(",")
        setRepsCsv = updatedMap.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        totalRepsLogged += repsForSet

        val hasMoreSets = updatedSets.size < setsTotal
        if (allowStartBreak && hasMoreSets && currentStep.exercise.breakSec > 0) {
            playToneCue()
            isPaused = false
            isPreparePhase = false
            isBreakPhase = false
            isRoundBreakPhase = false
            isRepSetBreak = true
            viewMode = "timed"
        }
    }

    fun uncompleteRepSet(setNum: Int) {
        if (!completedSets.contains(setNum)) return
        val removedReps = setRepsMap[setNum] ?: 0
        val updatedSets = completedSets - setNum
        val updatedMap = setRepsMap - setNum
        completedSetsCsv = updatedSets.sorted().joinToString(",")
        setRepsCsv = updatedMap.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
        totalRepsLogged = (totalRepsLogged - removedReps).coerceAtLeast(0)
    }

    fun advanceStep(allowRoundBreak: Boolean = false) {
        if (isPreparePhase) {
            playToneCue(220)
            finishPreparePhase()
            return
        }
        if (isRepSetBreak) {
            finishRepSetBreak()
            return
        }
        if (isWorkoutBreakPhase) {
            playToneCue(260)
            onCompleteWorkout(totalElapsedSec.coerceAtLeast(60), totalRepsLogged)
            return
        }
        if (allowRoundBreak && !isRoundBreakPhase && currentStep.roundBreakAfterSec > 0 && currentStepIndex < steps.lastIndex) {
            playToneCue()
            isBreakPhase = false
            isRoundBreakPhase = true
            isWorkoutBreakPhase = false
            isRepSetBreak = false
            viewMode = "timed"
            return
        }
        if (currentStepIndex < steps.lastIndex) {
            playToneCue()
            currentStepIndex++
            isPreparePhase = false
            isBreakPhase = false
            isRoundBreakPhase = false
            isWorkoutBreakPhase = false
            isRepSetBreak = false
        } else if (flowBreakAfterSec > 0) {
            playToneCue()
            isBreakPhase = false
            isRoundBreakPhase = false
            isRepSetBreak = false
            isWorkoutBreakPhase = true
            viewMode = "timed"
        } else {
            playToneCue(260)
            onCompleteWorkout(totalElapsedSec.coerceAtLeast(60), totalRepsLogged)
        }
    }

    fun previousStep() {
        if (isPreparePhase) return
        if (isWorkoutBreakPhase) {
            isWorkoutBreakPhase = false
            viewMode = if (currentStep.exercise.type == "reps") "reps" else "timed"
            return
        }
        if (isRepSetBreak) {
            finishRepSetBreak()
            return
        }
        if (currentStepIndex > 0) {
            currentStepIndex--
            isPreparePhase = false
            isBreakPhase = false
            isRoundBreakPhase = false
            isWorkoutBreakPhase = false
            isRepSetBreak = false
        }
    }

    // Live countdown ticker
    LaunchedEffect(isPaused, currentStepIndex, isPreparePhase, isBreakPhase, isRoundBreakPhase, isWorkoutBreakPhase, isRepSetBreak, viewMode) {
        while (!isPaused) {
            delay(1000L)
            if (!isPreparePhase) {
                totalElapsedSec++
            }
            if (viewMode == "timed") {
                if (remainingSeconds > 1) {
                    remainingSeconds--
                    if (remainingSeconds in 1..5) {
                        playCountdownCue()
                    } else {
                        playTickCue()
                    }
                } else {
                    playToneCue(260)
                    when {
                        isPreparePhase -> finishPreparePhase()
                        isWorkoutBreakPhase -> onCompleteWorkout(totalElapsedSec.coerceAtLeast(60), totalRepsLogged)
                        isRepSetBreak -> finishRepSetBreak()
                        currentStepIndex == steps.lastIndex && flowBreakAfterSec > 0 -> {
                            isBreakPhase = false
                            isRoundBreakPhase = false
                            isWorkoutBreakPhase = true
                        }
                        !isBreakPhase && !isRoundBreakPhase && currentStep.exercise.breakSec > 0 -> isBreakPhase = true
                        !isRoundBreakPhase && currentStep.roundBreakAfterSec > 0 && currentStepIndex < steps.lastIndex -> {
                            isBreakPhase = false
                            isRoundBreakPhase = true
                        }
                        else -> advanceStep(allowRoundBreak = false)
                    }
                }
            }
        }
    }

    val overallProgressRaw = ((currentStepIndex + 1).toFloat() / steps.size.toFloat()).coerceIn(0.05f, 1f)
    val overallProgress by animateFloatAsState(
        targetValue = overallProgressRaw,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "overallProgress",
    )
    val overallPercent = (overallProgressRaw * 100).toInt()
    val ringTargetProgress = if (phaseTotalSeconds > 0) {
        (remainingSeconds.toFloat() / phaseTotalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val ringAnimatedProgress by animateFloatAsState(
        targetValue = ringTargetProgress,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "timerRing",
    )

    val isAnyBreak = isBreakPhase || isRoundBreakPhase || isWorkoutBreakPhase || isRepSetBreak
    val setsTotalForLabel = currentStep.exercise.sets.coerceAtLeast(1)
    val nextSetForLabel = (1..setsTotalForLabel).firstOrNull { !completedSets.contains(it) } ?: setsTotalForLabel

    val phaseLabel = when {
        isPreparePhase -> "PREPARE"
        isWorkoutBreakPhase -> "WORKOUT BREAK"
        isRoundBreakPhase -> "ROUND BREAK"
        isRepSetBreak -> "SET BREAK"
        isBreakPhase -> "BREAK"
        else -> "WORK"
    }
    val rawPhaseColor = when {
        isPreparePhase -> c.secondary
        isAnyBreak -> c.tertiary
        else -> c.volt
    }
    val phaseColor by animateColorAsState(
        targetValue = rawPhaseColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "phaseColor",
    )
    val rawPhaseBadgeColor = when {
        isPreparePhase -> c.secondary
        isAnyBreak -> c.tertiary
        else -> c.secondary
    }
    val phaseBadgeColor by animateColorAsState(
        targetValue = rawPhaseBadgeColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "phaseBadgeColor",
    )
    val ringSublabel = when {
        isPreparePhase -> if (flowLabel != null) workout.title else "Breathe & settle in"
        isWorkoutBreakPhase -> "Next: ${nextFlowWorkoutTitle ?: "Next Workout"}"
        isRoundBreakPhase -> "Next: ${nextStep?.roundTitle ?: nextFlowWorkoutTitle ?: "Finish"}"
        isRepSetBreak -> "Next: Set $nextSetForLabel of $setsTotalForLabel"
        isBreakPhase -> nextStep?.exercise?.name ?: nextFlowWorkoutTitle ?: "Finish soon"
        currentStepIndex == steps.lastIndex && flowBreakAfterSec > 0 -> "${flowBreakAfterSec}s workout break next"
        currentStep.roundBreakAfterSec > 0 && currentStep.exercise.breakSec == 0 -> "${currentStep.roundBreakAfterSec}s round break"
        else -> "${currentStep.exercise.breakSec}s break next"
    }

    // Requirement: during 5s prepare timer show "Get Ready" instead of exercise name;
    // when Break timer is on, show "NEXT: {exercise}" below the timer
    val displayHeadline = when {
        isPreparePhase -> "Get Ready"
        isWorkoutBreakPhase -> "NEXT: ${nextFlowWorkoutTitle ?: "Next Workout"}"
        isRepSetBreak -> "NEXT: ${currentStep.exercise.name}"
        isBreakPhase || isRoundBreakPhase -> "NEXT: ${nextStep?.exercise?.name ?: nextFlowWorkoutTitle ?: "Complete Session"}"
        else -> currentStep.exercise.name
    }
    val displaySubtitle = when {
        isPreparePhase -> "Starting in ${remainingSeconds}s · Get into position"
        isWorkoutBreakPhase -> "Rest between workouts · Starts automatically"
        isRepSetBreak -> "Set $nextSetForLabel of $setsTotalForLabel · ${currentStep.exercise.targetReps} reps"
        isRoundBreakPhase -> if (nextStep != null) "Round ${nextStep.roundIndex}: ${nextStep.roundTitle}" else if (nextFlowWorkoutTitle != null) "Next workout starts automatically" else "Final break"
        isBreakPhase -> if (nextStep != null) {
            if (nextStep.exercise.type == "timed") "${nextStep.exercise.workSec}s work · ${nextStep.roundTitle}"
            else "${nextStep.exercise.sets}×${nextStep.exercise.targetReps} reps · ${nextStep.roundTitle}"
        } else if (nextFlowWorkoutTitle != null) {
            "Next workout in flow"
        } else {
            "Final exercise complete"
        }
        else -> "Exercise ${currentStep.exerciseIndexInRound} of ${currentStep.exercisesInRound} in ${currentStep.roundTitle}"
    }

    val pausedPulseTransition = rememberInfiniteTransition(label = "pausedBtnPulse")
    val pausedBtnScale by pausedPulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pausedScale",
    )

    val upNextCard: @Composable (Boolean) -> Unit = { compact ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
                .clickable { advanceStep() }
                .testTag("player_up_next_card"),
            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
            color = c.surfaceContainer,
            border = BorderStroke(1.dp, c.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = when {
                            isPreparePhase -> "SKIP PREPARE"
                            isRepSetBreak -> "SKIP REST · NEXT SET"
                            isBreakPhase || isRoundBreakPhase -> "SKIP BREAK"
                            nextStep != null -> "UP NEXT"
                            nextFlowWorkoutTitle != null -> "NEXT WORKOUT"
                            else -> "FINAL EXERCISE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = c.secondary,
                        maxLines = 1,
                    )
                    Text(
                        text = when {
                            isPreparePhase -> currentStep.exercise.name
                            isRepSetBreak -> "Set $nextSetForLabel of $setsTotalForLabel · ${currentStep.exercise.name}"
                            else -> nextStep?.exercise?.name ?: nextFlowWorkoutTitle ?: "Complete Session"
                        },
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = c.onSurface,
                        maxLines = if (compact) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            isPreparePhase -> if (currentStep.exercise.type == "timed") "${currentStep.exercise.workSec}s work" else "${currentStep.exercise.sets}×${currentStep.exercise.targetReps} reps"
                            isRepSetBreak -> "${currentStep.exercise.targetReps.coerceAtLeast(1)} target reps"
                            nextStep == null && nextFlowWorkoutTitle != null -> "Starts automatically next"
                            nextStep == null -> "Tap to save & view summary"
                            nextStep.exercise.type == "timed" -> "${nextStep.exercise.workSec}s work · ${nextStep.exercise.breakSec}s break"
                            else -> "${nextStep.exercise.sets} sets × ${nextStep.exercise.targetReps} reps"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Advance",
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }

    val transportControls: @Composable (Dp, Dp) -> Unit = { playSize, sideSize ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (playSize < 64.dp) 14.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(sideSize)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHigh)
                    .clickable(enabled = !isPreparePhase && (currentStepIndex > 0 || isRepSetBreak)) { previousStep() }
                    .testTag("player_prev_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = "Previous exercise",
                    tint = if (!isPreparePhase && (currentStepIndex > 0 || isRepSetBreak)) c.onSurface else c.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp),
                )
            }

            val playBgColor by animateColorAsState(
                targetValue = if (isPreparePhase) c.secondaryContainer else c.primaryContainer,
                animationSpec = tween(durationMillis = 360),
                label = "playBg",
            )
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val s = if (isPaused) pausedBtnScale else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .size(playSize)
                    .clip(CircleShape)
                    .background(playBgColor)
                    .clickable { isPaused = !isPaused }
                    .testTag("player_pause_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = if (isPaused) "Resume workout" else "Pause workout",
                    tint = if (isPreparePhase) c.onSecondaryContainer else c.onPrimaryContainer,
                    modifier = Modifier.size(if (playSize < 64.dp) 28.dp else 34.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(sideSize)
                    .clip(CircleShape)
                    .background(c.surfaceContainerHigh)
                    .clickable { advanceStep() }
                    .testTag("player_next_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Next exercise",
                    tint = c.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }

    val switchModeTo: (String) -> Unit = { mode ->
        if (isPreparePhase) isPreparePhase = false
        if (mode == "reps" && isRepSetBreak) isRepSetBreak = false
        viewMode = mode
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Subtle ambient aura synced to active phase
        TimerAmbientGlow(
            phaseColor = phaseColor,
            isPaused = isPaused,
            isPrepareOrFinal = isPreparePhase || (viewMode == "timed" && remainingSeconds in 1..3),
            modifier = Modifier.fillMaxSize(),
        )

        val isNaturalLandscape = maxWidth > maxHeight && maxWidth >= 560.dp
        val useLandscapeLayout = isNaturalLandscape || (isWideMode && maxWidth >= 560.dp)

        // Hide status bar (time, battery, wifi) and navigation bar (Home, Back, Recents) in landscape
        DisposableEffect(useLandscapeLayout, view, lifecycleOwner) {
            val window = (context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            fun applyImmersive(enabled: Boolean) {
                controller ?: return
                if (enabled) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }
            applyImmersive(useLandscapeLayout)
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME && useLandscapeLayout) {
                    applyImmersive(true)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                applyImmersive(false)
            }
        }

        if (useLandscapeLayout) {
            // Non-scrolling 4-zone Landscape Layout:
            // [Vertical Progress] | [Mode Icons + Workout Info] | [Main Timer / Rep Stage] | [Controls + Up Next]
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Zone 1: Far-left Vertical Progress Bar + Close button
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VelonCircleIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Exit workout",
                        onClick = onExit,
                        testTag = "player_exit_btn",
                    )
                    val trackColor = c.surfaceContainerHigh
                    val fillColor = if (isAnyBreak) c.tertiary else c.volt
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .width(10.dp),
                    ) {
                        val cr = CornerRadius(size.width / 2f, size.width / 2f)
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = cr,
                        )
                        val filledH = (size.height * overallProgress).coerceIn(0f, size.height)
                        drawRoundRect(
                            color = fillColor,
                            topLeft = Offset(0f, size.height - filledH),
                            size = Size(size.width, filledH),
                            cornerRadius = cr,
                        )
                    }
                    Text(
                        text = "$overallPercent%",
                        style = VelonMono.sm,
                        color = c.onSurfaceVariant,
                    )
                }

                // Zone 2: Circular Timer/Rep Icons (top-left next to progress bar) + Context Info
                Column(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Circular Timer mode icon button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (viewMode == "timed") c.primaryContainer else c.surfaceContainerHigh)
                                .clickable { switchModeTo("timed") }
                                .testTag("player_mode_timed"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Timed Timer mode",
                                tint = if (viewMode == "timed") c.onPrimaryContainer else c.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        // Circular Rep Tracker mode icon button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (viewMode == "reps") c.primaryContainer else c.surfaceContainerHigh)
                                .clickable { switchModeTo("reps") }
                                .testTag("player_mode_reps"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FitnessCenter,
                                contentDescription = "Rep Tracker mode",
                                tint = if (viewMode == "reps") c.onPrimaryContainer else c.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        VelonCircleIconButton(
                            icon = Icons.Filled.ScreenRotation,
                            contentDescription = "Toggle wide timer layout",
                            onClick = { isWideMode = !isWideMode },
                            testTag = "player_rotate_btn",
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = phaseColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, phaseColor.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = phaseLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = phaseColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (flowLabel != null) {
                            Text(
                                text = flowLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = workout.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = c.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Loop ${currentStep.workoutLoopCurrent} of ${currentStep.workoutLoopTotal}",
                            style = VelonMono.md,
                            color = c.secondary,
                        )
                        Text(
                            text = "Round ${currentStep.roundIndex}: ${currentStep.roundTitle}\nRep ${currentStep.roundLoopCurrent}/${currentStep.roundLoopTotal}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Zone 3: Middle Column — Main Timer Ring or Compact Rep Tracker (auto-scaled, zero scroll)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1.28f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (viewMode == "timed") {
                        val ringDiameter = minOf(maxWidth - 4.dp, maxHeight - 62.dp).coerceIn(148.dp, 240.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StylizedTimerRing(
                                diameter = ringDiameter,
                                progress = ringAnimatedProgress,
                                remainingSeconds = remainingSeconds,
                                phaseLabel = phaseLabel,
                                ringSublabel = ringSublabel,
                                phaseColor = phaseColor,
                                phaseBadgeColor = phaseBadgeColor,
                                isPreparePhase = isPreparePhase,
                                isPaused = isPaused,
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                AnimatedContent(
                                    targetState = displayHeadline,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 4 }) togetherWith
                                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                                    },
                                    label = "landscapeHeadline",
                                ) { headline ->
                                    Text(
                                        text = headline,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAnyBreak) c.tertiary else c.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("player_exercise_title"),
                                    )
                                }
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        // Compact non-scrolling Rep Tracker for landscape
                        val setsTotal = currentStep.exercise.sets.coerceAtLeast(1)
                        val targetReps = currentStep.exercise.targetReps.coerceAtLeast(1)
                        val nextIncompleteSet = (1..setsTotal).firstOrNull { !completedSets.contains(it) }
                        val isFinalRemainingSet = nextIncompleteSet != null && completedSets.size == setsTotal - 1

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = c.surfaceContainer,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (nextIncompleteSet != null) "SET $nextIncompleteSet OF $setsTotal" else "ALL $setsTotal SETS DONE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.tertiary,
                                    )
                                    Text(
                                        text = currentStep.exercise.name,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainerHigh)
                                            .clickable { if (currentReps > 0) currentReps-- }
                                            .testTag("rep_dec_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease reps", tint = c.onSurface, modifier = Modifier.size(22.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$currentReps",
                                            style = VelonMono.heroMobile.copy(fontSize = 36.sp, lineHeight = 38.sp),
                                            color = c.primary,
                                            modifier = Modifier.testTag("rep_count_text"),
                                        )
                                        Text(
                                            text = "/ $targetReps reps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(c.primaryContainer)
                                            .clickable { currentReps++ }
                                            .testTag("rep_inc_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase reps", tint = c.onPrimaryContainer, modifier = Modifier.size(22.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    (1..setsTotal.coerceAtMost(4)).forEach { setNum ->
                                        val done = completedSets.contains(setNum)
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { if (done) uncompleteRepSet(setNum) else completeRepSet(setNum) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (done) c.secondaryContainer else c.surfaceContainerLow,
                                            border = if (done) null else BorderStroke(1.dp, c.outlineVariant),
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = if (done) "S$setNum ✓" else "S$setNum",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (done) c.onSecondaryContainer else c.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            when {
                                                nextIncompleteSet != null && !isFinalRemainingSet -> completeRepSet(nextIncompleteSet, allowStartBreak = true)
                                                nextIncompleteSet != null && isFinalRemainingSet -> {
                                                    completeRepSet(nextIncompleteSet, allowStartBreak = false)
                                                    advanceStep(allowRoundBreak = true)
                                                }
                                                else -> advanceStep(allowRoundBreak = true)
                                            }
                                        }
                                        .testTag("rep_complete_step_btn"),
                                    shape = CircleShape,
                                    color = c.primaryContainer,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = when {
                                                nextIncompleteSet != null && !isFinalRemainingSet && currentStep.exercise.breakSec > 0 ->
                                                    "Done Set $nextIncompleteSet · Rest ${currentStep.exercise.breakSec}s"
                                                nextIncompleteSet != null && !isFinalRemainingSet -> "Complete Set $nextIncompleteSet"
                                                nextStep == null && nextFlowWorkoutTitle != null -> "Next Workout"
                                                nextStep == null -> "Finish Workout"
                                                else -> "Complete & Next"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = c.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Zone 4: Right / Third Column — Transport Controls directly above the "Next" card
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    transportControls(60.dp, 48.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    upNextCard(true)
                }
            }
        } else {
            // Portrait Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .velonTopInset()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Context Bar
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VelonCircleIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = "Exit workout",
                            onClick = onExit,
                            testTag = "player_exit_btn",
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (flowLabel != null) {
                                Text(
                                    text = flowLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = workout.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.onSurface,
                            )
                            Text(
                                text = "Loop ${currentStep.workoutLoopCurrent} of ${currentStep.workoutLoopTotal}",
                                style = VelonMono.md,
                                color = c.secondary,
                            )
                        }

                        VelonCircleIconButton(
                            icon = Icons.Filled.ScreenRotation,
                            contentDescription = "Toggle wide timer layout",
                            onClick = { isWideMode = !isWideMode },
                            testTag = "player_rotate_btn",
                        )
                    }

                    // Overall Workout Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Round ${currentStep.roundIndex}: ${currentStep.roundTitle} · Rep ${currentStep.roundLoopCurrent}/${currentStep.roundLoopTotal}",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.primary,
                            )
                            Text(
                                text = "$overallPercent%",
                                style = VelonMono.md,
                                color = c.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { overallProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = c.primaryContainer,
                            trackColor = c.surfaceContainerHigh,
                        )
                    }

                    // Timed Timer / Rep Tracker Switcher
                    Surface(
                        shape = CircleShape,
                        color = c.surfaceContainer,
                        border = BorderStroke(1.dp, c.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("timed" to "Timed Timer", "reps" to "Rep Tracker").forEach { (mode, lbl) ->
                                val active = viewMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(if (active) c.primaryContainer else Color.Transparent)
                                        .clickable { switchModeTo(mode) }
                                        .padding(vertical = 8.dp)
                                        .testTag("player_mode_$mode"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) c.onPrimaryContainer else c.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Stage
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    if (viewMode == "timed") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            StylizedTimerRing(
                                diameter = 264.dp,
                                progress = ringAnimatedProgress,
                                remainingSeconds = remainingSeconds,
                                phaseLabel = phaseLabel,
                                ringSublabel = ringSublabel,
                                phaseColor = phaseColor,
                                phaseBadgeColor = phaseBadgeColor,
                                isPreparePhase = isPreparePhase,
                                isPaused = isPaused,
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AnimatedContent(
                                    targetState = displayHeadline,
                                    transitionSpec = {
                                        (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 4 }) togetherWith
                                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                                    },
                                    label = "portraitHeadline",
                                ) { headline ->
                                    Text(
                                        text = headline,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = if (isAnyBreak) c.tertiary else c.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("player_exercise_title"),
                                    )
                                }
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            transportControls(68.dp, 48.dp)
                        }
                    } else {
                        val setsTotal = currentStep.exercise.sets.coerceAtLeast(1)
                        val targetReps = currentStep.exercise.targetReps.coerceAtLeast(1)
                        val nextIncompleteSet = (1..setsTotal).firstOrNull { !completedSets.contains(it) }
                        val isFinalRemainingSet = nextIncompleteSet != null && completedSets.size == setsTotal - 1
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = c.surfaceContainer,
                            border = BorderStroke(1.dp, c.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (nextIncompleteSet != null) {
                                            "REP-BASED · SET $nextIncompleteSet OF $setsTotal"
                                        } else {
                                            "REP-BASED · ALL $setsTotal SETS DONE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.tertiary,
                                    )
                                    Text(
                                        text = currentStep.exercise.name,
                                        style = MaterialTheme.typography.displayLarge,
                                        color = c.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (setsTotal > 1 && currentStep.exercise.breakSec > 0) {
                                        Text(
                                            text = "${currentStep.exercise.breakSec}s rest between sets",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainerHigh)
                                            .clickable { if (currentReps > 0) currentReps-- }
                                            .testTag("rep_dec_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease reps", tint = c.onSurface, modifier = Modifier.size(26.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$currentReps",
                                            style = VelonMono.heroMobile,
                                            color = c.primary,
                                            modifier = Modifier.testTag("rep_count_text"),
                                        )
                                        Text(
                                            text = "of $targetReps target reps",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(c.primaryContainer)
                                            .clickable { currentReps++ }
                                            .testTag("rep_inc_btn"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase reps", tint = c.onPrimaryContainer, modifier = Modifier.size(26.dp))
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    (1..setsTotal).chunked(4).forEach { rowSets ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            rowSets.forEach { setNum ->
                                                val done = completedSets.contains(setNum)
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            if (done) uncompleteRepSet(setNum) else completeRepSet(setNum)
                                                        }
                                                        .testTag("rep_set_$setNum"),
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (done) c.secondaryContainer else c.surfaceContainerLow,
                                                    border = if (done) null else BorderStroke(1.dp, c.outlineVariant),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                            contentDescription = null,
                                                            tint = if (done) c.onSecondaryContainer else c.onSurfaceVariant,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                        Text(
                                                            text = " Set $setNum",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (done) c.onSecondaryContainer else c.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(4 - rowSets.size) {
                                                Box(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            when {
                                                nextIncompleteSet != null && !isFinalRemainingSet -> {
                                                    completeRepSet(nextIncompleteSet, allowStartBreak = true)
                                                }
                                                nextIncompleteSet != null && isFinalRemainingSet -> {
                                                    completeRepSet(nextIncompleteSet, allowStartBreak = false)
                                                    advanceStep(allowRoundBreak = true)
                                                }
                                                else -> advanceStep(allowRoundBreak = true)
                                            }
                                        }
                                        .testTag("rep_complete_step_btn"),
                                    shape = CircleShape,
                                    color = c.primaryContainer,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = when {
                                                nextIncompleteSet != null && !isFinalRemainingSet && currentStep.exercise.breakSec > 0 ->
                                                    "Complete Set $nextIncompleteSet · Rest (${currentStep.exercise.breakSec}s)"
                                                nextIncompleteSet != null && !isFinalRemainingSet ->
                                                    "Complete Set $nextIncompleteSet"
                                                nextStep == null ->
                                                    if (isFinalRemainingSet) "Complete Final Set & Finish" else "Finish Workout"
                                                currentStep.roundBreakAfterSec > 0 ->
                                                    if (isFinalRemainingSet) "Final Set · Round Break (${currentStep.roundBreakAfterSec}s)" else "Complete & Round Break (${currentStep.roundBreakAfterSec}s)"
                                                else ->
                                                    if (isFinalRemainingSet) "Complete Final Set & Next" else "Complete & Next"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = c.onPrimaryContainer,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    upNextCard(false)
                }

                // Rotation Hint Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ScreenRotation,
                        contentDescription = null,
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "  Rotate device anytime for wide timer view",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
