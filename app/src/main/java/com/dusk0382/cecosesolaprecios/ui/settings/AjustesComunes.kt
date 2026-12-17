package com.dusk0382.cecosesolaprecios.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode
import com.dusk0382.cecosesolaprecios.data.prefs.TextSizeMode
import com.dusk0382.cecosesolaprecios.data.prefs.ThemeMode
import com.dusk0382.cecosesolaprecios.ui.theme.Espacio

@Composable
internal fun SeccionAjustes(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Espacio.xl, bottom = Espacio.s),
    )
}

@Composable
internal fun FilaNavegacion(
    titulo: String,
    resumen: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Espacio.toqueMinimo),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Espacio.l, vertical = Espacio.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                resumen,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(Espacio.xs))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun ThemeMode.etiqueta(): String = when (this) {
    ThemeMode.SYSTEM -> "Sistema"
    ThemeMode.LIGHT -> "Claro"
    ThemeMode.DARK -> "Oscuro"
}

internal fun TextSizeMode.etiqueta(): String = when (this) {
    TextSizeMode.NORMAL -> "Normal"
    TextSizeMode.LARGE -> "Grande"
}

internal fun CurrencyMode.etiqueta(): String = when (this) {
    CurrencyMode.BOTH -> "Ambas"
    CurrencyMode.USD -> "USD"
    CurrencyMode.BS -> "Bs"
}

internal fun CurrencyMode.resumen(): String = when (this) {
    CurrencyMode.BOTH -> "USD y Bs"
    CurrencyMode.USD -> "USD"
    CurrencyMode.BS -> "Bs"
}
