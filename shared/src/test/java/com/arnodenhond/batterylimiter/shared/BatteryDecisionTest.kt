package com.arnodenhond.batterylimiter.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryDecisionTest {
    @Test fun bothStatesAndAllBoundaries() {
        val samples = listOf(0, 32, 33, 49, 50, 51, 66, 67, 100)
        for (limits in listOf(Thresholds(), Thresholds(0, 100), Thresholds(49, 51))) {
            for (plug in listOf(0, 1)) {
                for (value in samples) {
                    val action = when {
                        plug == 0 && value < limits.minimum -> Action.CONNECT
                        plug == 1 && value > limits.maximum -> Action.DISCONNECT
                        else -> null
                    }
                    val expected = Decision(Power(plug == 1), action == null, action?.let { Alert(it, value) })
                    val reading = Reading(plug, value, 100)
                    assertEquals("$limits $reading", expected, decide(Power(), limits, reading))
                    assertEquals(expected, decide(expected.power, limits, reading))
                }
            }
        }
    }

    @Test fun nearestPercentDeterminesBothDisplayAndThreshold() {
        val limits = Thresholds()
        fun result(plug: Int, level: Int, scale: Int) = decide(Power(), limits, Reading(plug, level, scale)).alert
        assertEquals(Alert(Action.DISCONNECT, 67), result(1, 2, 3))
        assertEquals(Alert(Action.DISCONNECT, 67), result(1, 665, 1000))
        assertNull(result(1, 664, 1000))
        assertNull(result(0, 325, 1000))
        assertEquals(Alert(Action.CONNECT, 32), result(0, 324, 1000))
        assertEquals(Alert(Action.DISCONNECT, 100), result(1, Int.MAX_VALUE, Int.MAX_VALUE))
        assertEquals(50, Reading(1, 1_073_741_823, Int.MAX_VALUE).percentage())
    }

    @Test fun missingPowerIgnoresEvenValidLevel() {
        val previous = Power(true, true)
        for (plug in listOf(null, -1, Int.MIN_VALUE)) {
            assertEquals(Decision(previous), decide(previous, Thresholds(), Reading(plug, 0, 100)))
        }
    }

    @Test fun invalidLevelsOnlyApplyPowerChanges() {
        for ((level, scale) in listOf(null to 100, 40 to null, 0 to 0, 0 to -1, -1 to 100, 101 to 100)) {
            val reading = Reading(0, level, scale)
            assertEquals(Decision(Power(false)), decide(Power(), Thresholds(), reading))
            assertEquals(Decision(Power(false, true)), decide(Power(false, true), Thresholds(), reading))
            assertEquals(Decision(Power(false), true), decide(Power(true, true), Thresholds(), reading))
        }
    }

    @Test fun sourceChangesAndRepeatedEventsPreserveSilence() {
        for (plug in listOf(1, 2, 4, 8, Int.MAX_VALUE)) {
            val silent = Power(true, true)
            assertEquals(Decision(silent, true), decide(silent, Thresholds(), Reading(plug, 90, 100)))
        }
    }

    @Test fun powerTransitionCanDismissAndAlertInOneEvent() {
        assertEquals(
            Decision(Power(false), true, Alert(Action.CONNECT, 2)),
            decide(Power(true, true), Thresholds(), Reading(0, 2, 100)),
        )
        assertEquals(
            Decision(Power(true), true, Alert(Action.DISCONNECT, 95)),
            decide(Power(false, true), Thresholds(), Reading(4, 95, 100)),
        )
    }
}
