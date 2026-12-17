package com.dusk0382.cecosesolaprecios.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Esquemas completos con pares de rol. El modo oscuro usa un neutro profundo
 * con pasos claros de contenedor y naranja vivo como primario. El terciario es
 * ámbar cálido para que toda la interfaz sea de la misma familia.
 */
private val EsquemaClaro = lightColorScheme(
    primary = Color(Paleta.NaranjaMarca),
    onPrimary = Color(Paleta.TintaSobreMarca),
    primaryContainer = Color(Paleta.MarcaContenedorClaro),
    onPrimaryContainer = Color(Paleta.SobreMarcaContenedorClaro),

    secondary = Color(Paleta.SecundarioClaro),
    onSecondary = Color(Paleta.SobreSecundarioClaro),
    secondaryContainer = Color(Paleta.SecundarioContenedorClaro),
    onSecondaryContainer = Color(Paleta.SobreSecundarioContenedorClaro),
    tertiary = Color(Paleta.TerciarioClaro),
    onTertiary = Color(Paleta.SobreTerciarioClaro),
    tertiaryContainer = Color(Paleta.TerciarioContenedorClaro),
    onTertiaryContainer = Color(Paleta.SobreTerciarioContenedorClaro),

    background = Color(Paleta.FondoClaro),
    onBackground = Color(Paleta.SobreSuperficieClaro),
    surface = Color(Paleta.SuperficieClaro),
    onSurface = Color(Paleta.SobreSuperficieClaro),
    surfaceVariant = Color(Paleta.SuperficieVarianteClaro),
    onSurfaceVariant = Color(Paleta.SobreSuperficieVarianteClaro),
    surfaceTint = Color(Paleta.NaranjaMarca),
    surfaceBright = Color(Paleta.SuperficieClaro),
    surfaceDim = Color(Paleta.SuperficieMaximaClaro),
    surfaceContainerLowest = Color(Paleta.SuperficieBajaClaro),
    surfaceContainerLow = Color(Paleta.SuperficieClaro),
    surfaceContainer = Color(Paleta.SuperficieAltaClaro),
    surfaceContainerHigh = Color(Paleta.SuperficieMediaClaro),
    surfaceContainerHighest = Color(Paleta.SuperficieMaximaClaro),
    outline = Color(Paleta.ContornoClaro),
    outlineVariant = Color(Paleta.ContornoVarianteClaro),
    scrim = Color(Paleta.Scrim),

    inverseSurface = Color(Paleta.InversaSuperficieClara),
    inverseOnSurface = Color(Paleta.InversaSobreSuperficieClara),
    inversePrimary = Color(Paleta.InversaPrimaryClara),

    primaryFixed = Color(Paleta.FijoPrimary),
    primaryFixedDim = Color(Paleta.FijoPrimaryDim),
    onPrimaryFixed = Color(Paleta.SobreFijoPrimary),
    onPrimaryFixedVariant = Color(Paleta.SobreFijoPrimaryVariante),
    secondaryFixed = Color(Paleta.FijoSecondary),
    secondaryFixedDim = Color(Paleta.FijoSecondaryDim),
    onSecondaryFixed = Color(Paleta.SobreFijoSecondary),
    onSecondaryFixedVariant = Color(Paleta.SobreFijoSecondaryVariante),
    tertiaryFixed = Color(Paleta.FijoTertiary),
    tertiaryFixedDim = Color(Paleta.FijoTertiaryDim),
    onTertiaryFixed = Color(Paleta.SobreFijoTertiary),
    onTertiaryFixedVariant = Color(Paleta.SobreFijoTertiaryVariante),

    error = Color(Paleta.ErrorClaro),
    onError = Color(Paleta.SobreErrorClaro),
    errorContainer = Color(Paleta.ErrorContenedorClaro),
    onErrorContainer = Color(Paleta.SobreErrorContenedorClaro),
)

private val EsquemaOscuro = darkColorScheme(
    primary = Color(Paleta.NaranjaOscuro),
    onPrimary = Color(Paleta.TintaSobreMarca),
    primaryContainer = Color(Paleta.MarcaContenedorOscuro),
    onPrimaryContainer = Color(Paleta.SobreMarcaContenedorOscuro),

    secondary = Color(Paleta.SecundarioOscuro),
    onSecondary = Color(Paleta.SobreSecundarioOscuro),
    secondaryContainer = Color(Paleta.SecundarioContenedorOscuro),
    onSecondaryContainer = Color(Paleta.SobreSecundarioContenedorOscuro),
    tertiary = Color(Paleta.TerciarioOscuro),
    onTertiary = Color(Paleta.SobreTerciarioOscuro),
    tertiaryContainer = Color(Paleta.TerciarioContenedorOscuro),
    onTertiaryContainer = Color(Paleta.SobreTerciarioContenedorOscuro),

    background = Color(Paleta.FondoOscuro),
    onBackground = Color(Paleta.SobreSuperficieOscuro),
    surface = Color(Paleta.SuperficieOscura),
    onSurface = Color(Paleta.SobreSuperficieOscuro),
    surfaceVariant = Color(Paleta.SuperficieVarianteOscura),
    onSurfaceVariant = Color(Paleta.SobreSuperficieVarianteOscuro),
    surfaceTint = Color(Paleta.NaranjaOscuro),
    surfaceBright = Color(Paleta.SuperficieMaximaOscura),
    surfaceDim = Color(Paleta.SuperficieOscura),
    surfaceContainerLowest = Color(Paleta.SuperficieBajaOscura),
    surfaceContainerLow = Color(Paleta.SuperficieOscura),
    surfaceContainer = Color(Paleta.SuperficieAltaOscura),
    surfaceContainerHigh = Color(Paleta.SuperficieMediaOscura),
    surfaceContainerHighest = Color(Paleta.SuperficieMaximaOscura),
    outline = Color(Paleta.ContornoOscuro),
    outlineVariant = Color(Paleta.ContornoVarianteOscuro),
    scrim = Color(Paleta.Scrim),

    inverseSurface = Color(Paleta.InversaSuperficieOscura),
    inverseOnSurface = Color(Paleta.InversaSobreSuperficieOscura),
    inversePrimary = Color(Paleta.InversaPrimaryOscura),

    primaryFixed = Color(Paleta.FijoPrimary),
    primaryFixedDim = Color(Paleta.FijoPrimaryDim),
    onPrimaryFixed = Color(Paleta.SobreFijoPrimary),
    onPrimaryFixedVariant = Color(Paleta.SobreFijoPrimaryVariante),
    secondaryFixed = Color(Paleta.FijoSecondary),
    secondaryFixedDim = Color(Paleta.FijoSecondaryDim),
    onSecondaryFixed = Color(Paleta.SobreFijoSecondary),
    onSecondaryFixedVariant = Color(Paleta.SobreFijoSecondaryVariante),
    tertiaryFixed = Color(Paleta.FijoTertiary),
    tertiaryFixedDim = Color(Paleta.FijoTertiaryDim),
    onTertiaryFixed = Color(Paleta.SobreFijoTertiary),
    onTertiaryFixedVariant = Color(Paleta.SobreFijoTertiaryVariante),

    error = Color(Paleta.ErrorOscuro),
    onError = Color(Paleta.SobreErrorOscuro),
    errorContainer = Color(Paleta.ErrorContenedorOscuro),
    onErrorContainer = Color(Paleta.SobreErrorContenedorOscuro),
)

@Immutable
data class ColoresPrecio(
    val acento: Color,
    val sube: Color,
    val baja: Color,
)

private val ColoresPrecioClaro = ColoresPrecio(
    acento = Color(Paleta.AcentoPrecioClaro),
    sube = Color(Paleta.SubeClaro),
    baja = Color(Paleta.BajaClaro),
)

private val ColoresPrecioOscuro = ColoresPrecio(
    acento = Color(Paleta.AcentoPrecioOscuro),
    sube = Color(Paleta.SubeOscuro),
    baja = Color(Paleta.BajaOscuro),
)

val LocalColoresPrecio = staticCompositionLocalOf { ColoresPrecioClaro }

/**
 * Plato de imagen claro en ambos temas: las fotos de producto vienen sobre
 * fondo blanco y el plato las funde con la tarjeta en lugar de dejar un borde
 * duro. La tinta de los controles sobre la imagen es oscura.
 */
val PlatoImagen: Color = Color(Paleta.PlatoImagen)
val TintaSobrePlato: Color = Color(Paleta.TintaSobrePlato)

@Composable
fun CecosesolaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                window.isNavigationBarContrastEnforced = false
            }
        }
    }
    CompositionLocalProvider(
        LocalColoresPrecio provides if (darkTheme) ColoresPrecioOscuro else ColoresPrecioClaro,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
            shapes = Formas,
            typography = Typography,
            content = content,
        )
    }
}
