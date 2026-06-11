@file:OptIn(InternalSerializationApi::class)
package com.soilmaster.lab.consolidation

import androidx.room.*
import com.soilmaster.lab.data.*
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entities ---

@Entity(
    tableName = "consolidation_tests",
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
data class ConsolidationTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_") var data: ConsolidationData = ConsolidationData(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "consolidation_readings",
    primaryKeys = ["testId", "pressure"],
    foreignKeys = [
        ForeignKey(
            entity = ConsolidationTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ConsolidationReadingEntity(
    val testId: String,
    var pressure: String,
    var finalDialReading: String = ""
)

@Entity(
    tableName = "consolidation_results",
    foreignKeys = [
        ForeignKey(
            entity = ConsolidationTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class ConsolidationResult(
    @PrimaryKey val testId: String,
    var initialVoidRatio: Double = 0.0,
    var compressionIndex: Double = 0.0,
    var recompressionIndex: Double = 0.0,
    var preconsolidationPressure: Double = 0.0,
    var logPressureVoidRatioPoints: List<FloatPair> = emptyList() // Stored as JSON
)

// --- POJO for grouping test data ---

@Serializable
data class ConsolidationTestWithDetails(
    @Embedded
    val test: ConsolidationTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val readings: List<ConsolidationReadingEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: ConsolidationResult?
)
