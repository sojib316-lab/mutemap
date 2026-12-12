package com.example.repository

import com.example.database.ActiveZoneEntity
import com.example.database.LocationDao
import com.example.database.LocationEntity
import com.example.database.SoundEventEntity
import com.example.model.SavedLocation
import com.example.model.SoundEvent
import com.example.model.SoundEventType
import com.example.model.SoundMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class LocationRepository(private val dao: LocationDao) {

    fun observeAllLocations(): Flow<List<SavedLocation>> =
        dao.observeAllLocations().map { list -> list.map { it.toDomain() } }

    fun observeActiveZoneIds(): Flow<Set<Long>> =
        dao.observeActiveZones().map { list -> list.map { it.locationId }.toSet() }

    fun observeTodayAutoChangesCount(): Flow<Int> =
        dao.observeAutoChangeCountForDate(todayDateKey())

    fun observeRecentEvents(): Flow<List<SoundEvent>> =
        dao.observeRecentEvents().map { list -> list.map { it.toDomain() } }

    suspend fun getEnabledLocationsSync(): List<SavedLocation> =
        dao.getEnabledLocationsSync().map { it.toDomain() }

    suspend fun getLocationById(id: Long): SavedLocation? =
        dao.getLocationById(id)?.toDomain()

    suspend fun getLocationsByIds(ids: List<Long>): List<SavedLocation> =
        if (ids.isEmpty()) emptyList() else dao.getLocationsByIds(ids).map { it.toDomain() }

    suspend fun saveLocation(location: SavedLocation): Long {
        val now = System.currentTimeMillis()
        val entity = LocationEntity.fromDomain(
            if (location.id == 0L) {
                location.copy(createdAt = now, updatedAt = now)
            } else {
                location.copy(updatedAt = now)
            }
        )
        return dao.insertLocation(entity)
    }

    suspend fun setLocationEnabled(id: Long, enabled: Boolean) {
        dao.setLocationEnabled(id, enabled, System.currentTimeMillis())
    }

    suspend fun deleteLocation(id: Long) {
        dao.deleteActiveZone(id)
        dao.deleteLocationById(id)
    }

    suspend fun markZoneActive(locationId: Long) {
        dao.insertActiveZone(ActiveZoneEntity(locationId = locationId, enteredAt = System.currentTimeMillis()))
    }

    suspend fun removeActiveZone(locationId: Long) {
        dao.deleteActiveZone(locationId)
    }

    suspend fun clearAllActiveZones() {
        dao.clearAllActiveZones()
    }

    suspend fun getActiveZoneIdsSync(): List<Long> =
        dao.getActiveZonesSync().map { it.locationId }

    suspend fun logSoundEvent(
        locationId: Long?,
        locationName: String,
        appliedMode: SoundMode,
        eventType: SoundEventType
    ) {
        dao.insertSoundEvent(
            SoundEventEntity(
                locationId = locationId,
                locationName = locationName,
                appliedMode = appliedMode,
                eventType = eventType,
                timestamp = System.currentTimeMillis(),
                dateKey = todayDateKey()
            )
        )
    }

    private fun todayDateKey(): String =
        LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
}
