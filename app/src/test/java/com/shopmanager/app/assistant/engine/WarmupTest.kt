package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WarmupTest {

    private val snap = EngineSnapshot(
        persons = listOf(KnownPerson("p1", "سامر", 0.0)),
        materials = listOf(KnownMaterial("سكر", 18_500.0)),
        version = 1L
    )

    @Test fun warmUp_does_not_touch_cache_or_builds() {
        val e = AssistantEngine()
        e.prewarm(snap)
        e.warmUp()
        e.prewarm(snap)
        assertEquals(1, e.indexBuilds)
    }

    @Test fun warmUp_without_prewarm_builds_nothing() {
        val e = AssistantEngine()
        e.warmUp()
        assertEquals(0, e.indexBuilds)
    }

    @Test fun prewarmSafely_empty_and_null_build_nothing() {
        val e = AssistantEngine()
        e.prewarmSafely(null)
        e.prewarmSafely(EngineSnapshot())
        assertEquals(0, e.indexBuilds)
    }

    @Test fun real_prewarm_after_warmUp_builds_once() {
        val e = AssistantEngine()
        e.warmUp()
        e.prewarm(snap)
        assertEquals(1, e.indexBuilds)
    }

    @Test fun prewarmSafely_non_empty_builds_once() {
        val e = AssistantEngine()
        e.prewarmSafely(snap)
        e.prewarmSafely(snap)
        assertEquals(1, e.indexBuilds)
    }

    @Test fun understand_still_works_after_warmUp() {
        val e = AssistantEngine()
        e.warmUp()
        val out = e.understand("ضيف سكر للنواقص", snap, ConversationContext())
        assertTrue(out.commands.isNotEmpty())
        assertEquals(Intent.ADD_SHORTAGE, out.commands.first().intent)
    }
}
