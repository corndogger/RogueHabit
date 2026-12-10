package com.slatehabit.app.widget

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.slatehabit.app.data.local.entity.SoundMode

object WorkoutAudioHelper {

    private var toneGenerator: ToneGenerator? = null

    private fun getOrCreateToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            runCatching {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            }
        }
        return toneGenerator
    }

    /**
     * Plays 3-2-1 countdown cue:
     * - SOUND: ToneGenerator beep + subtle haptic tick
     * - HAPTICS: Crisp tactile vibration ONLY (zero ToneGenerator audio; never ducks music/podcasts)
     * - MUTED: Silent
     */
    fun playCountdownTick(context: Context, mode: SoundMode) {
        when (mode) {
            SoundMode.SOUND -> {
                vibrateShortTick(context)
                runCatching { getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP, 80) }
            }
            SoundMode.HAPTICS -> {
                vibrateCrispCountdownPulse(context)
            }
            SoundMode.MUTED -> Unit
        }
    }

    /**
     * Plays 00:00 finish cue:
     * - SOUND: Distinct higher double-chirp (TONE_PROP_ACK) + strong haptic
     * - HAPTICS: Double tactile vibration pulse ONLY (zero audio ducking)
     * - MUTED: Silent
     */
    fun playCountdownFinishChirp(context: Context, mode: SoundMode) {
        when (mode) {
            SoundMode.SOUND -> {
                vibrateStrongPulse(context)
                runCatching { getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_ACK, 180) }
            }
            SoundMode.HAPTICS -> {
                vibrateDoubleFinishPulse(context)
            }
            SoundMode.MUTED -> Unit
        }
    }

    fun playTempoPhaseTick(context: Context, mode: SoundMode) {
        when (mode) {
            SoundMode.SOUND -> runCatching {
                getOrCreateToneGenerator()?.startTone(ToneGenerator.TONE_PROP_BEEP2, 35)
            }
            SoundMode.HAPTICS -> vibrateShortTick(context)
            SoundMode.MUTED -> Unit
        }
    }

    private fun vibrateShortTick(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(20L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun vibrateCrispCountdownPulse(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun vibrateStrongPulse(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else {
                vibrator.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun vibrateDoubleFinishPulse(context: Context) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val pattern = longArrayOf(0L, 65L, 70L, 95L)
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
