package com.example.soillab.aggregate

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UnitWeightUiState(
    // --- مدخلات (ASTM C29) ---
    val measureMass: String = "", // (M) - كتلة الوعاء (kg)
    val measurePlusAggMass: String = "", // (S) - كتلة الوعاء + الركام (kg)
    val measureVolume: String = "", // (V) - حجم الوعاء (m³)
    val bulkDrySpecificGravity: String = "", // (Gs) - الوزن النوعي الجاف (من المرحلة 6)

    // --- النتائج ---
    val unitWeight: Double? = null, // (kg/m³)
    val voidsPercent: Double? = null, // (%)
    val isCalculated: Boolean = false,
    val error: String? = null
)

class UnitWeightViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(UnitWeightUiState())
    val uiState: StateFlow<UnitWeightUiState> = _uiState.asStateFlow()

    // --- وظيفة تحديث المدخلات ---
    fun onInputChanged(
        m: String = _uiState.value.measureMass,
        s: String = _uiState.value.measurePlusAggMass,
        v: String = _uiState.value.measureVolume,
        gs: String = _uiState.value.bulkDrySpecificGravity
    ) {
        _uiState.update {
            it.copy(
                measureMass = m,
                measurePlusAggMass = s,
                measureVolume = v,
                bulkDrySpecificGravity = gs,
                isCalculated = false,
                error = null
            )
        }
    }

    fun calculateResults() {
        val state = _uiState.value
        val m = state.measureMass.toDoubleOrNull()
        val s = state.measurePlusAggMass.toDoubleOrNull()
        val v = state.measureVolume.toDoubleOrNull()
        val gs = state.bulkDrySpecificGravity.toDoubleOrNull()

        if (m == null || s == null || v == null) {
            _uiState.update { it.copy(error = "Please fill all mass and volume fields.") }
            return
        }
        if (v <= 0) {
            _uiState.update { it.copy(error = "Volume must be greater than zero.") }
            return
        }
        if (s <= m) {
            _uiState.update { it.copy(error = "Mass of (Measure + Aggregate) must be greater than Mass of Measure.") }
            return
        }

        // 1. حساب كتلة الركام
        val aggMass = s - m // (kg)

        // 2. حساب الوزن الحجمي (Unit Weight)
        val unitWeightResult = aggMass / v // (kg/m³)

        var voidsResult: Double? = null
        if (gs != null && gs > 0) {
            // 3. حساب الفراغات (Voids)
            val waterDensity = 998.0 // (kg/m³ at 20°C)
            // Voids, % = [1 - (UnitWeight / (Gs * WaterDensity))] * 100
            voidsResult = (1.0 - (unitWeightResult / (gs * waterDensity))) * 100.0
        }

        _uiState.update {
            it.copy(
                unitWeight = unitWeightResult,
                voidsPercent = voidsResult,
                isCalculated = true,
                error = null
            )
        }
    }

    fun clearData() {
        _uiState.value = UnitWeightUiState() // إعادة تعيين للحالة الأولية
    }
}