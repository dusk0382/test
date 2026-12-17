package com.dusk0382.cecosesolaprecios.domain

import java.text.Normalizer

// Regex fuera de la función: normalizarNombre corre en cada sync y tecleo.
private val RE_MARCAS = Regex("\\p{InCombiningDiacriticalMarks}+")
private val RE_ESPACIOS = Regex("\\s+")

/** Clave estable de matching y búsqueda: minúsculas, sin acentos, espacios colapsados. */
fun normalizarNombre(s: String): String {
    val sinAcentos = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(RE_MARCAS, "")
    return sinAcentos.lowercase().replace(RE_ESPACIOS, " ").trim()
}
