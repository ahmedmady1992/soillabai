package com.example.soillab.project

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

@Entity(tableName = "boreholes")
data class Borehole(
    @PrimaryKey val boreholeId: UUID = UUID.randomUUID(),
    val projectId: UUID,
    val boreholeName: String,
    val depth: Double?,
    val latitude: Double?,
    val longitude: Double?,
    val dateCreated: Instant = Instant.now()
)