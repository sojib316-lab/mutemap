package com.example.database

import androidx.room.TypeConverter
import com.example.model.LocationCategory
import com.example.model.SoundEventType
import com.example.model.SoundMode

class Converters {
    @TypeConverter
    fun fromSoundMode(value: SoundMode): String = value.name

    @TypeConverter
    fun toSoundMode(value: String): SoundMode = SoundMode.fromNameOrDefault(value)

    @TypeConverter
    fun fromCategory(value: LocationCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): LocationCategory = LocationCategory.fromNameOrDefault(value)

    @TypeConverter
    fun fromEventType(value: SoundEventType): String = value.name

    @TypeConverter
    fun toEventType(value: String): SoundEventType =
        SoundEventType.entries.firstOrNull { it.name == value } ?: SoundEventType.ENTERED
}
