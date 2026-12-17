package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.ui.theme.Movimiento

/** Stepper de carrito y detalle con iconos vectoriales y pulsación táctil animada. */
@Composable
fun Stepper(
    cantidad: Int,
    onCantidad: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.animateContentSize(animationSpec = Movimiento.fastSpatialSpec<IntSize>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
    ) {
        BotonPaso(
            onClick = { onCantidad(cantidad - 1) },
            descripcion = "Quitar uno",
            tonal = true,
            icono = R.drawable.ic_remove,
        )
        Text(
            text = "$cantidad",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = Espacio.xxl)
                .semantics { stateDescription = "$cantidad en el carrito" },
        )
        BotonPaso(
            onClick = { onCantidad(cantidad + 1) },
            descripcion = "Agregar uno",
            tonal = false,
            icono = R.drawable.ic_add,
        )
    }
}

@Composable
private fun BotonPaso(
    onClick: () -> Unit,
    descripcion: String,
    tonal: Boolean,
    icono: Int,
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.9f else 1f,
        animationSpec = Movimiento.fastSpatialSpec<Float>(),
        label = "stepper-press",
    )
    val modifier = Modifier
        .graphicsLayer {
            scaleX = escala
            scaleY = escala
        }
        .semantics { contentDescription = descripcion }

    if (tonal) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = modifier,
            colors = IconButtonDefaults.filledTonalIconButtonColors(),
            interactionSource = interaccion,
        ) {
            Icon(
                painter = painterResource(icono),
                contentDescription = null,
            )
        }
    } else {
        FilledIconButton(
            onClick = onClick,
            modifier = modifier,
            colors = IconButtonDefaults.filledIconButtonColors(),
            interactionSource = interaccion,
        ) {
            Icon(
                painter = painterResource(icono),
                contentDescription = null,
            )
        }
    }
}
