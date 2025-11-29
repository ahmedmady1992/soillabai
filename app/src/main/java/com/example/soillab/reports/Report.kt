package com.example.soillab.reports

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.util.UUID

@Entity(tableName = "reports")
data class Report(
    @PrimaryKey val reportId: UUID = UUID.randomUUID(),
    val projectId: UUID,
    val boreholeId: UUID?,
    val reportType: String,
    val dateCreated: Instant = Instant.now(),
    val jsonData: String // Store report data as JSON
)