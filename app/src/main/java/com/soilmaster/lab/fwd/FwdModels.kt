@file:OptIn(InternalSerializationApi::class)
package com.soilmaster.lab.fwd

import androidx.room.*
import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entity ---

@Entity(
    tableName = "fwd_tests",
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
data class FwdTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: FwdData = FwdData(),
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

@Entity(
    tableName = "fwd_readings",
    primaryKeys = ["testId", "offsetMm"],
    foreignKeys = [
        ForeignKey(
            entity = FwdTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class FwdSensorReadingEntity(
    val testId: String,
    var offsetMm: String,
    var deflectionMicrons: String = ""
)

@Entity(
    tableName = "fwd_results",
    foreignKeys = [
        ForeignKey(
            entity = FwdTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class FwdResult(
    @PrimaryKey val testId: String,
    val elasticModulus: Double = 0.0,
    val subgradeModulus: Double = 0.0
)

// --- POJO for grouping ---
@Serializable
data class FwdTestWithDetails(
    @Embedded
    val test: FwdTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val readings: List<FwdSensorReadingEntity>,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: FwdResult?
)

// --- Embedded Data Classes ---
@Serializable
data class FwdData(
    var plateRadius: String = "300",
    var appliedLoad: String = "40"
)
