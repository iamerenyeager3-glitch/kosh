package com.kosh.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Background worker that auto-adds due recurring transactions.
 * Runs periodically (scheduled from [AppContainer]) and on app start.
 */
class RecurringWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = runCatching {
        val app = applicationContext as KoshApp
        app.container.repository.processDueRecurring()
        Result.success()
    }.getOrElse { Result.retry() }
}
