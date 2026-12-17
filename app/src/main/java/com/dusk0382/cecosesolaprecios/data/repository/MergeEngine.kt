package com.dusk0382.cecosesolaprecios.data.repository

import com.dusk0382.cecosesolaprecios.data.local.CartItemEntity
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.remote.dto.PayloadOficial
import com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto
import com.dusk0382.cecosesolaprecios.data.remote.dto.activo
import com.dusk0382.cecosesolaprecios.data.remote.dto.toDoubleOrNull
import com.dusk0382.cecosesolaprecios.domain.aHttps
import com.dusk0382.cecosesolaprecios.domain.esBarcodeValido
import com.dusk0382.cecosesolaprecios.domain.normalizarNombre
import com.dusk0382.cecosesolaprecios.domain.rubroDe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Fusión pura de repo y API oficial (sin Android, testeable en JVM). */
object MergeEngine {

    /**
     * Matcheo por `repoId`, y fallback por nombre solo en filas sin `repoId`:
     * reescribir una fila con repoId roba el producto y deja el id huérfano;
     * además completa una fila que llegó primero por API.
     */
    fun filasDesdeRepo(
        dto: PreciosRepoDto,
        existentes: List<ProductEntity>,
    ): List<ProductEntity> {
        val porRepoId = existentes.filter { it.repoId != null }.associateBy { it.repoId!! }
        // Fallback solo en filas sin repoId; con nombres repetidos elige precio
        // más cercano sin reutilizar localId.
        val porNombre = existentes.filter { it.repoId == null }
            .groupBy { it.nombreNormalizado }
        val claimed = mutableSetOf<Long>()

        return dto.productos.mapNotNull { p ->
            val normal = normalizarNombre(p.nombre)
            // Un nombre vacío no es un producto.
            if (normal.isBlank()) return@mapNotNull null
            val porId = porRepoId[p.id]
            val porNombreNorm = if (porId == null) {
                porNombre[normal]
                    ?.filter { it.localId !in claimed }
                    ?.minByOrNull { kotlin.math.abs(it.precioBs - p.precio) }
            } else null
            val vieja = porId ?: porNombreNorm
            if (vieja != null) claimed += vieja.localId
            // El rubro se recalcula siempre: el nombre manda sobre el tag de la API.
            val clase = rubroDe(p.nombre).name
            vieja?.copy(
                nombre = p.nombre,
                nombreNormalizado = normal,
                clase = clase,
                precioBs = p.precio,
                imagenUrl = p.imagen?.let(::aHttps) ?: vieja.imagenUrl,
                repoId = p.id,
                fuente = if (vieja.apiId != null) "ambas" else "repo",
            ) ?: ProductEntity(
                repoId = p.id,
                nombre = p.nombre,
                nombreNormalizado = normal,
                clase = clase,
                precioBs = p.precio,
                imagenUrl = p.imagen?.let(::aHttps),
                fuente = "repo",
            )
        }
    }

    fun enriquecidosDesdePayload(payload: PayloadOficial): List<ApiEnriquecido> =
        payload.products?.asSequence()
            ?.map { it.model }
            ?.filter { it.activo() && !it.name.isNullOrBlank() }
            ?.mapNotNull { p ->
                val base = p.pricePublished?.priceBase?.amount?.toDoubleOrNull() ?: return@mapNotNull null
                // oldPrice repite la forma de pricePublished: monto en oldPrice.priceBase.
                val anterior = p.pricePublished?.oldPrice?.priceBase?.amount?.toDoubleOrNull()
                ApiEnriquecido(
                    apiId = p.id ?: return@mapNotNull null,
                    nombre = p.name!!,
                    precioCec = base,
                    precioAnteriorCec = anterior,
                    categoria = p.tags?.firstOrNull()?.lowercase(),
                    marca = p.brand?.takeIf { it.isNotBlank() },
                    presentacion = p.presentation?.trim()?.takeIf { it.isNotEmpty() },
                    // Ceros de relleno o códigos internos de 7 dígitos no son identidad.
                    barcode = p.barcode?.takeIf { esBarcodeValido(it) },
                    // La API manda imágenes http; se suben a https al guardar.
                    imagen = p.images?.firstOrNull()?.let(::aHttps),
                    updatedAt = p.updatedAt,
                )
            }?.toList() ?: emptyList()

    /**
     * Upsert por apiId -> barcode -> nombre, o insert nuevo. El fallback por nombre
     * solo toca filas sin apiId y no reutiliza localId: con nombres repetidos, un
     * producto escribiría sobre otro.
     */
    fun filasConEnriquecimiento(
        enriquecidos: List<ApiEnriquecido>,
        existentes: List<ProductEntity>,
        tasaVedPorCec: Double?,
    ): List<ProductEntity> {
        val porApiId = existentes.filter { it.apiId != null }.associateBy { it.apiId!! }
        val porBarcode = existentes
            .filter { it.barcode != null && esBarcodeValido(it.barcode) }
            .associateBy { it.barcode!! }
        // Fallback solo en filas sin apiId y sin reutilizar localId.
        val porNombre = existentes.filter { it.apiId == null }
            .groupBy { it.nombreNormalizado }
        val claimed = mutableSetOf<Long>()

        return enriquecidos.map { e ->
            val normal = normalizarNombre(e.nombre)
            val porId = porApiId[e.apiId]
            val porCodigo = if (porId == null) {
                e.barcode?.let { porBarcode[it] }?.takeIf { it.localId !in claimed }
            } else null
            val porNombreNorm = if (porId == null && porCodigo == null) {
                val precioBsApi = tasaVedPorCec?.let { e.precioCec * it }
                porNombre[normal]
                    ?.filter { it.localId !in claimed }
                    ?.minByOrNull { fila ->
                        if (precioBsApi == null) 0.0 else kotlin.math.abs(fila.precioBs - precioBsApi)
                    }
            } else null
            val vieja = porId ?: porCodigo ?: porNombreNorm
            if (vieja != null) claimed += vieja.localId
            vieja?.copy(
                nombre = e.nombre,
                nombreNormalizado = normalizarNombre(e.nombre),
                clase = rubroDe(e.nombre, listOfNotNull(e.categoria)).name,
                // Solo filas con repoId usan el Bs del mirror; las solo-API derivan CEC * tasa.
                precioBs = if (vieja.repoId == null) {
                    e.precioCec * (tasaVedPorCec ?: 0.0)
                } else {
                    vieja.precioBs
                },
                apiId = e.apiId,
                categoria = e.categoria,
                marca = e.marca,
                presentacion = e.presentacion,
                barcode = e.barcode?.takeIf { esBarcodeValido(it) },
                imagenGrandeUrl = e.imagen,
                precioCec = e.precioCec,
                precioAnteriorCec = e.precioAnteriorCec,
                updatedAt = e.updatedAt,
                fuente = if (vieja.repoId != null) "ambas" else "api",
            ) ?: ProductEntity(
                apiId = e.apiId,
                nombre = e.nombre,
                nombreNormalizado = normalizarNombre(e.nombre),
                clase = rubroDe(e.nombre, listOfNotNull(e.categoria)).name,
                // Sin tasa oficial no hay Bs honesto; 0.0 evita inventar con 1.0.
                precioBs = e.precioCec * (tasaVedPorCec ?: 0.0),
                imagenUrl = e.imagen,
                imagenGrandeUrl = e.imagen,
                categoria = e.categoria,
                marca = e.marca,
                presentacion = e.presentacion,
                barcode = e.barcode?.takeIf { esBarcodeValido(it) },
                precioCec = e.precioCec,
                precioAnteriorCec = e.precioAnteriorCec,
                updatedAt = e.updatedAt,
                fuente = "api",
            )
        }
    }

    /** El payload llama CEC a la unidad base; el destino VED es la tasa del dólar. */
    fun tasaVed(payload: PayloadOficial): Double? =
        payload.officialRate?.model?.forSales
            ?.firstOrNull { it.destination == "VED" }
            ?.value?.toDoubleOrNull()

    /** Nombres de ferias desde `branches` (JsonElement crudo: _id puede ser int). */
    fun nombresBranches(payload: PayloadOficial, json: Json): List<String> =
        payload.branches?.mapNotNull { el ->
            runCatching {
                val obj = el as? kotlinx.serialization.json.JsonObject ?: return@runCatching null
                obj["name"]?.let { (it as? JsonPrimitive)?.contentOrNull }
            }.getOrNull()
        } ?: emptyList()
}

data class ApiEnriquecido(
    val apiId: String,
    val nombre: String,
    val precioCec: Double,
    val precioAnteriorCec: Double?,
    val categoria: String?,
    val marca: String?,
    val presentacion: String?,
    val barcode: String?,
    val imagen: String?,
    val updatedAt: String?,
)

data class CambioCarrito(
    val upsert: List<CartItemEntity>,
    val borrar: Set<Long>,
)

/** Remapea ids viejos del carrito; si dos caen en el mismo producto, suma cantidades. */
fun remapearCarrito(
    actuales: List<CartItemEntity>,
    destinos: Map<Long, Long?>,
): CambioCarrito {
    val porProducto = LinkedHashMap<Long, CartItemEntity>()
    fun agregar(id: Long, item: CartItemEntity) {
        val previo = porProducto[id]
        porProducto[id] = if (previo == null) {
            item.copy(productId = id)
        } else {
            previo.copy(
                quantity = previo.quantity + item.quantity,
                addedAt = minOf(previo.addedAt, item.addedAt),
            )
        }
    }
    actuales.forEach { item ->
        if (item.productId in destinos) {
            destinos[item.productId]?.let { agregar(it, item) }
        } else {
            agregar(item.productId, item)
        }
    }
    val originales = actuales.associateBy { it.productId }
    val upsert = porProducto.values.filter { nuevo ->
        val viejo = originales[nuevo.productId]
        viejo == null || viejo.quantity != nuevo.quantity || viejo.addedAt != nuevo.addedAt
    }
    return CambioCarrito(upsert, originales.keys - porProducto.keys)
}
