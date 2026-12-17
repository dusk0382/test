package com.dusk0382.cecosesolaprecios.domain

/**
 * La API devuelve imágenes en http desde ~55 hosts; subir a https evita
 * allowlist y cleartext (el host del GraphQL es el mismo: inyectar imágenes
 * permitiría inyectar el payload). Los hosts responden https; http redirige 308.
 */
fun aHttps(url: String): String =
    if (url.startsWith("http://", ignoreCase = true)) {
        "https://" + url.substring("http://".length)
    } else {
        url
    }
