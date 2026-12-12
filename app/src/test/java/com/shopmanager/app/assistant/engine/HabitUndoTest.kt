package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitUndoTest {

    private fun add(vararg names: String, unit: String? = "كيلو", qty: Double = 2.0) =
        Command(Intent.ADD_SHORTAGE, 9.0, "", materials = names.map { MaterialRef(it, it, 1.0, MatchLevel.EXACT, qty, unit) })

    private val t0 = 1_700_000_000_000L

    @Test
    fun unrecord_reverses_record() {
        val c = add("سكر", "شاي")
        val b = HabitBook().record(c, t0).unrecord(c, t0)
        assertTrue(b.usage.isEmpty())
        assertTrue(b.units.isEmpty())
        assertTrue(b.qty.isEmpty())
        assertTrue(b.pairs.isEmpty())
        assertTrue(b.shortageLog.isEmpty())
        assertEquals(0, b.hours[Intent.ADD_SHORTAGE.name]!!.sum())
    }

    @Test
    fun unrecord_keeps_other_records() {
        val c = add("سكر")
        val b = HabitBook().record(c, t0).record(c, t0 + 1_000).unrecord(c, t0 + 1_000)
        assertEquals(1, b.usage["سكر"])
        assertEquals(listOf(t0), b.shortageLog["سكر"])
        assertEquals(listOf(2.0), b.qty["سكر"])
    }

    @Test
    fun undo_does_not_leave_usual_unit() {
        val c = add("سكر")
        var b = HabitBook().record(c, t0).record(c, t0 + 1_000)
        assertEquals("كيلو", b.usualUnit("سكر")?.first)
        b = b.unrecord(c, t0 + 1_000)
        assertNull(b.usualUnit("سكر"))
    }

    @Test
    fun forget_choice_resets_alias_learning() {
        var r = HabitBook().recordChoice("سكره", "سكر")
        assertNull(r.alias)
        r = r.book.recordChoice("سكره", "سكر")
        assertEquals("سكر", r.alias?.canonical)
        val reset = r.book.forgetChoice("سكره", "سكر")
        assertNull(reset.recordChoice("سكره", "سكر").alias)
    }

    @Test
    fun usage_is_capped() {
        var b = HabitBook()
        for (i in 0 until 900) b = b.record(add("مادة$i"), t0 + i)
        assertTrue(b.usage.size <= 800)
        assertFalse(b.usage.isEmpty())
    }

    @Test
    fun partners_are_capped_per_key() {
        var b = HabitBook()
        for (i in 0 until 40) b = b.record(add("سكر", "صنف$i"), t0 + i)
        assertTrue((b.pairs["سكر"]?.size ?: 0) <= 12)
    }
}
