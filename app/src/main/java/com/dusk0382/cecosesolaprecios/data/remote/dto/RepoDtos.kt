package com.dusk0382.cecosesolaprecios.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PreciosRepoDto(
    @SerialName("fecha_actualizacion") val fechaActualizacion: String,
    /** "api-v1" cuando el mirror usa los _id estables de la API. */
    @SerialName("id_scheme") val idScheme: String? = null,
    @SerialName("total_productos") val totalProductos: Int = 0,
    @SerialName("productos") val productos: List<ProductoRepoDto>,
)

@Serializable
data class ProductoRepoDto(
    @SerialName("id") val id: String,
    @SerialName("nombre") val nombre: String,
    @SerialName("precio") val precio: Double,
    @SerialName("imagen") val imagen: String? = null,
)

fun PreciosRepoDto.validar(): PreciosRepoDto {
    if (productos.isEmpty()) throw java.io.IOException("precios.json vino vacío")
    if (totalProductos > 0 && totalProductos != productos.size) {
        throw java.io.IOException(
            "precios.json: total_productos=$totalProductos pero hay ${productos.size} productos",
        )
    }
    return this
}
