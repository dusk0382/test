package com.dusk0382.cecosesolaprecios.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode
import com.dusk0382.cecosesolaprecios.ui.MainViewModel
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreciosSettingsScreen(
    onBack: () -> Unit,
    mainVm: MainViewModel,
) {
    val currencyMode by mainVm.currencyMode.collectAsStateWithLifecycle()
    val showDelta by mainVm.showDelta.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Precios") },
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
            SeccionAjustes("Moneda")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                CurrencyMode.entries.forEachIndexed { indice, modo ->
                    SegmentedButton(
                        selected = currencyMode == modo,
                        onClick = { mainVm.setCurrency(modo) },
                        shape = SegmentedButtonDefaults.itemShape(indice, CurrencyMode.entries.size),
                    ) {
                        Text(modo.etiqueta())
                    }
                }
            }

            Spacer(Modifier.height(Espacio.xl))
            SeccionAjustes("Detalle")
            Row(
                Modifier.fillMaxWidth().height(Espacio.toqueMinimo),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Mostrar variación de precio",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = showDelta,
                    onCheckedChange = { mainVm.setShowDelta(it) },
                )
            }
            Spacer(Modifier.height(Espacio.xxl))
        }
    }
}
