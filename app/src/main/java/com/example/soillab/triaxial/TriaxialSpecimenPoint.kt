package com.example.soillab.triaxial

import kotlinx.serialization.Serializable

@Serializable
data class TriaxialSpecimenPoint(
    var id: Int = 0,
    var confiningStress: String = "",
    var deviatorStress: String = ""
)