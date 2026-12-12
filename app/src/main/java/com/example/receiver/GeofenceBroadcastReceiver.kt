package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MuteMapApplication
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        val app = context.applicationContext as? MuteMapApplication ?: return
        val container = app.container

        if (geofencingEvent.hasError()) {
            when (geofencingEvent.errorCode) {
                GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE -> {
                    container.notificationHelper.showLocationServicesDisabledNotification()
                }
                GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION -> {
                    container.notificationHelper.showPermissionRequiredNotification(
                        "Location permission was revoked. Re-enable 'Allow all the time' location access."
                    )
                }
            }
            return
        }

        val transition = geofencingEvent.geofenceTransition
        val triggeringIds = geofencingEvent.triggeringGeofences
            ?.mapNotNull { it.requestId.toLongOrNull() }
            .orEmpty()

        if (triggeringIds.isEmpty()) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (transition) {
                    Geofence.GEOFENCE_TRANSITION_ENTER -> {
                        container.geofenceEngine.onGeofenceEntered(triggeringIds)
                    }
                    Geofence.GEOFENCE_TRANSITION_EXIT -> {
                        container.geofenceEngine.onGeofenceExited(triggeringIds)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
