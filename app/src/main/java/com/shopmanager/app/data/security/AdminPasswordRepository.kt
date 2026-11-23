package com.shopmanager.app.data.security

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.shopmanager.app.data.FirebaseModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * التحقق من كلمة مرور لوحة المطوّر يتم على سيرفر Google عبر Firebase Auth
 * (بريد + كلمة مرور)، فلا يوجد أي سر داخل Firestore أو داخل الكود.
 *
 * الحساب: Firebase Console ← Authentication ← Users ← Add user
 *   البريد: [ADMIN_EMAIL]  وكلمة مرور قوية (16 حرفاً فأكثر).
 *
 * يُستعمل FirebaseApp ثانوي مستقل بالكامل عن جلسة التطبيق الرئيسية (الدخول المجهول)،
 * فتسجيل دخول المسؤول لا يغيّر هوية التطبيق ويُسجَّل خروجه فور انتهاء التحقق.
 */
object AdminPasswordRepository {

    /** بريد حساب المسؤول. نطاق .local غير قابل للتسجيل فلا يمكن لأحد استلام رسائل إعادة التعيين. */
    private const val ADMIN_EMAIL = "admin@shopmanager.local"
    private const val ADMIN_APP_NAME = "shopAdminAuth"
    private const val TIMEOUT_MS = 10_000L

    sealed class Outcome {
        /** كلمة المرور صحيحة. */
        data object Granted : Outcome()

        /** كلمة المرور خاطئة. */
        data object Denied : Outcome()

        /** حساب المسؤول غير مُنشأ أو طريقة Email/Password غير مفعّلة في Firebase. */
        data object NotConfigured : Outcome()

        /** تعذّر التحقق (لا إنترنت أو خطأ من Firebase). */
        data class Unavailable(val reason: String) : Outcome()
    }

    /** نتيجة اختبار اتصال لوحة المطوّر بـ Firebase. */
    data class Probe(
        val reachable: Boolean,
        val latencyMs: Long,
        val passwordConfigured: Boolean,
        val detail: String
    )

    private fun adminAuth(): FirebaseAuth {
        val main = FirebaseApp.getInstance("shopApp")
        val app = try {
            FirebaseApp.getInstance(ADMIN_APP_NAME)
        } catch (_: IllegalStateException) {
            FirebaseApp.initializeApp(main.applicationContext, main.options, ADMIN_APP_NAME)
        }
        return FirebaseAuth.getInstance(app)
    }

    private fun describe(e: Exception): String {
        val code = (e as? FirebaseFirestoreException)?.code
        return when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "قواعد Firestore ترفض القراءة — تأكد أن الدخول المجهول مفعّل"
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "تعذر الوصول لـ Firebase — تحقق من الإنترنت"
            else -> e.message ?: "خطأ غير متوقع"
        }
    }

    suspend fun verify(entered: String): Outcome = withContext(Dispatchers.IO) {
        if (entered.isEmpty()) return@withContext Outcome.Denied
        val auth = try {
            adminAuth()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            return@withContext Outcome.Unavailable(e.message ?: "تعذّرت تهيئة Firebase")
        }
        try {
            withTimeout(TIMEOUT_MS) { auth.signInWithEmailAndPassword(ADMIN_EMAIL, entered).await() }
            Outcome.Granted
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            when (e) {
                is FirebaseAuthInvalidCredentialsException -> Outcome.Denied
                is FirebaseAuthInvalidUserException -> Outcome.NotConfigured
                is FirebaseTooManyRequestsException ->
                    Outcome.Unavailable("محاولات كثيرة — انتظر قليلاً ثم أعد المحاولة")
                is FirebaseNetworkException -> Outcome.Unavailable("لا اتصال بالإنترنت")
                is TimeoutCancellationException -> Outcome.Unavailable("انتهت مهلة الاتصال بـ Firebase")
                is FirebaseAuthException -> {
                    Log.w("AdminPasswordRepository", "auth error ${e.errorCode}")
                    if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") Outcome.NotConfigured
                    else Outcome.Unavailable(e.message ?: "خطأ من Firebase Auth")
                }
                else -> Outcome.Unavailable(e.message ?: "خطأ غير متوقع")
            }
        } finally {
            runCatching { auth.signOut() }
        }
    }

    /** يقيس زمن الاستجابة بقراءة app_config/update من السيرفر (تتطلب الدخول المجهول). */
    suspend fun probe(): Probe = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val ref = FirebaseModule.debtsDb.collection("app_config").document("update")
            withTimeout(TIMEOUT_MS) { ref.get(Source.SERVER).await() }
            val elapsed = System.currentTimeMillis() - start
            Probe(
                reachable = true,
                latencyMs = elapsed,
                passwordConfigured = true,
                detail = "التحقق من كلمة المرور عبر Firebase Auth"
            )
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            val elapsed = System.currentTimeMillis() - start
            Probe(reachable = false, latencyMs = elapsed, passwordConfigured = false, detail = describe(e))
        }
    }
}
