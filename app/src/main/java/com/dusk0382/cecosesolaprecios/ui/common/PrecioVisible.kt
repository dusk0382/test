package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.runtime.compositionLocalOf
import com.dusk0382.cecosesolaprecios.data.local.CartLine
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode

/** Preferencia activa de moneda para toda la app. */
val LocalCurrencyMode = compositionLocalOf { CurrencyMode.BOTH }

/** Preferencia activa para mostrar la variación de precio en el detalle. */
val LocalShowDelta = compositionLocalOf { true }

data class Monto(val valor: Double, val moneda: String)

data class PreciosVisibles(
    val principal: Monto,
    val secundario: Monto? = null,
)

data class LineaPrecio(
    val precioBs: Double,
    val precioCec: Double?,
    val cantidad: Int,
)

data class TotalesCarrito(
    val principal: Monto,
    val secundario: Monto? = null,
    val faltanUsd: Boolean = false,
)

/**
 * Precios a pintar según la preferencia de moneda.
 *
 * Todos los productos tienen precio en Bs. El precio en USD existe solo cuando
 * la API oficial ya enriqueció la fila. En modo [CurrencyMode.BOTH] se muestra
 * USD como principal y Bs como referencia; si no hay USD, se muestra Bs sin
 * inventar una conversión. USD sin dato cae a Bs para no dejar la tarjeta vacía.
 */
fun preciosDe(precioBs: Double, precioCec: Double?, modo: CurrencyMode): PreciosVisibles {
    val hayUsd = precioCec != null
    return when (modo) {
        CurrencyMode.BOTH -> if (hayUsd) {
            PreciosVisibles(Monto(precioCec!!, "USD"), Monto(precioBs, "Bs"))
        } else {
            PreciosVisibles(Monto(precioBs, "Bs"))
        }
        CurrencyMode.USD -> if (hayUsd) {
            PreciosVisibles(Monto(precioCec!!, "USD"))
        } else {
            PreciosVisibles(Monto(precioBs, "Bs"))
        }
        CurrencyMode.BS -> PreciosVisibles(Monto(precioBs, "Bs"))
    }
}

fun importeDe(
    precioBs: Double,
    precioCec: Double?,
    cantidad: Int,
    modo: CurrencyMode,
): PreciosVisibles {
    val unitario = preciosDe(precioBs, precioCec, modo)
    return PreciosVisibles(
        principal = Monto(unitario.principal.valor * cantidad, unitario.principal.moneda),
        secundario = unitario.secundario?.let { Monto(it.valor * cantidad, it.moneda) },
    )
}

fun totalesCarrito(lineas: List<LineaPrecio>, modo: CurrencyMode): TotalesCarrito? {
    if (lineas.isEmpty()) return null
    val totalBs = lineas.sumOf { it.precioBs * it.cantidad }
    val totalUsd = if (lineas.all { it.precioCec != null }) {
        lineas.sumOf { it.precioCec!! * it.cantidad }
    } else {
        null
    }
    val faltanUsd = totalUsd == null && modo != CurrencyMode.BS
    return when (modo) {
        CurrencyMode.BOTH -> if (totalUsd != null) {
            TotalesCarrito(Monto(totalUsd, "USD"), Monto(totalBs, "Bs"))
        } else {
            TotalesCarrito(Monto(totalBs, "Bs"), faltanUsd = faltanUsd)
        }
        CurrencyMode.USD -> if (totalUsd != null) {
            TotalesCarrito(Monto(totalUsd, "USD"))
        } else {
            TotalesCarrito(Monto(totalBs, "Bs"), faltanUsd = faltanUsd)
        }
        CurrencyMode.BS -> TotalesCarrito(Monto(totalBs, "Bs"))
    }
}

fun ProductEntity.preciosVisibles(modo: CurrencyMode): PreciosVisibles =
    preciosDe(precioBs, precioCec, modo)

fun CartLine.preciosUnitarios(modo: CurrencyMode): PreciosVisibles =
    preciosDe(precioBs, precioCec, modo)

fun CartLine.importeVisibles(modo: CurrencyMode): PreciosVisibles =
    importeDe(precioBs, precioCec, quantity, modo)

fun CartLine.lineaPrecio(): LineaPrecio =
    LineaPrecio(precioBs = precioBs, precioCec = precioCec, cantidad = quantity)
