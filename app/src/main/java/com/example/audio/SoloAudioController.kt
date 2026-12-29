package com.example.audio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.SoloMusicTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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
        uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Audio track" } ?: "Audio track"
    } catch (_: Exception) {
        uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Audio track" } ?: "Audio track"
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
    } catch (_: Exception) {
    }
}

class SoloAudioController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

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
        try {
            mediaPlayer?.isLooping = loop && _state.value.tracks.size == 1
        } catch (_: Exception) {
        }
    }

    fun pause() {
        val current = _state.value
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = current.copy(isPlaying = false)
            }
        } catch (_: Exception) {
        }
    }

    fun resume() {
        val current = _state.value
        if (current.tracks.isEmpty()) return
        val mp = mediaPlayer
        if (mp == null) {
            playAt(current.currentIndex.coerceIn(0, current.tracks.lastIndex))
            return
        }
        try {
            if (!mp.isPlaying) {
                mp.start()
                _state.value = current.copy(isPlaying = true, errorMessage = null)
            }
        } catch (_: Exception) {
            playAt(current.currentIndex.coerceIn(0, current.tracks.lastIndex))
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
            try {
                mediaPlayer?.isLooping = loop && tracks.size == 1
            } catch (_: Exception) {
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
        val mp = mediaPlayer
        if (mp == null) {
            playAt(current.currentIndex)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.value = current.copy(isPlaying = false)
            } else {
                mp.start()
                _state.value = current.copy(isPlaying = true, errorMessage = null)
            }
        } catch (_: Exception) {
            playAt(current.currentIndex)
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

        try {
            val uri = Uri.parse(track.uri)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = current.isLooping && current.tracks.size == 1
                setOnCompletionListener {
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
                setOnErrorListener { _, _, _ ->
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        errorMessage = "Could not play \"${track.name}\". Verify the file is still on your device.",
                    )
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = true,
                errorMessage = null,
            )
        } catch (_: Exception) {
            _state.value = current.copy(
                currentIndex = index,
                isPlaying = false,
                errorMessage = "File unavailable: \"${track.name}\". Re-select it from your device.",
            )
        }
    }

    fun stopAndRelease() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = _state.value.copy(isPlaying = false)
    }
}
