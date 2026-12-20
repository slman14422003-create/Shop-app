package com.shopmanager.app.data

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

private const val QUEUED_WRITE_WAIT_MS = 4_000L
private const val RETRY_STEP_MS = 2_000L
private const val RETRY_MAX_MS = 30_000L

internal suspend fun <T> attemptWithin(ms: Long, block: suspend () -> T): Result<T> =
    try {
        Result.success(withTimeout(ms) { block() })
    } catch (e: TimeoutCancellationException) {
        Result.failure(e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

suspend fun <T> Task<T>.awaitQueued(waitMs: Long = QUEUED_WRITE_WAIT_MS) {
    try {
        withTimeout(waitMs) { await() }
    } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
        if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            FirebaseModule.onPermissionDenied()
        }
        throw e
    } catch (_: TimeoutCancellationException) {
        // الكتابة ما زالت بالطابور (غالباً بلا إنترنت) وستُرسل لاحقاً. إن رفضها الخادم بعد ذلك
        // (مثلاً قواعد Firestore) كانت تضيع بصمت؛ الآن تُسجَّل في سجل أخطاء الكتابة.
        addOnFailureListener {
            com.shopmanager.app.data.history.WriteErrorLog.record("Firestore", "كتابة معلّقة رُفضت لاحقاً", it)
        }
    }
}

fun <T> Flow<T>.retryOnError(onError: (Throwable) -> Unit): Flow<T> =
    retryWhen { cause, attempt ->
        if (cause is CancellationException) {
            false
        } else {
            onError(cause)
            delay(minOf(RETRY_MAX_MS, RETRY_STEP_MS * (attempt + 1)))
            true
        }
    }
