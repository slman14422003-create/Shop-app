package com.shopmanager.app.ui.materials

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.materials.DeletedShortage
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.MaterialCatalogItem
import com.shopmanager.app.data.materials.PriceChange
import com.shopmanager.app.data.materials.PriceHistoryStore
import com.shopmanager.app.data.materials.linePrice
import com.shopmanager.app.data.materials.priceOf
import com.shopmanager.app.data.materials.quantityLabel
import com.shopmanager.app.data.performance.MotionSpecs
import com.shopmanager.app.ui.common.AppCard
import com.shopmanager.app.ui.common.AppFootnote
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
import kotlin.math.roundToInt

private const val DRAFT_PREFS = "prices_draft"
private const val DRAFT_KEY = "edits"
private const val HISTORY_KEY = "history"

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
        val raw = prefs.getString(DRAFT_KEY, null)
        if (raw != null) {
            try {
                val o = JSONObject(raw)
                o.keys().forEach { k -> fields[k] = mutableStateOf<String?>(o.optString(k)) }
            } catch (_: Exception) {
            }
        }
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
        prefs.edit().putString(DRAFT_KEY, raw).apply()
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

@Composable
internal fun PricesList(
    catalogItems: List<MaterialCatalogItem>,
    materials: List<Material>,
    prices: Map<String, Double>,
    draft: PricesDraft,
    history: Map<String, List<PriceChange>>,
    search: String,
    profitPercents: Map<String, Double> = emptyMap(),
    onSetProfit: (String, Double?) -> Unit = { _, _ -> },
    deletedShortages: Map<String, DeletedShortage> = emptyMap(),
    onDismissDeleted: (String) -> Unit = {}
) {
    var subTab by rememberSaveable { mutableStateOf(1) }
    var mask by rememberSaveable { mutableStateOf(0) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var calcTarget by remember { mutableStateOf<String?>(null) }
    var showBatch by remember { mutableStateOf(false) }

    val currency = AppSettingsState.currencySymbol
    val searching = search.isNotBlank()
    val now = remember(history) { System.currentTimeMillis() }
    val shortageByName = remember(materials) { materials.groupBy { it.name.trim() } }
    val ghostNow = remember(deletedShortages, materials, prices) { System.currentTimeMillis() }
    val ghosts = remember(deletedShortages, shortageByName, prices, ghostNow) {
        deletedShortages.values.filter { d ->
            !shortageByName.containsKey(d.name.trim()) && !d.isExpired(ghostNow) && prices.priceOf(d.name) != null
        }
    }
    val ghostByName = remember(ghosts) { ghosts.associateBy { it.name.trim() } }
    val missing = remember(materials, catalogItems, ghosts) {
        val catalogByName = catalogItems.associateBy { it.name.trim() }
        val live = materials
            .distinctBy { it.name.trim() }
            .map { m -> catalogByName[m.name.trim()] ?: MaterialCatalogItem(id = m.name, name = m.name) }
        val liveNames = live.map { it.name.trim() }.toSet()
        live + ghosts.filter { it.name.trim() !in liveNames }
            .map { g -> MaterialCatalogItem(id = "del_" + g.name, name = g.name) }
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
    val inlineProfit = subTab == 1 && mask and F_NOPERCENT != 0
    val pctRequesters = remember { HashMap<String, FocusRequester>() }
    val requesterFor: (String) -> FocusRequester = { n -> pctRequesters.getOrPut(n.trim()) { FocusRequester() } }

    calcTarget?.let { target ->
        val base = draft.effective(target, prices)
        ProfitCalcSheet(
            name = target,
            basePrice = base,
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
            PricesSubTabs(
                selected = subTab,
                onSelect = { subTab = it },
                modifier = Modifier.padding(start = AppScreenPadding, end = AppScreenPadding, bottom = AppSpaceSm)
            )
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = AppScreenPadding,
                    end = AppScreenPadding,
                    top = AppSpace2,
                    bottom = bottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(AppGroupGap)
            ) {
                if (source.isNotEmpty()) {
                    item(key = "summary") {
                        PricesSummaryCard(
                            draft = draft,
                            catalogItems = catalogItems,
                            materials = materials,
                            prices = prices,
                            currency = currency,
                            modifier = Modifier.padding(bottom = AppSpaceSm)
                        )
                    }
                    item(key = "filters") {
                        PricesFilterBar(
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
                            },
                            modifier = Modifier.padding(bottom = AppSpaceSm)
                        )
                    }
                    item(key = "priceHint") {
                        AppFootnote(
                            "السعر المكتوب هو سعر الكيلو، ويُضرب تلقائياً بوزن المادة في قائمة النواقص (نص كيلو، ربع كيلو، لوقية…)",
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
                        item(key = "title_" + section.key) {
                            AppSectionTitle(
                                text = section.title,
                                modifier = Modifier.padding(top = if (index == 0) 0.dp else 10.dp, bottom = AppSpace2)
                            )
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
                        ghostByName = ghostByName,
                        ghostNow = ghostNow,
                        onDismissGhost = onDismissDeleted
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
private fun PricesSubTabs(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .padding(AppSpaceXs),
        horizontalArrangement = Arrangement.spacedBy(AppSpaceXs)
    ) {
        MaterialsTabButton(
            label = "الناقصة",
            selected = selected == 0,
            leadingStar = false,
            starTint = Color.Unspecified,
            onClick = { onSelect(0) },
            modifier = Modifier.weight(1f)
        )
        MaterialsTabButton(
            label = "كل الأسعار",
            selected = selected == 1,
            leadingStar = false,
            starTint = Color.Unspecified,
            onClick = { onSelect(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PricesSummaryCard(
    draft: PricesDraft,
    catalogItems: List<MaterialCatalogItem>,
    materials: List<Material>,
    prices: Map<String, Double>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    val stats by remember(catalogItems, materials, prices) {
        derivedStateOf {
            var priced = 0
            for (c in catalogItems) if (draft.effective(c.name, prices) != null) priced++
            var value = 0.0
            for (m in materials) value += m.linePrice(draft.effective(m.name, prices)) ?: 0.0
            PricesStats(priced, catalogItems.size, value)
        }
    }
    val target = if (stats.total == 0) 0f else stats.priced.toFloat() / stats.total
    val fraction by animateFloatAsState(target, MotionSpecs.contentTween<Float>(), label = "pricesProgress")
    val fill by animateColorAsState(
        if (stats.total > 0 && stats.priced == stats.total) semantic.success else cs.onSurface,
        MotionSpecs.contentTween<Color>(),
        label = "pricesProgressColor"
    )
    AppCard(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(AppSpaceLg)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text("المسعّر", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Formatters.number(stats.priced.toDouble()),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(AppSpaceXs))
                        Text(
                            "من ${Formatters.number(stats.total.toDouble())}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("قيمة النواقص", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(
                        "${Formatters.number(stats.value)} $currency",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(AppSpace10))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHighest)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(fill)
                )
            }
            Spacer(Modifier.height(AppSpaceXs))
            Text(
                "${(fraction * 100).roundToInt()}% مسعّرة",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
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
private fun PricesFilterBar(
    mask: Int,
    counts: List<Int>,
    selecting: Boolean,
    onToggleMask: (Int) -> Unit,
    onToggleSelecting: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpaceSm)
    ) {
        item(key = "select") {
            PriceChip(
                label = if (selecting) "إنهاء التحديد" else "تحديد",
                count = null,
                selected = selecting,
                icon = if (selecting) Icons.Default.Close else Icons.Default.Checklist,
                onClick = onToggleSelecting
            )
        }
        items(filterDefs.size, key = { filterDefs[it].first }) { i ->
            val (bit, label) = filterDefs[i]
            PriceChip(
                label = label,
                count = counts[i],
                selected = mask and bit != 0,
                icon = null,
                onClick = { onToggleMask(bit) }
            )
        }
    }
}

@Composable
private fun PriceChip(
    label: String,
    count: Int?,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) cs.onSurface else cs.surfaceContainerHigh,
        MotionSpecs.contentTween<Color>(),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        if (selected) cs.surface else cs.onSurface,
        MotionSpecs.contentTween<Color>(),
        label = "chipFg"
    )
    Row(
        Modifier
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 38.dp)
            .padding(horizontal = AppSpaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(AppSpaceXs))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, color = fg, maxLines = 1)
        if (count != null) {
            Spacer(Modifier.width(AppSpaceXs))
            Text(
                Formatters.number(count.toDouble()),
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.7f)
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
    ghostByName: Map<String, DeletedShortage> = emptyMap(),
    ghostNow: Long = 0L,
    onDismissGhost: (String) -> Unit = {}
) {
    val list = section.items
    itemsIndexed(list, key = { _, c -> section.key + c.id }, contentType = { _, _ -> "priceRow" }) { rowIndex, item ->
        val focusManager = LocalFocusManager.current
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
                shortageRows = if (section.showShortage) shortageByName[item.name.trim()].orEmpty() else emptyList(),
                selecting = selecting,
                onCalc = { onCalc(item.name) },
                inlineProfit = inlineProfit,
                onSaveProfit = { onSetProfit(item.name, it) },
                pctRequester = if (inlineProfit) requesterFor(item.name) else null,
                onPctNext = {
                    val nextName = visibleNames.getOrNull(visibleNames.indexOf(item.name.trim()) + 1)
                    val moved = nextName != null && runCatching { requesterFor(nextName).requestFocus() }.isSuccess
                    if (!moved) focusManager.clearFocus()
                },
                ghost = if (item.id.startsWith("del_")) ghostByName[item.name.trim()] else null,
                ghostNow = ghostNow,
                onDismissGhost = { onDismissGhost(item.name) }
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
    inlineProfit: Boolean = false,
    onSaveProfit: (Double) -> Unit = {},
    pctRequester: FocusRequester? = null,
    onPctNext: () -> Unit = {},
    ghost: DeletedShortage? = null,
    ghostNow: Long = 0L,
    onDismissGhost: () -> Unit = {}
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

    val reference: Double? = when {
        dirty -> savedPrice
        lastChange != null && lastChange.newPrice == savedPrice && PriceHistoryStore.isRecent(lastChange, now) -> lastChange.oldPrice
        else -> null
    }
    val delta: Double? = if (effective != null && reference != null && effective != reference) effective - reference else null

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

    val extra = (if (delta != null) 20 else 0) + (if (dirty) 28 else 0)
    val collapsed = (text.length.coerceIn(3, 9) * 9 + 62 + extra).dp.coerceIn(96.dp, 168.dp)
    val expanded = (176 + extra).dp
    val fieldWidth by animateDpAsState(
        if (focused) expanded else collapsed,
        MotionSpecs.contentTween<Dp>(),
        label = "priceFieldWidth"
    )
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
            } else {
                AppIconCircle(
                    color = if (hasPrice) avatarColor else avatarColor.copy(alpha = 0.35f),
                    size = 36.dp
                ) {
                    Icon(
                        Icons.Default.Sell,
                        contentDescription = null,
                        tint = if (hasPrice) Color.White else avatarColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Spacer(Modifier.width(AppSpace10))
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (ghost != null) {
                    val status = if (ghost.pinned) "محذوفة من النواقص · السعر ثابت"
                    else "محذوفة من النواقص · تُزال بعد ${Math.ceil(ghost.msLeft(ghostNow) / 3_600_000.0).toInt().coerceAtLeast(1)} ساعة"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            status,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(AppSpaceSm))
                        Text(
                            "إزالة",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.error,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onDismissGhost)
                                .padding(horizontal = AppSpaceSm, vertical = 2.dp)
                        )
                    }
                }
                if (shortageRows.isNotEmpty()) {
                    val qty = shortageRows.joinToString(" + ") { it.quantityLabel() }
                    val total = if (effective == null) null
                    else shortageRows.sumOf { it.linePrice(effective) ?: 0.0 }
                    Text(
                        if (total == null) "$qty — بدون سعر" else "$qty = ${Formatters.number(total)} $currency",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(AppSpaceSm))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(cs.surfaceContainerHighest)
                    .clickable(role = Role.Button, onClick = onCalc),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Calculate, contentDescription = "حاسبة الربح", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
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
                        AnimatedVisibility(visible = delta != null, enter = hEnter(), exit = hExit()) {
                            val up = (delta ?: 0.0) > 0.0
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (up) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = if (up) "ارتفع" else "انخفض",
                                    tint = if (up) semantic.danger else semantic.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(AppSpaceXs))
                            }
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) {
                                Text("0", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant.copy(alpha = 0.9f))
                            }
                            inner()
                        }
                        AnimatedVisibility(visible = dirty, enter = hEnter(), exit = hExit()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { draft.set(key, null) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = "تراجع", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(AppSpaceXs))
                            }
                        }
                        Text(currency, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            )
        }
        if (inlineProfit) {
            InlineProfitField(
                basePrice = effective,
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
private fun InlineProfitField(
    basePrice: Double?,
    currency: String,
    requester: FocusRequester?,
    onSave: (Double) -> Unit,
    onNext: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    val percent = text.toPercentOrNull()
    val enabled = basePrice != null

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
            basePrice == null -> "أدخل السعر أولاً"
            percent != null -> "سعر البيع: ${Formatters.number(basePrice + basePrice * percent / 100.0)} $currency"
            else -> "اكتب النسبة ثم اضغط التالي"
        }
        Text(
            hint,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (percent != null && basePrice != null) FontWeight.SemiBold else FontWeight.Normal,
            color = if (percent != null && basePrice != null) cs.onSurface else cs.onSurfaceVariant,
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
