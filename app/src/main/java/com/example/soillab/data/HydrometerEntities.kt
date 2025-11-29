package com.example.soillab.data

import android.os.Parcelable
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.soillab.hydrometer.HydrometerType
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import java.util.*

// --- Database Entities ---

@Entity(tableName = "hydrometer_tests")
@Serializable
@Parcelize
data class HydrometerTest(
    @PrimaryKey val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    @Embedded(prefix = "info_")
    val testInfo: TestInfo,
    val hydrometerType: HydrometerType,
    val soilWeight: Double,
    val specificGravity: Double,
    val hygroscopicMoisture: Double,
    val dispersingAgentCorrection: Double,
    val meniscusCorrection: Double,
    val zeroCorrection: Double,
    val testTemperature: Double
) : Parcelable

@Entity(tableName = "hydrometer_readings")
@Serializable
@Parcelize
data class HydrometerReadingEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val testId: String,
    val elapsedTime: Double,
    val hydrometerReading: Double,
    val temperature: Double
) : Parcelable

@Entity(tableName = "hydrometer_results")
@Serializable
@Parcelize
data class HydrometerResult(
    @PrimaryKey val testId: String,
    val resultPoints: List<HydrometerResultPoint>
) : Parcelable

// --- Data Models (Not Entities) ---

@Serializable
@Parcelize
data class HydrometerResultPoint(
    val reading: HydrometerReadingPoint,
    val correctedReading: Double,
    val effectiveDepth: Double,
    val particleDiameter: Double,
    val percentFiner: Double,
    val K: Double
) : Parcelable

@Serializable
@Parcelize
data class HydrometerReadingPoint(
    val elapsedTime: String,
    val hydrometerReading: String,
    val temperature: String
) : Parcelable

// --- Relation Class for Queries ---

@Serializable
@Parcelize
data class HydrometerTestDetails(
    @Embedded val test: HydrometerTest,
    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val readings: List<HydrometerReadingEntity>,
    @Relation(
        parentColumn = "testId",
        entityColumn = "testId"
    )
    val result: HydrometerResult? // Nullable for safety
) : Parcelable
