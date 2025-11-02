package com.example.soillab.liquidlimittest

import android.content.Context // (مطلوب فقط لـ loadExampleData لجلب نص الوصف)
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
// ❌ تم حذف استيراد Entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

// --- حالة واجهة أتربرج ---
data class AtterbergUiState(
    val llSamples: List<LiquidLimitSample> = emptyList(),
    val plSamples: List<PlasticLimitSample> = emptyList(),
    val llSampleInput: LiquidLimitSample = LiquidLimitSample(), // For LL input fields
    val plSampleInput: PlasticLimitSample = PlasticLimitSample(), // For PL input fields
    val testInfo: TestInfo = TestInfo(),
    val calculationResult: CalculationResult? = null,
    val isLoading: Boolean = false,
    val validationResult: ValidationResult? = null, // For future use
    val currentReportId: String? = null // To track if editing an existing report
)

// --- ViewModel لأتربرج ---
class AtterbergCoreViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AtterbergUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val validator = AISoilDataValidator() // Instantiate validator
    private val classifier = AdvancedSoilClassifier() // Instantiate classifier

    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = AtterbergUiState()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getAtterbergReportById(reportId)?.let { report ->
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        llSamples = report.llSamples,
                        plSamples = report.plSamples,
                        calculationResult = report.calculationResult,
                        currentReportId = report.id,
                        isLoading = false
                    )
                }
            } ?: run {
                _userMessage.emit(R.string.error_loading_report) // إرسال معرف المورد
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun saveReport() {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.calculationResult == null || state.testInfo.boreholeNo.isBlank()) {
                _userMessage.emit(R.string.error_fill_info_and_compute) // إرسال معرف المورد
                return@launch
            }
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = AtterbergReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = state.testInfo,
                        llSamples = state.llSamples,
                        plSamples = state.plSamples,
                        calculationResult = state.calculationResult
                    )
                    repository.saveAtterbergReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved) // إرسال معرف المورد
            } catch (e: Exception) {
                Log.e("AtterbergCoreViewModel", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report) // إرسال معرف المورد
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
    fun onLLBlowsChange(blows: String) { _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(blows = blows)) } }
    fun onLLWaterContentChange(wc: String) { _uiState.update { it.copy(llSampleInput = it.llSampleInput.copy(waterContent = wc)) } }
    fun onPLWaterContentChange(wc: String) { _uiState.update { it.copy(plSampleInput = it.plSampleInput.copy(waterContent = wc)) } }

    fun addLLSample() {
        val validation = validator.validateLiquidLimitSample(_uiState.value.llSampleInput)
        if (validation.isValid) {
            _uiState.update {
                val newId = (it.llSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.llSamples + it.llSampleInput.copy(id = newId)
                it.copy(llSamples = newList.sortedBy { s -> s.blows.toIntOrNull() ?: Int.MAX_VALUE }, llSampleInput = LiquidLimitSample())
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removeLLSample(sample: LiquidLimitSample) { _uiState.update { it.copy(llSamples = it.llSamples - sample, calculationResult = null) } }

    fun addPLSample() {
        val validation = validator.validatePlasticLimitSample(_uiState.value.plSampleInput)
        if (validation.isValid) {
            _uiState.update {
                val newId = (it.plSamples.maxOfOrNull { s -> s.id } ?: 0) + 1
                val newList = it.plSamples + it.plSampleInput.copy(id = newId)
                it.copy(plSamples = newList, plSampleInput = PlasticLimitSample())
            }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun removePLSample(sample: PlasticLimitSample) { _uiState.update { it.copy(plSamples = it.plSamples - sample, calculationResult = null) } }

    fun computeResults() {
        val llData = _uiState.value.llSamples
        val plData = _uiState.value.plSamples

        if (llData.isEmpty() || plData.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_add_ll_pl_samples) }
            return
        }

        val plValue = plData.mapNotNull { it.waterContent.toFloatOrNull() }.average().toFloat()
        if(plValue.isNaN() || plValue <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_pl_values) }
            return
        }

        val ll: Float?
        // 🟢 1. bestFitLineDataPoints هو الآن النوع الذي سيتم حفظه
        val bestFitLineDataPoints: List<DataPoint>
        val correlationCoefficient: Float?
        val calculationMethod: String

        if (llData.size == 1) {
            val sample = llData.first()
            val n = sample.blows.toIntOrNull()
            val w = sample.waterContent.toFloatOrNull()
            if (n == null || w == null || n <= 0 || w <= 0) {
                viewModelScope.launch { _userMessage.emit(R.string.error_invalid_ll_values) }
                return
            }
            ll = w * (n / 25.0).pow(0.121).toFloat()
            bestFitLineDataPoints = emptyList<DataPoint>() // قائمة فارغة من النوع الصحيح
            correlationCoefficient = null
            calculationMethod = "One-Point Method (ASTM D4318)"
        }
        else {
            val points = llData.mapNotNull {
                val blows = it.blows.toFloatOrNull()
                val wc = it.waterContent.toFloatOrNull()
                if (blows != null && blows > 0 && wc != null) Pair(log10(blows), wc) else null
            }
            if (points.size < 2) {
                viewModelScope.launch { _userMessage.emit(R.string.error_at_least_two_points) }
                return
            }

            val (slope, intercept, rSquared) = linearRegression(points)

            if (slope.isNaN() || intercept.isNaN() || slope >= 0) {
                viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
                return
            }

            ll = (slope * log10(25f)) + intercept

            // 🟢 2. إنشاء List<DataPoint> مباشرة
            val wcAt10 = (slope * log10(10f)) + intercept
            val wcAt40 = (slope * log10(40f)) + intercept
            bestFitLineDataPoints = listOf(
                DataPoint(blows = 10f, waterContent = wcAt10),
                DataPoint(blows = 40f, waterContent = wcAt40)
            )

            correlationCoefficient = rSquared
            calculationMethod = "Multi-Point Method (ASTM D4318)"
        }

        if (ll == null) return
        val pi = ll - plValue

        // ❌ 3. تم حذف خطوة تحويل DataPoint إلى Entry

        val result = CalculationResult(
            liquidLimit = ll,
            plasticLimit = plValue,
            plasticityIndex = if (pi > 0) pi else 0f,
            points = llData.mapNotNull { DataPoint(it.blows.toFloatOrNull() ?: 0f, it.waterContent.toFloatOrNull() ?: 0f) },

            // 🟢 4. حفظ List<DataPoint> مباشرة في النموذج
            bestFitLine = bestFitLineDataPoints,

            isNonPlastic = pi <= 0,
            correlationCoefficient = correlationCoefficient,
            calculationMethod = calculationMethod
        )

        val regressionPoints = llData.mapNotNull {
            val logBlows = it.blows.toFloatOrNull()?.takeIf { b -> b > 0 }?.let { b -> log10(b) }
            val wc = it.waterContent.toFloatOrNull()
            if (logBlows != null && wc != null) Pair(logBlows, wc) else null
        }

        val classification = classifier.classifySoilAdvanced(result.liquidLimit, result.plasticityIndex, regressionPoints, correlationCoefficient)

        _uiState.update { it.copy(
            calculationResult = result.copy(
                soilClassification = classification.basicClassification.symbol,
                advancedAnalysis = classification
            )
        ) }
    }

    private fun linearRegression(points: List<Pair<Float, Float>>): Triple<Float, Float, Float> {
        val n = points.size.toDouble()
        if (n < 2) return Triple(Float.NaN, Float.NaN, Float.NaN)
        val sumX = points.sumOf { it.first.toDouble() }
        val sumY = points.sumOf { it.second.toDouble() }
        val sumXY = points.sumOf { (it.first * it.second).toDouble() }
        val sumX2 = points.sumOf { it.first.pow(2).toDouble() }
        val sumY2 = points.sumOf { it.second.pow(2).toDouble() }
        val denominator = (n * sumX2 - sumX * sumX)
        if (abs(denominator) < 1e-9) return Triple(Float.NaN, Float.NaN, Float.NaN)
        val slope = (n * sumXY - sumX * sumY) / denominator
        val intercept = (sumY - slope * sumX) / n
        val ssr = points.sumOf { (it.second - (slope * it.first + intercept)).pow(2).toDouble() }
        val sst = sumY2 - (sumY * sumY) / n
        val rSquared = if (sst > 1e-9) 1.0 - (ssr / sst) else 1.0
        return Triple(slope.toFloat(), intercept.toFloat(), rSquared.toFloat())
    }

    fun loadExampleData(context: Context) {
        viewModelScope.launch {
            val example = AtterbergExampleDataGenerator.generate()
            _uiState.update {
                it.copy(
                    llSamples = example.llSamples,
                    plSamples = example.plSamples,
                    testInfo = it.testInfo.copy(sampleDescription = context.getString(example.descriptionResId)), // ما زال Context مطلوبًا هنا
                    calculationResult = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }
}

