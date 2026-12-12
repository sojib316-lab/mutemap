package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM locations ORDER BY updatedAt DESC")
    fun observeAllLocations(): Flow<List<LocationEntity>>

    @Query("SELECT * FROM locations WHERE isEnabled = 1 ORDER BY updatedAt DESC")
    suspend fun getEnabledLocationsSync(): List<LocationEntity>

    @Query("SELECT * FROM locations WHERE id = :id LIMIT 1")
    suspend fun getLocationById(id: Long): LocationEntity?

    @Query("SELECT * FROM locations WHERE id IN (:ids)")
    suspend fun getLocationsByIds(ids: List<Long>): List<LocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocation(entity: LocationEntity): Long

    @Update
    suspend fun updateLocation(entity: LocationEntity)

    @Query("UPDATE locations SET isEnabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setLocationEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("DELETE FROM locations WHERE id = :id")
    suspend fun deleteLocationById(id: Long)

    // Active zones (supports overlapping geofences & survives process kill/reboot)
    @Query("SELECT * FROM active_zones ORDER BY enteredAt ASC")
    fun observeActiveZones(): Flow<List<ActiveZoneEntity>>

    @Query("SELECT * FROM active_zones ORDER BY enteredAt ASC")
    suspend fun getActiveZonesSync(): List<ActiveZoneEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActiveZone(zone: ActiveZoneEntity)

    @Query("DELETE FROM active_zones WHERE locationId = :locationId")
    suspend fun deleteActiveZone(locationId: Long)

    @Query("DELETE FROM active_zones")
    suspend fun clearAllActiveZones()

    // Sound event stats
    @Insert
    suspend fun insertSoundEvent(event: SoundEventEntity)

    @Query("SELECT COUNT(*) FROM sound_events WHERE dateKey = :dateKey AND eventType != 'MANUAL'")
    fun observeAutoChangeCountForDate(dateKey: String): Flow<Int>

    @Query("SELECT * FROM sound_events ORDER BY timestamp DESC LIMIT 10")
    fun observeRecentEvents(): Flow<List<SoundEventEntity>>
}
