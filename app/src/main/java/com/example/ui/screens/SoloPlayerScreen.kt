package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SoloAudioController
import com.example.audio.persistAudioReadPermission
import com.example.audio.resolveAudioDisplayName
import com.example.data.SoloActivityEntity
import com.example.data.SoloMusicTrack
import com.example.data.decodeMusicTracks
import com.example.data.encodeMusicTracks
import com.example.ui.components.VelonCard
import com.example.ui.components.VelonCircleIconButton
import com.example.ui.components.formatTimeMmSs
import com.example.ui.components.velonScreenBackgroundColor
import com.example.ui.components.velonTopInset
import com.example.ui.theme.VelonMono
import com.example.ui.theme.VelonTokens
import kotlinx.coroutines.delay

@Composable
fun SoloPlayerScreen(
    solo: SoloActivityEntity,
    startMusicImmediately: Boolean,
    initialLoopMusic: Boolean,
    keepScreenAwake: Boolean,
    onUpdateSolo: (SoloActivityEntity) -> Unit,
    onFinish: (elapsedSec: Int) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = VelonTokens.colors
    val context = LocalContext.current

    val audioController = remember(context) { SoloAudioController(context) }
    val audioState by audioController.state.collectAsState()
    val savedTracks = remember(solo.musicTracksJson) { decodeMusicTracks(solo.musicTracksJson) }

    LaunchedEffect(solo.id) {
        audioController.loadTracks(
            tracks = savedTracks,
            loop = initialLoopMusic,
            autoPlay = startMusicImmediately && savedTracks.isNotEmpty(),
        )
    }

    DisposableEffect(audioController, keepScreenAwake) {
        val window = (context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            audioController.stopAndRelease()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler {
        audioController.stopAndRelease()
        onExit()
    }

    val totalSeconds = remember(solo.durationMin) { (solo.durationMin.coerceAtLeast(1)) * 60 }
    var remainingSeconds by rememberSaveable(solo.id) { mutableIntStateOf(totalSeconds) }
    var elapsedSeconds by rememberSaveable(solo.id) { mutableIntStateOf(0) }
    var isPaused by rememberSaveable { mutableStateOf(false) }

    val addMoreAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val newTracks = uris.map { uri ->
                persistAudioReadPermission(context, uri)
                SoloMusicTrack(uri = uri.toString(), name = resolveAudioDisplayName(context, uri))
            }
            val existing = savedTracks.map { it.uri }.toSet()
            val merged = savedTracks + newTracks.filterNot { existing.contains(it.uri) }
            onUpdateSolo(solo.copy(musicTracksJson = encodeMusicTracks(merged), loopMusic = audioState.isLooping))
            audioController.loadTracks(merged, loop = audioState.isLooping, autoPlay = true)
        }
    }

    LaunchedEffect(isPaused) {
        while (!isPaused) {
            delay(1000L)
            elapsedSeconds++
            if (remainingSeconds > 0) {
                remainingSeconds--
            }
        }
    }

    val ringProgress by animateFloatAsState(
        targetValue = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "soloRing",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(velonScreenBackgroundColor()),
        contentAlignment = Alignment.TopCenter,
    ) {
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
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VelonCircleIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = "Exit solo activity",
                    onClick = {
                        audioController.stopAndRelease()
                        onExit()
                    },
                    testTag = "solo_player_exit_btn",
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SOLO ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.tertiary,
                    )
                    Text(
                        text = "${solo.durationMin} min · ${solo.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(c.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = c.onTertiaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Center Countdown Ring + Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier.size(228.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 12.dp.toPx()
                        drawArc(
                            color = c.surfaceContainerHigh,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = c.tertiary,
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (remainingSeconds == 0) "COMPLETE" else "REMAINING",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.tertiary,
                        )
                        Text(
                            text = formatTimeMmSs(remainingSeconds),
                            style = VelonMono.heroMobile,
                            color = c.primary,
                            modifier = Modifier.testTag("solo_timer_readout"),
                        )
                        Text(
                            text = "${formatTimeMmSs(elapsedSeconds)} elapsed",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = solo.name,
                    style = MaterialTheme.typography.displayLarge,
                    color = c.onSurface,
                    textAlign = TextAlign.Center,
                )

                // Play / Pause Timer Button
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(c.primaryContainer)
                        .clickable { isPaused = !isPaused }
                        .testTag("solo_timer_pause_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = if (isPaused) "Resume timer" else "Pause timer",
                        tint = c.onPrimaryContainer,
                        modifier = Modifier.size(34.dp),
                    )
                }

                // Music Card
                VelonCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = if (audioState.isPlaying) c.volt else c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (audioState.tracks.isEmpty()) {
                                        "NO MUSIC ADDED"
                                    } else {
                                        "MUSIC · ${audioState.currentIndex + 1} OF ${audioState.tracks.size}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.secondary,
                                )
                            }

                            if (audioState.tracks.isNotEmpty()) {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            val nextLoop = !audioState.isLooping
                                            audioController.setLooping(nextLoop)
                                            onUpdateSolo(solo.copy(loopMusic = nextLoop))
                                        }
                                        .testTag("solo_player_loop_btn"),
                                    shape = CircleShape,
                                    color = if (audioState.isLooping) c.secondaryContainer else c.surfaceContainerHigh,
                                    border = if (audioState.isLooping) BorderStroke(1.dp, c.volt) else BorderStroke(1.dp, c.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Repeat,
                                            contentDescription = "Toggle loop",
                                            tint = if (audioState.isLooping) c.volt else c.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (audioState.isLooping) "Loop On" else "Loop Off",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (audioState.isLooping) c.onSecondaryContainer else c.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        if (audioState.tracks.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .clickable { addMoreAudioLauncher.launch(arrayOf("audio/*")) }
                                    .testTag("solo_player_add_music_btn"),
                                shape = CircleShape,
                                color = c.surfaceContainerHigh,
                                border = BorderStroke(1.dp, c.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircle,
                                        contentDescription = null,
                                        tint = c.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "  Pick songs from phone",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.primary,
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = audioState.currentTrack?.name ?: "Track",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                audioState.errorMessage?.let { err ->
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.error,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (audioState.tracks.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainerHigh)
                                                .clickable { audioController.playPrevious() }
                                                .testTag("solo_music_prev"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous song", tint = c.onSurface)
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 20.dp)
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(c.tertiaryContainer)
                                            .clickable { audioController.togglePlayPause() }
                                            .testTag("solo_music_play_pause"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (audioState.isPlaying) "Pause music" else "Play music",
                                            tint = c.onTertiaryContainer,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }

                                    if (audioState.tracks.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(c.surfaceContainerHigh)
                                                .clickable { audioController.playNext() }
                                                .testTag("solo_music_next"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = "Next song", tint = c.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Finish & Log CTA
            Button(
                onClick = {
                    audioController.stopAndRelease()
                    onFinish(elapsedSeconds.coerceAtLeast(60))
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.primaryContainer,
                    contentColor = c.onPrimaryContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("solo_finish_log_btn"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "  Finish & Log Activity",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}
