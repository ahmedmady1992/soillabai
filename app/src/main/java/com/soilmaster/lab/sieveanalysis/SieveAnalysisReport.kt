package com.soilmaster.lab.sieveanalysis

import com.soilmaster.lab.data.TestInfo

data class SieveAnalysisReport(
    val boreholeId: String,
    val testInfo: TestInfo,
    val parameters: ClassificationParameters,
    val sieves: List<Sieve>,
    val result: SieveCalculationResult?,
    val selectedSpecId: String?
)
