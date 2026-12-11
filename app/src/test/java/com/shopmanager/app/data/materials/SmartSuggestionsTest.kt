package com.shopmanager.app.data.materials

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartSuggestionsTest {

    private val catalog = listOf(
        MaterialCatalogItem("c1", "أ"),
        MaterialCatalogItem("c2", "ب"),
        MaterialCatalogItem("c3", "ج")
    )

    private fun pairs(list: List<SmartSuggestion>) = list.map { it.item.id to it.reason }

    @Test fun roundRobinKeepsReasonsDiverseAndDropsDuplicatesAndUnknownNames() {
        val out = SmartSuggestions.build(
            catalog,
            mapOf(
                SuggestionReason.WEEKDAY to listOf("أ", "ب"),
                SuggestionReason.DUE to listOf("أ", "ج"),
                SuggestionReason.PARTNER to listOf("غير موجودة")
            )
        )
        assertEquals(
            listOf("c1" to SuggestionReason.WEEKDAY, "c3" to SuggestionReason.DUE, "c2" to SuggestionReason.WEEKDAY),
            pairs(out)
        )
    }

    @Test fun limitIsRespected() {
        val out = SmartSuggestions.build(
            catalog,
            mapOf(SuggestionReason.WEEKDAY to listOf("أ", "ب"), SuggestionReason.DUE to listOf("ج")),
            limit = 2
        )
        assertEquals(listOf("c1" to SuggestionReason.WEEKDAY, "c3" to SuggestionReason.DUE), pairs(out))
    }

    @Test fun emptyInputsGiveEmptyResult() {
        assertEquals(emptyList<SmartSuggestion>(), SmartSuggestions.build(emptyList(), mapOf(SuggestionReason.DUE to listOf("أ"))))
        assertEquals(emptyList<SmartSuggestion>(), SmartSuggestions.build(catalog, emptyMap()))
    }
}
