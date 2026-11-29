package com.shopmanager.app.assistant.engine

/**
 * عتبة المبلغ الكبير في مكان واحد: للنص عتبات أوسع، وللصوت عتبات أضيق لأن التعرف على الأرقام المنطوقة أقل دقة.
 * المعتاد = متوسط دين الشخص (typicalAmount)، وإن لم يوجد فوسيط دفعاته (بشرط دفعتين على الأقل).
 */
object LargeAmountPolicy {
    const val TEXT_ABSOLUTE_LIMIT = 10_000_000.0
    const val VOICE_ABSOLUTE_LIMIT = 1_000_000.0
    const val TEXT_RELATIVE_FACTOR = 5.0
    const val VOICE_RELATIVE_FACTOR = 3.0

    private val FINANCIAL = setOf(Intent.ADD_DEBT, Intent.PAY_DEBT, Intent.REDUCE_DEBT, Intent.DELETE_DEBT)

    fun isFinancial(intent: Intent): Boolean = intent in FINANCIAL

    fun typicalOf(person: KnownPerson?): Double {
        if (person == null) return 0.0
        if (person.typicalAmount > 0.0) return person.typicalAmount
        val xs = person.debtAmounts.filter { it > 0.0 }.sorted()
        if (xs.size < 2) return 0.0
        val mid = xs.size / 2
        return if (xs.size % 2 == 1) xs[mid] else (xs[mid - 1] + xs[mid]) / 2.0
    }

    /** سبب التأكيد (للبطاقة) أو null إن كان المبلغ عادياً أو الأمر غير مالي. */
    fun reason(intent: Intent, amount: Double, person: KnownPerson?, fromVoice: Boolean, currency: String): String? {
        if (intent !in FINANCIAL) return null
        val factor = if (fromVoice) VOICE_RELATIVE_FACTOR else TEXT_RELATIVE_FACTOR
        val limit = if (fromVoice) VOICE_ABSOLUTE_LIMIT else TEXT_ABSOLUTE_LIMIT
        val typical = typicalOf(person)
        if (typical > 0.0 && amount > typical * factor) {
            return "المبلغ أكبر بكثير من المعتاد لهذا الشخص (المعتاد ≈ ${Calculator.format(typical)} $currency)"
        }
        if (amount >= limit) return "مبلغ كبير جداً"
        return null
    }
}
