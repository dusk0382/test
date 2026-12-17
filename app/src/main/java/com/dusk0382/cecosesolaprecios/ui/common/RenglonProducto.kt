package com.dusk0382.cecosesolaprecios.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.domain.formatearNombreProducto
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.ui.theme.Movimiento
import com.dusk0382.cecosesolaprecios.ui.theme.PlatoImagen
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioSecundario
import com.dusk0382.cecosesolaprecios.ui.theme.TintaSobrePlato

/** Tarjeta de producto con precio protagonista y control de carrito. */
@Composable
fun RenglonProducto(
    producto: ProductEntity,
    cantidad: Int,
    esFavorito: Boolean,
    onCantidad: (Int) -> Unit,
    onFavorito: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nombre = remember(producto.nombre) { formatearNombreProducto(producto.nombre) }
    val moneda = LocalCurrencyMode.current

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(PlatoImagen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_placeholder),
                    contentDescription = null,
                    tint = TintaSobrePlato.copy(alpha = 0.25f),
                    modifier = Modifier.align(Alignment.Center).size(40.dp),
                )
                AsyncImage(
                    model = producto.imagenUrl ?: producto.imagenGrandeUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                IconoFavorito(
                    activo = esFavorito,
                    onClick = onFavorito,
                    modifier = Modifier.align(Alignment.TopEnd).padding(Espacio.xs),
                )
            }

            Column(Modifier.padding(Espacio.s)) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(Espacio.xs))

                val precios = producto.preciosVisibles(moneda)
                PriceText(
                    valor = precios.principal.valor,
                    prefix = precios.principal.moneda,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                )
                precios.secundario?.let { secundario ->
                    Spacer(Modifier.height(Espacio.minimo))
                    PriceText(
                        valor = secundario.valor,
                        prefix = secundario.moneda,
                        style = PrecioSecundario,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(Espacio.s))

                ControlCarrito(
                    cantidad = cantidad,
                    onCantidad = onCantidad,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun IconoFavorito(
    activo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(Espacio.toqueMinimo)
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (activo) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (activo) "Quitar de favoritos" else "Agregar a favoritos",
            tint = TintaSobrePlato,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ControlCarrito(
    cantidad: Int,
    onCantidad: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = cantidad > 0,
        transitionSpec = {
            (fadeIn(Movimiento.defaultEffectsSpec()) +
                scaleIn(initialScale = 0.94f, animationSpec = Movimiento.defaultSpatialSpec())) togetherWith
                (fadeOut(Movimiento.fastEffectsSpec()) +
                    scaleOut(targetScale = 0.94f, animationSpec = Movimiento.fastSpatialSpec()))
        },
        label = "control-carrito",
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) { agregado ->
        if (agregado) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Espacio.toqueMinimo)
                        .padding(horizontal = Espacio.s),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Espacio.xs))
                    Text("Agregado", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            BotonAgregar(
                onClick = { onCantidad(1) },
                modifier = Modifier.fillMaxWidth(),
                texto = "Agregar",
                alturaMinima = Espacio.toqueMinimo,
            )
        }
    }
}
