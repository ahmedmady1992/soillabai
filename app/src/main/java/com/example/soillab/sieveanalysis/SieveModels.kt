package com.example.soillab.sieveanalysis

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "sieve_tests",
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
data class SieveTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    @Embedded val parameters: ClassificationParameters = ClassificationParameters(),
    val selectedSpecId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false // Added for Cloud Sync
)

@Entity(
    tableName = "sieve_data",
    primaryKeys = ["testId", "sizeMm"],
    foreignKeys = [
        ForeignKey(
            entity = SieveTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class SieveEntity(
    val testId: String,
    val name: String,
    val sizeMm: Double,
    val retainedWeight: String = "",
    val isPan: Boolean = false,
    val percentPassing: Double = 0.0
)

@Entity(
    tableName = "sieve_results",
    foreignKeys = [
        ForeignKey(
            entity = SieveTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class SieveResult(
    @PrimaryKey val testId: String,
    val totalWeightOriginal: Double = 0.0,
    val totalWeightRetained: Double = 0.0,
    val washLoss: Double = 0.0,
    val errorPercent: Double = 0.0,
    val percentGravel: Double = 0.0,
    val percentSand: Double = 0.0,
    val percentFines: Double = 0.0,
    val d10: Double? = null,
    val d30: Double? = null,
    val d60: Double? = null,
    val cu: Double? = null,
    val cc: Double? = null,
    val finenessModulus: Double? = null,
    @Embedded(prefix = "soiclass_") val classification: SoilClassificationResult? = null,
    @Embedded val specCheck: SpecificationCheckResult? = null
)

@Serializable
data class SieveTestWithDetails(
    @Embedded
    val test: SieveTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val sieves: List<SieveEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: SieveResult?
)

@Serializable
enum class WeighingMethod { INDIVIDUAL, CUMULATIVE }

@Serializable
data class SoilClassificationResult(
    @Embedded(prefix = "uscs_") val uscs: USCSResult = USCSResult(),
    @Embedded(prefix = "aashto_") val aashto: AASHTOResult = AASHTOResult(),
    val customCommentary: String = ""
)

@Serializable
data class USCSResult(
    val groupSymbol: String = "N/A",
    val groupNameResId: Int = 0,
    val groupDescription: String = ""
) {
    // Keep groupName for backward compatibility if needed in UI
    val groupName: String get() = groupDescription
}

@Serializable
data class AASHTOResult(
    val groupName: String = "N/A",
    val groupIndex: Double = 0.0,
    val descriptionFallback: String = ""
)

@Serializable
data class SpecificationCheckResult(
    val isPassing: Boolean,
    val failedSieves: List<String>
)
