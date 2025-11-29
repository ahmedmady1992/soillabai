@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.directshear

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "direct_shear_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class DirectShearReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null, // Made nullable to avoid FK errors
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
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
    val peakFrictionAngle: Double = 0.0,
    val peakCohesion: Double = 0.0,
    val residualFrictionAngle: Double? = null,
    val residualCohesion: Double? = null,
    val peakRegressionPoints: List<FloatPair> = emptyList(),
    val residualRegressionPoints: List<FloatPair>? = null
)

object DirectShearExampleDataGenerator {
    fun generate(): DirectShearData {
        return DirectShearData(
            sampleType = "Undisturbed Clay",
            sampleDiameter = "63.5",
            sampleHeight = "25.4",
            specimens = listOf(
                DirectShearSpecimenPoint(id = 1, normalStress = "50", peakShearStress = "30", residualShearStress = "25"),
                DirectShearSpecimenPoint(id = 2, normalStress = "100", peakShearStress = "55", residualShearStress = "45"),
                DirectShearSpecimenPoint(id = 3, normalStress = "200", peakShearStress = "105", residualShearStress = "85")
            )
        )
    }
}
