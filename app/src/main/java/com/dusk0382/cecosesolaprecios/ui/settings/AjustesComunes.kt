package com.dusk0382.cecosesolaprecios.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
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

/**
 * Fila de ajustes plana, como la lista de la referencia: badge tonal con icono,
 * título y resumen en dos líneas, sin tarjeta ni chevron. Toda la fila es el botón.
 */
@Composable
internal fun FilaAjuste(
    titulo: String,
    subtitulo: String,
    @androidx.annotation.DrawableRes icono: Int,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Espacio.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(icono),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.width(Espacio.l))
        Column(Modifier.weight(1f)) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Espacio.minimo))
            Text(
                subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
