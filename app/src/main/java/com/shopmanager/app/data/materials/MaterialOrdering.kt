package com.shopmanager.app.data.materials

import com.shopmanager.app.ui.common.ArabicNameComparator

/**
 * ترتيب المواد: الافتراضي أبجدي (عربي) كما كان دائماً، وإذا حرّك المستخدم مادة بالسحب
 * يُحفظ موضعها في [Material.manualOrder] وتُعرض بحسبه. Kotlin صرف بلا أندرويد (قابل للاختبار).
 *
 * القاعدة: المواد التي لها [Material.manualOrder] أولاً بحسبه، ثم التي بلا موضع (الجديدة)
 * أبجدياً في الآخر. الأهمية (هامة/هامة جداً) تُطبَّق فوق هذا في الواجهة كما كانت.
 */
object MaterialOrdering {

    private val comparator: Comparator<Material> =
        compareBy<Material> { it.manualOrder ?: Long.MAX_VALUE }
            .thenComparator { a, b -> ArabicNameComparator.compare(a.name, b.name) }

    /** الترتيب الأساسي لكل المواد (قبل فصلها لتبويبات/مجموعات). */
    fun sorted(materials: Collection<Material>): List<Material> = materials.sortedWith(comparator)

    /** هل رتّب المستخدم شيئاً يدوياً؟ (لإظهار زر «إعادة الترتيب الأبجدي»). */
    fun hasManual(materials: Collection<Material>): Boolean = materials.any { it.manualOrder != null }

    /**
     * بعد أن يحرّك المستخدم مادة داخل قائمة معروضة (تبويب أو مجموعة)، يرجع المواضع الجديدة
     * **للمواد التي تغيّر موضعها فقط** (معرّف ← موضع).
     *
     * الفكرة: مواضع عناصر القائمة المعروضة تُجمع وتُرتَّب تصاعدياً ثم تُوزَّع على العناصر
     * بالترتيب الجديد. فلا تتحرك أي مادة خارج تلك القائمة نسبةً لبعضها، وتبقى بقية التبويبات
     * والمجموعات متّسقة مع الترتيب الجديد.
     *
     * @param all كل مواد القسم الحالي.
     * @param newSubsetOrder معرّفات القائمة المعروضة بترتيبها الجديد بعد السحب.
     */
    fun ranksAfterMove(all: Collection<Material>, newSubsetOrder: List<String>): Map<String, Long> {
        val base = sorted(all)
        val byId = base.associateBy { it.id }
        val subset = newSubsetOrder.filter { it in byId }.distinct()
        if (subset.size < 2) return emptyMap()
        val subsetSet = subset.toSet()
        val slots = base.indices.filter { base[it].id in subsetSet }
        val result = base.map { it.id }.toMutableList()
        for (k in slots.indices) result[slots[k]] = subset[k]
        val out = LinkedHashMap<String, Long>()
        result.forEachIndexed { index, id ->
            if (byId.getValue(id).manualOrder != index.toLong()) out[id] = index.toLong()
        }
        return out
    }
}
