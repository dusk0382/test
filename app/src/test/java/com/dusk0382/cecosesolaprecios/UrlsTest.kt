package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.repository.MergeEngine
import com.dusk0382.cecosesolaprecios.domain.aHttps
import java.io.BufferedReader
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Imágenes http de la API -> https; si el fixture no trajera http, aHttps sobraría. */
class UrlsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `una url http pasa a https y una https no se toca`() {
        assertEquals(
            "https://kana.imk.cecosesola.coop/x.png",
            aHttps("http://kana.imk.cecosesola.coop/x.png"),
        )
        assertEquals(
            "https://raw.githubusercontent.com/dusk0382/x/1.jpg",
            aHttps("https://raw.githubusercontent.com/dusk0382/x/1.jpg"),
        )
        // Esquema en mayúsculas: el chequeo no debe fallar.
        assertEquals("https://ejemplo/x.png", aHttps("HTTP://ejemplo/x.png"))
    }

    @Test
    fun `una url que no es http se devuelve igual`() {
        assertEquals("kana.imk.cecosesola.coop/x.png", aHttps("kana.imk.cecosesola.coop/x.png"))
        assertEquals("", aHttps(""))
    }

    /** Tras MergeEngine ninguna imagen puede quedar http: con cleartext prohibido sería rota. */
    @Test
    fun `tras el merge ninguna imagen queda en http`() {
        val inner = json.decodeFromString(
            com.dusk0382.cecosesolaprecios.data.remote.dto.GraphqlEnvelope.serializer(),
            javaClass.classLoader!!.getResourceAsStream("fixtures/downloadfile_graphql.json")!!
                .bufferedReader().use(BufferedReader::readText),
        ).data!!.downloadFile!!
        val payload = json.decodeFromString(
            com.dusk0382.cecosesolaprecios.data.remote.dto.PayloadOficial.serializer(),
            inner,
        )
        val enriquecidos = MergeEngine.enriquecidosDesdePayload(payload)
        val conImagen = enriquecidos.filter { !it.imagen.isNullOrBlank() }
        assertTrue("el fixture deberia traer imágenes", conImagen.isNotEmpty())
        val enHttp = conImagen.filter { it.imagen!!.startsWith("http://", ignoreCase = true) }
        assertTrue(
            "quedaron ${enHttp.size} imágenes en http de ${conImagen.size}: no van a cargar. " +
                "Ejemplos: ${enHttp.take(3).map { it.imagen }}",
            enHttp.isEmpty(),
        )
    }

    @Test
    fun `el fixture real sigue trayendo el http que hay que corregir`() {
        // Si la API dejara de servir http, aHttps() sería un no-op.
        val inner = json.decodeFromString(
            com.dusk0382.cecosesolaprecios.data.remote.dto.GraphqlEnvelope.serializer(),
            javaClass.classLoader!!.getResourceAsStream("fixtures/downloadfile_graphql.json")!!
                .bufferedReader().use(BufferedReader::readText),
        ).data!!.downloadFile!!
        assertTrue(
            "el fixture ya no trae URLs http: la premisa de aHttps() cambio",
            inner.contains("http://kana.imk.cecosesola.coop"),
        )
        // Segundo host de Cecosesola: fue la mayor parte del bug; si desaparece, reevaluar.
        assertTrue(
            "el fixture ya no trae kana.develop.cecosesola.imolko.net; el alcance " +
                "del bug de cleartext cambio y hay que recalcular las 146 imagenes",
            inner.contains("kana.develop.cecosesola.imolko.net"),
        )
    }
}
