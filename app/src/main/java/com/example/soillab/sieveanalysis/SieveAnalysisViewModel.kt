package com.example.soillab.sieveanalysis

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

// --- حالة واجهة التحليل المنخلي ---
data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = Sieve.standardSet(), // الافتراضي هو تربة
    val sampleType: SampleType = SampleType.SOIL, // الافتراضي هو تربة
    val result: SieveAnalysisResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedSpec: Specification? = null, // المواصفة المحددة للمقارنة
    val customSpecs: List<Specification> = emptyList(), // قائمة المواصفات المخصصة
    val showingCustomSpecDialog: Boolean = false // حالة عرض نافذة المواصفة المخصصة
)

// --- ViewModel للتحليل المنخلي ---
class SieveAnalysisViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    // --- (تصحيح) استخدام Int? لمعرفات الموارد ---
    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()
    // --- نهاية التصحيح ---

    init {
        // تحميل المواصفات المخصصة عند بدء التشغيل
        viewModelScope.launch {
            repository.customSpecifications.collect { customSpecs ->
                _uiState.update { it.copy(customSpecs = customSpecs) }
            }
        }
    }

    // تهيئة الشاشة بنوع العينة
    fun initializeWithSampleType(sampleType: SampleType) {
        _uiState.update {
            val newSieves = if (sampleType == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
            it.copy(
                sampleType = sampleType,
                sieves = newSieves,
                result = null,
                parameters = ClassificationParameters(),
                testInfo = TestInfo()
            )
        }
    }

    // تحميل تقرير موجود للتعديل
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = SieveUiState(sieves = Sieve.standardSet(), sampleType = SampleType.SOIL, customSpecs = _uiState.value.customSpecs)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getSieveAnalysisReportById(reportId)?.let { report ->
                val sampleType = if (report.sieves.any { s -> abs(s.opening - 2.36) < 0.001 }) SampleType.AGGREGATE else SampleType.SOIL
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        parameters = report.parameters,
                        sieves = report.sieves,
                        result = report.result,
                        sampleType = sampleType,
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

    // --- (تصحيح) إزالة معامل context ---
    fun saveReport() {
        // --- نهاية التصحيح ---
        val currentState = _uiState.value
        if (currentState.result == null || currentState.testInfo.boreholeNo.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = SieveAnalysisReport(
                        id = currentState.currentReportId ?: UUID.randomUUID().toString(),
                        testInfo = currentState.testInfo,
                        parameters = currentState.parameters,
                        sieves = currentState.result.sieves, // حفظ المناخل مع النتائج
                        result = currentState.result
                    )
                    repository.saveSieveAnalysisReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SieveVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // تحديث معلومات العينة
    fun onTestInfoChange(newInfo: TestInfo) {
        _uiState.update { it.copy(testInfo = newInfo) }
    }

    // تحديث معلمات التصنيف (LL, PL, Initial Weight)
    fun onParamsChange(newParams: ClassificationParameters) {
        _uiState.update { state ->
            state.copy(parameters = newParams)
        }
        if (_uiState.value.result != null) calculate()
    }

    // تحديث الوزن المحجوز لمنخل معين
    fun onSieveWeightChange(index: Int, weight: String) {
        _uiState.update { state ->
            val newSieves = state.sieves.mapIndexed { i, sieve ->
                if (i == index) sieve.copy(retainedWeight = weight) else sieve
            }
            state.copy(sieves = newSieves, result = null) // مسح النتيجة
        }
    }

    // تغيير نوع العينة (تربة/ركام)
    fun onSampleTypeChange(sampleType: SampleType) {
        _uiState.update {
            it.copy(
                sampleType = sampleType,
                sieves = if (sampleType == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet(),
                result = null // مسح النتيجة
            )
        }
    }

    // إجراء الحسابات
    fun calculate() {
        val state = _uiState.value
        val result = SieveAnalysisCalculator.calculate(state.sieves, state.parameters)

        val ll = state.parameters.liquidLimit.toFloatOrNull() ?: 0f
        val pl = state.parameters.plasticLimit.toFloatOrNull() ?: 0f
        val pi = (ll - pl).coerceAtLeast(0f)

        val uscs = AASHTO_USCS_Classifier.classifyUSCS(result, ll, pi)
        val classification = AASHTO_USCS_Classifier.classify(result, state.parameters)
        val frost = AASHTO_USCS_Classifier.getFrostSusceptibility(result.percentFines)
        val predictions = AASHTO_USCS_Classifier.predictEngineeringProperties(result, state.parameters, uscs)

        _uiState.update {
            it.copy(
                result = result.copy(
                    classification = classification,
                    frostSusceptibility = frost,
                    predictedProperties = predictions
                ),
                sieves = result.sieves // تحديث المناخل
            )
        }
    }

    // --- (تصحيح) إزالة معامل context ---
    fun loadExampleData() {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            _userMessage.emit(R.string.example_data_loaded)
            // TODO: إضافة منطق تحميل بيانات مثال حقيقية
        }
    }

    // تحديث المواصفة المحددة
    fun updateSpec(spec: Specification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    // --- (تصحيح) إزالة معامل context ---
    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) {
        // --- نهاية التصحيح ---
        viewModelScope.launch {
            if (name.isBlank()) {
                _userMessage.emit(R.string.error_spec_name_empty)
                return@launch
            }
            if (limits.all { it.minPassing == 0f && it.maxPassing == 100f }) {
                _userMessage.emit(R.string.error_spec_limits_empty)
                return@launch
            }
            val newSpec = Specification(
                id = UUID.randomUUID().toString(),
                name = name,
                limits = limits,
                isCustom = true
            )
            repository.saveCustomSpecification(newSpec)
            _uiState.update { it.copy(selectedSpec = newSpec, showingCustomSpecDialog = false) }
            _userMessage.emit(R.string.success_spec_saved)
        }
    }

    // حذف مواصفة مخصصة
    fun deleteCustomSpec(specId: String) {
        viewModelScope.launch {
            repository.deleteCustomSpecification(specId)
            _uiState.update { it.copy(selectedSpec = null) }
        }
    }

    // عرض/إخفاء نافذة المواصفة المخصصة
    fun showCustomSpecDialog(show: Boolean) {
        _uiState.update { it.copy(showingCustomSpecDialog = show) }
    }
}

