package com.example.soillab.sieveanalysis

import com.example.soillab.data.SampleType
import kotlinx.serialization.Serializable

@Serializable
data class ClassificationParameters(
    val initialWeight: String = "",
    val isWashed: Boolean = false,
    val dryWeightAfterWash: String = "",
    val sampleType: SampleType = SampleType.SOIL,
    val weighingMethod: WeighingMethod = WeighingMethod.INDIVIDUAL,
    val liquidLimit: String = "",
    val plasticLimit: String = ""
) {
    fun getInitialWeightDouble(): Double = initialWeight.toDoubleOrNull() ?: 0.0
    fun getDryWeightAfterWashDouble(): Double = dryWeightAfterWash.toDoubleOrNull() ?: 0.0
    fun getLL(): Double = liquidLimit.toDoubleOrNull() ?: 0.0
    fun getPL(): Double = plasticLimit.toDoubleOrNull() ?: 0.0
    fun getPI(): Double = (getLL() - getPL()).coerceAtLeast(0.0)
}
