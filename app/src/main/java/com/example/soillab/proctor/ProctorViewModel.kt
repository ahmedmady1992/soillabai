package com.example.soillab.proctor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.proctor.repo.ProctorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

// --- حالة واجهة بروكتور ---
data class ProctorUiState(
    val parameters: ProctorTestParameters = ProctorTestParameters(),
    val points: List<ProctorDataPoint> = emptyList(),
    val result: ProctorResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    // بيانات إدخال النقطة الحالية
    val currentWetSoilMold: String = "",
    val currentMoisture: String = "",
    // بيانات محاكي الدمك الميداني
    val fieldMoistureInput: String = "",
    val requiredCompactionInput: String = "95", // افتراضي 95%
    // حالة الحاسبة المنبثقة
    val isCalculatorOpen: Boolean = false
)

@HiltViewModel
class ProctorViewModel @Inject constructor(
    private val proctorRepository: ProctorRepository,
    private val projectRepository: ProjectRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // استقبال المعاملات من الـ Navigation
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState: StateFlow<ProctorUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            // محاولة جلب بيانات الجسة لتعبئة الهيدر تلقائياً
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null

            _uiState.update {
                it.copy(
                    parameters = it.parameters.copy(
                        testInfo = TestInfo(
                            boreholeNo = borehole?.name ?: "",
                            // يمكن إضافة اسم المشروع هنا إذا كان متاحاً في TestInfo
                        )
                    )
                )
            }
        }
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = proctorRepository.getReportById(reportId)
            if (report != null) {
                _uiState.update {
                    it.copy(
                        parameters = report.parameters,
                        points = report.result?.points ?: emptyList(),
                        result = report.result,
                        currentReportId = report.id,
                        isLoading = false
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- دوال تحديث الحالة ---
    fun onParamsChange(newParams: ProctorTestParameters) {
        _uiState.update { it.copy(parameters = newParams) }
        // إعادة الحساب إذا كانت النتائج موجودة (لتحديث منحنى ZAV مثلاً عند تغيير Gs)
        if (_uiState.value.result != null) calculateProctor()
    }

    fun onTestTypeChange(testType: ProctorTestType) {
        _uiState.update { it.copy(parameters = it.parameters.copy(testType = testType)) }
    }

    fun onWetSoilMoldChange(input: String) {
        _uiState.update { it.copy(currentWetSoilMold = input) }
    }

    fun onMoistureChange(input: String) {
        _uiState.update { it.copy(currentMoisture = input) }
    }

    fun onFieldMoistureChange(input: String) {
        _uiState.update { it.copy(fieldMoistureInput = input) }
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, input, currentState.requiredCompactionInput)
    }

    fun onRequiredCompactionChange(input: String) {
        _uiState.update { it.copy(requiredCompactionInput = input) }
        val currentState = _uiState.value
        updateFieldSimulation(currentState.result, currentState.fieldMoistureInput, input)
    }

    fun showMoistureCalculator(show: Boolean) {
        _uiState.update { it.copy(isCalculatorOpen = show) }
    }

    // --- إضافة وحذف النقاط ---
    fun addPoint() {
        val state = _uiState.value
        val moldWeight = state.parameters.moldWeight.toDoubleOrNull()
        val moldVolume = state.parameters.moldVolume.toDoubleOrNull()
        val wetSoilMold = state.currentWetSoilMold.toDoubleOrNull()
        val moisture = state.currentMoisture.toDoubleOrNull()

        if (moldWeight == null || moldVolume == null || moldVolume == 0.0 || wetSoilMold == null || moisture == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }
        val wetSoil = wetSoilMold - moldWeight
        if (wetSoil <= 0) {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
            return
        }

        val wetDensity = wetSoil / moldVolume // g/cm³
        val dryDensity = wetDensity / (1 + moisture / 100.0)

        val newPoint = ProctorDataPoint(
            moistureContent = moisture,
            wetDensity = wetDensity,
            dryDensity = dryDensity
        )

        _uiState.update {
            it.copy(
                points = (it.points + newPoint).sortedBy { p -> p.moistureContent },
                currentWetSoilMold = "", // مسح الحقول بعد الإضافة
                currentMoisture = "",
                result = null // مسح النتائج القديمة عند إضافة نقطة جديدة
            )
        }
    }

    fun removePoint(point: ProctorDataPoint) {
        _uiState.update {
            it.copy(
                points = it.points - point,
                result = null // مسح النتائج عند حذف نقطة
            )
        }
    }

    // --- الحساب الرئيسي ---
    fun calculateProctor() {
        val state = _uiState.value
        if (state.points.size < 3) {
            viewModelScope.launch { _userMessage.emit(R.string.error_at_least_three_points_proctor) }
            return
        }

        val result = ProctorCalculator.calculate(state.points, state.parameters)

        if (result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_regression_failed) }
            return
        }

        _uiState.update { it.copy(result = result) }
        // تحديث المحاكاة الميدانية بالنتائج الجديدة
        updateFieldSimulation(result, state.fieldMoistureInput, state.requiredCompactionInput)
    }

    // --- تحديث المحاكاة الميدانية ---
    private fun updateFieldSimulation(result: ProctorResult?, fieldMc: String, reqComp: String) {
        if (result == null) return

        val mc = fieldMc.toDoubleOrNull()
        val req = reqComp.toDoubleOrNull()

        val achievableDensity = mc?.let {
            ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it)
        }?.toFloat()

        val compactionBand = req?.let {
            val targetDensity = (result.maxDryDensity * (it / 100.0)).toFloat()
            ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, targetDensity)
        }

        _uiState.update {
            it.copy(
                result = it.result?.copy(
                    achievableDryDensity = achievableDensity,
                    compactionBand = compactionBand
                )
            )
        }
    }

    // --- تحميل وحفظ ---
    fun loadExampleData() {
        viewModelScope.launch {
            val example = ProctorExampleDataGenerator.generate()
            val description = "Example Data Loaded" // أو استخدام Resource String المناسب

            _uiState.update {
                it.copy(
                    parameters = example.parameters.copy(
                        testInfo = it.parameters.testInfo.copy(
                            sampleDescription = description
                        )
                    ),
                    points = example.points,
                    result = null,
                    currentWetSoilMold = "",
                    currentMoisture = ""
                )
            }
            _userMessage.emit(R.string.example_data_loaded_no_compute)
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }
        // التحقق من وجود boreholeId (يجب أن يكون موجوداً إما من الـ init أو تم تمريره)
        if (boreholeId.isEmpty()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_borehole_id_missing) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val report = ProctorReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = boreholeId,
                    parameters = state.parameters,
                    result = state.result
                )
                proctorRepository.saveReport(report)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}