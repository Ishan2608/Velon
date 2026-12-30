package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.LastSessionSummary
import com.example.ui.VelonViewModel
import com.example.ui.components.VelonAmbientBackdrop
import com.example.ui.components.VelonBottomNavBar
import com.example.ui.components.VelonTab
import com.example.ui.screens.ActivePlayerScreen
import com.example.ui.screens.AddExerciseScreen
import com.example.ui.screens.FocusStopwatchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MotivationQuotesScreen
import com.example.ui.screens.ProgressTrackerScreen
import com.example.ui.screens.RoutineDetailsScreen
import com.example.ui.screens.RoutineSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoloPlayerScreen
import com.example.ui.screens.WorkoutBuilderScreen
import com.example.ui.screens.WorkoutCompleteScreen
import com.example.ui.screens.WorkoutsListScreen
import com.example.ui.theme.VelonTheme
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VelonApp()
        }
    }
}

@Composable
fun VelonApp(vm: VelonViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val focusMode by vm.focusMode.collectAsStateWithLifecycle()
    val focusStopwatch by vm.focusStopwatch.collectAsStateWithLifecycle()
    val focusTimer by vm.focusTimer.collectAsStateWithLifecycle()
    val focusAudioState by vm.focusAudioState.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: VelonTab.Routine.route
    val showBottomBar = currentRoute in setOf(
        VelonTab.Routine.route,
        "routine_details",
        VelonTab.Builder.route,
        VelonTab.Focus.route,
        VelonTab.Progress.route,
    )

    val isDark = state.prefs.isDarkMode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val reloadProgress = remember { Animatable(1f) }
    val washAlpha = remember { Animatable(0f) }
    var lastObservedThemeId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.prefs.selectedThemeId) {
        val current = state.prefs.selectedThemeId
        val prev = lastObservedThemeId
        lastObservedThemeId = current
        if (prev != null && prev != current) {
            reloadProgress.snapTo(0f)
            washAlpha.snapTo(0.28f)
            launch {
                reloadProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                )
            }
            launch {
                washAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    VelonTheme(
        themeId = state.prefs.selectedThemeId,
        isDark = isDark,
    ) {
        val activeColors = VelonTokens.colors
        val contentScale = 0.975f + 0.025f * reloadProgress.value
        val contentAlpha = 0.72f + 0.28f * reloadProgress.value

        Box(modifier = Modifier.fillMaxSize()) {
            VelonAmbientBackdrop()
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = contentScale
                        scaleY = contentScale
                        alpha = contentAlpha
                    },
                containerColor = ComposeColor.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    VelonBottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = { tab ->
                            navController.navigate(tab.route) {
                                popUpTo(VelonTab.Routine.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = VelonTab.Routine.route,
                ) {
                    composable(VelonTab.Routine.route) {
                        HomeScreen(
                            state = state,
                            estimateMinutes = { vm.estimateWorkoutMinutes(it) },
                            onOpenQuotes = { navController.navigate("quotes") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenRoutineDetails = { routineId ->
                                vm.selectRoutine(routineId)
                                navController.navigate("routine_details")
                            },
                            onCreateRoutineFlow = {
                                vm.createRoutineAndOpen("New Routine") {
                                    navController.navigate("routine_setup")
                                }
                            },
                            onCreateWorkoutFlow = {
                                vm.createWorkout("New Circuit", routineId = 0L) {
                                    navController.navigate("builder_edit")
                                }
                            },
                            onOpenAddSolo = {
                                vm.setTargetAddRound(null)
                                vm.setTargetSoloRoutine(0L)
                                navController.navigate("add_exercise/solo")
                            },
                            onPlayWorkout = { workoutId ->
                                vm.openWorkoutPlayer(workoutId)
                                navController.navigate("player")
                            },
                            onPlayFlow = { flow ->
                                vm.startFlowPlayer(flow) {
                                    navController.navigate("player")
                                }
                            },
                            onStartSolo = { solo, playMusic, loopMusic ->
                                vm.updateSoloActivity(solo.copy(loopMusic = loopMusic))
                                vm.openSoloPlayer(solo.id)
                                navController.navigate("solo_player/$playMusic/$loopMusic")
                            },
                            onToggleSoloLogged = vm::toggleSoloLogged,
                            onMarkWorkoutDone = vm::markWorkoutDoneToday,
                            onNoteCounterDelta = vm::updateNoteCounter,
                            onNoteYesNo = vm::updateNoteYesNo,
                            onNoteTextSave = vm::updateNoteDailyText,
                        )
                    }

                    composable("routine_details") {
                        RoutineDetailsScreen(
                            state = state,
                            estimateMinutes = { vm.estimateWorkoutMinutes(it) },
                            onBack = { navController.popBackStack() },
                            onSelectRoutine = vm::selectRoutine,
                            onCreateRoutineFlow = {
                                vm.createRoutineAndOpen("New Routine") {
                                    navController.navigate("routine_setup")
                                }
                            },
                            onEditRoutine = { navController.navigate("routine_setup") },
                            onSelectDay = vm::selectDay,
                            onOpenQuotes = { navController.navigate("quotes") },
                            onPlayWorkout = { workoutId ->
                                vm.openWorkoutPlayer(workoutId)
                                navController.navigate("player")
                            },
                            onPlayFlow = { flow ->
                                vm.startFlowPlayer(flow) {
                                    navController.navigate("player")
                                }
                            },
                            onEditWorkout = { workoutId ->
                                vm.openWorkoutBuilder(workoutId)
                                navController.navigate("builder_edit")
                            },
                            onStartSolo = { solo, playMusic, loopMusic ->
                                vm.updateSoloActivity(solo.copy(loopMusic = loopMusic))
                                vm.openSoloPlayer(solo.id)
                                navController.navigate("solo_player/$playMusic/$loopMusic")
                            },
                            onToggleSoloLogged = vm::toggleSoloLogged,
                            onNoteCounterDelta = vm::updateNoteCounter,
                            onNoteYesNo = vm::updateNoteYesNo,
                            onNoteTextSave = vm::updateNoteDailyText,
                        )
                    }

                    composable("quotes") {
                        MotivationQuotesScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onSetQuoteMode = vm::setQuoteMode,
                            onPinQuote = vm::pinQuote,
                            onAddQuote = vm::addCustomQuote,
                            onUpdateQuote = vm::updateQuote,
                            onDeleteQuote = vm::deleteQuote,
                        )
                    }

                    composable("routine_setup") {
                        RoutineSetupScreen(
                            state = state,
                            estimateMinutes = { vm.estimateWorkoutMinutes(it) },
                            onBack = { navController.popBackStack() },
                            onUpdateRoutine = vm::updateRoutine,
                            onDeleteRoutine = { routineId ->
                                vm.deleteRoutine(routineId) {
                                    navController.popBackStack(VelonTab.Routine.route, inclusive = false)
                                }
                            },
                            onUpdateWorkout = vm::saveWorkout,
                            onAddWorkout = {
                                val targetRoutineId = state.currentRoutine?.id ?: 0L
                                vm.createWorkout("New Workout", routineId = targetRoutineId) {
                                    navController.navigate("builder_edit")
                                }
                            },
                            onAssignExistingWorkout = { workout, routineId ->
                                vm.assignWorkoutToRoutine(workout, routineId)
                            },
                            onRemoveWorkoutFromRoutine = { workout ->
                                vm.assignWorkoutToRoutine(workout, 0L)
                            },
                            onReorderRoutineWorkouts = vm::reorderRoutineWorkouts,
                            onAddSolo = {
                                vm.setTargetAddRound(null)
                                vm.setTargetSoloRoutine(state.currentRoutine?.id ?: 0L)
                                navController.navigate("add_exercise/solo")
                            },
                            onAssignSoloToRoutine = vm::assignSoloToRoutine,
                            onRemoveSoloFromRoutine = { solo ->
                                vm.assignSoloToRoutine(solo, 0L)
                            },
                            onAddNote = vm::addNote,
                            onUpdateNote = vm::updateNote,
                            onDeleteNote = vm::deleteNote,
                            onSaveFlow = vm::saveFlow,
                            onDeleteFlow = vm::deleteFlow,
                        )
                    }

                    composable(VelonTab.Builder.route) {
                        WorkoutsListScreen(
                            state = state,
                            estimateMinutes = { vm.estimateWorkoutMinutes(it) },
                            onCreateWorkout = {
                                vm.createWorkout("New Circuit", routineId = 0L) {
                                    navController.navigate("builder_edit")
                                }
                            },
                            onEditWorkout = { workoutId ->
                                vm.openWorkoutBuilder(workoutId)
                                navController.navigate("builder_edit")
                            },
                            onPlayWorkout = { workoutId ->
                                vm.openWorkoutPlayer(workoutId)
                                navController.navigate("player")
                            },
                            onDeleteWorkout = vm::deleteWorkout,
                            onReorderWorkouts = vm::reorderWorkouts,
                            onAddSolo = {
                                vm.setTargetAddRound(null)
                                vm.setTargetSoloRoutine(0L)
                                navController.navigate("add_exercise/solo")
                            },
                            onEditSolo = { soloId ->
                                navController.navigate("edit_solo/$soloId")
                            },
                            onStartSolo = { solo, playMusic, loopMusic ->
                                vm.updateSoloActivity(solo.copy(loopMusic = loopMusic))
                                vm.openSoloPlayer(solo.id)
                                navController.navigate("solo_player/$playMusic/$loopMusic")
                            },
                            onToggleSoloLogged = vm::toggleSoloLogged,
                            onAssignSoloToRoutine = vm::assignSoloToRoutine,
                            onDeleteSolo = vm::deleteSoloActivity,
                        )
                    }

                    composable("builder_edit") {
                        WorkoutBuilderScreen(
                            state = state,
                            estimateMinutes = { vm.estimateWorkoutMinutes(it) },
                            onBack = { navController.popBackStack() },
                            onPlayWorkout = { workoutId ->
                                vm.openWorkoutPlayer(workoutId)
                                navController.navigate("player")
                            },
                            onSaveWorkout = vm::saveWorkout,
                            onAddRound = vm::addRound,
                            onUpdateRound = vm::updateRound,
                            onDeleteRound = vm::deleteRound,
                            onReorderRounds = vm::reorderRounds,
                            onUpdateExercise = vm::updateExercise,
                            onDeleteExercise = vm::deleteExercise,
                            onReorderExercises = vm::reorderExercises,
                            onOpenAddExercise = { roundId, mode ->
                                vm.setTargetAddRound(roundId)
                                navController.navigate("add_exercise/$mode")
                            },
                            onCreateWorkout = {
                                vm.createWorkout("New Circuit", routineId = 0L)
                            },
                        )
                    }

                    composable(
                        route = "add_exercise/{mode}",
                        arguments = listOf(navArgument("mode") { type = NavType.StringType }),
                    ) { entry ->
                        val initialMode = entry.arguments?.getString("mode") ?: "timed"
                        val targetRound = state.rounds.firstOrNull { it.id == state.targetAddRoundId }
                            ?: state.rounds.firstOrNull { it.workoutId == state.currentBuilderWorkout?.id }
                            ?: state.rounds.firstOrNull()

                        AddExerciseScreen(
                            roundTitle = targetRound?.title ?: "Round",
                            initialMode = initialMode,
                            routines = state.activeRoutines,
                            initialSoloRoutineId = state.targetSoloRoutineId ?: 0L,
                            onClose = { navController.popBackStack() },
                            onAddTimedOrRep = { exName, type, workSec, breakSec, sets, reps ->
                                targetRound?.let { round ->
                                    vm.addExercise(round.id, exName, type, workSec, breakSec, sets, reps)
                                }
                            },
                            onAddSolo = { soloName, durationMin, daysCsv, musicTracksJson, loopMusic, reminderTime, routineId ->
                                vm.addSoloActivity(
                                    name = soloName,
                                    durationMin = durationMin,
                                    daysCsv = daysCsv,
                                    musicTracksJson = musicTracksJson,
                                    loopMusic = loopMusic,
                                    reminderTime = reminderTime,
                                    routineId = routineId,
                                )
                            },
                        )
                    }

                    composable(
                        route = "edit_solo/{soloId}",
                        arguments = listOf(navArgument("soloId") { type = NavType.LongType }),
                    ) { entry ->
                        val soloId = entry.arguments?.getLong("soloId") ?: 0L
                        val solo = state.soloActivities.firstOrNull { it.id == soloId }
                        if (solo != null) {
                            AddExerciseScreen(
                                roundTitle = "",
                                initialMode = "solo",
                                routines = state.activeRoutines,
                                editingSolo = solo,
                                onClose = { navController.popBackStack() },
                                onAddTimedOrRep = { _, _, _, _, _, _ -> },
                                onAddSolo = { soloName, durationMin, daysCsv, musicTracksJson, loopMusic, reminderTime, routineId ->
                                    vm.updateSoloActivity(
                                        solo.copy(
                                            name = soloName.trim().ifBlank { solo.name },
                                            durationMin = durationMin.coerceIn(1, 300),
                                            assignedDaysCsv = daysCsv,
                                            musicTracksJson = musicTracksJson,
                                            loopMusic = loopMusic,
                                            reminderTime = reminderTime,
                                            routineId = routineId,
                                        )
                                    )
                                },
                            )
                        }
                    }

                    composable(
                        route = "solo_player/{playMusic}/{loopMusic}",
                        arguments = listOf(
                            navArgument("playMusic") { type = NavType.BoolType },
                            navArgument("loopMusic") { type = NavType.BoolType },
                        ),
                    ) { entry ->
                        val playMusic = entry.arguments?.getBoolean("playMusic") ?: false
                        val loopMusic = entry.arguments?.getBoolean("loopMusic") ?: true
                        val solo = state.currentActiveSolo
                        if (solo != null) {
                            SoloPlayerScreen(
                                solo = solo,
                                startMusicImmediately = playMusic,
                                initialLoopMusic = loopMusic,
                                keepScreenAwake = state.prefs.keepScreenAwakeEnabled,
                                onUpdateSolo = vm::updateSoloActivity,
                                onFinish = { elapsedSec ->
                                    vm.completeSoloSession(solo, elapsedSec)
                                    navController.popBackStack()
                                },
                                onExit = { navController.popBackStack() },
                            )
                        }
                    }

                    composable("player") {
                        val workout = state.currentPlayerWorkout
                        val activeFlow = state.activeFlow
                        if (workout != null) {
                            val steps = remember(workout.id, state.rounds, state.exercises) {
                                vm.buildPlayerSteps(workout)
                            }
                            val roundCount = state.rounds.count { it.workoutId == workout.id }
                            val flowLabel = activeFlow?.let { f ->
                                "${f.flowName} · ${f.currentIndex + 1}/${f.workoutIds.size}"
                            }
                            val nextFlowWorkoutTitle = activeFlow?.let { f ->
                                val nextId = f.workoutIds.getOrNull(f.currentIndex + 1)
                                if (nextId != null) state.workouts.firstOrNull { it.id == nextId }?.title else null
                            }
                            val flowBreakAfterSec = activeFlow?.let { f ->
                                if (f.currentIndex < f.workoutIds.lastIndex) f.breakBetweenWorkoutsSec.coerceIn(0, 600) else 0
                            } ?: 0
                            val skipInitialPrepare = activeFlow != null && activeFlow.currentIndex > 0 && activeFlow.breakBetweenWorkoutsSec > 0
                            key(workout.id, activeFlow?.flowId, activeFlow?.currentIndex) {
                                ActivePlayerScreen(
                                    workout = workout,
                                    steps = steps,
                                    soundCuesEnabled = state.prefs.soundCuesEnabled,
                                    keepScreenAwake = state.prefs.keepScreenAwakeEnabled,
                                    flowLabel = flowLabel,
                                    nextFlowWorkoutTitle = nextFlowWorkoutTitle,
                                    flowBreakAfterSec = flowBreakAfterSec,
                                    skipInitialPrepare = skipInitialPrepare,
                                    onExit = {
                                        vm.exitPlayer()
                                        navController.popBackStack()
                                    },
                                    onCompleteWorkout = { durationSec, repsLogged ->
                                        vm.finishWorkoutSession(
                                            workout = workout,
                                            roundsCount = roundCount,
                                            durationSec = durationSec,
                                            repsLogged = repsLogged,
                                            onAdvanceInFlow = { /* stays on player route; key() resets for next workout */ },
                                            onDone = {
                                                navController.navigate("summary") {
                                                    popUpTo("player") { inclusive = true }
                                                }
                                            },
                                        )
                                    },
                                )
                            }
                        }
                    }

                    composable("summary") {
                        val summary = state.lastSessionSummary ?: LastSessionSummary(
                            workoutTitle = "Session Complete",
                            roundsCount = 1,
                            loopsCompleted = 1,
                            totalLoops = 1,
                            durationSec = 0,
                            repsLogged = 0,
                            highlights = emptyList(),
                        )
                        WorkoutCompleteScreen(
                            summary = summary,
                            onViewProgress = {
                                navController.navigate(VelonTab.Progress.route) {
                                    popUpTo(VelonTab.Routine.route) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onBackToRoutine = {
                                navController.navigate(VelonTab.Routine.route) {
                                    popUpTo(VelonTab.Routine.route) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(VelonTab.Focus.route) {
                        FocusStopwatchScreen(
                            state = state,
                            mode = focusMode,
                            stopwatch = focusStopwatch,
                            timer = focusTimer,
                            audioState = focusAudioState,
                            onSelectMode = vm::setFocusMode,
                            onToggleRunning = vm::toggleFocusStopwatch,
                            onLap = vm::recordFocusLap,
                            onReset = vm::resetFocusStopwatch,
                            onLogSession = vm::logFocusSession,
                            onSetTimerDuration = vm::setFocusTimerDuration,
                            onAddTimerMinute = { vm.addFocusTimerSeconds(60) },
                            onToggleTimerRunning = vm::toggleFocusTimer,
                            onResetTimer = vm::resetFocusTimer,
                            onLogTimerSession = vm::logFocusTimerSession,
                            onAddTimerMusicTracks = vm::addFocusTimerMusicTracks,
                            onRemoveTimerMusicTrack = vm::removeFocusTimerMusicTrack,
                            onClearTimerMusic = vm::clearFocusTimerMusic,
                            onSetTimerLoopMusic = vm::setFocusTimerLoopMusic,
                            onToggleTimerMusicPlayPause = vm::toggleFocusTimerMusicPlayPause,
                            onNextTimerTrack = vm::skipNextFocusTimerTrack,
                            onPrevTimerTrack = vm::skipPrevFocusTimerTrack,
                        )
                    }

                    composable(VelonTab.Progress.route) {
                        ProgressTrackerScreen(
                            state = state,
                            onUpdateRoutine = vm::updateRoutine,
                            onCompleteRoutine = vm::completeRoutine,
                            onViewVault = {
                                navController.navigate("settings") {
                                    launchSingleTop = true
                                }
                            },
                            onBuildWorkout = {
                                vm.createWorkout("New Circuit", routineId = 0L) {
                                    navController.navigate("builder_edit")
                                }
                            },
                            onCreateRoutine = {
                                vm.createRoutineAndOpen("New Routine") {
                                    navController.navigate("routine_setup")
                                }
                            },
                            onAdjustWeeklyGoal = { delta -> vm.adjustWeeklyGoalProgress(delta) },
                            onAddTrackedValue = vm::addTrackedValue,
                            onUpdateTrackedValue = vm::updateTrackedValue,
                            onDeleteTrackedValue = vm::deleteTrackedValue,
                            onLogTrackedValueEntry = vm::logTrackedValueEntry,
                            onDeleteTrackedValueEntry = vm::deleteTrackedValueEntry,
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            state = state,
                            onBack = {
                                if (!navController.popBackStack()) {
                                    navController.navigate(VelonTab.Routine.route) {
                                        popUpTo(VelonTab.Routine.route) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onSelectTheme = vm::setTheme,
                            onSetDarkMode = vm::setDarkMode,
                            onSetSoundCues = vm::setSoundCues,
                            onSetAutoRotate = vm::setAutoRotate,
                            onSetKeepAwake = vm::setKeepAwake,
                            exportBackupJson = vm::exportBackupJson,
                            onImportBackupJson = vm::importBackupJson,
                            onResetAllData = vm::resetAllData,
                            onCleanSlate = vm::cleanSlate,
                        )
                    }
                }
            }
        }
            if (washAlpha.value > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    activeColors.primaryContainer.copy(alpha = washAlpha.value),
                                    activeColors.primary.copy(alpha = washAlpha.value * 0.4f),
                                    ComposeColor.Transparent,
                                ),
                            ),
                        ),
                )
            }
        }
    }
}
