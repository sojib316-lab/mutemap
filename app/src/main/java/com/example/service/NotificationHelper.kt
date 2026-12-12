package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.SoundMode

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_GEOFENCE_EVENTS = "mutemap_geofence_events"
        const val CHANNEL_SYSTEM_ALERTS = "mutemap_system_alerts"

        private const val NOTIF_ID_ACTIVATED = 1001
        private const val NOTIF_ID_ZONE_EVENT = 1002
        private const val NOTIF_ID_PERMISSION = 1003
        private const val NOTIF_ID_GPS = 1004
    }

    fun createChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val geofenceChannel = NotificationChannel(
            CHANNEL_GEOFENCE_EVENTS,
            context.getString(R.string.channel_geofence_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_geofence_desc)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_SYSTEM_ALERTS,
            context.getString(R.string.channel_alerts_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alerts_desc)
        }

        manager.createNotificationChannel(geofenceChannel)
        manager.createNotificationChannel(alertChannel)
    }

    fun showActivatedNotification(activeLocationsCount: Int) {
        val body = if (activeLocationsCount == 1) {
            "Monitoring 1 active zone silently in the background."
        } else {
            "Monitoring $activeLocationsCount active zones silently in the background."
        }
        postNotification(
            id = NOTIF_ID_ACTIVATED,
            channelId = CHANNEL_GEOFENCE_EVENTS,
            title = "MuteMap activated",
            body = body
        )
    }

    fun showEnteredZoneNotification(locationName: String, appliedMode: SoundMode) {
        postNotification(
            id = NOTIF_ID_ZONE_EVENT,
            channelId = CHANNEL_GEOFENCE_EVENTS,
            title = "Entered $locationName",
            body = "Phone switched to ${appliedMode.label}."
        )
    }

    fun showExitedZoneNotification(
        exitedLocationName: String,
        restoredMode: SoundMode?,
        keptAnotherZoneName: String? = null,
        skippedDueToManualOverride: Boolean = false
    ) {
        val body = when {
            keptAnotherZoneName != null && restoredMode != null ->
                "Still inside $keptAnotherZoneName — keeping ${restoredMode.label}."
            skippedDueToManualOverride ->
                "Kept your manual sound change instead of overriding it."
            restoredMode != null ->
                "Previous sound profile (${restoredMode.label}) restored."
            else ->
                "Left quiet zone."
        }
        postNotification(
            id = NOTIF_ID_ZONE_EVENT,
            channelId = CHANNEL_GEOFENCE_EVENTS,
            title = "Exited $exitedLocationName",
            body = body
        )
    }

    fun showPermissionRequiredNotification(detail: String) {
        postNotification(
            id = NOTIF_ID_PERMISSION,
            channelId = CHANNEL_SYSTEM_ALERTS,
            title = "Permission required",
            body = detail
        )
    }

    fun showLocationServicesDisabledNotification() {
        postNotification(
            id = NOTIF_ID_GPS,
            channelId = CHANNEL_SYSTEM_ALERTS,
            title = "Location services disabled",
            body = "Turn on device location so MuteMap can detect your saved zones."
        )
    }

    private fun postNotification(
        id: Int,
        channelId: String,
        title: String,
        body: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        createChannels()

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_mutemap)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_SYSTEM_ALERTS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
