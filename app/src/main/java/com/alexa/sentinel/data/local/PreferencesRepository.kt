package com.alexa.sentinel.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.alexa.sentinel.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sentinelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sentinel_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SAVE_HISTORY = booleanPreferencesKey("save_history_enabled")
    }

    val themeMode: Flow<ThemeMode> = context.sentinelDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        runCatching { ThemeMode.valueOf(raw ?: ThemeMode.DARK.name) }
            .getOrDefault(ThemeMode.DARK)
    }

    val saveHistoryEnabled: Flow<Boolean> = context.sentinelDataStore.data.map { prefs ->
        prefs[Keys.SAVE_HISTORY] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sentinelDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setSaveHistoryEnabled(enabled: Boolean) {
        context.sentinelDataStore.edit { prefs ->
            prefs[Keys.SAVE_HISTORY] = enabled
        }
    }
}
