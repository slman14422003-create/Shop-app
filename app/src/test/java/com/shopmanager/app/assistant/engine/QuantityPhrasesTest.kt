package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class QuantityPhrasesTest {

    private val now = ZonedDateTime.of(2026, 11, 11, 10, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
    private val snap = EngineSnapshot(
        listOf(KnownPerson("p1", "سامر", 50_000.0, typicalAmount = 20_000.0)),
        listOf(KnownMaterial("سكر", 18_500.0), KnownMaterial("هيل", 90_000.0), KnownMaterial("ملح", 3_000.0)),
        emptyMap(), "ل.س", now, "UTC"
    )
    private val engine = AssistantEngine()

    private fun cmd(text: String) = engine.understand(text, snap, ConversationContext()).commands.first()

    private fun norms(text: String) = engine.tokenize(text).map { it.norm }

    private fun assertThreeQuarters(text: String) {
        val x = cmd(text)
        assertEquals(text, "ربع كيلو", x.materials[0].unit)
        assertEquals(text, 3.0, x.materials[0].quantity ?: -1.0, 0.001)
        assertEquals(text, "هيل", x.materials[0].name)
    }

    @Test fun msa_three_quarters() = assertThreeQuarters("ضيف ثلاث ارباع كيلو هيل للنواقص")
    @Test fun egyptian_three_quarters() = assertThreeQuarters("ضيف تلات ارباع كيلو هيل للنواقص")
    @Test fun gulf_three_quarters_with_al() = assertThreeQuarters("ضيف ثلاثة أرباع الكيلو هيل للنواقص")
    @Test fun levantine_three_quarters() = assertThreeQuarters("ضيف تلت ارباع كيلو هيل للنواقص")
    @Test fun parseQty_keeps_number_before_fraction() = assertThreeQuarters("ضيف ثلاث ربع كيلو هيل للنواقص")

    @Test fun half_kilo_regression() {
        assertEquals("نص كيلو", cmd("ضيف نص كيلو هيل للنواقص").materials[0].unit)
    }

    @Test fun tokenize_norms() {
        assertEquals(listOf("ثلاث", "ربع", "كيلو"), norms("ثلاث ارباع كيلو"))
        assertEquals(listOf("3", "ربع", "كيلو"), norms("تلت ارباع كيلو"))
        assertEquals(listOf("ربع", "كيلو"), norms("ربع الكيلو"))
    }

    @Test fun third_alone_is_untouched() {
        assertEquals(listOf("تلت", "كيلو"), norms("تلت كيلو"))
    }

    @Test fun large_written_number() {
        val toks = listOf("ثلاثة", "ملايين", "وخمسمية", "وخمسين", "ألف").map { ArabicText.canonicalToken(it) }
        val found = NumberParser.findNumbers(toks)
        assertEquals(1, found.size)
        assertEquals(3_550_000.0, found[0].value, 0.001)
    }
}
