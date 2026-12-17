package com.dusk0382.cecosesolaprecios.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.dusk0382.cecosesolaprecios.data.local.AppDatabase
import com.dusk0382.cecosesolaprecios.data.local.CartLine
import com.dusk0382.cecosesolaprecios.data.local.ClaseConteo
import com.dusk0382.cecosesolaprecios.data.local.CartItemEntity
import com.dusk0382.cecosesolaprecios.data.local.MetaEntity
import com.dusk0382.cecosesolaprecios.data.local.FavoriteEntity
import com.dusk0382.cecosesolaprecios.data.local.MetaKeys
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.remote.HttpClients
import com.dusk0382.cecosesolaprecios.data.remote.OfficialApi
import com.dusk0382.cecosesolaprecios.data.remote.RepoApi
import com.dusk0382.cecosesolaprecios.data.remote.dto.PayloadOficial
import com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto
import com.dusk0382.cecosesolaprecios.data.sync.EnrichSyncWorker
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@Singleton
class ProductRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val http: HttpClients,
    private val repoApi: RepoApi,
    private val officialApi: OfficialApi,
) {
    private val json: Json get() = http.jsonFormat
    private val productDao get() = db.productDao()
    private val metaDao get() = db.metaDao()

    // — lecturas (Room-first; la UI nunca toca la red) —

    /** Búsqueda + clases (OR entre clases, AND con la búsqueda); aplica todas las elegidas. */
    fun searchFlow(query: String, clases: List<String>, orden: String): Flow<List<ProductEntity>> =
        productDao.searchFlow(
            escaparLike(consultaDeBusqueda(query)),
            barcodeDeConsulta(query),
            clases.joinToString(","),
            orden,
        )

    /** Conteo por clase para la búsqueda actual, no para el catálogo entero. */
    fun conteoPorClaseFlow(query: String): Flow<List<ClaseConteo>> =
        productDao.conteoPorClaseFlow(
            escaparLike(consultaDeBusqueda(query)),
            barcodeDeConsulta(query),
        )

    fun byIdFlow(id: Long): Flow<ProductEntity?> = productDao.byIdFlow(id)
    fun countFlow(): Flow<Int> = productDao.countFlow()
    suspend fun byBarcode(barcode: String): ProductEntity? =
        withContext(Dispatchers.IO) { productDao.byBarcode(barcode) }

    suspend fun ultimaFechaRepo(): String? = metaDao.get(MetaKeys.REPO_DATE)
    suspend fun ultimaFechaApi(): String? = metaDao.get(MetaKeys.API_SYNC_AT)

    /** Epoch ms del último enrich exitoso. */
    fun apiSyncAtFlow(): Flow<Long?> = metaDao.valueFlow(MetaKeys.API_SYNC_AT)
        .map { it?.toLongOrNull() }
    suspend fun tasaOficial(): Double? = metaDao.get(MetaKeys.API_RATE_VED)?.toDoubleOrNull()
    suspend fun ferias(): List<String> = metaDao.get(MetaKeys.BRANCHES_JSON)
        ?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() } ?: emptyList()

    // — favoritos —

    fun favoriteIdsFlow(): Flow<List<Long>> = db.favoriteDao().idsFlow()
    fun favoritosFlow(): Flow<List<ProductEntity>> = db.favoriteDao().favoritosConProductosFlow()
    fun isFavoriteFlow(id: Long): Flow<Boolean> = db.favoriteDao().isFavoriteFlow(id)

    suspend fun toggleFavorite(id: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val dao = db.favoriteDao()
            if (dao.isFavorite(id)) dao.remove(id) else dao.add(FavoriteEntity(id))
        }
    }

    // — carrito —

    fun cartFlow(): Flow<List<CartLine>> = db.cartDao().itemsWithProductFlow()

    fun cartQuantityFlow(id: Long): Flow<Int?> = db.cartDao().quantityOfFlow(id)

    fun cartCountFlow(): Flow<Int> = db.cartDao().countFlow()

    /** Unidades totales, no líneas. */
    fun cartUnitsCountFlow(): Flow<Int> = db.cartDao().unitsCountFlow()

    /** Mapa productId → cantidad para los steppers sin query por ítem. */
    fun cartQuantitiesFlow(): Flow<Map<Long, Int>> = db.cartDao().quantitiesFlow()
        .map { filas -> filas.associate { it.productId to it.quantity } }

    suspend fun setQuantity(productId: Long, quantity: Int) = withContext(Dispatchers.IO) {
        if (quantity <= 0) db.cartDao().remove(productId)
        else db.cartDao().upsert(CartItemEntity(productId, quantity))
    }

    suspend fun clearCart() = withContext(Dispatchers.IO) { db.cartDao().clear() }

    // — sync —

    /** Encola enrich one-time (la API tarda 7–40 s); REPLACE para que un botón no se descarte. */
    fun requestEnrich() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "sync_enrich_manual",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<EnrichSyncWorker>().build(),
        )
    }

    /**
     * Borra el enriquecimiento y re-encola sin tocar favoritos/carrito; invalida
     * `API_VERSION` porque `syncEnrich` salta la reescritura si la versión no cambió.
     */
    suspend fun resetEnrichment() = withContext(Dispatchers.IO) {
        // clearEnrichment e invalidación van juntas: si no, el próximo enrich
        // se salta la reconstrucción.
        db.withTransaction {
            db.productDao().clearEnrichment()
            metaDao.put(MetaEntity(MetaKeys.API_VERSION, ""))
            // La fecha de Ajustes deja de mentir hasta que termine el worker.
            metaDao.put(MetaEntity(MetaKeys.API_SYNC_AT, ""))
        }
        requestEnrich()
    }

    /**
     * Sincroniza precios.json; true si hubo cambios. El read-modify-write va en
     * una transacción: `sync_base` y `sync_enrich` corren con nombres distintos y
     * `KEEP` no los serializa; sin ella, base revierte apiId/fuente del enrich.
     */
    suspend fun syncBase(): Boolean = withContext(Dispatchers.IO) {
        val dto = repoApi.getPrecios()
        val fechaGuardada = metaDao.get(MetaKeys.REPO_DATE)
        val esquemaGuardado = metaDao.get(MetaKeys.MIRROR_ID_SCHEME).orEmpty()
        val esquemaActual = dto.idScheme.orEmpty()
        // Cambio de esquema de ids o primer arranque exige reconstruir aunque la
        // fecha no cambie.
        val necesitaReconstruir = metaDao.get(MetaKeys.CATALOG_REBUILD) != REBUILD_VERSION ||
            esquemaActual != esquemaGuardado
        if (fechaGuardada == dto.fechaActualizacion && !necesitaReconstruir) return@withContext false

        val filas = db.withTransaction {
            val existentes = productDao.all()
            val nuevas = if (necesitaReconstruir) {
                reconstruirCatalogo(dto, existentes)
            } else {
                val idsMirror = dto.productos.map { it.id }.toSet()
                val obsoletos = existentes.filter { it.repoId != null && it.repoId !in idsMirror }
                if (obsoletos.isNotEmpty()) {
                    val ids = obsoletos.map { it.localId }
                    productDao.deleteByIds(ids)
                    ids.forEach { id ->
                        db.favoriteDao().remove(id)
                        db.cartDao().remove(id)
                    }
                }
                val incremental = MergeEngine.filasDesdeRepo(dto, existentes)
                productDao.upsertAll(incremental)
                incremental
            }
            metaDao.put(MetaEntity(MetaKeys.REPO_DATE, dto.fechaActualizacion))
            metaDao.put(MetaEntity(MetaKeys.MIRROR_ID_SCHEME, esquemaActual))
            metaDao.put(MetaEntity(MetaKeys.CATALOG_REBUILD, REBUILD_VERSION))
            // Si la base queda con menos filas que totalProductos, se loguea.
            if (dto.totalProductos > 0) {
                val enBase = productDao.count()
                if (enBase < dto.totalProductos) {
                    Log.w(
                        TAG,
                        "syncBase: el mirror trae ${dto.totalProductos} productos pero " +
                            "quedan $enBase filas. Puede faltar un producto nuevo " +
                            "(id que colisiona por nombre) o haber enriching incompleto.",
                    )
                }
            }
            nuevas
        }
        Log.i(
            TAG,
            "syncBase: ${filas.size} filas desde el mirror (fecha ${dto.fechaActualizacion})" +
                if (necesitaReconstruir) " [reconstrucción]" else "",
        )

        // Encolar enrich si está viejo o tras reconstruir; WorkManager no puede
        // tumbar el sync base.
        if (necesitaReconstruir || enrichViejo(ENRICH_MAX_AGE_MS)) {
            runCatching { requestEnrich() }
                .onFailure { Log.w(TAG, "syncBase: no se pudo encolar el enrich: ${it.message}", it) }
        }
        true
    }

    /**
     * Reconstruye solo filas del mirror conservando las solo-API; remapea
     * favoritos y carrito por nombre normalizado y precio más cercano.
     */
    private suspend fun reconstruirCatalogo(
        dto: PreciosRepoDto,
        existentes: List<ProductEntity>,
    ): List<ProductEntity> {
        val viejosMirror = existentes.filter { it.repoId != null }
        val apiOnly = existentes.filter { it.repoId == null }
        val idsViejos = viejosMirror.map { it.localId }.toSet()
        val porIdViejo = viejosMirror.associateBy { it.localId }
        val favoritos = if (idsViejos.isEmpty()) {
            emptyList()
        } else {
            db.favoriteDao().all().filter { it.productId in idsViejos }
        }
        if (idsViejos.isNotEmpty()) productDao.deleteByIds(idsViejos.toList())

        // Si el mirror trae el mismo nombre, filasDesdeRepo reutiliza las solo-API.
        val filas = MergeEngine.filasDesdeRepo(dto, apiOnly)
        productDao.upsertAll(filas)

        val despues = productDao.all()
        val porNombre = despues.groupBy { it.nombreNormalizado }
        fun destino(viejo: ProductEntity): ProductEntity? {
            val candidatos = porNombre[viejo.nombreNormalizado].orEmpty()
            return candidatos.minByOrNull { kotlin.math.abs(it.precioBs - viejo.precioBs) }
        }

        favoritos.forEach { favorito ->
            val viejo = porIdViejo[favorito.productId] ?: return@forEach
            val nuevo = destino(viejo)
            if (nuevo == null) {
                db.favoriteDao().remove(favorito.productId)
                return@forEach
            }
            if (nuevo.localId != favorito.productId) {
                db.favoriteDao().add(FavoriteEntity(nuevo.localId))
                db.favoriteDao().remove(favorito.productId)
            }
        }
        val destinos = viejosMirror.associate { viejo ->
            viejo.localId to destino(viejo)?.localId
        }
        val cambios = remapearCarrito(db.cartDao().all(), destinos)
        cambios.borrar.forEach { db.cartDao().remove(it) }
        cambios.upsert.forEach { db.cartDao().upsert(it) }
        return filas
    }

    /** true si nunca hubo un enrich exitoso o si pasó más de [maxAgeMillis]. */
    private suspend fun enrichViejo(maxAgeMillis: Long): Boolean {
        val ultimo = metaDao.get(MetaKeys.API_SYNC_AT)?.toLongOrNull() ?: return true
        return System.currentTimeMillis() - ultimo > maxAgeMillis
    }

    /**
     * Enriquece con la API oficial; true si cambió producto o meta (tasa, ferias,
     * versión). El payload se parsea siempre: el guard de versión solo evita
     * reescribir filas. `API_SYNC_AT` se sella en toda descarga exitosa y no cuenta
     * como cambio. Un error de red/parseo lanza para que el worker reintente.
     */
    suspend fun syncEnrich(): Boolean = withContext(Dispatchers.IO) {
        val raw = officialApi.downloadFile()
        val payload = runCatching {
            json.decodeFromString(PayloadOficial.serializer(), raw)
        }.getOrElse {
            // Un cambio de schema no se arregla reintentando, pero debe verse en log.
            error("el payload oficial no parsea: ${it.message}")
        }

        val version = payload.priceList?.model?.version
        val versionGuardada = metaDao.get(MetaKeys.API_VERSION)?.toIntOrNull()
        val tasa = MergeEngine.tasaVed(payload)
        val tasaGuardada = metaDao.get(MetaKeys.API_RATE_VED)?.toDoubleOrNull()
        // Sin tasa nueva, la última conocida sigue siendo mejor que 0.
        val tasaAplicar = tasa ?: tasaGuardada
        val ferias = MergeEngine.nombresBranches(payload, json)
        val feriasJson = json.encodeToString(ferias)
        val hayBranches = payload.branches != null

        // Valores previos para distinguir si esta pasada cambió algo.
        val versionPrevia = metaDao.get(MetaKeys.API_VERSION)
        val tasaPrevia = metaDao.get(MetaKeys.API_RATE_VED)
        val feriasPrevias = metaDao.get(MetaKeys.BRANCHES_JSON)

        // Misma versión: no reescribe filas, pero tasa, ferias y contacto se guardan.
        val mismaVersion = version != null && version == versionGuardada
        val aAplicar = if (mismaVersion) emptyList() else MergeEngine.enriquecidosDesdePayload(payload)

        db.withTransaction {
            if (aAplicar.isNotEmpty()) {
                val filas = MergeEngine.filasConEnriquecimiento(aAplicar, productDao.all(), tasaAplicar)
                productDao.upsertAll(filas)
            }
            if (version != null) metaDao.put(MetaEntity(MetaKeys.API_VERSION, version.toString()))
            if (tasa != null) {
                metaDao.put(MetaEntity(MetaKeys.API_RATE_VED, tasa.toString()))
                // Tasa nueva recalcula Bs de filas solo-API aunque no cambie la versión.
                if (tasa.toString() != tasaPrevia) productDao.updateApiOnlyBs(tasa)
            }
            // Sin branches en el payload no se pisan las ferias conocidas.
            if (hayBranches) metaDao.put(MetaEntity(MetaKeys.BRANCHES_JSON, feriasJson))
            metaDao.put(MetaEntity(MetaKeys.API_SYNC_AT, System.currentTimeMillis().toString()))
        }

        val huboCambios = aAplicar.isNotEmpty() ||
            (version != null && version.toString() != versionPrevia) ||
            (tasa != null && tasa.toString() != tasaPrevia) ||
            (hayBranches && feriasJson != feriasPrevias)

        Log.i(
            TAG,
            if (aAplicar.isEmpty()) {
                "syncEnrich: sin cambios de catálogo (version $version); " +
                    "tasa ${tasaAplicar ?: "sin dato"}, ${ferias.size} ferias"
            } else {
                "syncEnrich: ${aAplicar.size} productos enriquecidos, version $version, " +
                    "Bs por USD ${tasaAplicar ?: "sin tasa (los precios en Bs de filas solo-API quedan en 0)"}"
            },
        )
        huboCambios
    }

    private companion object {
        const val TAG = "CecoSync"

        /** Versión del algoritmo de reconstrucción de la base instalada. */
        const val REBUILD_VERSION = "api-ids-v1"

        /** Mismo ritmo que el mirror: 6 h; evita encolar en cada refresh manual. */
        const val ENRICH_MAX_AGE_MS = 6L * 60 * 60 * 1000
    }
}
