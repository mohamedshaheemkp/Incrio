package com.incrio.app.data.prefs

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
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

data class AppPreferences(
    val doubleTapWindowMs: Long = DoubleTapDetector.DEFAULT_WINDOW_MS
)

/**
 * Lightweight DataStore reserved strictly for application-level preferences.
 * Tracker data, activity history, and widget bindings live exclusively in Room.
 */
class AppPreferencesStore private constructor(
    private val context: Context
) {
    val preferences: Flow<AppPreferences> = context.appPreferencesDataStore.data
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
            AppPreferences(doubleTapWindowMs = window)
        }

    suspend fun currentDoubleTapWindowMs(): Long {
        return preferences.first().doubleTapWindowMs
    }

    suspend fun setDoubleTapWindowMs(windowMs: Long) {
        val clamped = windowMs.coerceIn(MIN_WINDOW_MS, MAX_WINDOW_MS)
        try {
            context.appPreferencesDataStore.edit { prefs ->
                prefs[KEY_DOUBLE_TAP_WINDOW_MS] = clamped
            }
        } catch (error: IOException) {
            Log.e(TAG, "Failed saving app preferences", error)
        }
    }

    companion object {
        private const val TAG = "IncrioPrefs"
        private const val MIN_WINDOW_MS = 250L
        private const val MAX_WINDOW_MS = 800L
        private val KEY_DOUBLE_TAP_WINDOW_MS = longPreferencesKey("double_tap_window_ms")

        @Volatile
        private var instance: AppPreferencesStore? = null

        fun getInstance(context: Context): AppPreferencesStore {
            return instance ?: synchronized(this) {
                instance ?: AppPreferencesStore(context.applicationContext).also { instance = it }
            }
        }
    }
}
