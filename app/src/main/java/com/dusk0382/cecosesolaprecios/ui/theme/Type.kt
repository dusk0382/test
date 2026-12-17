package com.dusk0382.cecosesolaprecios.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dusk0382.cecosesolaprecios.R

/**
 * Google Sans Flex en cuatro pesos estáticos. Empaquetar los TTF instanciados
 * (272 KB en total) evita cargar la variable completa de 1.3 MB en un Helio G25.
 * La escala conserva los tamaños M3 y usa tamaño + peso para la jerarquía.
 */
private val GoogleSansFlex = FontFamily(
    Font(R.font.google_sans_flex_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_flex_bold, FontWeight.Bold),
)

private fun gsf(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
) = TextStyle(
    fontFamily = GoogleSansFlex,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

val Typography = Typography(
    displayLarge = gsf(57, 64, FontWeight.Bold),
    displayMedium = gsf(45, 52, FontWeight.Bold),
    displaySmall = gsf(36, 44, FontWeight.Bold),
    headlineLarge = gsf(32, 40, FontWeight.Bold),
    headlineMedium = gsf(30, 36, FontWeight.Bold),
    headlineSmall = gsf(25, 31, FontWeight.Bold),
    titleLarge = gsf(22, 28, FontWeight.Bold),
    titleMedium = gsf(16, 22, FontWeight.SemiBold),
    titleSmall = gsf(14, 20, FontWeight.SemiBold),
    bodyLarge = gsf(16, 24, FontWeight.Normal),
    bodyMedium = gsf(14, 20, FontWeight.Normal),
    bodySmall = gsf(12, 16, FontWeight.Normal),
    labelLarge = gsf(14, 20, FontWeight.SemiBold),
    labelMedium = gsf(12, 16, FontWeight.Medium),
    labelSmall = gsf(11, 16, FontWeight.Medium),
)

/**
 * Precio con cifras tabulares: en una grilla los precios quedan alineados por
 * dígito y se comparan de un vistazo. `tnum` no cambia el ancho del texto en
 * columnas de distinto largo, que es justo lo que hace ruidosa una lista de precios.
 */
val PrecioDetalle: TextStyle = Typography.headlineMedium.copy(fontFeatureSettings = "tnum")

/** Precio en tarjeta: cifra protagonista con tabulares para comparar de un vistazo. */
val PrecioTarjeta: TextStyle = Typography.titleLarge.copy(
    fontSize = 21.sp,
    lineHeight = 26.sp,
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum",
)

/** Cifra secundaria (total del carrito, precio por unidad) sin robar jerarquía. */
val PrecioApoyo: TextStyle = Typography.titleMedium.copy(fontFeatureSettings = "tnum")

/** Equivalente en la otra moneda: se lee, pero no compite con el precio principal. */
val PrecioSecundario: TextStyle = Typography.bodyMedium.copy(fontFeatureSettings = "tnum")
