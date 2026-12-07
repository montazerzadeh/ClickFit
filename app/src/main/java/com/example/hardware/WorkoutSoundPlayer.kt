package com.example.hardware

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.util.Log

private const val TAG = "WorkoutSoundPlayer"

/**
 * Permission-free audio feedback engine for ClickFit workout player & rest timer.
 * Uses STREAM_MUSIC via ToneGenerator with graceful fallbacks on headless/test environments.
 */
object WorkoutSoundPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun playSetLoggedTone() {
        playToneSequence(
            listOf(
                ToneStep(ToneGenerator.TONE_PROP_ACK, 110, 0L)
            ),
            volume = 80
        )
    }

    fun playCountdownTick(secondsLeft: Int) {
        val duration = if (secondsLeft == 1) 160 else 95
        playToneSequence(
            listOf(
                ToneStep(ToneGenerator.TONE_PROP_BEEP, duration, 0L)
            ),
            volume = 85
        )
    }

    fun playRestFinishedChime() {
        playToneSequence(
            listOf(
                ToneStep(ToneGenerator.TONE_PROP_BEEP2, 180, 0L),
                ToneStep(ToneGenerator.TONE_PROP_BEEP2, 220, 220L),
                ToneStep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 320, 470L)
            ),
            volume = 100
        )
    }

    private data class ToneStep(
        val toneType: Int,
        val durationMs: Int,
        val delayMs: Long
    )

    private fun playToneSequence(steps: List<ToneStep>, volume: Int) {
        steps.forEach { step ->
            val playAction = Runnable {
                try {
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, volume.coerceIn(0, 100))
                    tg.startTone(step.toneType, step.durationMs)
                    mainHandler.postDelayed({
                        try {
                            tg.release()
                        } catch (_: Exception) {
                        }
                    }, step.durationMs + 80L)
                } catch (e: Exception) {
                    Log.w(TAG, "Audio tone unavailable: ${e.message}")
                }
            }
            if (step.delayMs <= 0L) {
                playAction.run()
            } else {
                mainHandler.postDelayed(playAction, step.delayMs)
            }
        }
    }
}
