package com.shopmanager.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * UPDATED: both features (الديون / debts and المواد / materials) now share a
 * single Firebase project - "shop-app-6d35e" - instead of the two separate
 * legacy projects ("slx23m" for debts, "abo-slman" for materials) that the
 * app previously juggled as two named FirebaseApp instances. There is no
 * collision risk between the two features: they already live in disjoint
 * Firestore collections (see [com.shopmanager.app.data.debts.DebtsRepository]
 * and [com.shopmanager.app.data.materials.MaterialsRepository]), so pointing
 * both at one project is a pure simplification - one app, one dashboard, one
 * set of security rules (see /firebase-rules/firestore.rules), one quota.
 *
 * `debtsDb` and `materialsDb` are both kept below (now returning the *same*
 * Firestore instance) purely so nothing else in the codebase has to change.
 *
 * The values here are the Web SDK config values translated into the native
 * FirebaseOptions builder - this app never used google-services.json /
 * the Google Services Gradle plugin, so this manual init is intentional,
 * not a workaround.
 */
object FirebaseModule {

    private const val APP_NAME = "shopApp"

    private var initialized = false

    // @Synchronized: MainActivity (خيط خلفي) وWorker والخدمة الأمامية وRemoteChangeWatcher
    // كلها قد تستدعيها معاً. قبل ذلك كان الثاني يرى initialized=true فيعود فوراً
    // قبل أن ينتهي الأول من إنشاء FirebaseApp، ثم يرمي IllegalStateException
    // عند أول استخدام لقاعدة البيانات. الآن ينتظر حتى تكتمل التهيئة.
    @Synchronized
    fun init(context: Context) {
        if (initialized) return

        // STABILITY FIX: `initialized` used to flip to true BEFORE the
        // FirebaseApp was actually built. If initializeApp() threw even
        // once (low memory, a transient provider error), every later call
        // returned early and the first database access then crashed with
        // "FirebaseApp with name shopApp doesn't exist" until the process
        // was killed. It now flips only after a fully successful init,
        // and an app instance that already exists is simply reused.
        val app = try {
            FirebaseApp.getInstance(APP_NAME)
        } catch (_: IllegalStateException) {
            val options = FirebaseOptions.Builder()
                .setApiKey("AIzaSyAa0vKXHkoiA-odIKucgKXDLMqsbwhdMXw")
                .setApplicationId("1:583934573941:web:e5ba92706635f06945e73c")
                .setProjectId("shop-app-6d35e")
                .setStorageBucket("shop-app-6d35e.firebasestorage.app")
                .setGcmSenderId("583934573941") // messagingSenderId
                .build()
            FirebaseApp.initializeApp(context.applicationContext, options, APP_NAME)
        }

        // Configure the persistent cache exactly once for this app instance
        // (still guarding against the old "enableIndexedDbPersistence called
        // twice" bug class from the original web version). Settings can only
        // be changed before the first use of the instance, so a failure here
        // (already used) must not undo the successful app init above.
        try {
            configureFirestore(FirebaseFirestore.getInstance(app))
        } catch (_: IllegalStateException) {
        }

        try {
            val auth = FirebaseAuth.getInstance(app)
            auth.addAuthStateListener { fa -> if (fa.currentUser == null) ensureSession() }
            ensureSession()
        } catch (_: Exception) {
        }
        initialized = true
    }

    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val signingIn = AtomicBoolean(false)
    @Volatile private var lastRepairAt = 0L

    fun authOrNull(): FirebaseAuth? = try {
        FirebaseAuth.getInstance(FirebaseApp.getInstance(APP_NAME))
    } catch (_: Exception) {
        null
    }

    fun dbOrNull(): FirebaseFirestore? = try {
        FirebaseFirestore.getInstance(FirebaseApp.getInstance(APP_NAME))
    } catch (_: Exception) {
        null
    }

    fun ensureSession() {
        val auth = authOrNull() ?: return
        if (auth.currentUser != null) return
        if (!signingIn.compareAndSet(false, true)) return
        sessionScope.launch {
            try {
                var tries = 0
                while (isActive && auth.currentUser == null) {
                    val result = attemptWithin(15_000L) { auth.signInAnonymously().await() }
                    if (result.isSuccess) break
                    tries++
                    delay(minOf(60_000L, 3_000L * tries))
                }
            } finally {
                signingIn.set(false)
            }
        }
    }

    fun authSummary(): String {
        val auth = authOrNull() ?: return "FIREBASE_NOT_READY"
        val user = auth.currentUser ?: return "NO_SESSION"
        return "uid=" + user.uid.take(8) + (if (user.isAnonymous) " anonymous" else " signed-in")
    }

    fun onPermissionDenied() {
        val now = System.currentTimeMillis()
        if (now - lastRepairAt < 30_000L) return
        lastRepairAt = now
        sessionScope.launch { repairSession() }
    }

    suspend fun repairSession(): String {
        val auth = authOrNull() ?: return "FIREBASE_NOT_READY"
        val user = auth.currentUser
        if (user == null) {
            return if (awaitSession(20_000L)) "SESSION_CREATED" else "SESSION_CREATE_FAILED"
        }
        val refreshed = attemptWithin(15_000L) { user.getIdToken(true).await() }
        if (refreshed.isSuccess) return "TOKEN_REFRESHED"
        runCatching { auth.signOut() }
        return if (awaitSession(20_000L)) "SESSION_RECREATED" else "SESSION_RECREATE_FAILED:" + describe(refreshed.exceptionOrNull())
    }

    suspend fun awaitSession(timeoutMs: Long): Boolean {
        val auth = authOrNull() ?: return false
        ensureSession()
        val end = System.currentTimeMillis() + timeoutMs
        while (auth.currentUser == null && System.currentTimeMillis() < end) delay(250L)
        return auth.currentUser != null
    }

    private fun describe(e: Throwable?): String = e?.let { it.javaClass.simpleName + ":" + (it.message ?: "") } ?: ""

    private fun configureFirestore(db: FirebaseFirestore) {
        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()
    }

    private val sharedDb: FirebaseFirestore
        get() = FirebaseFirestore.getInstance(FirebaseApp.getInstance(APP_NAME))

    /**
     * PERF: خيط خلفي واحد مشترك لاستدعاءات مستمعات لقطات Firestore التي تغذّي الشاشات.
     * بدونه تصل كل لقطة على الخيط الرئيسي، فيُحلَّل فيه كل مستند (وتُرتَّب الملاحظات) في
     * منتصف الرسم — وهذا أبرز مصدر تقطّع على الهواتف الضعيفة عند وصول بيانات كثيرة أو بعد
     * أي كتابة. الخيط الواحد (لا مجمّع خيوط) يحفظ ترتيب اللقطات: لقطة أقدم لا يمكن أن
     * تتجاوز أحدث وتعرض بيانات قديمة. مستمعو الخدمة الخلفية لهم منفذهم الخاص.
     */
    val snapshotExecutor: Executor by lazy {
        Executors.newSingleThreadExecutor { r -> Thread(r, "firestore-snapshots").apply { isDaemon = true } }
    }

    val debtsDb: FirebaseFirestore get() = sharedDb
    val materialsDb: FirebaseFirestore get() = sharedDb
    val notesDb: FirebaseFirestore get() = sharedDb
}
