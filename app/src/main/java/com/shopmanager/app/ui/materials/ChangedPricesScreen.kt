package com.shopmanager.app.ui.materials

import android.content.Context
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

/** أقصى عدد يظهر قبل «عرض الكل». */
internal const val CHANGED_PREVIEW_COUNT = 5

private const val CHANGED_PREFS = "shop_changed_prices_view"
private const val CHANGED_CLEARED_KEY = "cleared_at"

private fun readClearedAt(context: Context): Long =
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, Context.MODE_PRIVATE).getLong(CHANGED_CLEARED_KEY, 0L)

private fun writeClearedAt(context: Context, at: Long) {
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, Context.MODE_PRIVATE)
        .edit().putLong(CHANGED_CLEARED_KEY, at).apply()
}

/**
 * كل مادة غيّرت سعرها فعلياً (آخر تغيير لكل مادة)، الأحدث أولاً.
 * العرض فقط: لا يُحذف شيء من البيانات؛ [clearedAt] يخفي ما قبله.
 */
internal fun buildChangedPriceItems(
    history: Map<String, List<PriceChange>>,
    validNames: Set<String>,
    clearedAt: Long = 0L
): List<ChangedPriceItem> =
    history.mapNotNull { (name, list) ->
        val key = name.trim()
        val last = list.firstOrNull() ?: return@mapNotNull null
        val old = last.oldPrice ?: return@mapNotNull null
        if (key !in validNames || old == last.newPrice || last.at <= clearedAt) null
        else ChangedPriceItem(key, old, last.newPrice, last.at)
    }.sortedByDescending { it.at }

/**
 * قسم «الأسعار التي تغيّرت» أعلى تبويب «كل الأسعار»: الأحدث أولاً، أول 5 ثم «عرض الكل»،
 * و«مسح» يخفي القائمة الحالية فقط (يظهر أي تغيير لاحق من جديد).
 */
@Composable
internal fun ChangedPricesSection(
    items: List<ChangedPriceItem>,
    currency: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val semantic = LocalSemanticColors.current
    var showAll by rememberSaveable { mutableStateOf(false) }
    val shown = if (showAll) items else items.take(CHANGED_PREVIEW_COUNT)
    val fmt = remember { DateFormats.get("d/M  h:mm a", Locale.getDefault()) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppGroupGap)) {
        AppSectionTitle(
            text = "الأسعار التي تغيّرت (${items.size})",
            modifier = Modifier.padding(bottom = AppSpaceXs),
            trailing = {
                Text(
                    "مسح",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onClear)
                        .padding(horizontal = AppSpaceSm, vertical = AppSpaceXs)
                )
            }
        )
        shown.forEachIndexed { i, item ->
            val up = item.delta > 0.0
            val tint = if (up) semantic.danger else semantic.success
            AppRowSurface(shape = groupedRowShape(i, shown.lastIndex)) {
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
        if (items.size > CHANGED_PREVIEW_COUNT) {
            Text(
                if (showAll) "عرض أقل" else "عرض الكل (${items.size})",
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { showAll = !showAll }
                    .padding(vertical = AppSpaceSm),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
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
