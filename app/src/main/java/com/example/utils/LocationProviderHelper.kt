package com.example.utils

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.example.permissions.PermissionStateChecker
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface OneShotLocationResult {
    data class Success(val latitude: Double, val longitude: Double) : OneShotLocationResult
    data class Unavailable(val reason: String) : OneShotLocationResult
}

class LocationProviderHelper(
    private val context: Context,
    private val permissionStateChecker: PermissionStateChecker
) {
    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): OneShotLocationResult {
        val status = permissionStateChecker.checkStatus()
        if (!status.hasForegroundLocation) {
            return OneShotLocationResult.Unavailable("Location permission is required to detect your current GPS position.")
        }
        if (!status.gpsEnabled) {
            return OneShotLocationResult.Unavailable("Device location services (GPS) are disabled.")
        }
        if (!status.playServicesAvailable) {
            return OneShotLocationResult.Unavailable("Google Play Services is unavailable on this device.")
        }

        val tokenSource = CancellationTokenSource()
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { tokenSource.cancel() }

            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        if (continuation.isActive) {
                            continuation.resume(
                                OneShotLocationResult.Success(location.latitude, location.longitude)
                            )
                        }
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last: Location? ->
                                if (continuation.isActive) {
                                    if (last != null) {
                                        continuation.resume(
                                            OneShotLocationResult.Success(last.latitude, last.longitude)
                                        )
                                    } else {
                                        continuation.resume(
                                            OneShotLocationResult.Unavailable(
                                                "Unable to acquire a GPS fix right now. Tap the map or enter coordinates manually."
                                            )
                                        )
                                    }
                                }
                            }
                            .addOnFailureListener { e ->
                                if (continuation.isActive) {
                                    continuation.resume(
                                        OneShotLocationResult.Unavailable(
                                            e.localizedMessage ?: "Failed to read device location."
                                        )
                                    )
                                }
                            }
                    }
                }
                .addOnFailureListener { e ->
                    if (continuation.isActive) {
                        continuation.resume(
                            OneShotLocationResult.Unavailable(
                                e.localizedMessage ?: "Failed to acquire GPS location."
                            )
                        )
                    }
                }
        }
    }
}
