package com.soilmaster.lab.liquidlimittest

import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import com.soilmaster.lab.project.Project
import java.util.UUID

data class AtterbergReport(
    val testId: String = UUID.randomUUID().toString(),
    val testInfo: TestInfo,
    val llSamples: List<LiquidLimitSample>,
    val plSamples: List<PlasticLimitSample>,
    val calculationResult: AtterbergResult?,
    val project: Project?,
    val borehole: Borehole?
)
