package com.shopmanager.app.data

import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.tasks.await

object FirebaseDiagnostics {

    data class AuthInfo(
        val hasSession: Boolean,
        val uid: String,
        val anonymous: Boolean,
        val tokenOk: Boolean,
        val tokenAgeMinutes: Long?,
        val detail: String
    )

    data class CollectionProbe(
        val collection: String,
        val label: String,
        val count: Long?,
        val readError: String?,
        val writeState: String
    ) {
        val healthy: Boolean
            get() = readError == null && (writeState == WRITE_OK || writeState == WRITE_READONLY || writeState == WRITE_EMPTY)
    }

    data class Issue(
        val collection: String,
        val docId: String,
        val label: String,
        val problem: String,
        val fix: Map<String, Any>
    )

    const val WRITE_OK = "OK"
    const val WRITE_READONLY = "READONLY"
    const val WRITE_EMPTY = "EMPTY"
    const val WRITE_MISSING_FIELD = "MISSING_FIELD"
    const val WRITE_PENDING = "PENDING"
    const val WRITE_SKIPPED = "SKIPPED"

    private class Target(val collection: String, val label: String, val writeField: String?)

    private val targets = listOf(
        Target("spices_final_v12", "المواد الناقصة", "name"),
        Target("material_prices", "الأسعار", "name"),
        Target("material_unit_prices", "أسعار الكرت والباكج", "name"),
        Target("material_profit_percent", "نسب الربح", null),
        Target("materials_catalog", "كتالوج المواد", "name"),
        Target("deleted_shortage_prices", "الأسعار المحذوفة", null),
        Target("material_price_history", "سجل تغيّر الأسعار", null),
        Target("persons", "العملاء", "name"),
        Target("debts", "قيود الديون", "amount"),
        Target("debt_activity", "سجل عمليات الديون", null),
        Target("important_notes", "الملاحظات", "title"),
        Target("ai_events", "أحداث الذكاء", null),
        Target("app_config", "إعدادات التطبيق", null)
    )

    private class Spec(
        val field: String,
        val text: Boolean,
        val min: Double,
        val max: Double,
        val required: Boolean,
        val fallback: Any
    )

    private val specs: List<Pair<String, List<Spec>>> = listOf(
        "spices_final_v12" to listOf(
            Spec("name", true, 1.0, 200.0, true, "بدون اسم"),
            Spec("quantity", false, 0.0, 10_000_000.0, true, 0.0),
            Spec("unit", true, 0.0, 40.0, false, ""),
            Spec("section", true, 0.0, 100.0, false, "main"),
            Spec("notes", true, 0.0, 2000.0, false, "")
        ),
        "material_prices" to listOf(
            Spec("name", true, 1.0, 200.0, true, "بدون اسم"),
            Spec("price", false, 0.0, 1_000_000_000.0, true, 0.0)
        ),
        "persons" to listOf(
            Spec("name", true, 1.0, 200.0, true, "بدون اسم"),
            Spec("amount", false, -1_000_000_000_000.0, 1_000_000_000_000.0, true, 0.0)
        ),
        "debts" to listOf(
            Spec("amount", false, -1_000_000_000_000.0, 1_000_000_000_000.0, true, 0.0)
        ),
        "important_notes" to listOf(
            Spec("title", true, 0.0, 300.0, true, ""),
            Spec("content", true, 0.0, 20_000.0, true, "")
        )
    )

    private val collectionLabels = targets.associate { it.collection to it.label }

    fun labelOf(collection: String): String = collectionLabels[collection] ?: collection

    fun errorCode(e: Throwable?): String = when (e) {
        null -> "UNKNOWN"
        is FirebaseFirestoreException -> e.code.name
        is TimeoutCancellationException -> "TIMEOUT"
        else -> e.javaClass.simpleName
    }

    private suspend fun <T> attemptWithin(timeoutMs: Long, block: suspend () -> T): Result<T> =
        try {
            Result.success(withTimeout(timeoutMs) { block() })
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun authInfo(): AuthInfo {
        val auth = FirebaseModule.authOrNull()
            ?: return AuthInfo(false, "", false, false, null, "FIREBASE_NOT_READY")
        val user = auth.currentUser
            ?: return AuthInfo(false, "", false, false, null, "NO_SESSION")
        val result = attemptWithin(10_000L) { user.getIdToken(false).await() }
        val token = result.getOrNull()
        val age = token?.let { (System.currentTimeMillis() / 1000L - it.issuedAtTimestamp) / 60L }
        return AuthInfo(
            hasSession = true,
            uid = user.uid,
            anonymous = user.isAnonymous,
            tokenOk = token != null,
            tokenAgeMinutes = age,
            detail = if (token != null) "OK" else errorCode(result.exceptionOrNull())
        )
    }

    suspend fun repairSession(): String = FirebaseModule.repairSession()

    suspend fun probeCollections(): List<CollectionProbe> {
        val db = FirebaseModule.dbOrNull() ?: return emptyList()
        return targets.map { probeOne(db, it) }
    }

    private suspend fun probeOne(db: FirebaseFirestore, target: Target): CollectionProbe {
        val col = db.collection(target.collection)
        val read = attemptWithin(12_000L) { col.limit(1).get(Source.SERVER).await() }
        val snap = read.getOrNull()
            ?: return CollectionProbe(target.collection, target.label, null, errorCode(read.exceptionOrNull()), WRITE_SKIPPED)
        val count = attemptWithin(12_000L) { col.count().get(AggregateSource.SERVER).await().count }.getOrNull()
        val doc = snap.documents.firstOrNull()
        val field = target.writeField
        val write = when {
            field == null -> WRITE_READONLY
            doc == null -> WRITE_EMPTY
            doc.get(field) == null -> WRITE_MISSING_FIELD
            else -> {
                val value = doc.get(field)
                val outcome = attemptWithin(10_000L) { doc.reference.update(field, value).await() }
                when {
                    outcome.isSuccess -> WRITE_OK
                    outcome.exceptionOrNull() is TimeoutCancellationException -> WRITE_PENDING
                    else -> errorCode(outcome.exceptionOrNull())
                }
            }
        }
        return CollectionProbe(target.collection, target.label, count, null, write)
    }

    suspend fun scanIssues(): Result<List<Issue>> {
        val db = FirebaseModule.dbOrNull() ?: return Result.failure(IllegalStateException("FIREBASE_NOT_READY"))
        val found = ArrayList<Issue>()
        for ((collection, list) in specs) {
            val read = attemptWithin(30_000L) { db.collection(collection).get(Source.SERVER).await() }
            val snap = read.getOrNull() ?: return Result.failure(read.exceptionOrNull() ?: IllegalStateException("READ_FAILED"))
            for (doc in snap.documents) {
                val problems = ArrayList<String>()
                val fix = LinkedHashMap<String, Any>()
                for (spec in list) {
                    val verdict = evaluate(doc, spec) ?: continue
                    problems.add(verdict.first)
                    fix[spec.field] = verdict.second
                }
                if (fix.isNotEmpty()) {
                    val label = doc.getString("name") ?: doc.getString("title") ?: doc.id
                    found.add(Issue(collection, doc.id, label, problems.joinToString("، "), fix))
                }
            }
        }
        return Result.success(found)
    }

    private fun evaluate(doc: DocumentSnapshot, spec: Spec): Pair<String, Any>? {
        val present = doc.contains(spec.field)
        val value = doc.get(spec.field)
        if (!present) return if (spec.required) ("الحقل ${spec.field} ناقص" to spec.fallback) else null
        if (spec.text) {
            if (value !is String) return "الحقل ${spec.field} ليس نصاً" to spec.fallback
            if (value.length < spec.min.toInt()) return "الحقل ${spec.field} فارغ" to spec.fallback
            if (value.length > spec.max.toInt()) return "الحقل ${spec.field} أطول من المسموح" to value.take(spec.max.toInt())
            return null
        }
        if (value !is Number) return "الحقل ${spec.field} ليس رقماً" to spec.fallback
        val d = value.toDouble()
        if (d.isNaN()) return "الحقل ${spec.field} ليس رقماً" to spec.fallback
        if (d < spec.min) return "الحقل ${spec.field} أقل من المسموح" to spec.min
        if (d > spec.max) return "الحقل ${spec.field} أكبر من المسموح" to spec.max
        return null
    }

    suspend fun repairIssues(issues: List<Issue>): Result<Int> {
        val db = FirebaseModule.dbOrNull() ?: return Result.failure(IllegalStateException("FIREBASE_NOT_READY"))
        var done = 0
        for (chunk in issues.chunked(400)) {
            val batch = db.batch()
            chunk.forEach { batch.update(db.collection(it.collection).document(it.docId), it.fix) }
            val outcome = attemptWithin(20_000L) { batch.commit().await() }
            if (outcome.isFailure) return Result.failure(outcome.exceptionOrNull() ?: IllegalStateException("COMMIT_FAILED"))
            done += chunk.size
        }
        return Result.success(done)
    }

    suspend fun waitForPendingWrites(): Boolean {
        val db = FirebaseModule.dbOrNull() ?: return false
        return attemptWithin(8_000L) { db.waitForPendingWrites().await() }.isSuccess
    }

    suspend fun reconnect(): Result<Unit> {
        val db = FirebaseModule.dbOrNull() ?: return Result.failure(IllegalStateException("FIREBASE_NOT_READY"))
        val off = attemptWithin(10_000L) { db.disableNetwork().await() }
        val on = attemptWithin(10_000L) { db.enableNetwork().await() }
        return if (off.isSuccess && on.isSuccess) Result.success(Unit)
        else Result.failure(on.exceptionOrNull() ?: off.exceptionOrNull() ?: IllegalStateException("RECONNECT_FAILED"))
    }

    suspend fun clearLocalCache(): Result<Unit> {
        val db = FirebaseModule.dbOrNull() ?: return Result.failure(IllegalStateException("FIREBASE_NOT_READY"))
        val stopped = attemptWithin(10_000L) { db.terminate().await() }
        if (stopped.isFailure) return Result.failure(stopped.exceptionOrNull() ?: IllegalStateException("TERMINATE_FAILED"))
        val cleared = attemptWithin(20_000L) { db.clearPersistence().await() }
        return if (cleared.isSuccess) Result.success(Unit)
        else Result.failure(cleared.exceptionOrNull() ?: IllegalStateException("CLEAR_FAILED"))
    }

    fun explain(code: String, authDetail: String): String = when (code) {
        "PERMISSION_DENIED" ->
            if (authDetail.contains("NO_SESSION") || authDetail.contains("FIREBASE_NOT_READY"))
                "لم تكن هناك جلسة دخول وقت الكتابة فرفض الخادم الطلب. التطبيق يعيد إنشاء الجلسة تلقائياً؛ استخدم «تجديد جلسة الدخول» ثم أعد العملية."
            else
                "رفضت قواعد Firestore الكتابة رغم وجود جلسة. غالباً القواعد المنشورة أقدم من ملف المشروع، أو أن أحد المستندات ناقص حقلاً تشترطه القواعد. شغّل «فحص الصلاحيات» و«فحص المستندات الناقصة»."
        "UNAUTHENTICATED" -> "رمز الدخول منتهٍ أو غير صالح. استخدم «تجديد جلسة الدخول»."
        "UNAVAILABLE" -> "الخادم غير متاح أو لا يوجد إنترنت. الكتابة تبقى في الطابور وتُرسل عند عودة الاتصال."
        "TIMEOUT", "DEADLINE_EXCEEDED" -> "انتهت المهلة قبل وصول رد الخادم. غالباً الاتصال بطيء؛ الكتابة قد تكون ما زالت معلّقة."
        "NOT_FOUND" -> "المستند غير موجود؛ على الأرجح حُذف من جهاز آخر قبل تعديله."
        "RESOURCE_EXHAUSTED" -> "تجاوز المشروع حصة Firebase المجانية أو حد المعدّل."
        "FAILED_PRECONDITION" -> "شرط مسبق غير متحقق، مثل فهرس ناقص أو حالة غير متوافقة."
        "ABORTED" -> "تعارض كتابة متزامنة؛ أعد المحاولة."
        "INVALID_ARGUMENT" -> "قيمة غير صالحة أُرسلت إلى الخادم."
        else -> ""
    }

    fun writeStateLabel(state: String): String = when (state) {
        WRITE_OK -> "كتابة سليمة"
        WRITE_READONLY -> "قراءة فقط"
        WRITE_EMPTY -> "فارغة"
        WRITE_MISSING_FIELD -> "حقل ناقص في أول مستند"
        WRITE_PENDING -> "كتابة معلّقة"
        WRITE_SKIPPED -> "لم تُفحص"
        else -> "كتابة مرفوضة ($state)"
    }
}
