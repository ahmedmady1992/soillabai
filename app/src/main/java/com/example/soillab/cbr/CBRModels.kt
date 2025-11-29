@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.cbr

import androidx.room.*
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- Enums ---
enum class TestPurpose(val displayNameResId: Int) {
    SUBGRADE(R.string.purpose_subgrade),
    SUBBASE(R.string.purpose_subbase),
    BASE_COURSE(R.string.purpose_base_course)
}

// --- NEW Structured Entities ---

@Entity(
    tableName = "cbr_tests",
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
data class CbrTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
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

@Entity(
    tableName = "cbr_data_points",
    primaryKeys = ["testId", "penetration"],
    foreignKeys = [
        ForeignKey(
            entity = CbrTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class CbrDataPointEntity(
    val testId: String,
    var penetration: Double,
    var load: Double,
    var isCorrected: Boolean = false // To distinguish original from corrected points
)

@Entity(
    tableName = "cbr_results",
    foreignKeys = [
        ForeignKey(
            entity = CbrTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class CbrResult(
    @PrimaryKey val testId: String,
    var loadAt2_5: Double = 0.0,
    var loadAt5_0: Double = 0.0,
    var cbrAt2_5: Double = 0.0,
    var cbrAt5_0: Double = 0.0,
    var finalCbrValue: Double = 0.0,
    var isCorrectionApplied: Boolean = false,
    @Embedded var insights: CBRInsights? = null,
    var predictedKValue: Double? = null
)

// --- POJO for grouping test data ---

data class CbrTestWithDetails(
    @Embedded
    val test: CbrTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val points: List<CbrDataPointEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: CbrResult?
)

// --- Embedded & Example Data Classes ---

@Serializable
data class CBRInsights(
    var qualityRating: String = "",
    var curveInterpretation: String = "",
    var estimatedResilientModulus: String = "",
    var estimatedShearStrength: String = "",
    var primaryRecommendation: String = ""
)

data class ExampleCBRData(val points: List<CbrDataPointEntity>, val descriptionResId: Int)
