package com.amusic.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amusic.core.common.AccentColor
import com.amusic.core.common.OrientationMode
import com.amusic.core.common.ThemeId
import com.amusic.core.common.ThemeMode
import com.amusic.core.storage.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ThemesViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    val selected = settings.themeId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val orientation = settings.orientationMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrientationMode.AUTO)

    val accents = combine(ThemeId.entries.map { id -> settings.accent(id).map { id to it } }) { it.toMap() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val themeMode = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    fun setAccent(id: ThemeId, accent: AccentColor) {
        viewModelScope.launch { settings.setAccent(id, accent) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun select(id: ThemeId) {
        viewModelScope.launch { settings.setThemeId(id) }
    }

    fun setOrientation(mode: OrientationMode) {
        viewModelScope.launch { settings.setOrientationMode(mode) }
    }

    fun reset() {
        viewModelScope.launch { settings.resetThemeSettings() }
    }
}
