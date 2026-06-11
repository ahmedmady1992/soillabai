@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.directshear

import androidx.room.*
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entities ---

@Entity(
    tableName = "direct_shear_tests",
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
data class DirectShearTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val sampleType: String = "Undisturbed",
    val sampleDiameter: String = "63.5",
    val sampleHeight: String = "25.4",
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "direct_shear_specimens",
    primaryKeys = ["testId", "specimenNumber"],
    foreignKeys = [
        ForeignKey(
            entity = DirectShearTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class DirectShearSpecimenEntity(
    val testId: String,
    val specimenNumber: Int,
    val normalStress: String = "",
    val peakShearStress: String = "",
    val residualShearStress: String = ""
)

@Entity(
    tableName = "direct_shear_results",
    foreignKeys = [
        ForeignKey(
            entity = DirectShearTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class DirectShearResult(
    @PrimaryKey val testId: String,
    val peakFrictionAngle: Double = 0.0,
    val peakCohesion: Double = 0.0,
    val residualFrictionAngle: Double? = null,
    val residualCohesion: Double? = null,
    val peakRegressionPoints: List<FloatPair> = emptyList(),      // Stored as JSON
    val residualRegressionPoints: List<FloatPair>? = null   // Stored as JSON
)

// --- POJO for grouping test data ---

@Serializable
data class DirectShearTestWithDetails(
    @Embedded
    val test: DirectShearTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val specimens: List<DirectShearSpecimenEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: DirectShearResult?
)
