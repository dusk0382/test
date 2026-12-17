package com.dusk0382.cecosesolaprecios.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dusk0382.cecosesolaprecios.data.prefs.TextSizeMode
import com.dusk0382.cecosesolaprecios.data.prefs.ThemeMode
import com.dusk0382.cecosesolaprecios.ui.MainViewModel
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AparienciaScreen(
    onBack: () -> Unit,
    mainVm: MainViewModel,
) {
    val themeMode by mainVm.themeMode.collectAsStateWithLifecycle()
    val textSizeMode by mainVm.textSizeMode.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Apariencia") },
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
            SeccionAjustes("Tema")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { indice, modo ->
                    SegmentedButton(
                        selected = themeMode == modo,
                        onClick = { mainVm.setTheme(modo) },
                        shape = SegmentedButtonDefaults.itemShape(indice, ThemeMode.entries.size),
                    ) {
                        Text(modo.etiqueta())
                    }
                }
            }

            Spacer(Modifier.height(Espacio.xl))
            SeccionAjustes("Texto")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TextSizeMode.entries.forEachIndexed { indice, modo ->
                    SegmentedButton(
                        selected = textSizeMode == modo,
                        onClick = { mainVm.setTextSize(modo) },
                        shape = SegmentedButtonDefaults.itemShape(indice, TextSizeMode.entries.size),
                    ) {
                        Text(modo.etiqueta())
                    }
                }
            }
            Spacer(Modifier.height(Espacio.xxl))
        }
    }
}
