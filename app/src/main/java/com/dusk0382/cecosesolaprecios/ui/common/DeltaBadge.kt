package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.ui.theme.LocalColoresPrecio
import kotlin.math.abs

/**
 * Variación de precio; ambos montos en la misma moneda (CEC, no Bs).
 * Sin alguno de los dos no se pinta (producto sin enriquecer).
 */
@Composable
fun DeltaBadge(
    actual: Double?,
    anterior: Double?,
    modifier: Modifier = Modifier,
) {
    if (actual == null || anterior == null) return
    if (anterior <= 0.0 || actual == anterior) return

    val subio = actual > anterior
    // `abs`: dirección la da flecha/signo; sin esto una bajada da "−−90%".
    val pct = abs(((actual - anterior) / anterior * 100).toInt())
    if (pct == 0) return

    // Color del tema (CompositionLocal), no de isSystemInDarkTheme: el tema es manual.
    val colores = LocalColoresPrecio.current
    val tint = if (subio) colores.sube else colores.baja

    Row(
        // Una sola frase para TalkBack: sin esto lee "+5%" como símbolos sueltos.
        modifier = modifier.clearAndSetSemantics {
            contentDescription = if (subio) "Subió $pct por ciento" else "Bajó $pct por ciento"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.minimo),
    ) {
        Image(
            painter = painterResource(if (subio) R.drawable.ic_trending_up else R.drawable.ic_trending_down),
            contentDescription = null,
            colorFilter = ColorFilter.tint(tint),
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = "${if (subio) "+" else "−"}$pct%",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
        )
    }
}
