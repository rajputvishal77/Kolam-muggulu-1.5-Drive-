package com.example.ui.util

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Lightweight, safe native Android haptic feedback engine for Kolam Studio.
 * Combines View-level hardware haptics and API 30+ VibrationEffect compositions
 * for crisp, low-latency, studio-grade tactile cues when connecting dots on the canvas.
 */
object KolamHaptics {

    @Volatile
    private var lastDotPulseMs: Long = 0L

    private const val DOT_PULSE_COOLDOWN_MS = 26L

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Subtle, crisp tactile snap when the user connects two Pulli dots on the drawing canvas.
     * Uses calibrated low-intensity primitives on Android 11+ and View haptics with a 26ms
     * micro-cooldown so rapid multi-dot swipes stay crisp instead of muddy.
     */
    fun dotConnect(view: View?, context: Context, enabled: Boolean) {
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastDotPulseMs < DOT_PULSE_COOLDOWN_MS) return
        lastDotPulseMs = now

        val vibrator = getVibrator(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null && vibrator.hasVibrator()) {
            val playedComposition = runCatching {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                        .compose()
                    vibrator.vibrate(effect)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (playedComposition) return
        }

        if (performViewCanvasTick(view, subtle = false)) return

        vibratePredefinedOrOneShot(
            context = context,
            predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else -1,
            durationMs = 8L,
            amplitude = 64
        )
    }

    /**
     * Softer, slightly lower tactile release when separating/closing a bridge between two dots.
     */
    fun dotDisconnect(view: View?, context: Context, enabled: Boolean) {
        if (!enabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastDotPulseMs < DOT_PULSE_COOLDOWN_MS) return
        lastDotPulseMs = now

        val vibrator = getVibrator(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null && vibrator.hasVibrator()) {
            val playedComposition = runCatching {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.30f)
                        .compose()
                    vibrator.vibrate(effect)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (playedComposition) return
        }

        if (performViewCanvasTick(view, subtle = true)) return

        vibratePredefinedOrOneShot(
            context = context,
            predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else -1,
            durationMs = 6L,
            amplitude = 44
        )
    }

    /**
     * Refined two-step rising tactile flourish when connecting two dots completes a 1-Stroke Sikku Kolam.
     */
    fun sikkuComplete(view: View?, context: Context, enabled: Boolean) {
        if (!enabled) return
        lastDotPulseMs = SystemClock.elapsedRealtime()

        val vibrator = getVibrator(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null && vibrator.hasVibrator()) {
            val playedComposition = runCatching {
                if (vibrator.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                        VibrationEffect.Composition.PRIMITIVE_TICK
                    )
                ) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.78f, 46)
                        .compose()
                    vibrator.vibrate(effect)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (playedComposition) return
        }

        if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val handled = runCatching {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            }.getOrDefault(false)
            if (handled) return
        }

        doubleClick(context, enabled = true)
    }

    /** Crisp micro-tick for gate snaps, dot toggles, zoom nudges, and swatch picks. */
    fun tick(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibratePredefinedOrOneShot(
            context = context,
            predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else -1,
            durationMs = 10L,
            amplitude = 75
        )
    }

    /** Standard tactile click for buttons, playback controls, undo/redo, and tab switches. */
    fun click(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibratePredefinedOrOneShot(
            context = context,
            predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_CLICK else -1,
            durationMs = 18L,
            amplitude = 135
        )
    }

    /** Deeper confirmation pulse for Hold Full Preview, Delete, Clear, or AR surface lock. */
    fun heavy(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibratePredefinedOrOneShot(
            context = context,
            predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_HEAVY_CLICK else -1,
            durationMs = 28L,
            amplitude = 195
        )
    }

    /** Celebratory double-pulse for 1-Stroke Sikku completion, design saves, or AR capture. */
    fun doubleClick(context: Context, enabled: Boolean) {
        if (!enabled) return
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val timings = longArrayOf(0L, 18L, 55L, 24L)
                    val amps = intArrayOf(0, 140, 0, 200)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0L, 18L, 55L, 24L), -1)
                }
            }
        }
    }

    private fun performViewCanvasTick(view: View?, subtle: Boolean): Boolean {
        if (view == null) return false
        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                if (subtle) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.SEGMENT_TICK
                }
            }
            else -> HapticFeedbackConstants.CLOCK_TICK
        }
        return runCatching {
            view.performHapticFeedback(constant)
        }.getOrDefault(false)
    }

    private fun vibratePredefinedOrOneShot(
        context: Context,
        predefinedEffect: Int,
        durationMs: Long,
        amplitude: Int
    ) {
        val vibrator = getVibrator(context) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && predefinedEffect >= 0 -> {
                    vibrator.vibrate(VibrationEffect.createPredefined(predefinedEffect))
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }
}
