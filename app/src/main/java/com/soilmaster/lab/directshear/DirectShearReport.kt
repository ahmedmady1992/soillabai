package com.soilmaster.lab.directshear

import com.soilmaster.lab.data.TestInfo

data class DirectShearReport(
    val testInfo: TestInfo,
    val data: DirectShearData,
    val result: DirectShearResult?
)
