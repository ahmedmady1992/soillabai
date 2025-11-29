package com.example.soillab.fwd

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.fwd.repo.FwdRepository
import com.example.soillab.ui.navigation.AppScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.pow

data class FwdUiState(
    val testInfo: TestInfo = TestInfo(),
    val data: FwdData = FwdData(),
    // القائمة الافتراضية للحساسات
    val readings: List<FwdSensorReading> = listOf(
        FwdSensorReading("0", ""),
        FwdSensorReading("300", ""),
        FwdSensorReading("600", ""),
        FwdSensorReading("900", ""),
        FwdSensorReading("1200", ""),
        FwdSensorReading("1500", "")
    ),
    val result: FwdResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null // اختياري في FWD
)

@HiltViewModel
class FwdViewModel @Inject constructor(
    private val repository: FwdRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val reportIdArg: String? = savedStateHandle["reportId"]
    private val boreholeIdArg: String = savedStateHandle["boreholeId"] ?: "" // قد يكون فارغاً إذا كان الاختبار مرتبطاً بالمشروع

    private val _uiState = MutableStateFlow(FwdUiState())
    val uiState: StateFlow<FwdUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    // في FWD قد لا نحتاج لربط بجسّة، لكن سنبقيه للتوافق
    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            // تهيئة بيانات جديدة
            _uiState.update { it.copy(testInfo = it.testInfo.copy(boreholeNo = "Location 1")) }
        }
    }

    private fun loadReport(id: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getFwdReportById(id)
            if (report != null) {
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        data = report.data,
                        readings = report.readings,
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

    fun onTestInfoChange(info: TestInfo) {
        _uiState.update { it.copy(testInfo = info) }
    }

    fun onRadiusChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(plateRadius = v)) }
    }

    fun onLoadChange(v: String) {
        _uiState.update { it.copy(data = it.data.copy(appliedLoad = v)) }
    }

    fun updateReading(index: Int, value: String) {
        _uiState.update { state ->
            val newReadings = state.readings.toMutableList()
            if (index in newReadings.indices) {
                newReadings[index] = newReadings[index].copy(deflectionMicrons = value)
            }
            state.copy(readings = newReadings, result = null)
        }
    }

    fun calculate() {
        val state = _uiState.value
        val loadKn = state.data.appliedLoad.toDoubleOrNull()
        val radiusMm = state.data.plateRadius.toDoubleOrNull()
        val centerDeflectionMicrons = state.readings.firstOrNull { it.offsetMm == "0" }?.deflectionMicrons?.toDoubleOrNull()

        if (loadKn != null && radiusMm != null && centerDeflectionMicrons != null && centerDeflectionMicrons > 0) {
            // معادلة بوسينسك المبسطة (Boussinesq) للمعامل السطحي عند المركز
            // E0 = (2 * (1 - v^2) * P) / (pi * r * d0)
            // P = Load (N) = loadKn * 1000
            // r = radius (mm)
            // d0 = deflection (mm) = microns / 1000
            // v (Poisson ratio) ~= 0.35 for typical subgrade/asphalt mix

            val poisson = 0.35
            val loadN = loadKn * 1000.0
            val deflectionMm = centerDeflectionMicrons / 1000.0

            // E (MPa) = N / mm^2
            val modulusMpa = (2 * (1 - poisson.pow(2)) * loadN) / (Math.PI * radiusMm * deflectionMm)

            val result = FwdResult(elasticModulus = modulusMpa)
            _uiState.update { it.copy(result = result) }
        } else {
            viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
        }
    }

    fun saveReport() {
        val state = _uiState.value
        if (state.result == null) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_and_compute) }
            return
        }

        // 🟢 FWD قد لا يتطلب boreholeId، ولكن للحفاظ على التوافق مع ReportSummary والواجهة
        // سنقوم بتوليد ReportSummary وربطه إما بـ boreholeId (إذا كان موجوداً) أو تجاهله إذا كان يعتمد على المشروع.
        // ولكن بما أن ReportSummary يتطلب boreholeId كمفتاح خارجي، يجب أن نكون حذرين.
        // إذا لم يكن هناك boreholeId، لا يمكننا حفظه في ReportSummary المرتبط بالجسّات.
        // الحل: سنفترض وجود "جسّة وهمية" أو استخدام boreholeIdArg إذا كان متاحاً.
        // إذا كان FWD للمشروع فقط، فلن يظهر في قائمة الجسّة، وهو المتوقع.
        // ولكن لإظهاره، يجب أن يرتبط بجسّة. هنا سنستخدم boreholeIdArg.

        val currentBoreholeId = state.selectedBorehole?.id ?: boreholeIdArg

        viewModelScope.launch(Dispatchers.IO) {
            // 1. حفظ التقرير التفصيلي
            val report = FwdReport(
                id = state.currentReportId ?: UUID.randomUUID().toString(),
                projectId = "Default_Project", // يمكن ربطه بمشروع حقيقي
                boreholeId = currentBoreholeId, // 🟢 هام لربطه بالجسّة
                testInfo = state.testInfo,
                data = state.data,
                readings = state.readings,
                result = state.result
            )
            repository.saveFwdReport(report)

            // 2. حفظ الملخص (فقط إذا كان هناك معرف جسّة صالح) [New]
            if (currentBoreholeId.isNotBlank()) {
                val summaryText = "E0: ${String.format(Locale.US, "%.1f", state.result.elasticModulus)} MPa"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = currentBoreholeId,
                    testType = AppScreen.FWD,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)
            }

            _uiState.update { it.copy(currentReportId = report.id) }
            _userMessage.emit(R.string.success_report_saved)
        }
    }

    // دوال الربط (مطلوبة للتوافق مع الواجهة العامة، حتى لو لم نستخدمها بقوة في FWD)
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null) } }
}