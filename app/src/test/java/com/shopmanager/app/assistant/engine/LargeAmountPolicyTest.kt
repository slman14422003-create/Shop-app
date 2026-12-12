package com.shopmanager.app.assistant.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LargeAmountPolicyTest {

    private val cur = "ل.س"
    private val typical20k = KnownPerson("p1", "سامر", 50_000.0, typicalAmount = 20_000.0)

    private fun r(amount: Double, p: KnownPerson?, voice: Boolean, intent: Intent = Intent.ADD_DEBT) =
        LargeAmountPolicy.reason(intent, amount, p, voice, cur)

    @Test fun relative_factor_text_5x_voice_3x() {
        assertNull("text 70k", r(70_000.0, typical20k, false))
        assertNotNull("voice 70k", r(70_000.0, typical20k, true))
        assertNotNull("text 120k", r(120_000.0, typical20k, false))
        assertNull("voice 60k exactly 3x", r(60_000.0, typical20k, true))
        assertNull("voice 50k", r(50_000.0, typical20k, true))
    }

    @Test fun relative_message_text() {
        assertEquals(
            "المبلغ أكبر بكثير من المعتاد لهذا الشخص (المعتاد ≈ ${Calculator.format(20_000.0)} $cur)",
            r(120_000.0, typical20k, false)
        )
    }

    @Test fun absolute_limits() {
        assertEquals("مبلغ كبير جداً", r(10_000_000.0, null, false))
        assertNull(r(9_999_999.0, null, false))
        assertEquals("مبلغ كبير جداً", r(1_000_000.0, null, true))
        assertNull(r(999_999.0, null, true))
        assertNull("text below its own limit", r(1_000_000.0, null, false))
    }

    @Test fun person_null_has_no_relative_check() {
        assertNull(r(500_000.0, null, true))
    }

    @Test fun median_fallback_needs_two_amounts() {
        val two = KnownPerson("p2", "خالد", 0.0, debtAmounts = listOf(10_000.0, 30_000.0))
        assertEquals(20_000.0, LargeAmountPolicy.typicalOf(two), 1e-6)
        assertNotNull(r(70_000.0, two, true))
        val one = KnownPerson("p3", "علي", 0.0, debtAmounts = listOf(10_000.0))
        assertEquals(0.0, LargeAmountPolicy.typicalOf(one), 1e-6)
        assertNull(r(70_000.0, one, true))
    }

    @Test fun typicalAmount_has_priority_over_median() {
        val p = KnownPerson("p4", "أحمد", 0.0, typicalAmount = 5_000.0, debtAmounts = listOf(100_000.0, 200_000.0))
        assertEquals(5_000.0, LargeAmountPolicy.typicalOf(p), 1e-6)
    }

    @Test fun non_financial_intent_is_null() {
        assertNull(r(50_000_000.0, typical20k, true, Intent.QUERY_BALANCE))
        assertNull(r(50_000_000.0, typical20k, false, Intent.ADD_SHORTAGE))
        assertEquals(false, LargeAmountPolicy.isFinancial(Intent.SET_PRICE))
        assertEquals(true, LargeAmountPolicy.isFinancial(Intent.PAY_DEBT))
    }
}
