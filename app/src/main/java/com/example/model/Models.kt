package com.example.model

import android.media.AudioManager

enum class SoundMode(val priority: Int, val label: String) {
    NORMAL(priority = 1, label = "Normal"),
    VIBRATE(priority = 2, label = "Vibrate"),
    SILENT(priority = 3, label = "Silent");

    fun toRingerMode(): Int = when (this) {
        NORMAL -> AudioManager.RINGER_MODE_NORMAL
        VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
        SILENT -> AudioManager.RINGER_MODE_SILENT
    }

    companion object {
        fun fromRingerMode(ringerMode: Int): SoundMode = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> SILENT
            AudioManager.RINGER_MODE_VIBRATE -> VIBRATE
            else -> NORMAL
        }

        fun fromNameOrDefault(name: String?, default: SoundMode = SILENT): SoundMode {
            return entries.firstOrNull { it.name == name } ?: default
        }
    }
}

enum class LocationCategory(
    val displayName: String,
    val suggestedSoundMode: SoundMode
) {
    MOSQUE("Mosque", SoundMode.SILENT),
    SCHOOL("School", SoundMode.SILENT),
    COLLEGE("College", SoundMode.VIBRATE),
    UNIVERSITY("University", SoundMode.VIBRATE),
    OFFICE("Office", SoundMode.VIBRATE),
    HOSPITAL("Hospital", SoundMode.SILENT),
    LIBRARY("Library", SoundMode.SILENT),
    CINEMA("Cinema", SoundMode.SILENT),
    MEETING_ROOM("Meeting Room", SoundMode.SILENT),
    CUSTOM("Custom Location", SoundMode.VIBRATE);

    companion object {
        fun fromNameOrDefault(name: String?): LocationCategory {
            return entries.firstOrNull { it.name == name } ?: CUSTOM
        }
    }
}

enum class ThemePreference(val label: String) {
    SYSTEM("System Default"),
    DARK("Dark Mode"),
    LIGHT("Light Mode");

    companion object {
        fun fromNameOrDefault(name: String?): ThemePreference {
            return entries.firstOrNull { it.name == name } ?: SYSTEM
        }
    }
}

enum class SoundEventType {
    ENTERED,
    EXITED,
    RESTORED,
    MANUAL
}

data class SavedLocation(
    val id: Long = 0L,
    val name: String,
    val category: LocationCategory,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int = DEFAULT_RADIUS_METERS,
    val soundMode: SoundMode,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val MIN_RADIUS_METERS = 50
        const val MAX_RADIUS_METERS = 1000
        const val DEFAULT_RADIUS_METERS = 100
    }
}

data class SoundEvent(
    val id: Long = 0L,
    val locationId: Long?,
    val locationName: String,
    val appliedMode: SoundMode,
    val eventType: SoundEventType,
    val timestamp: Long,
    val dateKey: String
)

data class AppSettings(
    val autoControlEnabled: Boolean = true,
    val defaultSoundMode: SoundMode = SoundMode.SILENT,
    val defaultRadiusMeters: Int = SavedLocation.DEFAULT_RADIUS_METERS,
    val entryNotificationsEnabled: Boolean = true,
    val exitNotificationsEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM
)

data class GeofenceSessionState(
    val isSessionActive: Boolean = false,
    val originalSoundMode: SoundMode? = null,
    val lastAppliedSoundMode: SoundMode? = null
)

data class PermissionStatus(
    val coarseLocationGranted: Boolean = false,
    val fineLocationGranted: Boolean = false,
    val backgroundLocationGranted: Boolean = false,
    val dndAccessGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val gpsEnabled: Boolean = false,
    val playServicesAvailable: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false
) {
    val hasForegroundLocation: Boolean
        get() = fineLocationGranted || coarseLocationGranted

    val isReadyForBackgroundGeofencing: Boolean
        get() = fineLocationGranted && backgroundLocationGranted && gpsEnabled && playServicesAvailable

    val hasAnyMissingCriticalPermission: Boolean
        get() = !fineLocationGranted || !backgroundLocationGranted || !dndAccessGranted || !gpsEnabled
}
