package com.dusk0382.cecosesolaprecios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dusk0382.cecosesolaprecios.data.prefs.ThemeMode
import com.dusk0382.cecosesolaprecios.nav.Dest
import com.dusk0382.cecosesolaprecios.nav.Routes
import com.dusk0382.cecosesolaprecios.ui.MainViewModel
import com.dusk0382.cecosesolaprecios.ui.cart.CartScreen
import com.dusk0382.cecosesolaprecios.ui.cart.CartViewModel
import com.dusk0382.cecosesolaprecios.ui.catalog.CatalogScreen
import com.dusk0382.cecosesolaprecios.ui.catalog.CatalogViewModel
import com.dusk0382.cecosesolaprecios.ui.common.LocalCurrencyMode
import com.dusk0382.cecosesolaprecios.ui.common.LocalShowDelta
import com.dusk0382.cecosesolaprecios.ui.detail.DetailScreen
import com.dusk0382.cecosesolaprecios.ui.favorites.FavoritesScreen
import com.dusk0382.cecosesolaprecios.ui.scanner.ScannerScreen
import com.dusk0382.cecosesolaprecios.ui.settings.AparienciaScreen
import com.dusk0382.cecosesolaprecios.ui.settings.DatosScreen
import com.dusk0382.cecosesolaprecios.ui.settings.PreciosSettingsScreen
import com.dusk0382.cecosesolaprecios.ui.settings.SettingsScreen
import com.dusk0382.cecosesolaprecios.ui.theme.CecosesolaTheme
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // El super va PRIMERO y sin excusas: ActivityThread exige que onCreate
        // desemboque en Activity.onCreate (si no, SuperNotCalledException y la
        // app muere antes del primer frame).
        super.onCreate(savedInstanceState)
        // Edge-to-edge explícito (targetSdk 35 lo fuerza igual): sin esta llamada
        // los iconos de las system bars dependen del default del sistema. La
        // versión de ComponentActivity maneja ambos barras automaticamente.
        enableEdgeToEdge()
        setContent {
            // El tema y la moneda viven en la Activity: la altura de composición
            // de arriba (CecosesolaTheme + CompositionLocal) es lo único que
            // cambia, así que un toggle recompone el árbol una vez, no por frame.
            val mainVm: MainViewModel = hiltViewModel()
            val themeMode by mainVm.themeMode.collectAsStateWithLifecycle()
            val textSizeMode by mainVm.textSizeMode.collectAsStateWithLifecycle()
            val currencyMode by mainVm.currencyMode.collectAsStateWithLifecycle()
            val showDelta by mainVm.showDelta.collectAsStateWithLifecycle()

            val oscuro = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val densidadBase = LocalDensity.current

            CecosesolaTheme(darkTheme = oscuro) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        densidadBase.density,
                        densidadBase.fontScale * textSizeMode.scale,
                    ),
                    LocalCurrencyMode provides currencyMode,
                    LocalShowDelta provides showDelta,
                ) {
                    Surface(color = MaterialTheme.colorScheme.background) {
                        AppNav(mainVm)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
/**
 * `mainVm` se pasa desde `setContent` a propósito: Ajustes lo necesita, y si lo
 * pidiera con `hiltViewModel()` resolvería al NavBackStackEntry del AJUSTES en vez
 * de a la Activity, creando una segunda instancia con otros dos suscriptores de
 * DataStore. Con `stateIn(Eagerly)`, eso hacía que la primera composición de
 * Ajustes mostrara los valores por defecto y saltara al guardado.
 */
private fun AppNav(mainVm: MainViewModel) {
    val navController = rememberNavController()
    val destinos = listOf(Dest.Catalogo, Dest.Favoritos, Dest.Carrito)
    val backStack by navController.currentBackStackEntryAsState()
    val actual = backStack?.destination

    // Hoisted a este nivel (scope de Activity, no de cada entrada del back stack):
    // el badge, el catálogo y el escáner comparten instancia. Si cada pantalla
    // creara la suya, el badge del carrito se reiniciaría en cada navegación.
    val cartVm: CartViewModel = hiltViewModel()
    val catalogVm: CatalogViewModel = hiltViewModel()
    val cartCount by cartVm.count.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Destinos sin barra inferior: tareas de pantalla completa (DESIGN.md §7).
    val rutaActual = actual?.route
    val barraVisible = rutaActual in destinos.map { it.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // AnimatedVisibility desmonta la barra al salir (ciclo de vida
            // correcto); el slide sigue la convención de M3 para el bottom bar.
            AnimatedVisibility(
                visible = barraVisible,
                // 150 ms, el mismo tiempo del fade del NavHost: la barra no
                // sobrevive a la transición de pantalla ni llega tarde.
                enter = fadeIn(tween(150)) + slideInVertically(animationSpec = tween(150)) { it },
                exit = fadeOut(tween(150)) + slideOutVertically(animationSpec = tween(150)) { it },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Espacio.l, vertical = Espacio.s)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowElevation = 6.dp,
                    ) {
                        ShortNavigationBar(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            destinos.forEach { d ->
                                val seleccionada = actual?.hierarchy?.any { it.route == d.route } == true
                                ShortNavigationBarItem(
                                    selected = seleccionada,
                                    onClick = {
                                        navController.navigate(d.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = d == Dest.Carrito && cartCount > 0,
                                                    enter = fadeIn(tween(150)),
                                                    exit = fadeOut(tween(150)),
                                                ) {
                                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                        Text("$cartCount")
                                                    }
                                                }
                                            },
                                        ) {
                                            Icon(
                                                if (seleccionada) d.selectedIcon else d.unselectedIcon,
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    label = { Text(d.label) },
                                    iconPosition = NavigationItemIconPosition.Top,
                                )
                            }
                            ShortNavigationBarItem(
                                selected = false,
                                onClick = {
                                    navController.navigate(Routes.ESCANER) { launchSingleTop = true }
                                },
                                icon = {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_qr_scanner),
                                                contentDescription = null,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                },
                                label = {
                                    Text(
                                        "Escáner",
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                iconPosition = NavigationItemIconPosition.Top,
                            )
                        }
                    }
                }
            }
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            NavHost(
                navController = navController,
                startDestination = Dest.Catalogo.route,
                // Fade de 150ms al entrar y salir de cada destino (DESIGN.md §5):
                // da continuidad entre pestañas sin desplazar el contenido, que en
                // una grilla de 518 productos en un Mali-G52 sale más caro de lo que
                // aporta. Sin transición el salto de pantalla se lee como un parpadeo.
                enterTransition = { fadeIn(tween(150)) },
                exitTransition = { fadeOut(tween(150)) },
                popEnterTransition = { fadeIn(tween(150)) },
                popExitTransition = { fadeOut(tween(150)) },
            ) {
                composable(Dest.Catalogo.route) {
                    CatalogScreen(
                        vm = catalogVm,
                        onOpenDetail = { id -> navController.navigate(Routes.detalle(id)) },
                        onSettings = { navController.navigate(Routes.AJUSTES) },
                    )
                }
                composable(Dest.Favoritos.route) {
                    FavoritesScreen(
                        onOpenDetail = { id -> navController.navigate(Routes.detalle(id)) },
                    )
                }
                composable(Dest.Carrito.route) {
                    CartScreen(vm = cartVm)
                }
                composable(
                    Routes.DETALLE,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType }),
                ) {
                    DetailScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.AJUSTES) {
                    // Se pasa el MainViewModel de la Activity en vez de dejar que
                    // la pantalla pida el suyo con hiltViewModel(): dentro de un
                    // composable() el owner es el NavBackStackEntry, no la
                    // Activity, así que eso creaba una **segunda** instancia con
                    // otros dos suscriptores de DataStore. Con dos instancias y
                    // `stateIn(Eagerly)`, la primera composición de Ajustes
                    // arrancaba con los valores por defecto y saltaba al valor
                    // guardado: con tema oscuro y USD activados se veía el
                    // parpadeo de "Sistema" y el interruptor apagado.
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onApariencia = { navController.navigate(Routes.APARIENCIA) },
                        onPrecios = { navController.navigate(Routes.PRECIOS_AJUSTES) },
                        onDatos = { navController.navigate(Routes.DATOS) },
                        mainVm = mainVm,
                    )
                }
                composable(Routes.DATOS) {
                    DatosScreen(
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.APARIENCIA) {
                    AparienciaScreen(
                        onBack = { navController.popBackStack() },
                        mainVm = mainVm,
                    )
                }
                composable(Routes.PRECIOS_AJUSTES) {
                    PreciosSettingsScreen(
                        onBack = { navController.popBackStack() },
                        mainVm = mainVm,
                    )
                }
                composable(Routes.ESCANER) {
                    ScannerScreen(
                        onFound = { id ->
                            // El escáner se saca del back stack: al volver desde el
                            // detalle el usuario cae en el catálogo, no otra vez en
                            // la cámara.
                            navController.navigate(Routes.detalle(id)) {
                                popUpTo(Routes.ESCANER) { inclusive = true }
                            }
                        },
                        onNotFound = { codigo ->
                            navController.popBackStack()
                            // Buscar por dígitos del código no puede dar resultados
                            // (los nombres no contienen el EAN): el snackbar es
                            // honesto y sugiere el camino que sí funciona.
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "El código $codigo no está en la lista. Prueba a buscarlo por nombre.",
                                )
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
