package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.utils.AppContainer

class MuteMapViewModelFactory(
    private val container: AppContainer,
    private val editLocationId: Long = 0L
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(
                    locationRepository = container.locationRepository,
                    settingsRepository = container.settingsRepository,
                    soundProfileManager = container.soundProfileManager,
                    permissionStateChecker = container.permissionStateChecker,
                    geofenceEngine = container.geofenceEngine,
                    geofenceRegistrar = container.geofenceRegistrar
                ) as T
            }

            modelClass.isAssignableFrom(PlacesViewModel::class.java) -> {
                PlacesViewModel(
                    locationRepository = container.locationRepository,
                    geofenceEngine = container.geofenceEngine,
                    geofenceRegistrar = container.geofenceRegistrar
                ) as T
            }

            modelClass.isAssignableFrom(AddEditLocationViewModel::class.java) -> {
                AddEditLocationViewModel(
                    locationId = editLocationId,
                    locationRepository = container.locationRepository,
                    settingsRepository = container.settingsRepository,
                    locationProviderHelper = container.locationProviderHelper,
                    geofenceRegistrar = container.geofenceRegistrar
                ) as T
            }

            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(
                    settingsRepository = container.settingsRepository,
                    permissionStateChecker = container.permissionStateChecker,
                    geofenceEngine = container.geofenceEngine,
                    geofenceRegistrar = container.geofenceRegistrar
                ) as T
            }

            modelClass.isAssignableFrom(PermissionsViewModel::class.java) -> {
                PermissionsViewModel(
                    permissionStateChecker = container.permissionStateChecker,
                    soundProfileManager = container.soundProfileManager,
                    geofenceRegistrar = container.geofenceRegistrar
                ) as T
            }

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
