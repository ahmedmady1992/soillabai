@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.project

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "boreholes",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["projectId"]),
        Index(value = ["userId"])
    ]
)
@Serializable
data class Borehole(
    @PrimaryKey val boreholeId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val projectId: String,
    val boreholeName: String,
    val depth: Double?,
    val latitude: Double?,
    val longitude: Double?,
    val dateCreated: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)
