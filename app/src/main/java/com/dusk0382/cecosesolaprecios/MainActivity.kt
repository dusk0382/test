package com.dusk0382.cecosesolaprecios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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
import com.dusk0382.cecosesolaprecios.data.sync.SyncScheduler
import com.dusk0382.cecosesolaprecios.nav.Dest
import com.dusk0382.cecosesolaprecios.nav.Routes
import com.dusk0382.cecosesolaprecios.ui.MainViewModel
import com.dusk0382.cecosesolaprecios.ui.cart.CartScreen
import com.dusk0382.cecosesolaprecios.ui.cart.CartViewModel
import com.dusk0382.cecosesolaprecios.ui.catalog.CatalogScreen
import com.dusk0382.cecosesolaprecios.ui.catalog.CatalogViewModel
import com.dusk0382.cecosesolaprecios.ui.common.BarraNavegacionFlotante
import com.dusk0382.cecosesolaprecios.ui.common.LocalCurrencyMode
import com.dusk0382.cecosesolaprecios.ui.common.LocalShowDelta
import com.dusk0382.cecosesolaprecios.ui.common.ReservaBarraFlotante
import com.dusk0382.cecosesolaprecios.ui.detail.DetailScreen
import com.dusk0382.cecosesolaprecios.ui.favorites.FavoritesScreen
import com.dusk0382.cecosesolaprecios.ui.scanner.ScannerScreen
import com.dusk0382.cecosesolaprecios.ui.settings.AparienciaScreen
import com.dusk0382.cecosesolaprecios.ui.settings.DatosScreen
import com.dusk0382.cecosesolaprecios.ui.settings.PreciosSettingsScreen
import com.dusk0382.cecosesolaprecios.ui.settings.SettingsScreen
import com.dusk0382.cecosesolaprecios.ui.theme.CecosesolaTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

private fun indiceDestino(ruta: String?): Int = when (ruta) {
    Dest.Catalogo.route -> 0
    Dest.Favoritos.route -> 1
    Dest.Carrito.route -> 2
    else -> -1
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // TargetSdk 35 fuerza edge-to-edge; llamarlo explícito fija los iconos de system bars.
        enableEdgeToEdge()
        // WorkManager después del primer frame: no compite con el arranque en gama baja.
        window.decorView.post { SyncScheduler.schedule(applicationContext) }
        setContent {
            // Tema y moneda viven aquí: un toggle recompone el árbol una vez.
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
 * `mainVm` se pasa desde `setContent`: dentro de `composable()`, `hiltViewModel()`
 * resolvería al NavBackStackEntry y crearía una segunda instancia de DataStore.
 */
private fun AppNav(mainVm: MainViewModel) {
    val navController = rememberNavController()
    val motion = MaterialTheme.motionScheme
    val destinos = remember { listOf(Dest.Catalogo, Dest.Favoritos, Dest.Carrito) }
    val rutasBarra = remember(destinos) { destinos.map { it.route }.toSet() }
    val backStack by navController.currentBackStackEntryAsState()
    val actual = backStack?.destination

    // Hoisted a Activity: badge, catálogo y escáner comparten instancia.
    val cartVm: CartViewModel = hiltViewModel()
    val catalogVm: CatalogViewModel = hiltViewModel()
    val cartCount by cartVm.count.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val rutaActual = actual?.route
    val barraVisible = rutaActual in rutasBarra
    val irA: (Dest) -> Unit = { d ->
        navController.navigate(d.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                snackbarHostState,
                modifier = Modifier.padding(bottom = ReservaBarraFlotante),
            )
        },
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets)) {
            NavHost(
                navController = navController,
                startDestination = Dest.Catalogo.route,
                enterTransition = {
                    val origen = indiceDestino(initialState.destination.route)
                    val destino = indiceDestino(targetState.destination.route)
                    when {
                        origen >= 0 && destino >= 0 -> {
                            val avanza = destino > origen
                            slideInHorizontally(
                                animationSpec = motion.defaultSpatialSpec(),
                                initialOffsetX = { ancho -> if (avanza) ancho / 4 else -ancho / 4 },
                            ) + fadeIn(animationSpec = motion.defaultEffectsSpec())
                        }
                        targetState.destination.route == Routes.ESCANER ->
                            scaleIn(
                                initialScale = 0.86f,
                                animationSpec = motion.defaultSpatialSpec(),
                            ) + fadeIn(animationSpec = motion.defaultEffectsSpec())
                        else -> slideInHorizontally(
                            animationSpec = motion.defaultSpatialSpec(),
                            initialOffsetX = { ancho -> ancho / 3 },
                        ) + fadeIn(animationSpec = motion.defaultEffectsSpec())
                    }
                },
                exitTransition = {
                    val origen = indiceDestino(initialState.destination.route)
                    val destino = indiceDestino(targetState.destination.route)
                    when {
                        origen >= 0 && destino >= 0 -> {
                            val avanza = destino > origen
                            slideOutHorizontally(
                                animationSpec = motion.fastSpatialSpec(),
                                targetOffsetX = { ancho -> if (avanza) -ancho / 6 else ancho / 6 },
                            ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                        }
                        initialState.destination.route == Routes.ESCANER ->
                            scaleOut(
                                targetScale = 0.9f,
                                animationSpec = motion.fastSpatialSpec(),
                            ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                        else -> slideOutHorizontally(
                            animationSpec = motion.fastSpatialSpec(),
                            targetOffsetX = { ancho -> -ancho / 5 },
                        ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                    }
                },
                popEnterTransition = {
                    val origen = indiceDestino(initialState.destination.route)
                    val destino = indiceDestino(targetState.destination.route)
                    if (origen >= 0 && destino >= 0) {
                        val avanza = destino > origen
                        slideInHorizontally(
                            animationSpec = motion.defaultSpatialSpec(),
                            initialOffsetX = { ancho -> if (avanza) ancho / 4 else -ancho / 4 },
                        ) + fadeIn(animationSpec = motion.defaultEffectsSpec())
                    } else {
                        slideInHorizontally(
                            animationSpec = motion.defaultSpatialSpec(),
                            initialOffsetX = { ancho -> -ancho / 3 },
                        ) + fadeIn(animationSpec = motion.defaultEffectsSpec())
                    }
                },
                popExitTransition = {
                    if (initialState.destination.route == Routes.ESCANER) {
                        scaleOut(
                            targetScale = 0.9f,
                            animationSpec = motion.fastSpatialSpec(),
                        ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                    } else {
                        slideOutHorizontally(
                            animationSpec = motion.fastSpatialSpec(),
                            targetOffsetX = { ancho -> ancho / 3 },
                        ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                    }
                },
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
                        onExplore = { irA(Dest.Catalogo) },
                    )
                }
                composable(Dest.Carrito.route) {
                    CartScreen(
                        vm = cartVm,
                        onExplore = { irA(Dest.Catalogo) },
                    )
                }
                composable(
                    Routes.DETALLE,
                    arguments = listOf(navArgument("productId") { type = NavType.LongType }),
                ) {
                    DetailScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.AJUSTES) {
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
                            // Saca el escáner del back stack: volver del detalle cae en catálogo.
                            navController.navigate(Routes.detalle(id)) {
                                popUpTo(Routes.ESCANER) { inclusive = true }
                            }
                        },
                        onNotFound = { codigo ->
                            navController.popBackStack()
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    "El código $codigo no está en la lista.",
                                )
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            // Overlay real: la barra flota sobre el contenido sin reservar franja en Scaffold.
            AnimatedVisibility(
                visible = barraVisible,
                enter = fadeIn(animationSpec = motion.fastEffectsSpec()) +
                    slideInVertically(animationSpec = motion.defaultSpatialSpec()) { it },
                exit = fadeOut(animationSpec = motion.fastEffectsSpec()) +
                    slideOutVertically(animationSpec = motion.fastSpatialSpec()) { it },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                BarraNavegacionFlotante(
                    rutaActual = actual?.hierarchy?.firstOrNull { it.route in destinos.map { d -> d.route } }?.route,
                    cartCount = cartCount,
                    onNavigate = irA,
                    onScan = {
                        navController.navigate(Routes.ESCANER) { launchSingleTop = true }
                    },
                )
            }
        }
    }
}
