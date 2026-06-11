package com.example.soillab.fwd

import com.example.soillab.data.TestInfo

data class FwdReport(
    val testInfo: TestInfo,
    val data: FwdData,
    val result: FwdResult?,
    val readings: List<FwdSensorReading>
)
