package com.shopmanager.app.data.materials

import org.junit.Assert.assertEquals
import org.junit.Test

/** الوقية = 200 غرام (خُمس الكيلو): كيلو بـ 500000 ← وقية 100000. */
class OkePricingTest {
    private val perKg = 500_000.0

    private fun price(unit: String) =
        Material(id = "m", name = "مادة", quantity = 1.0, unit = unit).linePrice(perKg)!!

    @Test fun okeIsFifthOfKilo() {
        assertEquals(100_000.0, price("لوقية"), 0.0)
        assertEquals(50_000.0, price("نص لوقية"), 0.0)
        assertEquals(25_000.0, price("ربع لوقية"), 0.0)
        assertEquals(500_000.0, price("كيلو"), 0.0)
    }
}
