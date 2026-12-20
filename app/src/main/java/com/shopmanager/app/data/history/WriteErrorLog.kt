package com.shopmanager.app.data.history

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * سجل أخطاء الكتابة (محلي على هذا الجهاز) — يظهر في لوحة المسؤول ← "سجل أخطاء الكتابة".
 *
 * يُسجَّل فيه كل فشل كتابة إلى Firestore: رفض القواعد (PERMISSION_DENIED)، انتهاء مهلة الكتابة،
 * كتابة بقيت معلّقة في الطابور ثم رفضها الخادم لاحقاً (كانت تضيع بصمت)، وفشل تسجيل عملية
 * في سجل الديون. آخر [MAX_ENTRIES] خطأ فقط. الإلغاء العادي للكوروتين لا يُسجَّل.
 */
object WriteErrorLog {

    data class Entry(
        val time: Long,
        val source: String,
        val operation: String,
        val code: String,
        val message: String,
        val detail: String = ""
    )

    private const val PREFS = "shop_manager_write_errors"
    private const val KEY = "entries"
    private const val MAX_ENTRIES = 200

    private val lock = Any()
    @Volatile private var appContext: Context? = null

    private val _version = MutableStateFlow(0L)
    /** يزيد مع كل تسجيل/مسح ليتحدّث العرض في لوحة المسؤول فوراً. */
    val version: StateFlow<Long> = _version

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun record(source: String, operation: String, error: Throwable?, context: Context? = null, detail: String = "") {
        if (error is CancellationException && error !is TimeoutCancellationException) return
        val ctx = context?.applicationContext ?: appContext ?: return
        if (appContext == null) appContext = ctx
        runCatching {
            val code = when (error) {
                null -> "—"
                is FirebaseFirestoreException -> error.code.name
                is TimeoutCancellationException -> "TIMEOUT"
                else -> error.javaClass.simpleName
            }
            if (code == "PERMISSION_DENIED") com.shopmanager.app.data.FirebaseModule.onPermissionDenied()
            val fullDetail = listOf(detail, com.shopmanager.app.data.FirebaseModule.authSummary())
                .filter { it.isNotBlank() }.joinToString(" | ").take(400)
            val message = when {
                error is TimeoutCancellationException -> "انتهت مهلة الكتابة"
                else -> (error?.message ?: "").replace('\n', ' ').trim().take(300)
            }
            synchronized(lock) {
                val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val current = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrDefault(JSONArray())
                val items = ArrayList<JSONObject>(current.length() + 1)
                for (i in 0 until current.length()) current.optJSONObject(i)?.let { items.add(it) }
                items.add(
                    JSONObject()
                        .put("t", System.currentTimeMillis())
                        .put("s", source)
                        .put("o", operation)
                        .put("c", code)
                        .put("m", message)
                        .put("d", fullDetail)
                )
                val trimmed = if (items.size > MAX_ENTRIES) items.subList(items.size - MAX_ENTRIES, items.size) else items
                val out = JSONArray()
                trimmed.forEach { out.put(it) }
                prefs.edit().putString(KEY, out.toString()).apply()
            }
            _version.update { it + 1 }
        }
    }

    /** الأحدث أولاً. */
    fun all(context: Context): List<Entry> = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val array = runCatching { JSONArray(prefs.getString(KEY, "[]")) }.getOrDefault(JSONArray())
        val list = ArrayList<Entry>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            list.add(Entry(o.optLong("t"), o.optString("s"), o.optString("o"), o.optString("c"), o.optString("m"), o.optString("d")))
        }
        ArrayList(list.asReversed())
    }

    fun clear(context: Context) {
        synchronized(lock) {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove(KEY).apply()
        }
        _version.update { it + 1 }
    }
}
