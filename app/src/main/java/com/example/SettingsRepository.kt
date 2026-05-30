package com.example

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    companion object {
        val APP_THEME = stringPreferencesKey("app_theme")
        val EXTRA_DIM_ENABLED = booleanPreferencesKey("extra_dim_enabled")
        val EXTRA_DIM_INTENSITY = floatPreferencesKey("extra_dim_intensity")
        val READING_MODE_ENABLED = booleanPreferencesKey("reading_mode_enabled")
        val READING_MODE_INTENSITY = floatPreferencesKey("reading_mode_intensity")
        val BATTERY_SAVER_ENABLED = booleanPreferencesKey("battery_saver_enabled")
        val BATTERY_SAVER_INTENSITY = floatPreferencesKey("battery_saver_intensity")
        val GLOBAL_FORCE_DARK = booleanPreferencesKey("global_force_dark")
        val AUTO_SCHEDULE = booleanPreferencesKey("auto_schedule")
    }

    val appTheme: Flow<String> = context.dataStore.data.map { it[APP_THEME] ?: "dark" }
    val extraDimEnabled: Flow<Boolean> = context.dataStore.data.map { it[EXTRA_DIM_ENABLED] ?: false }
    val extraDimIntensity: Flow<Float> = context.dataStore.data.map { it[EXTRA_DIM_INTENSITY] ?: 0.5f }
    val readingModeEnabled: Flow<Boolean> = context.dataStore.data.map { it[READING_MODE_ENABLED] ?: false }
    val readingModeIntensity: Flow<Float> = context.dataStore.data.map { it[READING_MODE_INTENSITY] ?: 0.5f }
    
    val batterySaverEnabled: Flow<Boolean> = context.dataStore.data.map { it[BATTERY_SAVER_ENABLED] ?: false }
    val batterySaverIntensity: Flow<Float> = context.dataStore.data.map { it[BATTERY_SAVER_INTENSITY] ?: 0.8f }
    
    val globalForceDark: Flow<Boolean> = context.dataStore.data.map { it[GLOBAL_FORCE_DARK] ?: false }
    val autoSchedule: Flow<Boolean> = context.dataStore.data.map { it[AUTO_SCHEDULE] ?: false }
    val allPreferences: Flow<Preferences> = context.dataStore.data

    suspend fun setAppTheme(theme: String) {
        context.dataStore.edit { it[APP_THEME] = theme }
    }

    suspend fun setExtraDimEnabled(enabled: Boolean) {
        context.dataStore.edit { it[EXTRA_DIM_ENABLED] = enabled }
    }

    suspend fun setExtraDimIntensity(intensity: Float) {
        context.dataStore.edit { it[EXTRA_DIM_INTENSITY] = intensity }
    }

    suspend fun setReadingModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[READING_MODE_ENABLED] = enabled }
    }

    suspend fun setReadingModeIntensity(intensity: Float) {
        context.dataStore.edit { it[READING_MODE_INTENSITY] = intensity }
    }

    suspend fun setBatterySaverEnabled(enabled: Boolean) {
        context.dataStore.edit { it[BATTERY_SAVER_ENABLED] = enabled }
    }

    suspend fun setBatterySaverIntensity(intensity: Float) {
        context.dataStore.edit { it[BATTERY_SAVER_INTENSITY] = intensity }
    }
    
    suspend fun setGlobalForceDark(enabled: Boolean) {
        context.dataStore.edit { it[GLOBAL_FORCE_DARK] = enabled }
    }

    suspend fun setAutoSchedule(enabled: Boolean) {
        context.dataStore.edit { it[AUTO_SCHEDULE] = enabled }
    }

    // Per app toggles
    fun appForceDarkEnabled(packageName: String): Flow<Boolean> {
        val key = booleanPreferencesKey("app_$packageName")
        return context.dataStore.data.map { it[key] ?: false }
    }

    suspend fun setAppForceDarkEnabled(packageName: String, enabled: Boolean) {
        val key = booleanPreferencesKey("app_$packageName")
        context.dataStore.edit { it[key] = enabled }
    }
}
