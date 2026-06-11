@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.permeability

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- Enums ---
@Serializable
enum class PermeabilityTestType { CONSTANT_HEAD, FALLING_HEAD }

// --- NEW Structured Entity ---

@Entity(
    tableName = "permeability_tests",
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
data class PermeabilityTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,
    @Embedded var data: PermeabilityData = PermeabilityData(),
    @Embedded var result: PermeabilityResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

// --- Data classes to be Embedded ---

@Serializable
data class PermeabilityData(
    // Constant Head
    var constHeadSampleLength: String = "",
    var constHeadSampleArea: String = "",
    var constHeadHeadDiff: String = "",
    var constHeadTime: String = "",
    var constHeadQuantity: String = "",
    // Falling Head
    var fallHeadSampleLength: String = "",
    var fallHeadSampleArea: String = "",
    var fallHeadStandpipeArea: String = "",
    var fallHeadInitialHead: String = "",
    var fallHeadFinalHead: String = "",
    var fallHeadTime: String = ""
)

@Serializable
data class PermeabilityResult(
    val permeability: Double = 0.0 // K (cm/s)
)

// --- POJO for grouping ---
@Serializable
data class PermeabilityTestWithDetails(
    @Embedded
    val test: PermeabilityTest
)
