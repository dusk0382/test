package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.remote.dto.GraphqlEnvelope
import com.dusk0382.cecosesolaprecios.data.remote.dto.PayloadOficial
import com.dusk0382.cecosesolaprecios.data.repository.barcodeDeConsulta
import com.dusk0382.cecosesolaprecios.data.repository.consultaDeBusqueda
import com.dusk0382.cecosesolaprecios.data.repository.escaparLike
import java.io.BufferedReader
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Puertas de las transformaciones puras de búsqueda. */
class BusquedaTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `la consulta se normaliza como la columna donde se busca`() {
        assertEquals("limon", consultaDeBusqueda("Limón"))
        assertEquals("leche", consultaDeBusqueda("  LECHE  "))
        assertEquals("", consultaDeBusqueda(""))
    }

    @Test
    fun `los comodines de LIKE se escapan`() {
        // Sin escapar, % trae el catálogo y _ cualquier carácter; "100%" es normal.
        assertEquals("100\\%", escaparLike("100%"))
        assertEquals("a\\_b", escaparLike("a_b"))
        assertEquals("c\\\\d", escaparLike("c\\d"))
        assertEquals("limon", escaparLike("limon"))
    }

    @Test
    fun `la barra invertida se escapa antes que los comodines`() {
        // Orden: primero \\; si no, la barra ya escapada se vuelve a escapar.
        val escapado = escaparLike("\\%")
        assertEquals(3, escapado.count { it == '\\' })
        assertTrue("debe terminar en %", escapado.endsWith("%"))
    }

    @Test
    fun `un barcode de 8 a 14 digitos se reconoce`() {
        assertEquals("7591082000307", barcodeDeConsulta("7591082000307"))
        assertEquals("12345670", barcodeDeConsulta("12345670"))
        assertEquals("012345678905", barcodeDeConsulta("012345678905"))
        assertEquals("12345678901234", barcodeDeConsulta("12345678901234"))
    }

    @Test
    fun `la consulta con espacios se trimea`() {
        assertEquals("7591082000307", barcodeDeConsulta("  7591082000307  "))
        assertEquals("012345678905", barcodeDeConsulta(" 012345678905 "))
        assertEquals("12345678901234", barcodeDeConsulta("\t12345678901234\n"))
    }

    @Test
    fun `un numero que no es un barcode no se trata como barcode`() {
        // 4 dígitos puede ser año o precio, no barcode.
        assertEquals("", barcodeDeConsulta("2026"))
        assertEquals("", barcodeDeConsulta("1234"))
        assertEquals("", barcodeDeConsulta(""))
        assertEquals("", barcodeDeConsulta("123456"))
        assertEquals("", barcodeDeConsulta("1234567"))
        assertEquals("", barcodeDeConsulta("75910820003AB"))
        // Ceros de relleno de la API.
        assertEquals("", barcodeDeConsulta("00000000"))
        assertEquals("", barcodeDeConsulta("0000000000000"))
        assertEquals("", barcodeDeConsulta("0000000000000000000000"))
    }

/** Ata barcode de consulta al fixture real; sin barcodes la rama quedaría muerta. */
    @Test
    fun `el barcode del fixture real se reconoce como consulta`() {
        val inner = json.decodeFromString(
            GraphqlEnvelope.serializer(),
            javaClass.classLoader!!.getResourceAsStream("fixtures/downloadfile_graphql.json")!!
                .bufferedReader().use(BufferedReader::readText),
        ).data!!.downloadFile!!
        val payload = json.decodeFromString(PayloadOficial.serializer(), inner)
        val galleta = payload.products!!.first { it.model.name == "Galleta Maria Puig" }.model

        val barcode = galleta.barcode!!
        assertEquals("EAN-13 en el fixture real", 13, barcode.length)
        assertEquals(barcode, barcodeDeConsulta(barcode))
        assertTrue(
            "el fixture no tiene barcodes para la mayoría de los productos",
            payload.products!!.count { it.model.barcode?.isNotBlank() == true } > 400,
        )
    }
}
