package com.shopmanager.app.data.debts

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.shopmanager.app.data.FirebaseModule
import com.shopmanager.app.data.history.WriteErrorLog
import com.shopmanager.app.data.retryOnError
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * سجل عمليات الديون — يتزامن عبر Firestore (مجموعة "debt_activity") بين كل الأجهزة.
 * كل جهاز يكتب عملياته هو فقط، والجميع يقرأ نفس القائمة لحظياً؛ والكتابة تعمل
 * بدون إنترنت أيضاً (تُرسَل عند عودة الاتصال). [Entry.remote] = العملية من جهاز آخر.
 *
 * تحسينات الثبات:
 *  - معرّف الجهاز مربوط بـ ANDROID_ID: جهاز مستعاد من نسخة Google/نقل جهاز لا يرث
 *    معرّف الجهاز القديم (كان يجعل جهازين يظنان أنهما نفس الجهاز).
 *  - حقل device = "المعرّف|اسم الجهاز" فيظهر اسم الجهاز في السجل (لا يحتاج تعديل
 *    القواعد: الحقل نص ≤ 100 حرف). الإدخالات القديمة (معرّف فقط) تبقى مفهومة.
 *  - حقل ts = وقت الخادم (FieldValue.serverTimestamp): الوقت المعروض والترتيب
 *    يعتمدان عليه، فلا تُخربط ساعة جهاز مضبوطة غلط الترتيب. createdAt يبقى
 *    كاحتياط للإدخالات القديمة ولاستعلام الترتيب/الحد.
 *  - فشل الكتابة (رفض القواعد) يُسجَّل في Logcat بدل أن يُبلَع بصمت.
 */
object DebtActivityLog {

    enum class Kind { ADDED, NEW_CUSTOMER, PAID, PAID_ALL, EDITED, DELETED, DELETED_CUSTOMER, UNDO, SCHEDULE }

    data class Entry(
        val id: String,
        val time: Long,
        val kind: Kind,
        val person: String,
        val amount: Double,
        val remote: Boolean,
        val deviceName: String = "",
        val note: String = ""
    )

    const val COLLECTION = "debt_activity"
    private const val TAG = "DebtActivityLog"
    private const val PREFS = "shop_manager_debt_activity"
    private const val KEY_DEVICE = "device_id"
    private const val KEY_BIND = "device_bind"
    private const val SEP = '|'
    private const val MAX_SHOWN = 500L
    private const val MAX_AMOUNT = 1_000_000_000_000.0
    private const val BROKEN_ANDROID_ID = "9774d56d682e549c"

    /** بصمة الجهاز الفعلي. إن لم يتوفر ANDROID_ID موثوق نستعمل قيمة ثابتة (لا إعادة توليد). */
    private fun bindingOf(context: Context): String {
        val id = runCatching {
            Settings.Secure.getString(context.applicationContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()
        return if (id.isNullOrBlank() || id == BROKEN_ANDROID_ID) "none" else id
    }

    @Synchronized
    private fun deviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val bind = bindingOf(context)
        val saved = prefs.getString(KEY_DEVICE, null)
        if (saved != null && prefs.getString(KEY_BIND, null) == bind) return saved
        // أول تشغيل، أو معرّف قديم بلا ربط (قد يكون منسوخاً من جهاز آخر)، أو الجهاز تغيّر.
        val fresh = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE, fresh).putString(KEY_BIND, bind).apply()
        return fresh
    }

    private fun deviceLabel(): String {
        val maker = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val raw = when {
            model.isEmpty() -> maker
            maker.isEmpty() || model.startsWith(maker, ignoreCase = true) -> model
            else -> "$maker $model"
        }
        return raw.filter { it != SEP && !it.isISOControl() }.take(40).trim()
    }

    /** القيمة المكتوبة في حقل device: "uuid|اسم" (≤ 77 حرفاً). */
    private fun deviceField(context: Context): String = deviceId(context) + SEP + deviceLabel()

    fun log(context: Context, kind: Kind, person: String, amount: Double = 0.0, note: String = "") {
        runCatching {
            FirebaseModule.init(context)
            val safeAmount = if (amount.isFinite()) amount.coerceIn(-MAX_AMOUNT, MAX_AMOUNT) else 0.0
            val data = hashMapOf<String, Any>(
                "kind" to kind.name,
                "person" to person.take(200),
                "amount" to safeAmount,
                "device" to deviceField(context),
                "createdAt" to System.currentTimeMillis(),
                "ts" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) data["note"] = note.trim().take(2000)
            FirebaseModule.debtsDb.collection(COLLECTION).add(data)
                .addOnFailureListener {
                    Log.w(TAG, "تعذّر تسجيل العملية ${kind.name} في debt_activity", it)
                    WriteErrorLog.record("سجل الديون", "تسجيل عملية ${kind.name}", it, context)
                }
        }.onFailure {
            Log.w(TAG, "تعذّر تجهيز تسجيل العملية ${kind.name}", it)
            WriteErrorLog.record("سجل الديون", "تجهيز عملية ${kind.name}", it, context)
        }
    }

    private fun DocumentSnapshot.toEntry(me: String): Entry? {
        val kind = runCatching { Kind.valueOf(getString("kind") ?: "") }.getOrNull() ?: return null
        val rawDevice = getString("device")
        val remoteId = rawDevice?.substringBefore(SEP)
        val name = rawDevice?.substringAfter(SEP, "")?.trim().orEmpty()
        val serverMs = getTimestamp("ts", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        return Entry(
            id = id,
            time = serverMs ?: getLong("createdAt") ?: 0L,
            kind = kind,
            person = getString("person") ?: "",
            amount = getDouble("amount") ?: 0.0,
            remote = remoteId != null && remoteId != me,
            deviceName = name,
            note = getString("note") ?: ""
        )
    }

    /** آخر قائمة وصلت في هذه الجلسة؛ تُستخدم كقيمة أولية لشاشة العميل كي لا تبدأ فارغة ثم تقفز. */
    @Volatile private var lastList: List<Entry>? = null
    fun lastKnown(): List<Entry> = lastList ?: emptyList()

    /** الأحدث أولاً، لحظي. يُغلق بخطأ إن رُفضت القراءة (مثلاً القواعد غير منشورة). */
    fun listen(context: Context): Flow<List<Entry>> = callbackFlow {
        FirebaseModule.init(context)
        val me = deviceId(context)
        val registration = FirebaseModule.debtsDb.collection(COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(MAX_SHOWN)
            .addSnapshotListener(FirebaseModule.snapshotExecutor) { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toEntry(me) }
                    ?.sortedByDescending { it.time }
                    ?: emptyList()
                lastList = list
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    /**
     * مثل [listen] لكن لا يموت عند خطأ عابر: يعيد الاشتراك تلقائياً (2ث ثم 4ث ... حتى 30ث).
     * هكذا لا يبقى سجل الدفعات في صفحة العميل أو الرئيسية فارغاً للأبد بعد أول خطأ.
     */
    fun listenRetrying(context: Context, onError: (Throwable) -> Unit = {}): Flow<List<Entry>> =
        listen(context).retryOnError(onError)

    /** يمسح السجل لكل الأجهزة. */
    suspend fun clear(context: Context) {
        FirebaseModule.init(context)
        val db = FirebaseModule.debtsDb
        while (true) {
            val docs = db.collection(COLLECTION).limit(400).get().await().documents
            if (docs.isEmpty()) break
            val batch = db.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }
}
