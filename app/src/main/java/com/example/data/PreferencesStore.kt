package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.followPerkPrefs: DataStore<Preferences> by preferencesDataStore(name = "followperk_prefs")

data class ScannerPreferences(
    val scanIntervalMs: Long = 2500L,
    val autoScanEnabled: Boolean = true,
    val activeMissionId: Long = -1L,
    val hapticsEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val SCAN_INTERVAL_MS = longPreferencesKey("scan_interval_ms")
        val AUTO_SCAN_ENABLED = booleanPreferencesKey("auto_scan_enabled")
        val ACTIVE_MISSION_ID = longPreferencesKey("active_mission_id")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    }

    val preferences: Flow<ScannerPreferences> = context.followPerkPrefs.data.map { prefs ->
        ScannerPreferences(
            scanIntervalMs = prefs[Keys.SCAN_INTERVAL_MS] ?: 2500L,
            autoScanEnabled = prefs[Keys.AUTO_SCAN_ENABLED] ?: true,
            activeMissionId = prefs[Keys.ACTIVE_MISSION_ID] ?: -1L,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
        )
    }

    suspend fun setScanIntervalMs(intervalMs: Long) {
        context.followPerkPrefs.edit { it[Keys.SCAN_INTERVAL_MS] = intervalMs.coerceIn(1200L, 6000L) }
    }

    suspend fun setAutoScanEnabled(enabled: Boolean) {
        context.followPerkPrefs.edit { it[Keys.AUTO_SCAN_ENABLED] = enabled }
    }

    suspend fun setActiveMissionId(missionId: Long) {
        context.followPerkPrefs.edit { it[Keys.ACTIVE_MISSION_ID] = missionId }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.followPerkPrefs.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }
}
