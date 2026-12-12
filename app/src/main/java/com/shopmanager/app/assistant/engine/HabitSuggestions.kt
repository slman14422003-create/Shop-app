package com.shopmanager.app.assistant.engine

/** اقتراح "مواد تُجلب بانتظام وقرّب موعدها": الأسماء والتنبيهات والأولوية في ترتيب اقتراحات الرئيسية. */
class RecurringCandidate(val names: List<String>, val alerts: List<RecurringAlert>, val priority: Double)

/** نصوص واقتراحات مبنية على عادات الشراء. نقي بلا أندرويد. لا علاقة له بالديون إطلاقاً. */
object HabitSuggestions {

    /** يوم، يومين، 3-10 أيام، 11 يوم فما فوق. */
    fun daysText(n: Int): String = when {
        n == 1 -> "يوم"
        n == 2 -> "يومين"
        n in 3..10 -> "$n أيام"
        else -> "$n يوم"
    }

    /** مثال: "بتجيب سكر كل 12 يوم، آخر مرة قبل 11 يوم". */
    fun recurringText(a: RecurringAlert): String {
        val since = if (a.daysSince <= 0) "اليوم" else "قبل ${daysText(a.daysSince)}"
        return "بتجيب ${a.name} كل ${daysText(maxOf(a.avgDays, 1))}، آخر مرة $since"
    }

    /** أولوية 2.9 + 0.2 × عدد المواد (حتى 3). null إن لم يوجد تنبيه. */
    fun candidate(alerts: List<RecurringAlert>, max: Int = 3): RecurringCandidate? {
        val picked = alerts
            .filter { it.name.isNotBlank() }
            .distinctBy { ArabicText.normalize(it.name.trim()) }
            .take(max.coerceAtLeast(1))
        if (picked.isEmpty()) return null
        return RecurringCandidate(picked.map { it.name }, picked, 2.9 + 0.2 * minOf(picked.size, 3))
    }

    /** الأمر الذي يرسله زر الاقتراح للمساعد. */
    fun addToShortagesCommand(names: List<String>): String = "ضيف ${names.joinToString(" و")} للنواقص"
}
