package com.dusk0382.cecosesolaprecios.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.local.ProductEntity
import com.dusk0382.cecosesolaprecios.data.repository.ProductRepository
import com.dusk0382.cecosesolaprecios.domain.esBarcodeValido
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "CecoScanner"

/**
 * Escáner EAN-13 / EAN-8 / UPC-A con CameraX + ML Kit bundled (offline, sin Play
 * Services). Análisis a 720p y KEEP_ONLY_LATEST por CPU en gama baja.
 */
@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val repo: ProductRepository,
) : ViewModel() {

    data class ScanResult(val producto: ProductEntity?, val codigo: String)

    private val _resultado = MutableStateFlow<ScanResult?>(null)
    val resultado: StateFlow<ScanResult?> = _resultado.asStateFlow()

    /** true entre detectar código y resolver Room; observable para mostrar "Buscando…". */
    private val _buscando = MutableStateFlow(false)
    val buscando: StateFlow<Boolean> = _buscando.asStateFlow()

    fun onBarcode(texto: String?) {
        val codigo = texto
            ?.filter(Char::isDigit)
            ?.takeIf { esBarcodeValido(it) }
            ?: return
        if (_buscando.value) return
        _buscando.value = true
        viewModelScope.launch {
            try {
                _resultado.value = ScanResult(repo.byBarcode(codigo), codigo)
            } catch (e: Exception) {
                // Sin try, el error mata el proceso y `buscando` queda true.
                Log.e(TAG, "byBarcode($codigo) falló: ${e.message}", e)
            } finally {
                // finally libera el cerrojo aunque la consulta falle.
                _buscando.value = false
            }
        }
    }

    fun consumido() {
        _resultado.value = null
    }
}

@Composable
fun ScannerScreen(
    onFound: (Long) -> Unit,
    onNotFound: (String) -> Unit,
    onBack: () -> Unit,
    vm: ScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // shouldShowRequestPermissionRationale pide Activity; LocalContext es ContextWrapper.
    val activity = remember(context) { context.findActivity() }

    fun permisoConcedido() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    var permiso by remember { mutableStateOf(permisoConcedido()) }
    // Denegado permanente: pedir otra vez no muestra diálogo; hay que ir a Ajustes.
    var yaPedido by rememberSaveable { mutableStateOf(false) }
    var denegadoPermanente by remember { mutableStateOf(false) }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        permiso = concedido
        yaPedido = true
        if (!concedido) {
            // Sin Activity no se puede consultar; se asume no permanente para reintentar.
            denegadoPermanente = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA,
                )
        }
    }

    // Re-chequea permiso al volver al primer plano (puede concederse en Ajustes).
    DisposableEffect(lifecycleOwner) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) permiso = permisoConcedido()
        }
        lifecycleOwner.lifecycle.addObserver(observador)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observador) }
    }

    LaunchedEffect(Unit) {
        if (!permiso && !yaPedido) lanzadorPermiso.launch(Manifest.permission.CAMERA)
    }

    val resultado by vm.resultado.collectAsStateWithLifecycle()
    val buscando by vm.buscando.collectAsStateWithLifecycle()
    LaunchedEffect(resultado) {
        val r = resultado ?: return@LaunchedEffect

        vm.consumido()
        val producto = r.producto
        if (producto != null) onFound(producto.localId) else onNotFound(r.codigo)
    }

    var estadoCamera by remember { mutableStateOf<EstadoCamera>(EstadoCamera.Vinculando) }
    // Se guarda Camera (no CameraControl) porque sobrevive a rebind; linterna exige flash.
    var camara by remember { mutableStateOf<Camera?>(null) }
    var linterna by remember { mutableStateOf(false) }
    var tieneLinterna by remember { mutableStateOf(false) }

    val colorMarco = MaterialTheme.colorScheme.primary
    val colorSombra = MaterialTheme.colorScheme.scrim
    val motion = MaterialTheme.motionScheme

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = permiso,
            transitionSpec = {
                (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.92f, animationSpec = motion.defaultSpatialSpec())) togetherWith
                    (fadeOut(animationSpec = motion.fastEffectsSpec()) +
                        scaleOut(targetScale = 0.94f, animationSpec = motion.fastSpatialSpec()))
            },
            label = "escaner-permiso",
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) { concedido ->
            if (concedido) {
                Box(Modifier.fillMaxSize()) {
                    CameraAnalyzer(
                        onCode = vm::onBarcode,
                        onEstado = { estadoCamera = it },
                        onCamera = {
                            camara = it
                            tieneLinterna = it.cameraInfo.hasFlashUnit()
                            // Cámara nueva arranca con torch apagado.
                            linterna = false
                        },
                    )
                    val estado = estadoCamera
                    if (estado is EstadoCamera.Vinculando) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    AnimatedVisibility(
                        visible = estado is EstadoCamera.Lista,
                        enter = fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                            scaleIn(
                                initialScale = 0.82f,
                                animationSpec = motion.defaultSpatialSpec(),
                            ),
                        exit = fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            scaleOut(
                                targetScale = 0.9f,
                                animationSpec = motion.fastSpatialSpec(),
                            ),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Canvas(
                            Modifier
                                .fillMaxWidth(0.72f)
                                .aspectRatio(1.4f),
                        ) {
                            val brazo = 28.dp.toPx()
                            val grosor = 3.dp.toPx()
                            val ancho = size.width
                            val alto = size.height

                            fun esquina(ax: Float, ay: Float, bx: Float, by: Float) {
                                drawLine(
                                    colorSombra,
                                    Offset(ax, ay),
                                    Offset(bx, by),
                                    strokeWidth = grosor + 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    colorMarco,
                                    Offset(ax, ay),
                                    Offset(bx, by),
                                    strokeWidth = grosor,
                                    cap = StrokeCap.Round,
                                )
                            }
                            esquina(0f, 0f, brazo, 0f)
                            esquina(0f, 0f, 0f, brazo)
                            esquina(ancho - brazo, 0f, ancho, 0f)
                            esquina(ancho, 0f, ancho, brazo)
                            esquina(0f, alto - brazo, 0f, alto)
                            esquina(0f, alto, brazo, alto)
                            esquina(ancho - brazo, alto, ancho, alto)
                            esquina(ancho, alto - brazo, ancho, alto)
                        }
                    }
                    val error = estado as? EstadoCamera.Error
                    val mensaje = when {
                        buscando -> "Buscando el producto…"
                        error != null -> error.mensaje
                        estado is EstadoCamera.Vinculando -> "Abriendo la cámara…"
                        else -> "Apunta al código de barras"
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = Espacio.l)
                            .padding(bottom = Espacio.xxl),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = mensaje,
                            transitionSpec = {
                                (fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                                    slideInVertically(
                                        animationSpec = motion.defaultSpatialSpec(),
                                    ) { alto -> alto / 4 }) togetherWith
                                    (fadeOut(animationSpec = motion.fastEffectsSpec()) +
                                        slideOutVertically(
                                            animationSpec = motion.fastSpatialSpec(),
                                        ) { alto -> -alto / 4 })
                            },
                            label = "escaner-mensaje",
                        ) { texto ->
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.inverseSurface,
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                shadowElevation = 4.dp,
                            ) {
                                Text(
                                    text = texto,
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(
                                        horizontal = Espacio.l,
                                        vertical = Espacio.m,
                                    ),
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        visible = tieneLinterna,
                        enter = fadeIn(animationSpec = motion.defaultEffectsSpec()) +
                            scaleIn(
                                initialScale = 0.8f,
                                animationSpec = motion.defaultSpatialSpec(),
                            ),
                        exit = fadeOut(animationSpec = motion.fastEffectsSpec()) +
                            scaleOut(
                                targetScale = 0.8f,
                                animationSpec = motion.fastSpatialSpec(),
                            ),
                        modifier = Modifier.align(Alignment.TopStart).padding(Espacio.l),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            shadowElevation = 4.dp,
                        ) {
                            IconButton(onClick = {
                                linterna = !linterna
                                camara?.cameraControl?.enableTorch(linterna)
                            }) {
                                Icon(
                                    painter = painterResource(
                                        if (linterna) R.drawable.ic_flash_on else R.drawable.ic_flash_off,
                                    ),
                                    contentDescription = if (linterna) {
                                        "Apagar linterna"
                                    } else {
                                        "Encender linterna"
                                    },
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = Espacio.xxl),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(88.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_qr_scanner),
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(Espacio.l))
                    Text(
                        "Activa la cámara",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Espacio.xs))
                    Text(
                        "Necesitamos la cámara para leer códigos de barras.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Espacio.l))
                    Button(
                        onClick = {
                            if (denegadoPermanente) {
                                // El sistema ya no mostrará diálogo: ir a Ajustes.
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            } else {
                                lanzadorPermiso.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                    ) {
                        Text(if (denegadoPermanente) "Abrir ajustes" else "Dar permiso")
                    }
                }
            }
        }
        // Salida fuera del if: siempre hace falta un cierre visible.
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 4.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(Espacio.l),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.Close, "Cerrar", modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun CameraAnalyzer(
    onCode: (String?) -> Unit,
    onEstado: (EstadoCamera) -> Unit,
    onCamera: (Camera) -> Unit,
) {
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }

    val scanner: BarcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                )
                .build(),
        )
    }

    // setAnalyzer exige Executor; main mantiene orden con UI y ML Kit usa el suyo.
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }

    DisposableEffect(Unit) {
        onDispose { scanner.close() }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
        update = { view -> bindCamera(view, scanner, executor, onCode, onEstado, onCamera) },
    )
}

/** Estado de cámara reportado a UI; Error explica el bind fallido al usuario. */
sealed interface EstadoCamera {
    data object Vinculando : EstadoCamera
    data object Lista : EstadoCamera

    data class Error(val mensaje: String) : EstadoCamera
}

/**
 * Vincula Preview + ImageAnalysis en `update` para que apunten al PreviewView ya
 * adjunto; `isVinculado` solo pasa a true tras bind exitoso.
 */
private fun bindCamera(
    previewView: PreviewView,
    scanner: BarcodeScanner,
    executor: java.util.concurrent.Executor,
    onCode: (String?) -> Unit,
    onEstado: (EstadoCamera) -> Unit,
    onCamera: (Camera) -> Unit,
) {
    if (previewView.isVinculado) return
    previewView.isVinculado = true
    onEstado(EstadoCamera.Vinculando)

    val future = ProcessCameraProvider.getInstance(previewView.context)
    future.addListener({
        try {
            val provider = future.get()
            val lifecycleOwner = previewView.findViewTreeLifecycleOwner()
            if (lifecycleOwner == null) {
                // Sin owner no hay ciclo de vida: marcar no vinculado para reintentar.
                previewView.isVinculado = false
                onEstado(EstadoCamera.Error("La vista de cámara todavía no está asociada a una pantalla."))
                return@addListener
            }
            provider.unbindAll()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                            ),
                        )
                        .build(),
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { useCase ->
                    useCase.setAnalyzer(executor) { proxy ->
                        val mediaImage = proxy.image
                        if (mediaImage == null) {
                            proxy.close()
                            return@setAnalyzer
                        }
                        try {
                            val input = InputImage.fromMediaImage(
                                mediaImage,
                                proxy.imageInfo.rotationDegrees,
                            )
                            scanner.process(input)
                                .addOnSuccessListener { codes ->
                                    onCode(codes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue)
                                }
                                // El frame sigue vivo mientras ML Kit lo lee.
                                .addOnCompleteListener { proxy.close() }
                        } catch (e: Exception) {
                            Log.w(TAG, "fallo analizando un frame: ${e.message}", e)
                            proxy.close()
                        }
                    }
                }

            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                UseCaseGroup.Builder().addUseCase(preview).addUseCase(analysis).build(),
            )
            onCamera(camera)
            onEstado(EstadoCamera.Lista)
        } catch (e: Exception) {
            previewView.isVinculado = false
            val mensaje = when (e) {
                is IllegalArgumentException ->
                    "Este equipo no tiene una cámara trasera disponible."
                else -> "No se pudo abrir la cámara: ${e.message ?: e::class.simpleName}"
            }
            Log.e(TAG, "bindCamera falló: $mensaje", e)
            onEstado(EstadoCamera.Error(mensaje))
        }
    }, executor)
}

/** Marcador en tag de PreviewView: true solo tras bind exitoso; false en fallo. */
private var PreviewView.isVinculado: Boolean
    get() = this.tag as? Boolean ?: false
    set(value) {
        this.tag = value
    }

/** Desenvuelve ContextWrapper hasta Activity; LocalContext no es Activity directa. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
