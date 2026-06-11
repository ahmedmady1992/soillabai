@file:OptIn(InternalSerializationApi::class)
package com.soilmaster.lab.strength

import androidx.room.*
import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- Enums ---
@Serializable
enum class StrengthTestType { UCS, ITS }

// --- NEW Structured Entity ---

@Entity(
    tableName = "material_strength_tests",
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
data class MaterialStrengthTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: StrengthTestType = StrengthTestType.UCS,
    @Embedded var data: MaterialStrengthData = MaterialStrengthData(),
    @Embedded var result: MaterialStrengthResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

// --- Embedded Data Classes ---

@Serializable
data class MaterialStrengthData(
    var sampleDiameter: String = "",
    var sampleHeight: String = "",
    var peakLoad: String = "", // (kN)
    var deformationAtPeak: String = "" // (mm)
)

@Serializable
data class MaterialStrengthResult(
    val calculatedStress: Double,
    val resultUnit: String // "MPa" or "kPa"
)

// --- POJO for grouping ---
@Serializable
data class MaterialStrengthTestWithDetails(
    @Embedded
    val test: MaterialStrengthTest
)
