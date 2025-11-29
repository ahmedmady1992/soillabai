@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.directshear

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
    tableName = "direct_shear_reports",
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class DirectShearReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(), // Changed to val
    val boreholeId: String = "",
    @Embedded val testInfo: TestInfo = TestInfo(),
    val data: DirectShearData = DirectShearData(),
    val result: DirectShearResult? = null
)

@Serializable
data class DirectShearData(
    val sampleType: String = "Undisturbed",
    val sampleDiameter: String = "63.5",
    val sampleHeight: String = "25.4",
    val specimens: List<DirectShearSpecimenPoint> = listOf(
        DirectShearSpecimenPoint(id = 1),
        DirectShearSpecimenPoint(id = 2),
        DirectShearSpecimenPoint(id = 3)
    )
)

@Serializable
data class DirectShearSpecimenPoint(
    val id: Int = 0,
    val normalStress: String = "",
    val peakShearStress: String = "",
    val residualShearStress: String = ""
)

@Serializable
data class DirectShearResult(
    val peakFrictionAngle: Float = 0f,
    val peakCohesion: Float = 0f,
    val residualFrictionAngle: Float? = null,
    val residualCohesion: Float? = null,
    val peakRegressionPoints: List<FloatPair> = emptyList(),
    val residualRegressionPoints: List<FloatPair>? = null
)