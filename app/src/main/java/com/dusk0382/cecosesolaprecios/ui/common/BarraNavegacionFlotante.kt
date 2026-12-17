package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

/** Alto total de la barra flotante más un respiro; las listas lo dejan libre al final. */
val ReservaBarraFlotante = 112.dp

/**
 * Barra flotante real: la píldora ocupa solo su alto y el contenido sigue visible
 * alrededor. Escáner sobresale del borde superior con el naranja de marca.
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
    Box(
        modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(horizontal = Espacio.xxl, vertical = Espacio.s),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            Modifier.fillMaxWidth().height(68.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 8.dp,
        ) {}
        Row(
            Modifier.fillMaxWidth().height(84.dp).padding(horizontal = Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinos.forEach { destino ->
                val seleccionado = rutaActual == destino.route
                NavigationItem(
                    label = destino.label,
                    seleccionado = seleccionado,
                    onClick = { onNavigate(destino) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    if (destino == Dest.Carrito) {
                        BadgedBox(
                            badge = {
                                androidx.compose.animation.AnimatedVisibility(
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
            EscanerItem(onClick = onScan, modifier = Modifier.weight(1f).fillMaxHeight())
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
            Modifier.height(36.dp).width(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (seleccionado) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.height(32.dp).width(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { icon() }
                }
            } else {
                CompositionLocalProvider(
                    LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                ) { icon() }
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
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            modifier = Modifier.size(60.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_qr_scanner),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(Espacio.minimo))
        Text(
            "Escáner",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
