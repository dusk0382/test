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

/**
 * Lógica pura de fusión de las dos fuentes (sin Android, testeable en JVM):
 * merge de filas + extracción de valores del payload oficial.
 */
object MergeEngine {

    /**
     * Precios.json → filas base.
     *
     * Matcheo: primero por `repoId` (la clave estable del scraper) y solo si no
     * aparece, por nombre normalizado.
     *
     * El fallback por nombre tiene una restricción que no es negociable: **solo
     * puede tocar filas que no tengan `repoId`**. Una fila con `repoId` ya fue
     * claimed por el mirror con ese id, y si un producto nuevo del mirror trae
     * un nombre que se normaliza igual al de un producto existente pero es en
     * realidad otro producto, reescribir la fila la roba: el `repoId` viejo queda
     * huérfano y el producto desaparece. Y como después se guarda
     * `fecha_actualizacion`, el siguiente sync ni lo intenta recuperar.
     *
     * El caso que el fallback sí resuelve, y vale la pena conservar: un producto
     * que la app encontró primero por la API oficial (sin `repoId`) y que después
     * aparece en el mirror. Ahí hay que pegarle el precio al renglón existente y
     * no duplicarlo.
     */
    fun filasDesdeRepo(
        dto: PreciosRepoDto,
        existentes: List<ProductEntity>,
    ): List<ProductEntity> {
        val porRepoId = existentes.filter { it.repoId != null }.associateBy { it.repoId!! }
        // Solo filas sin repoId son candidatas al fallback por nombre. Puede haber
        // varias con el mismo nombre: se elige la de precio más cercano y no se
        // reutiliza dos veces.
        val porNombre = existentes.filter { it.repoId == null }
            .groupBy { it.nombreNormalizado }
        val claimed = mutableSetOf<Long>()

        return dto.productos.mapNotNull { p ->
            val normal = normalizarNombre(p.nombre)
            // Un nombre vacío no es un producto: no se inserta una tarjeta sin
            // nombre. Si ya existía de una base vieja, la reconstrucción la borra.
            if (normal.isBlank()) return@mapNotNull null
            val porId = porRepoId[p.id]
            val porNombreNorm = if (porId == null) {
                porNombre[normal]
                    ?.filter { it.localId !in claimed }
                    ?.minByOrNull { kotlin.math.abs(it.precioBs - p.precio) }
            } else null
            val vieja = porId ?: porNombreNorm
            if (vieja != null) claimed += vieja.localId
            // La clase (rubro) se recalcula siempre: el nombre manda sobre el tag
            // heredado de la API, que es mas especifico pero menos confiable.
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

    /** GraphQL oficial → datos de enriquecimiento por producto. */
    fun enriquecidosDesdePayload(payload: PayloadOficial): List<ApiEnriquecido> =
        payload.products?.asSequence()
            ?.map { it.model }
            ?.filter { it.activo() && !it.name.isNullOrBlank() }
            ?.mapNotNull { p ->
                val base = p.pricePublished?.priceBase?.amount?.toDoubleOrNull() ?: return@mapNotNull null
                // El precio anterior viene anidado un nivel más: oldPrice tiene la
                // misma forma que pricePublished, el monto está en oldPrice.priceBase.
                val anterior = p.pricePublished?.oldPrice?.priceBase?.amount?.toDoubleOrNull()
                ApiEnriquecido(
                    apiId = p.id ?: return@mapNotNull null,
                    nombre = p.name!!,
                    precioCec = base,
                    precioAnteriorCec = anterior,
                    categoria = p.tags?.firstOrNull()?.lowercase(),
                    marca = p.brand?.takeIf { it.isNotBlank() },
                    presentacion = p.presentation?.trim()?.takeIf { it.isNotEmpty() },
                    // La API usa ceros como relleno y códigos internos de 7
                    // dígitos; no son identidades válidas para matchear.
                    barcode = p.barcode?.takeIf { esBarcodeValido(it) },
                    // La API oficial sirve las imágenes en http. Se sube el esquema al
                    // guardar: los dos hosts de Cecosesola responden por https, y así la app
                    // no necesita cleartext (ver domain/Urls.kt).
                    imagen = p.images?.firstOrNull()?.let(::aHttps),
                    updatedAt = p.updatedAt,
                )
            }?.toList() ?: emptyList()

    /** Enriquecimiento → upsert sobre filas existentes (match: apiId → barcode →
     *  nombre normalizado) o insert nuevo con fuente "api". El delta de precio se
     *  guarda en la misma moneda a los dos puntos; Bs es solo para mostrar.
     *
     *  Misma restricción que en [filasDesdeRepo]: el fallback por nombre solo
     *  puede tocar filas que todavía no tienen `apiId` ni `barcode` identificables,
     *  y una fila no se claima dos veces en la misma pasada. Sin eso, un nombre
     *  repetido del catálogo real (18 grupos, 42 productos) hace que un producto
     *  escriba sobre otro. */
    fun filasConEnriquecimiento(
        enriquecidos: List<ApiEnriquecido>,
        existentes: List<ProductEntity>,
        tasaVedPorCec: Double?,
    ): List<ProductEntity> {
        val porApiId = existentes.filter { it.apiId != null }.associateBy { it.apiId!! }
        val porBarcode = existentes
            .filter { it.barcode != null && esBarcodeValido(it.barcode) }
            .associateBy { it.barcode!! }
        // Solo filas sin apiId son candidatas al fallback por nombre: una fila con
        // apiId pertenece a otro producto de la API aunque se llame igual. Con
        // nombres repetidos hay que recorrer las filas sin usar: quedarse con la
        // primera dejaba duplicados sin enriquecer y creaba filas nuevas de más.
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
                // El precio en Bs del mirror es canónico solo si la fila tiene repoId.
                // Una fila solo-API lo deriva de precioCec * tasa: si no, se queda en 0
                // para siempre o con una tasa vieja cuando la tasa cambia.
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
                // Sin tasa oficial no hay forma honesta de expresar un precio
                // solidario en Bs. Antes se usaba `?: 1.0`, que pintaba "Bs 1,68"
                // para un producto de 1,68 USD: un precio 500 veces menor al real
                // que el usuario leía como si fuera el del producto. Con 0.0 la
                // tarjeta muestra Bs 0,00 y no inventa un número.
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

    /**
     * "forSales: [{USD,1},{VED,832.49}]" → los bolívares de **un dólar**.
     *
     * El payload llama `CEC` a la unidad base y ofrece venderla a USD (1) o a VED
     * (832,49), así que el valor de VED es la tasa del dólar. Por eso Ajustes
     * muestra "1 USD = Bs 832,49" y no el código interno.
     */
    fun tasaVed(payload: PayloadOficial): Double? =
        payload.officialRate?.model?.forSales
            ?.firstOrNull { it.destination == "VED" }
            ?.value?.toDoubleOrNull()

    /** Nombres de ferias desde `branches` (JsonElement crudos: _id puede ser int). */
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

/**
 * Recalcula el carrito cuando se reconstruye el catálogo: los ids viejos se
 * remapean a los nuevos y, si dos filas viejas caen en el mismo producto, las
 * cantidades se suman en vez de perder una.
 */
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
