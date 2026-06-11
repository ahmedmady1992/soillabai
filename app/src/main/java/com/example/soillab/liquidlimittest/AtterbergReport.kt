package com.example.soillab.liquidlimittest

import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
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
