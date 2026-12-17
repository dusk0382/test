package com.dusk0382.cecosesolaprecios.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import com.dusk0382.cecosesolaprecios.ui.common.EstadoVacio
import com.dusk0382.cecosesolaprecios.ui.common.RenglonProducto
import com.dusk0382.cecosesolaprecios.ui.common.ReservaBarraFlotante
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val repo: ProductRepository,
) : ViewModel() {
    private val _cargado = MutableStateFlow(false)

    /** True desde la primera emisión de Room: la pantalla no muestra vacío antes. */
    val cargado: StateFlow<Boolean> = _cargado.asStateFlow()

    val favoritos: StateFlow<List<ProductEntity>> = repo.favoritosFlow()
        .onEach { _cargado.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Mismo primitivo que el catálogo: stepper y corazón funcionan igual aquí. */
    val cantidades: StateFlow<Map<Long, Int>> = repo.cartQuantitiesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun setCantidad(productId: Long, cantidad: Int) = viewModelScope.launch {
        repo.setQuantity(productId, cantidad)
    }

    fun toggleFavorito(productId: Long) = viewModelScope.launch {
        repo.toggleFavorite(productId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onOpenDetail: (Long) -> Unit,
    onExplore: () -> Unit,
    vm: FavoritesViewModel = hiltViewModel(),
) {
    val favoritos by vm.favoritos.collectAsStateWithLifecycle()
    val cargado by vm.cargado.collectAsStateWithLifecycle()
    val cantidades by vm.cantidades.collectAsStateWithLifecycle()
    val abrirDetalle by rememberUpdatedState(onOpenDetail)
    var ordenPorNombre by rememberSaveable { mutableStateOf(false) }
    val lista = remember(favoritos, ordenPorNombre) {
        if (ordenPorNombre) favoritos.sortedBy { it.nombreNormalizado } else favoritos
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "Favoritos",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(
                start = Espacio.l,
                end = Espacio.l,
                top = Espacio.m,
                bottom = Espacio.xs,
            ),
        )
        // Solo con favoritos: en el vacío no hay nada que ordenar.
        if (favoritos.isNotEmpty()) {
            val opciones = listOf("Recientes" to false, "A–Z" to true)
            SingleChoiceSegmentedButtonRow(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.l)
                    .padding(bottom = Espacio.s),
            ) {
                opciones.forEachIndexed { i, (etiqueta, porNombre) ->
                    SegmentedButton(
                        selected = ordenPorNombre == porNombre,
                        onClick = { ordenPorNombre = porNombre },
                        shape = SegmentedButtonDefaults.itemShape(i, opciones.size),
                    ) {
                        Text(etiqueta)
                    }
                }
            }
        }
        when {
            // Room todavía no respondió: un hueco honesto, no un vacío falso.
            !cargado -> Box(Modifier.fillMaxWidth().weight(1f))

            favoritos.isEmpty() -> EstadoVacio(
                icono = Icons.Outlined.FavoriteBorder,
                titulo = "Sin favoritos",
                texto = "Toca el corazón en un producto para guardarlo aquí.",
                accion = "Ir a Precios",
                onClick = onExplore,
                modifier = Modifier.weight(1f),
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = Espacio.m,
                    top = Espacio.xs,
                    end = Espacio.m,
                    bottom = ReservaBarraFlotante,
                ),
                horizontalArrangement = Arrangement.spacedBy(Espacio.m),
                verticalArrangement = Arrangement.spacedBy(Espacio.m),
            ) {
                items(lista, key = { it.localId }) { p ->
                    val onCantidad: (Int) -> Unit = remember(p.localId) {
                        { q -> vm.setCantidad(p.localId, q) }
                    }
                    val onFavorito: () -> Unit = remember(p.localId) {
                        { vm.toggleFavorito(p.localId) }
                    }
                    val onClick: () -> Unit = remember(p.localId) {
                        { abrirDetalle(p.localId) }
                    }
                    RenglonProducto(
                        producto = p,
                        cantidad = cantidades[p.localId] ?: 0,
                        // Esta pantalla ya es la lista de favoritos: todos los
                        // ítems lo son. Evita una segunda consulta a Room.
                        esFavorito = true,
                        onCantidad = onCantidad,
                        onFavorito = onFavorito,
                        onClick = onClick,
                        modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null),
                    )
                }
            }
        }
    }
}
