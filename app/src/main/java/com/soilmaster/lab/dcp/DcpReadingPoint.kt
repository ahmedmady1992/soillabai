package com.soilmaster.lab.dcp

import kotlinx.serialization.Serializable

@Serializable
data class DcpReadingPoint(
    val readingNumber: Int,
    var cumulativeBlows: String = "",
    var cumulativePenetration: String = ""
)
