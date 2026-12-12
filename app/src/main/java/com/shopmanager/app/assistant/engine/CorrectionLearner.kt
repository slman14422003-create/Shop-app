package com.shopmanager.app.assistant.engine

/**
 * يتعلّم اسماً بديلاً من تصحيح المستخدم: فهم المحرك اسماً بثقة غير تامة، ثم عدّل المستخدم الجملة
 * (زر "تعديل") فصار الاسم مطابقاً تماماً. العبارة الأصلية تصير اسماً بديلاً للاسم الصحيح.
 * Kotlin نقي بلا أندرويد.
 */
object CorrectionLearner {

    private const val MIN_LENGTH = 2
    private const val MAX_WORDS = 3
    private val WS = Regex("\\s+")
    private val NON_WORD = Regex("[^\\p{L}\\p{N} ]")

    fun learn(original: Command, corrected: Command, snapshot: EngineSnapshot): List<AliasLearn> {
        if (original.intent != corrected.intent) return emptyList()
        val out = ArrayList<AliasLearn>()

        val op = original.person
        val cp = corrected.person
        if (op != null && cp != null && op.level != MatchLevel.EXACT && cp.level == MatchLevel.EXACT &&
            cp.id != null && !cp.viaAlias
        ) {
            accept(op.rawSpan, cp.name, corrected, snapshot)?.let { out.add(it) }
        }

        if (original.materials.size == corrected.materials.size) {
            for (i in original.materials.indices) {
                val o = original.materials[i]
                val c = corrected.materials[i]
                if (o.level != MatchLevel.EXACT && c.level == MatchLevel.EXACT && !c.viaAlias) {
                    accept(o.rawSpan, c.name, corrected, snapshot)?.let { out.add(it) }
                }
            }
        }
        return out.distinctBy { key(it.alias) }
    }

    private fun accept(aliasRaw: String, canonical: String, corrected: Command, snapshot: EngineSnapshot): AliasLearn? {
        val alias = aliasRaw.trim()
        if (canonical.isBlank()) return null
        val k = key(alias)
        if (k.length < MIN_LENGTH) return null
        if (k.any { it.isDigit() }) return null
        val words = k.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty() || words.size > MAX_WORDS) return null
        if (words.all { Lexicon.isStop(it) }) return null
        if (snapshot.aliases.keys.any { key(it) == k }) return null
        if (snapshot.persons.any { key(it.name) == k } || snapshot.materials.any { key(it.name) == k }) return null
        if (" ${key(corrected.rawText)} ".contains(" $k ")) return null
        return AliasLearn(alias, canonical)
    }

    /** النص مطبَّعاً بلا علامات ترقيم وبمسافة واحدة بين الكلمات (للمقارنة فقط). */
    private fun key(s: String): String =
        ArabicText.normalize(s).replace(NON_WORD, " ").trim().split(WS).filter { it.isNotEmpty() }.joinToString(" ")
}
