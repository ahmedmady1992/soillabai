package com.example.soillab.aggquality

import com.example.soillab.data.TestInfo

data class ClayLumpsReport(
    val id: String,
    val boreholeId: String?,
    val testInfo: TestInfo,
    val data: ClayLumpsData,
    val result: ClayLumpsResult?
)
