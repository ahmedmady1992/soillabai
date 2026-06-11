package com.soilmaster.lab.asphalt.batching

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import kotlinx.serialization.Serializable
import java.util.UUID

@Entity(
    tableName = "asphalt_batch_fraction_tests",
    foreignKeys = [
        ForeignKey(
            entity = Borehole::class,
            parentColumns = ["boreholeId"],
            childColumns = ["boreholeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
@Serializable
data class AsphaltBatchFractionTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val boreholeId: String? = null,
    @Embedded(prefix = "info_") val testInfo: TestInfo = TestInfo(),
    val presetType: String = "MARSHALL_4", // MARSHALL_4, MARSHALL_6, RICE_GMM, EXTRACTION, CUSTOM
    val singleSpecimenWeightG: Double = 1200.0,
    val numberOfSpecimens: Int = 1,
    val bitumenPercent: Double = 5.0,
    val fractions: List<AsphaltBatchSieveFraction> = emptyList(),
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AsphaltBatchSieveFraction(
    val sieveId: String = UUID.randomUUID().toString(),
    val sieveName: String,
    val sieveSizeMm: Double,
    val percentRetained: Double,
    val individualWeightG: Double = 0.0,
    val cumulativeWeightG: Double = 0.0,
    val totalBatchCumulativeWeightG: Double = 0.0
)

@Serializable
data class AsphaltBatchTestWithDetails(
    val test: AsphaltBatchFractionTest
)
