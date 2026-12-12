package com.example.utils

import android.content.Context
import com.example.data.SettingsDataStore
import com.example.database.MuteMapDatabase
import com.example.geofence.GeofenceEngine
import com.example.geofence.GeofenceRegistrar
import com.example.permissions.PermissionStateChecker
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.service.NotificationHelper
import com.example.service.SoundProfileManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MuteMapDatabase by lazy {
        MuteMapDatabase.getInstance(appContext)
    }

    val locationRepository: LocationRepository by lazy {
        LocationRepository(database.locationDao())
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(settingsDataStore)
    }

    val soundProfileManager: SoundProfileManager by lazy {
        SoundProfileManager(appContext)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(appContext)
    }

    val permissionStateChecker: PermissionStateChecker by lazy {
        PermissionStateChecker(appContext)
    }

    val locationProviderHelper: LocationProviderHelper by lazy {
        LocationProviderHelper(appContext, permissionStateChecker)
    }

    val geofenceEngine: GeofenceEngine by lazy {
        GeofenceEngine(
            locationRepository = locationRepository,
            settingsRepository = settingsRepository,
            audioController = soundProfileManager,
            notificationHelper = notificationHelper
        )
    }

    val geofenceRegistrar: GeofenceRegistrar by lazy {
        GeofenceRegistrar(
            context = appContext,
            locationRepository = locationRepository,
            settingsRepository = settingsRepository,
            permissionStateChecker = permissionStateChecker,
            notificationHelper = notificationHelper
        )
    }
}
