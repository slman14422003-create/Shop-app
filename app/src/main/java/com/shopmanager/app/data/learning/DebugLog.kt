package com.shopmanager.app.data.learning

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** سجل تشخيص صغير في الذاكرة (آخر 80 سطراً) يُعرض داخل التطبيق. */
object DebugLog {
    private const val MAX = 80
    private val lines = ArrayDeque<String>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized
    fun add(msg: String) {
        lines.addLast("${fmt.format(Date())}  $msg")
        while (lines.size > MAX) lines.removeFirst()
    }

    @Synchronized
    fun dump(): String = if (lines.isEmpty()) "(لا يوجد سجل بعد)" else lines.joinToString("\n")
}
