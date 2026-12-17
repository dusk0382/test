package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import com.dusk0382.cecosesolaprecios.ui.theme.LocalColoresPrecio
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioTarjeta
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Formato venezolano fijo (1.365,50) sin locale del SO (tablas recortadas en
 * Android Go); ThreadLocal porque DecimalFormat no es thread-safe. Siempre dos
 * decimales para alinear precios.
 */
private val symbols = DecimalFormatSymbols().apply {
    groupingSeparator = '.'
    decimalSeparator = ','
}
private val numberFormat = ThreadLocal.withInitial { DecimalFormat("#,##0.00", symbols) }
private val fechaFormat = ThreadLocal.withInitial {
    SimpleDateFormat("dd/MM/yyyy 'a las' HH:mm", Locale("es", "VE"))
}
/** Mirror: "2026-09-26 19:00:24" UTC; se parsea UTC y se muestra local. */
private val fechaMirror = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("es", "VE")).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
}
/** API: ISO-8601 UTC con ms; la `Z` es literal, parser fijado a UTC; salida local. */
private val fechaIso = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
}

fun formatBs(valor: Double): String = numberFormat.get()!!.format(valor)

/** Epoch millis → "13/09/2026 a las 04:12". */
fun formatFechaHora(millis: Long): String =
    fechaFormat.get()!!.format(Date(millis))

/**
 * Mirror crudo UTC -> mismo formato que [formatFechaHora] para comparar en Ajustes;
 * si no parsea se devuelve tal cual.
 */
fun formatearFechaMirror(iso: String): String = try {
    fechaMirror.get()!!.parse(iso.trim())?.let { fechaFormat.get()!!.format(it) } ?: iso
} catch (e: Exception) {
    iso
}

/** `updatedAt` de la API -> mismo formato que Ajustes, hora local; si no parsea tal cual. */
fun formatearFechaIso(iso: String): String = try {
    fechaIso.get()!!.parse(iso.trim())?.let { fechaFormat.get()!!.format(it) } ?: iso
} catch (e: Exception) {
    iso
}

/**
 * Precio con cifras tabulares; único lugar donde se pinta un precio.
 * Color por defecto: acento de precio, no `primary` (naranja de relleno).
 */
@Composable
fun PriceText(
    valor: Double,
    prefix: String = "Bs",
    modifier: Modifier = Modifier,
    style: TextStyle = PrecioTarjeta,
    color: Color = LocalColoresPrecio.current.acento,
    textAlign: TextAlign? = null,
) {
    val texto = remember(valor, prefix) {
        val numero = formatBs(valor)
        if (prefix.isBlank()) numero else "$prefix $numero"
    }
    Text(
        text = texto,
        modifier = modifier,
        style = style,
        color = color,
        textAlign = textAlign,
    )
}
