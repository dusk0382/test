package com.dusk0382.cecosesolaprecios.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dusk0382.cecosesolaprecios.data.prefs.AppPrefs
import com.dusk0382.cecosesolaprecios.data.prefs.CurrencyMode
import com.dusk0382.cecosesolaprecios.data.prefs.TextSizeMode
import com.dusk0382.cecosesolaprecios.data.prefs.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefs: AppPrefs,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = prefs.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val textSizeMode: StateFlow<TextSizeMode> = prefs.textSizeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, TextSizeMode.NORMAL)

    val currencyMode: StateFlow<CurrencyMode> = prefs.currencyMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, CurrencyMode.BOTH)

    val showDelta: StateFlow<Boolean> = prefs.showDelta
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { prefs.setTheme(mode) }

    fun setTextSize(mode: TextSizeMode) = viewModelScope.launch { prefs.setTextSize(mode) }

    fun setCurrency(mode: CurrencyMode) = viewModelScope.launch { prefs.setCurrency(mode) }

    fun setShowDelta(show: Boolean) = viewModelScope.launch { prefs.setShowDelta(show) }
}
