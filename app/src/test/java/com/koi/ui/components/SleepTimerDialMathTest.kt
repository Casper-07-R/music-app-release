package com.koi.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerDialMathTest {

    @Test
    fun testDecomposeComposeAndClamping() {
        assertEquals(Triple(0, 0, 0), SleepTimerDialMath.decomposeDuration(-5))
        assertEquals(Triple(1, 30, 45), SleepTimerDialMath.decomposeDuration(5445))
        assertEquals(Triple(23, 59, 59), SleepTimerDialMath.decomposeDuration(999999))
        assertEquals(5445, SleepTimerDialMath.composeDuration(1, 30, 45))
    }

    @Test
    fun testShortestAngleDeltaDeg() {
        assertEquals(10f, SleepTimerDialMath.shortestAngleDeltaDeg(355f, 5f), 1e-4f)
        assertEquals(-10f, SleepTimerDialMath.shortestAngleDeltaDeg(5f, 355f), 1e-4f)
        assertEquals(-6f, SleepTimerDialMath.shortestAngleDeltaDeg(-354f, 0f), 1e-4f)
    }

    @Test
    fun testFormatAndDialMapping() {
        assertEquals("30m 00s", SleepTimerDialMath.formatDuration(1800))
        assertEquals("1h 05m 09s", SleepTimerDialMath.formatDuration(3909))
        assertEquals(10, SleepTimerDialMath.dialAngleToValue(-60f, 6f, 60))
        assertEquals(33, SleepTimerDialMath.dialAngleToValue(-198f, 6f, 60))
        assertEquals(14, SleepTimerDialMath.dialAngleToValue(-210f, 15f, 24))
    }
}
