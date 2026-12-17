package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.nav.Dest
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

/** Alto de la barra más respiro; las listas lo reservan al final. */
val ReservaBarraFlotante = 112.dp

private val DestinosBarra = listOf(Dest.Catalogo, Dest.Favoritos, Dest.Carrito)

/** Barra flotante; Escáner sobresale arriba con el naranja de marca. */
@Composable
fun BarraNavegacionFlotante(
    rutaActual: String?,
    cartCount: Int,
    onNavigate: (Dest) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .padding(
                start = Espacio.xxl,
                end = Espacio.xxl,
                top = Espacio.l,
                bottom = Espacio.s,
            ),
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
            Modifier.fillMaxWidth().height(68.dp).padding(horizontal = Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DestinosBarra.forEach { destino ->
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
                                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                        scaleIn(
                                            initialScale = 0.6f,
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        ),
                                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                        scaleOut(
                                            targetScale = 0.6f,
                                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                        ),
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
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>(),
        label = "nav-press",
    )
    val fondo by animateColorAsState(
        targetValue = if (seleccionado) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "nav-fondo",
    )
    val tinta by animateColorAsState(
        targetValue = if (seleccionado) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "nav-tinta",
    )
    val tintaEtiqueta by animateColorAsState(
        targetValue = if (seleccionado) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "nav-etiqueta",
    )
    val indicacion = LocalIndication.current

    Column(
        modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .padding(vertical = Espacio.xs)
            .clip(MaterialTheme.shapes.extraLarge)
            .selectable(
                selected = seleccionado,
                interactionSource = interaccion,
                indication = indicacion,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.height(36.dp).width(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = fondo,
                contentColor = tinta,
                modifier = Modifier.height(32.dp).width(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CompositionLocalProvider(LocalContentColor provides tinta) { icon() }
                }
            }
        }
        Spacer(Modifier.height(Espacio.minimo))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Medium,
            color = tintaEtiqueta,
            maxLines = 1,
        )
    }
}

@Composable
private fun EscanerItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val presionado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.9f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>(),
        label = "escaner-press",
    )
    Box(modifier) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = -Espacio.l)
                .graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                }
                .semantics { contentDescription = "Escáner" },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            interactionSource = interaccion,
        ) {
            Box(
                Modifier.size(60.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_qr_scanner),
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Text(
            "Escáner",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Espacio.xs),
        )
    }
}
