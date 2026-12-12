package com.example.repository

import com.example.data.SettingsDataStore
import com.example.model.AppSettings
import com.example.model.GeofenceSessionState
import com.example.model.SoundMode
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dataStore: SettingsDataStore) {
    val settingsFlow: Flow<AppSettings> = dataStore.settingsFlow
    val sessionStateFlow: Flow<GeofenceSessionState> = dataStore.sessionStateFlow

    suspend fun getSettingsSync(): AppSettings = dataStore.getSettingsSync()
    suspend fun getSessionStateSync(): GeofenceSessionState = dataStore.getSessionStateSync()

    suspend fun setAutoControlEnabled(enabled: Boolean) = dataStore.setAutoControlEnabled(enabled)
    suspend fun setDefaultSoundMode(mode: SoundMode) = dataStore.setDefaultSoundMode(mode)
    suspend fun setDefaultRadiusMeters(radius: Int) = dataStore.setDefaultRadiusMeters(radius)
    suspend fun setEntryNotificationsEnabled(enabled: Boolean) = dataStore.setEntryNotificationsEnabled(enabled)
    suspend fun setExitNotificationsEnabled(enabled: Boolean) = dataStore.setExitNotificationsEnabled(enabled)
    suspend fun setThemePreference(theme: ThemePreference) = dataStore.setThemePreference(theme)

    suspend fun saveSessionState(originalMode: SoundMode, appliedMode: SoundMode) =
        dataStore.saveSessionState(originalMode, appliedMode)

    suspend fun updateLastAppliedMode(appliedMode: SoundMode) =
        dataStore.updateLastAppliedMode(appliedMode)

    suspend fun clearSessionState() = dataStore.clearSessionState()
}
