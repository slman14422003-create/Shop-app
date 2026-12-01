package com.shopmanager.app.data.materials

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class DeletedShortageCleanupWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = Result.success()
}
