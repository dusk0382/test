package com.dusk0382.cecosesolaprecios.ui.catalog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.data.local.ClaseConteo
import com.dusk0382.cecosesolaprecios.domain.Rubro
import com.dusk0382.cecosesolaprecios.domain.etiquetaVisible
import com.dusk0382.cecosesolaprecios.ui.common.RenglonProducto
import com.dusk0382.cecosesolaprecios.ui.common.ReservaBarraFlotante
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import com.dusk0382.cecosesolaprecios.ui.theme.Movimiento
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Catálogo: buscador, filtros con badge y ajustes en la cabecera. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    vm: CatalogViewModel,
    onOpenDetail: (Long) -> Unit,
    onSettings: () -> Unit = {},
) {
    val densidad = LocalDensity.current
    val alturaExpandida = with(densidad) { AlturaCabeceraExpandida.toPx() }
    val alturaColapsada = with(densidad) { AlturaCabeceraColapsada.toPx() }
    val topBarState = rememberTopAppBarState(
        initialHeightOffsetLimit = -(alturaExpandida - alturaColapsada),
    )
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topBarState)
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val productos = resultados.productos
    val clasesSel by vm.clasesSel.collectAsStateWithLifecycle()
    val orden by vm.orden.collectAsStateWithLifecycle()
    val sincronizando by vm.sincronizando.collectAsStateWithLifecycle()
    val cantidades by vm.cantidades.collectAsStateWithLifecycle()
    val favoritos by vm.favoritos.collectAsStateWithLifecycle()
    // Derivado del estado leído: evita StateFlow/emisión extra.
    val hayFiltros = clasesSel.isNotEmpty()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    // rememberUpdatedState y lambdas por localId evitan recomponer tarjetas.
    val abrirDetalle by rememberUpdatedState(onOpenDetail)

    // Refresh fallido se muestra en snackbar y se consume.
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbar.showSnackbar(it)
            vm.consumirMensaje()
        }
    }

    // query es inmediato; consultaSettled es el que produjo la lista visible.
    var query by rememberSaveable { mutableStateOf(vm.busquedaInicial()) }
    var filtrosAbiertos by rememberSaveable { mutableStateOf(false) }

    // Sincroniza query restaurado con el ViewModel tras muerte de proceso.
    LaunchedEffect(Unit) {
        if (query != vm.busquedaInicial()) vm.onBusquedaChange(query)
    }

    // gridState y posición previa sobreviven a la ficha abierta.
    val gridState = rememberLazyGridState()
    val consultaSettled by vm.consultaSettled.collectAsStateWithLifecycle()

    // Solo restaurar scroll cuando resultados.clave == claveDeseada.
    val claveDeseada = remember(consultaSettled, clasesSel, orden) {
        claveCatalogo(consultaSettled, clasesSel, orden)
    }
    val claveFiltros = remember(clasesSel, orden) {
        claveCatalogo("", clasesSel, orden)
    }

    var posicionAntesDeBuscar by rememberSaveable { mutableStateOf<Int?>(null) }
    var ultimaConsulta by rememberSaveable { mutableStateOf(consultaSettled) }
    var claveFiltrosAnterior by rememberSaveable { mutableStateOf(claveFiltros) }
    var objetivoPendiente by rememberSaveable { mutableStateOf<Int?>(null) }

    // Primera evaluación no decide: tras morir proceso consultaSettled arranca en "".
    var primeraEvaluacion by remember { mutableStateOf(true) }

    LaunchedEffect(consultaSettled) {
        if (primeraEvaluacion) {
            primeraEvaluacion = false
            ultimaConsulta = consultaSettled
            return@LaunchedEffect
        }
        if (ultimaConsulta == consultaSettled) return@LaunchedEffect
        val decision = decidirScrollBusqueda(
            consultaAnterior = ultimaConsulta,
            consultaNueva = consultaSettled,
            indiceActual = gridState.firstVisibleItemIndex,
            posicionPrevia = posicionAntesDeBuscar,
        )
        ultimaConsulta = consultaSettled
        posicionAntesDeBuscar = decision.posicionPrevia
        decision.destino?.let { objetivoPendiente = it }
    }

    // Filtros y orden cambian el conjunto: ir arriba.
    LaunchedEffect(claveFiltros) {
        if (claveFiltrosAnterior != claveFiltros) {
            claveFiltrosAnterior = claveFiltros
            objetivoPendiente = 0
        }
    }

    // Aplicar destino solo cuando la lista coincide con el estado actual.
    LaunchedEffect(objetivoPendiente, resultados.clave, productos.size) {
        val objetivo = objetivoPendiente ?: return@LaunchedEffect
        if (resultados.clave != claveDeseada) return@LaunchedEffect
        if (productos.isEmpty()) {
            objetivoPendiente = null
            return@LaunchedEffect
        }
        gridState.scrollToItem(objetivo.coerceIn(0, productos.lastIndex))
        objetivoPendiente = null
    }

    Box(Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection)) {
        Column(Modifier.fillMaxSize()) {
            CabeceraCatalogo(
                estado = topBarState,
                alturaExpandida = alturaExpandida,
                alturaColapsada = alturaColapsada,
                filtrosActivos = clasesSel.size,
                onFiltros = { filtrosAbiertos = true },
                onAjustes = onSettings,
            )

            // — Buscador: icono de búsqueda, texto, limpiar —
            CampoBusqueda(
                // Lector de query: la lectura ocurre dentro del campo.
                query = { query },
                onChange = { query = it; vm.onBusquedaChange(it) },
                modifier = Modifier.padding(horizontal = Espacio.l, vertical = Espacio.s),
            )

            // — Filtros activos como chips descartables, sólo mientras existan —
            if (clasesSel.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Espacio.l),
                    horizontalArrangement = Arrangement.spacedBy(Espacio.s),
                ) {
                    lazyItems(clasesSel.sorted()) { clase ->
                        FilterChip(
                            selected = true,
                            onClick = { vm.toggleClase(clase) },
                            label = { Text(etiquetaClase(clase)) },
                            trailingIcon = {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Quitar filtro",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                        )
                    }
                }
            }

            // — Contenido: estado vacío ↔ grilla, con crossfade (no corte seco) —
            PullToRefreshBox(
                isRefreshing = sincronizando,
                onRefresh = vm::refresh,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                // resultados.inicial: Room aún no respondió; no mostrar vacío falso.
                if (resultados.inicial) {
                    Box(Modifier.fillMaxSize())
                } else {
                    Crossfade(
                        targetState = productos.isEmpty(),
                        animationSpec = Movimiento.fastEffectsSpec(),
                        label = "catalogo-estado",
                        modifier = Modifier.fillMaxSize(),
                    ) { vacio ->
                        if (vacio) {
                            // Total solo en rama vacía: sin COUNT con grilla llena.
                            val total by vm.total.collectAsStateWithLifecycle()
                            if (total == null) {
                                Box(Modifier.fillMaxSize())
                            } else {
                                EstadoVacio(
                                    total = total!!,
                                    query = consultaSettled,
                                    esperando = query.trim() != consultaSettled.trim(),
                                    conFiltros = hayFiltros,
                                    onQuitarBusqueda = { query = ""; vm.onBusquedaChange("") },
                                    onLimpiarFiltros = vm::limpiarFiltros,
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 150.dp),
                                state = gridState,
                                contentPadding = PaddingValues(
                                    start = Espacio.m,
                                    top = Espacio.m,
                                    end = Espacio.m,
                                    bottom = ReservaBarraFlotante,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(Espacio.m),
                                verticalArrangement = Arrangement.spacedBy(Espacio.m),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(productos, key = { it.localId }) { p ->
                                    val onCantidad: (Int) -> Unit = remember(p.localId) {
                                        { q -> vm.setCantidad(p.localId, q) }
                                    }
                                    val onFavorito: () -> Unit = remember(p.localId) {
                                        { vm.toggleFavorito(p.localId) }
                                    }
                                    val onClick: () -> Unit = remember(p.localId) {
                                        { abrirDetalle(p.localId) }
                                    }
                                    // Sin fades (coste en G25); la colocación sigue animando.
                                    val itemModifier = remember(p.localId) {
                                        Modifier.animateItem(
                                            fadeInSpec = null,
                                            fadeOutSpec = null,
                                        )
                                    }
                                    RenglonProducto(
                                        producto = p,
                                        cantidad = cantidades[p.localId] ?: 0,
                                        esFavorito = p.localId in favoritos,
                                        onCantidad = onCantidad,
                                        onFavorito = onFavorito,
                                        onClick = onClick,
                                        modifier = itemModifier,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = ReservaBarraFlotante)
                .padding(horizontal = Espacio.l),
        )
    }

    if (filtrosAbiertos) {
        HojaFiltros(
            conteoClasesFlow = vm.conteoClases,
            clasesSel = clasesSel,
            orden = orden,
            conteoResultados = productos.size,
            onOrden = vm::onOrdenClick,
            onToggleClase = vm::toggleClase,
            onLimpiar = vm::limpiarFiltros,
            onCerrar = { filtrosAbiertos = false },
        )
    }
}

/** "DESPENSA" -> "Despensa"; fallback al nombre si no es un rubro. */
private fun etiquetaClase(nombre: String): String =
    runCatching { Rubro.valueOf(nombre).etiquetaVisible() }.getOrDefault(nombre)

private val AlturaCabeceraExpandida = 112.dp
private val AlturaCabeceraColapsada = 64.dp

@Composable
private fun CabeceraCatalogo(
    estado: TopAppBarState,
    alturaExpandida: Float,
    alturaColapsada: Float,
    filtrosActivos: Int,
    onFiltros: () -> Unit,
    onAjustes: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val altura = (alturaExpandida + estado.heightOffset)
                        .coerceIn(alturaColapsada, alturaExpandida)
                        .roundToInt()
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = constraints.maxWidth,
                            maxWidth = constraints.maxWidth,
                            minHeight = altura,
                            maxHeight = altura,
                        ),
                    )
                    layout(placeable.width, altura) { placeable.place(0, 0) }
                },
        ) {
            Text(
                "Precios",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = Espacio.l, bottom = Espacio.m),
            )
            Row(Modifier.align(Alignment.TopEnd)) {
                IconButton(onClick = onFiltros) {
                    BadgedBox(
                        badge = {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = filtrosActivos > 0,
                                enter = fadeIn(animationSpec = Movimiento.fastEffectsSpec()) +
                                    scaleIn(
                                        initialScale = 0.6f,
                                        animationSpec = Movimiento.fastSpatialSpec(),
                                    ),
                                exit = fadeOut(animationSpec = Movimiento.fastEffectsSpec()) +
                                    scaleOut(
                                        targetScale = 0.6f,
                                        animationSpec = Movimiento.fastSpatialSpec(),
                                    ),
                            ) {
                                Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                    Text("$filtrosActivos")
                                }
                            }
                        },
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_filter),
                            contentDescription = "Filtros",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onAjustes) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        contentDescription = "Ajustes",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Buscador: placeholder y campo comparten layout/padding vía `decorationBox`
 * (la sobrecarga String de BasicTextField no tiene `placeholder`). ImeAction.Search
 * necesita `onSearch` para no dejar una tecla muerta.
 */
@Composable
private fun CampoBusqueda(
    query: () -> String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Lectura diferida: pasar el String invalidaría toda la pantalla por tecla.
    val texto = query()
    val hayTexto = texto.isNotEmpty()
    val foco = LocalFocusManager.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Espacio.toqueMinimo)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.extraLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = Espacio.l).size(20.dp),
        )
        BasicTextField(
            value = texto,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            // onSurface: el naranja sobre el buscador no llega a 3:1 para el cursor.
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    // La búsqueda ya se consultó; el teclado tapa resultados.
                    foco.clearFocus()
                },
            ),
            decorationBox = { campo ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (!hayTexto) {
                        Text(
                            text = "Buscar producto o código de barras",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            // Placeholder sin semántica: el campo ya anuncia contentDescription.
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    campo()
                }
            },
            // BasicTextField no expone label; sin esto TalkBack no dice de qué campo es.
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Espacio.s)
                .semantics { contentDescription = "Buscar producto o código de barras" },
        )
        AnimatedVisibility(
            visible = hayTexto,
            enter = fadeIn(animationSpec = Movimiento.fastEffectsSpec()) +
                scaleIn(
                    initialScale = 0.8f,
                    animationSpec = Movimiento.fastSpatialSpec(),
                ),
            exit = fadeOut(animationSpec = Movimiento.fastEffectsSpec()) +
                scaleOut(
                    targetScale = 0.8f,
                    animationSpec = Movimiento.fastSpatialSpec(),
                ),
        ) {
            IconButton(onClick = { onChange("") }) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = "Limpiar búsqueda",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(Espacio.s))
    }
}

/** Estado vacío con causa y salida (búsqueda o filtros). */
@Composable
private fun EstadoVacio(
    total: Int,
    query: String,
    esperando: Boolean,
    conFiltros: Boolean,
    onQuitarBusqueda: () -> Unit,
    onLimpiarFiltros: () -> Unit,
) {
    val buscando = query.isNotBlank()
    val mostrada = query.trim()
    // total null evita "Cargando" falso; esperando cubre el debounce.
    val (mensaje, accion) = when {
        total == 0 -> "Aún no hay precios cargados.\nJala hacia abajo para sincronizar." to null
        esperando -> "Buscando…" to null
        buscando && conFiltros ->
            "Ningún producto coincide con «$mostrada» en los rubros que elegiste." to
                ("Quitar la búsqueda" to onQuitarBusqueda)
        buscando -> "Sin resultados para «$mostrada»." to ("Quitar la búsqueda" to onQuitarBusqueda)
        conFiltros -> "Ningún producto en los rubros que elegiste." to
            ("Limpiar los filtros" to onLimpiarFiltros)
        else -> "Sin productos para mostrar." to null
    }
    Column(
        Modifier.fillMaxSize().padding(Espacio.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (accion != null) {
            Spacer(Modifier.height(Espacio.m))
            TextButton(onClick = accion.second) { Text(accion.first) }
        }
    }
}

/** Hoja de filtros: orden y rubros con conteo, multi-selección y scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaFiltros(
    conteoClasesFlow: StateFlow<List<ClaseConteo>>,
    clasesSel: Set<String>,
    orden: Orden,
    conteoResultados: Int,
    onOrden: (Orden) -> Unit,
    onToggleClase: (String) -> Unit,
    onLimpiar: () -> Unit,
    onCerrar: () -> Unit,
) {
    val conteoClases by conteoClasesFlow.collectAsStateWithLifecycle()
    val opciones = (
        conteoClases +
            clasesSel
                .filter { clase -> conteoClases.none { it.clase == clase } }
                .map { ClaseConteo(clase = it, total = 0) }
        ).sortedByDescending { it.total }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.l)
                .padding(top = Espacio.s, bottom = Espacio.xxl),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Filtros", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (conteoResultados == 1) "1 producto" else "$conteoResultados productos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onLimpiar, enabled = clasesSel.isNotEmpty()) {
                    Text("Limpiar")
                }
            }

            Spacer(Modifier.height(Espacio.xl))
            Text("Ordenar por", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Espacio.s))
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                Orden.entries.forEach { opcion ->
                    FilaFiltro(
                        seleccionado = orden == opcion,
                        onClick = { onOrden(opcion) },
                        role = Role.RadioButton,
                        texto = opcion.label,
                        radio = true,
                    )
                }
            }

            Spacer(Modifier.height(Espacio.xl))
            Text("Rubros", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(Espacio.s))
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                opciones.forEach { cc ->
                    FilaFiltro(
                        seleccionado = cc.clase in clasesSel,
                        onClick = { onToggleClase(cc.clase) },
                        role = Role.Checkbox,
                        texto = etiquetaClase(cc.clase),
                        conteo = cc.total,
                        radio = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaFiltro(
    seleccionado: Boolean,
    onClick: () -> Unit,
    role: Role,
    texto: String,
    radio: Boolean,
    conteo: Int? = null,
) {
    val fondo by animateColorAsState(
        targetValue = if (seleccionado) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = Movimiento.defaultEffectsSpec<Color>(),
        label = "filtro-fondo",
    )
    val tinta by animateColorAsState(
        targetValue = if (seleccionado) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = Movimiento.defaultEffectsSpec<Color>(),
        label = "filtro-tinta",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Espacio.toqueMinimo)
            .clip(MaterialTheme.shapes.large)
            .background(fondo)
            .selectable(
                selected = seleccionado,
                onClick = onClick,
                role = role,
            )
            .padding(horizontal = Espacio.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (radio) {
            RadioButton(
                selected = seleccionado,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        } else {
            Checkbox(
                checked = seleccionado,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    checkmarkColor = MaterialTheme.colorScheme.secondaryContainer,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
        Spacer(Modifier.width(Espacio.xs))
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            color = tinta,
            modifier = Modifier.weight(1f),
        )
        if (conteo != null) {
            Text(
                "$conteo",
                style = MaterialTheme.typography.labelLarge,
                color = if (seleccionado) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
