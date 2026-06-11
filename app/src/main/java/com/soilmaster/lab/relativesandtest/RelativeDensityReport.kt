package com.soilmaster.lab.relativesandtest

import com.soilmaster.lab.data.TestInfo

data class RelativeDensityReport(
    val testInfo: TestInfo,
    val data: RelativeDensityData,
    val result: RelativeDensityResult?
)
