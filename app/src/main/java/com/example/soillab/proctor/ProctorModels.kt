@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.proctor

import androidx.room.*
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// NEW import for ProctorTestType
import com.example.soillab.proctor.ProctorTestType

// --- Proctor Test Enums ---
// Moved ProctorTestType to its own file: ProctorTestType.kt

// --- NEW Structured Entities ---

@Entity(
    tableName = "proctor_tests",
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
data class ProctorTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String, // أصبح non-nullable
    var testType: ProctorTestType = ProctorTestType.STANDARD,
    var moldWeight: String = "",
    var moldVolume: String = "",
    var specificGravity: String = "2.70",
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo()
)

@Entity(
    tableName = "proctor_data_points",
    primaryKeys = ["testId", "pointNumber"],
    foreignKeys = [
        ForeignKey(
            entity = ProctorTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ProctorDataPointEntity(
    val testId: String,
    val pointNumber: Int,
    var moistureContent: Double = 0.0,
    var wetDensity: Double = 0.0,
    var dryDensity: Double = 0.0
)

@Entity(
    tableName = "proctor_results",
    foreignKeys = [
        ForeignKey(
            entity = ProctorTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ProctorResult(
    @PrimaryKey val testId: String,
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

// --- POJO for grouping test data ---

data class ProctorTestWithDetails(
    @Embedded
    val test: ProctorTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val points: List<ProctorDataPointEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: ProctorResult?
)

// --- Example Data Class ---
data class ExampleProctorData(
    val test: ProctorTest, // updated
    val points: List<ProctorDataPointEntity>, // updated
    val descriptionResId: Int
)
