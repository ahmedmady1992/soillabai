package com.example.soillab.fielddensity

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.R
import com.example.soillab.data.*
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.fielddensity.repo.SandConeRepository
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.project.Borehole // Corrected import
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject

// حالة واجهة المخروط الرملي
data class SandConeUiState(
    val testInfo: TestInfo = TestInfo(),
    val calibrationData: SandConeCalibrationData = SandConeCalibrationData(),
    val fieldTestData: SandConeFieldData = SandConeFieldData(),
    val availableProctorReports: List<ProctorReport> = emptyList(),
    val selectedProctorReport: ProctorReport? = null,
    val manualMdd: String = "",
    val result: SandConeResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null
)

@HiltViewModel
class SandConeViewModel @Inject constructor(
    private val sandConeRepository: SandConeRepository,
    private val proctorRepository: ProctorRepository, // لحقن تقارير بروكتور
    private val projectRepository: ProjectRepository, // لحقن معلومات الجسّة
    private val reportDao: ReportDao, // [New]
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // استقبال المعاملات
    private val boreholeId: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SandConeUiState())
    val uiState: StateFlow<SandConeUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<Int?>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        // تحميل تقارير بروكتور المتاحة أولاً (يمكن تحسينه ليكون حسب المشروع)
        loadProctorReports()

        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun loadProctorReports() {
        viewModelScope.launch {
            // ملاحظة: هذا يجلب جميع تقارير بروكتور. في تطبيق كبير، يفضل الفلترة حسب المشروع.
            proctorRepository.allReports.collect { reports ->
                _uiState.update { it.copy(availableProctorReports = reports) }
            }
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

    fun loadReportForEditing(reportId: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val report = sandConeRepository.getReportById(reportId)
            if (report != null) {
                // جلب تقرير بروكتور المرتبط
                val proctorReport = report.selectedProctorId?.let { pId ->
                    proctorRepository.getReportById(pId)
                }

                // جلب الجسّة المرتبطة
                val linkedBorehole = if (report.boreholeId.isNotBlank()) {
                    projectRepository.getBoreholeById(report.boreholeId)
                } else null

                // تحديد ما إذا كان MDD يدوياً أم من تقرير
                val manualMdd = if (proctorReport == null) {
                    report.result?.proctorMDD?.let { String.format(Locale.US, "%.3f", it) } ?: ""
                } else {
                    ""
                }

                _uiState.update {
                    it.copy(
                        testInfo = report.testInfo,
                        calibrationData = report.calibrationData,
                        fieldTestData = report.fieldTestData,
                        result = report.result,
                        selectedProctorReport = proctorReport,
                        manualMdd = manualMdd,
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
            _uiState.update { it.copy(testInfo = newInfo.copy(boreholeNo = _uiState.value.selectedBorehole?.boreholeName ?: newInfo.boreholeNo)) } // Corrected .name
        } else {
            _uiState.update { it.copy(testInfo = newInfo) }
        }
    }

    fun onCalibrationDataChange(newData: SandConeCalibrationData) {
        _uiState.update { it.copy(calibrationData = newData) }
        calculate() // إعادة الحساب التلقائي
    }

    fun onFieldDataChange(newData: SandConeFieldData) {
        _uiState.update { it.copy(fieldTestData = newData) }
        calculate()
    }

    fun onManualMddChange(mdd: String) {
        _uiState.update { it.copy(manualMdd = mdd) }
        calculate()
    }

    fun onProctorReportSelected(report: ProctorReport?) {
        _uiState.update { it.copy(selectedProctorReport = report, manualMdd = "") }
        calculate()
    }

    // --- الحساب ---
    fun calculate() {
        val state = _uiState.value

        // تحديد MDD المستخدم: إما من التقرير المحدد، أو المدخل يدويًا
        val mddToUse = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
            ?: state.manualMdd.toDoubleOrNull()

        val result = SandConeCalculator.calculate(
            state.calibrationData,
            state.fieldTestData,
            mddToUse
        )
        _uiState.update { it.copy(result = result) }
    }

    // --- الحفظ والتحميل ---

    fun saveReport() {
        val state = _uiState.value

        // التحقق من النتائج والربط
        if (state.result == null || (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null)) {
            viewModelScope.launch {
                _userMessage.emit(R.string.error_fill_info_and_compute)
                if (state.testInfo.boreholeNo.isBlank() && state.selectedBorehole == null) {
                    _onRequestBoreholeLink.emit(Unit)
                }
            }
            return
        }

        // التحقق من MDD
        if (state.result.compactionPercentage == null && state.selectedProctorReport == null && state.manualMdd.isBlank()) {
            viewModelScope.launch { _userMessage.emit(R.string.error_fill_info_compute_mdd) }
            return
        }

        val linkedBoreholeId = state.selectedBorehole?.boreholeId?.toString() ?: boreholeId // Corrected .id

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val reportId = withContext(Dispatchers.IO) {
                    // حفظ MDD المستخدم في النتيجة
                    val resultToSave = state.result.copy(
                        proctorMDD = state.selectedProctorReport?.result?.maxDryDensity?.toDouble()
                            ?: state.manualMdd.toDoubleOrNull()
                            ?: state.result.proctorMDD
                    )

                    // 1. حفظ التقرير التفصيلي
                    val report = SandConeReport(
                        id = state.currentReportId ?: UUID.randomUUID().toString(),
                        boreholeId = linkedBoreholeId,
                        testInfo = state.testInfo,
                        calibrationData = state.calibrationData,
                        fieldTestData = state.fieldTestData,
                        selectedProctorId = state.selectedProctorReport?.id,
                        result = resultToSave
                    )
                    sandConeRepository.saveReport(report)

                    // 2. حفظ الملخص [New]
                    val compaction = resultToSave.compactionPercentage?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
                    val summaryText = "Compaction: $compaction% (Dry Density: ${String.format(Locale.US, "%.3f", resultToSave.dryDensity)})"
                    val summary = ReportSummary(
                        reportId = report.id,
                        boreholeId = report.boreholeId,
                        testType = AppScreen.FIELD_DENSITY.name,
                        sampleNo = report.testInfo.sampleNo,
                        testDate = report.testInfo.testDate,
                        summaryText = summaryText
                    )
                    reportDao.insertReportSummary(summary)

                    report.id
                }
                _uiState.update { it.copy(currentReportId = reportId, isLoading = false) }
                _userMessage.emit(R.string.success_report_saved)
            } catch (e: Exception) {
                Log.e("SandConeVM", "Error saving report", e)
                _userMessage.emit(R.string.error_saving_report)
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun loadExampleData() {
        viewModelScope.launch {
            val example = SandConeExampleDataGenerator.generate()
            val description = "Example: Field Density (Good Compaction)"

            _uiState.update {
                it.copy(
                    calibrationData = example.calibrationData,
                    fieldTestData = example.fieldTestData,
                    testInfo = it.testInfo.copy(sampleDescription = description),
                    result = null,
                    selectedProctorReport = null,
                    manualMdd = ""
                )
            }
            calculate()
            _userMessage.emit(R.string.example_data_loaded)
        }
    }

    // --- إدارة الربط ---
    fun onBoreholeSelected(borehole: Borehole) {
        _uiState.update {
            it.copy(
                selectedBorehole = borehole,
                testInfo = it.testInfo.copy(boreholeNo = borehole.boreholeName) // Corrected .name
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