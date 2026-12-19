package com.example.pokervision.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** Выбор темы приложения: системная (по умолчанию) или принудительно светлая/тёмная. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "poker_settings")

/** Хранит выбранную тему в отдельном DataStore-файле `poker_settings`. */
class ThemeRepository(context: Context) {
    private val dataStore = context.applicationContext.themeDataStore

    val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            when (prefs[KEY_THEME_MODE]) {
                MODE_LIGHT -> ThemeMode.LIGHT
                MODE_DARK -> ThemeMode.DARK
                else -> ThemeMode.SYSTEM
            }
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = when (mode) {
                ThemeMode.SYSTEM -> MODE_SYSTEM
                ThemeMode.LIGHT -> MODE_LIGHT
                ThemeMode.DARK -> MODE_DARK
            }
        }
    }

    private companion object {
        val KEY_THEME_MODE = intPreferencesKey("theme_mode")
        const val MODE_SYSTEM = 0
        const val MODE_LIGHT = 1
        const val MODE_DARK = 2
    }
}
