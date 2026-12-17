package com.dusk0382.cecosesolaprecios.ui.cart

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.local.CartLine
import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import com.dusk0382.cecosesolaprecios.domain.formatearNombreProducto
import com.dusk0382.cecosesolaprecios.ui.common.EstadoVacio
import com.dusk0382.cecosesolaprecios.ui.common.LocalCurrencyMode
import com.dusk0382.cecosesolaprecios.ui.common.PriceText
import com.dusk0382.cecosesolaprecios.ui.common.ReservaBarraFlotante
import com.dusk0382.cecosesolaprecios.ui.common.Stepper
import com.dusk0382.cecosesolaprecios.ui.common.formatBs
import com.dusk0382.cecosesolaprecios.ui.common.importeVisibles
import com.dusk0382.cecosesolaprecios.ui.common.lineaPrecio
import com.dusk0382.cecosesolaprecios.ui.common.preciosUnitarios
import com.dusk0382.cecosesolaprecios.ui.common.totalesCarrito
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.ui.theme.PlatoImagen
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioApoyo
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioDetalle
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioSecundario
import com.dusk0382.cecosesolaprecios.ui.theme.PrecioTarjeta
import com.dusk0382.cecosesolaprecios.ui.theme.TintaSobrePlato
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CartViewModel @Inject constructor(
    private val repo: ProductRepository,
) : ViewModel() {

    private val _cargado = MutableStateFlow(false)

    /** True desde la primera emisión de Room: evita vacío falso. */
    val cargado: StateFlow<Boolean> = _cargado.asStateFlow()

    // Un solo stateIn sobre cartFlow; totales derivados en memoria.
    private val lineasState = repo.cartFlow()
        .onEach { _cargado.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lineas: StateFlow<List<CartLine>> = lineasState

    /** Total Bs, siempre disponible. */
    val totalBs: StateFlow<Double> = lineasState
        .map { ls -> ls.sumOf { it.precioBs * it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    /** Total USD; null si falta precio USD en alguna línea (no sumar parcial). */
    val totalCec: StateFlow<Double?> = lineasState
        .map { ls ->
            when {
                ls.isEmpty() -> null
                ls.any { it.precioCec == null } -> null
                else -> ls.sumOf { it.precioCec!! * it.quantity }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Unidades, no líneas, para el badge. */
    val count: StateFlow<Int> = repo.cartUnitsCountFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setQuantity(productId: Long, qty: Int) =
        viewModelScope.launch { repo.setQuantity(productId, qty) }

    fun quitar(productId: Long) = viewModelScope.launch { repo.setQuantity(productId, 0) }

    fun vaciar() = viewModelScope.launch { repo.clearCart() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    vm: CartViewModel = hiltViewModel(),
    onExplore: () -> Unit = {},
) {
    val lineas by vm.lineas.collectAsStateWithLifecycle()
    val cargado by vm.cargado.collectAsStateWithLifecycle()
    val modoMoneda = LocalCurrencyMode.current
    val context = LocalContext.current
    var confirmarVaciar by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val totales = if (cargado) {
        totalesCarrito(lineas.map { it.lineaPrecio() }, modoMoneda)
    } else {
        null
    }

    // Quitar reversible mientras el snackbar siga abierto; sin Deshacer no restaura.
    fun quitarConUndo(linea: CartLine) {
        vm.quitar(linea.productId)
        scope.launch {
            // Cierra el snackbar anterior: el undo válido es la última acción.
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "«${formatearNombreProducto(linea.nombre)}» quitado",
                actionLabel = "Deshacer",
                withDismissAction = false,
                // Con actionLabel Material3 usa Indefinite; Long (10 s) alcanza para deshacer.
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                vm.setQuantity(linea.productId, linea.quantity)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(bottom = ReservaBarraFlotante),
            )
        },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Text(
                "Carrito",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(
                    start = Espacio.m,
                    end = Espacio.m,
                    top = Espacio.m,
                    bottom = Espacio.xs,
                ),
            )
            if (!cargado) {
                // Room aún no respondió: hueco honesto.
                Box(Modifier.fillMaxWidth().weight(1f))
            } else if (lineas.isEmpty()) {
                EstadoVacio(
                    icono = Icons.Outlined.ShoppingCart,
                    titulo = "El carrito está vacío",
                    texto = "Agrega productos desde Precios.",
                    accion = "Ir a Precios",
                    onClick = onExplore,
                    modifier = Modifier.weight(1f),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = Espacio.m,
                        top = Espacio.xs,
                        end = Espacio.m,
                        bottom = Espacio.s,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Espacio.s),
                ) {
                    items(lineas, key = { it.productId }) { linea ->
                        // Sin remember: las lambdas capturan la línea actual para el undo.
                        CartRow(
                            linea = linea,
                            modoMoneda = modoMoneda,
                            onQty = { q ->
                                if (q <= 0) quitarConUndo(linea)
                                else vm.setQuantity(linea.productId, q)
                            },
                            onQuitar = { quitarConUndo(linea) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }

            if (lineas.isNotEmpty() && totales != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Espacio.m)
                        .padding(bottom = ReservaBarraFlotante),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Column(Modifier.padding(Espacio.l)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Total",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (totales.faltanUsd) {
                                    Spacer(Modifier.height(Espacio.minimo))
                                    Text(
                                        "Faltan precios en dólares",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                PriceText(
                                    valor = totales.principal.valor,
                                    prefix = totales.principal.moneda,
                                    style = PrecioDetalle,
                                )
                                totales.secundario?.let { secundario ->
                                    PriceText(
                                        valor = secundario.valor,
                                        prefix = secundario.moneda,
                                        style = PrecioApoyo,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(Espacio.m))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Espacio.s),
                        ) {
                            Button(
                                onClick = { compartirCarrito(context, lineas, modoMoneda) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(Espacio.s))
                                Text("Compartir")
                            }
                            OutlinedButton(
                                onClick = { confirmarVaciar = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.large,
                            ) {
                                Icon(Icons.Filled.Delete, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(Espacio.s))
                                Text("Vaciar")
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmarVaciar) {
        AlertDialog(
            onDismissRequest = { confirmarVaciar = false },
            title = { Text("¿Vaciar el carrito?") },
            confirmButton = {
                TextButton(onClick = { vm.vaciar(); confirmarVaciar = false }) { Text("Vaciar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarVaciar = false }) { Text("Cancelar") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartRow(
    linea: CartLine,
    modoMoneda: CurrencyMode,
    onQty: (Int) -> Unit,
    onQuitar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // onQuitar desde el gesto: borrar en confirmValueChange corta el settle; el
    // stepper en 1 también quita, camino accesible sin gesto.
    var descartada by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { it * 0.4f },
        confirmValueChange = { valor ->
            if (valor == SwipeToDismissBoxValue.EndToStart) {
                descartada = true
                true
            } else {
                false
            }
        },
    )
    // Si el estado saveable quedó descartado, reset para reaparecer entera.
    LaunchedEffect(Unit) {
        if (!descartada && dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            dismissState.reset()
        }
    }
    if (descartada) {
        LaunchedEffect(linea.productId) {
            onQuitar()
        }
    }
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().padding(horizontal = Espacio.l),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Delete, "Quitar", Modifier.size(22.dp))
                    }
                }
            }
        },
    ) {
        Card(
            shape = MaterialTheme.shapes.large,
            // Sin borde: jerarquía por tono de contenedor.
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Column(Modifier.fillMaxWidth().padding(Espacio.m)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = PlatoImagen,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_image_placeholder),
                                contentDescription = null,
                                tint = TintaSobrePlato.copy(alpha = 0.25f),
                                modifier = Modifier.size(24.dp),
                            )
                            AsyncImage(
                                model = linea.imagenUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(Espacio.m))
                    Text(
                        text = formatearNombreProducto(linea.nombre),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(Espacio.s))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Stepper(cantidad = linea.quantity, onCantidad = onQty)
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        val importe = linea.importeVisibles(modoMoneda)
                        PriceText(
                            valor = importe.principal.valor,
                            prefix = importe.principal.moneda,
                            style = PrecioTarjeta,
                        )
                        importe.secundario?.let { secundario ->
                            PriceText(
                                valor = secundario.valor,
                                prefix = secundario.moneda,
                                style = PrecioSecundario,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Precio por unidad solo con cantidad > 1: con 1 repite el importe.
                        if (linea.quantity > 1) {
                            val unitario = linea.preciosUnitarios(modoMoneda)
                            PriceText(
                                valor = unitario.principal.valor,
                                prefix = "${unitario.principal.moneda} c/u",
                                style = PrecioApoyo,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Texto plano para compartir; total USD si todas las líneas lo tienen, si no Bs. */
private fun montoTexto(monto: com.dusk0382.cecosesolaprecios.ui.common.Monto): String =
    "${monto.moneda} ${formatBs(monto.valor)}"

private fun compartirCarrito(
    context: Context,
    lineas: List<CartLine>,
    modoMoneda: CurrencyMode,
) {
    val totales = totalesCarrito(lineas.map { it.lineaPrecio() }, modoMoneda) ?: return
    val sb = StringBuilder()
    sb.append("Carrito de Cecosesola\n\n")
    lineas.forEach { l ->
        val importe = l.importeVisibles(modoMoneda)
        sb.append("${formatearNombreProducto(l.nombre)} ×${l.quantity} = ${montoTexto(importe.principal)}")
        importe.secundario?.let { sb.append(" (${montoTexto(it)})") }
        sb.append("\n")
    }
    sb.append("\nTotal: ${montoTexto(totales.principal)}")
    totales.secundario?.let { sb.append(" (${montoTexto(it)})") }
    if (totales.faltanUsd) sb.append("\nFaltan precios en dólares.")

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Compartir carrito"))
}
