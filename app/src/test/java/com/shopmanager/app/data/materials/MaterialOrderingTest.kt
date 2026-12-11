package com.shopmanager.app.data.materials

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialOrderingTest {

    private fun m(id: String, name: String, manual: Long? = null) = Material(id = id, name = name, manualOrder = manual)

    @Test fun defaultOrderIsAlphabetical() {
        val list = listOf(m("c", "ج"), m("a", "أ"), m("b", "ب"))
        assertEquals(listOf("a", "b", "c"), MaterialOrdering.sorted(list).map { it.id })
    }

    @Test fun manualOrderComesFirstThenNewOnesAlphabetically() {
        val list = listOf(m("a", "أ"), m("b", "ب", 0), m("c", "ج"), m("d", "د", 1))
        assertEquals(listOf("b", "d", "a", "c"), MaterialOrdering.sorted(list).map { it.id })
    }

    @Test fun hasManualDetectsAnyArrangedItem() {
        assertFalse(MaterialOrdering.hasManual(listOf(m("a", "أ"))))
        assertTrue(MaterialOrdering.hasManual(listOf(m("a", "أ"), m("b", "ب", 3))))
    }

    @Test fun firstMoveAssignsPositionsToEveryItem() {
        val list = listOf(m("a", "أ"), m("b", "ب"), m("c", "ج"))
        val ranks = MaterialOrdering.ranksAfterMove(list, listOf("c", "a", "b"))
        assertEquals(mapOf("c" to 0L, "a" to 1L, "b" to 2L), ranks)
    }

    @Test fun movingASubsetLeavesTheOthersWhereTheyAre() {
        val list = listOf(m("a", "أ", 0), m("b", "ب", 1), m("c", "ج", 2), m("d", "د", 3))
        // القائمة المعروضة فيها a و c فقط، والمستخدم عكسهما.
        val ranks = MaterialOrdering.ranksAfterMove(list, listOf("c", "a"))
        assertEquals(mapOf("c" to 0L, "a" to 2L), ranks)
        val after = list.map { it.copy(manualOrder = ranks[it.id] ?: it.manualOrder) }
        assertEquals(listOf("c", "b", "a", "d"), MaterialOrdering.sorted(after).map { it.id })
    }

    @Test fun nothingChangedMeansNothingToWrite() {
        val list = listOf(m("a", "أ", 0), m("b", "ب", 1))
        assertEquals(emptyMap<String, Long>(), MaterialOrdering.ranksAfterMove(list, listOf("a", "b")))
    }

    @Test fun tooFewOrUnknownIdsAreIgnored() {
        val list = listOf(m("a", "أ"), m("b", "ب"))
        assertEquals(emptyMap<String, Long>(), MaterialOrdering.ranksAfterMove(list, listOf("a")))
        assertEquals(emptyMap<String, Long>(), MaterialOrdering.ranksAfterMove(list, listOf("a", "zzz")))
    }
}
