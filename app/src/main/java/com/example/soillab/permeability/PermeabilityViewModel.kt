package com.example.soillab.permeability

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.log10

enum class PermeabilityTestType {
    CONSTANT_HEAD,
    FALLING_HEAD
}

data class PermeabilityUiState(
    val testType: PermeabilityTestType = PermeabilityTestType.CONSTANT_HEAD,

    // --- مدخلات Constant Head (ASTM D2434) ---
    val constHeadSampleLength: String = "", // L (cm)
    val constHeadSampleArea: String = "", // A (cm²)
    val constHeadHeadDiff: String = "", // h (cm)
    val constHeadTime: String = "", // t (sec)
    val constHeadQuantity: String = "", // Q (cm³)

    // --- مدخلات Falling Head (ASTM D5084) ---
    val fallHeadSampleLength: String = "", // L (cm)
    val fallHeadSampleArea: String = "", // A (cm²)
    val fallHeadStandpipeArea: String = "", // a (cm²)
    val fallHeadInitialHead: String = "", // h1 (cm)
    val fallHeadFinalHead: String = "", // h2 (cm)
    val fallHeadTime: String = "", // t (sec)

    // --- النتائج ---
    val permeabilityResult: Double? = null, // K (cm/s)
    val isCalculated: Boolean = false
)

class PermeabilityViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PermeabilityUiState())
    val uiState: StateFlow<PermeabilityUiState> = _uiState.asStateFlow()

    fun onTestTypeChange(type: PermeabilityTestType) {
        _uiState.update { it.copy(testType = type) }
        clearData() // إعادة تعيين عند تغيير نوع الاختبار
    }

    // --- وظائف تحديث Constant Head ---
    fun onConstHeadInputChanged(
        l: String = _uiState.value.constHeadSampleLength,
        a: String = _uiState.value.constHeadSampleArea,
        h: String = _uiState.value.constHeadHeadDiff,
        t: String = _uiState.value.constHeadTime,
        q: String = _uiState.value.constHeadQuantity,
    ) {
        _uiState.update {
            it.copy(
                constHeadSampleLength = l,
                constHeadSampleArea = a,
                constHeadHeadDiff = h,
                constHeadTime = t,
                constHeadQuantity = q,
                isCalculated = false,
                permeabilityResult = null
            )
        }
    }

    // --- وظائف تحديث Falling Head ---
    fun onFallHeadInputChanged(
        l: String = _uiState.value.fallHeadSampleLength,
        a: String = _uiState.value.fallHeadSampleArea,
        a_pipe: String = _uiState.value.fallHeadStandpipeArea,
        h1: String = _uiState.value.fallHeadInitialHead,
        h2: String = _uiState.value.fallHeadFinalHead,
        t: String = _uiState.value.fallHeadTime,
    ) {
        _uiState.update {
            it.copy(
                fallHeadSampleLength = l,
                fallHeadSampleArea = a,
                fallHeadStandpipeArea = a_pipe,
                fallHeadInitialHead = h1,
                fallHeadFinalHead = h2,
                fallHeadTime = t,
                isCalculated = false,
                permeabilityResult = null
            )
        }
    }

    fun calculatePermeability() {
        val state = _uiState.value
        var resultK: Double? = null

        if (state.testType == PermeabilityTestType.CONSTANT_HEAD) {
            // K = (Q * L) / (A * h * t)
            val q = state.constHeadQuantity.toDoubleOrNull()
            val l = state.constHeadSampleLength.toDoubleOrNull()
            val a = state.constHeadSampleArea.toDoubleOrNull()
            val h = state.constHeadHeadDiff.toDoubleOrNull()
            val t = state.constHeadTime.toDoubleOrNull()

            if (q != null && l != null && a != null && h != null && t != null && a > 0 && h > 0 && t > 0) {
                resultK = (q * l) / (a * h * t)
            }
        } else {
            // K = 2.3 * (a * L) / (A * t) * log10(h1 / h2)
            val a_pipe = state.fallHeadStandpipeArea.toDoubleOrNull()
            val l = state.fallHeadSampleLength.toDoubleOrNull()
            val a = state.fallHeadSampleArea.toDoubleOrNull()
            val t = state.fallHeadTime.toDoubleOrNull()
            val h1 = state.fallHeadInitialHead.toDoubleOrNull()
            val h2 = state.fallHeadFinalHead.toDoubleOrNull()

            if (a_pipe != null && l != null && a != null && t != null && h1 != null && h2 != null && a > 0 && t > 0 && h2 > 0) {
                resultK = 2.3 * (a_pipe * l) / (a * t) * log10(h1 / h2)
            }
        }

        _uiState.update {
            it.copy(
                permeabilityResult = resultK,
                isCalculated = resultK != null
            )
        }
    }

    fun clearData() {
        _uiState.update {
            // إعادة تعيين المدخلات مع الحفاظ على نوع الاختبار
            it.copy(
                constHeadSampleLength = "",
                constHeadSampleArea = "",
                constHeadHeadDiff = "",
                constHeadTime = "",
                constHeadQuantity = "",
                fallHeadSampleLength = "",
                fallHeadSampleArea = "",
                fallHeadStandpipeArea = "",
                fallHeadInitialHead = "",
                fallHeadFinalHead = "",
                fallHeadTime = "",
                permeabilityResult = null,
                isCalculated = false
            )
        }
    }
}