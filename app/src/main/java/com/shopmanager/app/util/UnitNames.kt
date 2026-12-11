package com.shopmanager.app.util

/**
 * أسماء وحدات الوزن بين التخزين والعرض (Kotlin صرف بلا أي اعتماد على أندرويد).
 *
 * الاسم الأصلي المنطوق هو «وقية» ("الوقية")؛ أما «لوقية» فنتجت قديماً من لصق "ال" بالكلمة
 * وصارت هي المحفوظة في السحابة. حتى لا تتأثر أي بيانات قديمة أو أجهزة ما زالت على نسخة
 * أقدم، يبقى النص المخزَّن كما هو ([STORED_OKE] ...) ويتغيّر **العرض فقط** عبر [display].
 * [canonical] تقبل أي كتابة (وقية / أوقية / لوقية) وترجعها للنص المخزَّن.
 */
object UnitNames {
    const val STORED_OKE = "لوقية"
    const val STORED_HALF_OKE = "نص لوقية"
    const val STORED_QUARTER_OKE = "ربع لوقية"

    /** الاسم المعروض للوقية. غيّر هذا السطر فقط إن أردت كتابة مختلفة (مثلاً «أوقية»). */
    const val DISPLAY_OKE = "وقية"
    const val DISPLAY_HALF_OKE = "نص $DISPLAY_OKE"
    const val DISPLAY_QUARTER_OKE = "ربع $DISPLAY_OKE"

    private val storedToDisplay: Map<String, String> = mapOf(
        STORED_OKE to DISPLAY_OKE,
        STORED_HALF_OKE to DISPLAY_HALF_OKE,
        STORED_QUARTER_OKE to DISPLAY_QUARTER_OKE
    )

    /** كل الكتابات المقبولة ← النص المخزَّن. */
    private val anyToStored: Map<String, String> = buildMap {
        for (base in listOf("لوقية", "وقية", "أوقية", "اوقية", "لوقيه", "وقيه", "اوقيه")) {
            put(base, STORED_OKE)
            put("نص $base", STORED_HALF_OKE)
            put("نصف $base", STORED_HALF_OKE)
            put("ربع $base", STORED_QUARTER_OKE)
        }
    }

    /** النص المعروض لوحدة مخزَّنة؛ ما ليس وحدة وقية يرجع كما هو. */
    fun display(stored: String): String = storedToDisplay[stored.trim()] ?: stored

    /** النص المخزَّن لأي كتابة معروفة للوقية، أو null إن لم تكن منها. */
    fun canonical(anyForm: String): String? = anyToStored[anyForm.trim()]
}
