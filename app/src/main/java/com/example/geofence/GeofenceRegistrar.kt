package com.example.geofence

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.model.SavedLocation
import com.example.permissions.PermissionStateChecker
import com.example.receiver.GeofenceBroadcastReceiver
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.service.NotificationHelper
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface GeofenceRegistrationResult {
    data class Registered(val count: Int) : GeofenceRegistrationResult
    data object Cleared : GeofenceRegistrationResult
    data class PermissionMissing(val message: String) : GeofenceRegistrationResult
    data class LocationDisabled(val message: String) : GeofenceRegistrationResult
    data class PlayServicesUnavailable(val message: String) : GeofenceRegistrationResult
    data class Failure(val message: String) : GeofenceRegistrationResult
}

class GeofenceRegistrar(
    private val context: Context,
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val permissionStateChecker: PermissionStateChecker,
    private val notificationHelper: NotificationHelper
) {
    companion object {
        private const val GEOFENCE_REQUEST_CODE = 7104
        private const val MAX_SYSTEM_GEOFENCES = 100
    }

    private val geofencingClient: GeofencingClient by lazy {
        LocationServices.getGeofencingClient(context)
    }

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        PendingIntent.getBroadcast(context, GEOFENCE_REQUEST_CODE, intent, flags)
    }

    @SuppressLint("MissingPermission")
    suspend fun syncGeofences(notifyOnActivation: Boolean = false): GeofenceRegistrationResult {
        val settings = settingsRepository.getSettingsSync()
        if (!settings.autoControlEnabled) {
            removeAllGeofences()
            return GeofenceRegistrationResult.Cleared
        }

        val enabledLocations = locationRepository.getEnabledLocationsSync()
        if (enabledLocations.isEmpty()) {
            removeAllGeofences()
            return GeofenceRegistrationResult.Cleared
        }

        val permStatus = permissionStateChecker.checkStatus()
        if (!permStatus.playServicesAvailable) {
            return GeofenceRegistrationResult.PlayServicesUnavailable(
                "Google Play Services is required for battery-efficient geofencing."
            )
        }
        if (!permStatus.fineLocationGranted) {
            notificationHelper.showPermissionRequiredNotification(
                "Allow Precise Location permission so MuteMap can monitor your saved zones."
            )
            return GeofenceRegistrationResult.PermissionMissing(
                "Precise Location permission is required to register geofences."
            )
        }
        if (!permStatus.backgroundLocationGranted) {
            notificationHelper.showPermissionRequiredNotification(
                "Allow 'All the time' background location so MuteMap works when the screen is off."
            )
            return GeofenceRegistrationResult.PermissionMissing(
                "Background location permission ('Allow all the time') is required for automatic geofencing."
            )
        }
        if (!permStatus.gpsEnabled) {
            notificationHelper.showLocationServicesDisabledNotification()
            return GeofenceRegistrationResult.LocationDisabled(
                "Device location services (GPS) are turned off."
            )
        }

        removeAllGeofences()

        val locationsToRegister = enabledLocations.take(MAX_SYSTEM_GEOFENCES)
        val geofences = locationsToRegister.map { buildGeofence(it) }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        return suspendCancellableCoroutine { continuation ->
            geofencingClient.addGeofences(request, geofencePendingIntent)
                .addOnSuccessListener {
                    if (notifyOnActivation) {
                        notificationHelper.showActivatedNotification(locationsToRegister.size)
                    }
                    if (continuation.isActive) {
                        continuation.resume(GeofenceRegistrationResult.Registered(locationsToRegister.size))
                    }
                }
                .addOnFailureListener { exception ->
                    val message = mapGeofenceException(exception)
                    if (continuation.isActive) {
                        continuation.resume(GeofenceRegistrationResult.Failure(message))
                    }
                }
        }
    }

    suspend fun removeAllGeofences() {
        suspendCancellableCoroutine { continuation ->
            geofencingClient.removeGeofences(geofencePendingIntent)
                .addOnCompleteListener {
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
        }
    }

    private fun buildGeofence(location: SavedLocation): Geofence {
        val radius = location.radiusMeters.toFloat()
            .coerceIn(
                SavedLocation.MIN_RADIUS_METERS.toFloat(),
                SavedLocation.MAX_RADIUS_METERS.toFloat()
            )
        return Geofence.Builder()
            .setRequestId(location.id.toString())
            .setCircularRegion(location.latitude, location.longitude, radius)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .setNotificationResponsiveness(5_000)
            .build()
    }

    private fun mapGeofenceException(exception: Exception): String {
        if (exception is ApiException) {
            return when (exception.statusCode) {
                GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
                    "Geofencing is temporarily unavailable. Check that device location is turned on."
                GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
                    "Android allows up to 100 active geofences at once."
                GeofenceStatusCodes.GEOFENCE_TOO_MANY_PENDING_INTENTS ->
                    "Too many geofence intents registered."
                GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION ->
                    "Background location permission ('Allow all the time') is missing."
                else -> "Geofence registration failed (code ${exception.statusCode})."
            }
        }
        return exception.localizedMessage ?: "Failed to register geofences."
    }
}
