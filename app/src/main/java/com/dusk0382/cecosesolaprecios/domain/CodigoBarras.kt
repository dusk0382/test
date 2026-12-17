package com.dusk0382.cecosesolaprecios.domain

/**
 * Solo EAN-8, UPC-A, EAN-13 o GTIN-14 reales. La API usa ceros como relleno y
 * hay códigos internos de 7 dígitos que no son EAN: aceptarlos mezcla productos.
 */
fun esBarcodeValido(valor: String?): Boolean {
    val limpio = valor?.trim().orEmpty()
    return limpio.length in 8..14 &&
        limpio.all { it.isDigit() } &&
        limpio.any { it != '0' }
}
