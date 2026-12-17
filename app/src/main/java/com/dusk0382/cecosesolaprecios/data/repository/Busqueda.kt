package com.dusk0382.cecosesolaprecios.data.repository

import com.dusk0382.cecosesolaprecios.domain.esBarcodeValido
import com.dusk0382.cecosesolaprecios.domain.normalizarNombre

/** Transformaciones puras de búsqueda, testeables en JVM. */

internal fun consultaDeBusqueda(query: String): String = normalizarNombre(query)

/**
 * Escapa comodines de LIKE (`%`, `_`); el orden importa: primero `\`, después
 * los comodines, o una barra ya escapada se escapa dos veces.
 */
internal fun escaparLike(texto: String): String = texto
    .replace("\\", "\\\\")
    .replace("%", "\\%")
    .replace("_", "\\_")

/**
 * Devuelve el query si es un barcode válido (8–14 dígitos, mismo rango que el
 * escáner); si no, "" para que `barcode = ''` no matchee. Exacto y no LIKE:
 * identificador, no texto, sobre columna sin índice.
 */
internal fun barcodeDeConsulta(query: String): String {
    val cruda = query.trim()
    return if (esBarcodeValido(cruda)) cruda else ""
}
