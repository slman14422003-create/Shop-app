package com.shopmanager.app.ui.materials

import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.shopmanager.app.data.materials.PriceChange

internal data class ChangedPriceItem(
    val name: String,
    val oldPrice: Double,
    val newPrice: Double,
    val percent: Double,
    val at: Long
) {
    val delta: Double get() = newPrice - oldPrice
}

internal const val CHANGED_WINDOW_MS = 2L * 86_400_000L

private const val CHANGED_PREFS = "shop_changed_prices_view"
private const val CHANGED_CLEARED_KEY = "cleared_at"

private fun readClearedAt(context: android.content.Context): Long =
    context.applicationContext.getSharedPreferences(CHANGED_PREFS, android.content.Context.MODE_PRIVATE).getLong(CHANGED_CLEARED_KEY, 0L)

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

