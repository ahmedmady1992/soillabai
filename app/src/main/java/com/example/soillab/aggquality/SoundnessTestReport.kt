package com.example.soillab.aggquality

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.data.TestInfo
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
@Entity(tableName = "soundness_test_reports")
data class SoundnessTestReport(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val boreholeId: String = "",
    @Embedded(prefix = "info_")
    val testInfo: TestInfo = TestInfo(),
    @Embedded(prefix = "data_")
    val data: SoundnessData = SoundnessData(),
    @Embedded(prefix = "result_")
    val result: SoundnessTestResult? = null
)
