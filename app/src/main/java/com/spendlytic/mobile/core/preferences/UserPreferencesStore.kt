package com.spendlytic.mobile.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "spendlytic_preferences"
)

data class UserPreferences(
    val isDarkTheme: Boolean = false,
    val locale: String = "id"
)

class UserPreferencesStore(private val context: Context) {
    private val keyDarkTheme = booleanPreferencesKey("is_dark_theme")
    private val keyLocale = stringPreferencesKey("app_locale")

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            isDarkTheme = prefs[keyDarkTheme] ?: false,
            locale = prefs[keyLocale] ?: "id"
        )
    }

    suspend fun toggleTheme(currentDark: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[keyDarkTheme] = !currentDark
        }
    }

    suspend fun toggleLocale(currentLocale: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[keyLocale] = if (currentLocale == "id") "en" else "id"
        }
    }
}
