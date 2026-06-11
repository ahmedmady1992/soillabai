@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.dcp

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entities ---

@Entity(
    tableName = "dcp_tests",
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
data class DcpTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "dcp_readings",
    primaryKeys = ["testId", "readingNumber"],
    foreignKeys = [
        ForeignKey(
            entity = DcpTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class DcpReadingEntity(
    val testId: String,
    val readingNumber: Int,
    var cumulativeBlows: String = "",
    var cumulativePenetration: String = ""
)

@Entity(
    tableName = "dcp_results",
    foreignKeys = [
        ForeignKey(
            entity = DcpTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class DcpResult(
    @PrimaryKey val testId: String,
    val layers: List<DcpLayerResult> = emptyList(), // Stored as JSON
    val totalDepth: Double = 0.0
)

// --- POJO for grouping test data ---

@Serializable
data class DcpTestWithDetails(
    @Embedded
    val test: DcpTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val readings: List<DcpReadingEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: DcpResult?
)

// --- Embedded & Data Classes ---

@Serializable
data class DcpLayerResult(
    val depthStart: Double = 0.0,
    val depthEnd: Double = 0.0,
    val avgDcpIndex: Double = 0.0,
    val estimatedCbr: Double = 0.0
)
