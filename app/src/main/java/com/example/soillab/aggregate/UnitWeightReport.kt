@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.aggregate

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "unit_weight_tests",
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
data class UnitWeightTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: UnitWeightData = UnitWeightData(),
    @Embedded var result: UnitWeightResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Serializable
data class UnitWeightData(
    var measureMass: String = "",
    var measurePlusAggMass: String = "",
    var measureVolume: String = "",
    var bulkDrySpecificGravity: String = ""
)

@Serializable
data class UnitWeightResult(
    val unitWeight: Double,
    val voidsPercent: Double? = null
)

data class UnitWeightTestWithDetails(
    @Embedded val test: UnitWeightTest
)

data class UnitWeightReport(
    val id: String,
    val boreholeId: String?,
    val testInfo: TestInfo,
    val data: UnitWeightData,
    val result: UnitWeightResult
)
