@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// =====================================================================================
// --- Aggregate Specific Gravity (ASTM C127 / C128) ---
// =====================================================================================

@Serializable
enum class AggregateSgTestType {
    COARSE, // ASTM C127
    FINE    // ASTM C128
}

@Entity(
    tableName = "aggregate_sg_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class AggregateSgTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: AggregateSgTestType = AggregateSgTestType.COARSE,
    @Embedded var data: AggregateSgData = AggregateSgData(),
    @Embedded var result: AggregateSgResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Serializable
data class AggregateSgData(
    // Coarse (C127)
    var coarseDryMass: String = "",
    var coarseSsdMass: String = "",
    var coarseSubmergedMass: String = "",
    
    // Fine (C128)
    var fineDryMass: String = "",
    var pycnometerWaterMass: String = "",
    var pycnometerSampleWaterMass: String = "",
    var fineSsdMass: String = ""
)

@Serializable
data class AggregateSgResult(
    val bulkDryGs: Double,
    val bulkSsdGs: Double,
    val apparentGs: Double,
    val absorption: Double
)

data class AggregateSgTestWithDetails(
    @Embedded val test: AggregateSgTest
)
