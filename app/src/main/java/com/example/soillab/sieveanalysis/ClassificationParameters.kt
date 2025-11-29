package com.example.soillab.sieveanalysis

import kotlinx.serialization.Serializable

@Serializable
data class ClassificationParameters(
    val liquidLimit: Double? = null,
    val plasticLimit: Double? = null
)