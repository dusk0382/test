package com.dusk0382.cecosesolaprecios.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repo: ProductRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val id: Long = checkNotNull(savedStateHandle["productId"])

    /**
     * Tres estados separados (Cargando/NoEncontrado/Listo); `onStart` emite
     * [Cargando] antes de la primera emisión asíncrona de Room.
     */
    val estado: StateFlow<EstadoDetalle> = repo.byIdFlow(id)
        .map { producto ->
            if (producto == null) EstadoDetalle.NoEncontrado else EstadoDetalle.Listo(producto)
        }
        .onStart { emit(EstadoDetalle.Cargando) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoDetalle.Cargando)

    val esFavorito: StateFlow<Boolean> = repo.isFavoriteFlow(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** El DAO devuelve Int? (sin fila) -> 0 para la UI. */
    val cantidadEnCarrito: StateFlow<Int> = repo.cartQuantityFlow(id)
        .map { it ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun toggleFavorite() = viewModelScope.launch { repo.toggleFavorite(id) }

    fun setQuantity(q: Int) = viewModelScope.launch { repo.setQuantity(id, q) }
}

/** Estados posibles de la ficha. */
sealed interface EstadoDetalle {
    /** Room todavía no emitió. */
    data object Cargando : EstadoDetalle

    /** La fila no existe; se avisa en vez de dejar un hueco. */
    data object NoEncontrado : EstadoDetalle

    data class Listo(val producto: ProductEntity) : EstadoDetalle
}
