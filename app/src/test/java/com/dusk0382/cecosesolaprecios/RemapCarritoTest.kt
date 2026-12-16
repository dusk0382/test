package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.local.CartItemEntity
import com.dusk0382.cecosesolaprecios.data.repository.remapearCarrito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemapCarritoTest {

    private fun item(id: Long, qty: Int, at: Long) = CartItemEntity(id, qty, at)

    @Test
    fun `dos filas viejas que caen en el mismo producto suman cantidades`() {
        val cambios = remapearCarrito(
            listOf(item(10, 2, 100), item(11, 3, 200)),
            mapOf(10L to 5L, 11L to 5L),
        )

        assertEquals(setOf(10L, 11L), cambios.borrar)
        assertEquals(listOf(CartItemEntity(5, 5, 100)), cambios.upsert)
    }

    @Test
    fun `un producto que ya estaba en el carrito suma en vez de pisar`() {
        val cambios = remapearCarrito(
            listOf(item(5, 1, 50), item(10, 2, 100)),
            mapOf(10L to 5L),
        )

        assertEquals(setOf(10L), cambios.borrar)
        assertEquals(listOf(CartItemEntity(5, 3, 50)), cambios.upsert)
    }

    @Test
    fun `destino nulo borra y el que no cambia no se reescribe`() {
        val cambios = remapearCarrito(
            listOf(item(10, 2, 100), item(7, 4, 50)),
            mapOf(10L to null),
        )

        assertEquals(setOf(10L), cambios.borrar)
        assertTrue(cambios.upsert.isEmpty())
    }
}
