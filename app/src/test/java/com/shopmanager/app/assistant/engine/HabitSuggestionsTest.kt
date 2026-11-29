package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HabitSuggestionsTest {

    private fun alert(n: String) = RecurringAlert(n, 12, 11)

    @Test fun days_text() {
        assertEquals("يوم", HabitSuggestions.daysText(1))
        assertEquals("يومين", HabitSuggestions.daysText(2))
        assertEquals("3 أيام", HabitSuggestions.daysText(3))
        assertEquals("10 أيام", HabitSuggestions.daysText(10))
        assertEquals("11 يوم", HabitSuggestions.daysText(11))
    }

    @Test fun recurring_text() {
        assertEquals("بتجيب سكر كل 12 يوم، آخر مرة قبل 11 يوم", HabitSuggestions.recurringText(RecurringAlert("سكر", 12, 11)))
        assertEquals("بتجيب سكر كل 12 يوم، آخر مرة اليوم", HabitSuggestions.recurringText(RecurringAlert("سكر", 12, 0)))
    }

    @Test fun candidate_empty_is_null() {
        assertNull(HabitSuggestions.candidate(emptyList()))
    }

    @Test fun priority_and_cap() {
        assertEquals(3.1, HabitSuggestions.candidate(listOf(alert("سكر")))!!.priority, 1e-9)
        val three = HabitSuggestions.candidate(listOf(alert("سكر"), alert("ملح"), alert("هيل")))!!
        assertEquals(3.5, three.priority, 1e-9)
        val five = HabitSuggestions.candidate((1..5).map { alert("مادة$it") })!!
        assertEquals(3, five.names.size)
        assertEquals(3.5, five.priority, 1e-9)
        assertEquals(2, HabitSuggestions.candidate((1..5).map { alert("مادة$it") }, max = 2)!!.names.size)
    }

    @Test fun add_to_shortages_command() {
        assertEquals("ضيف سكر للنواقص", HabitSuggestions.addToShortagesCommand(listOf("سكر")))
        assertEquals("ضيف سكر وملح للنواقص", HabitSuggestions.addToShortagesCommand(listOf("سكر", "ملح")))
    }
}
