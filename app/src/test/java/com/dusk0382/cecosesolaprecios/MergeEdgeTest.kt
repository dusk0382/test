package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.repository.ApiEnriquecido
import com.dusk0382.cecosesolaprecios.data.repository.MergeEngine
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Matching apiId -> barcode -> nombre: un apiId mal asignado no se corrige con
 * enrich (por eso resetEnrichment limpia y rematchea). `enq` duplicado de MergeTest.
 */
class MergeEdgeTest {

    private fun enq(
        id: String,
        nombre: String,
        barcode: String? = null,
        cec: Double = 1.0,
    ) = ApiEnriquecido(
        apiId = id,
        nombre = nombre,
        precioCec = cec,
        precioAnteriorCec = cec * 0.9,
        categoria = "confiteria",
        marca = "Puig",
        presentacion = "250gr",
        barcode = barcode,
        imagen = "https://x/$id.png",
        updatedAt = "2026-09-12",
    )

    @Test
    fun `un enriquecido con otro nombre matchea por barcode y recalcula el precio`() {
        val soloApi = ProductEntity(
            localId = 21,
            repoId = null,
            apiId = null,
            nombre = "Nombre que trajo el escaneo",
            nombreNormalizado = "nombre que trajo el escaneo",
            precioBs = 10.0,
            barcode = "12345670",
            fuente = "api",
        )
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("501", "Nombre oficial distinto", barcode = "12345670", cec = 2.0)),
            listOf(soloApi),
            tasaVedPorCec = 800.0,
        )

        assertEquals(1, filas.size)
        val f = filas[0]
        // Solo el barcode coincide.
        assertEquals(21L, f.localId)
        assertEquals("501", f.apiId)
        assertEquals("12345670", f.barcode)
        assertEquals("Nombre oficial distinto", f.nombre)
        // Fila sin repoId: Bs se deriva de CEC * tasa, no conserva el 10.0 viejo.
        assertEquals(2.0 * 800.0, f.precioBs, 0.001)
        assertEquals("api", f.fuente)
    }

    @Test
    fun `nombres repetidos enriquecen todas las filas sin crear duplicados`() {
        val primera = ProductEntity(
            localId = 1,
            repoId = "10",
            nombre = "Jabon De Bano Dalan 125gr",
            nombreNormalizado = "jabon de bano dalan 125gr",
            precioBs = 855.0,
            fuente = "repo",
        )
        val segunda = primera.copy(localId = 2, repoId = "11", precioBs = 860.0)

        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(
                enq("501", "Jabon De Bano Dalan 125gr", cec = 1.0),
                enq("502", "Jabon De Bano Dalan 125gr", cec = 1.1),
            ),
            listOf(primera, segunda),
            tasaVedPorCec = 800.0,
        )

        assertEquals(2, filas.size)
        assertEquals(setOf(1L, 2L), filas.map { it.localId }.toSet())
        assertEquals("501", filas.first { it.localId == 1L }.apiId)
        assertEquals("502", filas.first { it.localId == 2L }.apiId)
    }

    @Test
    fun `una fila reclamada por barcode no se reutiliza por nombre`() {
        val conBarcode = ProductEntity(
            localId = 1,
            repoId = "1",
            nombre = "Producto X",
            nombreNormalizado = "producto x",
            precioBs = 100.0,
            barcode = "12345670",
            fuente = "repo",
        )
        val sinBarcode = conBarcode.copy(localId = 2, repoId = "2", barcode = null)

        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(
                enq("501", "Producto X", barcode = "12345670", cec = 1.0),
                enq("502", "Producto X", cec = 1.0),
            ),
            listOf(conBarcode, sinBarcode),
            tasaVedPorCec = 100.0,
        )

        assertEquals(2, filas.size)
        assertEquals(setOf(1L, 2L), filas.map { it.localId }.toSet())
        assertEquals("501", filas.first { it.localId == 1L }.apiId)
        assertEquals("502", filas.first { it.localId == 2L }.apiId)
    }

    @Test
    fun `filasDesdeRepo reparte nombres repetidos entre filas existentes`() {
        val dto = com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto(
            fechaActualizacion = "2026-12-14 00:00:00",
            totalProductos = 2,
            productos = listOf(
                com.dusk0382.cecosesolaprecios.data.remote.dto.ProductoRepoDto("a", "Producto X", 100.0),
                com.dusk0382.cecosesolaprecios.data.remote.dto.ProductoRepoDto("b", "Producto X", 200.0),
            ),
        )
        val cinco = ProductEntity(
            localId = 5,
            nombre = "Producto X",
            nombreNormalizado = "producto x",
            precioBs = 100.0,
            fuente = "api",
        )
        val seis = cinco.copy(localId = 6, precioBs = 200.0)

        val filas = MergeEngine.filasDesdeRepo(dto, listOf(cinco, seis))

        assertEquals(2, filas.size)
        assertEquals(5L, filas.first { it.repoId == "a" }.localId)
        assertEquals(6L, filas.first { it.repoId == "b" }.localId)
    }

    @Test
    fun `el matching por apiId tiene prioridad y conserva el localId`() {
        val existente = ProductEntity(
            localId = 34,
            repoId = null,
            apiId = "77",
            nombre = "Nombre anterior",
            nombreNormalizado = "nombre anterior",
            precioBs = 0.0,
            fuente = "api",
        )
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("77", "Nombre nuevo", cec = 1.0)),
            listOf(existente),
            tasaVedPorCec = 800.0,
        )

        assertEquals(1, filas.size)
        assertEquals(34L, filas[0].localId)
        assertEquals("77", filas[0].apiId)
        assertEquals("Nombre nuevo", filas[0].nombre)
    }
}
