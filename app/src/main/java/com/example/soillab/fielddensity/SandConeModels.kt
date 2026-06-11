@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.fielddensity

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import java.util.UUID

// --- NEW Structured Entity ---

@Entity(
    tableName = "sand_cone_tests",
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
data class SandConeTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "calib_") var calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    @Embedded(prefix = "field_") var fieldTestData: SandConeFieldData = SandConeFieldData(),
    var selectedProctorId: String? = null,
    @Embedded var result: SandConeResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

// --- Data classes to be Embedded ---

@Serializable
data class SandConeCalibrationData(
    var sandDensity: String = "",
    var coneWeight: String = ""
)

@Serializable
data class SandConeFieldData(
    var initialWeight: String = "",
    var finalWeight: String = "",
    var wetSoilWeight: String = "",
    var moistureContent: String = "",
    var requiredCompaction: String = "95"
)

@Serializable
data class SandConeResult(
    var sandInHoleWeight: Double = 0.0,
    var holeVolume: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0,
    var proctorMDD: Double? = null,
    var compactionPercentage: Double? = null
)

// --- POJO for grouping ---
@Serializable
data class SandConeTestWithDetails(
    @Embedded
    val test: SandConeTest
)

// --- Example Data ---
data class ExampleSandConeData(
    val calibrationData: SandConeCalibrationData,
    val fieldTestData: SandConeFieldData,
    val descriptionResId: Int
)
