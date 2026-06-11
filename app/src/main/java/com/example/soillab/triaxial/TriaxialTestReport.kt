@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.triaxial

import androidx.room.*
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class TriaxialTestReport(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_")
    val testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_")
    val data: TriaxialTestData = TriaxialTestData(),
    @Embedded(prefix = "result_")
    val result: TriaxialTestResult? = null
)

// --- NEW Structured Entities ---

@Entity(
    tableName = "triaxial_tests",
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
data class TriaxialTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var sampleDiameter: String = "71",
    var sampleHeight: String = "140",
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "triaxial_specimens",
    primaryKeys = ["testId", "specimenNumber"],
    foreignKeys = [
        ForeignKey(
            entity = TriaxialTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class TriaxialSpecimenEntity(
    val testId: String,
    val specimenNumber: Int,
    var confiningStress: String = "",
    var deviatorStress: String = ""
)

@Entity(
    tableName = "triaxial_results",
    foreignKeys = [
        ForeignKey(
            entity = TriaxialTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class TriaxialResult(
    @PrimaryKey val testId: String,
    var cohesion: Double = 0.0,
    var frictionAngle: Double = 0.0,
    var regressionPoints: List<FloatPair> = emptyList() // Stored as JSON
)

// --- POJO for grouping test data ---

@Serializable
data class TriaxialTestWithDetails(
    @Embedded
    val test: TriaxialTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val specimens: List<TriaxialSpecimenEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: TriaxialResult?
)
