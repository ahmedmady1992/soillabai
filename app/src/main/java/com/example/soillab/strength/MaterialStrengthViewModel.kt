package com.example.soillab.strength

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.PI
import kotlin.math.pow

enum class StrengthTestType {
    UCS, // Unconfined Compressive Strength
    ITS  // Indirect Tensile Strength
}

data class MaterialStrengthUiState(
    val testType: StrengthTestType = StrengthTestType.UCS,

    // --- مدخلات مشتركة ---
    val sampleDiameter: String = "", // (mm)
    val sampleHeight: String = "", // (mm)
    val peakLoad: String = "", // (kN)

    // --- مدخلات UCS (ASTM D2166) ---
    val deformationAtPeak: String = "", // (mm) - لحساب Strain

    // --- النتائج ---
    val calculatedStress: Double? = null, // (MPa for UCS, kPa for ITS)
    val isCalculated: Boolean = false,
    val resultUnit: String = "MPa"
)

class MaterialStrengthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MaterialStrengthUiState())
    val uiState: StateFlow<MaterialStrengthUiState> = _uiState.asStateFlow()

    fun onTestTypeChange(type: StrengthTestType) {
        _uiState.update { it.copy(testType = type) }
        clearData() // إعادة تعيين عند تغيير نوع الاختبار
    }

    // --- وظيفة تحديث المدخلات ---
    fun onInputChanged(
        diameter: String = _uiState.value.sampleDiameter,
        height: String = _uiState.value.sampleHeight,
        load: String = _uiState.value.peakLoad,
        deformation: String = _uiState.value.deformationAtPeak
    ) {
        _uiState.update {
            it.copy(
                sampleDiameter = diameter,
                sampleHeight = height,
                peakLoad = load,
                deformationAtPeak = deformation,
                isCalculated = false,
                calculatedStress = null
            )
        }
    }

    fun calculateStrength() {
        val state = _uiState.value
        var resultStress: Double? = null
        var resultUnit = "MPa"

        val d = state.sampleDiameter.toDoubleOrNull()
        val h = state.sampleHeight.toDoubleOrNull()
        val p_kN = state.peakLoad.toDoubleOrNull()

        if (d == null || h == null || p_kN == null || d <= 0 || h <= 0 || p_kN <= 0) {
            return // مدخلات غير صالحة
        }

        val p_N = p_kN * 1000 // تحويل من kN إلى N

        if (state.testType == StrengthTestType.UCS) {
            // UCS (MPa) = P (N) / A_corrected (mm²)
            val deformation = state.deformationAtPeak.toDoubleOrNull() ?: 0.0

            // 1. حساب المساحة الأولية
            val initialArea = PI * (d / 2.0).pow(2.0) // (mm²)

            // 2. حساب الانفعال (Strain)
            val strain = deformation / h

            // 3. حساب المساحة المصححة
            val correctedArea = initialArea / (1.0 - strain)

            // 4. حساب الإجهاد (N/mm² = MPa)
            resultStress = p_N / correctedArea
            resultUnit = "MPa"

        } else {
            // ITS (kPa) = (2 * P (N)) / (PI * D (mm) * H (mm)) * 1000 (للتحويل من MPa إلى kPa)
            // (N/mm² = MPa)
            val its_MPa = (2.0 * p_N) / (PI * d * h)

            // المواصفة (D6931) تطلبها بـ kPa
            resultStress = its_MPa * 1000.0
            resultUnit = "kPa"
        }

        _uiState.update {
            it.copy(
                calculatedStress = resultStress,
                isCalculated = resultStress != null,
                resultUnit = resultUnit
            )
        }
    }

    fun clearData() {
        _uiState.update {
            // إعادة تعيين المدخلات مع الحفاظ على نوع الاختبار
            it.copy(
                sampleDiameter = "",
                sampleHeight = "",
                peakLoad = "",
                deformationAtPeak = "",
                calculatedStress = null,
                isCalculated = false
            )
        }
    }
}