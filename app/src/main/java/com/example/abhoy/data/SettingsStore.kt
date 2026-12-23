package com.example.abhoy.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.IOException

private val Context.settings by preferencesDataStore("settings")
private val darkModeKey = booleanPreferencesKey("dark_mode")

/** The app language is not here: AppCompat stores it. */
class SettingsStore(private val context: Context) {

    suspend fun setDarkMode(on: Boolean) {
        context.settings.edit { it[darkModeKey] = on }
    }

    /** Blocks briefly at startup, so the first screen never flashes in the wrong theme. */
    fun applyDarkMode() {
        val dark = try {
            runBlocking { context.settings.data.first()[darkModeKey] }
        } catch (_: IOException) {
            null
        }
        AppCompatDelegate.setDefaultNightMode(
            when (dark) {
                true -> AppCompatDelegate.MODE_NIGHT_YES
                false -> AppCompatDelegate.MODE_NIGHT_NO
                null -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}
