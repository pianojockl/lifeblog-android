package org.pianojockl.lifeblog.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lifeblog_settings")

enum class AppThemeMode { SYSTEM, LATTE, MOCHA }

data class Settings(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val token: String = "",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
) {
    companion object {
        const val DEFAULT_SERVER_URL = "http://192.168.5.100:8765"
    }
}

class SettingsRepository(private val context: Context) {
    private val keyServerUrl = stringPreferencesKey("server_url")
    private val keyToken = stringPreferencesKey("token")
    private val keyTheme = stringPreferencesKey("theme_mode")

    val serverUrl: Flow<String> = context.dataStore.data.map {
        it[keyServerUrl]?.takeIf { v -> v.isNotBlank() } ?: Settings.DEFAULT_SERVER_URL
    }

    val token: Flow<String> = context.dataStore.data.map { it[keyToken] ?: "" }

    val themeMode: Flow<AppThemeMode> = context.dataStore.data.map {
        val raw = it[keyTheme] ?: AppThemeMode.SYSTEM.name
        runCatching { AppThemeMode.valueOf(raw) }.getOrDefault(AppThemeMode.SYSTEM)
    }

    // One-shot read (DataStore emits the current snapshot immediately).
    suspend fun current(): Settings {
        val prefs = context.dataStore.data.first()
        return Settings(
            serverUrl = prefs[keyServerUrl]?.takeIf { it.isNotBlank() } ?: Settings.DEFAULT_SERVER_URL,
            token = prefs[keyToken] ?: "",
            themeMode = runCatching {
                AppThemeMode.valueOf(prefs[keyTheme] ?: AppThemeMode.SYSTEM.name)
            }.getOrDefault(AppThemeMode.SYSTEM),
        )
    }

    suspend fun setServerUrl(value: String) {
        context.dataStore.edit { it[keyServerUrl] = value.trim() }
    }

    suspend fun setToken(value: String) {
        context.dataStore.edit { it[keyToken] = value.trim() }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[keyTheme] = mode.name }
    }
}
