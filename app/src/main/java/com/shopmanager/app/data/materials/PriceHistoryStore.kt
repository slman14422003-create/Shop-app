package com.shopmanager.app.data.materials

import androidx.compose.runtime.Immutable

@Immutable
data class PriceChange(val at: Long, val oldPrice: Double?, val newPrice: Double) {
    val delta: Double? get() = oldPrice?.let { newPrice - it }
}

object PriceHistoryStore {

    const val MAX_PER_MATERIAL = 10
    const val RECENT_WINDOW_MS = 7L * 86_400_000L

    fun isRecent(change: PriceChange?, now: Long): Boolean =
        change != null && change.oldPrice != null && change.oldPrice != change.newPrice &&
            now - change.at in 0..RECENT_WINDOW_MS

    /** Returns the new newest-first list, or null when nothing should be recorded. */
    fun next(existing: List<PriceChange>, oldPrice: Double?, newPrice: Double, at: Long): List<PriceChange>? {
        if (oldPrice == newPrice) return null
        if (existing.firstOrNull()?.newPrice == newPrice) return null
        return (listOf(PriceChange(at, oldPrice, newPrice)) + existing).take(MAX_PER_MATERIAL)
    }

    fun merge(a: List<PriceChange>, b: List<PriceChange>): List<PriceChange> =
        (a + b).distinct().sortedByDescending { it.at }.take(MAX_PER_MATERIAL)
}
