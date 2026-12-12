package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geofence.GeofenceEngine
import com.example.geofence.GeofenceRegistrar
import com.example.geofence.GeofenceRegistrationResult
import com.example.model.AppSettings
import com.example.model.PermissionStatus
import com.example.model.SoundMode
import com.example.model.ThemePreference
import com.example.permissions.PermissionStateChecker
import com.example.repository.SettingsRepository
import com.example.service.SoundProfileManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val feedbackMessage: String? = null
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val permissionStateChecker: PermissionStateChecker,
    private val geofenceEngine: GeofenceEngine,
    private val geofenceRegistrar: GeofenceRegistrar
) : ViewModel() {

    private val permissionStatus = MutableStateFlow(permissionStateChecker.checkStatus())
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        permissionStatus,
        feedbackMessage
    ) { settings, perms, feedback ->
        SettingsUiState(
            settings = settings,
            permissionStatus = perms,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(permissionStatus = permissionStateChecker.checkStatus())
    )

    fun refreshStatus() {
        permissionStatus.value = permissionStateChecker.checkStatus()
    }

    fun setAutoControlEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoControlEnabled(enabled)
            if (!enabled) {
                geofenceEngine.onAutoControlDisabled()
                geofenceRegistrar.removeAllGeofences()
                feedbackMessage.value = "Automatic sound control turned off."
            } else {
                val reg = geofenceRegistrar.syncGeofences(notifyOnActivation = true)
                feedbackMessage.value = when (reg) {
                    is GeofenceRegistrationResult.Registered -> "Monitoring ${reg.count} zones."
                    is GeofenceRegistrationResult.PermissionMissing -> reg.message
                    is GeofenceRegistrationResult.LocationDisabled -> reg.message
                    is GeofenceRegistrationResult.Failure -> reg.message
                    else -> "Automatic sound control enabled."
                }
            }
        }
    }

    fun setDefaultSoundMode(mode: SoundMode) {
        viewModelScope.launch {
            settingsRepository.setDefaultSoundMode(mode)
        }
    }

    fun setDefaultRadiusMeters(radius: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultRadiusMeters(radius)
        }
    }

    fun setEntryNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEntryNotificationsEnabled(enabled)
        }
    }

    fun setExitNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setExitNotificationsEnabled(enabled)
        }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            settingsRepository.setThemePreference(theme)
        }
    }

    fun openBatteryOptimizationSettings() {
        permissionStateChecker.openBatteryOptimizationSettings()
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }
}

class PermissionsViewModel(
    private val permissionStateChecker: PermissionStateChecker,
    private val soundProfileManager: SoundProfileManager,
    private val geofenceRegistrar: GeofenceRegistrar
) : ViewModel() {

    private val _status = MutableStateFlow(permissionStateChecker.checkStatus())
    val status: StateFlow<PermissionStatus> = _status

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage

    fun refresh() {
        _status.value = permissionStateChecker.checkStatus()
        viewModelScope.launch {
            when (val res = geofenceRegistrar.syncGeofences(notifyOnActivation = false)) {
                is GeofenceRegistrationResult.Registered ->
                    _syncMessage.update { "${res.count} geofence(s) active and synced." }
                is GeofenceRegistrationResult.PermissionMissing ->
                    _syncMessage.update { res.message }
                is GeofenceRegistrationResult.LocationDisabled ->
                    _syncMessage.update { res.message }
                else -> _syncMessage.update { null }
            }
        }
    }

    fun openDndAccessSettings() {
        soundProfileManager.openDndAccessSettings()
    }

    fun openLocationSettings() {
        permissionStateChecker.openLocationSettings()
    }

    fun openAppSettings() {
        permissionStateChecker.openAppSettings()
    }

    fun openBatterySettings() {
        permissionStateChecker.openBatteryOptimizationSettings()
    }
}
