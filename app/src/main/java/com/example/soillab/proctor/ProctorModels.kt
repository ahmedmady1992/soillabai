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

@Serializable
enum class MoldType(val volumeCm3: Double, val diameterInch: Int) {
    FOUR_INCH(944.0, 4),
    SIX_INCH(2124.0, 6)
}

@Serializable
enum class CompactionMethod(val blowsPerLayer: Int, val layers: Int) {
    METHOD_A(25, 3),
    METHOD_B(25, 3),
    METHOD_C(56, 3),
    MODIFIED_A(25, 5),
    MODIFIED_B(25, 5),
    MODIFIED_C(56, 5)
}

// --- NEW Structured Entities ---

@Entity(
    tableName = "proctor_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class ProctorTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    var testType: ProctorTestType = ProctorTestType.STANDARD,
    var moldType: MoldType = MoldType.FOUR_INCH,
    var compactionMethod: CompactionMethod = CompactionMethod.METHOD_A,
    var moldWeight: String = "",
    var moldVolume: String = "",
    var specificGravity: String = "2.70",
    var oversizePercentage: String = "0.0",
    var oversizeGs: String = "2.65",
    var oversizeAbsorption: String = "1.0",
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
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
    
    // ASTM D4718 Corrected Values
    var correctedMDD: Float? = null,
    var correctedOMC: Float? = null,
    var isOversizeCorrectionApplied: Boolean = false,

    var fittedCurvePoints: List<FloatPair> = emptyList(),
    var zavCurvePoints: List<FloatPair> = emptyList(),
    var ninetyFivePercentMDD: Float = 0f,
    var achievableDryDensity: Float? = null,
    var compactionBand: MoistureRange? = null,
    var predictedSoakedCBR: Float? = null,
    var swellPotential: SwellPotential? = null
)

// --- POJO for grouping test data ---

@Serializable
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
