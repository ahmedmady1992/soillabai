@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.strength

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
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
    val boreholeId: String,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: StrengthTestType = StrengthTestType.UCS,
    @Embedded var data: MaterialStrengthData = MaterialStrengthData(),
    @Embedded var result: MaterialStrengthResult? = null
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
data class MaterialStrengthTestWithDetails(
    @Embedded
    val test: MaterialStrengthTest
)
