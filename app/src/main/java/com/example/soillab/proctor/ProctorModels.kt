@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.proctor

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- Proctor Test Models ---
enum class ProctorTestType(val displayNameResId: Int) {
    STANDARD(R.string.proctor_standard),
    MODIFIED(R.string.proctor_modified)
}

@Entity(
    tableName = "proctor_reports",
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
@TypeConverters(ProctorTypeConverters::class)
data class ProctorReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded var parameters: ProctorTestParameters = ProctorTestParameters(),
    var result: ProctorResult? = null
)

@Serializable
data class ProctorTestParameters(
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: ProctorTestType = ProctorTestType.STANDARD,
    var moldWeight: String = "",
    var moldVolume: String = "",
    var specificGravity: String = "2.70"
)

@Serializable
data class ProctorDataPoint(
    var moistureContent: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0
)

@Serializable
data class ProctorResult(
    var points: List<ProctorDataPoint> = emptyList(),
    var maxDryDensity: Float = 0f,
    var optimumMoistureContent: Float = 0f,
    var fittedCurvePoints: List<FloatPair> = emptyList(),
    var zavCurvePoints: List<FloatPair> = emptyList(),
    var ninetyFivePercentMDD: Float = 0f,
    var achievableDryDensity: Float? = null,
    var compactionBand: MoistureRange? = null,
    var predictedSoakedCBR: Float? = null,
    var swellPotential: SwellPotential? = null
)

data class ExampleProctorData(
    val parameters: ProctorTestParameters,
    val points: List<ProctorDataPoint>,
    val descriptionResId: Int
)
