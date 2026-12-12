package com.example.geofence

import com.example.model.SavedLocation
import com.example.model.SoundEventType
import com.example.model.SoundMode
import com.example.repository.LocationRepository
import com.example.repository.SettingsRepository
import com.example.service.NotificationHelper
import com.example.service.SoundChangeResult
import com.example.service.SystemAudioController
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GeofenceEngine(
    private val locationRepository: LocationRepository,
    private val settingsRepository: SettingsRepository,
    private val audioController: SystemAudioController,
    private val notificationHelper: NotificationHelper? = null
) {
    private val mutex = Mutex()

    suspend fun onGeofenceEntered(locationIds: List<Long>) = mutex.withLock {
        if (locationIds.isEmpty()) return@withLock

        val settings = settingsRepository.getSettingsSync()
        if (!settings.autoControlEnabled) return@withLock

        val existingActiveIds = locationRepository.getActiveZoneIdsSync().toSet()
        val candidateLocations = locationRepository.getLocationsByIds(locationIds)
            .filter { it.isEnabled && it.id !in existingActiveIds }

        if (candidateLocations.isEmpty()) return@withLock

        val session = settingsRepository.getSessionStateSync()
        val originalMode = if (session.isSessionActive && session.originalSoundMode != null) {
            session.originalSoundMode
        } else {
            audioController.getCurrentSoundMode()
        }

        candidateLocations.forEach { location ->
            locationRepository.markZoneActive(location.id)
        }

        val allActiveZones = loadEnabledActiveZones()
        val targetZone = allActiveZones.maxByOrNull { it.soundMode.priority } ?: return@withLock
        val targetMode = targetZone.soundMode

        val primaryEntered = candidateLocations.maxByOrNull { it.soundMode.priority } ?: targetZone

        when (val result = audioController.applySoundMode(targetMode)) {
            is SoundChangeResult.Success -> {
                if (!session.isSessionActive || session.originalSoundMode == null) {
                    settingsRepository.saveSessionState(
                        originalMode = originalMode,
                        appliedMode = targetMode
                    )
                } else {
                    settingsRepository.updateLastAppliedMode(targetMode)
                }

                locationRepository.logSoundEvent(
                    locationId = primaryEntered.id,
                    locationName = primaryEntered.name,
                    appliedMode = targetMode,
                    eventType = SoundEventType.ENTERED
                )

                if (settings.entryNotificationsEnabled) {
                    notificationHelper?.showEnteredZoneNotification(primaryEntered.name, targetMode)
                }
            }

            is SoundChangeResult.DndPermissionRequired -> {
                if (!session.isSessionActive) {
                    candidateLocations.forEach { locationRepository.removeActiveZone(it.id) }
                    settingsRepository.clearSessionState()
                }
                notificationHelper?.showPermissionRequiredNotification(
                    "Grant Do Not Disturb access so MuteMap can switch to ${targetMode.label} at ${primaryEntered.name}."
                )
            }

            is SoundChangeResult.Error -> {
                if (!session.isSessionActive) {
                    candidateLocations.forEach { locationRepository.removeActiveZone(it.id) }
                }
            }
        }
    }

    suspend fun onGeofenceExited(locationIds: List<Long>) = mutex.withLock {
        if (locationIds.isEmpty()) return@withLock

        val settings = settingsRepository.getSettingsSync()
        val currentActiveIds = locationRepository.getActiveZoneIdsSync().toSet()
        val actuallyExitedIds = locationIds.filter { it in currentActiveIds }
        if (actuallyExitedIds.isEmpty()) return@withLock

        val exitedLocations = locationRepository.getLocationsByIds(actuallyExitedIds)
        val exitedName = exitedLocations.firstOrNull()?.name ?: "Quiet Zone"

        actuallyExitedIds.forEach { id ->
            locationRepository.removeActiveZone(id)
        }

        val session = settingsRepository.getSessionStateSync()
        val remainingZones = loadEnabledActiveZones()

        if (remainingZones.isNotEmpty()) {
            val nextDominantZone = remainingZones.maxByOrNull { it.soundMode.priority }!!
            val nextMode = nextDominantZone.soundMode

            val currentSystemMode = audioController.getCurrentSoundMode()
            val userManuallyOverrode = session.lastAppliedSoundMode != null &&
                currentSystemMode != session.lastAppliedSoundMode

            if (!userManuallyOverrode && settings.autoControlEnabled) {
                when (audioController.applySoundMode(nextMode)) {
                    is SoundChangeResult.Success -> {
                        settingsRepository.updateLastAppliedMode(nextMode)
                        locationRepository.logSoundEvent(
                            locationId = nextDominantZone.id,
                            locationName = nextDominantZone.name,
                            appliedMode = nextMode,
                            eventType = SoundEventType.EXITED
                        )
                        if (settings.exitNotificationsEnabled) {
                            notificationHelper?.showExitedZoneNotification(
                                exitedLocationName = exitedName,
                                restoredMode = nextMode,
                                keptAnotherZoneName = nextDominantZone.name
                            )
                        }
                    }

                    is SoundChangeResult.DndPermissionRequired -> {
                        notificationHelper?.showPermissionRequiredNotification(
                            "Grant Do Not Disturb access to adjust sound profile for ${nextDominantZone.name}."
                        )
                    }

                    is SoundChangeResult.Error -> Unit
                }
            }
            return@withLock
        }

        // No remaining active zones: restore original mode safely if session was active
        if (!session.isSessionActive || session.originalSoundMode == null) {
            settingsRepository.clearSessionState()
            return@withLock
        }

        val currentSystemMode = audioController.getCurrentSoundMode()
        val userManuallyOverrode = session.lastAppliedSoundMode != null &&
            currentSystemMode != session.lastAppliedSoundMode

        if (userManuallyOverrode) {
            settingsRepository.clearSessionState()
            locationRepository.logSoundEvent(
                locationId = exitedLocations.firstOrNull()?.id,
                locationName = exitedName,
                appliedMode = currentSystemMode,
                eventType = SoundEventType.EXITED
            )
            if (settings.exitNotificationsEnabled) {
                notificationHelper?.showExitedZoneNotification(
                    exitedLocationName = exitedName,
                    restoredMode = null,
                    skippedDueToManualOverride = true
                )
            }
            return@withLock
        }

        val modeToRestore = session.originalSoundMode
        when (audioController.applySoundMode(modeToRestore)) {
            is SoundChangeResult.Success -> {
                settingsRepository.clearSessionState()
                locationRepository.logSoundEvent(
                    locationId = exitedLocations.firstOrNull()?.id,
                    locationName = exitedName,
                    appliedMode = modeToRestore,
                    eventType = SoundEventType.RESTORED
                )
                if (settings.exitNotificationsEnabled) {
                    notificationHelper?.showExitedZoneNotification(
                        exitedLocationName = exitedName,
                        restoredMode = modeToRestore
                    )
                }
            }

            is SoundChangeResult.DndPermissionRequired -> {
                settingsRepository.clearSessionState()
                notificationHelper?.showPermissionRequiredNotification(
                    "Grant Do Not Disturb access so MuteMap can restore ${modeToRestore.label} mode."
                )
            }

            is SoundChangeResult.Error -> {
                settingsRepository.clearSessionState()
            }
        }
    }

    suspend fun onLocationDisabledOrDeleted(locationId: Long) {
        val isActive = locationRepository.getActiveZoneIdsSync().contains(locationId)
        if (isActive) {
            onGeofenceExited(listOf(locationId))
        }
    }

    suspend fun onAutoControlDisabled() = mutex.withLock {
        val activeIds = locationRepository.getActiveZoneIdsSync()
        val session = settingsRepository.getSessionStateSync()

        if (activeIds.isNotEmpty() && session.isSessionActive && session.originalSoundMode != null) {
            val currentSystemMode = audioController.getCurrentSoundMode()
            val userManuallyOverrode = session.lastAppliedSoundMode != null &&
                currentSystemMode != session.lastAppliedSoundMode

            if (!userManuallyOverrode) {
                audioController.applySoundMode(session.originalSoundMode)
            }
        }
        locationRepository.clearAllActiveZones()
        settingsRepository.clearSessionState()
    }

    suspend fun reconcileStateAfterBoot() = mutex.withLock {
        val session = settingsRepository.getSessionStateSync()
        val activeIds = locationRepository.getActiveZoneIdsSync()
        if (activeIds.isNotEmpty() && session.isSessionActive && session.originalSoundMode != null) {
            val currentSystemMode = audioController.getCurrentSoundMode()
            if (session.lastAppliedSoundMode != null && currentSystemMode == session.lastAppliedSoundMode) {
                audioController.applySoundMode(session.originalSoundMode)
            }
        }
        locationRepository.clearAllActiveZones()
        settingsRepository.clearSessionState()
    }

    private suspend fun loadEnabledActiveZones(): List<SavedLocation> {
        val activeIds = locationRepository.getActiveZoneIdsSync()
        if (activeIds.isEmpty()) return emptyList()
        return locationRepository.getLocationsByIds(activeIds).filter { it.isEnabled }
    }
}
