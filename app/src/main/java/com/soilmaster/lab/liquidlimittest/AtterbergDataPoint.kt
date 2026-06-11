package com.soilmaster.lab.liquidlimittest

import kotlinx.serialization.Serializable

@Serializable
data class AtterbergDataPoint(
    var blows: Float = 0f,
    var waterContent: Float = 0f
)
