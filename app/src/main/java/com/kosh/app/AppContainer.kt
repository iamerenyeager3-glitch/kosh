package com.kosh.app

import android.content.Context
import com.kosh.app.data.KoshDatabase
import com.kosh.app.data.KoshRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container, owned by [KoshApp]. */
class AppContainer(context: Context) {
    private val db = KoshDatabase.build(context)
    val repository = KoshRepository(db)

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        appScope.launch {
            repository.loadSettings()
            repository.ensureMonthlySnapshot()
        }
    }
}
