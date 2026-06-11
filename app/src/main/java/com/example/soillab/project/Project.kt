package com.example.soillab.project

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity(
    tableName = "projects",
    indices = [Index(value = ["userId"])]
)
data class Project(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val projectName: String,
    val clientName: String?,
    val location: String?,
    val dateCreated: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)
