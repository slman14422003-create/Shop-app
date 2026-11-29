package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** CorrectionLearner على أوامر مبنية يدوياً (بلا المحرك). */
class CorrectionLearnerTest {

    private val snap = EngineSnapshot(
        persons = listOf(KnownPerson("p1", "سامر", 0.0), KnownPerson("p2", "خالد", 0.0), KnownPerson("p3", "أم خالد", 0.0)),
        materials = listOf(KnownMaterial("هيل"), KnownMaterial("سكر")),
        aliases = emptyMap()
    )

    private fun person(raw: String, name: String, id: String, level: MatchLevel, viaAlias: Boolean = false) =
        PersonRef(raw, id, name, if (level == MatchLevel.EXACT) 1.0 else 0.8, level, viaAlias = viaAlias)

    private fun mat(raw: String, name: String, level: MatchLevel) =
        MaterialRef(raw, name, if (level == MatchLevel.EXACT) 1.0 else 0.8, level)

    private fun debt(p: PersonRef, rawText: String, intent: Intent = Intent.ADD_DEBT) =
        Command(intent, rawText = rawText, person = p, amount = 1000.0)

    private fun shortage(ms: List<MaterialRef>, rawText: String) =
        Command(Intent.ADD_SHORTAGE, rawText = rawText, materials = ms)

    @Test fun misunderstood_name_is_corrected() {
        val o = debt(person("سمر", "سامر", "p1", MatchLevel.HIGH), "سجل على سمر 1000")
        val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سامر 1000")
        assertEquals(listOf(AliasLearn("سمر", "سامر")), CorrectionLearner.learn(o, c, snap))
    }

    @Test fun exact_original_learns_nothing() {
        val o = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سامر 1000")
        val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سامر 1000")
        assertTrue(CorrectionLearner.learn(o, c, snap).isEmpty())
    }

    @Test fun phrase_still_in_corrected_text_is_not_learned() {
        val o = debt(person("سمر", "سامر", "p1", MatchLevel.HIGH), "سجل على سمر 1000")
        val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سمر وسامر 1000")
        assertTrue(CorrectionLearner.learn(o, c, snap).isEmpty())
    }

    @Test fun different_intent_learns_nothing() {
        val o = debt(person("سمر", "سامر", "p1", MatchLevel.HIGH), "سجل على سمر 1000")
        val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سدد سامر 1000", Intent.PAY_DEBT)
        assertTrue(CorrectionLearner.learn(o, c, snap).isEmpty())
    }

    @Test fun existing_alias_is_not_relearned() {
        val s = snap.copy(aliases = mapOf("سمر" to "سامر"))
        val o = debt(person("سمر", "سامر", "p1", MatchLevel.HIGH), "سجل على سمر 1000")
        val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سامر 1000")
        assertTrue(CorrectionLearner.learn(o, c, s).isEmpty())
    }

    @Test fun phrase_equal_to_existing_name_is_not_learned() {
        val o = debt(person("خالد", "أم خالد", "p3", MatchLevel.HIGH), "سجل على خالد 1000")
        val c = debt(person("أم خالد", "أم خالد", "p3", MatchLevel.EXACT), "سجل على أم خالد 1000")
        assertTrue(CorrectionLearner.learn(o, c, snap).isEmpty())
    }

    @Test fun materials_are_paired_by_position() {
        val o = shortage(listOf(mat("هبل", "هيل", MatchLevel.MEDIUM), mat("سكار", "سكر", MatchLevel.MEDIUM)), "ضيف هبل وسكار")
        val c = shortage(listOf(mat("هيل", "هيل", MatchLevel.EXACT), mat("سكر", "سكر", MatchLevel.EXACT)), "ضيف هيل وسكر")
        assertEquals(
            listOf(AliasLearn("هبل", "هيل"), AliasLearn("سكار", "سكر")),
            CorrectionLearner.learn(o, c, snap)
        )
    }

    @Test fun unequal_material_counts_learn_nothing() {
        val o = shortage(listOf(mat("هبل", "هيل", MatchLevel.MEDIUM), mat("سكار", "سكر", MatchLevel.MEDIUM)), "ضيف هبل وسكار")
        val c = shortage(listOf(mat("هيل", "هيل", MatchLevel.EXACT)), "ضيف هيل")
        assertTrue(CorrectionLearner.learn(o, c, snap).isEmpty())
    }

    @Test fun stop_word_too_long_digits_and_short_are_rejected() {
        fun learned(raw: String): List<AliasLearn> {
            val o = debt(person(raw, "سامر", "p1", MatchLevel.HIGH), "سجل على $raw 1000")
            val c = debt(person("سامر", "سامر", "p1", MatchLevel.EXACT), "سجل على سامر 1000")
            return CorrectionLearner.learn(o, c, snap)
        }
        assertTrue("stop word", learned("بس").isEmpty())
        assertTrue("4 words", learned("سمر الحمصي كثير جدا").isEmpty())
        assertTrue("digits", learned("سمر2").isEmpty())
        assertTrue("length 1", learned("س").isEmpty())
        assertEquals("3 words ok", 1, learned("سمر الحمصي كثير").size)
    }

    @Test fun duplicates_are_removed() {
        val o = Command(
            Intent.ADD_SHORTAGE, rawText = "x", person = person("سمر", "سامر", "p1", MatchLevel.HIGH),
            materials = listOf(mat("سمر", "سكر", MatchLevel.MEDIUM))
        )
        val c = Command(
            Intent.ADD_SHORTAGE, rawText = "y", person = person("سامر", "سامر", "p1", MatchLevel.EXACT),
            materials = listOf(mat("سكر", "سكر", MatchLevel.EXACT))
        )
        assertEquals(1, CorrectionLearner.learn(o, c, snap).size)
    }
}
