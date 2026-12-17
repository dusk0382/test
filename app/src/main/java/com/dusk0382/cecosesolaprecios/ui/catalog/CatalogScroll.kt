package com.dusk0382.cecosesolaprecios.ui.catalog

/**
 * Scroll al cambiar la búsqueda asentada: al empezar va arriba y guarda la
 * posición previa; al borrarla vuelve a esa posición; cambiar entre búsquedas
 * no mueve.
 */
internal data class DecisionScroll(
    val destino: Int?,
    val posicionPrevia: Int?,
)

internal fun decidirScrollBusqueda(
    consultaAnterior: String,
    consultaNueva: String,
    indiceActual: Int,
    posicionPrevia: Int?,
): DecisionScroll = when {
    consultaAnterior == consultaNueva -> DecisionScroll(null, posicionPrevia)

    // Si había posición previa (búsqueda restaurada tras morir proceso), no se pisa.
    consultaAnterior.isBlank() && consultaNueva.isNotBlank() -> DecisionScroll(
        destino = if (posicionPrevia == null) 0 else null,
        posicionPrevia = posicionPrevia ?: indiceActual,
    )

    consultaAnterior.isNotBlank() && consultaNueva.isBlank() ->
        DecisionScroll(posicionPrevia ?: 0, null)

    else -> DecisionScroll(null, posicionPrevia)
}
