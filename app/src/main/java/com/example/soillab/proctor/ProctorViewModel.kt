package com.example.soillab.proctor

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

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
    val isCalculatorOpen: Boolean = false,
    val selectedBorehole: Borehole? = null // 🟢 (إضافة)
)

// --- ViewModel لاختبار بروكتور ---
class ProctorViewModel(private val repository: IReportRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ProctorUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // 🟢 (إضافة) Event لطلب فتح نافذة اختيار الجسّة
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    /**
     * 🟢 (تعديل) تم تغيير الدالة. لم تعد تستقبل boreholeId.
     */
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null) {
            _uiState.value = ProctorUiState()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getProctorReportById(reportId)
            if (report != null) {
                // 🟢 (إضافة) جلب الجسّة المرتبطة
                var linkedBorehole: Borehole? = null
                if (report.boreholeId.isNotBlank()) {
                    linkedBorehole = repository.getBoreholeById(report.boreholeId)
                }

                _uiState.update {
                    it.copy(
                        parameters = report.parameters,
                        points = report.result?.points ?: emptyList(),
                        result = report.result,
                        currentReportId = report.id,
                        selectedBorehole = linkedBorehole, // 🟢 تحديث الحالة
                        isLoading = false,
                        currentWetSoilMold = "",
                        currentMoisture = ""
                    )
                }
            } else {
                _userMessage.emit(R.string.error_loading_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    // --- دوال تحديث الحالة ---
    // 🟢 (تعديل) تحديث معلومات العينة
    fun onParamsChange(newParams: ProctorTestParameters) {
        val currentBorehole = _uiState.value.selectedBorehole
        var updatedParams = newParams

        // إذا كانت الجسّة مربوطة، لا تسمح بتغيير boreholeNo يدوياً
        if (currentBorehole != null) {
            updatedParams = newParams.copy(
                testInfo = newParams.testInfo.copy(
                    boreholeNo = currentBorehole.name
                )
            )
        }

        _uiState.update { it.copy(parameters = updatedParams) }
        // إعادة الحساب إذا كانت النتائج موجودة (لتحديث منحنى ZAV)
        if (_uiState.value.result != null) calculateProctor()
    }

    fun onTestTypeChange(testType: ProctorTestType) {
        _uiState.update { it.copy(parameters = it.parameters.copy(testType = testType)) }
    }
    fun onWetSoilMoldChange(input: String) { _uiState.update { it.copy(currentWetSoilMold = input) } }
    fun onMoistureChange(input: String) { _uiState.update { it.copy(currentMoisture = input) } }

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

    fun showMoistureCalculator(show: Boolean) { _uiState.update { it.copy(isCalculatorOpen = show) } }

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
                currentWetSoilMold = "", // مسح الحقول
                currentMoisture = "",
                result = null // مسح النتائج القديمة عند إضافة نقطة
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

        val result = SoilLogic.ProctorCalculator.calculate(state.points, state.parameters)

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
        if (result == null) return // لا يمكن التحديث بدون نتائج

        val mc = fieldMc.toDoubleOrNull()
        val req = reqComp.toDoubleOrNull()

        val achievableDensity = mc?.let {
            SoilLogic.ProctorCalculator.getDensityAtMoisture(result.fittedCurvePoints, it)
        }?.toFloat()

        // 🟢 (تصحيح الخطأ 1: Too many arguments)
        // Calculate the target density (e.g., 95% of MDD) first.
        // getMoistureRangeForCompaction only accepts 2 arguments.
        val compactionBand = req?.let {
            val targetDensity = (result.maxDryDensity * (it / 100.0)).toFloat()
            SoilLogic.ProctorCalculator.getMoistureRangeForCompaction(result.fittedCurvePoints, targetDensity)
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
    // 🟢 (تصحيح) إزالة Context
    fun loadExampleData() {
        viewModelScope.launch {
            val example = SoilLogic.ProctorExampleDataGenerator.generate()

            // 🟢 (تصحيح) استخدام نص عام لوصف المثال
            val description = when (example.descriptionResId) {
                R.string.example_desc_proctor_sc -> "Example: Clayey Sand (SC)"
                R.string.example_desc_proctor_cl -> "Example: Lean Clay (CL)"
                else -> "Example: Well-Graded Gravel (GW)"
            }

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

    /**
     * 🟢 (تعديل) دالة الحفظ لم تعد تستقبل boreholeId.
     */
    fun saveReport() {
        val state = _uiState.value
        // 🟢 (تعديل) التحقق من الربط أو الإدخال اليدوي
        if (state.result == null || (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                // 🟢 (جديد) إذا لم يتم إدخال بيانات يدوية ولم يتم الربط، اطلب الربط
                if (state.parameters.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        // 🟢 (جديد) تحديد الـ ID للجسّة
        val linkedBoreholeId = state.selectedBorehole?.id ?: ""

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    val report = ProctorReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId, // 🟢 ربط التقرير بالجسّة
                        parameters = state.parameters,
                        result = state.result
                    )
                    repository.saveProctorReport(report)
                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("ProctorViewModel", "Error saving report", e)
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
                parameters = it.parameters.copy(
                    testInfo = it.parameters.testInfo.copy(
                        boreholeNo = borehole.name,
                        sampleNo = "" // يمكن تركه فارغاً أو إضافة منطق لاحقاً
                    )
                )
            )
        }
    }

    fun onBoreholeUnlink() {
        _uiState.update {
            it.copy(
                selectedBorehole = null,
                parameters = it.parameters.copy(
                    testInfo = it.parameters.testInfo.copy(
                        boreholeNo = "",
                        sampleNo = ""
                    )
                )
            )
        }
    }
}