package com.example.soillab.sieveanalysis

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

// حالة واجهة التحليل المنخلي
data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = Sieve.standardSet(),
    val sampleType: SampleType = SampleType.SOIL,
    val result: SieveAnalysisResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedSpec: Specification? = null,
    val customSpecs: List<Specification> = emptyList(),
    val showingCustomSpecDialog: Boolean = false,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val repository: SieveRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val sampleTypeArg: String? = savedStateHandle["sampleType"]

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (sampleTypeArg != null) {
            try {
                val type = SampleType.valueOf(sampleTypeArg)
                initializeWithSampleType(type)
            } catch (e: Exception) { /* Ignore invalid type */ }
        }

        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }

        // TODO: تحميل المواصفات المخصصة إذا كانت مخزنة في Repository منفصل
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.name ?: ""
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun initializeWithSampleType(sampleType: SampleType) {
        _uiState.update {
            val newSieves = if (sampleType == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet()
            it.copy(
                sampleType = sampleType,
                sieves = newSieves
            )
        }
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                // تحديد نوع العينة بناءً على المناخل المحفوظة (بسيط)
                val sampleType = if (report.sieves.any { s -> kotlin.math.abs(s.opening - 2.36) < 0.001 }) SampleType.AGGREGATE else SampleType.SOIL

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        parameters = report.parameters,
                        sieves = report.sieves,
                        result = report.result,
                        sampleType = sampleType,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحديث البيانات ---

    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.name ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onParamsChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(parameters = newParams) }
        if (_uiState.value.result != null) calculate()
    }

    fun onSieveWeightChange(index: Int, weight: String) {
        _uiState.update { state ->
            val newSieves = state.sieves.mapIndexed { i, sieve ->
                if (i == index) sieve.copy(retainedWeight = weight) else sieve
            }
            state.copy(sieves = newSieves, result = null)
        }
    }

    fun onSampleTypeChange(sampleType: SampleType) {
        _uiState.update {
            it.copy(
                sampleType = sampleType,
                sieves = if (sampleType == SampleType.AGGREGATE) Sieve.aggregateSet() else Sieve.standardSet(),
                result = null
            )
        }
    }

    // --- الحساب ---
    fun calculate() {
        val state = _uiState.value
        val result = SieveAnalysisCalculator.calculate(state.sieves, state.parameters)

        // هذه الحسابات الإضافية للتصنيف قد تكون مكررة إذا كانت موجودة في SieveAnalysisCalculator
        // ولكن للتأكيد:
        val ll = state.parameters.liquidLimit.toFloatOrNull() ?: 0f
        val pl = state.parameters.plasticLimit.toFloatOrNull() ?: 0f
        val pi = (ll - pl).coerceAtLeast(0f)

        // ملاحظة: الدوال التالية تفترض أن SieveAnalysisResult يحتوي على بيانات كافية
        // تم نقل منطق التصنيف والتنبؤ إلى داخل SieveAnalysisCalculator لتوحيد الكود،
        // ولكن يمكن إعادة استدعائها هنا إذا لزم الأمر لتحديث الواجهة بمعلومات إضافية.

        _uiState.update {
            it.copy(
                result = result,
                sieves = result.sieves // تحديث المناخل بالقيم المحسوبة (التراكمي، المار)
            )
        }
    }

    // --- الحفظ ---
    fun saveReport() {
        val state = _uiState.value

        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_borehole_link_required)
                _onRequestBoreholeLink.emit(Unit)
            }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.id ?: boreholeId

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val report = SieveAnalysisReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    parameters = state.parameters,
                    sieves = state.result.sieves,
                    result = state.result
                )
                repository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "Gravel: ${String.format(Locale.US, "%.1f", state.result.percentGravel)}%, Sand: ${String.format(Locale.US, "%.1f", state.result.percentSand)}%, Fines: ${String.format(Locale.US, "%.1f", state.result.percentFines)}%"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.SIEVE_ANALYSIS,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SieveVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- تحميل مثال ---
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

    // --- المواصفات ---
    fun updateSpec(spec: Specification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    fun saveCustomSpec(name: String, limits: List<SpecificationLimit>) {
        // يتطلب هذا دالة في Repository لحفظ المواصفات، ويمكن إضافتها لاحقاً
        // حالياً، سنقوم فقط بتحديث القائمة المحلية للمعاينة
        val newSpec = Specification(
            id = UUID.randomUUID().toString(),
            name = name,
            limits = limits,
            isCustom = true
        )
        _uiState.update {
            it.copy(
                customSpecs = it.customSpecs + newSpec,
                selectedSpec = newSpec,
                showingCustomSpecDialog = false
            )
        }
        viewModelScope.launch { _userMessage.emit(R.string.success_spec_saved) }
    }

    fun showCustomSpecDialog(show: Boolean) {
        _uiState.update { it.copy(showingCustomSpecDialog = show) }
    }

    // --- إدارة الربط ---
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.name)
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                testInfo = it.testInfo.copy(boreholeNo = "")
            )
        }
    }
}