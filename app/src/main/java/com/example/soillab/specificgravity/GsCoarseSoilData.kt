package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsCoarseSoilData(
    var massDry: String = "",
    var massSSD: String = "",
    var massSubmerged: String = ""
)
