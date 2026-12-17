package com.dusk0382.cecosesolaprecios

import com.dusk0382.cecosesolaprecios.ui.theme.Paleta
import com.dusk0382.cecosesolaprecios.ui.theme.ratioContraste
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pares que la app realmente pinta; si un cambio falla AA, CI se pone rojo. */
class TemaContrasteTest {

    /** Cuerpo de texto: WCAG AA exige 4.5:1. */
    private val AA_TEXTO = 4.5

    /** Texto grande (>=24sp, o >=18.66sp en negrita) e interfaz: 3:1. */
    private val AA_GRANDE = 3.0

    private fun verificar(nombre: String, primerPlano: Long, fondo: Long, minimo: Double) {
        val ratio = ratioContraste(primerPlano, fondo)
        assertTrue(
            "$nombre: ${"%.2f".format(ratio)}:1 (se exige $minimo:1)",
            ratio >= minimo,
        )
    }

    @Test
    fun `tema claro cumple AA en los pares que usa la app`() {
        // Texto sobre superficies
        verificar("onSurface sobre surface", Paleta.SobreSuperficieClaro, Paleta.SuperficieClaro, AA_TEXTO)
        verificar("onSurfaceVariant sobre surface", Paleta.SobreSuperficieVarianteClaro, Paleta.SuperficieClaro, AA_TEXTO)
        verificar("onSurface sobre surfaceContainerHigh", Paleta.SobreSuperficieClaro, Paleta.SuperficieMediaClaro, AA_TEXTO)
        verificar("onSurfaceVariant sobre surfaceContainerHigh", Paleta.SobreSuperficieVarianteClaro, Paleta.SuperficieMediaClaro, AA_TEXTO)
        verificar("onSurface sobre surfaceContainerHighest", Paleta.SobreSuperficieClaro, Paleta.SuperficieMaximaClaro, AA_TEXTO)
        verificar("onSurfaceVariant sobre surfaceContainerHighest", Paleta.SobreSuperficieVarianteClaro, Paleta.SuperficieMaximaClaro, AA_TEXTO)

        // Acción primaria: relleno naranja con tinta oscura, NO blanco
        verificar("onPrimary sobre primary (botón)", Paleta.TintaSobreMarca, Paleta.NaranjaMarca, AA_TEXTO)
        verificar("onPrimaryContainer sobre primaryContainer", Paleta.SobreMarcaContenedorClaro, Paleta.MarcaContenedorClaro, AA_TEXTO)

        // Precio y apoyos
        verificar("acento de precio sobre surface", Paleta.AcentoPrecioClaro, Paleta.SuperficieClaro, AA_TEXTO)
        verificar("acento de precio sobre surfaceContainerHighest", Paleta.AcentoPrecioClaro, Paleta.SuperficieMaximaClaro, AA_TEXTO)
        verificar("precio que sube", Paleta.SubeClaro, Paleta.SuperficieClaro, AA_TEXTO)
        verificar("precio que baja", Paleta.BajaClaro, Paleta.SuperficieClaro, AA_TEXTO)

        // Secundario/terciario
        verificar("onSecondary sobre secondary", Paleta.SobreSecundarioClaro, Paleta.SecundarioClaro, AA_TEXTO)
        verificar("onSecondaryContainer sobre secondaryContainer", Paleta.SobreSecundarioContenedorClaro, Paleta.SecundarioContenedorClaro, AA_TEXTO)
        verificar("onTertiary sobre tertiary", Paleta.SobreTerciarioClaro, Paleta.TerciarioClaro, AA_TEXTO)
        verificar("onTertiaryContainer sobre tertiaryContainer", Paleta.SobreTerciarioContenedorClaro, Paleta.TerciarioContenedorClaro, AA_TEXTO)
        verificar("onError sobre error", Paleta.SobreErrorClaro, Paleta.ErrorClaro, AA_TEXTO)
        verificar("onErrorContainer sobre errorContainer", Paleta.SobreErrorContenedorClaro, Paleta.ErrorContenedorClaro, AA_TEXTO)

        // Bordes e interfaz: 3:1
        verificar("outline sobre surface (borde)", Paleta.ContornoClaro, Paleta.SuperficieClaro, AA_GRANDE)
    }

    @Test
    fun `tema oscuro cumple AA en los pares que usa la app`() {
        verificar("onSurface sobre surface", Paleta.SobreSuperficieOscuro, Paleta.SuperficieOscura, AA_TEXTO)
        verificar("onSurfaceVariant sobre surface", Paleta.SobreSuperficieVarianteOscuro, Paleta.SuperficieOscura, AA_TEXTO)
        verificar("onSurface sobre surfaceContainerHigh", Paleta.SobreSuperficieOscuro, Paleta.SuperficieMediaOscura, AA_TEXTO)
        verificar("onSurfaceVariant sobre surfaceContainerHigh", Paleta.SobreSuperficieVarianteOscuro, Paleta.SuperficieMediaOscura, AA_TEXTO)
        verificar("onSurface sobre surfaceContainerHighest", Paleta.SobreSuperficieOscuro, Paleta.SuperficieMaximaOscura, AA_TEXTO)
        verificar("onSurfaceVariant sobre surfaceContainerHighest", Paleta.SobreSuperficieVarianteOscuro, Paleta.SuperficieMaximaOscura, AA_TEXTO)

        verificar("onPrimary sobre primary (botón)", Paleta.TintaSobreMarca, Paleta.NaranjaOscuro, AA_TEXTO)
        verificar("onPrimaryContainer sobre primaryContainer", Paleta.SobreMarcaContenedorOscuro, Paleta.MarcaContenedorOscuro, AA_TEXTO)

        verificar("acento de precio sobre surface", Paleta.AcentoPrecioOscuro, Paleta.SuperficieOscura, AA_TEXTO)
        verificar("acento de precio sobre surfaceContainerHighest", Paleta.AcentoPrecioOscuro, Paleta.SuperficieMaximaOscura, AA_TEXTO)
        verificar("precio que sube", Paleta.SubeOscuro, Paleta.SuperficieOscura, AA_TEXTO)
        verificar("precio que baja", Paleta.BajaOscuro, Paleta.SuperficieOscura, AA_TEXTO)

        verificar("onSecondary sobre secondary", Paleta.SobreSecundarioOscuro, Paleta.SecundarioOscuro, AA_TEXTO)
        verificar("onSecondaryContainer sobre secondaryContainer", Paleta.SobreSecundarioContenedorOscuro, Paleta.SecundarioContenedorOscuro, AA_TEXTO)
        verificar("onTertiary sobre tertiary", Paleta.SobreTerciarioOscuro, Paleta.TerciarioOscuro, AA_TEXTO)
        verificar("onTertiaryContainer sobre tertiaryContainer", Paleta.SobreTerciarioContenedorOscuro, Paleta.TerciarioContenedorOscuro, AA_TEXTO)
        verificar("onError sobre error", Paleta.SobreErrorOscuro, Paleta.ErrorOscuro, AA_TEXTO)
        verificar("onErrorContainer sobre errorContainer", Paleta.SobreErrorContenedorOscuro, Paleta.ErrorContenedorOscuro, AA_TEXTO)

        verificar("outline sobre surface (borde)", Paleta.ContornoOscuro, Paleta.SuperficieOscura, AA_GRANDE)
    }

    @Test
    fun `el naranja de marca nunca lleva texto blanco`() {
        // Blanco sobre #FD4902 da 3.43:1: falla AA; onPrimary es tinta oscura.
        val blancoSobreMarca = ratioContraste(0xFFFFFFFFL, Paleta.NaranjaMarca)
        assertTrue(
            "blanco sobre el naranja de marca da ${"%.2f".format(blancoSobreMarca)}:1; por eso onPrimary es TintaSobreMarca",
            blancoSobreMarca < AA_TEXTO,
        )
        verificar("tinta sobre el naranja de marca", Paleta.TintaSobreMarca, Paleta.NaranjaMarca, AA_TEXTO)
    }

    @Test
    fun `el precio nunca usa el naranja de marca como color de texto`() {
        // `primary` es relleno, no texto; el precio usa LocalColoresPrecio.acento.
        val precio = Paleta.AcentoPrecioClaro
        val superficie = Paleta.SuperficieClaro
        val mayor = Paleta.SuperficieMaximaClaro

        verificar("acento de precio sobre surface", precio, superficie, AA_TEXTO)
        verificar("acento de precio sobre surfaceContainerHighest", precio, mayor, AA_TEXTO)

        // Naranja de marca sobre surface da 3.26:1: texto grande sí, cuerpo no.
        assertTrue(
            "el naranja de marca como texto de precio da " +
                "${"%.2f".format(ratioContraste(Paleta.NaranjaMarca, superficie))}:1 sobre " +
                "surface: no llega al 4.5:1 de cuerpo, usá LocalColoresPrecio.acento",
            ratioContraste(Paleta.NaranjaMarca, superficie) < AA_TEXTO,
        )

        // Sobre el contenedor de imagen da 2.75:1: ni para icono de 20 dp.
        assertTrue(
            "el naranja de marca sobre el contenedor de la imagen da " +
                "${"%.2f".format(ratioContraste(Paleta.NaranjaMarca, mayor))}:1: " +
                "no alcanza ni para un icono de 20 dp",
            ratioContraste(Paleta.NaranjaMarca, mayor) < AA_GRANDE,
        )

        assertTrue(
            "el acento de precio debería ir sobrado sobre superficie, no justo",
            ratioContraste(precio, superficie) > 5.0,
        )
    }

    @Test
    fun `el acento de precio se lee igual en tema claro y oscuro`() {
        // El precio debe cumplir 4.5:1 también en oscuro.
        verificar(
            "acento de precio sobre surface (claro)",
            Paleta.AcentoPrecioClaro, Paleta.SuperficieClaro, AA_TEXTO,
        )
        verificar(
            "acento de precio sobre surface (oscuro)",
            Paleta.AcentoPrecioOscuro, Paleta.SuperficieOscura, AA_TEXTO,
        )
        verificar(
            "acento de precio sobre surfaceContainerHighest (oscuro)",
            Paleta.AcentoPrecioOscuro, Paleta.SuperficieMaximaOscura, AA_TEXTO,
        )
    }

    @Test
    fun `el corazon se lee sobre el plato de imagen en los dos temas`() {
        // Plato claro en ambos temas; el corazón pisa el plato, no la superficie.
        verificar("tinta sobre plato de imagen", Paleta.TintaSobrePlato, Paleta.PlatoImagen, AA_TEXTO)
    }

    @Test
    fun `las superficies distinguen niveles sin depender de sombras`() {
        // Jerarquía por tono: los niveles de superficie deben ser distintos.
        assertTrue(
            "surfaceContainerHigh debe diferenciarse de surface en claro",
            Paleta.SuperficieAltaClaro != Paleta.SuperficieClaro,
        )
        assertTrue(
            "surfaceContainerHighest debe diferenciarse de surfaceContainerHigh en claro",
            Paleta.SuperficieMaximaClaro != Paleta.SuperficieAltaClaro,
        )
        assertTrue(
            "surfaceContainerHigh debe diferenciarse de surface en oscuro",
            Paleta.SuperficieMediaOscura != Paleta.SuperficieOscura,
        )
        assertTrue(
            "surfaceContainerHighest debe diferenciarse de surfaceContainerHigh en oscuro",
            Paleta.SuperficieMaximaOscura != Paleta.SuperficieMediaOscura,
        )
        assertTrue(
            "surfaceContainer al oscuro debe diferenciarse del fondo",
            Paleta.SuperficieAltaOscura != Paleta.SuperficieOscura,
        )
    }
}
