package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

/**
 * Stepper único para tarjeta, detalle y carrito. Sin `size()` explícito en los
 * botones: `IconButton` ya da objetivo táctil de 48 dp y fijar 48 cortaba el "+"
 * en la tarjeta. `Text` en vez de iconos exige contentDescription/stateDescription
 * para TalkBack; `animateContentSize` absorbe el ancho 9→10.
 */
@Composable
fun Stepper(
    cantidad: Int,
    onCantidad: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.animateContentSize(
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
    ) {
        OutlinedIconButton(
            onClick = { onCantidad(cantidad - 1) },
            modifier = Modifier.semantics { contentDescription = "Quitar uno" },
        ) {
            Text("−", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = "$cantidad",
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .width(Espacio.xl)
                .semantics { stateDescription = "$cantidad en el carrito" },
        )
        OutlinedIconButton(
            onClick = { onCantidad(cantidad + 1) },
            modifier = Modifier.semantics { contentDescription = "Agregar uno" },
        ) {
            Text("+", style = MaterialTheme.typography.titleMedium)
        }
    }
}
