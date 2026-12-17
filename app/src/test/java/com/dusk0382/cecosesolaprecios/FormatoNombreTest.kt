package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.domain.formatearNombreProducto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regla: todo mayúsculas -> sentence case; mixto intacto para no romper marcas/siglas. */
class FormatoNombreTest {

    @Test
    fun `un nombre enteramente en mayusculas pasa a sentence case`() {
        assertEquals("Abono liquido", formatearNombreProducto("ABONO LIQUIDO"))
        assertEquals("Jabón de baño dalan", formatearNombreProducto("JABÓN DE BAÑO DALAN"))
        assertEquals("Gelatina sonrisa", formatearNombreProducto("GELATINA SONRISA"))
    }

    @Test
    fun `un nombre que ya viene en mixta no se toca`() {
        // Mixto no se toca: PREMIUM sigue igual.
        assertEquals("Aceite de oliva_extra virgen", formatearNombreProducto("Aceite de oliva_extra virgen"))
        assertEquals("Leche PREMIUM", formatearNombreProducto("Leche PREMIUM"))
        assertEquals("Café 100%", formatearNombreProducto("Café 100%"))
    }

    @Test
    fun `colapsa espacios y recorta`() {
        assertEquals("Mayonesa mavesa", formatearNombreProducto("  MAYONESA   MAVESA  "))
    }

    @Test
    fun `no rompe los nombres con numeros ni simbolos`() {
        // Con dígitos sigue detectando mayúscula total (250GR/1LT).
        assertEquals("Galleta maria puig 250gr", formatearNombreProducto("GALLETA MARIA PUIG 250GR"))
        // La fuente no trae tilde; no inventarla.
        assertEquals("Papel higienico 1lt", formatearNombreProducto("PAPEL HIGIENICO 1LT"))
    }

    @Test
    fun `un nombre sin letras no revienta`() {
        assertEquals("250", formatearNombreProducto("250"))
        assertEquals("", formatearNombreProducto(""))
    }

    @Test
    fun `es idempotente`() {
        val crudo = "ARROZ BLANCO TIPO A"
        val una = formatearNombreProducto(crudo)
        assertEquals("Arroz blanco tipo a", una)
        assertEquals(una, formatearNombreProducto(una))
    }

    @Test
    fun `la salida nunca queda vacia si la entrada no lo estaba`() {
        listOf("QUESO BLANCO", "sal", "Leche", "123", "A").forEach { entrada ->
            assertTrue(
                "formatearNombreProducto(\"$entrada\") no debe devolver vacío",
                formatearNombreProducto(entrada).isNotEmpty(),
            )
        }
    }
}
