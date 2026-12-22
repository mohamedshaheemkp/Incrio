package com.incrio.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AppPreferencesStoreTest {

    private lateinit var tempRoot: File
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var store: AppPreferencesStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        tempRoot = File(context.cacheDir, "prefs_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempRoot, "incrio_app_prefs.preferences_pb") }
        )
        store = AppPreferencesStore(dataStore)
    }

    @After
    fun tearDown() {
        runBlocking {
            scope.coroutineContext[Job]?.cancelAndJoin()
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun defaultsToSystemThemeAndSystemContrast() {
        runBlocking {
            val initial = store.currentPreferences()

            assertEquals(ThemePreference.SYSTEM, initial.themePreference)
            assertEquals(ContrastPreference.SYSTEM, initial.contrastPreference)
        }
    }

    @Test
    fun persistsThemeAndContrastAcrossStoreInstances() {
        runBlocking {
            store.setThemePreference(ThemePreference.DARK)
            store.setContrastPreference(ContrastPreference.INCREASED)

            val current = store.currentPreferences()
            assertEquals(ThemePreference.DARK, current.themePreference)
            assertEquals(ContrastPreference.INCREASED, current.contrastPreference)

            // Recreate store backed by the same DataStore to verify flow emission order & persistence.
            val reloaded = AppPreferencesStore(dataStore).preferences.first()
            assertEquals(ThemePreference.DARK, reloaded.themePreference)
            assertEquals(ContrastPreference.INCREASED, reloaded.contrastPreference)

            store.setThemePreference(ThemePreference.LIGHT)
            store.setContrastPreference(ContrastPreference.STANDARD)
            val updated = store.currentPreferences()
            assertEquals(ThemePreference.LIGHT, updated.themePreference)
            assertEquals(ContrastPreference.STANDARD, updated.contrastPreference)
        }
    }

    @Test
    fun fallsBackToSystemWhenStoredValuesAreInvalid() {
        runBlocking {
            dataStore.edit { prefs ->
                prefs[stringPreferencesKey("theme_preference")] = "UNKNOWN_THEME"
                prefs[stringPreferencesKey("contrast_preference")] = "UNKNOWN_CONTRAST"
            }

            val current = store.currentPreferences()
            assertEquals(ThemePreference.SYSTEM, current.themePreference)
            assertEquals(ContrastPreference.SYSTEM, current.contrastPreference)
        }
    }
}
