package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceLevelTest {

    @Test fun toUnit_maps_range() {
        val v = VoiceLevel()
        assertEquals(0f, v.toUnit(-2f), 1e-6f)
        assertEquals(1f, v.toUnit(10f), 1e-6f)
        assertEquals(0.5f, v.toUnit(4f), 1e-6f)
        assertEquals(0f, v.toUnit(-20f), 1e-6f)
        assertEquals(1f, v.toUnit(50f), 1e-6f)
    }

    @Test fun attack_is_faster_than_release() {
        val up = VoiceLevel()
        val rise = up.update(10f, 0)          // 0 -> 0.7
        val down = VoiceLevel()
        repeat(40) { down.update(10f, it * 10L) }
        val before = down.level
        val after = down.update(-2f, 500)     // ينزل بخطوة release
        assertTrue(rise > before - after)
    }

    @Test fun peak_holds_within_hold_window() {
        val v = VoiceLevel()
        v.update(10f, 0)
        val p0 = v.peak
        v.update(-2f, 300)
        assertEquals(p0, v.peak, 1e-6f)
        v.update(-2f, 600)
        assertEquals(p0, v.peak, 1e-6f)
    }

    @Test fun peak_falls_after_hold_and_never_below_level() {
        val v = VoiceLevel()
        v.update(10f, 0)
        val p0 = v.peak
        var t = 100L
        repeat(30) { v.update(-2f, t); t += 100 }
        assertTrue(v.peak < p0)
        assertTrue(v.peak >= v.level)
    }

    @Test fun barFraction_range_and_symmetry() {
        val bars = 7
        for (i in 0 until bars) {
            val f = VoiceLevel.barFraction(1f, i, bars)
            assertTrue(f in 0f..1f)
            assertEquals(f, VoiceLevel.barFraction(1f, bars - 1 - i, bars), 1e-5f)
        }
        assertTrue(VoiceLevel.barFraction(1f, 3, bars) > VoiceLevel.barFraction(1f, 0, bars))
        assertEquals(0f, VoiceLevel.barFraction(0f, 3, bars), 1e-6f)
        assertEquals(0f, VoiceLevel.barFraction(1f, 0, 0), 1e-6f)
    }
}
