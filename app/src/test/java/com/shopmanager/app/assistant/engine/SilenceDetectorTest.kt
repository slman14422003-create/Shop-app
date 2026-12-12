package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SilenceDetectorTest {

    private val stopAfter = SilenceDetector.Action.STOP_AFTER_SPEECH
    private val stopNone = SilenceDetector.Action.STOP_NO_SPEECH
    private val go = SilenceDetector.Action.CONTINUE

    /** يعايَر بـ 0 dB كل 100ms من t=0 حتى 400. */
    private fun calibrated(autoStopMs: Long = 1500L): SilenceDetector {
        val d = SilenceDetector(autoStopMs)
        for (t in 0L..400L step 100L) assertEquals(go, d.onLevel(0f, t))
        return d
    }

    @Test fun stops_after_speech_then_silence() {
        val d = calibrated()
        assertEquals(go, d.onLevel(0f, 500))
        assertEquals(go, d.onLevel(8f, 600))
        assertEquals(go, d.onLevel(8f, 700))
        assertEquals(go, d.onLevel(8f, 800))
        var t = 900L
        while (t <= 2200L) { assertEquals("t=$t", go, d.onLevel(0f, t)); t += 100 }
        assertEquals(stopAfter, d.onLevel(0f, 2300))
    }

    @Test fun no_stop_during_continuous_speech() {
        val d = calibrated()
        var t = 500L
        while (t <= 6000L) { assertEquals("t=$t", go, d.onLevel(8f, t)); t += 100 }
    }

    @Test fun no_speech_stops_at_seven_seconds() {
        val d = calibrated()
        var t = 500L
        while (t <= 6900L) { assertEquals("t=$t", go, d.onLevel(0f, t)); t += 100 }
        assertEquals(stopNone, d.onLevel(0f, 7000))
    }

    @Test fun constant_noise_never_counts_as_speech() {
        val d = SilenceDetector(1500L)
        var t = 0L
        while (t <= 6900L) {
            assertEquals("t=$t", go, d.onLevel(5f, t))
            t += 100
        }
        assertFalse(d.heardSpeech)
    }

    @Test fun single_spike_is_not_speech() {
        val d = calibrated()
        assertEquals(go, d.onLevel(8f, 500))
        assertEquals(go, d.onLevel(0f, 600))
        assertFalse(d.heardSpeech)
    }

    @Test fun markSpeech_then_silence_stops_at_exactly_autoStop() {
        val d = SilenceDetector(1500L)
        d.markSpeech(1000)
        assertEquals(go, d.onLevel(0f, 2499))
        assertEquals(stopAfter, d.onLevel(0f, 2500))
    }
}
