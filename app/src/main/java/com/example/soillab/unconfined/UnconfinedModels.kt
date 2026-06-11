@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.unconfined

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// --- NEW Structured Entity ---

@Entity(
    tableName = "unconfined_tests",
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
data class UnconfinedTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "", // Added for Multi-user
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_") var data: UnconfinedTestData = UnconfinedTestData(),
    @Embedded(prefix = "result_") var result: UnconfinedTestResult? = null,
    val isSynced: Boolean = false, // Added for Cloud Sync
    val updatedAt: Long = System.currentTimeMillis() // Added for Cloud Sync
)

// --- Data classes to be Embedded ---

@Serializable
data class UnconfinedTestData(
    var sampleDiameter: String = "71",
    var sampleHeight: String = "140",
    var sampleMass: String = "",
    var maxLoad: String = "",
    var axialDeformation: String = ""
)

@Serializable
data class UnconfinedTestResult(
    var sampleArea: Double = 0.0,
    var axialStrain: Double = 0.0,
    var correctedArea: Double = 0.0,
    var unconfinedCompressiveStrength: Double = 0.0,
    var shearStrength: Double = 0.0
)


// --- POJO for grouping ---
@Serializable
data class UnconfinedTestWithDetails(
    @Embedded
    val test: UnconfinedTest
)
