package com.dusk0382.cecosesolaprecios.ui.catalog

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.local.ClaseConteo
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Orden(val label: String, val key: String) {
    NOMBRE("A–Z", "nombre"),
    PRECIO_ASC("Menor precio", "precio_asc"),
    PRECIO_DESC("Mayor precio", "precio_desc"),
}

/** Clave estable de consulta/filtros/orden; evita restaurar scroll contra la lista anterior. */
internal fun claveCatalogo(consulta: String, clases: Set<String>, orden: Orden): String =
    listOf(
        consulta.trim().lowercase(),
        clases.sorted().joinToString(","),
        orden.key,
    ).joinToString("|")

/** Lista de la grilla + clave que la produjo. */
data class ResultadosCatalogo(
    val clave: String,
    val productos: List<ProductEntity>,
    /** true solo en el valor inicial del `stateIn`: Room todavía no respondió. */
    val inicial: Boolean = false,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repo: ProductRepository,
    private val estadoGuardado: SavedStateHandle,
) : ViewModel() {

    /** Búsqueda; debounce acá y persistida en SavedStateHandle para sobrevivir muerte de proceso. */
    private val _busqueda = MutableStateFlow(
        estadoGuardado.get<String>(CLAVE_BUSQUEDA).orEmpty(),
    )

    /** Clases seleccionadas: multi-selección, OR entre sí. */
    private val _clases = MutableStateFlow(
        estadoGuardado.get<ArrayList<String>>(CLAVE_CLASES).orEmpty().toSet(),
    )
    val clasesSel: StateFlow<Set<String>> = _clases.asStateFlow()

    private val _orden = MutableStateFlow(
        Orden.entries.firstOrNull { it.key == estadoGuardado.get<String>(CLAVE_ORDEN) }
            ?: Orden.NOMBRE,
    )
    val orden: StateFlow<Orden> = _orden.asStateFlow()

    // asStateFlow en lectura: nadie muta el estado de sync desde la UI.
    private val _sincronizando = MutableStateFlow(false)

    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    /** Mensaje de refresh fallido; el snackbar lo muestra y consume. */
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /** Total en base; null hasta que Room responde (un 0 inicial haría mentir el estado vacío). */
    val total: StateFlow<Int?> = repo.countFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Un solo debounce(220) para búsqueda y conteos; Eagerly para no reemitir ""
     * al volver a la UI.
     */
    private val consultaAsentada: StateFlow<String> = _busqueda
        .debounce(220L)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, _busqueda.value)

    /** Búsqueda asentada, la única señal con la que clave y lista cambian juntas. */
    val consultaSettled: StateFlow<String> = consultaAsentada

/** Conteo por clase de la búsqueda actual; sin filtrar por clases elegidas. */
    val conteoClases: StateFlow<List<ClaseConteo>> = consultaAsentada
        .flatMapLatest { q -> repo.conteoPorClaseFlow(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Cantidad por producto en el carrito para steppers. */
    val cantidades: StateFlow<Map<Long, Int>> = repo.cartQuantitiesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Ids de favoritos para el corazón. */
    val favoritos: StateFlow<Set<Long>> = repo.favoriteIdsFlow()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

/** Resultados + clave; debounce solo en búsqueda, filtros/orden consultan ya. */
    val resultados: StateFlow<ResultadosCatalogo> = combine(
        consultaAsentada,
        _clases,
        _orden,
    ) { q, clases, ord -> Triple(q, clases, ord) }
        .flatMapLatest { (q, clases, ord) ->
            val clave = claveCatalogo(q, clases, ord)
            repo.searchFlow(q, clases.sorted(), ord.key)
                .map { ResultadosCatalogo(clave, it) }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            // Clave vacía: lista inicial que aún no corresponde a la consulta.
            ResultadosCatalogo(clave = "", productos = emptyList(), inicial = true),
        )

    /** Valor inicial del campo. */
    fun busquedaInicial(): String = _busqueda.value

    fun onBusquedaChange(v: String) {
        _busqueda.value = v
        estadoGuardado[CLAVE_BUSQUEDA] = v
    }

    fun toggleClase(clase: String) {
        val nuevas = if (clase in _clases.value) _clases.value - clase else _clases.value + clase
        _clases.value = nuevas
        estadoGuardado[CLAVE_CLASES] = ArrayList(nuevas)
    }

    fun limpiarFiltros() {
        _clases.value = emptySet()
        estadoGuardado[CLAVE_CLASES] = ArrayList<String>()
    }

    fun onOrdenClick(o: Orden) {
        _orden.value = o
        estadoGuardado[CLAVE_ORDEN] = o.key
    }

    fun setCantidad(productId: Long, cantidad: Int) = viewModelScope.launch {
        repo.setQuantity(productId, cantidad)
    }

    fun toggleFavorito(productId: Long) = viewModelScope.launch {
        repo.toggleFavorite(productId)
    }

    /**
     * Refresco manual: base sí o sí y enrich en worker; finally libera el flag y
     * cada paso reporta qué falló.
     */
    fun refresh() {
        if (_sincronizando.value) return
        viewModelScope.launch {
            _sincronizando.value = true
            try {
                val sync = runCatching { repo.syncBase() }
                sync.exceptionOrNull()?.let {
                    Log.w("CecoSync", "refresh: syncBase fallo: ${it.message}", it)
                }
                val enrich = if (sync.isSuccess) runCatching { repo.requestEnrich() } else null
                enrich?.exceptionOrNull()?.let {
                    Log.w("CecoSync", "refresh: requestEnrich fallo: ${it.message}", it)
                }
                _mensaje.value = when {
                    sync.isFailure -> "No se pudo actualizar la lista. Revisá tu conexión."
                    enrich?.isFailure == true ->
                        "La lista se actualizó, pero no se pudo iniciar el enriquecimiento."
                    else -> null
                }
            } finally {
                _sincronizando.value = false
            }
        }
    }

    /** Consume el mensaje tras mostrarlo. */
    fun consumirMensaje() {
        _mensaje.value = null
    }

    private companion object {
        const val CLAVE_BUSQUEDA = "busqueda"
        const val CLAVE_CLASES = "clases"
        const val CLAVE_ORDEN = "orden"
    }
}
