package com.shopmanager.app.data.materials

import com.shopmanager.app.ui.common.arabicSortKey

/**
 * سبب اقتراح مادة في شاشة اختيار المادة (يظهر تحت اسمها). الترتيب هنا هو أولوية العرض.
 */
enum class SuggestionReason(val label: String) {
    WEEKDAY("عادةً تنقص اليوم"),
    DUE("حان وقتها"),
    PARTNER("عادةً مع نواقصك"),
    FREQUENT("تنقص كثيراً"),
    STALE("تأخرت عنك")
}

data class SmartSuggestion(val item: MaterialCatalogItem, val reason: SuggestionReason)

/**
 * يدمج قوائم الأسماء المقترحة (كل قائمة لسبب) في شريط واحد متنوّع: جولة بعد جولة يؤخذ أول اسم
 * لم يُذكر من كل سبب بحسب الأولوية، فلا يطغى سبب واحد على الباقي. تُهمل الأسماء التي ليست
 * في القائمة الثابتة (لا يمكن فتح إدخال كمية لها)، وتُدمج المكررة بأول سبب ظهرت به.
 * Kotlin صرف (قابل للاختبار).
 */
object SmartSuggestions {

    fun build(
        catalog: List<MaterialCatalogItem>,
        byReason: Map<SuggestionReason, List<String>>,
        limit: Int = 10
    ): List<SmartSuggestion> {
        if (limit <= 0 || catalog.isEmpty()) return emptyList()
        val byKey = HashMap<String, MaterialCatalogItem>(catalog.size * 2)
        for (c in catalog) byKey.putIfAbsent(arabicSortKey(c.name), c)

        val queues = SuggestionReason.entries.map { reason -> reason to ArrayDeque(byReason[reason].orEmpty()) }
        val seen = HashSet<String>()
        val out = ArrayList<SmartSuggestion>()
        var progressed = true
        while (out.size < limit && progressed) {
            progressed = false
            for ((reason, queue) in queues) {
                if (out.size >= limit) break
                while (queue.isNotEmpty()) {
                    val key = arabicSortKey(queue.removeFirst())
                    val item = byKey[key] ?: continue
                    if (!seen.add(key)) continue
                    out.add(SmartSuggestion(item, reason))
                    progressed = true
                    break
                }
            }
        }
        return out
    }
}
