package com.example.soillab.directshear

import com.example.soillab.data.TestInfo

data class DirectShearReport(
    val testInfo: TestInfo,
    val data: DirectShearData,
    val result: DirectShearResult?
)
