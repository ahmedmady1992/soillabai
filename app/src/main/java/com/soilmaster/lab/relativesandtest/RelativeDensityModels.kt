@file:OptIn(InternalSerializationApi::class)
package com.soilmaster.lab.relativesandtest

import androidx.room.*
import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entity ---

@Entity(
    tableName = "relative_density_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class RelativeDensityTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: RelativeDensityData = RelativeDensityData(),
    @Embedded var result: RelativeDensityResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

// --- Data classes to be Embedded ---

@Serializable
data class RelativeDensityData(
    var wetSoilContainer: String = "",
    var containerWeight: String = "",
    var drySoilWeight: String = "",
    var volume: String = "",
    var maxDensity: String = "",
    var minDensity: String = "",
    var requiredCompaction: String = "95"
)

@Serializable
data class RelativeDensityResult(
    val wetDensity: Double = 0.0,
    val dryDensity: Double = 0.0,
    val moistureContent: Double = 0.0,
    val relativeDensity: Double = 0.0,
    val isPass: Boolean = false
)

// --- POJO for grouping ---
@Serializable
data class RelativeDensityTestWithDetails(
    @Embedded
    val test: RelativeDensityTest
)
