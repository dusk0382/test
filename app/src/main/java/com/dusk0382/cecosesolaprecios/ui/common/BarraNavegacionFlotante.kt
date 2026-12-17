package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.nav.Dest
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

/**
 * Barra inferior flotante con cuatro destinos. Escáner va en el extremo con
 * contenedor terciario y un icono más grande para separarlo de la navegación
 * normal sin competir con el botón primario de las pantallas.
 */
@Composable
fun BarraNavegacionFlotante(
    rutaActual: String?,
    cartCount: Int,
    onNavigate: (Dest) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val destinos = listOf(Dest.Catalogo, Dest.Favoritos, Dest.Carrito)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 6.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Espacio.s, vertical = Espacio.s),
            horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinos.forEach { destino ->
                val seleccionado = rutaActual == destino.route
                NavigationItem(
                    label = destino.label,
                    seleccionado = seleccionado,
                    onClick = { onNavigate(destino) },
                    modifier = Modifier.weight(1f),
                ) {
                    if (destino == Dest.Carrito) {
                        BadgedBox(
                            badge = {
                                AnimatedVisibility(
                                    visible = cartCount > 0,
                                    enter = fadeIn(tween(150)),
                                    exit = fadeOut(tween(150)),
                                ) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) {
                                        Text("$cartCount")
                                    }
                                }
                            },
                        ) {
                            Icon(
                                if (seleccionado) destino.selectedIcon else destino.unselectedIcon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    } else {
                        Icon(
                            if (seleccionado) destino.selectedIcon else destino.unselectedIcon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
            EscanerItem(onClick = onScan, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NavigationItem(
    label: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.large)
            .selectable(
                selected = seleccionado,
                onClick = onClick,
                role = Role.Tab,
            )
            .padding(vertical = Espacio.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.height(36.dp).width(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (seleccionado) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.height(32.dp).width(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { icon() }
                }
            } else {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides
                            MaterialTheme.colorScheme.onSurfaceVariant,
                    ) { icon() }
                }
            }
        }
        Spacer(Modifier.height(Espacio.minimo))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
            color = if (seleccionado) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun EscanerItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Espacio.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.height(36.dp).width(56.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.height(36.dp).width(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_qr_scanner),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(Espacio.minimo))
        Text(
            "Escáner",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1,
        )
    }
}
