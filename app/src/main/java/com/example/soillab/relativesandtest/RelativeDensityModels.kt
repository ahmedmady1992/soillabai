@file:OptIn(InternalSerializationApi::class)

package com.example.soillab.relativesandtest

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class RelativeDensityData(
    var wetSoilContainer: String = "", // W_wet + Container (g)
    var containerWeight: String = "",  // W_container (g)
    var drySoilWeight: String = "",    // W_dry (g) - Optional if calculated from moisture
    var volume: String = "",           // V (cc)
    var maxDensity: String = "",       // Gamma_max (g/cc)
    var minDensity: String = "",       // Gamma_min (g/cc)
    var requiredCompaction: String = "95" // Required Relative Density (%)
)

@Serializable
data class RelativeDensityResult(
    val wetDensity: Double = 0.0,
    val dryDensity: Double = 0.0,
    val moistureContent: Double = 0.0,
    val relativeDensity: Double = 0.0, // Dr (%)
    val isPass: Boolean = false
)

@Entity(
    tableName = "relative_density_reports",
    indices = [Index(value = ["boreholeId"])],
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
@Serializable
data class RelativeDensityReport(
    @PrimaryKey var id: String = UUID.randomUUID().toString(),
    var boreholeId: String? = null,
    @Embedded(prefix = "info_") var testInfo: TestInfo = TestInfo(),
    @Embedded var data: RelativeDensityData = RelativeDensityData(),
    @Embedded var result: RelativeDensityResult? = null
)
