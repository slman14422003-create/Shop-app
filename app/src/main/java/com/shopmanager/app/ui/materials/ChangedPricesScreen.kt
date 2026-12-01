package com.shopmanager.app.ui.materials

import com.shopmanager.app.ui.common.AppTopBar
import com.shopmanager.app.ui.common.AppTopBarBackButton
import com.shopmanager.app.ui.common.AppTopBarIconButton
import com.shopmanager.app.ui.common.TopBarAction
import com.shopmanager.app.ui.common.rememberAppTopBarScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shopmanager.app.data.materials.PriceChange
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.AppPillButton
import com.shopmanager.app.ui.common.AppPillChip
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppScreenPadding
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.AppSpace2
import com.shopmanager.app.ui.common.AppSpaceMd
import com.shopmanager.app.ui.common.AppSpaceSm
import com.shopmanager.app.ui.common.AppSpaceXs
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.LocalFloatingBottomNavHeight
import com.shopmanager.app.ui.common.ShareFormatDialog
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.theme.LocalSemanticColors
import kotlin.math.abs

internal data class ChangedPriceItem(
    val name: String,
    val oldPrice: Double,
    val newPrice: Double,
    val percent: Double,
    val at: Long
) {
    val delta: Double get() = newPrice - oldPrice
    val sellPrice: Double get() = newPrice * (1.0 + percent / 100.0)
}

internal const val CHANGED_WINDOW_MS = 2L * 86_400_000L

private const val CHANGED_PREFS = "shop_changed_prices_view"
private const val CHANGED_CLEARED_KEY = "cleared_at"

private fun readClearedAt(context: android.content.Context): Long =
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, android.content.Context.MODE_PRIVATE).getLong(CHANGED_CLEARED_KEY, 0L)

private fun writeClearedAt(context: android.content.Context, at: Long) {
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, android.content.Context.MODE_PRIVATE).edit().putLong(CHANGED_CLEARED_KEY, at).apply()
}

/** مواد تغيّر سعرها خلال آخر يومين ولها نسبة ربح محفوظة، الأحدث أولاً. العرض فقط: لا يُحذف شيء من البيانات. */
internal fun buildChangedPriceItems(
    history: Map<String, List<PriceChange>>,
    percents: Map<String, Double>,
    now: Long,
    clearedAt: Long = 0L
): List<ChangedPriceItem> =
    history.mapNotNull { (name, list) ->
        val key = name.trim()
        val last = list.firstOrNull()
        val percent = percents[key]
        val old = last?.oldPrice
        if (percent == null || last == null || old == null || old == last.newPrice) null
        else if (now - last.at !in 0..CHANGED_WINDOW_MS || last.at <= clearedAt) null
        else ChangedPriceItem(key, old, last.newPrice, percent, last.at)
    }.sortedByDescending { it.at }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChangedPricesOverlay(
    history: Map<String, List<PriceChange>>,
    percents: Map<String, Double>,
    prices: Map<String, Double>,
    onSetProfit: (String, Double?) -> Unit,
    onBack: () -> Unit,
    onShare: (items: List<ChangedPriceItem>, asPdf: Boolean) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var clearedAt by remember { mutableStateOf(readClearedAt(context)) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var calcTarget by remember { mutableStateOf<ChangedPriceItem?>(null) }
    val items = remember(history, percents, clearedAt) { buildChangedPriceItems(history, percents, System.currentTimeMillis(), clearedAt) }
    val listItems = remember(percents, prices) {
        percents.mapNotNull { (name, pct) ->
            val base = prices[name] ?: prices[name.trim()] ?: return@mapNotNull null
            name to base * (1.0 + pct / 100.0)
        }.sortedBy { it.first }
    }
    val currency = AppSettingsState.currencySymbol
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    val navHeight = LocalFloatingBottomNavHeight.current
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedNames by rememberSaveable { mutableStateOf(setOf<String>()) }
    var showShareDialog by remember { mutableStateOf(false) }
    val bottomClearance = if (selectionMode) navHeight + 96.dp else navHeight + 32.dp
    val selectedCount = selectedNames.size
    val upNames = remember(items) { items.filter { it.delta > 0.0 }.map { it.name }.toSet() }
    val downNames = remember(items) { items.filter { it.delta < 0.0 }.map { it.name }.toSet() }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedNames = emptySet()
    }

    val topBarScroll = rememberAppTopBarScroll()
    Surface(Modifier.fillMaxSize(), color = cs.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().nestedScroll(topBarScroll.connection)) {
                if (selectionMode) {
                    val allSelected = selectedCount == items.size
                    AppTopBar(
                        title = "تم تحديد $selectedCount",
                        scroll = topBarScroll,
                        navigation = {
                            AppTopBarIconButton(Icons.Default.Close, "إغلاق", {
                                selectionMode = false
                                selectedNames = emptySet()
                            })
                        },
                        actions = listOf(
                            TopBarAction(
                                if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                                if (allSelected) "إلغاء التحديد" else "تحديد الكل",
                                { selectedNames = if (allSelected) emptySet() else items.map { it.name }.toSet() }
                            )
                        )
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = AppScreenPadding),
                        horizontalArrangement = Arrangement.spacedBy(AppSpaceSm)
                    ) {
                        AppPillChip(
                            label = "ارتفعت",
                            selected = upNames.isNotEmpty() && selectedNames == upNames,
                            onClick = { selectedNames = upNames },
                            modifier = Modifier.padding(horizontal = AppSpaceXs)
                        )
                        AppPillChip(
                            label = "انخفضت",
                            selected = downNames.isNotEmpty() && selectedNames == downNames,
                            onClick = { selectedNames = downNames },
                            modifier = Modifier.padding(horizontal = AppSpaceXs)
                        )
                    }
                } else {
                    AppTopBar(
                        title = if (tab == 0) "الأسعار المتغيّرة" else "قائمة الأسعار",
                        scroll = topBarScroll,
                        navigation = { AppTopBarBackButton(onBack) },
                        actions = if (tab == 0) {
                            listOf(
                                TopBarAction(Icons.Default.DeleteSweep, "مسح القائمة", {
                                    val now = System.currentTimeMillis()
                                    writeClearedAt(context, now)
                                    clearedAt = now
                                }),
                                TopBarAction(Icons.Rounded.Share, "مشاركة", {
                                    if (items.isNotEmpty()) {
                                        selectedNames = items.map { it.name }.toSet()
                                        selectionMode = true
                                    }
                                })
                            )
                        } else emptyList()
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AppScreenPadding)
                            .padding(bottom = AppSpaceSm)
                            .clip(RoundedCornerShape(50))
                            .background(cs.surfaceContainerHigh)
                            .padding(AppSpaceXs),
                        horizontalArrangement = Arrangement.spacedBy(AppSpaceXs)
                    ) {
                        MaterialsTabButton(
                            label = "الأسعار المتغيّرة",
                            selected = tab == 0,
                            leadingStar = false,
                            starTint = androidx.compose.ui.graphics.Color.Unspecified,
                            onClick = { tab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        MaterialsTabButton(
                            label = "قائمة الأسعار",
                            selected = tab == 1,
                            leadingStar = false,
                            starTint = androidx.compose.ui.graphics.Color.Unspecified,
                            onClick = { tab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (tab == 1 && !selectionMode) {
                    if (listItems.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            EmptyState(icon = Icons.Default.PriceChange, text = "لا توجد مواد لها نسبة ربح")
                        }
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = AppSpace2, bottom = bottomClearance),
                            verticalArrangement = Arrangement.spacedBy(AppGroupGap)
                        ) {
                            itemsIndexed(listItems, key = { _, row -> row.first }, contentType = { _, _ -> "price_list" }) { index, row ->
                                AppRowSurface(shape = groupedRowShape(index, listItems.lastIndex)) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 64.dp)
                                            .padding(horizontal = AppSpaceMd, vertical = AppSpaceSm),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            row.first,
                                            modifier = Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(AppSpaceSm))
                                        Text(
                                            "${Formatters.number(row.second)} $currency",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(icon = Icons.Default.PriceChange, text = "لا توجد أسعار متغيّرة ضمن موادك")
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = AppScreenPadding, end = AppScreenPadding, top = AppSpace2, bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(AppGroupGap)
                    ) {
                        itemsIndexed(items, key = { _, row -> row.name }, contentType = { _, _ -> "changed_price" }) { index, item ->
                            val up = item.delta > 0.0
                            val accent = if (up) semantic.danger else semantic.success
                            val checked = item.name in selectedNames
                            AppRowSurface(shape = groupedRowShape(index, items.lastIndex)) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedNames = if (checked) selectedNames - item.name else selectedNames + item.name
                                                } else {
                                                    calcTarget = item
                                                }
                                            },
                                            onLongClick = {
                                                if (!selectionMode) {
                                                    selectionMode = true
                                                    selectedNames = setOf(item.name)
                                                }
                                            }
                                        )
                                        .heightIn(min = 72.dp)
                                        .padding(horizontal = AppSpaceMd, vertical = AppSpaceSm),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (selectionMode) {
                                        Checkbox(checked = checked, onCheckedChange = null)
                                        Spacer(Modifier.width(AppSpaceMd))
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpaceXs)) {
                                        Text(
                                            item.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(Formatters.number(item.oldPrice), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                            Spacer(Modifier.width(AppSpaceXs))
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(AppSpaceXs))
                                            Text(Formatters.number(item.newPrice), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text(
                                            "${Formatters.number(item.newPrice)} + ${Formatters.number(item.percent)}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cs.onSurfaceVariant
                                        )
                                        Text(
                                            "سعر البيع الجديد: ${Formatters.number(item.sellPrice)} $currency",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    Spacer(Modifier.width(AppSpaceSm))
                                    Row(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent.copy(alpha = 0.14f))
                                            .padding(horizontal = AppSpaceSm, vertical = AppSpaceXs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (up) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(AppSpaceXs))
                                        Text(Formatters.number(abs(item.delta)), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (selectionMode) {
                AppPillButton(
                    label = "مشاركة ($selectedCount)",
                    onClick = { showShareDialog = true },
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = AppScreenPadding, end = AppScreenPadding, bottom = navHeight + AppSpaceMd)
                )
            }
        }
    }

    calcTarget?.let { t ->
        ProfitCalcSheet(
            name = t.name,
            basePrice = t.newPrice,
            initialPercent = t.percent,
            currency = currency,
            onSave = { onSetProfit(t.name, it) },
            onRemove = { onSetProfit(t.name, null) },
            onDismiss = { calcTarget = null }
        )
    }

    if (showShareDialog) {
        ShareFormatDialog(
            onDismiss = { showShareDialog = false },
            onPickImage = {
                onShare(items.filter { it.name in selectedNames }, false)
                selectionMode = false
                selectedNames = emptySet()
            },
            onPickPdf = {
                onShare(items.filter { it.name in selectedNames }, true)
                selectionMode = false
                selectedNames = emptySet()
            }
        )
    }
}
