@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.directshear // تم الحفاظ على نفس الحزمة

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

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