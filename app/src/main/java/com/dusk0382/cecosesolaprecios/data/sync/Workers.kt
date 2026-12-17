package com.dusk0382.cecosesolaprecios.data.sync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.dusk0382.cecosesolaprecios.data.remote.HttpStatusException
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Sync rápida: mirror en GitHub (CDN, ~100KB). */
@HiltWorker
class BaseSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repo: ProductRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): ListenableWorker.Result =
        ejecutarSync("sync_base", runAttemptCount) { repo.syncBase() }
}

/** GraphQL oficial (lento, ~1MB); fallar es normal: el backoff reintenta y la app sigue. */
@HiltWorker
class EnrichSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repo: ProductRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): ListenableWorker.Result =
        ejecutarSync("sync_enrich", runAttemptCount) { repo.syncEnrich() }
}

/**
 * 4xx (salvo 408/429) es permanente -> failure; el resto reintenta hasta
 * [MAX_INTENTOS] y corta para no dejar la cola envenenada con KEEP.
 */
// `Result` sin calificar aquí resuelve a kotlin.Result, no a ListenableWorker.Result.
private suspend fun ejecutarSync(
    nombre: String,
    intento: Int,
    bloque: suspend () -> Boolean,
): ListenableWorker.Result = try {
    if (bloque()) Log.i(TAG, "$nombre: sincronizado")
    else Log.i(TAG, "$nombre: sin cambios (idempotencia)")
    ListenableWorker.Result.success()
} catch (e: HttpStatusException) {
    if (e.code in 400..499 && e.code != 408 && e.code != 429) {
        Log.e(TAG, "$nombre: HTTP ${e.code} en ${e.url} — permanente, no se reintenta", e)
        ListenableWorker.Result.failure()
    } else {
        Log.w(TAG, "$nombre: HTTP ${e.code} — intento ${intento + 1}/$MAX_INTENTOS", e)
        ListenableWorker.Result.retry()
    }
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    if (intento + 1 >= MAX_INTENTOS) {
        Log.e(TAG, "$nombre: se agotaron los $MAX_INTENTOS intentos — ${e.message}", e)
        ListenableWorker.Result.failure()
    } else {
        Log.w(TAG, "$nombre: ${e.message} — intento ${intento + 1}/$MAX_INTENTOS", e)
        ListenableWorker.Result.retry()
    }
}

private const val TAG = "CecoSync"
private const val MAX_INTENTOS = 5
