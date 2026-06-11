@file:OptIn(InternalSerializationApi::class)
package com.example.soillab.specificgravity

import androidx.room.*
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

// NEW import for GsResult
import com.example.soillab.specificgravity.GsResult
// NEW import for GsFineSoilData
import com.example.soillab.specificgravity.GsFineSoilData
// NEW import for GsCoarseSoilData
import com.example.soillab.specificgravity.GsCoarseSoilData
// NEW import for GsTestType
import com.example.soillab.specificgravity.GsTestType

// --- Enums ---
// Moved GsTestType to its own file: GsTestType.kt

// --- NEW Structured Entity ---

@Entity(
    tableName = "specific_gravity_tests",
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
data class SpecificGravityTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String?,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,
    @Embedded(prefix = "coarse_") var coarseData: GsCoarseSoilData? = null,
    @Embedded var result: GsResult? = null,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "gs_trials",
    foreignKeys = [
        ForeignKey(
            entity = SpecificGravityTest::class,
            parentColumns = ["testId"],
            childColumns = ["testId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["testId"])]
)
@Serializable
data class GsTrialEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val testId: String,
    val trialNumber: Int,
    @Embedded(prefix = "trial_") val data: GsFineSoilData
)

@Serializable
data class SpecificGravityTestWithDetails(
    @Embedded
    val test: SpecificGravityTest,

    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val trials: List<GsTrialEntity>
)
