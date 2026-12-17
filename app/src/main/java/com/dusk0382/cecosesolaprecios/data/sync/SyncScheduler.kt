package com.dusk0382.cecosesolaprecios.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object SyncScheduler {

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        val connected = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // El scraper corre Jue–Dom 3×/día; 6 h alcanza y cuida la batería.
        wm.enqueueUniquePeriodicWork(
            "sync_base",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BaseSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(connected)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build(),
        )

        wm.enqueueUniquePeriodicWork(
            "sync_enrich",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<EnrichSyncWorker>(1, TimeUnit.DAYS)
                .setConstraints(connected)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 2, TimeUnit.HOURS)
                .build(),
        )

        // Reparación al abrir: ids posicionales viejos reconstruyen el mirror
        // y remapean favoritos/carrito.
        wm.enqueueUniqueWork(
            "sync_base_boot",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<BaseSyncWorker>()
                .setConstraints(connected)
                .build(),
        )
    }
}
