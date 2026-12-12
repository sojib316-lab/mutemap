package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "active_zones")
data class ActiveZoneEntity(
    @PrimaryKey val locationId: Long,
    val enteredAt: Long = System.currentTimeMillis()
)
