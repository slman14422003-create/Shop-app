package com.shopmanager.app.ui.dashboard

import androidx.compose.material.icons.filled.Person
import com.shopmanager.app.data.debts.Debt
import com.shopmanager.app.data.debts.DebtActivityLog
import com.shopmanager.app.data.debts.OverdueRule
import com.shopmanager.app.data.debts.Person
import java.util.Calendar
import kotlin.math.abs

internal const val DAY_MS = 86_400_000L

// ───────────────────────── data helpers (pure, run off the main thread) ─────────────────────────

internal data class OverdueEntry(
    val personId: String,
    val name: String,
    val phone: String,
    val amount: Double,
    val days: Int
)

internal data class WeekTrend(
    val added: List<Double> = List(7) { 0.0 },
    val paid: List<Double> = List(7) { 0.0 }
) {
    val isEmpty: Boolean get() = added.all { it <= 0.0 } && paid.all { it <= 0.0 }
}

internal fun computeOverdue(
    persons: List<Person>,
    debts: List<Debt>,
    overdueDays: Int,
    now: Long
): List<OverdueEntry> =
    OverdueRule.compute(persons, debts, overdueDays, now).map {
        OverdueEntry(personId = it.personId, name = it.name, phone = it.phone, amount = it.amount, days = it.days)
    }

internal fun startOfDay(now: Long): Long = Calendar.getInstance().apply {
    timeInMillis = now
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** Daily totals for the last 7 days (oldest first, today last). */
internal fun computeWeekTrend(entries: List<DebtActivityLog.Entry>, now: Long): WeekTrend {
    val todayStart = startOfDay(now)
    val added = DoubleArray(7)
    val paid = DoubleArray(7)
    for (e in entries) {
        val daysAgo = if (e.time >= todayStart) 0 else ((todayStart - e.time - 1) / DAY_MS).toInt() + 1
        if (daysAgo > 6) continue
        val index = 6 - daysAgo
        when (e.kind) {
            DebtActivityLog.Kind.ADDED, DebtActivityLog.Kind.NEW_CUSTOMER -> added[index] += abs(e.amount)
            DebtActivityLog.Kind.PAID, DebtActivityLog.Kind.PAID_ALL -> paid[index] += abs(e.amount)
            else -> Unit
        }
    }
    return WeekTrend(added.toList(), paid.toList())
}

// ───────────────────────── shared card pieces ─────────────────────────

// ───────────────────────── suggestion stack ─────────────────────────

// ───────────────────────── overdue debts ─────────────────────────

// ───────────────────────── today summary ─────────────────────────

// ───────────────────────── notes & reminders ─────────────────────────

internal data class NoteRow(val id: String, val title: String, val whenLabel: String?)

// ───────────────────────── weekly trend ─────────────────────────

