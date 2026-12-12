package com.shopmanager.app.data.materials

import com.shopmanager.app.util.UnitNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnitNamesTest {

    @Test fun storedLegacyNamesAreShownWithTheOriginalName() {
        assertEquals("وقية", UnitNames.display("لوقية"))
        assertEquals("نص وقية", UnitNames.display("نص لوقية"))
        assertEquals("ربع وقية", UnitNames.display("ربع لوقية"))
        assertEquals("كيلو", UnitNames.display("كيلو"))
        assertEquals("", UnitNames.display(""))
    }

    @Test fun anyWritingMapsBackToTheStoredName() {
        assertEquals("لوقية", UnitNames.canonical("أوقية"))
        assertEquals("لوقية", UnitNames.canonical("وقية"))
        assertEquals("نص لوقية", UnitNames.canonical("نص وقية"))
        assertEquals("نص لوقية", UnitNames.canonical("نصف أوقية"))
        assertEquals("ربع لوقية", UnitNames.canonical("ربع وقية"))
        assertNull(UnitNames.canonical("كيلو"))
    }

    @Test fun unitEnumReadsBothOldAndNewNamesButStoresTheOldOne() {
        assertEquals(MaterialUnit.OKE, MaterialUnit.fromLabel("لوقية"))
        assertEquals(MaterialUnit.OKE, MaterialUnit.fromLabel("وقية"))
        assertEquals(MaterialUnit.HALF_OKE, MaterialUnit.fromLabel("نص وقية"))
        assertEquals(MaterialUnit.QUARTER_OKE, MaterialUnit.fromLabel("ربع لوقية"))
        assertEquals("لوقية", MaterialUnit.OKE.label)
        assertEquals("وقية", MaterialUnit.OKE.display)
        assertEquals("نص وقية", MaterialUnit.HALF_OKE.display)
        assertEquals("كيلو", MaterialUnit.KG.display)
    }

    @Test fun quantityLabelShowsTheNewName() {
        assertEquals("2 نص وقية", Material(quantity = 2.0, unit = "نص لوقية").quantityLabel())
        assertEquals("نص وقية", Material(quantity = 1.0, unit = "نص لوقية").quantityLabel())
        assertEquals("3 كيلو", Material(quantity = 3.0, unit = "كيلو").quantityLabel())
        assertEquals("6", Material(quantity = 6.0, unit = "").quantityLabel())
    }

    @Test fun weightMathStillWorksOnStoredNames() {
        assertEquals(0.1, Material(quantity = 2.0, unit = "لوقية").weightInKg(), 1e-9)
        assertEquals(0.025, Material(quantity = 1.0, unit = "نص لوقية").weightInKg(), 1e-9)
    }
}
