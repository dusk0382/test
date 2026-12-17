package com.dusk0382.cecosesolaprecios.ui.theme

/**
 * Paleta explícita en hex puro y sin dependencias de Compose.
 *
 * Separada de `Color.kt` para que `TemaContrasteTest` calcule los ratios WCAG en
 * la JVM sin arrastrar `androidx.compose.ui.graphics.Color`.
 *
 * El esquema parte del naranja de marca con tonos cálidos en claro y un neutro
 * profundo (no marrón barro) en oscuro. El terciario verde aporta contraste a
 * Escáner y estados seleccionados sin competir con el precio.
 */
internal object Paleta {

    // — marca —
    const val NaranjaMarca = 0xFFFD4902L      // relleno de acción primaria (claro)
    const val NaranjaOscuro = 0xFFFF7A45L     // primario vivo sobre superficie oscura
    const val TintaSobreMarca = 0xFF2A1200L   // 5.17:1 sobre NaranjaMarca
    const val MarcaContenedorClaro = 0xFFFFDBCFL
    const val SobreMarcaContenedorClaro = 0xFF3D0800L
    const val MarcaContenedorOscuro = 0xFF7D2F00L
    const val SobreMarcaContenedorOscuro = 0xFFFFDBCFL
    const val AcentoPrecioClaro = 0xFFB93300L
    const val AcentoPrecioOscuro = 0xFFFFB59BL

    // — plato de imagen —
    const val PlatoImagen = 0xFFFFF8F5L
    const val TintaSobrePlato = 0xFF241A17L

    // — superficies claras —
    const val FondoClaro = 0xFFFFF8F5L
    const val SuperficieClaro = 0xFFFFF8F5L
    const val SuperficieBajaClaro = 0xFFFFFCFAL
    const val SuperficieAltaClaro = 0xFFF8EEE9L
    const val SuperficieMediaClaro = 0xFFF4E7E1L
    const val SuperficieMaximaClaro = 0xFFEFE0DAL
    const val SobreSuperficieClaro = 0xFF231A17L
    const val SobreSuperficieVarianteClaro = 0xFF52413CL
    const val SuperficieVarianteClaro = 0xFFF0DDD5L
    const val ContornoClaro = 0xFF87736BL
    const val ContornoVarianteClaro = 0xFFD8C2B9L
    const val Scrim = 0xFF000000L

    // — secundario y terciario cálidos / verdes —
    const val SecundarioClaro = 0xFF5D4037L
    const val SobreSecundarioClaro = 0xFFFFFFFFL
    const val SecundarioContenedorClaro = 0xFFFFDCCFL
    const val SobreSecundarioContenedorClaro = 0xFF3B0A00L
    const val TerciarioClaro = 0xFF2F6B3FL
    const val SobreTerciarioClaro = 0xFFFFFFFFL
    const val TerciarioContenedorClaro = 0xFFB4F0C2L
    const val SobreTerciarioContenedorClaro = 0xFF00210CL

    // — superficies oscuras —
    const val FondoOscuro = 0xFF120F0EL
    const val SuperficieOscura = 0xFF120F0EL
    const val SuperficieBajaOscura = 0xFF0D0B0AL
    const val SuperficieAltaOscura = 0xFF1F1A18L
    const val SuperficieMediaOscura = 0xFF2A2320L
    const val SuperficieMaximaOscura = 0xFF362D29L
    const val SobreSuperficieOscuro = 0xFFF5EBE5L
    const val SobreSuperficieVarianteOscuro = 0xFFD1BFB7L
    const val SuperficieVarianteOscura = 0xFF4B3D37L
    const val ContornoOscuro = 0xFF9D8B83L
    const val ContornoVarianteOscuro = 0xFF4B3D37L

    const val SecundarioOscuro = 0xFFE7C0B2L
    const val SobreSecundarioOscuro = 0xFF422A22L
    const val SecundarioContenedorOscuro = 0xFF5A3A2FL
    const val SobreSecundarioContenedorOscuro = 0xFFFFDCCFL
    const val TerciarioOscuro = 0xFF9BD8A8L
    const val SobreTerciarioOscuro = 0xFF00391AL
    const val TerciarioContenedorOscuro = 0xFF1C5230L
    const val SobreTerciarioContenedorOscuro = 0xFFB8F2C1L

    // — inversos —
    const val InversaSuperficieClara = 0xFF362F2BL
    const val InversaSobreSuperficieClara = 0xFFFBEEE8L
    const val InversaPrimaryClara = 0xFFFFB59BL
    const val InversaSuperficieOscura = 0xFFF5EBE5L
    const val InversaSobreSuperficieOscura = 0xFF362F2BL
    const val InversaPrimaryOscura = 0xFFB93300L

    // — fijos (misma familia en claro y oscuro) —
    const val FijoPrimary = 0xFFFFDBCFL
    const val FijoPrimaryDim = 0xFFFFB59BL
    const val SobreFijoPrimary = 0xFF3D0800L
    const val SobreFijoPrimaryVariante = 0xFF7D2F00L
    const val FijoSecondary = 0xFFFFDCCFL
    const val FijoSecondaryDim = 0xFFE7C0B2L
    const val SobreFijoSecondary = 0xFF3B0A00L
    const val SobreFijoSecondaryVariante = 0xFF5A3A2FL
    const val FijoTertiary = 0xFFB4F0C2L
    const val FijoTertiaryDim = 0xFF9BD8A8L
    const val SobreFijoTertiary = 0xFF00210CL
    const val SobreFijoTertiaryVariante = 0xFF1C5230L

    // — semántica de variación de precio (misma moneda de un lado a otro) —
    const val SubeClaro = 0xFFBA1A1AL
    const val BajaClaro = 0xFF1B6C34L
    const val SubeOscuro = 0xFFFFB4ABL
    const val BajaOscuro = 0xFF7FD69AL

    // — error —
    const val ErrorClaro = 0xFFBA1A1AL
    const val SobreErrorClaro = 0xFFFFFFFFL
    const val ErrorContenedorClaro = 0xFFFFDAD6L
    const val SobreErrorContenedorClaro = 0xFF410002L
    const val ErrorOscuro = 0xFFFFB4ABL
    const val SobreErrorOscuro = 0xFF690005L
    const val ErrorContenedorOscuro = 0xFF93000AL
    const val SobreErrorContenedorOscuro = 0xFFFFDAD6L
}

/** Ratio de contraste WCAG 2.1 entre dos colores ARGB opacos. */
internal fun ratioContraste(a: Long, b: Long): Double {
    val la = luminanciaRelativa(a)
    val lb = luminanciaRelativa(b)
    val (claro, oscuro) = if (la >= lb) la to lb else lb to la
    return (claro + 0.05) / (oscuro + 0.05)
}

private fun luminanciaRelativa(argb: Long): Double {
    fun canal(desplazamiento: Int): Double {
        val c = ((argb shr desplazamiento) and 0xFFL) / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * canal(16) + 0.7152 * canal(8) + 0.0722 * canal(0)
}
