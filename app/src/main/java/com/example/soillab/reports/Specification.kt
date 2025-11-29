package com.example.soillab.reports

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.data.SpecificationLimit // Assuming this exists in data package
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(tableName = "custom_specifications")
@Serializable
data class Specification(
    @PrimaryKey val id: UUID = UUID.randomUUID(),
    val name: String,
    val description: String? = null,
    val isCustom: Boolean = true,
    val limits: List<SpecificationLimit> = emptyList()
)