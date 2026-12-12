package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.LocationCategory
import com.example.model.SavedLocation
import com.example.model.SoundMode

@Entity(tableName = "locations")
data class LocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: LocationCategory,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val soundMode: SoundMode,
    val isEnabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): SavedLocation = SavedLocation(
        id = id,
        name = name,
        category = category,
        latitude = latitude,
        longitude = longitude,
        radiusMeters = radiusMeters,
        soundMode = soundMode,
        isEnabled = isEnabled,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(location: SavedLocation): LocationEntity = LocationEntity(
            id = location.id,
            name = location.name,
            category = location.category,
            latitude = location.latitude,
            longitude = location.longitude,
            radiusMeters = location.radiusMeters,
            soundMode = location.soundMode,
            isEnabled = location.isEnabled,
            createdAt = location.createdAt,
            updatedAt = location.updatedAt
        )
    }
}
