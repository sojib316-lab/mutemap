package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SoundEvent
import com.example.model.SoundEventType
import com.example.model.SoundMode

@Entity(tableName = "sound_events")
data class SoundEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val locationId: Long?,
    val locationName: String,
    val appliedMode: SoundMode,
    val eventType: SoundEventType,
    val timestamp: Long,
    val dateKey: String
) {
    fun toDomain(): SoundEvent = SoundEvent(
        id = id,
        locationId = locationId,
        locationName = locationName,
        appliedMode = appliedMode,
        eventType = eventType,
        timestamp = timestamp,
        dateKey = dateKey
    )
}
