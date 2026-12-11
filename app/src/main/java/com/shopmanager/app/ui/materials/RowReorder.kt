package com.shopmanager.app.ui.materials

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shopmanager.app.data.materials.Material

/**
 * حالة سحب وإفلات الصفوف داخل LazyColumn (ترتيب المواد كما يريد المستخدم).
 *
 *  - [start] عند انتهاء الضغط المطول، [dragBy] مع كل حركة، [end] عند رفع الإصبع.
 *  - أثناء السحب يُحسب ترتيب مؤقت ([overrideOrder]) لقائمة واحدة ([overrideSection]) وتعرضه
 *    الواجهة فوراً؛ عند الإفلات يُسلَّم للحفظ عبر [onCommit] ويبقى معروضاً حتى تصل البيانات
 *    المحفوظة ([clearOverride]) فلا يرتد الصف لمكانه القديم للحظة.
 *  - لا يُسمح بالتبديل إلا مع صف من نفس مستوى الأهمية ([levelOf])، لأن الهامة تبقى فوق العادية.
 */
@Stable
internal class RowReorderState(private val listState: LazyListState) {
    var draggedKey: String? by mutableStateOf(null)
        private set
    var dragOffset: Float by mutableFloatStateOf(0f)
        private set
    var overrideSection: String? by mutableStateOf(null)
        private set
    var overrideOrder: List<String> by mutableStateOf(emptyList())
        private set

    /** تُحدَّث من الواجهة عند كل تركيب. */
    var levelOf: (String) -> Int = { 0 }
    var onCommit: (List<String>) -> Unit = {}

    private var startOrder: List<String> = emptyList()
    private var awaitingLayoutFrom: Int? = null

    fun start(key: String, section: String, ids: List<String>) {
        if (draggedKey != null) return
        draggedKey = key
        dragOffset = 0f
        overrideSection = section
        overrideOrder = ids
        startOrder = ids
        awaitingLayoutFrom = null
    }

    fun dragBy(dy: Float) {
        if (draggedKey == null) return
        dragOffset += dy
        maybeSwap()
    }

    /** رفع الإصبع: إن تغيّر الترتيب يُحفظ، وإلا يُلغى الترتيب المؤقت. */
    fun end() {
        if (draggedKey == null) return
        val changed = overrideOrder != startOrder
        draggedKey = null
        dragOffset = 0f
        awaitingLayoutFrom = null
        if (changed) onCommit(overrideOrder) else clearOverride()
    }

    /** إلغاء السحب (قاطعه النظام): يرجع كل شيء كما كان بلا حفظ. */
    fun cancel() {
        if (draggedKey == null) return
        draggedKey = null
        dragOffset = 0f
        awaitingLayoutFrom = null
        clearOverride()
    }

    /** يُستدعى عند وصول بيانات جديدة؛ لا أثر له أثناء السحب. */
    fun clearOverride() {
        if (draggedKey != null) return
        overrideSection = null
        overrideOrder = emptyList()
    }

    /** سرعة التمرير التلقائي (بكسل/إطار) عندما يقترب الصف المسحوب من حافة القائمة، وإلا 0. */
    fun autoScrollDelta(edgePx: Float, maxStepPx: Float): Float {
        val key = draggedKey ?: return 0f
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        val center = item.offset + item.size / 2f + dragOffset
        val top = (info.viewportStartOffset + info.beforeContentPadding).toFloat()
        val bottom = (info.viewportEndOffset - info.afterContentPadding).toFloat()
        return when {
            center < top + edgePx -> -maxStepPx * ((top + edgePx - center) / edgePx).coerceIn(0f, 1f)
            center > bottom - edgePx -> maxStepPx * ((center - (bottom - edgePx)) / edgePx).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    /** بعد تمرير القائمة بمقدار [consumed]: الصف يبقى تحت الإصبع ثم يُفحص التبديل. */
    fun onScrolled(consumed: Float) {
        if (draggedKey == null || consumed == 0f) return
        dragOffset += consumed
        maybeSwap()
    }

    suspend fun scrollList(delta: Float): Float = listState.scrollBy(delta)

    private fun maybeSwap() {
        val key = draggedKey ?: return
        val order = overrideOrder
        val items = listState.layoutInfo.visibleItemsInfo
        val cur = items.firstOrNull { it.key == key } ?: return
        // بعد تبديل، معلومات التخطيط قديمة حتى الإطار التالي: لا نبدّل مرة ثانية قبل أن تتحدث.
        val waiting = awaitingLayoutFrom
        if (waiting != null) {
            if (cur.offset == waiting) return
            awaitingLayoutFrom = null
        }
        val center = cur.offset + cur.size / 2f + dragOffset
        val level = levelOf(key)
        val target = items.firstOrNull { other ->
            val k = other.key
            k is String && k != key && k in order &&
                center >= other.offset && center < other.offset + other.size &&
                levelOf(k) == level
        } ?: return
        val targetKey = target.key as String
        val from = order.indexOf(key)
        val to = order.indexOf(targetKey)
        if (from < 0 || to < 0 || from == to) return
        overrideOrder = order.toMutableList().apply { removeAt(from); add(to, key) }
        // الصف المسحوب ينتقل لمكان الهدف: نعوّض الإزاحة كي يبقى تحت الإصبع بلا قفزة.
        val newOffset = if (to > from) target.offset + target.size - cur.size else target.offset
        dragOffset += (cur.offset - newOffset).toFloat()
        awaitingLayoutFrom = cur.offset
    }
}

/** القائمة [list] مرتّبة بحسب المعرّفات [ids]؛ ما ليس فيها يبقى في آخرها بترتيبه الأصلي. */
internal fun orderedByIds(list: List<Material>, ids: List<String>): List<Material> {
    val byId = HashMap<String, Material>(list.size * 2)
    for (m in list) byId[m.id] = m
    val out = ArrayList<Material>(list.size)
    val used = HashSet<String>(list.size * 2)
    for (id in ids) {
        val m = byId[id]
        if (m != null && used.add(id)) out.add(m)
    }
    for (m in list) if (used.add(m.id)) out.add(m)
    return out
}
