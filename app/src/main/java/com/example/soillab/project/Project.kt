package com.example.soillab.project

import androidx.room.Entity
import androidx.room.PrimaryKey
// Removed import java.time.Instant
import java.util.UUID

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey val projectId: UUID = UUID.randomUUID(),
    val projectName: String,
    val clientName: String?,
    val location: String?,
    val dateCreated: Long = System.currentTimeMillis() // Changed to Long and System.currentTimeMillis()
)