package com.example.soillab.triaxial

import kotlinx.serialization.Serializable

@Serializable
data class TriaxialSpecimenPoint(
    val id: Int = 0,
    val confiningStress: String = "",
    val deviatorStress: String = ""
)