package com.example.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lightweight, fault-tolerant wrapper around [ToneGenerator] that handles initialization
 * failures, playback errors, and safe release without catching fatal JVM errors.
 */
class SoundCuePlayer(
    private val streamType: Int = AudioManager.STREAM_MUSIC,
    private val volume: Int = 60,
) {
    private var generator: ToneGenerator? = runCatching {
        ToneGenerator(streamType, volume.coerceIn(0, 100))
    }.onFailure { err ->
        Log.w(TAG, "Unable to initialize ToneGenerator", err)
    }.getOrNull()

    fun play(toneType: Int, durationMs: Int) {
        val gen = generator ?: return
        try {
            gen.startTone(toneType, durationMs.coerceAtLeast(10))
        } catch (e: RuntimeException) {
            Log.w(TAG, "Tone playback failed", e)
        }
    }

    fun release() {
        val gen = generator ?: return
        generator = null
        try {
            gen.release()
        } catch (e: RuntimeException) {
            Log.w(TAG, "ToneGenerator release failed", e)
        }
    }

    companion object {
        private const val TAG = "SoundCuePlayer"

        /**
         * Plays a single short cue and releases the underlying generator after [durationMs].
         */
        fun playOneShot(
            scope: CoroutineScope,
            toneType: Int,
            durationMs: Int,
            streamType: Int = AudioManager.STREAM_NOTIFICATION,
            volume: Int = 75,
        ) {
            val gen = try {
                ToneGenerator(streamType, volume.coerceIn(0, 100))
            } catch (e: RuntimeException) {
                Log.w(TAG, "Unable to create one-shot ToneGenerator", e)
                return
            }
            try {
                val safeDuration = durationMs.coerceAtLeast(20)
                gen.startTone(toneType, safeDuration)
                scope.launch {
                    try {
                        delay(safeDuration + 200L)
                    } finally {
                        try {
                            gen.release()
                        } catch (e: RuntimeException) {
                            Log.w(TAG, "One-shot ToneGenerator release failed", e)
                        }
                    }
                }
            } catch (e: RuntimeException) {
                Log.w(TAG, "One-shot tone playback failed", e)
                runCatching { gen.release() }
            }
        }
    }
}
