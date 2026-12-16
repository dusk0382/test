package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.remote.dto.PreciosRepoDto
import com.dusk0382.cecosesolaprecios.data.remote.dto.ProductoRepoDto
import com.dusk0382.cecosesolaprecios.data.remote.dto.validar
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RepoDtosTest {

    @Test
    fun `un mirror vacio se rechaza`() {
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-12-14 00:00:00",
            idScheme = "api-v1",
            totalProductos = 0,
            productos = emptyList(),
        )
        assertThrows(IOException::class.java) { dto.validar() }
    }

    @Test
    fun `un total que no coincide con los productos se rechaza`() {
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-12-14 00:00:00",
            idScheme = "api-v1",
            totalProductos = 3,
            productos = listOf(ProductoRepoDto("1", "Arroz", 20.0)),
        )
        assertThrows(IOException::class.java) { dto.validar() }
    }

    @Test
    fun `un mirror consistente pasa`() {
        val dto = PreciosRepoDto(
            fechaActualizacion = "2026-12-14 00:00:00",
            idScheme = "api-v1",
            totalProductos = 1,
            productos = listOf(ProductoRepoDto("1", "Arroz", 20.0)),
        )
        assertEquals(dto, dto.validar())
    }
}
