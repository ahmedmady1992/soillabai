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
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["boreholeId"])]
)
@Serializable
data class SpecificGravityTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    var testType: GsTestType = GsTestType.FINE_SOIL,
    @Embedded(prefix = "fine_") var fineData: GsFineSoilData? = GsFineSoilData(),
    @Embedded(prefix = "coarse_") var coarseData: GsCoarseSoilData? = null,
    @Embedded var result: GsResult? = null
)

// --- Data classes to be Embedded ---

// Moved GsFineSoilData to its own file: GsFineSoilData.kt

// Moved GsCoarseSoilData to its own file: GsCoarseSoilData.kt

// Moved GsResult to its own file: GsResult.kt

// --- POJO for grouping (though simple, it maintains consistency) ---
// In this case, the main entity contains everything, so a detailed POJO isn't strictly necessary
// but we define it to keep the repository and DAO patterns consistent.
data class SpecificGravityTestWithDetails(
    @Embedded
    val test: SpecificGravityTest
)
