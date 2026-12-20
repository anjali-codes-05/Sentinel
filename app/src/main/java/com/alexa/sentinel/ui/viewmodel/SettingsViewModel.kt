package com.alexa.sentinel.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.alexa.sentinel.AppContainer
import com.alexa.sentinel.data.local.PreferencesRepository
import com.alexa.sentinel.data.repository.ScanHistoryRepository
import com.alexa.sentinel.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val historyRepository: ScanHistoryRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    val saveHistoryEnabled: StateFlow<Boolean> = preferencesRepository.saveHistoryEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSaveHistoryEnabled(enabled)
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                historyRepository.clearAll()
            }
            _statusMessage.value = "All local scan history has been cleared."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                historyRepository = container.scanHistoryRepository
            ) as T
        }
    }
}
