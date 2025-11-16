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
    val showingCustomSpecDialog: Boolean = false, // حالة عرض نافذة المواصفة المخصصة
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel للتحليل المنخلي ---
class SieveAnalysisViewModel(private val repository: IReportRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        // تحميل المواصفات المخصصة عند بدء التشغيل
        viewModelScope.launch {
            repository.customSpecifications.collect { customSpecs ->
                _uiState.update { it.copy(customSpecs = customSpecs) }
            }
        }
    }

    // 🟢 (تعديل) إزالة boreholeId
    fun initializeWithSampleType(sampleType: SampleType) {
        _uiState.update {
            val newSieves = if (sampleType == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
            // 🟢 (تعديل) التأكد من الحفاظ على customSpecs
            val currentCustomSpecs = it.customSpecs
            SieveUiState( // 🟢 (تعديل) إعادة تعيين كامل للحالة
                sampleType = sampleType,
                sieves = newSieves,
                customSpecs = currentCustomSpecs
            )
        }
    }

    // 🟢 (تعديل) إزالة boreholeId، وإضافة جلب الجسّة
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            // هذا يعني إنشاء تقرير جديد
            // التأكد من الحفاظ على customSpecs
            val currentCustomSpecs = _uiState.value.customSpecs
            _uiState.value = SieveUiState(sieves = Sieve.standardSet(), sampleType = SampleType.SOIL, customSpecs = currentCustomSpecs)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getSieveAnalysisReportById(reportId) // 🟢 (جديد) جلب التقرير
            if (report != null) {
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) { // 🟢 (جديد) التحقق من الربط
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                val sampleType = if (report.sieves.any { s -> abs(s.opening - 2.36) < 0.001 }) SampleType.AGGREGATE else SampleType.SOIL
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        parameters = report.parameters,
                        sieves = report.sieves,
                        result = report.result,
                        sampleType = sampleType,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole, // 🟢 (جديد) تحديث الحالة
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     * ستستخدم الـ boreholeId من الحالة (State) إذا كان موجوداً.
     */
    fun saveReport() {
        val currentState = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (currentState.result == null || (currentState.testInfo.boreholeNo.isBlank() && currentState.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                // 🟢 (جديد) إذا لم يتم إدخال بيانات يدوية ولم يتم الربط، اطلب الربط
                if (currentState.testInfo.boreholeNo.isBlank() && currentState.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        // 🟢 (جديد) تحديد الـ ID للجسّة
        val linkedBoreholeId = currentState.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = SieveAnalysisReport(
                        id = currentState.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 استخدام الـ ID من الحالة
                        testInfo = currentState.testInfo,
                        parameters = currentState.parameters,
                        sieves = currentState.result.sieves, // حفظ المناخل مع النتائج
                        result = currentState.result
                    )
                    repository.saveSieveAnalysisReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SieveVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // 🟢 (إضافة) دوال جديدة لإدارة ربط الجسّة
    fun requestBoreholeLink() {
        viewModelScope.launch {
            _onRequestBoreholeLink.emit(Unit)
        }
    }

    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(
                    boreholeNo = borehole.name,
                    sampleNo = "" // يمكن تركه فارغاً أو إضافة منطق لاحقاً
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(
                    boreholeNo = "",
                    sampleNo = ""
                )
            )
        }
    }

    // 🟢 (تعديل) تحديث معلومات العينة
    fun onTestInfoChange(newInfo: TestInfo) {
        // لا تسمح بالتعديل اليدوي لحقول الجسّة إذا كانت مرتبطة
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update {
                it.copy(
                    testInfo = newInfo.copy(
                        boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo
                    )
                )
            }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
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
        val result = SoilLogic.SieveAnalysisCalculator.calculate(state.sieves, state.parameters)

        val ll = state.parameters.liquidLimit.toFloatOrNull() ?: 0f
        val pl = state.parameters.plasticLimit.toFloatOrNull() ?: 0f
        val pi = (ll - pl).coerceAtLeast(0f)

        val uscs = SoilLogic.AASHTO_USCS_Classifier.classifyUSCS(result, ll, pi)
        // 🟢 (تصحيح) تمرير ll و pi بدلاً من state.parameters
        val classification = SoilLogic.AASHTO_USCS_Classifier.classify(result, ll, pi)
        val frost = SoilLogic.AASHTO_USCS_Classifier.getFrostSusceptibility(result.percentFines)
        // 🟢 (تصحيح) تمرير ll و pi بدلاً من state.parameters و uscs
        val predictions = SoilLogic.AASHTO_USCS_Classifier.predictEngineeringProperties(result, ll, pi)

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

    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val sieves = Sieve.standardSet().map {
                val retained = when (it.name) {
                    "3/4\"" -> "0.0"
                    "1/2\"" -> "120.5"
                    "3/8\"" -> "230.2"
                    "No. 4" -> "550.8"
                    "No. 10" -> "890.3"
                    "No. 20" -> "1250.6"
                    "No. 40" -> "1880.1"
                    "No. 60" -> "2100.4"
                    "No. 100" -> "2250.7"
                    "No. 200" -> "2400.9"
                    "Pan" -> "2500.0"
                    else -> "0.0"
                }
                it.copy(retainedWeight = retained)
            }

            _uiState.update {
                it.copy(
                    testInfo = it.testInfo.copy(sampleDescription = "Example: Well-Graded Sand (SW)"),
                    parameters = ClassificationParameters(liquidLimit = "0", plasticLimit = "0", initialWeight = "2500.0"),
                    sieves = sieves,
                    sampleType = SampleType.SOIL,
                    result = null
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    // تحديث المواصفة المحددة
    fun updateSpec(spec: Specification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    // 🟢 (تصحيح) إزالة Context
    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) {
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