package com.soilmaster.lab.fwd

import com.soilmaster.lab.data.TestInfo

data class FwdReport(
    val testInfo: TestInfo,
    val data: FwdData,
    val result: FwdResult?,
    val readings: List<FwdSensorReading>
)
