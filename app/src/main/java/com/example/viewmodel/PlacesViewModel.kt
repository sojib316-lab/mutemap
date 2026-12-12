package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geofence.GeofenceEngine
import com.example.geofence.GeofenceRegistrar
import com.example.geofence.GeofenceRegistrationResult
import com.example.model.SavedLocation
import com.example.repository.LocationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlacesUiState(
    val locations: List<SavedLocation> = emptyList(),
    val activeZoneIds: Set<Long> = emptySet(),
    val searchQuery: String = "",
    val feedbackMessage: String? = null
) {
    val filteredLocations: List<SavedLocation>
        get() = if (searchQuery.isBlank()) {
            locations
        } else {
            val q = searchQuery.trim().lowercase()
            locations.filter {
                it.name.lowercase().contains(q) || it.category.displayName.lowercase().contains(q)
            }
        }
}

class PlacesViewModel(
    private val locationRepository: LocationRepository,
    private val geofenceEngine: GeofenceEngine,
    private val geofenceRegistrar: GeofenceRegistrar
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val feedbackMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlacesUiState> = combine(
        locationRepository.observeAllLocations(),
        locationRepository.observeActiveZoneIds(),
        searchQuery,
        feedbackMessage
    ) { locations, activeIds, query, feedback ->
        PlacesUiState(
            locations = locations,
            activeZoneIds = activeIds,
            searchQuery = query,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlacesUiState()
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun toggleLocationEnabled(location: SavedLocation, enabled: Boolean) {
        viewModelScope.launch {
            locationRepository.setLocationEnabled(location.id, enabled)
            if (!enabled) {
                geofenceEngine.onLocationDisabledOrDeleted(location.id)
            }
            val result = geofenceRegistrar.syncGeofences(notifyOnActivation = false)
            feedbackMessage.value = when {
                !enabled -> "${location.name} disabled."
                result is GeofenceRegistrationResult.Registered -> "${location.name} enabled."
                result is GeofenceRegistrationResult.PermissionMissing -> result.message
                result is GeofenceRegistrationResult.LocationDisabled -> result.message
                else -> "${location.name} enabled."
            }
        }
    }

    fun deleteLocation(location: SavedLocation) {
        viewModelScope.launch {
            geofenceEngine.onLocationDisabledOrDeleted(location.id)
            locationRepository.deleteLocation(location.id)
            geofenceRegistrar.syncGeofences(notifyOnActivation = false)
            feedbackMessage.value = "${location.name} deleted."
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }
}
