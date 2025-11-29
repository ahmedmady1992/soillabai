@file:UseSerializers(UUIDSerializer::class)
@file:OptIn(kotlinx.serialization.InternalSerializationApi::class, kotlinx.serialization.ExperimentalSerializationApi::class)
package com.example.soillab.project

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.util.UUID

@Entity(tableName = "boreholes")
@Serializable
data class Borehole(
    @PrimaryKey val boreholeId: @Contextual UUID = UUID.randomUUID(),
    val projectId: @Contextual UUID,
    val boreholeName: String,
    val depth: Double?,
    val latitude: Double?,
    val longitude: Double?,
    val dateCreated: Long = System.currentTimeMillis()
)