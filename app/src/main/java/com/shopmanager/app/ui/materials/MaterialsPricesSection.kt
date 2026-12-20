package com.shopmanager.app.ui.materials

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.MaterialCatalogItem
import com.shopmanager.app.data.materials.PriceChange
import com.shopmanager.app.data.materials.PriceHistoryStore
import com.shopmanager.app.data.materials.linePrice
import com.shopmanager.app.data.materials.isPackaging
import com.shopmanager.app.data.materials.MaterialUnit
import com.shopmanager.app.data.materials.unitPriceKey
import com.shopmanager.app.data.materials.priceOf
import com.shopmanager.app.data.materials.quantityLabel
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppGroupLargeRadius
import com.shopmanager.app.ui.common.AppIconCircle
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSectionTitle
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.AppSpace10
import com.shopmanager.app.ui.common.AppSpace2
import com.shopmanager.app.ui.common.AppSpace6
import com.shopmanager.app.ui.common.AppSpaceLg
import com.shopmanager.app.ui.common.AppSpaceMd
import com.shopmanager.app.ui.common.AppSpaceSm
import com.shopmanager.app.ui.common.AppSpaceXs
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.GlassAlertDialog
import com.shopmanager.app.ui.common.LocalFloatingBottomNavHeight
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.ui.common.avatarColorFor
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.common.rememberSmartSearchSplit
import com.shopmanager.app.ui.common.tierAnimateItem
import com.shopmanager.app.ui.theme.LocalSemanticColors
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

private const val DRAFT_PREFS = "prices_draft"
private const val DRAFT_KEY = "edits"
private const val HISTORY_KEY = "history"
private const val BASELINE_KEY = "baseline"

private const val F_UNPRICED = 1
private const val F_RECENT = 2
private const val F_PERCENT = 4
private const val F_SHORTAGE = 8
private const val F_NOPERCENT = 16

private const val ADJ_UP = 0
private const val ADJ_DOWN = 1
private const val ADJ_ROUND = 2

@Stable
internal class PricesDraft(private val prefs: SharedPreferences) {

    private val fields = ConcurrentHashMap<String, MutableState<String?>>()
    private val picks = ConcurrentHashMap<String, MutableState<Boolean>>()

    val revision = mutableIntStateOf(0)
    val pickRevision = mutableIntStateOf(0)
    val focused = mutableStateOf<String?>(null)

    init {
        if (prefs.contains(DRAFT_KEY)) prefs.edit().remove(DRAFT_KEY).apply()
    }

    fun dropSettled(prices: Map<String, Double>) {
        var any = false
        for ((k, s) in fields) {
            if (focused.value == k) continue
            val v = s.value ?: continue
            val parsed = v.toPriceOrNull()
            if (parsed == null || parsed == prices.priceOf(k)) {
                s.value = null
                any = true
            }
        }
        if (any) revision.intValue++
    }

    fun field(name: String): MutableState<String?> =
        fields.getOrPut(name.trim()) { mutableStateOf<String?>(null) }

    fun pick(name: String): MutableState<Boolean> =
        picks.getOrPut(name.trim()) { mutableStateOf(false) }

    fun set(name: String, value: String?) {
        field(name).value = value
        revision.intValue++
    }

    fun effective(name: String, prices: Map<String, Double>): Double? {
        revision.intValue
        return fields[name.trim()]?.value?.toPriceOrNull() ?: prices.priceOf(name)
    }

    fun changed(prices: Map<String, Double>, valid: Set<String>): Map<String, Double> {
        revision.intValue
        val out = LinkedHashMap<String, Double>()
        for ((k, s) in fields) {
            if (k !in valid) continue
            val v = s.value?.toPriceOrNull() ?: continue
            if (v != prices.priceOf(k)) out[k] = v
        }
        return out
    }

    fun clear(names: Collection<String>) {
        names.forEach { fields[it.trim()]?.value = null }
        revision.intValue++
        persist(encode())
    }

    fun encode(): String {
        revision.intValue
        val o = JSONObject()
        for ((k, s) in fields) {
            val v = s.value
            if (!v.isNullOrEmpty()) o.put(k, v)
        }
        return o.toString()
    }

    fun persist(raw: String) {
    }

    fun toggle(name: String) {
        val s = pick(name)
        s.value = !s.value
        pickRevision.intValue++
    }

    fun pickMany(names: Collection<String>, on: Boolean) {
        names.forEach { pick(it).value = on }
        pickRevision.intValue++
    }

    fun clearPicks() {
        picks.values.forEach { it.value = false }
        pickRevision.intValue++
    }

    fun pickedCount(): Int {
        pickRevision.intValue
        return picks.values.count { it.value }
    }

    fun pickedNames(): List<String> {
        pickRevision.intValue
        return picks.filterValues { it.value }.keys.sorted()
    }
}

@Stable
internal class LocalPriceHistory(private val prefs: SharedPreferences) {

    var all by mutableStateOf<Map<String, List<PriceChange>>>(load())
        private set

    private fun load(): Map<String, List<PriceChange>> {
        val raw = prefs.getString(HISTORY_KEY, null) ?: return emptyMap()
        return try {
            val o = JSONObject(raw)
            val out = HashMap<String, List<PriceChange>>()
            o.keys().forEach { name ->
                val arr = o.getJSONArray(name)
                val list = ArrayList<PriceChange>(arr.length())
                for (i in 0 until arr.length()) {
                    val e = arr.getJSONArray(i)
                    list += PriceChange(e.getLong(0), if (e.isNull(1)) null else e.getDouble(1), e.getDouble(2))
                }
                out[name] = list
            }
            out
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encode(map: Map<String, List<PriceChange>>): String {
        val o = JSONObject()
        map.forEach { (name, list) ->
            val arr = JSONArray()
            list.forEach { c ->
                arr.put(JSONArray().put(c.at).put(c.oldPrice ?: JSONObject.NULL).put(c.newPrice))
            }
            o.put(name, arr)
        }
        return o.toString()
    }

    fun record(newPrices: Map<String, Double>, oldPrices: Map<String, Double>) {
        val now = System.currentTimeMillis()
        val merged = HashMap(all)
        var dirty = false
        newPrices.forEach { (name, price) ->
            val key = name.trim()
            val updated = PriceHistoryStore.next(merged[key].orEmpty(), oldPrices.priceOf(key), price, now)
            if (updated != null) {
                merged[key] = updated
                dirty = true
            }
        }
        if (dirty) {
            all = merged
            prefs.edit().putString(HISTORY_KEY, encode(merged)).apply()
        }
    }

    fun observeRemote(current: Map<String, Double>) {
        if (current.isEmpty()) return
        val raw = prefs.getString(BASELINE_KEY, null)
        val previous = HashMap<String, Double>()
        if (raw != null) {
            try {
                val o = JSONObject(raw)
                o.keys().forEach { k -> previous[k] = o.getDouble(k) }
            } catch (_: Exception) {
                previous.clear()
            }
        }
        if (previous.isNotEmpty()) {
            val changed = HashMap<String, Double>()
            current.forEach { (name, price) ->
                val old = previous[name]
                if (old != null && old != price) changed[name] = price
            }
            if (changed.isNotEmpty()) record(changed, previous)
        }
        if (previous != current) {
            val o = JSONObject()
            current.forEach { (k, v) -> o.put(k, v) }
            prefs.edit().putString(BASELINE_KEY, o.toString()).apply()
        }
    }
}

@Composable
internal fun rememberPricesDraft(): PricesDraft {
    val ctx = LocalContext.current.applicationContext
    return remember { PricesDraft(ctx.getSharedPreferences(DRAFT_PREFS, Context.MODE_PRIVATE)) }
}

@Composable
internal fun rememberLocalPriceHistory(): LocalPriceHistory {
    val ctx = LocalContext.current.applicationContext
    return remember { LocalPriceHistory(ctx.getSharedPreferences(DRAFT_PREFS, Context.MODE_PRIVATE)) }
}

internal data class UnitPriceSlot(
    val key: String,
    val label: String,
    val field: MutableState<String?>,
    val saved: Double?,
    val lastChange: PriceChange?,
    val autoFocus: Boolean = false
)

private class PriceSection(
    val key: String,
    val title: String?,
    val items: List<MaterialCatalogItem>,
    val showShortage: Boolean
)

private class PricesStats(val priced: Int, val total: Int, val value: Double)

@Composable
private fun hEnter() = fadeIn(MotionSpecs.contentTween()) + expandHorizontally(MotionSpecs.contentTween())

@Composable
private fun hExit() = fadeOut(MotionSpecs.listItemFadeOut()) + shrinkHorizontally(MotionSpecs.contentTween())

@Composable
private fun barEnter() = fadeIn(MotionSpecs.contentTween()) + slideInVertically(MotionSpecs.contentTween()) { it / 2 }

@Composable
private fun barExit() = fadeOut(MotionSpecs.listItemFadeOut()) + slideOutVertically(MotionSpecs.contentTween()) { it / 2 }

private fun roundNice(v: Double): Double {
    val step = when {
        v >= 10000 -> 500.0
        v >= 1000 -> 50.0
        v >= 100 -> 5.0
        v >= 10 -> 1.0
        else -> 0.5
    }
    return Math.round(v / step) * step
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PricesList(
    catalogItems: List<MaterialCatalogItem>,
    materials: List<Material>,
    prices: Map<String, Double>,
    draft: PricesDraft,
    history: Map<String, List<PriceChange>>,
    search: String,
    profitPercents: Map<String, Double> = emptyMap(),
    onSetProfit: (String, Double?) -> Unit = { _, _ -> }
) {
    var subTab by rememberSaveable { mutableStateOf(1) }
    var mask by rememberSaveable { mutableStateOf(0) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var calcTarget by remember { mutableStateOf<String?>(null) }
    var showBatch by remember { mutableStateOf(false) }

    val currency = AppSettingsState.currencySymbol
    val searching = search.isNotBlank()
    val now = remember(history) { System.currentTimeMillis() }
    // تبويب «الناقصة» مشتق مباشرة من قائمة النواقص (materials): لا نسخة مستقلة ولا سجلات بقايا.
    // الربط بالقائمة الثابتة يتم بالمعرّف الثابت أولاً ثم بالاسم للبيانات القديمة.
    val catalogById = remember(catalogItems) { catalogItems.associateBy { it.id } }
    val catalogByName = remember(catalogItems) { catalogItems.associateBy { it.name.trim() } }
    fun displayNameOf(m: Material): String =
        (catalogById[m.itemId] ?: catalogByName[m.name.trim()])?.name?.trim() ?: m.name.trim()
    val shortageByName = remember(materials, catalogItems) { materials.groupBy { displayNameOf(it) } }
    val missing = remember(materials, catalogItems) {
        materials
            .distinctBy { displayNameOf(it) }
            .map { m -> catalogById[m.itemId] ?: catalogByName[m.name.trim()] ?: MaterialCatalogItem(id = m.itemId.ifEmpty { m.id }, name = m.name) }
    }
    val source = if (subTab == 0) missing else catalogItems
    val split = rememberSmartSearchSplit(source, search) { it.name }

    val counts = remember(source, prices, history, profitPercents, shortageByName, now) {
        var a = 0
        var b = 0
        var c = 0
        var d = 0
        var e = 0
        for (i in source) {
            val key = i.name.trim()
            if (prices.priceOf(i.name) == null) a++
            if (PriceHistoryStore.isRecent(history[key]?.firstOrNull(), now)) b++
            if (profitPercents.containsKey(key)) c++
            if (shortageByName.containsKey(key)) d++
            if (!profitPercents.containsKey(key)) e++
        }
        listOf(a, b, c, e, d)
    }

    val sections = remember(subTab, split, mask, prices, history, profitPercents, shortageByName, searching, now) {
        fun passes(i: MaterialCatalogItem): Boolean {
            val key = i.name.trim()
            if (mask and F_UNPRICED != 0 && prices.priceOf(i.name) != null) return false
            if (mask and F_RECENT != 0 && !PriceHistoryStore.isRecent(history[key]?.firstOrNull(), now)) return false
            if (mask and F_PERCENT != 0 && !profitPercents.containsKey(key)) return false
            if (mask and F_SHORTAGE != 0 && !shortageByName.containsKey(key)) return false
            if (mask and F_NOPERCENT != 0 && profitPercents.containsKey(key)) return false
            return true
        }

        fun List<MaterialCatalogItem>.keep() = if (mask == 0) this else filter { passes(it) }
        fun List<MaterialCatalogItem>.percentLast() =
            filter { !profitPercents.containsKey(it.name.trim()) } + filter { profitPercents.containsKey(it.name.trim()) }

        val result = ArrayList<PriceSection>()
        if (subTab == 0) {
            val all = split.all.keep()
            if (all.isNotEmpty()) result += PriceSection("n_", null, all, true)
        } else if (searching) {
            val m = split.matches.keep().percentLast()
            val s = split.suggestions.keep().percentLast()
            if (m.isNotEmpty()) result += PriceSection("m_", "المطابقة (${m.size})", m, true)
            if (s.isNotEmpty()) result += PriceSection("x_", "اقتراحات (${s.size})", s, true)
        } else {
            val all = split.all.keep()
            val noPercent = all.filter { !profitPercents.containsKey(it.name.trim()) }
            val withPercent = all.filter { profitPercents.containsKey(it.name.trim()) }
            val inShortage = noPercent.filter { shortageByName.containsKey(it.name.trim()) }
            val others = noPercent.filter { !shortageByName.containsKey(it.name.trim()) }
            if (inShortage.isNotEmpty()) result += PriceSection("s_", "في قائمة النواقص (${inShortage.size})", inShortage, true)
            if (others.isNotEmpty()) {
                val first = inShortage.isEmpty()
                result += PriceSection(
                    "o_",
                    if (first) "القائمة الثابتة (${others.size})" else "بقية القائمة (${others.size})",
                    others,
                    false
                )
            }
            if (withPercent.isNotEmpty()) result += PriceSection("w_", "لها نسبة ربح (${withPercent.size})", withPercent, false)
        }
        result
    }
    val visibleNames = remember(sections) { sections.flatMap { s -> s.items.map { it.name.trim() } } }
    val (clearedAt, setClearedAt) = rememberChangedClearedAt()
    val changedItems = remember(history, catalogItems, materials, clearedAt) {
        val valid = HashSet<String>().apply {
            catalogItems.forEach { add(it.name.trim()) }
            materials.forEach { add(it.name.trim()) }
        }
        buildChangedPriceItems(history, valid, clearedAt)
    }
    val changedToday = remember(changedItems) { countChangedToday(changedItems) }
    val changedExpanded = remember { mutableStateMapOf<Long, Boolean>() }
    val shownChanged = remember(changedItems, search) {
        val q = search.trim()
        if (q.isEmpty()) changedItems else changedItems.filter { it.name.contains(q, ignoreCase = true) }
    }
    val inlineProfit = subTab == 1 && mask and F_NOPERCENT != 0
    val pctRequesters = remember { HashMap<String, FocusRequester>() }
    val requesterFor: (String) -> FocusRequester = { n -> pctRequesters.getOrPut(n.trim()) { FocusRequester() } }

    calcTarget?.let { target ->
        val base = draft.effective(target, prices)
        val unitEntries = listOf(MaterialUnit.CARD, MaterialUnit.PACK).mapNotNull { u ->
            val k = unitPriceKey(target, u)
            (draft.field(k).value?.toPriceOrNull() ?: prices[k])?.let { u.label to it }
        }
        ProfitCalcSheet(
            name = target,
            basePrice = base,
            unitPrices = unitEntries,
            initialPercent = profitPercents[target.trim()],
            currency = currency,
            onSave = { onSetProfit(target, it) },
            onRemove = { onSetProfit(target, null) },
            onDismiss = { calcTarget = null }
        )
    }

    if (showBatch) {
        BatchProfitDialog(
            draft = draft,
            onApply = { pct ->
                draft.pickedNames().forEach { onSetProfit(it, pct) }
                draft.clearPicks()
                selecting = false
                showBatch = false
            },
            onRemove = {
                draft.pickedNames().forEach { onSetProfit(it, null) }
                draft.clearPicks()
                selecting = false
                showBatch = false
            },
            onDismiss = { showBatch = false }
        )
    }

    val nav = LocalFloatingBottomNavHeight.current
    val bottomClearance = nav + if (selecting) 96.dp else 32.dp

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = AppScreenPadding, end = AppScreenPadding, bottom = AppSpaceSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PricesSubTabs(
                    selected = subTab,
                    missingCount = missing.size,
                    allCount = catalogItems.size,
                    changedToday = changedToday,
                    onSelect = { subTab = it },
                    modifier = Modifier.weight(1f)
                )
                if (source.isNotEmpty() && subTab != 2) {
                    Spacer(Modifier.width(AppSpaceSm))
                    PricesFilterButton(
                        mask = mask,
                        counts = counts,
                        selecting = selecting,
                        onToggleMask = { bit ->
                            mask = when (bit) {
                                F_NOPERCENT -> (mask and F_PERCENT.inv()) xor F_NOPERCENT
                                F_PERCENT -> (mask and F_NOPERCENT.inv()) xor F_PERCENT
                                else -> mask xor bit
                            }
                        },
                        onToggleSelecting = {
                            if (selecting) draft.clearPicks()
                            selecting = !selecting
                        }
                    )
                }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = AppScreenPadding,
                    end = AppScreenPadding,
                    top = 0.dp,
                    bottom = bottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppGroupGap)
            ) {
                if (subTab == 2) {
                    changedPricesByDay(
                        items = shownChanged,
                        currency = currency,
                        expanded = changedExpanded,
                        onClear = { setClearedAt(System.currentTimeMillis()) }
                    )
                    return@LazyColumn
                }
                if (source.isNotEmpty()) {
                    item(key = "summary") {
                        PricesSummaryLine(
                            draft = draft,
                            catalogItems = catalogItems,
                            materials = materials,
                            prices = prices,
                            currency = currency,
                            modifier = Modifier.padding(bottom = AppSpaceSm)
                        )
                    }
                }
                if (sections.isEmpty()) {
                    item(key = "empty") {
                        Box(
                            Modifier.fillMaxWidth().padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                source.isEmpty() && subTab == 1 ->
                                    EmptyState(icon = Icons.Default.Inventory2, text = "أضف مواد للقائمة الثابتة أولاً لتسعيرها")
                                source.isEmpty() ->
                                    EmptyState(icon = Icons.Default.Sell, text = "لا توجد مواد في قائمة النواقص")
                                else ->
                                    EmptyState(icon = Icons.Default.SearchOff, text = "لا توجد نتائج")
                            }
                        }
                    }
                }
                sections.forEachIndexed { index, section ->
                    if (section.title != null) {
                        stickyHeader(key = "title_" + section.key) {
                            Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                                AppSectionTitle(
                                    text = section.title,
                                    modifier = Modifier.padding(
                                        top = if (index == 0) AppSpaceXs else 10.dp,
                                        bottom = AppSpaceXs
                                    )
                                )
                            }
                        }
                    }
                    priceRows(
                        section = section,
                        currency = currency,
                        prices = prices,
                        history = history,
                        now = now,
                        draft = draft,
                        shortageByName = shortageByName,
                        selecting = selecting,
                        onCalc = { calcTarget = it },
                        inlineProfit = inlineProfit && !selecting,
                        onSetProfit = onSetProfit,
                        requesterFor = requesterFor,
                        visibleNames = visibleNames,
                        showShortageLine = subTab == 0
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = selecting,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = nav + 8.dp),
            enter = barEnter(),
            exit = barExit()
        ) {
            SelectionBar(
                draft = draft,
                onAll = {
                    val allPicked = visibleNames.isNotEmpty() && visibleNames.all { draft.pick(it).value }
                    draft.pickMany(visibleNames, !allPicked)
                },
                onApply = { if (draft.pickedCount() > 0) showBatch = true },
                onClose = {
                    draft.clearPicks()
                    selecting = false
                }
            )
        }

        QuickAdjustBar(
            draft = draft,
            prices = prices,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun PricesSubTabs(
    selected: Int,
    missingCount: Int,
    allCount: Int,
    changedToday: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpaceSm)
    ) {
        SubTabChip("كل الأسعار ($allCount)", selected == 1) { onSelect(1) }
        SubTabChip("الناقصة ($missingCount)", selected == 0) { onSelect(0) }
        SubTabChip(if (changedToday > 0) "المتغيرة ($changedToday)" else "المتغيرة", selected == 2) { onSelect(2) }
    }
}

@Composable
private fun SubTabChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) cs.onSurface else cs.surfaceContainerHigh,
        MotionSpecs.contentTween<Color>(),
        label = "subTabBg"
    )
    val fg = if (selected) cs.surface else cs.onSurface
    Box(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = AppSpaceLg),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
    }
}

private const val PRICE_FOOTNOTE =
    "السعر المكتوب هو سعر الكيلو، ويُضرب تلقائياً بوزن المادة في قائمة النواقص (نص كيلو، ربع كيلو، لوقية…)"

private class BelowAnchorPositioner(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, maxX)
        var y = anchorBounds.bottom + gapPx
        if (y + popupContentSize.height > windowSize.height) {
            y = (anchorBounds.top - gapPx - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun AnchoredPopupCard(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    val positioner = remember(gap) { BelowAnchorPositioner(gap) }
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    Popup(
        popupPositionProvider = positioner,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = fadeIn(MotionSpecs.contentTween()) + scaleIn(MotionSpecs.contentTween(), initialScale = 0.92f)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHighest,
                shadowElevation = 8.dp
            ) {
                Column(content = content)
            }
        }
    }
}

@Composable
private fun PricesSummaryLine(
    draft: PricesDraft,
    catalogItems: List<MaterialCatalogItem>,
    materials: List<Material>,
    prices: Map<String, Double>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val stats by remember(catalogItems, materials, prices) {
        derivedStateOf {
            var priced = 0
            for (c in catalogItems) if (draft.effective(c.name, prices) != null) priced++
            var value = 0.0
            for (m in materials) value += m.linePrice(draft.effective(m.name, prices)) ?: 0.0
            PricesStats(priced, catalogItems.size, value)
        }
    }
    var hintOpen by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth().padding(horizontal = AppSpaceXs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${Formatters.number(stats.priced.toDouble())} من ${Formatters.number(stats.total.toDouble())} مسعّرة • " +
                    "قيمة النواقص ${Formatters.number(stats.value)} $currency",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { hintOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "ملاحظة عن السعر",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (hintOpen) {
                    AnchoredPopupCard(onDismiss = { hintOpen = false }) {
                        Text(
                            PRICE_FOOTNOTE,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                            modifier = Modifier.widthIn(max = 260.dp).padding(AppSpaceMd)
                        )
                    }
                }
            }
        }
    }
}

private val filterDefs = listOf(
    F_UNPRICED to "بدون سعر",
    F_RECENT to "تغيّر مؤخراً",
    F_PERCENT to "لها نسبة ربح",
    F_NOPERCENT to "بدون نسبة ربح",
    F_SHORTAGE to "في النواقص"
)

@Composable
private fun PricesFilterButton(
    mask: Int,
    counts: List<Int>,
    selecting: Boolean,
    onToggleMask: (Int) -> Unit,
    onToggleSelecting: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val active = Integer.bitCount(mask) + if (selecting) 1 else 0
    val bg by animateColorAsState(
        if (active > 0) cs.onSurface else cs.surfaceContainerHigh,
        MotionSpecs.contentTween<Color>(),
        label = "filterBtnBg"
    )
    val fg by animateColorAsState(
        if (active > 0) cs.surface else cs.onSurface,
        MotionSpecs.contentTween<Color>(),
        label = "filterBtnFg"
    )
    Box(modifier) {
        Row(
            Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(bg)
                .semantics { contentDescription = "تصفية" }
                .clickable(role = Role.Button) { open = true }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.FilterList, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            if (active > 0) {
                Spacer(Modifier.width(AppSpaceXs))
                Box(
                    Modifier.size(18.dp).clip(CircleShape).background(fg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        Formatters.number(active.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = bg,
                        maxLines = 1
                    )
                }
            }
        }
        if (open) {
            AnchoredPopupCard(onDismiss = { open = false }) {
                Column(Modifier.width(264.dp).padding(vertical = AppSpaceXs)) {
                    FilterPopupRow(
                        label = if (selecting) "إنهاء التحديد" else "تحديد",
                        count = null,
                        checked = selecting,
                        icon = if (selecting) Icons.Default.Close else Icons.Default.Checklist,
                        onClick = {
                            open = false
                            onToggleSelecting()
                        }
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = AppSpaceXs)
                            .height(1.dp)
                            .background(cs.outlineVariant)
                    )
                    for (i in filterDefs.indices) {
                        val (bit, label) = filterDefs[i]
                        FilterPopupRow(
                            label = label,
                            count = counts[i],
                            checked = mask and bit != 0,
                            icon = null,
                            onClick = { onToggleMask(bit) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPopupRow(
    label: String,
    count: Int?,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = AppSpaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            when {
                icon != null -> Icon(icon, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                checked -> Icon(Icons.Default.Check, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(AppSpace10))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
            color = cs.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Text(
                Formatters.number(count.toDouble()),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SelectionBar(
    draft: PricesDraft,
    onAll: () -> Unit,
    onApply: () -> Unit,
    onClose: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val count = draft.pickedCount()
    Row(
        Modifier
            .padding(horizontal = AppScreenPadding)
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppGroupLargeRadius))
            .background(cs.surfaceContainerHighest)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(AppGroupLargeRadius))
            .padding(AppSpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(AppSpaceXs))
        Text(
            "${Formatters.number(count.toDouble())} محدّدة",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        Box(
            Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onAll)
                .heightIn(min = 36.dp)
                .padding(horizontal = AppSpaceMd),
            contentAlignment = Alignment.Center
        ) {
            Text("الكل", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.width(AppSpaceXs))
        val enabled = count > 0
        val bg by animateColorAsState(
            if (enabled) cs.onSurface else cs.surfaceContainerHigh,
            MotionSpecs.contentTween<Color>(),
            label = "applyBg"
        )
        Box(
            Modifier
                .clip(CircleShape)
                .background(bg)
                .clickable(enabled = enabled, role = Role.Button, onClick = onApply)
                .heightIn(min = 36.dp)
                .padding(horizontal = AppSpaceLg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "تطبيق نسبة ربح",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) cs.surface else cs.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickAdjustBar(
    draft: PricesDraft,
    prices: Map<String, Double>,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val active = draft.focused.value != null && imeVisible

    fun apply(mode: Int) {
        val name = draft.focused.value ?: return
        val cur = draft.effective(name, prices) ?: return
        val next = when (mode) {
            ADJ_UP -> cur * 1.05
            ADJ_DOWN -> cur * 0.95
            else -> roundNice(cur)
        }
        draft.set(name, next.toEditText())
    }

    AnimatedVisibility(visible = active, modifier = modifier, enter = barEnter(), exit = barExit()) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(cs.surfaceContainerHigh)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), RectangleShape)
                .padding(horizontal = AppScreenPadding, vertical = AppSpaceSm),
            horizontalArrangement = Arrangement.spacedBy(AppSpaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickKey("+5%", Modifier.weight(1f)) { apply(ADJ_UP) }
            QuickKey("-5%", Modifier.weight(1f)) { apply(ADJ_DOWN) }
            QuickKey("تقريب", Modifier.weight(1f)) { apply(ADJ_ROUND) }
            QuickKey("تم", Modifier.weight(1f), primary = true) { focusManager.clearFocus() }
        }
    }
}

@Composable
private fun QuickKey(label: String, modifier: Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(if (primary) cs.onSurface else cs.surfaceContainerHighest)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) cs.surface else cs.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun BatchProfitDialog(
    draft: PricesDraft,
    onApply: (Double) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    val value = text.toPriceOrNull()?.takeIf { it <= 1000.0 }
    val count = draft.pickedCount()
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نسبة ربح للمحدَّد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpaceMd)) {
                Text(
                    "ستُطبَّق النسبة على ${Formatters.number(count.toDouble())} مادة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppSpaceXs)) {
                    listOf(5, 10, 15, 20, 25).forEach { p ->
                        val on = text == p.toString()
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clip(CircleShape)
                                .background(if (on) cs.onSurface else cs.surfaceContainerHighest)
                                .clickable(role = Role.Button) { text = p.toString() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$p%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (on) cs.surface else cs.onSurface
                            )
                        }
                    }
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '٫' } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface, fontWeight = FontWeight.Medium),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(cs.onSurface),
                    decorationBox = { inner ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.surfaceContainerHighest)
                                .padding(horizontal = AppSpaceMd),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (text.isEmpty()) {
                                    Text("نسبة مخصصة", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                                }
                                inner()
                            }
                            Text("%", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                        }
                    }
                )
                TextButton(shape = RectangleShape, onClick = onRemove) { Text("إزالة النسبة من المحدَّد") }
            }
        },
        confirmButton = {
            TextButton(shape = RectangleShape, enabled = value != null, onClick = { value?.let(onApply) }) { Text("تطبيق") }
        },
        dismissButton = { TextButton(shape = RectangleShape, onClick = onDismiss) { Text("إلغاء") } }
    )
}

private fun LazyListScope.priceRows(
    section: PriceSection,
    currency: String,
    prices: Map<String, Double>,
    history: Map<String, List<PriceChange>>,
    now: Long,
    draft: PricesDraft,
    shortageByName: Map<String, List<Material>>,
    selecting: Boolean,
    onCalc: (String) -> Unit,
    inlineProfit: Boolean = false,
    onSetProfit: (String, Double?) -> Unit = { _, _ -> },
    requesterFor: (String) -> FocusRequester = { FocusRequester() },
    visibleNames: List<String> = emptyList(),
    showShortageLine: Boolean = false
) {
    val list = section.items
    itemsIndexed(list, key = { _, c -> section.key + c.id }, contentType = { _, _ -> "priceRow" }) { rowIndex, item ->
        val focusManager = LocalFocusManager.current
        val itemShortages = shortageByName[item.name.trim()].orEmpty()
        var openedUnits by remember(item.id) { mutableStateOf(emptySet<String>()) }
        val unitSlots = listOf(MaterialUnit.CARD, MaterialUnit.PACK).mapNotNull { u ->
            val k = unitPriceKey(item.name, u)
            val has = prices[k] != null ||
                !draft.field(k).value.isNullOrEmpty() ||
                k in openedUnits ||
                itemShortages.any { MaterialUnit.fromLabel(it.unit) == u }
            if (has) UnitPriceSlot(k, u.label, draft.field(k), prices[k], history[k]?.firstOrNull(), autoFocus = k in openedUnits) else null
        }
        val addableUnits = listOf(MaterialUnit.CARD, MaterialUnit.PACK).filter { u ->
            unitSlots.none { it.key == unitPriceKey(item.name, u) }
        }
        Box(Modifier.then(tierAnimateItem())) {
            PriceRow(
                shape = groupedRowShape(rowIndex, list.lastIndex),
                item = item,
                currency = currency,
                draft = draft,
                field = draft.field(item.name),
                pick = draft.pick(item.name),
                savedPrice = prices.priceOf(item.name),
                lastChange = history[item.name.trim()]?.firstOrNull(),
                now = now,
                shortageRows = if (showShortageLine && section.showShortage) shortageByName[item.name.trim()].orEmpty() else emptyList(),
                selecting = selecting,
                unitSlots = unitSlots,
                addableUnits = addableUnits,
                onAddUnit = { u -> openedUnits = openedUnits + unitPriceKey(item.name, u) },
                onCalc = { onCalc(item.name) },
                inlineProfit = inlineProfit,
                onSaveProfit = { onSetProfit(item.name, it) },
                pctRequester = if (inlineProfit) requesterFor(item.name) else null,
                onPctNext = {
                    val nextName = visibleNames.getOrNull(visibleNames.indexOf(item.name.trim()) + 1)
                    val moved = nextName != null && runCatching { requesterFor(nextName).requestFocus() }.isSuccess
                    if (!moved) focusManager.clearFocus()
                },
            )
        }
    }
}

@Composable
internal fun PriceRow(
    shape: Shape,
    item: MaterialCatalogItem,
    currency: String,
    draft: PricesDraft,
    field: MutableState<String?>,
    pick: MutableState<Boolean>,
    savedPrice: Double?,
    lastChange: PriceChange?,
    now: Long,
    shortageRows: List<Material>,
    selecting: Boolean,
    onCalc: () -> Unit,
    unitSlots: List<UnitPriceSlot> = emptyList(),
    addableUnits: List<MaterialUnit> = emptyList(),
    onAddUnit: (MaterialUnit) -> Unit = {},
    inlineProfit: Boolean = false,
    onSaveProfit: (Double) -> Unit = {},
    pctRequester: FocusRequester? = null,
    onPctNext: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    val key = remember(item.name) { item.name.trim() }
    val avatarColor = remember(item.name) { avatarColorFor(item.name) }

    val savedText = remember(savedPrice) { savedPrice?.toEditText() ?: "" }
    val text = field.value ?: savedText
    val typed = field.value?.toPriceOrNull()
    val dirty = typed != null && typed != savedPrice
    val effective = typed ?: savedPrice
    val hasPrice = effective != null
    val picked = pick.value
    val profitEntries = buildList<Pair<String, Double>> {
        effective?.let { add("" to it) }
        unitSlots.forEach { slot ->
            (slot.field.value?.toPriceOrNull() ?: slot.saved)?.let { add(slot.label to it) }
        }
    }

    var focused by remember { mutableStateOf(false) }
    DisposableEffect(key) {
        onDispose { if (draft.focused.value == key) draft.focused.value = null }
    }

    val baseColor = cs.surfaceContainerHigh
    val rowTarget = when {
        selecting && picked -> cs.primary.copy(alpha = 0.16f).compositeOver(baseColor)
        dirty -> cs.primary.copy(alpha = 0.10f).compositeOver(baseColor)
        else -> baseColor
    }
    val rowColor by animateColorAsState(rowTarget, MotionSpecs.contentTween<Color>(), label = "priceRowTint")

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val fieldWidth = when {
        screenWidthDp < 360 -> 116.dp
        screenWidthDp < 420 -> 132.dp
        else -> 148.dp
    }
    val borderColor by animateColorAsState(
        if (focused) cs.onSurface.copy(alpha = 0.45f) else Color.Transparent,
        MotionSpecs.contentTween<Color>(),
        label = "priceFieldBorder"
    )
    val checkColor by animateColorAsState(
        if (selecting && picked) cs.onSurface else cs.surfaceContainerHighest,
        MotionSpecs.contentTween<Color>(),
        label = "priceRowCheck"
    )

    AppRowSurface(
        shape = shape,
        color = rowColor,
        onClick = if (selecting) ({ draft.toggle(item.name) }) else null
    ) {
        Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = AppSpaceMd, vertical = AppSpace6),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selecting) {
                AppIconCircle(color = checkColor, size = 36.dp) {
                    if (picked) Icon(Icons.Default.Check, contentDescription = null, tint = cs.surface, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(AppSpace10))
            }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(enabled = !selecting, role = Role.Button, onClickLabel = "حاسبة الربح", onClick = onCalc)
            ) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val weighedRows = shortageRows.filter { !com.shopmanager.app.data.materials.MaterialUnit.fromLabel(it.unit).isPackaging }
                if (weighedRows.isNotEmpty()) {
                    val qty = weighedRows.joinToString(" + ") { it.quantityLabel() }
                    val total = if (effective == null) null
                    else weighedRows.sumOf { it.linePrice(effective) ?: 0.0 }
                    Text(
                        if (total == null) "$qty — بدون سعر" else "$qty = ${Formatters.number(total)} $currency",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Clip
                    )
                }
            }
            Spacer(Modifier.width(AppSpaceSm))
            BasicTextField(
                value = text,
                onValueChange = { v -> draft.set(key, v.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '٫' }) },
                modifier = Modifier
                    .width(fieldWidth)
                    .onFocusChanged { st ->
                        focused = st.isFocused
                        if (st.isFocused) draft.focused.value = key
                        else if (draft.focused.value == key) draft.focused.value = null
                    },
                enabled = !selecting,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface, fontWeight = FontWeight.Medium),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(cs.onSurface),
                decorationBox = { inner ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerHighest)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .padding(start = AppSpaceSm, end = AppSpaceMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) {
                                Text("0", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant.copy(alpha = 0.9f))
                            }
                            inner()
                        }
                        Text(currency, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            )
            if (addableUnits.isNotEmpty() && !selecting) {
                var unitMenu by remember { mutableStateOf(false) }
                Spacer(Modifier.width(AppSpaceXs))
                Box {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "إضافة سعر كرت أو بكج") { unitMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    com.shopmanager.app.ui.common.AnchoredPopupMenu(expanded = unitMenu, onDismissRequest = { unitMenu = false }) {
                        addableUnits.forEach { u ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("سعر " + u.label) },
                                onClick = {
                                    unitMenu = false
                                    onAddUnit(u)
                                }
                            )
                        }
                    }
                }
            }
        }
        unitSlots.forEach { slot ->
            UnitPriceLine(slot = slot, currency = currency, now = now, draft = draft, enabled = !selecting, fieldWidth = fieldWidth)
        }
        if (inlineProfit) {
            InlineProfitField(
                entries = profitEntries,
                currency = currency,
                requester = pctRequester,
                onSave = onSaveProfit,
                onNext = onPctNext
            )
        }
        }
    }
}

@Composable
private fun UnitPriceLine(
    slot: UnitPriceSlot,
    currency: String,
    now: Long,
    draft: PricesDraft,
    enabled: Boolean,
    fieldWidth: androidx.compose.ui.unit.Dp
) {
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    val text = slot.field.value ?: slot.saved?.toEditText().orEmpty()
    var focused by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    LaunchedEffect(slot.autoFocus) {
        if (slot.autoFocus) {
            kotlinx.coroutines.delay(80)
            runCatching { requester.requestFocus() }
        }
    }
    DisposableEffect(slot.key) {
        onDispose { if (draft.focused.value == slot.key) draft.focused.value = null }
    }
    val borderColor by animateColorAsState(
        if (focused) cs.onSurface.copy(alpha = 0.45f) else Color.Transparent,
        MotionSpecs.contentTween<Color>(),
        label = "unitPriceBorder"
    )
    val delta = if (PriceHistoryStore.isRecent(slot.lastChange, now)) slot.lastChange?.delta else null
    Row(
        Modifier.fillMaxWidth().padding(start = AppSpaceMd, end = AppSpaceMd, bottom = AppSpace6),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "سعر " + slot.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (delta != null && delta != 0.0) {
            Icon(
                if (delta > 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = if (delta > 0) semantic.danger else semantic.success,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(AppSpaceSm))
        }
        BasicTextField(
            value = text,
            onValueChange = { v -> draft.set(slot.key, v.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '٫' }) },
            modifier = Modifier
                .width(fieldWidth)
                .focusRequester(requester)
                .onFocusChanged { st ->
                    focused = st.isFocused
                    if (st.isFocused) draft.focused.value = slot.key
                    else if (draft.focused.value == slot.key) draft.focused.value = null
                },
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface, fontWeight = FontWeight.Medium),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(cs.onSurface),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceContainerHighest)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(start = AppSpaceSm, end = AppSpaceMd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("0", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant.copy(alpha = 0.9f))
                        }
                        inner()
                    }
                    Text(currency, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun InlineProfitField(
    entries: List<Pair<String, Double>>,
    currency: String,
    requester: FocusRequester?,
    onSave: (Double) -> Unit,
    onNext: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    val percent = text.toPercentOrNull()
    val enabled = entries.isNotEmpty()

    fun commit(): Boolean {
        if (saved || !enabled || percent == null) return false
        saved = true
        onSave(percent)
        return true
    }

    Row(
        Modifier.fillMaxWidth().padding(start = AppSpaceMd, end = AppSpaceMd, bottom = AppSpace6),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = text,
            onValueChange = { v -> text = v.filter { c -> c.isDigit() || c == '.' || c == ',' || c == '٫' } },
            modifier = Modifier
                .width(120.dp)
                .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
                .onFocusChanged { st -> if (!st.isFocused) commit() },
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface, fontWeight = FontWeight.Medium),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = {
                commit()
                onNext()
            }),
            cursorBrush = SolidColor(cs.onSurface),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceContainerHighest)
                        .padding(horizontal = AppSpaceMd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (text.isEmpty()) {
                            Text("نسبة الربح", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant.copy(alpha = 0.8f))
                        }
                        inner()
                    }
                    Text("%", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                }
            }
        )
        Spacer(Modifier.width(AppSpaceMd))
        val hint = when {
            entries.isEmpty() -> "أدخل السعر أولاً"
            percent != null -> "سعر البيع: " + entries.joinToString(" • ") { (label, price) ->
                val value = Formatters.number(price + price * percent / 100.0)
                if (label.isEmpty()) value else "$label $value"
            } + " $currency"
            else -> "اكتب النسبة ثم اضغط التالي"
        }
        Text(
            hint,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (percent != null && entries.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
            color = if (percent != null && entries.isNotEmpty()) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun String.toPriceOrNull(): Double? {
    val cleaned = buildString {
        for (c in this@toPriceOrNull) {
            when (c) {
                in '٠'..'٩' -> append('0' + (c - '٠'))
                in '۰'..'۹' -> append('0' + (c - '۰'))
                '٫' -> append('.')
                ',', '٬', ' ' -> Unit
                else -> append(c)
            }
        }
    }
    val v = cleaned.toDoubleOrNull() ?: return null
    return if (v.isFinite() && v >= 0.0) v else null
}

internal fun Double.toEditText(): String =
    if (this == this.toLong().toDouble()) this.toLong().toString()
    else java.math.BigDecimal(this).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
