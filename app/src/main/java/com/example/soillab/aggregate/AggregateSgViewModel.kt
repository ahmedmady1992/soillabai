package com.example.soillab.aggregate

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AggregateTestType {
    COARSE, // ASTM C127
    FINE    // ASTM C128
}

data class AggregateSgUiState(
    val testType: AggregateTestType = AggregateTestType.COARSE,

    // --- مدخلات الركام الخشن (ASTM C127) ---
    val coarseDryMass: String = "", // A: Mass of oven-dry sample
    val coarseSsdMass: String = "", // B: Mass of SSD sample
    val coarseSubmergedMass: String = "", // C: Mass of saturated sample in water

    // --- مدخلات الركام الناعم (ASTM C128) ---
    val fineDryMass: String = "", // A: Mass of oven-dry sample
    val pycnometerWaterMass: String = "", // B: Mass of pycnometer filled with water
    val pycnometerSampleWaterMass: String = "", // C: Mass of pycnometer + sample + water
    val fineSsdMass: String = "", // S: Mass of SSD sample

    // --- النتائج ---
    val bulkDryGs: Double? = null,
    val bulkSsdGs: Double? = null,
    val apparentGs: Double? = null,
    val absorption: Double? = null,
    val isCalculated: Boolean = false
)

class AggregateSgViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AggregateSgUiState())
    val uiState: StateFlow<AggregateSgUiState> = _uiState.asStateFlow()

    fun onTestTypeChange(type: AggregateTestType) {
        _uiState.update { it.copy(testType = type) }
        clearData() // إعادة تعيين عند تغيير نوع الاختبار
    }

    // --- وظائف تحديث المدخلات ---
    fun onCoarseInputChanged(a: String, b: String, c: String) {
        _uiState.update {
            it.copy(
                coarseDryMass = a,
                coarseSsdMass = b,
                coarseSubmergedMass = c,
                isCalculated = false
            )
        }
    }

    fun onFineInputChanged(a: String, b: String, c: String, s: String) {
        _uiState.update {
            it.copy(
                fineDryMass = a,
                pycnometerWaterMass = b,
                pycnometerSampleWaterMass = c,
                fineSsdMass = s,
                isCalculated = false
            )
        }
    }

    fun calculateSg() {
        val state = _uiState.value
        var bulkDry: Double? = null
        var bulkSsd: Double? = null
        var apparent: Double? = null
        var absorp: Double? = null

        if (state.testType == AggregateTestType.COARSE) {
            val a = state.coarseDryMass.toDoubleOrNull()
            val b = state.coarseSsdMass.toDoubleOrNull()
            val c = state.coarseSubmergedMass.toDoubleOrNull()

            if (a != null && b != null && c != null && (b - c) != 0.0 && (a - c) != 0.0 && a != 0.0) {
                bulkDry = a / (b - c)
                bulkSsd = b / (b - c)
                apparent = a / (a - c)
                absorp = ((b - a) / a) * 100.0
            }
        } else {
            val a = state.fineDryMass.toDoubleOrNull()
            val b = state.pycnometerWaterMass.toDoubleOrNull()
            val c = state.pycnometerSampleWaterMass.toDoubleOrNull()
            val s = state.fineSsdMass.toDoubleOrNull()

            if (a != null && b != null && c != null && s != null && (b + s - c) != 0.0 && (b + a - c) != 0.0 && a != 0.0) {
                bulkDry = a / (b + s - c)
                bulkSsd = s / (b + s - c)
                apparent = a / (b + a - c)
                absorp = ((s - a) / a) * 100.0
            }
        }

        _uiState.update {
            it.copy(
                bulkDryGs = bulkDry,
                bulkSsdGs = bulkSsd,
                apparentGs = apparent,
                absorption = absorp,
                isCalculated = true
            )
        }
    }

    fun clearData() {
        _uiState.update {
            // إعادة تعيين المدخلات مع الحفاظ على نوع الاختبار
            it.copy(
                coarseDryMass = "",
                coarseSsdMass = "",
                coarseSubmergedMass = "",
                fineDryMass = "",
                pycnometerWaterMass = "",
                pycnometerSampleWaterMass = "",
                fineSsdMass = "",
                bulkDryGs = null,
                bulkSsdGs = null,
                apparentGs = null,
                absorption = null,
                isCalculated = false
            )
        }
    }
}