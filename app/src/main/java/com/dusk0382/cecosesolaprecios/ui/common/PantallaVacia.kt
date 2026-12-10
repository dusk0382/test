package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

/**
 * Estado vacío: icono en disco tonal, título y cuerpo centrado. Una sola pieza
 * para catálogo, favoritos, carrito y permiso de cámara (antes cada pantalla
 * armaba su columna centrada a mano, con tamaños distintos).
 *
 * El icono lo pone el llamador: no hay un icono genérico de "vacío" y cada
 * pantalla dice qué le falta con el suyo. La acción opcional va en [accion]
 * (quien la pase pone su propio espacio antes).
 */
@Composable
fun PantallaVacia(
    icono: @Composable () -> Unit,
    titulo: String,
    cuerpo: String? = null,
    modifier: Modifier = Modifier,
    accion: @Composable () -> Unit = {},
) {
    Column(
        modifier.fillMaxSize().padding(Espacio.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(Espacio.xxl * 2)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.shapes.extraLarge,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icono()
        }
        Spacer(Modifier.height(Espacio.m))
        Text(
            titulo,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (!cuerpo.isNullOrBlank()) {
            Spacer(Modifier.height(Espacio.xs))
            Text(
                cuerpo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        accion()
    }
}
