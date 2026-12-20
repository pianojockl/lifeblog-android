package org.pianojockl.lifeblog.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import org.pianojockl.lifeblog.data.AppThemeMode
import org.pianojockl.lifeblog.data.Settings

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val serverUrl: StateFlow<String> = container.settings.serverUrl.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Settings.DEFAULT_SERVER_URL,
    )
    val token: StateFlow<String> = container.settings.token.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = "",
    )
    val themeMode: StateFlow<AppThemeMode> = container.settings.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppThemeMode.SYSTEM,
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _testing = MutableStateFlow(false)
    val testing: StateFlow<Boolean> = _testing.asStateFlow()

    fun save(url: String, token: String) {
        viewModelScope.launch {
            container.settings.setServerUrl(url)
            container.settings.setToken(token)
            _message.value = "Gespeichert"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { container.settings.setThemeMode(mode) }
    }

    fun testConnection(url: String, token: String) {
        viewModelScope.launch {
            _testing.value = true
            _message.value = null
            try {
                val stats = withContext(Dispatchers.IO) {
                    container.api(Settings(serverUrl = url, token = token)).testConnection()
                }
                _message.value = "Verbunden · ${stats.entriesTotal} Einträge, ${stats.contactsTotal} Kontakte"
            } catch (e: Exception) {
                _message.value = "Fehler: ${e.message ?: "Verbindung fehlgeschlagen"}"
            } finally {
                _testing.value = false
            }
        }
    }

    fun clearMessage() { _message.value = null }
}
