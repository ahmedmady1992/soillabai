@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.directshear

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.*
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- (إضافة جديدة) نماذج اختبار القص المباشر (ASTM D3080) ---
@Entity(
    tableName = "direct_shear_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class DirectShearReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: DirectShearData = DirectShearData(),
    var result: DirectShearResult? = null
)

@Serializable
data class DirectShearData(
    var sampleType: String = "Undisturbed", // "Undisturbed" or "Remolded"
    var sampleDiameter: String = "63.5", // mm
    var sampleHeight: String = "25.4", // mm
    var specimens: List<DirectShearSpecimenPoint> = listOf(
        DirectShearSpecimenPoint(id = 1),
        DirectShearSpecimenPoint(id = 2),
        DirectShearSpecimenPoint(id = 3)
    )
)

@Serializable
data class DirectShearSpecimenPoint(
    var id: Int = 0,
    var normalStress: String = "", // (kPa)
    var peakShearStress: String = "", // (kPa)
    var residualShearStress: String = "" // (kPa) - optional
)

@Serializable
data class DirectShearResult(
    var peakFrictionAngle: Float = 0f,
    var peakCohesion: Float = 0f,
    var residualFrictionAngle: Float? = null,
    var residualCohesion: Float? = null,
    var peakRegressionPoints: List<FloatPair> = emptyList(), // (x=NormalStress, y=ShearStress)
    var residualRegressionPoints: List<FloatPair>? = null
)
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) نماذج اختبار الضغط غير المحصور (ASTM D2166) ---
@Entity(
    tableName = "unconfined_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class UnconfinedTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: UnconfinedTestData = UnconfinedTestData(),
    var result: UnconfinedTestResult? = null
)

@Serializable
data class UnconfinedTestData(
    var sampleDiameter: String = "71", // mm
    var sampleHeight: String = "140", // mm
    var peakLoad: String = "", // N
    var strainAtFailure: String = "" // %
)

@Serializable
data class UnconfinedTestResult(
    var sampleArea: Double = 0.0, // m²
    var strainAtFailure: Double = 0.0, // decimal
    var correctedArea: Double = 0.0, // m²
    var unconfinedCompressiveStrength: Double = 0.0, // Qu (kPa)
    var shearStrength: Double = 0.0 // Su (kPa)
)
// --- (نهاية الإضافة) ---

// --- (إضافة جديدة) نماذج اختبار الثلاثي المحاور (ASTM D2850 - UU) ---
@Entity(
    tableName = "triaxial_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class TriaxialTestReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String = "",
    @Embedded var testInfo: TestInfo = TestInfo(),
    var data: TriaxialTestData = TriaxialTestData(),
    var result: TriaxialTestResult? = null
)

@Serializable
data class TriaxialTestData(
    var sampleDiameter: String = "71", // mm
    var sampleHeight: String = "140", // mm
    var specimens: List<TriaxialSpecimenPoint> = listOf(
        TriaxialSpecimenPoint(id = 1),
        TriaxialSpecimenPoint(id = 2),
        TriaxialSpecimenPoint(id = 3)
    )
)

@Serializable
data class TriaxialSpecimenPoint(
    var id: Int = 0,
    var confiningStress: String = "", // (Sigma 3) kPa
    var deviatorStress: String = "" // (Delta Sigma) kPa
)

@Serializable
data class TriaxialTestResult(
    var cohesion: Float = 0f, // (c)
    var frictionAngle: Float = 0f, // (phi)
    var regressionPoints: List<FloatPair> = emptyList() // (x = (s1+s3)/2, y = (s1-s3)/2)
)
// --- (نهاية الإضافة) ---