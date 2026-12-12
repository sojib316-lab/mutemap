package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.geofence.GeofenceRegistrar
import com.example.geofence.GeofenceRegistrationResult
import com.example.model.LocationCategory
import com.example.model.SavedLocation
import com.example.model.SoundMode
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.utils.GeoUtils
import com.example.utils.LocationProviderHelper
import com.example.utils.OneShotLocationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class AddEditLocationUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val name: String = "",
    val category: LocationCategory = LocationCategory.MOSQUE,
    val latitude: Double = 37.4220,
    val longitude: Double = -122.0841,
    val hasUserPickedCoordinates: Boolean = false,
    val latitudeText: String = "",
    val longitudeText: String = "",
    val radiusMeters: Int = SavedLocation.DEFAULT_RADIUS_METERS,
    val soundMode: SoundMode = SoundMode.SILENT,
    val isEnabled: Boolean = true,
    val isFetchingGps: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val coordinateError: String? = null,
    val statusBanner: String? = null,
    val saveCompletedMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

class AddEditLocationViewModel(
    private val locationId: Long,
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val locationProviderHelper: LocationProviderHelper,
    private val geofenceRegistrar: GeofenceRegistrar
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddEditLocationUiState(isEditMode = locationId > 0L))
    val uiState: StateFlow<AddEditLocationUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val defaults = settingsRepository.getSettingsSync()
            if (locationId > 0L) {
                val existing = locationRepository.getLocationById(locationId)
                if (existing != null) {
                    _uiState.value = AddEditLocationUiState(
                        isEditMode = true,
                        isLoading = false,
                        name = existing.name,
                        category = existing.category,
                        latitude = existing.latitude,
                        longitude = existing.longitude,
                        hasUserPickedCoordinates = true,
                        latitudeText = formatCoord(existing.latitude),
                        longitudeText = formatCoord(existing.longitude),
                        radiusMeters = existing.radiusMeters,
                        soundMode = existing.soundMode,
                        isEnabled = existing.isEnabled,
                        createdAt = existing.createdAt
                    )
                    return@launch
                }
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    radiusMeters = defaults.defaultRadiusMeters,
                    soundMode = defaults.defaultSoundMode,
                    latitudeText = formatCoord(it.latitude),
                    longitudeText = formatCoord(it.longitude)
                )
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(name = value, nameError = null)
        }
    }

    fun onCategorySelected(category: LocationCategory) {
        _uiState.update { state ->
            val updatedSound = if (!state.isEditMode) category.suggestedSoundMode else state.soundMode
            state.copy(category = category, soundMode = updatedSound)
        }
    }

    fun onSoundModeSelected(mode: SoundMode) {
        _uiState.update { it.copy(soundMode = mode) }
    }

    fun onRadiusChanged(radiusMeters: Int) {
        val clamped = radiusMeters.coerceIn(
            SavedLocation.MIN_RADIUS_METERS,
            SavedLocation.MAX_RADIUS_METERS
        )
        _uiState.update { it.copy(radiusMeters = clamped) }
    }

    fun onMapCoordinatePicked(latitude: Double, longitude: Double) {
        if (!GeoUtils.isValidLatitude(latitude) || !GeoUtils.isValidLongitude(longitude)) return
        _uiState.update {
            it.copy(
                latitude = latitude,
                longitude = longitude,
                hasUserPickedCoordinates = true,
                latitudeText = formatCoord(latitude),
                longitudeText = formatCoord(longitude),
                coordinateError = null,
                statusBanner = null
            )
        }
    }

    fun onManualLatitudeChanged(text: String) {
        val parsed = text.trim().toDoubleOrNull()
        _uiState.update { state ->
            val validLat = GeoUtils.isValidLatitude(parsed)
            val validLon = GeoUtils.isValidLongitude(state.longitudeText.trim().toDoubleOrNull())
            state.copy(
                latitudeText = text,
                latitude = if (validLat && parsed != null) parsed else state.latitude,
                hasUserPickedCoordinates = validLat && validLon,
                coordinateError = if (text.isNotBlank() && !validLat) {
                    "Latitude must be between -90 and 90."
                } else {
                    null
                }
            )
        }
    }

    fun onManualLongitudeChanged(text: String) {
        val parsed = text.trim().toDoubleOrNull()
        _uiState.update { state ->
            val validLon = GeoUtils.isValidLongitude(parsed)
            val validLat = GeoUtils.isValidLatitude(state.latitudeText.trim().toDoubleOrNull())
            state.copy(
                longitudeText = text,
                longitude = if (validLon && parsed != null) parsed else state.longitude,
                hasUserPickedCoordinates = validLat && validLon,
                coordinateError = if (text.isNotBlank() && !validLon) {
                    "Longitude must be between -180 and 180."
                } else {
                    null
                }
            )
        }
    }

    fun fetchCurrentGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingGps = true, statusBanner = null, coordinateError = null) }
            when (val result = locationProviderHelper.fetchCurrentLocation()) {
                is OneShotLocationResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            latitude = result.latitude,
                            longitude = result.longitude,
                            hasUserPickedCoordinates = true,
                            latitudeText = formatCoord(result.latitude),
                            longitudeText = formatCoord(result.longitude),
                            statusBanner = "Current GPS coordinates captured."
                        )
                    }
                }

                is OneShotLocationResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            isFetchingGps = false,
                            statusBanner = result.reason
                        )
                    }
                }
            }
        }
    }

    fun saveLocation() {
        val current = _uiState.value
        val trimmedName = current.name.trim()
        val lat = current.latitudeText.trim().toDoubleOrNull()
        val lon = current.longitudeText.trim().toDoubleOrNull()

        var hasError = false
        var nameError: String? = null
        var coordError: String? = null

        if (trimmedName.isEmpty()) {
            nameError = "Please enter a name for this place."
            hasError = true
        } else if (trimmedName.length > 60) {
            nameError = "Name must be 60 characters or fewer."
            hasError = true
        }

        if (!GeoUtils.isValidLatitude(lat) || !GeoUtils.isValidLongitude(lon)) {
            coordError = "Enter valid coordinates or tap the map / GPS button."
            hasError = true
        }

        if (hasError || lat == null || lon == null) {
            _uiState.update {
                it.copy(nameError = nameError, coordinateError = coordError)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, statusBanner = null) }
            try {
                val toSave = SavedLocation(
                    id = if (current.isEditMode) locationId else 0L,
                    name = trimmedName,
                    category = current.category,
                    latitude = lat,
                    longitude = lon,
                    radiusMeters = current.radiusMeters.coerceIn(
                        SavedLocation.MIN_RADIUS_METERS,
                        SavedLocation.MAX_RADIUS_METERS
                    ),
                    soundMode = current.soundMode,
                    isEnabled = current.isEnabled,
                    createdAt = current.createdAt,
                    updatedAt = System.currentTimeMillis()
                )
                locationRepository.saveLocation(toSave)

                val regMessage = when (val reg = geofenceRegistrar.syncGeofences(notifyOnActivation = false)) {
                    is GeofenceRegistrationResult.Registered -> "Location saved & geofence active."
                    is GeofenceRegistrationResult.PermissionMissing ->
                        "Location saved. Grant background location permission in Settings to activate geofencing."
                    is GeofenceRegistrationResult.LocationDisabled ->
                        "Location saved. Turn on device GPS to monitor this zone."
                    is GeofenceRegistrationResult.PlayServicesUnavailable ->
                        "Location saved. Google Play Services is needed for geofencing."
                    is GeofenceRegistrationResult.Cleared -> "Location saved."
                    is GeofenceRegistrationResult.Failure -> "Location saved (${reg.message})."
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveCompletedMessage = regMessage
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        statusBanner = e.localizedMessage ?: "Database error while saving location."
                    )
                }
            }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    private fun formatCoord(value: Double): String = String.format(Locale.US, "%.6f", value)
}
