package com.dusk0382.cecosesolaprecios.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dusk0382.cecosesolaprecios.R
import com.dusk0382.cecosesolaprecios.ui.MainViewModel
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onApariencia: () -> Unit,
    onPrecios: () -> Unit,
    onDatos: () -> Unit,
    mainVm: MainViewModel = hiltViewModel(),
) {
    val themeMode by mainVm.themeMode.collectAsStateWithLifecycle()
    val textSizeMode by mainVm.textSizeMode.collectAsStateWithLifecycle()
    val currencyMode by mainVm.currencyMode.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        "Ajustes",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                navigationIcon = {
                    IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás") }
                },
            )
        },
    ) { insets ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Espacio.l),
        ) {
            Spacer(Modifier.height(Espacio.s))

            FilaAjuste(
                titulo = "Apariencia",
                subtitulo = "${themeMode.etiqueta()}, texto ${textSizeMode.etiqueta().lowercase()}",
                icono = R.drawable.ic_palette,
                onClick = onApariencia,
            )
            FilaAjuste(
                titulo = "Precios",
                subtitulo = "Moneda: ${currencyMode.resumen()}",
                icono = R.drawable.ic_payments,
                onClick = onPrecios,
            )
            FilaAjuste(
                titulo = "Datos",
                subtitulo = "Sincronización y fuente",
                icono = R.drawable.ic_sync,
                onClick = onDatos,
            )

            Spacer(Modifier.height(Espacio.xxl))
        }
    }
}
