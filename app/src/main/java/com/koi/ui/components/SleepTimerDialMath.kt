package com.koi.ui.components

import kotlin.math.roundToInt

/**
 * Pure-Kotlin angle and duration helpers for the minimal concentric sleep timer dial clock.
 */
object SleepTimerDialMath {

    const val MAX_TIMER_SECONDS = 23 * 3600 + 59 * 60 + 59

    /**
     * Normalizes an angle in degrees to [0, 360).
     */
    fun normalizeAngleDeg(deg: Float): Float {
        val m = deg % 360f
        return if (m < 0f) m + 360f else m
    }

    /**
     * Shortest signed angular difference from [fromDeg] to [toDeg] in [-180, 180].
     */
    fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    /**
     * Converts seconds into (hours, minutes, seconds), clamped to [0, MAX_TIMER_SECONDS].
     */
    fun decomposeDuration(totalSeconds: Int): Triple<Int, Int, Int> {
        val clamped = totalSeconds.coerceIn(0, MAX_TIMER_SECONDS)
        val hours = clamped / 3600
        val minutes = (clamped % 3600) / 60
        val seconds = clamped % 60
        return Triple(hours, minutes, seconds)
    }

    /**
     * Composes hours, minutes, seconds into clamped total seconds.
     */
    fun composeDuration(hours: Int, minutes: Int, seconds: Int): Int {
        return (hours * 3600 + minutes * 60 + seconds).coerceIn(0, MAX_TIMER_SECONDS)
    }

    /**
     * Formats total seconds cleanly for minimal display.
     */
    fun formatDuration(totalSeconds: Int): String {
        val (h, m, s) = decomposeDuration(totalSeconds)
        return if (h > 0) {
            String.format("%dh %02dm %02ds", h, m, s)
        } else {
            String.format("%02dm %02ds", m, s)
        }
    }

    /**
     * Converts a continuous dial angle into a discrete wrapped tick value.
     */
    fun dialAngleToValue(dialAngleDeg: Float, stepAngleDeg: Float, modulus: Int): Int {
        val rawUnits = (-dialAngleDeg / stepAngleDeg).roundToInt()
        val mod = rawUnits % modulus
        return if (mod < 0) mod + modulus else mod
    }
}
