package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionAndCacheTest {

    private val snap = EngineSnapshot(
        persons = listOf(KnownPerson("p1", "سامر", 50_000.0)),
        materials = listOf(KnownMaterial("سكر", 18_500.0)),
        nowMillis = 1_794_391_200_000L,
        timeZoneId = "UTC",
        version = 1L
    )
    private val fallback = SuggestionFallback()

    @Test fun suggests_at_most_three_close_commands() {
        val out = fallback.interpret("سجلل سامر", snap, ConversationContext())
        assertNotNull(out)
        val amb = out!!.commands.single().ambiguity!!
        assertEquals(AmbiguityKind.SUGGESTION, amb.kind)
        assertTrue(amb.options.size in 1..3)
        assertEquals("سجل على سامر", amb.options.first().value)
        assertEquals(out.commands.single(), out.context.pending)
    }

    @Test fun unrelated_sentence_gets_no_suggestion() {
        assertNull(fallback.interpret("الجو حلو", snap, ConversationContext()))
    }

    @Test fun chosen_suggestion_is_parsed_and_needs_confirmation() {
        val engine = AssistantEngine(fallback)
        val command = Command(
            Intent.UNKNOWN, rawText = "x",
            ambiguity = Ambiguity(AmbiguityKind.SUGGESTION, "?", listOf(AmbiguityOption("a", "سجل على سامر 5000")))
        )
        val picked = engine.resolveChoice(command, command.ambiguity!!.options.first(), snap)
        assertEquals(Intent.ADD_DEBT, picked.intent)
        assertEquals(5_000.0, picked.amount!!, 0.001)
        assertTrue(picked.risky)
    }

    @Test fun indexes_are_rebuilt_only_when_version_changes() {
        val engine = AssistantEngine()
        engine.prewarm(snap)
        engine.prewarm(snap.copy(persons = snap.persons.toList()))
        assertEquals(1, engine.indexBuilds)
        engine.prewarm(snap.copy(version = 2L))
        assertEquals(2, engine.indexBuilds)
    }

    @Test fun unversioned_snapshots_are_compared_by_identity() {
        val engine = AssistantEngine()
        val first = snap.copy(version = 0L)
        engine.prewarm(first)
        engine.prewarm(first)
        assertEquals(1, engine.indexBuilds)
        engine.prewarm(first.copy(persons = listOf(KnownPerson("p2", "خالد", 0.0))))
        assertEquals(2, engine.indexBuilds)
    }

    @Test fun snapshot_version_increases_only_on_change() {
        val version = SnapshotVersion()
        val a = version.update(listOf("a"))
        assertEquals(a, version.update(listOf("a")))
        assertEquals(a + 1, version.update(listOf("b")))
    }
}
