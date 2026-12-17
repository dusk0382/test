package com.dusk0382.cecosesolaprecios.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Fila única por producto fusionada de repo (precios.json) y api (GraphQL oficial). */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,
    val repoId: String? = null,
    val apiId: String? = null,

    val nombre: String,
    val nombreNormalizado: String,
    /** Rubro derivado al insertar, no en UI: filtra por columna indexable. */
    val clase: String = "Otros",
    val precioBs: Double,
    val imagenUrl: String? = null,

    // — enriquecimiento (solo API oficial) —
    val categoria: String? = null,
    val marca: String? = null,
    val presentacion: String? = null,
    val barcode: String? = null,
    val imagenGrandeUrl: String? = null,
    /** Precio CEC (≈ USD 1:1). */
    val precioCec: Double? = null,
    /** Variación % sobre CEC de ambos lados; Bs solo para mostrar. */
    val precioAnteriorCec: Double? = null,
    val updatedAt: String? = null,

    val fuente: String = "repo",
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val productId: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: Long,
    val quantity: Int = 1,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)

object MetaKeys {
    const val REPO_DATE = "repo_fecha_actualizacion"
    const val API_VERSION = "api_priceListVersion"
    const val API_SYNC_AT = "api_sync_at"
    const val API_RATE_VED = "api_rate_ved_per_cec"
    const val BRANCHES_JSON = "api_branches_json"
    const val CATALOG_REBUILD = "catalog_rebuild_version"
    const val MIRROR_ID_SCHEME = "mirror_id_scheme"
}
