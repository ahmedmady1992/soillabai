package com.example.soillab.consolidation

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "consolidation_tests")
data class ConsolidationEntity(
    @PrimaryKey val id: UUID = UUID.randomUUID(),
    val projectId: UUID,
    val boreholeId: UUID?,
    val sampleId: String,
    val initialMoistureContent: Double,
    val specificGravity: Double
)