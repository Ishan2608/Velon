package com.example.audio

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.SoloMusicTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val AUDIO_TAG = "SoloAudioController"
private val ALLOWED_AUDIO_SCHEMES = setOf(
    ContentResolver.SCHEME_CONTENT,
    ContentResolver.SCHEME_FILE,
    ContentResolver.SCHEME_ANDROID_RESOURCE,
)

data class SoloAudioState(
    val tracks: List<SoloMusicTrack> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = true,
    val errorMessage: String? = null,
) {
    val currentTrack: SoloMusicTrack?
        get() = tracks.getOrNull(currentIndex)
}

fun resolveAudioDisplayName(context: Context, uri: Uri): String {
    val fallback = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Audio track" } ?: "Audio track"
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
        fallback
    } catch (e: SecurityException) {
        Log.w(AUDIO_TAG, "No read permission for audio display name", e)
        fallback
    } catch (e: RuntimeException) {
        Log.w(AUDIO_TAG, "Failed resolving audio display name", e)
        fallback
    }
}

fun persistAudioReadPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    } catch (_: SecurityException) {
        // Some document providers only grant temporary read permission; playback still works for current session.
    } catch (e: RuntimeException) {
        Log.w(AUDIO_TAG, "Unable to persist audio URI permission", e)
    }
}

class SoloAudioController(private val context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared: Boolean = false
    private var playbackGeneration: Int = 0
    private var playWhenPrepared: Boolean = false

    private val _state = MutableStateFlow(SoloAudioState())
    val state: StateFlow<SoloAudioState> = _state.asStateFlow()

    fun loadTracks(tracks: List<SoloMusicTrack>, loop: Boolean, autoPlay: Boolean) {
        stopAndRelease()
        _state.value = SoloAudioState(
            tracks = tracks,
            currentIndex = 0,
            isPlaying = false,
            isLooping = loop,
            errorMessage = null,
        )
        if (autoPlay && tracks.isNotEmpty()) {
            playAt(0)
        }
    }

    fun setLooping(loop: Boolean) {
        _state.value = _state.value.copy(isLooping = loop)
        if (!isPrepared) return
        try {
            mediaPlayer?.isLooping = loop && _state.value.tracks.size == 1
        } catch (e: IllegalStateException) {
            Log.w(AUDIO_TAG, "Failed updating looping state", e)
        }
    }

    fun pause() {
        val current = _state.value
        val mp = mediaPlayer ?: return
        playWhenPrepared = false
        if (!isPrepared) {
            _state.value = current.copy(isPlaying = false)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = current.copy(isPlaying = false)
            }
        } catch (e: IllegalStateException) {
            Log.w(AUDIO_TAG, "Failed pausing MediaPlayer", e)
            stopAndRelease()
        }
    }

    fun resume() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val safeIndex = current.currentIndex.coerceIn(0, current.tracks.lastIndex)
        val mp = mediaPlayer
        if (mp == null) {
            playAt(safeIndex)
            return
        }
        if (!isPrepared) {
            playWhenPrepared = true
            return
        }
        try {
            if (!mp.isPlaying) {
                mp.start()
                _state.value = current.copy(isPlaying = true, errorMessage = null)
            }
        } catch (e: IllegalStateException) {
            Log.w(AUDIO_TAG, "Failed resuming MediaPlayer; restarting track", e)
            playAt(safeIndex)
        }
    }

    fun updateTracks(tracks: List<SoloMusicTrack>, loop: Boolean, autoPlayIfIdle: Boolean) {
        val current = _state.value
        if (tracks.isEmpty()) {
            stopAndRelease()
            _state.value = SoloAudioState(isLooping = loop)
            return
        }
        val activeUri = current.currentTrack?.uri
        val newActiveIdx = if (activeUri != null) tracks.indexOfFirst { it.uri == activeUri } else -1
        if (mediaPlayer != null && newActiveIdx >= 0) {
            _state.value = current.copy(
                tracks = tracks,
                currentIndex = newActiveIdx,
                isLooping = loop,
            )
            if (isPrepared) {
                try {
                    mediaPlayer?.isLooping = loop && tracks.size == 1
                } catch (e: IllegalStateException) {
                    Log.w(AUDIO_TAG, "Failed updating loop mode after track update", e)
                }
            }
            if (autoPlayIfIdle && !current.isPlaying) {
                resume()
            }
        } else {
            loadTracks(tracks = tracks, loop = loop, autoPlay = autoPlayIfIdle)
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        if (current.isPlaying || playWhenPrepared) {
            pause()
        } else {
            resume()
        }
    }

    fun playNext() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val nextIdx = (current.currentIndex + 1) % current.tracks.size
        playAt(nextIdx)
    }

    fun playPrevious() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val prevIdx = if (current.currentIndex > 0) current.currentIndex - 1 else current.tracks.lastIndex
        playAt(prevIdx)
    }

    private fun playAt(index: Int) {
        val current = _state.value
        val track = current.tracks.getOrNull(index) ?: return
        stopAndRelease()

        val uri = try {
            Uri.parse(track.uri)
        } catch (e: RuntimeException) {
            Log.w(AUDIO_TAG, "Invalid track URI: ${track.uri}", e)
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = false,
                errorMessage = "Invalid audio link for \"${track.name}\".",
            )
            return
        }

        val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT)
        if (scheme !in ALLOWED_AUDIO_SCHEMES) {
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = false,
                errorMessage = "Unsupported audio source for \"${track.name}\". Pick a local audio file.",
            )
            return
        }

        val generation = ++playbackGeneration
        playWhenPrepared = true
        var candidate: MediaPlayer? = null

        try {
            candidate = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(appContext, uri)
                isLooping = current.isLooping && current.tracks.size == 1
                setOnPreparedListener { mp ->
                    if (generation != playbackGeneration) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    isPrepared = true
                    if (playWhenPrepared) {
                        try {
                            mp.start()
                            _state.value = _state.value.copy(
                                currentIndex = index,
                                isPlaying = true,
                                errorMessage = null,
                            )
                        } catch (e: IllegalStateException) {
                            Log.w(AUDIO_TAG, "Failed starting prepared MediaPlayer", e)
                            stopAndRelease()
                            _state.value = _state.value.copy(
                                errorMessage = "Could not start \"${track.name}\".",
                            )
                        }
                    } else {
                        _state.value = _state.value.copy(
                            currentIndex = index,
                            isPlaying = false,
                            errorMessage = null,
                        )
                    }
                }
                setOnCompletionListener {
                    if (generation != playbackGeneration) return@setOnCompletionListener
                    val latest = _state.value
                    if (latest.tracks.size <= 1) {
                        if (!latest.isLooping) {
                            _state.value = latest.copy(isPlaying = false)
                        }
                    } else {
                        val next = latest.currentIndex + 1
                        if (next < latest.tracks.size) {
                            playAt(next)
                        } else if (latest.isLooping) {
                            playAt(0)
                        } else {
                            _state.value = latest.copy(isPlaying = false)
                        }
                    }
                }
                setOnErrorListener { _, what, extra ->
                    if (generation != playbackGeneration) return@setOnErrorListener true
                    Log.w(AUDIO_TAG, "MediaPlayer error (what=$what, extra=$extra) for ${track.name}")
                    stopAndRelease()
                    _state.value = _state.value.copy(
                        currentIndex = index,
                        isPlaying = false,
                        errorMessage = "Could not play \"${track.name}\". Verify the file is still on your device.",
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = candidate
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = false,
                errorMessage = null,
            )
        } catch (e: Exception) {
            Log.w(AUDIO_TAG, "Failed opening track \"${track.name}\"", e)
            candidate?.let { mp ->
                runCatching { mp.release() }
            }
            mediaPlayer = null
            isPrepared = false
            playWhenPrepared = false
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = false,
                errorMessage = "File unavailable: \"${track.name}\". Re-select it from your device.",
            )
        }
    }

    fun stopAndRelease() {
        playbackGeneration++
        isPrepared = false
        playWhenPrepared = false
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
            } catch (e: IllegalStateException) {
                Log.w(AUDIO_TAG, "MediaPlayer stop skipped", e)
            }
            try {
                mp.release()
            } catch (e: RuntimeException) {
                Log.w(AUDIO_TAG, "MediaPlayer release failed", e)
            }
        }
        _state.value = _state.value.copy(isPlaying = false)
    }
}
