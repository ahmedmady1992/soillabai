package com.example.soillab.relativesandtest

import com.example.soillab.data.TestInfo

data class RelativeDensityReport(
    val testInfo: TestInfo,
    val data: RelativeDensityData,
    val result: RelativeDensityResult?
)
