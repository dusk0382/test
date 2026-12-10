package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
 * Variación de precio. **Ambos montos deben estar en la misma moneda**: se le
 * pasan los valores CEC (no Bs) porque el precio anterior solo existe en CEC —
 * mezclar Bs actual con CEC anterior daría un porcentaje inventado.
 * Si falta cualquiera de los dos, no se pinta nada (producto sin enriquecer).
 *
 * Vectores propios (ic_trending_*): material-icons-extended costaría ~10MB por
 * dos flechas en un APK que queremos chico.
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
    // La dirección ya la dan la flecha y el signo del texto: el porcentaje es
    // una magnitud. Sin `abs`, una bajada produce "−−90%" y TalkBack lee
    // "Bajó -90 por ciento".
    val pct = abs(((actual - anterior) / anterior * 100).toInt())
    if (pct == 0) return

    // Los colores vienen del tema (CompositionLocal), no de isSystemInDarkTheme:
    // con tema manual en "Oscuro" y SO en claro, mirar el SO pintaba al revés.
    val colores = LocalColoresPrecio.current
    val tint = if (subio) colores.sube else colores.baja

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        // Una sola frase para el lector: sin esto lee "+5%" como símbolos
        // sueltos. El texto visual no cambia.
        modifier = modifier.clearAndSetSemantics {
            contentDescription = if (subio) "Subió $pct por ciento" else "Bajó $pct por ciento"
        },
    ) {
        Row(
            Modifier.padding(horizontal = Espacio.s, vertical = Espacio.xs),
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
}
