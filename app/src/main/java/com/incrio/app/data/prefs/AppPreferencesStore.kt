package com.incrio.app.data.prefs

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.incrio.app.poc.DoubleTapDetector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "incrio_app_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStored(raw: String?): ThemePreference {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

enum class ContrastPreference {
    SYSTEM,
    STANDARD,
    INCREASED;

    companion object {
        fun fromStored(raw: String?): ContrastPreference {
            return entries.firstOrNull { it.name == raw } ?: SYSTEM
        }
    }
}

data class AppPreferences(
    val doubleTapWindowMs: Long = DoubleTapDetector.DEFAULT_WINDOW_MS,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val contrastPreference: ContrastPreference = ContrastPreference.SYSTEM
)

/**
 * Lightweight DataStore reserved strictly for application-level preferences.
 * Tracker data, activity history, and widget bindings live exclusively in Room.
 */
class AppPreferencesStore internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    private constructor(context: Context) : this(context.appPreferencesDataStore)

    val preferences: Flow<AppPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                Log.e(TAG, "Failed reading app preferences", error)
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val window = (prefs[KEY_DOUBLE_TAP_WINDOW_MS] ?: DoubleTapDetector.DEFAULT_WINDOW_MS)
                .coerceIn(MIN_WINDOW_MS, MAX_WINDOW_MS)
            val theme = ThemePreference.fromStored(prefs[KEY_THEME_PREFERENCE])
            val contrast = ContrastPreference.fromStored(prefs[KEY_CONTRAST_PREFERENCE])
            AppPreferences(
                doubleTapWindowMs = window,
                themePreference = theme,
                contrastPreference = contrast
            )
        }

    suspend fun currentPreferences(): AppPreferences {
        return preferences.first()
    }

    suspend fun currentDoubleTapWindowMs(): Long {
        return currentPreferences().doubleTapWindowMs
    }

    suspend fun setDoubleTapWindowMs(windowMs: Long) {
        val clamped = windowMs.coerceIn(MIN_WINDOW_MS, MAX_WINDOW_MS)
        try {
            dataStore.edit { prefs ->
                prefs[KEY_DOUBLE_TAP_WINDOW_MS] = clamped
            }
        } catch (error: IOException) {
            Log.e(TAG, "Failed saving app preferences", error)
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        try {
            dataStore.edit { prefs ->
                prefs[KEY_THEME_PREFERENCE] = preference.name
            }
        } catch (error: IOException) {
            Log.e(TAG, "Failed saving theme preference", error)
        }
    }

    suspend fun setContrastPreference(preference: ContrastPreference) {
        try {
            dataStore.edit { prefs ->
                prefs[KEY_CONTRAST_PREFERENCE] = preference.name
            }
        } catch (error: IOException) {
            Log.e(TAG, "Failed saving contrast preference", error)
        }
    }

    companion object {
        private const val TAG = "IncrioPrefs"
        private const val MIN_WINDOW_MS = 250L
        private const val MAX_WINDOW_MS = 800L
        private val KEY_DOUBLE_TAP_WINDOW_MS = longPreferencesKey("double_tap_window_ms")
        private val KEY_THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        private val KEY_CONTRAST_PREFERENCE = stringPreferencesKey("contrast_preference")

        @Volatile
        private var instance: AppPreferencesStore? = null

        fun getInstance(context: Context): AppPreferencesStore {
            return instance ?: synchronized(this) {
                instance ?: AppPreferencesStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
