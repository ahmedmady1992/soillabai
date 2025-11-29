@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.cbr

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- نماذج بيانات اختبار CBR ---
enum class TestPurpose(val displayNameResId: Int) {
    SUBGRADE(R.string.purpose_subgrade),
    SUBBASE(R.string.purpose_subbase),
    BASE_COURSE(R.string.purpose_base_course)
}

@Entity(
    tableName = "cbr_reports",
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
data class CBRReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null, // Made nullable to support unlinked reports
    @Embedded var testParameters: CBRTestParameters = CBRTestParameters(),
    var points: List<CBRDataPoint> = emptyList(),
    var correctedPoints: List<CBRDataPoint>? = null,
    var result: CBRCalculationResult? = null
)

@Serializable
data class CBRTestParameters(
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var moistureContent: String = "",
    var dryDensity: String = "",
    var surchargeWeight: String = "2.27",
    var soakingTime: String = "4",
    var refLoad25: String = "13.34",
    var refLoad50: String = "20.01",
    var provingRingFactor: String = "",
    var testPurpose: TestPurpose = TestPurpose.SUBGRADE
)

@Serializable
data class CBRDataPoint(
    var penetration: Double = 0.0,
    var load: Double = 0.0
)

@Serializable
data class CBRCalculationResult(
    var loadAt2_5: Double = 0.0,
    var loadAt5_0: Double = 0.0,
    var cbrAt2_5: Double = 0.0,
    var cbrAt5_0: Double = 0.0,
    var finalCbrValue: Double = 0.0,
    var isCorrected: Boolean = false,
    var messageResId: Int = 0,
    var insights: CBRInsights? = null,
    var predictedKValue: Double? = null
)

@Serializable
data class CBRInsights(
    var qualityRatingResId: Int = 0,
    var ratingColorHex: String = "",
    var curveInterpretationResId: Int = 0,
    var estimatedResilientModulus: String = "",
    var estimatedShearStrength: String = "",
    var primaryRecommendationResId: Int = 0
)

data class ExampleCBRData(val points: List<CBRDataPoint>, val descriptionResId: Int)
