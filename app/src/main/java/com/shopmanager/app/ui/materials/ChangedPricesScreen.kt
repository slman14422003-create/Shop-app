package com.shopmanager.app.ui.materials

import android.content.Context
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.text.style.TextAlign
import java.util.Calendar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.shopmanager.app.data.materials.PriceChange
import com.shopmanager.app.ui.common.AppRowSurface
import com.shopmanager.app.ui.common.AppSectionTitle
import com.shopmanager.app.ui.common.AppSpaceMd
import com.shopmanager.app.ui.common.AppSpaceSm
import com.shopmanager.app.ui.common.AppSpaceXs
import com.shopmanager.app.ui.common.AppGroupGap
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.Text
import com.shopmanager.app.ui.common.groupedRowShape
import com.shopmanager.app.ui.theme.LocalSemanticColors
import com.shopmanager.app.util.DateFormats
import java.util.Date
import java.util.Locale

/** آخر تغيير فعلي لسعر مادة (السعر القديم ≠ الجديد). */
internal data class ChangedPriceItem(
    val name: String,
    val oldPrice: Double,
    val newPrice: Double,
    val at: Long
) {
    val delta: Double get() = newPrice - oldPrice
}


private const val CHANGED_PREFS = "shop_changed_prices_view"
private const val CHANGED_CLEARED_KEY = "cleared_at"

private fun readClearedAt(context: Context): Long =
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, Context.MODE_PRIVATE).getLong(CHANGED_CLEARED_KEY, 0L)

private fun writeClearedAt(context: Context, at: Long) {
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, Context.MODE_PRIVATE)
        .edit().putLong(CHANGED_CLEARED_KEY, at).apply()
}

internal fun buildChangedPriceItems(
    history: Map<String, List<PriceChange>>,
    validNames: Set<String>,
    clearedAt: Long = 0L
): List<ChangedPriceItem> =
    history.flatMap { (name, list) ->
        val key = name.trim()
        if (key !in validNames) emptyList()
        else list.mapNotNull { c ->
            val old = c.oldPrice ?: return@mapNotNull null
            if (old == c.newPrice || c.at <= clearedAt) null
            else ChangedPriceItem(key, old, c.newPrice, c.at)
        }
    }.sortedByDescending { it.at }

internal fun startOfDay(time: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

internal fun countChangedToday(items: List<ChangedPriceItem>): Int {
    val today = startOfDay(System.currentTimeMillis())
    return items.count { it.at >= today }
}

private const val DAY_MS = 86_400_000L

private val ARABIC_WEEKDAYS = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")

private fun arabicDayLabel(day: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = day }
    val name = ARABIC_WEEKDAYS[c.get(Calendar.DAY_OF_WEEK) - 1]
    return "$name ${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}"
}

internal fun LazyListScope.changedPricesByDay(
    items: List<ChangedPriceItem>,
    currency: String,
    expanded: SnapshotStateMap<Long, Boolean>,
    onClear: () -> Unit
) {
    val today = startOfDay(System.currentTimeMillis())
    val days = items.groupBy { startOfDay(it.at) }.toSortedMap(compareByDescending<Long> { it })
    if (items.isNotEmpty()) {
        item(key = "changed_head") {
            AppSectionTitle(
                text = "الأسعار التي تغيّرت (${items.size})",
                modifier = Modifier.padding(bottom = AppSpaceXs),
                trailing = {
                    Text(
                        "مسح",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onClear)
                            .padding(horizontal = AppSpaceSm, vertical = AppSpaceXs)
                    )
                }
            )
        }
    }
    if (!days.containsKey(today)) {
        item(key = "changed_empty") {
            Text(
                "لا يوجد شيء متغير حالياً",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = AppSpaceMd),
                textAlign = TextAlign.Center
            )
        }
    }
    days.forEach { (day, list) ->
        val open = expanded[day] ?: (day == today)
        item(key = "changed_day_$day") {
            ChangedDayHeader(
                day = day,
                today = today,
                count = list.size,
                open = open,
                onToggle = { expanded[day] = !open }
            )
        }
        if (open) {
            itemsIndexed(list, key = { _, c -> "changed_${day}_${c.name}_${c.at}" }) { i, item ->
                ChangedPriceRow(item, currency, groupedRowShape(i, list.lastIndex))
            }
        }
    }
}

@Composable
private fun ChangedDayHeader(day: Long, today: Long, count: Int, open: Boolean, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val label = when (day) {
        today -> "اليوم"
        today - DAY_MS -> "أمس"
        else -> remember(day) { arabicDayLabel(day) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(vertical = AppSpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$label ($count)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Icon(
            if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun ChangedPriceRow(item: ChangedPriceItem, currency: String, shape: androidx.compose.ui.graphics.Shape) {
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    val up = item.delta > 0.0
    val tint = if (up) semantic.danger else semantic.success
    val fmt = remember { DateFormats.get("h:mm a", Locale.getDefault()) }
    AppRowSurface(shape = shape) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = AppSpaceMd, vertical = AppSpaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    fmt.format(Date(item.at)),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(AppSpaceSm))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${Formatters.number(item.oldPrice)} ← ${Formatters.number(item.newPrice)} $currency",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    (if (up) "+" else "−") + Formatters.number(kotlin.math.abs(item.delta)),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
            }
        }
    }
}

/** حالة «مسح» المحفوظة محلياً (وقت آخر مسح). */
@Composable
internal fun rememberChangedClearedAt(): Pair<Long, (Long) -> Unit> {
    val ctx = LocalContext.current
    var at by remember { mutableLongStateOf(readClearedAt(ctx)) }
    return at to { v: Long -> writeClearedAt(ctx, v); at = v }
}
