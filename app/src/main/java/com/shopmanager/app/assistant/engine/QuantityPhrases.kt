package com.shopmanager.app.assistant.engine

/**
 * عبارات كميات بلهجات مختلفة تُوحَّد بعد التقطيع مباشرة:
 *  - بعد رقم: "ارباع" -> "ربع" ("ثلاث ارباع كيلو" = 3 × ربع كيلو).
 *  - "تلت ارباع" / "ثلث ارباع" -> "3 ربع". ("تلت" وحدها ليست رقماً: "تلت كيلو" ثلث كيلو.)
 *  - بعد ربع/نص/نصف: حذف "ال" من وحدة الوزن ("ربع الكيلو" -> "ربع كيلو").
 * نقي بلا أندرويد؛ يغيّر النص المطبَّع (norm) فقط ويُبقي النص الأصلي (raw).
 */
internal object QuantityPhrases {
    private const val ARBA = "ارباع"
    private const val RUBU = "ربع"
    private val THIRD = setOf("تلت", "ثلث")

    fun apply(toks: List<Tok>): List<Tok> {
        if (toks.none { it.norm == ARBA || it.norm in Lexicon.FRACTIONS }) return toks
        val out = ArrayList<Tok>(toks.size)
        var i = 0
        while (i < toks.size) {
            val t = toks[i]
            val prev = out.lastOrNull()
            if (t.norm in THIRD && toks.getOrNull(i + 1)?.norm == ARBA) {
                out.add(Tok(t.raw, "3"))
                out.add(Tok(toks[i + 1].raw, RUBU))
                i += 2
                continue
            }
            when {
                t.norm == ARBA && prev != null && isNumber(prev.norm) -> out.add(Tok(t.raw, RUBU))
                prev != null && prev.norm in Lexicon.FRACTIONS && t.norm.startsWith("ال") &&
                    ArabicText.stripAl(t.norm) in Lexicon.UNIT_WORDS -> out.add(Tok(t.raw, ArabicText.stripAl(t.norm)))
                else -> out.add(t)
            }
            i++
        }
        return out
    }

    private fun isNumber(norm: String): Boolean = NumberParser.findNumbers(listOf(norm)).isNotEmpty()
}
