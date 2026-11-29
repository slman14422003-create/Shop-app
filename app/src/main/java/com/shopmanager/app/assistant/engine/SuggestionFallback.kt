package com.shopmanager.app.assistant.engine

/**
 * "هل تقصد…؟": عند فشل الفهم الكامل يقترح أقرب 3 أوامر (بلا نموذج ولا أي ملف إضافي).
 * يرجع null إذا لم يكن في الجملة ما يشبه أي أمر، فيبقى رد "ما فهمت" المعتاد.
 */
class SuggestionFallback : NluFallback {

    private class Template(val keywords: List<String>, val phrase: (person: String?, material: String?, amount: String?) -> String?)

    private fun canon(words: String) = words.split(' ').map { ArabicText.canonicalToken(it) }

    private val templates = listOf(
        Template(canon("سجل قيد دون دين استلف")) { p, _, n ->
            if (p == null) "سجل دين" else listOfNotNull("سجل على", p, n).joinToString(" ")
        },
        Template(canon("سدد دفع قبضت وفى تسديد")) { p, _, n -> p?.let { listOfNotNull("سدد", it, n).joinToString(" ") } },
        Template(canon("كم حساب رصيد قديش")) { p, _, _ -> p?.let { "كم على $it" } },
        Template(canon("مجموع اجمالي ديون الديون")) { _, _, _ -> "مجموع الديون" },
        Template(canon("ضيف خلص ناقص نواقص")) { _, m, _ -> m?.let { "ضيف $it للنواقص" } },
        Template(canon("شو نواقص النواقص قائمة")) { _, _, _ -> "شو النواقص" },
        Template(canon("سعر بكم حق")) { _, m, _ -> m?.let { "سعر $it" } },
        Template(canon("ملخص تقرير خلاصة")) { _, _, _ -> "ملخص اليوم" },
        Template(canon("مساعدة ساعدني")) { _, _, _ -> "مساعدة" }
    )

    override fun interpret(text: String, snapshot: EngineSnapshot, context: ConversationContext): EngineOutput? {
        val tokens = text.split(' ', '\n', '،', ',', '؟', '?').filter { it.isNotBlank() }.map { ArabicText.canonicalToken(it) }
        if (tokens.isEmpty() || tokens.size > 12) return null

        val person = findName(tokens, snapshot.persons.map { it.name })
        val material = findName(tokens, snapshot.materials.map { it.name })
        val amount = NumberParser.findNumbers(tokens).firstOrNull()?.value?.let {
            if (it == Math.floor(it)) it.toLong().toString() else it.toString()
        }

        val options = templates.mapNotNull { t ->
            val keyword = tokens.maxOf { token -> t.keywords.maxOf { similarity(token, it) } }
            if (keyword < MIN_SIMILARITY) return@mapNotNull null
            val phrase = t.phrase(person, material, amount) ?: return@mapNotNull null
            val usesEntity = (person != null && phrase.contains(person)) || (material != null && phrase.contains(material))
            phrase to keyword + if (usesEntity) ENTITY_BONUS else 0.0
        }.sortedByDescending { it.second }
            .take(MAX_OPTIONS)
            .map { AmbiguityOption(it.first, it.first) }
        if (options.isEmpty()) return null

        val question = "هل تقصد…؟"
        val command = Command(
            Intent.UNKNOWN, rawText = text, prompt = question,
            ambiguity = Ambiguity(AmbiguityKind.SUGGESTION, question, options)
        )
        return EngineOutput(listOf(command), context.copy(pending = command), "", text)
    }

    private fun findName(tokens: List<String>, names: List<String>): String? =
        names.filter { name ->
            val parts = name.split(' ').filter { it.isNotBlank() }.map { ArabicText.stripAl(ArabicText.canonicalToken(it)) }
            parts.isNotEmpty() && parts.all { part -> tokens.any { ArabicText.stripAl(it) == part } }
        }.maxByOrNull { it.length }

    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.length < 3 || b.length < 3) return 0.0
        return 1.0 - ArabicText.levenshtein(a, b).toDouble() / maxOf(a.length, b.length)
    }

    private companion object {
        const val MIN_SIMILARITY = 0.66
        const val ENTITY_BONUS = 0.25
        const val MAX_OPTIONS = 3
    }
}
