package com.kosh.app

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.kosh.app.data.KoshDatabaseFactory
import com.kosh.app.data.KoshRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Manual dependency container, owned by [KoshApp]. */
class AppContainer(context: Context) {
    private val db = KoshDatabaseFactory.build(context)
    val repository = KoshRepository(db)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        appScope.launch {
            repository.loadSettings()
            repository.ensureMonthlySnapshot()
            // Auto-add any recurring charges that came due while the app was closed.
            repository.processDueRecurring()
        }
        scheduleRecurringWork(context)
    }

    private fun scheduleRecurringWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<RecurringWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "kosh-recurring-auto-add",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
