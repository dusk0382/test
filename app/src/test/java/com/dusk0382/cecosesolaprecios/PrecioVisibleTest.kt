package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode
import com.dusk0382.cecosesolaprecios.ui.common.LineaPrecio
import com.dusk0382.cecosesolaprecios.ui.common.importeDe
import com.dusk0382.cecosesolaprecios.ui.common.preciosDe
import com.dusk0382.cecosesolaprecios.ui.common.totalesCarrito
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrecioVisibleTest {

    @Test
    fun `ambas monedas muestra USD principal y Bs secundario cuando existe CEC`() {
        val p = preciosDe(precioBs = 2359.80, precioCec = 2.51, modo = CurrencyMode.BOTH)
        assertEquals("USD", p.principal.moneda)
        assertEquals(2.51, p.principal.valor, 0.001)
        assertEquals("Bs", p.secundario?.moneda)
        assertEquals(2359.80, p.secundario?.valor ?: 0.0, 0.001)
    }

    @Test
    fun `sin CEC ninguna modalidad inventa un precio en dolares`() {
        val ambas = preciosDe(precioBs = 855.0, precioCec = null, modo = CurrencyMode.BOTH)
        assertEquals("Bs", ambas.principal.moneda)
        assertNull(ambas.secundario)

        val usd = preciosDe(precioBs = 855.0, precioCec = null, modo = CurrencyMode.USD)
        assertEquals("Bs", usd.principal.moneda)
        assertNull(usd.secundario)
    }

    @Test
    fun `modo USD y modo BS respetan la moneda pedida`() {
        val usd = preciosDe(precioBs = 2359.80, precioCec = 2.51, modo = CurrencyMode.USD)
        assertEquals("USD", usd.principal.moneda)
        assertNull(usd.secundario)

        val bs = preciosDe(precioBs = 2359.80, precioCec = 2.51, modo = CurrencyMode.BS)
        assertEquals("Bs", bs.principal.moneda)
        assertNull(bs.secundario)
    }

    @Test
    fun `importe multiplica principal y secundario por la cantidad`() {
        val imp = importeDe(precioBs = 1000.0, precioCec = 2.0, cantidad = 3, modo = CurrencyMode.BOTH)
        assertEquals(6.0, imp.principal.valor, 0.001)
        assertEquals(3000.0, imp.secundario?.valor ?: 0.0, 0.001)
    }

    @Test
    fun `carrito completo en ambas monedas muestra total USD y Bs`() {
        val lineas = listOf(
            LineaPrecio(precioBs = 1000.0, precioCec = 2.0, cantidad = 2),
            LineaPrecio(precioBs = 500.0, precioCec = 1.0, cantidad = 1),
        )
        val total = totalesCarrito(lineas, CurrencyMode.BOTH)!!
        assertEquals("USD", total.principal.moneda)
        assertEquals(5.0, total.principal.valor, 0.001)
        assertEquals("Bs", total.secundario?.moneda)
        assertEquals(2500.0, total.secundario?.valor ?: 0.0, 0.001)
        assertFalse(total.faltanUsd)
    }

    @Test
    fun `carrito mixto nunca suma monedas distintas`() {
        val lineas = listOf(
            LineaPrecio(precioBs = 1000.0, precioCec = 2.0, cantidad = 1),
            LineaPrecio(precioBs = 500.0, precioCec = null, cantidad = 1),
        )
        val total = totalesCarrito(lineas, CurrencyMode.BOTH)!!
        assertEquals("Bs", total.principal.moneda)
        assertEquals(1500.0, total.principal.valor, 0.001)
        assertNull(total.secundario)
        assertTrue(total.faltanUsd)

        val totalUsd = totalesCarrito(lineas, CurrencyMode.USD)!!
        assertEquals("Bs", totalUsd.principal.moneda)
        assertTrue(totalUsd.faltanUsd)

        val totalBs = totalesCarrito(lineas, CurrencyMode.BS)!!
        assertEquals("Bs", totalBs.principal.moneda)
        assertFalse(totalBs.faltanUsd)
    }

    @Test
    fun `carrito vacio no tiene total`() {
        assertNull(totalesCarrito(emptyList(), CurrencyMode.BOTH))
    }
}
