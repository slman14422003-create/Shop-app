package com.shopmanager.app.data.materials

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.shopmanager.app.data.FirebaseModule
import java.util.concurrent.TimeUnit

/** نسخة احتياطية لتنظيف أسعار النواقص المحذوفة بعد 24 ساعة (التنظيف الأساسي يتم عند فتح التطبيق). */
class DeletedShortageCleanupWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        FirebaseModule.init(applicationContext)
        return try {
            MaterialsRepository().purgeExpiredDeletedShortages()
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.success()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "shop_manager_deleted_shortage_cleanup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DeletedShortageCleanupWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
