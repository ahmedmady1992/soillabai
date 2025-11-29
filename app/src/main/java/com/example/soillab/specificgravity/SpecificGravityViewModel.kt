package com.example.soillab.specificgravity

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole // Corrected import
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.specificgravity.repo.SpecificGravityRepository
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
import kotlin.math.abs

// حالة الواجهة الموحدة
data class SpecificGravityUiState(
    val testInfo: TestInfo = TestInfo(),
    val testType: GsTestType = GsTestType.FINE_SOIL,

    // Inputs (ASTM D854)
    val massPycnometer: String = "",        // M1
    val massPycWater: String = "",          // M2
    val massPycSoilWater: String = "",      // M3
    val massDrySoil: String = "",           // Mo (or M4-M1)
    val temperature: String = "20",         // Temp C

    val result: GsResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SpecificGravityViewModel @Inject constructor(
    private val repository: SpecificGravityRepository,
    private val projectRepository: ProjectRepository,
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]
    // يمكن استقبال نوع الاختبار كـ argument أيضاً إذا لزم الأمر

    private val _uiState = MutableStateFlow(SpecificGravityUiState())
    val uiState: StateFlow<SpecificGravityUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReport(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeId.isNotEmpty()) projectRepository.getBoreholeById(boreholeId) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(
                        boreholeNo = borehole?.boreholeName ?: "" // Corrected .name
                    ),
                    currentReportId = null
                )
            }
        }
    }

    fun initializeWithTestType(type: GsTestType) {
        _uiState.update { it.copy(testType = type) }
    }

    // دالة التحميل المطلوبة للشاشة
    fun loadReportForEditing(reportId: String?) {
        if (reportId == null || reportId == "new") return
        loadReport(reportId)
    }

    private fun loadReport(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = repository.getReportById(reportId)
            if (report != null) {
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                // تحويل البيانات من التقرير إلى الحالة
                // ملاحظة: نستخدم GsFineSoilData كمثال رئيسي
                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        testType = report.testType,
                        massPycnometer = report.fineData?.massPycnometer ?: "",
                        massPycWater = report.fineData?.massPycnometerWater ?: "",
                        massPycSoilWater = report.fineData?.massPycnometerSoilWater ?: "",
                        massDrySoil = report.fineData?.massDrySoil ?: "",
                        temperature = report.fineData?.temperature?.toString() ?: "20",
                        result = report.result,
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

    // --- Inputs ---
    fun onTestInfoChange(newInfo: TestInfo) {
        if (_uiState.value.selectedBorehole != null) {
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)) }
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onPycMassChange(v: String) { _uiState.update { it.copy(massPycnometer = v, result = null) } }
    fun onPycWaterMassChange(v: String) { _uiState.update { it.copy(massPycWater = v, result = null) } }
    fun onPycSoilWaterMassChange(v: String) { _uiState.update { it.copy(massPycSoilWater = v, result = null) } }
    fun onDrySoilMassChange(v: String) { _uiState.update { it.copy(massDrySoil = v, result = null) } }
    fun onTempChange(v: String) { _uiState.update { it.copy(temperature = v, result = null) } }

    // --- Calculation ---
    fun calculate() {
        val s = _uiState.value

        // منطق بسيط لـ ASTM D854 Method B
        val m1 = s.massPycnometer.toDoubleOrNull()
        val m2 = s.massPycWater.toDoubleOrNull()
        val m3 = s.massPycSoilWater.toDoubleOrNull()
        val mo = s.massDrySoil.toDoubleOrNull()
        val temp = s.temperature.toDoubleOrNull() ?: 20.0

        if (m2 != null && m3 != null && mo != null && mo > 0) {
            // Gs = (Mo) / (M2 - (M3 - Mo))
            // Correction factor K can be applied based on temp

            val denominator = m2 - (m3 - mo)

            if (abs(denominator) > 0.001) {
                val gs = mo / denominator
                // تطبيق عامل تصحيح الحرارة بشكل بسيط (K)
                // K عند 20 درجة = 1.0
                val k = 1.0 // للتبسيط، يمكن إضافة جدول K لاحقاً
                val gsCorrected = gs * k

                _uiState.update {
                    it.copy(result = GsResult(specificGravity = gsCorrected, waterTemp = temp, kFactor = k))
                }
                return
            }
        }

        viewModelScope.launch { _userMessage.emit(R.string.error_invalid_numbers) }
    }

    // --- Save ---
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

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId // Corrected .id

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            try {
                // 1. حفظ التقرير التفصيلي
                val report = SpecificGravityReport(
                    id = state.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = linkedBoreholeId,
                    testInfo = state.testInfo,
                    testType = state.testType,
                    // تخزين البيانات حسب النوع (هنا نستخدم Fine كمثال)
                    fineData = GsFineSoilData(
                        massPycnometer = state.massPycnometer,
                        massPycnometerWater = state.massPycWater,
                        massPycnometerSoilWater = state.massPycSoilWater,
                        massDrySoil = state.massDrySoil,
                        temperature = state.temperature.toDoubleOrNull() ?: 20.0
                    ),
                    result = state.result
                )
                repository.saveReport(report)

                // 2. حفظ الملخص [New]
                val summaryText = "Gs: ${String.format(Locale.US, "%.3f", state.result.specificGravity)} (${String.format(Locale.US, "%.1f", state.result.waterTemp)}°C)"
                val summary = ReportSummary(
                    reportId = report.id,
                    boreholeId = report.boreholeId,
                    testType = AppScreen.SPECIFIC_GRAVITY.name,
                    sampleNo = report.testInfo.sampleNo,
                    testDate = report.testInfo.testDate,
                    summaryText = summaryText
                )
                reportDao.insertReportSummary(summary)

                _uiState.update { it.copy(currentReportId = report.id, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (_: Exception) { // Corrected catch block
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun clearData() {
        _uiState.update {
            it.copy(massPycnometer = "", massPycWater = "", massPycSoilWater = "", massDrySoil = "", result = null, currentReportId = null)
        }
    }

    fun loadExampleData() {
        _uiState.update {
            it.copy(
                massPycWater = "650.0",
                massPycSoilWater = "685.0",
                massDrySoil = "55.0",
                temperature = "20.0",
                result = null
            )
        }
    }

    // --- Link Management ---
    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(borehole: Borehole) { _uiState.update { it.copy(selectedBorehole = borehole, testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName)) } } // Corrected .name
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
}