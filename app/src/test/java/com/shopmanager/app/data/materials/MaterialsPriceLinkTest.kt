package com.shopmanager.app.data.materials

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialsPriceLinkTest {

    private val catalog = listOf(MaterialCatalogItem("c1", "فلفل اسود"), MaterialCatalogItem("c2", "كمون"))

    @Test fun itemIdComesFromCatalogThenRecord() {
        assertEquals("c1", stableItemIdFor("فلفل اسود", catalog, emptyList(), emptyList()))
        val records = listOf(PriceRecord("بيض", 2.5, "m9"))
        assertEquals("m9", stableItemIdFor("بيض", catalog, emptyList(), records))
        assertEquals("", stableItemIdFor("غير موجود", catalog, emptyList(), records))
    }

    @Test fun deletingShortageKeepsPriceAndReAddRestoresIt() {
        val records = listOf(PriceRecord("فلفل اسود", 40.0, "c1"))
        assertEquals(40.0, resolvePrices(records, catalog, emptyList())["فلفل اسود"]!!, 0.0)
        val back = listOf(Material(id = "m2", name = "فلفل اسود", itemId = "c1"))
        assertEquals(40.0, resolvePrices(records, catalog, back)["فلفل اسود"]!!, 0.0)
        assertEquals(1, records.size)
    }

    @Test fun priceFollowsRenameByIdForCatalogAndShortageRows() {
        val records = listOf(PriceRecord("فلفل اسود", 40.0, "c1"))
        val renamedCatalog = listOf(MaterialCatalogItem("c1", "فلفل أسود ناعم"))
        val rows = listOf(Material(id = "m1", name = "فلفل أسود ناعم", itemId = "c1"))
        val map = resolvePrices(records, renamedCatalog, rows)
        assertEquals(40.0, map["فلفل أسود ناعم"]!!, 0.0)
    }

    @Test fun legacyNameOnlyPricesStillWork() {
        val map = resolvePrices(listOf(PriceRecord("كمون", 10.0, "")), catalog, emptyList())
        assertEquals(10.0, map["كمون"]!!, 0.0)
        assertTrue(map.containsKey("كمون"))
    }

    @Test fun nonCatalogRenameKeepsPriceById() {
        val records = listOf(PriceRecord("بيض", 2.5, "m9"))
        val rows = listOf(Material(id = "m9", name = "بيض بلدي", itemId = "m9"))
        assertEquals(2.5, resolvePrices(records, catalog, rows)["بيض بلدي"]!!, 0.0)
    }
}
