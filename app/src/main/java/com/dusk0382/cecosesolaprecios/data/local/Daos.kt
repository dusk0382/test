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
     * Búsqueda + filtro por clases (OR entre clases). `clasesCsv` va como string
     * porque Room no bindea List ni IN de cardinalidad variable; `barcodeExacto`
     * compara exacto (identificador, no texto) y con "" no matchea. `query` llega
     * normalizado y con comodines de LIKE escapados.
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
          -- Desempate estable: mismo precio no intercambia filas en el grid.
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
     * Conteo por clase para la búsqueda actual, sin filtrar por clases ya elegidas
     * (si no, los demás rubros darían 0). Mismo WHERE que `searchFlow`, barcode incluido.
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
     * Borra solo el enriquecimiento y conserva la identidad de la fila: favoritos
     * y carrito siguen apuntando al mismo producto. El próximo enrich reasigna
     * `apiId`/barcode/CEC.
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
               p.precioBs AS precioBs, p.precioCec AS precioCec,
               COALESCE(p.imagenUrl, p.imagenGrandeUrl) AS imagenUrl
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

data class ClaseConteo(
    val clase: String,
    val total: Int,
)

data class CartCantidad(
    val productId: Long,
    val quantity: Int,
)

data class CartLine(
    val productId: Long,
    val quantity: Int,
    val nombre: String,
    val precioBs: Double,
    /** Precio USD; null hasta el enriquecimiento de la API. */
    val precioCec: Double?,
    val imagenUrl: String? = null,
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
