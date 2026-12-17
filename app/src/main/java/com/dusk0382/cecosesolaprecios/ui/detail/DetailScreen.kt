package com.dusk0382.cecosesolaprecios.ui.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.dusk0382.cecosesolaprecios.domain.esBarcodeValido
import com.dusk0382.cecosesolaprecios.domain.formatearNombreProducto
import com.dusk0382.cecosesolaprecios.ui.common.BotonAgregar
import com.dusk0382.cecosesolaprecios.ui.common.DeltaBadge
import com.dusk0382.cecosesolaprecios.ui.common.FilaDato
import com.dusk0382.cecosesolaprecios.ui.common.LocalCurrencyMode
import com.dusk0382.cecosesolaprecios.ui.common.LocalShowDelta
import com.dusk0382.cecosesolaprecios.ui.common.PriceText
import com.dusk0382.cecosesolaprecios.ui.common.Stepper
import com.dusk0382.cecosesolaprecios.ui.common.formatearFechaIso
import com.dusk0382.cecosesolaprecios.ui.common.preciosVisibles
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.ui.theme.Movimiento
import com.dusk0382.cecosesolaprecios.ui.theme.PlatoImagen
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioApoyo
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioDetalle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    vm: DetailViewModel = hiltViewModel(),
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val p = (estado as? EstadoDetalle.Listo)?.producto
    val fav by vm.esFavorito.collectAsStateWithLifecycle()
    val qty by vm.cantidadEnCarrito.collectAsStateWithLifecycle()

    Scaffold(
        // MainActivity ya aplicó los insets; sin esto el status bar se suma dos veces.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = p?.let { formatearNombreProducto(it.nombre) }.orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
                },
                actions = {
                    IconButton({ vm.toggleFavorite() }) {
                        Icon(
                            if (fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            // La etiqueta dice qué hace, no qué es (TalkBack).
                            contentDescription = if (fav) "Quitar de favoritos"
                            else "Agregar a favoritos",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { insets ->
        val prod = p
        if (prod == null) {
            Column(
                Modifier.fillMaxSize().padding(insets),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (estado is EstadoDetalle.Cargando) {
                    CircularProgressIndicator()
                } else {
                    Text(
                        "Este producto ya no está en el catálogo.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.l, vertical = Espacio.m),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                color = PlatoImagen,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AsyncImage(
                    model = prod.imagenUrl ?: prod.imagenGrandeUrl,
                    // El nombre está abajo; describir la imagen lo duplicaría en TalkBack.
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
            }

            Spacer(Modifier.height(Espacio.m))
            val modoMoneda = LocalCurrencyMode.current
            val mostrarDelta = LocalShowDelta.current
            val precios = prod.preciosVisibles(modoMoneda)
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PriceText(
                    valor = precios.principal.valor,
                    prefix = precios.principal.moneda,
                    style = PrecioDetalle,
                )
                if (precios.secundario != null || mostrarDelta) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Espacio.s),
                    ) {
                        precios.secundario?.let { secundario ->
                            PriceText(
                                valor = secundario.valor,
                                prefix = secundario.moneda,
                                style = PrecioApoyo,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (mostrarDelta) {
                            DeltaBadge(prod.precioCec, prod.precioAnteriorCec)
                        }
                    }
                }
            }

            Spacer(Modifier.height(Espacio.m))
            AnimatedContent(
                targetState = qty > 0,
                transitionSpec = {
                    (fadeIn(animationSpec = Movimiento.defaultEffectsSpec()) +
                        scaleIn(
                            initialScale = 0.94f,
                            animationSpec = Movimiento.defaultSpatialSpec(),
                        )) togetherWith
                        (fadeOut(animationSpec = Movimiento.fastEffectsSpec()) +
                            scaleOut(
                                targetScale = 0.94f,
                                animationSpec = Movimiento.fastSpatialSpec(),
                            ))
                },
                label = "detalle-accion",
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth(),
            ) { enCarrito ->
                if (enCarrito) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Stepper(cantidad = qty, onCantidad = vm::setQuantity)
                    }
                } else {
                    BotonAgregar(
                        onClick = { vm.setQuantity(1) },
                        texto = "Agregar al carrito",
                        alturaMinima = 56.dp,
                    )
                }
            }

            val filas = buildList {
                prod.marca?.takeUnless {
                    it.isBlank() || it.equals(prod.categoria, ignoreCase = true)
                }?.let { add("Marca" to it) }
                prod.presentacion?.takeUnless { it.isBlank() || it.equals("item", ignoreCase = true) }
                    ?.let { add("Presentación" to it) }
                prod.categoria?.takeUnless { it.isBlank() }
                    ?.let { add("Categoría" to it.replaceFirstChar { c -> c.uppercase() }) }
                prod.barcode?.takeIf { esBarcodeValido(it) }?.let { add("Código de barras" to it) }
                prod.updatedAt?.takeUnless { it.isBlank() }
                    ?.let { add("Actualizado" to formatearFechaIso(it)) }
            }
            if (filas.isNotEmpty()) {
                Spacer(Modifier.height(Espacio.l))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(Espacio.l),
                        verticalArrangement = Arrangement.spacedBy(Espacio.s),
                    ) {
                        filas.forEach { (etiqueta, valor) -> FilaDato(etiqueta, valor) }
                    }
                }
            }
            Spacer(Modifier.height(Espacio.l))
        }
    }
}


