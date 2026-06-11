package com.soilmaster.lab.unconfined

import com.soilmaster.lab.data.TestInfo

data class UnconfinedTestReport(
    val testInfo: TestInfo,
    val data: UnconfinedTestData,
    val result: UnconfinedTestResult?
)
