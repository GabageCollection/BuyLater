package com.buylater.ui.settings

import com.buylater.data.local.SettingsPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/**
 * 设置页 UI 状态
 */
data class SettingsUiState(
    val themeMode: SettingsPreferences.ThemeMode = SettingsPreferences.ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val versionName: String = "1.0.0",
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsPreferences: SettingsPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        _uiState.update {
            it.copy(
                themeMode = SettingsPreferences.ThemeMode.valueOf(settingsPreferences.getTheme()),
                notificationsEnabled = settingsPreferences.getNotificationsEnabled(),
            )
        }
    }

    fun setThemeMode(mode: SettingsPreferences.ThemeMode) {
        viewModelScope.launch {
            settingsPreferences.saveTheme(mode.name)
            _uiState.update { it.copy(themeMode = mode) }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsPreferences.saveNotificationsEnabled(enabled)
            _uiState.update { it.copy(notificationsEnabled = enabled) }
        }
    }

    fun clearPreferences() {
        viewModelScope.launch {
            settingsPreferences.clearPreferences()
            _uiState.update {
                it.copy(
                    themeMode = SettingsPreferences.ThemeMode.SYSTEM,
                    notificationsEnabled = true,
                )
            }
        }
    }
}
