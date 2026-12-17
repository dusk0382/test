package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto
import com.dusk0382.cecosesolaprecios.data.remote.dto.ProductoRepoDto
import com.dusk0382.cecosesolaprecios.data.repository.ApiEnriquecido
import com.dusk0382.cecosesolaprecios.data.repository.MergeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MergeTest {

    private fun enq(id: String, nombre: String, barcode: String? = null, cec: Double = 1.0) =
        ApiEnriquecido(
            apiId = id, nombre = nombre, precioCec = cec, precioAnteriorCec = cec * 0.9,
            categoria = "confiteria", marca = "Puig", presentacion = "250gr",
            barcode = barcode, imagen = "https://x/$id.png", updatedAt = "2026-09-12",
        )

    @Test
    fun `enriquecimiento matchea por nombre y conserva precio del repo`() {
        val base = ProductEntity(
            localId = 7,
            repoId = "1",
            nombre = "Galleta Maria Puig",
            nombreNormalizado = "galleta maria puig",
            precioBs = 1365.0,
            fuente = "repo",
        )
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("51", "Galleta Maria Puig", barcode = "7591082000307")),
            listOf(base),
            tasaVedPorCec = 832.49,
        )
        assertEquals(1, filas.size)
        val f = filas[0]
        assertEquals(7L, f.localId)
        assertEquals("ambas", f.fuente)
        assertEquals("7591082000307", f.barcode)
        assertEquals("confiteria", f.categoria)
        assertEquals(1365.0, f.precioBs, 0.001) // Bs canónico del mirror
        assertEquals(0.9, f.precioAnteriorCec!!, 0.001) // delta en CEC
    }

    @Test
    fun `producto solo de la API entra con fuente api`() {
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("999", "Producto Nuevo Sin En Repo")),
            emptyList(),
            tasaVedPorCec = null,
        )
        assertEquals(1, filas.size)
        assertEquals("api", filas[0].fuente)
        // Sin tasa no se inventa Bs; precioCec * 1.0 daba 500x menos.
        assertEquals(0.0, filas[0].precioBs, 0.001)
        assertNull(filas[0].repoId)
    }

    @Test
    fun `una fila solo-API recalcula precioBs al recibir una tasa`() {
        val soloApi = ProductEntity(
            localId = 11,
            repoId = null,
            apiId = "88",
            nombre = "Gelatina Sonrisa Cereza",
            nombreNormalizado = "gelatina sonrisa cereza",
            precioBs = 0.0,
            fuente = "api",
        )
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("88", "Gelatina Sonrisa Cereza", cec = 1.5)),
            listOf(soloApi),
            tasaVedPorCec = 800.0,
        )
        assertEquals(1, filas.size)
        val f = filas[0]
        assertEquals(11L, f.localId)
        assertEquals("api", f.fuente)
        // Sin repoId: CEC * tasa.
        assertEquals(1.5 * 800.0, f.precioBs, 0.001)
    }

    @Test
    fun `una fila solo-API no conserva un precioBs viejo si la tasa cambia`() {
        val soloApi = ProductEntity(
            localId = 12,
            repoId = null,
            apiId = "89",
            nombre = "Gelatina Sonrisa Cereza",
            nombreNormalizado = "gelatina sonrisa cereza",
            precioBs = 1234.0,
            fuente = "api",
        )
        val filas = MergeEngine.filasConEnriquecimiento(
            listOf(enq("89", "Gelatina Sonrisa Cereza", cec = 2.0)),
            listOf(soloApi),
            tasaVedPorCec = 900.0,
        )
        assertEquals(1, filas.size)
        assertEquals(12L, filas[0].localId)
        assertEquals(2.0 * 900.0, filas[0].precioBs, 0.001)
    }

    @Test
    fun `merge del mirror no destruye filas enriquecidas`() {
        val enriquecida = ProductEntity(
            localId = 3,
            repoId = "2",
            apiId = "55",
            nombre = "Mayonesa Mavesa 910gr",
            nombreNormalizado = "mayonesa mavesa 910gr",
            precioBs = 6500.0,
            barcode = "B123",
            fuente = "ambas",
        )
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-09-13 00:00:00",
            totalProductos = 1,
            productos = listOf(
                ProductoRepoDto(id = "2", nombre = "Mayonesa Mavesa 910gr", precio = 6510.0, imagen = null),
            ),
        )
        val filas = MergeEngine.filasDesdeRepo(dto, listOf(enriquecida))
        assertEquals(1, filas.size)
        // Conserva localId para no dejar favoritos huérfanos.
        assertEquals(3L, filas[0].localId)
        assertEquals("B123", filas[0].barcode)
        assertEquals(6510.0, filas[0].precioBs, 0.001)
        assertEquals("55", filas[0].apiId)
    }

    /** Nombres repetidos con id nuevo: el fallback por nombre no debe robar la fila con repoId. */
    @Test
    fun `un nombre repetido no roba la fila del producto que ya tiene repoId`() {
        val existente = ProductEntity(
            localId = 1,
            repoId = "138",
            nombre = "Prestobarba Razormax",
            nombreNormalizado = "prestobarba razormax",
            precioBs = 100.0,
            fuente = "repo",
        )
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-09-13 00:00:00",
            totalProductos = 2,
            productos = listOf(
                ProductoRepoDto(id = "138", nombre = "Prestobarba Razormax", precio = 105.0, imagen = null),
                ProductoRepoDto(id = "392", nombre = "Prestobarba Razormax", precio = 110.0, imagen = null),
            ),
        )
        val filas = MergeEngine.filasDesdeRepo(dto, listOf(existente))

        val actualizada = filas.first { it.repoId == "138" }
        assertEquals(1L, actualizada.localId)
        assertEquals(105.0, actualizada.precioBs, 0.001)
        val nueva = filas.first { it.repoId == "392" }
        assertEquals(0L, nueva.localId) // 0 = sin asignar todavía, la asigna Room
        assertEquals(110.0, nueva.precioBs, 0.001)
    }

    /** Fallback por nombre: fila solo-API que luego aparece en el mirror. */
    @Test
    fun `el fallback por nombre si pega una fila que solo vino de la API`() {
        val soloApi = ProductEntity(
            localId = 9,
            repoId = null,
            apiId = "77",
            nombre = "Gelatina Sonrisa Cereza",
            nombreNormalizado = "gelatina sonrisa cereza",
            precioBs = 0.0,
            fuente = "api",
        )
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-09-13 00:00:00",
            totalProductos = 1,
            productos = listOf(
                ProductoRepoDto(id = "5", nombre = "Gelatina Sonrisa Cereza", precio = 33.0, imagen = null),
            ),
        )
        val filas = MergeEngine.filasDesdeRepo(dto, listOf(soloApi))
        assertEquals(1, filas.size)
        assertEquals(9L, filas[0].localId)
        assertEquals("5", filas[0].repoId)
        assertEquals("ambas", filas[0].fuente)
        assertEquals(33.0, filas[0].precioBs, 0.001)
    }

    @Test
    fun `un producto del mirror con nombre vacio no entra al catalogo`() {
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-10-25 00:00:00",
            totalProductos = 2,
            productos = listOf(
                ProductoRepoDto(id = "1", nombre = "   ", precio = 10.0, imagen = null),
                ProductoRepoDto(id = "2", nombre = "Arroz", precio = 20.0, imagen = null),
            ),
        )
        val filas = MergeEngine.filasDesdeRepo(dto, emptyList())
        assertEquals(1, filas.size)
        assertEquals("Arroz", filas[0].nombre)
    }
}
