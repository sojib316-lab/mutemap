package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.GeofenceSessionState
import com.example.model.SavedLocation
import com.example.model.SoundMode
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.muteMapDataStore: DataStore<Preferences> by preferencesDataStore(name = "mutemap_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val AUTO_CONTROL_ENABLED = booleanPreferencesKey("auto_control_enabled")
        val DEFAULT_SOUND_MODE = stringPreferencesKey("default_sound_mode")
        val DEFAULT_RADIUS_METERS = intPreferencesKey("default_radius_meters")
        val ENTRY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("entry_notifications_enabled")
        val EXIT_NOTIFICATIONS_ENABLED = booleanPreferencesKey("exit_notifications_enabled")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")

        val SESSION_ACTIVE = booleanPreferencesKey("session_active")
        val ORIGINAL_SOUND_MODE = stringPreferencesKey("original_sound_mode")
        val LAST_APPLIED_SOUND_MODE = stringPreferencesKey("last_applied_sound_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.muteMapDataStore.data.map { prefs ->
        AppSettings(
            autoControlEnabled = prefs[Keys.AUTO_CONTROL_ENABLED] ?: true,
            defaultSoundMode = SoundMode.fromNameOrDefault(prefs[Keys.DEFAULT_SOUND_MODE], SoundMode.SILENT),
            defaultRadiusMeters = (prefs[Keys.DEFAULT_RADIUS_METERS] ?: SavedLocation.DEFAULT_RADIUS_METERS)
                .coerceIn(SavedLocation.MIN_RADIUS_METERS, SavedLocation.MAX_RADIUS_METERS),
            entryNotificationsEnabled = prefs[Keys.ENTRY_NOTIFICATIONS_ENABLED] ?: true,
            exitNotificationsEnabled = prefs[Keys.EXIT_NOTIFICATIONS_ENABLED] ?: true,
            themePreference = ThemePreference.fromNameOrDefault(prefs[Keys.THEME_PREFERENCE])
        )
    }

    val sessionStateFlow: Flow<GeofenceSessionState> = context.muteMapDataStore.data.map { prefs ->
        GeofenceSessionState(
            isSessionActive = prefs[Keys.SESSION_ACTIVE] ?: false,
            originalSoundMode = prefs[Keys.ORIGINAL_SOUND_MODE]?.let { SoundMode.fromNameOrDefault(it) },
            lastAppliedSoundMode = prefs[Keys.LAST_APPLIED_SOUND_MODE]?.let { SoundMode.fromNameOrDefault(it) }
        )
    }

    suspend fun getSettingsSync(): AppSettings = settingsFlow.first()

    suspend fun getSessionStateSync(): GeofenceSessionState = sessionStateFlow.first()

    suspend fun setAutoControlEnabled(enabled: Boolean) {
        context.muteMapDataStore.edit { it[Keys.AUTO_CONTROL_ENABLED] = enabled }
    }

    suspend fun setDefaultSoundMode(mode: SoundMode) {
        context.muteMapDataStore.edit { it[Keys.DEFAULT_SOUND_MODE] = mode.name }
    }

    suspend fun setDefaultRadiusMeters(radius: Int) {
        val clamped = radius.coerceIn(SavedLocation.MIN_RADIUS_METERS, SavedLocation.MAX_RADIUS_METERS)
        context.muteMapDataStore.edit { it[Keys.DEFAULT_RADIUS_METERS] = clamped }
    }

    suspend fun setEntryNotificationsEnabled(enabled: Boolean) {
        context.muteMapDataStore.edit { it[Keys.ENTRY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setExitNotificationsEnabled(enabled: Boolean) {
        context.muteMapDataStore.edit { it[Keys.EXIT_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.muteMapDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun saveSessionState(originalMode: SoundMode, appliedMode: SoundMode) {
        context.muteMapDataStore.edit {
            it[Keys.SESSION_ACTIVE] = true
            it[Keys.ORIGINAL_SOUND_MODE] = originalMode.name
            it[Keys.LAST_APPLIED_SOUND_MODE] = appliedMode.name
        }
    }

    suspend fun updateLastAppliedMode(appliedMode: SoundMode) {
        context.muteMapDataStore.edit {
            it[Keys.LAST_APPLIED_SOUND_MODE] = appliedMode.name
        }
    }

    suspend fun clearSessionState() {
        context.muteMapDataStore.edit {
            it[Keys.SESSION_ACTIVE] = false
            it.remove(Keys.ORIGINAL_SOUND_MODE)
            it.remove(Keys.LAST_APPLIED_SOUND_MODE)
        }
    }
}
