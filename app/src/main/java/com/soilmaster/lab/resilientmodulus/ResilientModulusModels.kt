@file:OptIn(InternalSerializationApi::class)
package com.soilmaster.lab.resilientmodulus

import androidx.room.*
import com.soilmaster.lab.data.*
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- Enums ---
@Serializable
enum class ModulusTestType { SUBGRADE, BASE_AGGREGATE }

// --- NEW Structured Entities ---

@Entity(
    tableName = "resilient_modulus_tests",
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
data class ResilientModulusTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: ModulusTestType = ModulusTestType.SUBGRADE,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "resilient_modulus_points",
    primaryKeys = ["testId", "sequenceNo"],
    foreignKeys = [
        ForeignKey(
            entity = ResilientModulusTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ModulusTestPointEntity(
    val testId: String,
    val sequenceNo: Int,
    val confiningStress: Double,
    val cyclicStress: Double,
    var resilientDeformation_mm: String = ""
)

@Entity(
    tableName = "resilient_modulus_results",
    foreignKeys = [
        ForeignKey(
            entity = ResilientModulusTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ResilientModulusResult(
    @PrimaryKey val testId: String,
    val calculatedPoints: List<CalculatedMrPoint> = emptyList(), // Stored as JSON
    val k1: Double,
    val k2: Double,
    val rSquared: Double
)

// --- POJO for grouping ---
@Serializable
data class ResilientModulusTestWithDetails(
    @Embedded
    val test: ResilientModulusTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val points: List<ModulusTestPointEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: ResilientModulusResult?
)

// --- Embedded Data Classes ---
@Serializable
data class CalculatedMrPoint(
    val bulkStress_kPa: Double,
    val mr_MPa: Double
)
