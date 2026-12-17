package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.ui.catalog.decidirScrollBusqueda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Scroll al cambiar la búsqueda asentada; proceso muerto no pisa la posición previa. */
class ScrollBusquedaTest {

    @Test
    fun `empezar una busqueda guarda el punto de partida y va al inicio`() {
        val decision = decidirScrollBusqueda(
            consultaAnterior = "",
            consultaNueva = "leche",
            indiceActual = 60,
            posicionPrevia = null,
        )
        assertEquals(0L, decision.destino!!.toLong())
        assertEquals(60L, decision.posicionPrevia!!.toLong())
    }

    @Test
    fun `limpiar la busqueda vuelve al punto de partida`() {
        val decision = decidirScrollBusqueda(
            consultaAnterior = "leche",
            consultaNueva = "",
            indiceActual = 3,
            posicionPrevia = 60,
        )
        assertEquals(60L, decision.destino!!.toLong())
        assertNull(decision.posicionPrevia)
    }

    @Test
    fun `borrar una letra no mueve ni consume el punto de partida`() {
        val decision = decidirScrollBusqueda(
            consultaAnterior = "leche",
            consultaNueva = "lech",
            indiceActual = 8,
            posicionPrevia = 60,
        )
        assertNull(decision.destino)
        assertEquals(60L, decision.posicionPrevia!!.toLong())
    }

    @Test
    fun `una busqueda restaurada no se pisa con la posicion de los resultados`() {
        // Proceso muerto: la posición previa ya existe y no se pisa con resultados.
        val decision = decidirScrollBusqueda(
            consultaAnterior = "",
            consultaNueva = "leche",
            indiceActual = 12,
            posicionPrevia = 60,
        )
        assertNull(decision.destino)
        assertEquals(60L, decision.posicionPrevia!!.toLong())
    }

    @Test
    fun `limpiar sin punto de partida va al inicio`() {
        val decision = decidirScrollBusqueda(
            consultaAnterior = "leche",
            consultaNueva = "",
            indiceActual = 0,
            posicionPrevia = null,
        )
        assertEquals(0L, decision.destino!!.toLong())
        assertNull(decision.posicionPrevia)
    }

    @Test
    fun `la misma consulta no mueve nada`() {
        val decision = decidirScrollBusqueda(
            consultaAnterior = "leche",
            consultaNueva = "leche",
            indiceActual = 9,
            posicionPrevia = 60,
        )
        assertNull(decision.destino)
        assertEquals(60L, decision.posicionPrevia!!.toLong())
    }
}
