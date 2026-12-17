package com.dusk0382.cecosesolaprecios.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    /**
     * Búsqueda + filtro por clases (multi-selección OR entre clases).
     *
     * `clasesCsv` es una lista separada por comas en vez de N slots fijos: la
     * versión anterior tenía 6 parámetros `clase0..clase5` y `searchFlow` pasaba
     * `getOrNull(0..5)`, así que al elegir 7 rubros (hay 10) la UI seguía
     * mostrando los 7 chips y el badge "7", pero la consulta solo aplicaba los 6
     * primeros en orden alfabético: el filtro mentía sobre el resultado.
     * Room no acepta `List<String>` como parámetro en un @Query, y `IN (:a, :b)`
     * con cardinalidad variable tampoco compila, así que la lista va cosida en un
     * string y se desarma con un `,` en la condición.
     *
     * `barcodeExacto` cierra el agujero de la app escáner: la base guarda los
     * códigos de barras pero la búsqueda solo miraba el nombre, así que escribir
     * el código de lo que acabás de escanear no encontraba nada. Se compara
     * **exacto**, no con `LIKE`: un barcode es un identificador, no un texto, y
     * una coincidencia parcial sobre una columna sin índice además puede traer
     * productos distintos. Con "" no hace match con nada.
     *
     * `query` llega normalizado y con los comodines de LIKE escapados.
     */
    @Query(
        """
        SELECT * FROM products
        WHERE (:query = '' OR nombreNormalizado LIKE '%' || :query || '%' ESCAPE '\'
                      OR barcode = :barcodeExacto)
          AND (:clasesCsv = '' OR instr(',' || :clasesCsv || ',', ',' || clase || ',') > 0)
        ORDER BY
          CASE WHEN :orden = 'precio_asc' THEN precioBs END ASC,
          CASE WHEN :orden = 'precio_desc' THEN precioBs END DESC,
          CASE WHEN :orden = 'nombre' THEN nombreNormalizado END ASC,
          -- Sin desempate el orden no es estable entre recomposiciones: dos
          -- productos con el mismo precio se intercambian de fila en el LazyGrid.
          localId ASC
        """
    )
    fun searchFlow(
        query: String,
        barcodeExacto: String,
        clasesCsv: String,
        orden: String,
    ): Flow<List<ProductEntity>>

    /**
     * Conteo por clase **para la consulta actual**: es el número que va junto a
     * cada opción del filtro, y ese número tiene que ser el de lo que el usuario
     * está viendo. La versión anterior era un `GROUP BY` sobre la tabla
     * entera, así que escribiendo "leche" el selector ofrecía "Despensa (109)":
     * un número que no era el resultado de nada. Es la mejora de mayor impacto
     * según Baymard, y sirve de nada si el número miente.
     *
     * Se filtra por la búsqueda pero **no** por las clases ya seleccionadas: si
     * se filtrara, al elegir un rubro todos los demás contarían 0 y no habría
     * forma de cambiar de opinión.
     *
     * La condición es la misma que la de `searchFlow`, **incluido el barcode**:
     * si buscar un código muestra un producto pero los rubros no lo cuentan, el
     * selector de filtros miente sobre lo que hay en pantalla.
     */
    @Query(
        """
        SELECT clase, COUNT(*) AS total FROM products
        WHERE (:query = '' OR nombreNormalizado LIKE '%' || :query || '%' ESCAPE '\'
                      OR barcode = :barcodeExacto)
        GROUP BY clase ORDER BY COUNT(*) DESC
        """
    )
    fun conteoPorClaseFlow(query: String, barcodeExacto: String): Flow<List<ClaseConteo>>

    @Query("SELECT * FROM products WHERE localId = :id")
    fun byIdFlow(id: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun byBarcode(barcode: String): ProductEntity?

    @Query("SELECT COUNT(*) FROM products")
    fun countFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Query("SELECT * FROM products")
    suspend fun all(): List<ProductEntity>

    /**
     * Borra solo el enriquecimiento de la API oficial y conserva la identidad
     * de la fila (`localId`, `repoId`, nombre, clase, precio Bs, imagen del
     * repo), así favoritos y carrito siguen apuntando a los mismos productos.
     * Sirve para reparar bases con mapeos viejos: el próximo enrich reasigna
     * `apiId`/barcode/CEC por nombre o barcode en vez de quedar pegado a un
     * match equivocado que ya está en la tabla.
     */
    @Query("""
        UPDATE products SET
          apiId = NULL,
          barcode = NULL,
          categoria = NULL,
          marca = NULL,
          presentacion = NULL,
          imagenGrandeUrl = NULL,
          precioCec = NULL,
          precioAnteriorCec = NULL,
          updatedAt = NULL,
          fuente = CASE WHEN repoId IS NULL THEN 'api' ELSE 'repo' END
    """)
    suspend fun clearEnrichment()

    /** Recalcula el Bs de las filas solo-API cuando cambia la tasa oficial. */
    @Query("UPDATE products SET precioBs = COALESCE(precioCec, 0.0) * :tasa WHERE repoId IS NULL")
    suspend fun updateApiOnlyBs(tasa: Double)

    @Query("DELETE FROM products WHERE localId IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Upsert
    suspend fun upsertAll(items: List<ProductEntity>)

}

@Dao
interface FavoriteDao {
    @Query("SELECT productId FROM favorites")
    fun idsFlow(): Flow<List<Long>>

    @Query("SELECT * FROM favorites")
    suspend fun all(): List<FavoriteEntity>

    @Query(
        """
        SELECT p.* FROM products p JOIN favorites f ON f.productId = p.localId
        ORDER BY f.addedAt DESC
        """
    )
    fun favoritosConProductosFlow(): Flow<List<ProductEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE productId = :id)")
    suspend fun isFavorite(id: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE productId = :id)")
    fun isFavoriteFlow(id: Long): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(item: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE productId = :id")
    suspend fun remove(id: Long)
}

@Dao
interface CartDao {
    @Query(
        """
        SELECT c.productId AS productId, c.quantity AS quantity, p.nombre AS nombre,
               p.precioBs AS precioBs, p.precioCec AS precioCec
        FROM cart_items c JOIN products p ON p.localId = c.productId
        ORDER BY c.addedAt
        """
    )
    fun itemsWithProductFlow(): Flow<List<CartLine>>

    @Upsert
    suspend fun upsert(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clear()

    @Query("SELECT quantity FROM cart_items WHERE productId = :id")
    fun quantityOfFlow(id: Long): Flow<Int?>

    @Query("SELECT * FROM cart_items")
    suspend fun all(): List<CartItemEntity>

    @Query("SELECT COUNT(*) FROM cart_items")
    fun countFlow(): Flow<Int>

    /** Unidades totales, no líneas: el badge del carrito suma `quantity`. */
    @Query("SELECT COALESCE(SUM(quantity), 0) FROM cart_items")
    fun unitsCountFlow(): Flow<Int>

    @Query("SELECT productId, quantity FROM cart_items")
    fun quantitiesFlow(): Flow<List<CartCantidad>>
}

/** Fila de conteo por clase (para el selector de filtros con conteo por opción). */
data class ClaseConteo(
    val clase: String,
    val total: Int,
)

/** Proyección productId → cantidad (mapa para steppers de tarjeta). */
data class CartCantidad(
    val productId: Long,
    val quantity: Int,
)

data class CartLine(
    val productId: Long,
    val quantity: Int,
    val nombre: String,
    val precioBs: Double,
    /** Precio en dólares (USD). Null mientras la API oficial no haya enriquecido. */
    val precioCec: Double?,
)

@Dao
interface MetaDao {
    @Upsert
    suspend fun put(item: MetaEntity)

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM meta WHERE `key` = :key")
    fun valueFlow(key: String): Flow<String?>
}
