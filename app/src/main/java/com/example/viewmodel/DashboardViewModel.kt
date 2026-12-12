package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geofence.GeofenceEngine
import com.example.geofence.GeofenceRegistrar
import com.example.geofence.GeofenceRegistrationResult
import com.example.model.AppSettings
import com.example.model.GeofenceSessionState
import com.example.model.PermissionStatus
import com.example.model.SavedLocation
import com.example.model.SoundEvent
import com.example.model.SoundEventType
import com.example.model.SoundMode
import com.example.permissions.PermissionStateChecker
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.service.SoundChangeResult
import com.example.service.SoundProfileManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val settings: AppSettings = AppSettings(),
    val sessionState: GeofenceSessionState = GeofenceSessionState(),
    val currentSoundMode: SoundMode = SoundMode.NORMAL,
    val savedLocationsCount: Int = 0,
    val activePlacesCount: Int = 0,
    val changesTodayCount: Int = 0,
    val activeLocations: List<SavedLocation> = emptyList(),
    val recentEvents: List<SoundEvent> = emptyList(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val statusFeedback: String? = null,
    val showDndExplanationDialog: Boolean = false
)

class DashboardViewModel(
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val soundProfileManager: SoundProfileManager,
    private val permissionStateChecker: PermissionStateChecker,
    private val geofenceEngine: GeofenceEngine,
    private val geofenceRegistrar: GeofenceRegistrar
) : ViewModel() {

    private data class DynamicSystemState(
        val currentSoundMode: SoundMode = SoundMode.NORMAL,
        val permissionStatus: PermissionStatus = PermissionStatus(),
        val statusFeedback: String? = null,
        val showDndExplanationDialog: Boolean = false
    )

    private val dynamicState = MutableStateFlow(
        DynamicSystemState(
            currentSoundMode = soundProfileManager.getCurrentSoundMode(),
            permissionStatus = permissionStateChecker.checkStatus()
        )
    )

    val uiState: StateFlow<DashboardUiState> = combine(
        settingsRepository.settingsFlow,
        settingsRepository.sessionStateFlow,
        locationRepository.observeAllLocations(),
        locationRepository.observeActiveZoneIds(),
        locationRepository.observeTodayAutoChangesCount(),
        locationRepository.observeRecentEvents(),
        dynamicState
    ) { flows ->
        val settings = flows[0] as AppSettings
        val session = flows[1] as GeofenceSessionState
        @Suppress("UNCHECKED_CAST")
        val allLocations = flows[2] as List<SavedLocation>
        @Suppress("UNCHECKED_CAST")
        val activeIds = flows[3] as Set<Long>
        val changesToday = flows[4] as Int
        @Suppress("UNCHECKED_CAST")
        val recentEvents = flows[5] as List<SoundEvent>
        val system = flows[6] as DynamicSystemState

        val activeZones = allLocations.filter { it.id in activeIds && it.isEnabled }
        DashboardUiState(
            settings = settings,
            sessionState = session,
            currentSoundMode = system.currentSoundMode,
            savedLocationsCount = allLocations.size,
            activePlacesCount = allLocations.count { it.isEnabled },
            changesTodayCount = changesToday,
            activeLocations = activeZones,
            recentEvents = recentEvents,
            permissionStatus = system.permissionStatus,
            statusFeedback = system.statusFeedback,
            showDndExplanationDialog = system.showDndExplanationDialog
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(
            currentSoundMode = soundProfileManager.getCurrentSoundMode(),
            permissionStatus = permissionStateChecker.checkStatus()
        )
    )

    fun refreshSystemState() {
        dynamicState.update {
            it.copy(
                currentSoundMode = soundProfileManager.getCurrentSoundMode(),
                permissionStatus = permissionStateChecker.checkStatus()
            )
        }
    }

    fun setQuickSoundMode(mode: SoundMode) {
        viewModelScope.launch {
            when (val result = soundProfileManager.applySoundMode(mode)) {
                is SoundChangeResult.Success -> {
                    locationRepository.logSoundEvent(
                        locationId = null,
                        locationName = "Quick Control",
                        appliedMode = mode,
                        eventType = SoundEventType.MANUAL
                    )
                    dynamicState.update {
                        it.copy(
                            currentSoundMode = soundProfileManager.getCurrentSoundMode(),
                            statusFeedback = "Switched to ${mode.label} mode."
                        )
                    }
                }

                is SoundChangeResult.DndPermissionRequired -> {
                    dynamicState.update {
                        it.copy(
                            currentSoundMode = soundProfileManager.getCurrentSoundMode(),
                            showDndExplanationDialog = true
                        )
                    }
                }

                is SoundChangeResult.Error -> {
                    dynamicState.update {
                        it.copy(statusFeedback = result.message)
                    }
                }
            }
        }
    }

    fun toggleAutoControl(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoControlEnabled(enabled)
            if (!enabled) {
                geofenceEngine.onAutoControlDisabled()
                geofenceRegistrar.removeAllGeofences()
                dynamicState.update {
                    it.copy(
                        currentSoundMode = soundProfileManager.getCurrentSoundMode(),
                        statusFeedback = "Automatic sound control paused."
                    )
                }
            } else {
                val feedback = when (val reg = geofenceRegistrar.syncGeofences(notifyOnActivation = true)) {
                    is GeofenceRegistrationResult.Registered ->
                        "Monitoring ${reg.count} active place${if (reg.count == 1) "" else "s"}."
                    is GeofenceRegistrationResult.Cleared ->
                        "Automatic control enabled. Add or enable a place to monitor."
                    is GeofenceRegistrationResult.PermissionMissing -> reg.message
                    is GeofenceRegistrationResult.LocationDisabled -> reg.message
                    is GeofenceRegistrationResult.PlayServicesUnavailable -> reg.message
                    is GeofenceRegistrationResult.Failure -> reg.message
                }
                dynamicState.update {
                    it.copy(
                        currentSoundMode = soundProfileManager.getCurrentSoundMode(),
                        permissionStatus = permissionStateChecker.checkStatus(),
                        statusFeedback = feedback
                    )
                }
            }
        }
    }

    fun dismissDndExplanationDialog() {
        dynamicState.update { it.copy(showDndExplanationDialog = false) }
    }

    fun openDndAccessSettings() {
        dynamicState.update { it.copy(showDndExplanationDialog = false) }
        soundProfileManager.openDndAccessSettings()
    }

    fun clearFeedback() {
        dynamicState.update { it.copy(statusFeedback = null) }
    }
}
