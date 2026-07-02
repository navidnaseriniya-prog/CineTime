package com.yourbrand.cinetime.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cinetime_settings")

class PreferencesManager(private val context: Context) {
    companion object {
        val DARK_MODE_KEY = stringPreferencesKey("dark_mode") // "dark", "light", "system"
        val DYNAMIC_COLORS_KEY = booleanPreferencesKey("dynamic_colors")
        val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
        val TMDB_API_KEY = stringPreferencesKey("tmdb_api_key")
    }

    val darkModeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[DARK_MODE_KEY] ?: "dark" // Dark Mode default as requested
    }

    val dynamicColorsFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[DYNAMIC_COLORS_KEY] ?: true
    }

    val notificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[NOTIFICATIONS_ENABLED_KEY] ?: true
    }

    val tmdbApiKeyFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[TMDB_API_KEY] ?: ""
    }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE_KEY] = mode
        }
    }

    suspend fun setDynamicColors(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[DYNAMIC_COLORS_KEY] = enabled
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED_KEY] = enabled
        }
    }

    suspend fun setTmdbApiKey(key: String) {
        context.dataStore.edit { preferences ->
            preferences[TMDB_API_KEY] = key
        }
    }
}
